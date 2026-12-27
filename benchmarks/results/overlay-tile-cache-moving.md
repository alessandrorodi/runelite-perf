# compare: 188cf9ea3 vs exp/overlay-tile-cache (e4a3916d0)

2026-12-27 17:27 UTC, profile `standard`, 20 JVMs per variant, slice `core`, harness `e1589f8c20b9`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| TileMarkers.run[moving=true,tiles=40] | 2898 us/op | 2861 us/op | 1.013x | 0.954 to 1.076 | 10.6 KB → 16.4 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
