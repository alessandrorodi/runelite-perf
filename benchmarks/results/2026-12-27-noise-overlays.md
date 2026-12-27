# aa: 188cf9ea3 vs 188cf9ea3

2026-12-27 21:00 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| NameMatching.run[names=100,patterns=50] | 2522 us/op | 2534 us/op | 0.996x | 0.928 to 1.069 | 8.1 MB → 8.0 MB | inconclusive |
| NameMatching.run[names=100,patterns=5] | 298.8 us/op | 294 us/op | 1.016x | 0.961 to 1.074 | 963.8 KB → 964.2 KB | inconclusive |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 296 us/op | 304.4 us/op | 0.973x | 0.911 to 1.040 | 34.8 KB → 35.0 KB | inconclusive |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 338.5 us/op | 332 us/op | 1.020x | 0.994 to 1.047 | 35.0 KB → 35.0 KB | inconclusive |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 292.5 us/op | 293.5 us/op | 0.996x | 0.971 to 1.022 | 34.3 KB → 34.3 KB | same |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 338.4 us/op | 340.3 us/op | 0.995x | 0.958 to 1.034 | 34.2 KB → 34.2 KB | inconclusive |
| TileMarkers.run[moving=false,tiles=40] | 1527 us/op | 1513 us/op | 1.009x | 0.985 to 1.034 | 10.6 KB → 10.6 KB | inconclusive |
| TileMarkers.run[moving=true,tiles=40] | 1392 us/op | 1383 us/op | 1.007x | 0.996 to 1.018 | 10.6 KB → 10.6 KB | same |

These are synthetic, offline measurements. They do not establish in-game FPS.
