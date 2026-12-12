"""Biome and structure search: the same /locate questions asked from many places, vanilla's search against the climate
filter (lab.merged.biomesearch), on a fixed seed. Equal answers: the filter passed over nothing vanilla would have found.
    python tools/locate_exactness.py [--spots 6] [--original <folder>]
With MC_MODS=<folder> the mods there (world generators) take part. With --original <folder with the biomespy jar> a
third run has that mod instead of our filter, to show what the mod itself passes over."""
import argparse
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from server import Server, RUN  # noqa: E402

ap = argparse.ArgumentParser()
ap.add_argument('--spots', type=int, default=6)
ap.add_argument('--seed', default='20261104')
ap.add_argument('--original', default='')
a = ap.parse_args()

STRUCTURES = ['#minecraft:village', 'minecraft:pillager_outpost', 'minecraft:desert_pyramid', 'minecraft:jungle_pyramid',
              'minecraft:igloo', 'minecraft:swamp_hut', 'minecraft:mansion', 'minecraft:ruined_portal_mountain',
              'minecraft:ancient_city', 'minecraft:monument']
BIOMES = ['minecraft:jungle', 'minecraft:badlands', 'minecraft:mushroom_fields', 'minecraft:ice_spikes', 'minecraft:cherry_grove',
          'minecraft:deep_dark', 'minecraft:mangrove_swamp', 'minecraft:desert']
SPOTS = [(0, 0), (5000, 5000), (-7000, 3000), (12000, -9000), (-15000, -15000), (30000, 100), (800, -20000), (-40000, 25000)]
ANSWER = r'(The nearest \S+( \(\S+\))? is at \[[^\]]*\]|Could not find \S+ \S+ of type \S+[^\n]*)'
props = {'level-type': 'minecraft\\:normal', 'generator-settings': '{}', 'level-seed': a.seed}

out, spent = {}, {}
for mode in ('off', 'on') + (('mod',) if a.original else ()):
    if mode == 'mod':
        os.environ['MC_MODS'] = os.path.abspath(a.original)
    jvm = ['-Dlab.merged.biomesearch=%s' % ('true' if mode == 'on' else 'false'), '-Dmixin.debug.verbose=true']
    log = os.path.join(RUN, 'locate-%s.log' % mode)
    with Server(jvm, props, log) as s:
        s.wait_for(r'Done \(', 900)
        s.cmd('tick freeze')
        answers = []
        t0 = time.time()
        for x, z in SPOTS[:a.spots]:
            for kind, ids in (('structure', STRUCTURES), ('biome', BIOMES)):
                for what in ids:
                    m = s.ask('execute positioned %d 64 %d run locate %s %s' % (x, z, kind, what), ANSWER, 600)
                    answers.append(((x, z), what, m.group(1)))
        spent[mode] = time.time() - t0
        applied = any('Mixing BiomeSearchStructureMixin' in line and 'sleepium' in line for line in s.lines)
        loaded = any('biomespy' in line for line in s.lines)
    out[mode] = answers
    found = sum('is at' in r[2] for r in answers)
    print('%-3s mixin applied: %s, %d questions, %d found, %.1f s' % (mode, applied, len(answers), found, spent[mode]), flush=True)
    if applied != (mode == 'on'):
        raise SystemExit('the switch did not do what it says')
    if mode == 'mod' and not loaded:
        raise SystemExit('the original mod did not load')


def report(name, mode):
    diff = [(x, y) for x, y in zip(out['off'], out[mode]) if x != y]
    for off, on in diff[:30]:
        print('differs at %s %s:' % (off[0], off[1]))
        print('  vanilla  %s' % off[2])
        print('  %-8s %s' % (name, on[2]))
    print('%s: %s' % (name, 'EXACT' if not diff else 'DIFFERENT: %d of %d answers' % (len(diff), len(out['off']))))
    return diff


diff = report('filtered', 'on')
if a.original:
    report('the mod', 'mod')
sys.exit(1 if diff else 0)
