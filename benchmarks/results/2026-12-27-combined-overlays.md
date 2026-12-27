# compare: 188cf9ea3 vs a58514c7a

2026-12-27 19:11 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| NameMatching.run[names=100,patterns=50] | 2513 us/op | 312.1 us/op | 8.049x | 7.681 to 8.436 | 8.0 MB → 53.2 KB | faster |
| NameMatching.run[names=100,patterns=5] | 306.4 us/op | 48.39 us/op | 6.317x | 5.644 to 7.069 | 962.0 KB → 51.3 KB | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 293.5 us/op | 222.9 us/op | 1.317x | 1.246 to 1.392 | 34.9 KB → 37.9 KB | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 342.1 us/op | 187 us/op | 1.830x | 1.791 to 1.870 | 34.9 KB → 37.8 KB | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 296.6 us/op | 219.9 us/op | 1.349x | 1.310 to 1.389 | 34.2 KB → 37.2 KB | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 343.4 us/op | 189.7 us/op | 1.811x | 1.680 to 1.953 | 34.2 KB → 37.2 KB | faster |
| TileMarkers.run[moving=false,tiles=40] | 1518 us/op | 279.3 us/op | 5.437x | 5.250 to 5.631 | 10.6 KB → 42.1 KB | faster |
| TileMarkers.run[moving=true,tiles=40] | 1379 us/op | 1453 us/op | 0.950x | 0.886 to 1.020 | 10.6 KB → 16.3 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
