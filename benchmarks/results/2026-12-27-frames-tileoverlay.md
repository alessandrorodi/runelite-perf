# compare: 188cf9ea3 vs 7fcdc4682

2026-12-27 22:18 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| TileOverlay.run[tiles=10] | 363.8 us/op | 258.3 us/op | 1.406x | 1.298 to 1.522 | 1.9 KB → 24.6 KB | faster |
| TileOverlay.run[tiles=200] | 6962 us/op | 5020 us/op | 1.385x | 1.308 to 1.467 | 31.7 KB → 798.3 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
