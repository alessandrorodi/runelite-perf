# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 03:26 UTC, profile `standard`, 10 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| Clickboxes.run[count=10,faces=1000] | 0 to 0.1 | 6793 us/op | 2793 us/op | 2.508x | 1.979 to 3.180 | faster |
| Clickboxes.run[count=10,faces=1000] | 0.1 to 0.2 | 3636 us/op | 1443 us/op | 2.566x | 2.005 to 3.284 | faster |
| Clickboxes.run[count=10,faces=1000] | 0.2 to 0.5 | 2743 us/op | 750.2 us/op | 3.680x | 3.321 to 4.079 | faster |
| Clickboxes.run[count=10,faces=1000] | 0.5 to 1 | 2715 us/op | 691 us/op | 3.934x | 3.726 to 4.153 | faster |
| Clickboxes.run[count=10,faces=1000] | 1 to 2 | 2797 us/op | 658 us/op | 4.262x | 4.022 to 4.516 | faster |
| Clickboxes.run[count=10,faces=1000] | 2 to 4 | 2816 us/op | 611.8 us/op | 4.612x | 4.383 to 4.853 | faster |
| Clickboxes.run[count=10,faces=200] | 0 to 0.1 | 1624 us/op | 858.7 us/op | 1.909x | 1.634 to 2.231 | faster |
| Clickboxes.run[count=10,faces=200] | 0.1 to 0.2 | 845.3 us/op | 455.7 us/op | 1.923x | 1.480 to 2.498 | faster |
| Clickboxes.run[count=10,faces=200] | 0.2 to 0.5 | 671.5 us/op | 192 us/op | 3.419x | 2.884 to 4.054 | faster |
| Clickboxes.run[count=10,faces=200] | 0.5 to 1 | 520.2 us/op | 190.8 us/op | 2.734x | 2.592 to 2.884 | faster |
| Clickboxes.run[count=10,faces=200] | 1 to 2 | 547.3 us/op | 171 us/op | 3.212x | 3.002 to 3.437 | faster |
| Clickboxes.run[count=10,faces=200] | 2 to 4 | 528.5 us/op | 160.8 us/op | 3.295x | 3.095 to 3.507 | faster |
| Clickboxes.run[count=10,faces=4000] | 0 to 0.1 | 2.633e+04 us/op | 9615 us/op | 2.794x | 2.392 to 3.263 | faster |
| Clickboxes.run[count=10,faces=4000] | 0.1 to 0.2 | 1.172e+04 us/op | 3427 us/op | 3.466x | 3.076 to 3.905 | faster |
| Clickboxes.run[count=10,faces=4000] | 0.2 to 0.5 | 1.135e+04 us/op | 2222 us/op | 5.117x | 4.777 to 5.482 | faster |
| Clickboxes.run[count=10,faces=4000] | 0.5 to 1 | 1.092e+04 us/op | 2210 us/op | 4.944x | 4.869 to 5.021 | faster |
| Clickboxes.run[count=10,faces=4000] | 1 to 2 | 1.123e+04 us/op | 2047 us/op | 5.486x | 5.370 to 5.604 | faster |
| Clickboxes.run[count=10,faces=4000] | 2 to 4 | 1.135e+04 us/op | 1963 us/op | 5.786x | 5.672 to 5.902 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0 to 0.1 | 1343 us/op | 673.3 us/op | 2.014x | 1.794 to 2.260 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0.1 to 0.2 | 945.2 us/op | 284.9 us/op | 3.316x | 3.257 to 3.377 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0.2 to 0.5 | 918.2 us/op | 308.7 us/op | 2.970x | 2.863 to 3.081 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0.5 to 1 | 930.4 us/op | 322.3 us/op | 2.881x | 2.752 to 3.016 | faster |
| ConvexHulls.run[count=50,faces=1000] | 1 to 2 | 952.8 us/op | 275.1 us/op | 3.460x | 3.350 to 3.573 | faster |
| ConvexHulls.run[count=50,faces=1000] | 2 to 4 | 933.9 us/op | 271 us/op | 3.444x | 3.394 to 3.495 | faster |
| ConvexHulls.run[count=50,faces=200] | 0 to 0.1 | 329.1 us/op | 184.9 us/op | 1.789x | 1.620 to 1.976 | faster |
| ConvexHulls.run[count=50,faces=200] | 0.1 to 0.2 | 222 us/op | 89.69 us/op | 2.476x | 2.420 to 2.532 | faster |
| ConvexHulls.run[count=50,faces=200] | 0.2 to 0.5 | 218.3 us/op | 102.4 us/op | 2.128x | 2.022 to 2.238 | faster |
| ConvexHulls.run[count=50,faces=200] | 0.5 to 1 | 223.5 us/op | 108.2 us/op | 2.064x | 1.981 to 2.150 | faster |
| ConvexHulls.run[count=50,faces=200] | 1 to 2 | 229.1 us/op | 88.02 us/op | 2.602x | 2.529 to 2.678 | faster |
| ConvexHulls.run[count=50,faces=200] | 2 to 4 | 221.5 us/op | 85.66 us/op | 2.586x | 2.518 to 2.656 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0 to 0.1 | 4254 us/op | 1950 us/op | 2.199x | 1.985 to 2.437 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0.1 to 0.2 | 3070 us/op | 773.4 us/op | 3.954x | 3.678 to 4.251 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0.2 to 0.5 | 2918 us/op | 824.9 us/op | 3.527x | 3.336 to 3.729 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0.5 to 1 | 2924 us/op | 866.9 us/op | 3.360x | 3.136 to 3.599 | faster |
| ConvexHulls.run[count=50,faces=3000] | 1 to 2 | 3041 us/op | 734.4 us/op | 4.127x | 3.876 to 4.393 | faster |
| ConvexHulls.run[count=50,faces=3000] | 2 to 4 | 2934 us/op | 725.8 us/op | 4.033x | 3.840 to 4.235 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0 to 0.1 | 9.547e+04 us/op | 5.853e+04 us/op | 1.617x | 1.294 to 2.020 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0.1 to 0.2 | 2.783e+04 us/op | 1.47e+04 us/op | 1.959x | 1.629 to 2.355 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0.2 to 0.5 | 2.296e+04 us/op | 9545 us/op | 2.391x | 2.114 to 2.704 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0.5 to 1 | 1.779e+04 us/op | 6703 us/op | 2.652x | 2.572 to 2.735 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 1 to 2 | 1.729e+04 us/op | 6499 us/op | 2.661x | 2.609 to 2.714 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 2 to 4 | 1.756e+04 us/op | 6529 us/op | 2.691x | 2.631 to 2.752 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0 to 0.1 | 1.019e+05 us/op | 6.148e+04 us/op | 1.683x | 1.404 to 2.017 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0.1 to 0.2 | 3.134e+04 us/op | 1.249e+04 us/op | 2.522x | 2.310 to 2.754 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0.2 to 0.5 | 2.288e+04 us/op | 6569 us/op | 3.491x | 3.083 to 3.953 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0.5 to 1 | 1.669e+04 us/op | 5467 us/op | 3.041x | 2.837 to 3.260 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 1 to 2 | 1.87e+04 us/op | 5231 us/op | 3.595x | 3.339 to 3.870 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 2 to 4 | 1.76e+04 us/op | 4749 us/op | 3.707x | 3.597 to 3.822 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0 to 0.1 | 1.84e+04 us/op | 1.144e+04 us/op | 1.495x | 1.111 to 2.013 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0.1 to 0.2 | 5231 us/op | 3061 us/op | 1.681x | 1.431 to 1.975 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0.2 to 0.5 | 3957 us/op | 2137 us/op | 1.819x | 1.578 to 2.096 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0.5 to 1 | 3007 us/op | 1993 us/op | 1.504x | 1.419 to 1.594 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 1 to 2 | 3052 us/op | 2001 us/op | 1.521x | 1.446 to 1.600 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 2 to 4 | 3019 us/op | 1994 us/op | 1.511x | 1.438 to 1.589 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0 to 0.1 | 1.786e+04 us/op | 9642 us/op | 1.790x | 1.434 to 2.234 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0.1 to 0.2 | 4808 us/op | 1947 us/op | 2.484x | 2.270 to 2.719 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0.2 to 0.5 | 4131 us/op | 1507 us/op | 2.710x | 2.423 to 3.030 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0.5 to 1 | 3001 us/op | 1357 us/op | 2.204x | 1.985 to 2.447 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 1 to 2 | 2974 us/op | 1309 us/op | 2.260x | 2.107 to 2.424 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 2 to 4 | 2904 us/op | 1260 us/op | 2.298x | 2.165 to 2.439 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0 to 0.1 | 8524 us/op | 5181 us/op | 1.605x | 1.395 to 1.846 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.1 to 0.2 | 3824 us/op | 1381 us/op | 2.742x | 2.449 to 3.070 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.2 to 0.5 | 4031 us/op | 1160 us/op | 3.053x | 2.192 to 4.251 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.5 to 1 | 1996 us/op | 1050 us/op | 1.898x | 1.790 to 2.012 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1 to 2 | 1748 us/op | 982.5 us/op | 1.779x | 1.748 to 1.811 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 2 to 4 | 1759 us/op | 975.1 us/op | 1.804x | 1.769 to 1.839 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0 to 0.1 | 1.218e+04 us/op | 3003 us/op | 4.256x | 3.123 to 5.800 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.1 to 0.2 | 2905 us/op | 1018 us/op | 2.838x | 2.497 to 3.225 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.2 to 0.5 | 2779 us/op | 1002 us/op | 2.767x | 2.610 to 2.935 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.5 to 1 | 2753 us/op | 694.1 us/op | 3.918x | 3.478 to 4.415 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 1 to 2 | 1796 us/op | 703.4 us/op | 2.553x | 2.475 to 2.633 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 2 to 4 | 1817 us/op | 692.1 us/op | 2.630x | 2.487 to 2.781 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
