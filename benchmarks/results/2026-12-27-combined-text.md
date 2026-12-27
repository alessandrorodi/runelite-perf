# compare: 188cf9ea3 vs a58514c7a

2026-12-27 20:33 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| IconOutline.run[size=36] | 27.98 us/op | 28.69 us/op | 0.975x | 0.844 to 1.126 | 22.2 KB → 22.2 KB | inconclusive |
| ItemLookups.run[count=1000] | 8.035 us/op | 8.202 us/op | 0.986x | 0.815 to 1.191 | 31.1 KB → 31.1 KB | inconclusive |
| Quantities.run[count=100] | 89.25 us/op | 86.28 us/op | 1.033x | 0.915 to 1.166 | 64.1 KB → 64.1 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
