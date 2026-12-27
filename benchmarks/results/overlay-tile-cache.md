# compare: 188cf9ea3 vs exp/overlay-tile-cache (e4a3916d0)

2026-12-27 17:22 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `e1589f8c20b9`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| TileMarkers.run[moving=false,tiles=40] | 2986 us/op | 568.1 us/op | 5.269x | 4.533 to 6.125 | 10.6 KB → 43.3 KB | faster |
| TileMarkers.run[moving=true,tiles=40] | 2481 us/op | 2865 us/op | 0.855x | 0.710 to 1.029 | 10.6 KB → 16.9 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
