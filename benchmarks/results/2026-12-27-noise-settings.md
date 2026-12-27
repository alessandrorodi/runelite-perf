# aa: 188cf9ea3 vs 188cf9ea3

2026-12-27 22:44 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `923fb8bbe8e9`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ConfigReads.run[changing=false,settings=256] | 74.57 us/op | 74.63 us/op | 0.999x | 0.945 to 1.056 | 68.1 KB → 72.1 KB | inconclusive |
| ConfigReads.run[changing=false,settings=512] | 369.8 us/op | 355.2 us/op | 1.040x | 0.967 to 1.118 | 225.0 KB → 225.0 KB | inconclusive |
| ConfigReads.run[changing=false,settings=64] | 3.597 us/op | 3.688 us/op | 0.971x | 0.844 to 1.118 | 1.8 KB → 1.8 KB | inconclusive |
| ConfigReads.run[changing=true,settings=256] | 120.1 us/op | 112 us/op | 1.067x | 0.941 to 1.209 | 102.2 KB → 102.2 KB | inconclusive |
| ConfigReads.run[changing=true,settings=512] | 379.9 us/op | 347 us/op | 1.087x | 0.934 to 1.264 | 217.2 KB → 217.2 KB | inconclusive |
| ConfigReads.run[changing=true,settings=64] | 27.11 us/op | 27.56 us/op | 0.987x | 0.856 to 1.138 | 27.7 KB → 27.7 KB | inconclusive |
| ConfigReadsThreaded.run[settings=256] | 276.1 us/op | 257.3 us/op | 1.073x | 1.005 to 1.144 | 31.7 KB → 30.9 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
