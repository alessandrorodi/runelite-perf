# compare: origin/main (a58514c7a) vs exp/shape-rasterizer (dda5185d3)

2026-12-27 18:37 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `b7201625e3ef`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| TileMarkers.run[moving=false,tiles=40] | 376.3 us/op | 361.9 us/op | 1.040x | 0.948 to 1.141 | 42.1 KB → 39.1 KB | inconclusive |
| TileMarkers.run[moving=true,tiles=40] | 1956 us/op | 1399 us/op | 1.397x | 1.299 to 1.503 | 16.4 KB → 117.9 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
