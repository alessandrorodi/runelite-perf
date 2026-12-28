# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 03:41 UTC, profile `standard`, 10 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| MenuTags.run[entries=100] | 0 to 0.1 | 45.63 us/op | 6.288 us/op | 7.191x | 6.536 to 7.912 | faster |
| MenuTags.run[entries=100] | 0.1 to 0.2 | 33.68 us/op | 6.599 us/op | 5.101x | 4.945 to 5.262 | faster |
| MenuTags.run[entries=100] | 0.2 to 0.5 | 30.29 us/op | 6.044 us/op | 5.008x | 4.836 to 5.187 | faster |
| MenuTags.run[entries=100] | 0.5 to 1 | 17.39 us/op | 3.826 us/op | 4.539x | 4.351 to 4.735 | faster |
| MenuTags.run[entries=100] | 1 to 2 | 17.35 us/op | 3.82 us/op | 4.534x | 4.329 to 4.749 | faster |
| MenuTags.run[entries=100] | 2 to 4 | 17.07 us/op | 3.823 us/op | 4.461x | 4.303 to 4.624 | faster |
| MenuTags.run[entries=14] | 0 to 0.1 | 6.28 us/op | 0.8917 us/op | 7.024x | 6.638 to 7.433 | faster |
| MenuTags.run[entries=14] | 0.1 to 0.2 | 4.93 us/op | 0.9581 us/op | 5.139x | 4.938 to 5.349 | faster |
| MenuTags.run[entries=14] | 0.2 to 0.5 | 4.48 us/op | 0.9223 us/op | 4.853x | 4.693 to 5.019 | faster |
| MenuTags.run[entries=14] | 0.5 to 1 | 2.365 us/op | 0.5655 us/op | 4.177x | 4.021 to 4.339 | faster |
| MenuTags.run[entries=14] | 1 to 2 | 2.357 us/op | 0.5646 us/op | 4.168x | 4.015 to 4.327 | faster |
| MenuTags.run[entries=14] | 2 to 4 | 2.37 us/op | 0.5643 us/op | 4.194x | 4.030 to 4.364 | faster |
| NameMatching.run[names=100,patterns=50] | 0 to 0.1 | 1.027e+04 us/op | 337.2 us/op | 29.370x | 23.574 to 36.591 | faster |
| NameMatching.run[names=100,patterns=50] | 0.1 to 0.2 | 4573 us/op | 270.7 us/op | 16.898x | 16.464 to 17.344 | faster |
| NameMatching.run[names=100,patterns=50] | 0.2 to 0.5 | 4192 us/op | 266.9 us/op | 15.703x | 15.291 to 16.126 | faster |
| NameMatching.run[names=100,patterns=50] | 0.5 to 1 | 2508 us/op | 279.4 us/op | 8.990x | 8.448 to 9.566 | faster |
| NameMatching.run[names=100,patterns=50] | 1 to 2 | 2503 us/op | 276.8 us/op | 9.053x | 8.646 to 9.479 | faster |
| NameMatching.run[names=100,patterns=50] | 2 to 4 | 2507 us/op | 271.5 us/op | 9.248x | 8.801 to 9.717 | faster |
| NameMatching.run[names=100,patterns=5] | 0 to 0.1 | 1638 us/op | 51.32 us/op | 29.485x | 21.904 to 39.690 | faster |
| NameMatching.run[names=100,patterns=5] | 0.1 to 0.2 | 745.8 us/op | 33.51 us/op | 21.107x | 16.559 to 26.904 | faster |
| NameMatching.run[names=100,patterns=5] | 0.2 to 0.5 | 544.1 us/op | 38.66 us/op | 13.996x | 12.893 to 15.192 | faster |
| NameMatching.run[names=100,patterns=5] | 0.5 to 1 | 306 us/op | 39.37 us/op | 7.761x | 7.288 to 8.266 | faster |
| NameMatching.run[names=100,patterns=5] | 1 to 2 | 296.9 us/op | 37.08 us/op | 8.020x | 7.677 to 8.378 | faster |
| NameMatching.run[names=100,patterns=5] | 2 to 4 | 296.2 us/op | 34.66 us/op | 8.548x | 8.348 to 8.752 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0 to 0.1 | 466.8 us/op | 314.4 us/op | 1.487x | 1.432 to 1.545 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0.1 to 0.2 | 358.9 us/op | 197.3 us/op | 1.803x | 1.638 to 1.985 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0.2 to 0.5 | 315.1 us/op | 170.4 us/op | 1.849x | 1.812 to 1.887 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 0.5 to 1 | 288.5 us/op | 158.6 us/op | 1.819x | 1.799 to 1.838 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 1 to 2 | 293.6 us/op | 149.2 us/op | 1.967x | 1.952 to 1.982 | faster |
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 2 to 4 | 296.7 us/op | 153.1 us/op | 1.937x | 1.897 to 1.979 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0 to 0.1 | 522.1 us/op | 289.7 us/op | 1.802x | 1.679 to 1.933 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0.1 to 0.2 | 387 us/op | 173 us/op | 2.239x | 2.124 to 2.360 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0.2 to 0.5 | 363 us/op | 151.5 us/op | 2.397x | 2.323 to 2.473 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 0.5 to 1 | 328.4 us/op | 140.7 us/op | 2.337x | 2.254 to 2.425 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 1 to 2 | 339.8 us/op | 133 us/op | 2.557x | 2.493 to 2.622 | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 2 to 4 | 339 us/op | 134.3 us/op | 2.525x | 2.496 to 2.556 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0 to 0.1 | 472 us/op | 340.6 us/op | 1.390x | 1.272 to 1.518 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.1 to 0.2 | 347.5 us/op | 204.5 us/op | 1.700x | 1.653 to 1.749 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.2 to 0.5 | 319.5 us/op | 174.3 us/op | 1.833x | 1.798 to 1.869 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.5 to 1 | 291.1 us/op | 162.3 us/op | 1.794x | 1.760 to 1.828 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 1 to 2 | 293.1 us/op | 151.4 us/op | 1.937x | 1.889 to 1.986 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 2 to 4 | 295.9 us/op | 152.8 us/op | 1.937x | 1.890 to 1.986 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0 to 0.1 | 526.4 us/op | 305.8 us/op | 1.723x | 1.640 to 1.810 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.1 to 0.2 | 410.7 us/op | 179 us/op | 2.287x | 2.183 to 2.396 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.2 to 0.5 | 383.4 us/op | 150.9 us/op | 2.534x | 2.370 to 2.709 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.5 to 1 | 331.1 us/op | 136.6 us/op | 2.425x | 2.305 to 2.551 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 1 to 2 | 333.4 us/op | 128.6 us/op | 2.594x | 2.512 to 2.678 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 2 to 4 | 339.4 us/op | 131.2 us/op | 2.586x | 2.504 to 2.671 | faster |
| TileMarkers.run[moving=false,tiles=40] | 0 to 0.1 | 7761 us/op | 1116 us/op | 7.035x | 6.077 to 8.144 | faster |
| TileMarkers.run[moving=false,tiles=40] | 0.1 to 0.2 | 4838 us/op | 337.2 us/op | 13.064x | 9.569 to 17.836 | faster |
| TileMarkers.run[moving=false,tiles=40] | 0.2 to 0.5 | 2721 us/op | 279.9 us/op | 8.973x | 6.730 to 11.962 | faster |
| TileMarkers.run[moving=false,tiles=40] | 0.5 to 1 | 1586 us/op | 253.6 us/op | 6.247x | 6.090 to 6.408 | faster |
| TileMarkers.run[moving=false,tiles=40] | 1 to 2 | 1562 us/op | 252.9 us/op | 6.177x | 6.049 to 6.308 | faster |
| TileMarkers.run[moving=false,tiles=40] | 2 to 4 | 1535 us/op | 248.5 us/op | 6.177x | 6.112 to 6.243 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0 to 0.1 | 6826 us/op | 3330 us/op | 2.035x | 1.823 to 2.272 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0.1 to 0.2 | 4006 us/op | 1070 us/op | 3.634x | 3.108 to 4.249 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0.2 to 0.5 | 3250 us/op | 954.3 us/op | 2.867x | 1.975 to 4.163 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0.5 to 1 | 1492 us/op | 817.5 us/op | 1.827x | 1.736 to 1.922 | faster |
| TileMarkers.run[moving=true,tiles=40] | 1 to 2 | 1396 us/op | 769 us/op | 1.816x | 1.784 to 1.849 | faster |
| TileMarkers.run[moving=true,tiles=40] | 2 to 4 | 1409 us/op | 751.4 us/op | 1.875x | 1.843 to 1.907 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
