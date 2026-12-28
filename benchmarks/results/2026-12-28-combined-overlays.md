# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 01:59 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| MenuTags.run[entries=100] | 16.18 us/op | 3.733 us/op | 4.334x | 4.150 to 4.526 | 60.8 KB → 10.1 KB | faster |
| MenuTags.run[entries=14] | 2.263 us/op | 0.5427 us/op | 4.161x | 3.720 to 4.653 | 8.2 KB → 1.4 KB | faster |
| NameMatching.run[names=100,patterns=50] | 2426 us/op | 261.4 us/op | 9.284x | 8.992 to 9.585 | 8.1 MB → 21.9 KB | faster |
| NameMatching.run[names=100,patterns=5] | 281.2 us/op | 34.27 us/op | 8.206x | 7.943 to 8.477 | 962.0 KB → 21.9 KB | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 291.1 us/op | 153.5 us/op | 1.897x | 1.862 to 1.932 | 35.0 KB → 10.3 KB | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 332.5 us/op | 132 us/op | 2.521x | 2.437 to 2.607 | 35.0 KB → 10.4 KB | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 290.2 us/op | 152.2 us/op | 1.907x | 1.862 to 1.953 | 34.4 KB → 11.9 KB | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 329.4 us/op | 134.8 us/op | 2.444x | 2.319 to 2.575 | 34.2 KB → 9.4 KB | faster |
| TileMarkers.run[moving=false,tiles=40] | 1468 us/op | 240.4 us/op | 6.108x | 5.931 to 6.290 | 10.6 KB → 8.9 KB | faster |
| TileMarkers.run[moving=true,tiles=40] | 1333 us/op | 745.9 us/op | 1.787x | 1.719 to 1.858 | 10.6 KB → 35.3 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
