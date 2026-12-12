"""Redstone exactness: the same circuits built and switched on a frozen flat world, vanilla's wire update against the
network update (lab.merged.alternatecurrent); the blocks hashed after every switch. Dust lines, a dust sheet, repeaters,
torch inverters, comparators and pistons. Equal hashes: the same lamps lit, the same dust power, the same blocks moved.
With --original <folder with the alternate_current jar> a third run has that mod instead of our copy: our copy must give
the same states as the mod it was copied from, whatever vanilla gives. The released 1.7.0 jar names no mixin config, so
the folder holds a copy with that manifest line added (MixinConfigs: alternate-current.mixins.json).
    python tools/redstone_exactness.py [--toggles 8] [--original <folder>]"""
import argparse
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from server import Server, RUN  # noqa: E402

ap = argparse.ArgumentParser()
ap.add_argument('--toggles', type=int, default=8)
ap.add_argument('--original', default='')
a = ap.parse_args()
Y = -60   # the flat world's first free layer

build = ['forceload add 0 0 63 63']
# ten dust lines with a lamp at the end, fed from one cross line
for i in range(10):
    x = 2 + 2 * i
    build += ['fill %d %d 2 %d %d 14 redstone_wire' % (x, Y, x, Y), 'setblock %d %d 15 redstone_lamp' % (x, Y)]
build += ['fill 2 %d 1 20 %d 1 redstone_wire' % (Y, Y)]
# a dust sheet with lamps along its far edge
build += ['fill 26 %d 2 40 %d 16 redstone_wire' % (Y, Y), 'fill 41 %d 2 41 %d 16 redstone_lamp' % (Y, Y)]
# repeater lines with every delay
for d in range(1, 5):
    z = 18 + 2 * d
    build += ['setblock 2 %d %d redstone_wire' % (Y, z), 'setblock 3 %d %d repeater[facing=west,delay=%d]' % (Y, z, d),
              'fill 4 %d %d 9 %d %d redstone_wire' % (Y, z, Y, z), 'setblock 10 %d %d repeater[facing=west,delay=%d]' % (Y, z, d),
              'setblock 11 %d %d redstone_lamp' % (Y, z)]
build += ['fill 1 %d 20 1 %d 26 redstone_wire' % (Y, Y)]
# torch inverters
for i in range(5):
    z = 32 + 3 * i
    build += ['setblock 4 %d %d stone' % (Y, z), 'setblock 5 %d %d redstone_wall_torch[facing=east]' % (Y, z),
              'fill 6 %d %d 12 %d %d redstone_wire' % (Y, z, Y, z), 'setblock 13 %d %d redstone_lamp' % (Y, z),
              'fill 2 %d %d 3 %d %d redstone_wire' % (Y, z, Y, z)]
build += ['fill 1 %d 32 1 %d 44 redstone_wire' % (Y, Y)]
# comparators, subtracting a shorter signal
for i in range(4):
    z = 32 + 4 * i
    build += ['fill 20 %d %d 26 %d %d redstone_wire' % (Y, z, Y, z), 'setblock 27 %d %d comparator[facing=west,mode=subtract]' % (Y, z),
              'fill 28 %d %d 36 %d %d redstone_wire' % (Y, z, Y, z), 'setblock 37 %d %d redstone_lamp' % (Y, z),
              'fill 27 %d %d 27 %d %d redstone_wire' % (Y, z + 1, Y, z + 2)]
build += ['fill 19 %d 32 19 %d 46 redstone_wire' % (Y, Y)]
# pistons under a dust line
for i in range(8):
    x = 44 + 2 * i
    build += ['setblock %d %d 24 sticky_piston[facing=up]' % (x, Y), 'setblock %d %d 24 stone' % (x, Y + 1)]
build += ['fill 44 %d 23 58 %d 23 redstone_wire' % (Y, Y)]

SOURCES = [(1, 1), (25, 2), (0, 22), (0, 38), (18, 32), (43, 23)]
props = {}

out = {}
for mode in ('off', 'on') + (('mod',) if a.original else ()):
    if mode == 'mod':
        os.environ['MC_MODS'] = os.path.abspath(a.original)
    jvm =['-Dlab.merged.alternatecurrent=%s' % ('true' if mode == 'on' else 'false'), '-Dmixin.debug.verbose=true']
    log = os.path.join(RUN, 'redstone-%s.log' % mode)
    with Server(jvm, props, log) as s:
        s.wait_for(r'Done \(', 600)
        s.cmd('tick freeze')
        for c in build:
            s.cmd(c)
        hashes = []

        def step(ticks):
            start = int(s.ask('time query gametime', r'The time is (\d+)').group(1))
            s.cmd('tick step %d' % ticks)
            while int(s.ask('time query gametime', r'The time is (\d+)').group(1)) < start + ticks:
                time.sleep(0.2)

        def look():
            h = s.ask('sleep hash 0 %d 0 63 %d 63' % (Y - 1, Y + 3), r'region hash (\w+)', 120)
            hashes.append(h.group(1))

        step(20)
        look()
        for t in range(a.toggles):
            for i, (x, z) in enumerate(SOURCES):
                on = (t + i) % 2 == 0
                s.cmd('setblock %d %d %d %s' % (x, Y, z, 'redstone_block' if on else 'air'))
            step(3)
            look()
            step(17)
            look()
        applied = any('Mixing AlternateCurrent' in line and 'sleepium' in line for line in s.lines)
        hooked = any('Mixing RedStoneWireBlockMixin from alternate-current' in line for line in s.lines)
        errs = s.errors()
    out[mode] = hashes
    print('%-3s our mixin applied: %s, %d states, %d distinct%s' % (mode, applied, len(hashes), len(set(hashes)),
          ', %d errors in the log' % len(errs) if errs else ''), flush=True)
    if applied != (mode == 'on'):
        raise SystemExit('the switch did not do what it says')
    if mode == 'mod' and not hooked:
        raise SystemExit('the original mod did not hook redstone: its released jar names no mixin config')


def differ(x, y):
    return [i for i, (p, q) in enumerate(zip(out[x], out[y])) if p != q]


diff = differ('off', 'on')
print('against vanilla: %s' % ('EXACT' if not diff else 'DIFFERENT at states %s' % diff))
if a.original:
    print('the original mod against vanilla: DIFFERENT at states %s' % differ('off', 'mod'))
    diff = differ('mod', 'on')
    print('our copy against the original mod: %s' % ('EXACT' if not diff else 'DIFFERENT at states %s' % diff))
sys.exit(1 if diff else 0)
