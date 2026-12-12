"""The utility speed-ups on a dedicated server, off against on:
  furnaces (lab.merged.fastfurnace): furnaces, a blast furnace, a smoker and a hopper-fed one end with the same contents;
  orbs (lab.merged.clumps): the same experience in fewer orbs;
  spawn (lab.merged.nospawnchunks): without it far spawn chunks stay loaded, with it they do not.
    python tools/utility_exactness.py"""
import os
import re
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from server import Server, RUN  # noqa: E402

SWITCHES = ('fastfurnace', 'clumps', 'nospawnchunks')
Y = -60


def furnace(block, ore, count, fuel, fuel_count):
    return ('%s{Items:[{Slot:0b,id:"minecraft:%s",Count:%db},{Slot:1b,id:"minecraft:%s",Count:%db}]}'
            % (block, ore, count, fuel, fuel_count))


def run(mode):
    jvm = ['-Dlab.merged.%s=%s' % (s, 'true' if mode == 'on' else 'false') for s in SWITCHES] + ['-Dmixin.debug.verbose=true']
    log = os.path.join(RUN, 'utility-%s.log' % mode)
    out = {}
    with Server(jvm, {}, log) as s:
        s.wait_for(r'Done \(', 900)
        # far from the spawn point, inside vanilla's spawn chunks
        out['spawn chunk loaded'] = s.ask('execute if loaded 150 0 150', r'Test (passed|failed)', 60).group(1)
        s.cmd('tick freeze')
        s.cmd('forceload add 0 0 31 31')
        for _ in range(120):   # without the spawn chunks the forced ones take a moment to load
            if s.ask('execute if loaded 20 0 20', r'Test (passed|failed)', 60).group(1) == 'passed':
                break
            time.sleep(0.5)
        else:
            raise SystemExit('the forced chunks never loaded')
        blocks = [furnace('minecraft:furnace', 'raw_iron', 12, 'coal', 2), furnace('minecraft:furnace', 'sand', 3, 'lava_bucket', 1),
                  furnace('minecraft:furnace', 'cobblestone', 64, 'oak_planks', 5),
                  furnace('minecraft:blast_furnace', 'raw_gold', 9, 'charcoal', 2),
                  furnace('minecraft:smoker', 'beef', 7, 'stick', 11)]
        for i, b in enumerate(blocks):
            s.cmd('setblock %d %d 2 %s' % (2 + 2 * i, Y, b))
        s.cmd('setblock 2 %d 6 minecraft:furnace{Items:[{Slot:1b,id:"minecraft:coal",Count:3b}]}' % Y)
        s.cmd('setblock 2 %d 6 minecraft:hopper{Items:[{Slot:0b,id:"minecraft:raw_copper",Count:9b}]}' % (Y + 1))
        s.cmd('setblock 2 %d 6 minecraft:hopper' % (Y - 1))
        hashes = []
        for _ in range(6):
            s.cmd('tick step 350')
            time.sleep(25)
            hashes.append(s.ask('sleep hash 0 %d 0 15 %d 15' % (Y - 1, Y + 2), r'region hash (\w+) \(block entities (\d+)', 60).group(1))
        out['furnaces'] = ' '.join(hashes)
        for _ in range(40):
            s.cmd('summon experience_orb 20 %d 20 {Value:3}' % (Y + 1))
        s.cmd('tick step 100')
        time.sleep(15)
        m = s.ask('execute if entity @e[type=experience_orb]', r'Test (?:passed, count: (\d+)|failed)', 60)
        out['orbs'] = int(m.group(1) or 0)
        applied = {w: any(w in line and 'into' in line for line in s.lines) for w in ('FastFurnace', 'Clumps', 'NoSpawnChunks')}
        out['errors'] = len(s.errors())
    print('%-3s mixins applied: %s' % (mode, applied))
    for k, v in out.items():
        print('    %-20s %s' % (k, v))
    if any(v != (mode == 'on') for v in applied.values()):
        raise SystemExit('the switches did not do what they say')
    return out


off, on = run('off'), run('on')
same_furnaces = off['furnaces'] == on['furnaces']
progressed = len(set(off['furnaces'].split())) > 1
print('furnaces %s (contents changed between samples: %s)' % ('EXACT' if same_furnaces else 'DIFFERENT', progressed))
print('orbs off %d, on %d' % (off['orbs'], on['orbs']))
print('far spawn chunk loaded: off %s, on %s' % (off['spawn chunk loaded'], on['spawn chunk loaded']))
ok = same_furnaces and progressed and on['orbs'] < off['orbs'] and off['spawn chunk loaded'] == 'passed' and on['spawn chunk loaded'] == 'failed'
print('PASS' if ok else 'CHECK')
sys.exit(0 if ok else 1)
