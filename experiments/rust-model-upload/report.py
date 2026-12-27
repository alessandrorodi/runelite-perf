#!/usr/bin/env python3
"""Summarises results/raw into results/report.md. Each round is one fresh JVM per variant, and is one sample."""
import glob, json, math, os, statistics as st

here = os.path.dirname(os.path.abspath(__file__))
T = {2: 12.706, 3: 4.303, 4: 3.182, 5: 2.776, 6: 2.571, 7: 2.447, 8: 2.365, 10: 2.262}  # 95%, by sample count
time, boundary = {}, {}
for path in sorted(glob.glob(here + '/results/raw/*.json')):
    build, n = os.path.basename(path)[:-5].rsplit('-', 1)
    for b in json.load(open(path)):
        value = st.median(x for f in b['primaryMetric']['rawData'] for x in f)
        name = b['benchmark'].split('.')[-1]
        if name != 'upload':
            boundary.setdefault(name, []).append(value)
            continue
        p = b['params']
        impl = p['impl'] if build == 'v3' else 'portable'
        time.setdefault((p['mode'], p['shape']), {}).setdefault(impl, {})[int(n)] = value

def ratio(a, b):
    """Geometric mean of the paired per-round ratios a/b, with a 95% t interval."""
    logs = [math.log(a[r] / b[r]) for r in sorted(a.keys() & b.keys())]
    half = T[len(logs)] * st.stdev(logs) / math.sqrt(len(logs))
    return '%.2fx (%.2f to %.2f)' % tuple(math.exp(st.mean(logs) + d) for d in (0, -half, half))

impls = ['upstream', 'staged', 'portable', 'pin', 'copy', 'unchecked', 'ceiling']
out = ['Median of the per-round medians, in ns per input face.', '',
       '| Mode | Faces per model / textured | ' + ' | '.join(impls) + ' |', '|---|---|' + '--:|' * len(impls)]
for (mode, shape), v in time.items():
    faces = int(shape.split('/')[0]) * 200
    out.append(f'| {mode} | {shape} | ' + ' | '.join('%.1f' % (st.median(v[i].values()) * 1000 / faces) for i in impls) + ' |')
out += ['', 'Speedup, above 1 means the second one is faster. 95% interval over rounds.', '',
        '| Mode | Faces / textured | upstream to staged Java | upstream to Rust (pin) | staged Java to Rust (pin) | staged Java to ceiling |', '|---|---|--:|--:|--:|--:|']
for (mode, shape), v in time.items():
    pairs = [('upstream', 'staged'), ('upstream', 'pin'), ('staged', 'pin'), ('staged', 'ceiling')]
    out.append(f'| {mode} | {shape} | ' + ' | '.join(ratio(v[a], v[b]) for a, b in pairs) + ' |')
out += [''] + [f'- `{k}`: median {st.median(v):.0f} ns per call ({min(v):.0f} to {max(v):.0f})' for k, v in boundary.items()]
text = '\n'.join(out) + '\n'
open(here + '/results/report.md', 'w').write(text)
print(text)
