# aa: 188cf9ea3 vs 188cf9ea3

2026-12-27 22:48 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `923fb8bbe8e9`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| OverlayRendering.run[overlays=100,throwing=0] | 488.4 us/op | 486.5 us/op | 1.004x | 0.994 to 1.013 | 61.1 KB → 61.1 KB | same |
| OverlayRendering.run[overlays=100,throwing=5] | 493.1 us/op | 496.4 us/op | 0.993x | 0.974 to 1.013 | 64.6 KB → 64.6 KB | same |
| OverlayRendering.run[overlays=20,throwing=0] | 98.68 us/op | 98.94 us/op | 0.997x | 0.976 to 1.019 | 13.4 KB → 13.5 KB | same |
| OverlayRendering.run[overlays=20,throwing=5] | 110.5 us/op | 106 us/op | 1.040x | 0.953 to 1.134 | 16.9 KB → 16.9 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
