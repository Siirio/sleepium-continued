"""Structure plans (every piece of every structure start) around several places, vanilla against
lab.merged.structurelayout, on a fixed seed. The blocks themselves differ between two vanilla runs (placement order),
the plans do not.
    python tools/layout_exactness.py [--chunks 48]"""
import argparse
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from server import Server, RUN  # noqa: E402

ap = argparse.ArgumentParser()
ap.add_argument('--chunks', type=int, default=48)
ap.add_argument('--seed', default='20261104')
a = ap.parse_args()
SPOTS = [(0, 0), (6000, 6000), (-9000, 4000), (14000, -11000)]
props = {'level-type': 'minecraft\:normal', 'generator-settings': '{}', 'level-seed': a.seed}

out = {}
for mode in ('off', 'off again', 'on'):
    jvm = ['-Dlab.merged.structurelayout=%s' % ('true' if mode == 'on' else 'false'), '-Dmixin.debug.verbose=true']
    log = os.path.join(RUN, 'layout-%s.log' % mode.replace(' ', '-'))
    with Server(jvm, props, log) as s:
        s.wait_for(r'Done \(', 900)
        s.cmd('tick freeze')
        t0 = time.time()
        out[mode] = [s.ask('execute positioned %d 64 %d run sleep layout %d' % (x, z, a.chunks), r'(layout hash \w+ \([^)]*\))', 900).group(1)
                     for x, z in SPOTS]
        applied = any('StructureLayout' in line and 'into' in line for line in s.lines)
        print('%-9s mixin applied: %s, %.0f s' % (mode, applied, time.time() - t0), flush=True)
        for (x, z), r in zip(SPOTS, out[mode]):
            print('   %7d %7d  %s' % (x, z, r))
    if applied != (mode == 'on'):
        raise SystemExit('the switch did not do what it says')
if out['off'] != out['off again']:
    print('NOT COMPARABLE: two vanilla runs differ')
    sys.exit(2)
print('EXACT' if out['off'] == out['on'] else 'DIFFERENT')
sys.exit(0 if out['off'] == out['on'] else 1)
