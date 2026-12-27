# compare: 188cf9ea3 vs 7fcdc4682

2026-12-27 22:27 UTC, profile `standard`, 10 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| TilePolys.run[tiles=100] | 17.66 us/op | 17.45 us/op | 1.012x | 1.000 to 1.024 | 9.4 KB → 9.4 KB | same |

These are synthetic, offline measurements. They do not establish in-game FPS.
