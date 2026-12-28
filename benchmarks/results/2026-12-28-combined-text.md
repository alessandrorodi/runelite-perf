# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 02:54 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| IconOutline.run[size=36] | 26.16 us/op | 25.71 us/op | 1.016x | 0.945 to 1.092 | 22.1 KB → 22.2 KB | inconclusive |
| ItemLookups.run[count=1000] | 7.256 us/op | 6.789 us/op | 1.062x | 0.921 to 1.224 | 31.1 KB → 31.1 KB | inconclusive |
| Quantities.run[count=100] | 81.97 us/op | 82.01 us/op | 0.999x | 0.980 to 1.019 | 64.1 KB → 64.1 KB | same |

These are synthetic, offline measurements. They do not establish in-game FPS.
