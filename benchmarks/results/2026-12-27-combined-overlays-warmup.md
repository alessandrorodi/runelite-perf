# compare: 188cf9ea3 vs a58514c7a

2026-12-27 19:59 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| NameMatching.run[names=100,patterns=50] | 0 to 0.1 | 1.354e+04 us/op | 498 us/op | 26.867x | 20.258 to 35.631 | faster |
| NameMatching.run[names=100,patterns=50] | 0.1 to 0.2 | 5049 us/op | 346.2 us/op | 14.867x | 9.156 to 24.141 | faster |
| NameMatching.run[names=100,patterns=50] | 0.2 to 0.5 | 4713 us/op | 357.1 us/op | 13.243x | 9.691 to 18.098 | faster |
| NameMatching.run[names=100,patterns=50] | 0.5 to 1 | 3078 us/op | 348 us/op | 8.732x | 6.006 to 12.696 | faster |
| NameMatching.run[names=100,patterns=50] | 1 to 2 | 2687 us/op | 345.4 us/op | 7.818x | 6.414 to 9.529 | faster |
| NameMatching.run[names=100,patterns=50] | 2 to 4 | 2745 us/op | 351 us/op | 7.844x | 6.246 to 9.850 | faster |
| NameMatching.run[names=100,patterns=5] | 0 to 0.1 | 1966 us/op | 106.1 us/op | 17.670x | 9.132 to 34.192 | faster |
| NameMatching.run[names=100,patterns=5] | 0.1 to 0.2 | 801.5 us/op | 54.52 us/op | 14.032x | 9.671 to 20.359 | faster |
| NameMatching.run[names=100,patterns=5] | 0.2 to 0.5 | 556.9 us/op | 71.85 us/op | 7.785x | 6.291 to 9.633 | faster |
| NameMatching.run[names=100,patterns=5] | 0.5 to 1 | 348.7 us/op | 65.14 us/op | 5.268x | 4.147 to 6.693 | faster |
| NameMatching.run[names=100,patterns=5] | 1 to 2 | 318.1 us/op | 49.48 us/op | 6.409x | 5.485 to 7.490 | faster |
| NameMatching.run[names=100,patterns=5] | 2 to 4 | 331.1 us/op | 49.89 us/op | 6.574x | 5.294 to 8.163 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0 to 0.1 | 647 us/op | 468.4 us/op | 1.332x | 0.875 to 2.026 | inconclusive |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0.1 to 0.2 | 404 us/op | 278.9 us/op | 1.423x | 1.144 to 1.771 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0.2 to 0.5 | 357.1 us/op | 248.3 us/op | 1.424x | 1.225 to 1.655 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0.5 to 1 | 319.8 us/op | 221 us/op | 1.443x | 1.190 to 1.749 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 1 to 2 | 352.7 us/op | 243.5 us/op | 1.436x | 1.048 to 1.966 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 2 to 4 | 330.8 us/op | 236.9 us/op | 1.386x | 1.069 to 1.795 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0 to 0.1 | 571.8 us/op | 492.1 us/op | 1.178x | 0.920 to 1.510 | inconclusive |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0.1 to 0.2 | 439 us/op | 309.6 us/op | 1.418x | 1.066 to 1.886 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0.2 to 0.5 | 388.9 us/op | 226.9 us/op | 1.714x | 1.375 to 2.138 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0.5 to 1 | 342.6 us/op | 206.2 us/op | 1.664x | 1.491 to 1.857 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 1 to 2 | 356.4 us/op | 219.7 us/op | 1.628x | 1.330 to 1.993 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 2 to 4 | 386.2 us/op | 199.3 us/op | 1.919x | 1.582 to 2.328 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0 to 0.1 | 564.6 us/op | 472.2 us/op | 1.177x | 0.980 to 1.413 | inconclusive |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.1 to 0.2 | 384.3 us/op | 278.1 us/op | 1.370x | 1.169 to 1.605 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.2 to 0.5 | 336.8 us/op | 247.6 us/op | 1.359x | 1.315 to 1.405 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.5 to 1 | 307.2 us/op | 216.3 us/op | 1.414x | 1.240 to 1.612 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 1 to 2 | 307.1 us/op | 233.3 us/op | 1.315x | 1.197 to 1.445 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 2 to 4 | 318.5 us/op | 228.8 us/op | 1.390x | 1.284 to 1.504 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0 to 0.1 | 617.4 us/op | 459.6 us/op | 1.339x | 0.830 to 2.159 | inconclusive |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.1 to 0.2 | 417.8 us/op | 249.7 us/op | 1.661x | 1.338 to 2.063 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.2 to 0.5 | 393.9 us/op | 217.7 us/op | 1.798x | 1.442 to 2.242 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.5 to 1 | 347.1 us/op | 203.3 us/op | 1.710x | 1.491 to 1.962 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 1 to 2 | 341.3 us/op | 211.2 us/op | 1.616x | 1.486 to 1.758 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 2 to 4 | 387.9 us/op | 210.9 us/op | 1.826x | 1.356 to 2.461 | faster |
| TileMarkers.run[moving=false,tiles=40] | 0 to 0.1 | 1.121e+04 us/op | 9470 us/op | 1.477x | 0.497 to 4.390 | inconclusive |
| TileMarkers.run[moving=false,tiles=40] | 0.1 to 0.2 | 4400 us/op | 442.5 us/op | 9.516x | 5.398 to 16.777 | faster |
| TileMarkers.run[moving=false,tiles=40] | 0.2 to 0.5 | 3036 us/op | 307 us/op | 8.498x | 4.269 to 16.919 | faster |
| TileMarkers.run[moving=false,tiles=40] | 0.5 to 1 | 1727 us/op | 267.1 us/op | 6.377x | 5.151 to 7.894 | faster |
| TileMarkers.run[moving=false,tiles=40] | 1 to 2 | 1652 us/op | 277.1 us/op | 5.948x | 5.467 to 6.471 | faster |
| TileMarkers.run[moving=false,tiles=40] | 2 to 4 | 1647 us/op | 298.7 us/op | 5.513x | 4.942 to 6.150 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0 to 0.1 | 6771 us/op | 1.171e+04 us/op | 0.618x | 0.357 to 1.069 | inconclusive |
| TileMarkers.run[moving=true,tiles=40] | 0.1 to 0.2 | 4344 us/op | 4188 us/op | 1.048x | 0.772 to 1.423 | inconclusive |
| TileMarkers.run[moving=true,tiles=40] | 0.2 to 0.5 | 2549 us/op | 4403 us/op | 0.630x | 0.354 to 1.121 | inconclusive |
| TileMarkers.run[moving=true,tiles=40] | 0.5 to 1 | 1529 us/op | 1777 us/op | 0.873x | 0.748 to 1.019 | inconclusive |
| TileMarkers.run[moving=true,tiles=40] | 1 to 2 | 1399 us/op | 1557 us/op | 0.905x | 0.789 to 1.038 | inconclusive |
| TileMarkers.run[moving=true,tiles=40] | 2 to 4 | 1437 us/op | 1597 us/op | 0.908x | 0.759 to 1.087 | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
