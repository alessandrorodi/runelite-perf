# compare: 188cf9ea3 vs a58514c7a

2026-12-27 19:52 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| Clickboxes.run[count=10,faces=1000] | 0 to 0.1 | 7412 us/op | 3243 us/op | 2.350x | 1.625 to 3.399 | faster |
| Clickboxes.run[count=10,faces=1000] | 0.1 to 0.2 | 3628 us/op | 1462 us/op | 2.580x | 1.800 to 3.696 | faster |
| Clickboxes.run[count=10,faces=1000] | 0.2 to 0.5 | 2699 us/op | 735.8 us/op | 3.719x | 2.961 to 4.671 | faster |
| Clickboxes.run[count=10,faces=1000] | 0.5 to 1 | 2735 us/op | 693.7 us/op | 3.944x | 3.698 to 4.208 | faster |
| Clickboxes.run[count=10,faces=1000] | 1 to 2 | 2852 us/op | 654.9 us/op | 4.351x | 4.021 to 4.708 | faster |
| Clickboxes.run[count=10,faces=1000] | 2 to 4 | 2770 us/op | 612.6 us/op | 4.525x | 4.226 to 4.846 | faster |
| Clickboxes.run[count=10,faces=200] | 0 to 0.1 | 1901 us/op | 1043 us/op | 1.832x | 1.338 to 2.508 | faster |
| Clickboxes.run[count=10,faces=200] | 0.1 to 0.2 | 968.5 us/op | 480.9 us/op | 1.977x | 1.629 to 2.398 | faster |
| Clickboxes.run[count=10,faces=200] | 0.2 to 0.5 | 614.9 us/op | 254.3 us/op | 2.438x | 1.755 to 3.387 | faster |
| Clickboxes.run[count=10,faces=200] | 0.5 to 1 | 519.3 us/op | 211.4 us/op | 2.457x | 2.313 to 2.611 | faster |
| Clickboxes.run[count=10,faces=200] | 1 to 2 | 546.9 us/op | 200.1 us/op | 2.735x | 2.588 to 2.891 | faster |
| Clickboxes.run[count=10,faces=200] | 2 to 4 | 541.9 us/op | 176.5 us/op | 3.072x | 2.830 to 3.334 | faster |
| Clickboxes.run[count=10,faces=4000] | 0 to 0.1 | 2.977e+04 us/op | 1.196e+04 us/op | 2.522x | 1.568 to 4.054 | faster |
| Clickboxes.run[count=10,faces=4000] | 0.1 to 0.2 | 1.213e+04 us/op | 3814 us/op | 3.233x | 2.405 to 4.347 | faster |
| Clickboxes.run[count=10,faces=4000] | 0.2 to 0.5 | 1.146e+04 us/op | 2596 us/op | 4.618x | 3.039 to 7.018 | faster |
| Clickboxes.run[count=10,faces=4000] | 0.5 to 1 | 1.096e+04 us/op | 2298 us/op | 4.785x | 4.293 to 5.335 | faster |
| Clickboxes.run[count=10,faces=4000] | 1 to 2 | 1.142e+04 us/op | 2171 us/op | 5.297x | 4.395 to 6.384 | faster |
| Clickboxes.run[count=10,faces=4000] | 2 to 4 | 1.134e+04 us/op | 1991 us/op | 5.710x | 5.205 to 6.264 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0 to 0.1 | 1500 us/op | 685.9 us/op | 2.189x | 1.972 to 2.430 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0.1 to 0.2 | 951.4 us/op | 283.7 us/op | 3.354x | 3.270 to 3.441 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0.2 to 0.5 | 950.4 us/op | 339.1 us/op | 2.826x | 2.157 to 3.701 | faster |
| ConvexHulls.run[count=50,faces=1000] | 0.5 to 1 | 972.7 us/op | 356.2 us/op | 2.758x | 2.275 to 3.343 | faster |
| ConvexHulls.run[count=50,faces=1000] | 1 to 2 | 971.5 us/op | 300.8 us/op | 3.262x | 2.769 to 3.843 | faster |
| ConvexHulls.run[count=50,faces=1000] | 2 to 4 | 931.7 us/op | 276.3 us/op | 3.376x | 3.193 to 3.569 | faster |
| ConvexHulls.run[count=50,faces=200] | 0 to 0.1 | 342.8 us/op | 186.5 us/op | 1.883x | 1.282 to 2.765 | faster |
| ConvexHulls.run[count=50,faces=200] | 0.1 to 0.2 | 224.7 us/op | 91.24 us/op | 2.463x | 2.383 to 2.546 | faster |
| ConvexHulls.run[count=50,faces=200] | 0.2 to 0.5 | 215.5 us/op | 108.6 us/op | 1.992x | 1.782 to 2.226 | faster |
| ConvexHulls.run[count=50,faces=200] | 0.5 to 1 | 219.6 us/op | 109.2 us/op | 2.012x | 1.970 to 2.055 | faster |
| ConvexHulls.run[count=50,faces=200] | 1 to 2 | 229.2 us/op | 93.38 us/op | 2.473x | 2.108 to 2.901 | faster |
| ConvexHulls.run[count=50,faces=200] | 2 to 4 | 227.3 us/op | 89.86 us/op | 2.538x | 2.177 to 2.959 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0 to 0.1 | 4090 us/op | 2111 us/op | 1.984x | 1.537 to 2.560 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0.1 to 0.2 | 2944 us/op | 776.2 us/op | 3.790x | 3.587 to 4.003 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0.2 to 0.5 | 2905 us/op | 829.5 us/op | 3.485x | 3.031 to 4.007 | faster |
| ConvexHulls.run[count=50,faces=3000] | 0.5 to 1 | 2756 us/op | 892.7 us/op | 3.089x | 2.921 to 3.267 | faster |
| ConvexHulls.run[count=50,faces=3000] | 1 to 2 | 2847 us/op | 759 us/op | 3.754x | 3.594 to 3.921 | faster |
| ConvexHulls.run[count=50,faces=3000] | 2 to 4 | 2876 us/op | 739.3 us/op | 3.888x | 3.668 to 4.122 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0 to 0.1 | 8.31e+04 us/op | 7.994e+04 us/op | 1.068x | 0.652 to 1.751 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0.1 to 0.2 | 2.744e+04 us/op | 2.068e+04 us/op | 1.338x | 1.036 to 1.729 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0.2 to 0.5 | 2.115e+04 us/op | 1.702e+04 us/op | 1.305x | 0.793 to 2.149 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 0.5 to 1 | 1.79e+04 us/op | 8919 us/op | 2.049x | 1.533 to 2.738 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 1 to 2 | 1.739e+04 us/op | 6473 us/op | 2.687x | 2.603 to 2.775 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 2 to 4 | 1.832e+04 us/op | 6154 us/op | 2.967x | 2.651 to 3.321 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0 to 0.1 | 1.108e+05 us/op | 5.924e+04 us/op | 1.868x | 1.653 to 2.110 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0.1 to 0.2 | 3.308e+04 us/op | 2.499e+04 us/op | 1.329x | 1.153 to 1.532 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0.2 to 0.5 | 2.447e+04 us/op | 1.778e+04 us/op | 1.374x | 1.055 to 1.788 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 0.5 to 1 | 1.695e+04 us/op | 9842 us/op | 1.733x | 1.426 to 2.105 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 1 to 2 | 1.879e+04 us/op | 7147 us/op | 2.640x | 2.322 to 3.002 | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 2 to 4 | 1.778e+04 us/op | 6511 us/op | 2.736x | 2.450 to 3.057 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0 to 0.1 | 1.854e+04 us/op | 1.818e+04 us/op | 1.008x | 0.679 to 1.497 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0.1 to 0.2 | 5651 us/op | 4234 us/op | 1.297x | 0.948 to 1.774 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0.2 to 0.5 | 3972 us/op | 2983 us/op | 1.333x | 0.918 to 1.934 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 0.5 to 1 | 2913 us/op | 2148 us/op | 1.356x | 1.302 to 1.412 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 1 to 2 | 2927 us/op | 2170 us/op | 1.350x | 1.287 to 1.417 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 2 to 4 | 3013 us/op | 2227 us/op | 1.348x | 1.236 to 1.470 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0 to 0.1 | 1.861e+04 us/op | 1.939e+04 us/op | 0.998x | 0.762 to 1.306 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0.1 to 0.2 | 5582 us/op | 4224 us/op | 1.248x | 0.845 to 1.844 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0.2 to 0.5 | 3839 us/op | 4320 us/op | 0.907x | 0.652 to 1.261 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 0.5 to 1 | 2920 us/op | 2199 us/op | 1.327x | 1.267 to 1.390 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 1 to 2 | 2876 us/op | 2173 us/op | 1.323x | 1.249 to 1.402 | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 2 to 4 | 2828 us/op | 2263 us/op | 1.251x | 1.147 to 1.365 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0 to 0.1 | 1.064e+04 us/op | 1.564e+04 us/op | 0.765x | 0.297 to 1.974 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.1 to 0.2 | 4476 us/op | 4228 us/op | 1.046x | 0.852 to 1.283 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.2 to 0.5 | 4166 us/op | 3149 us/op | 1.285x | 0.853 to 1.934 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.5 to 1 | 1916 us/op | 2095 us/op | 0.919x | 0.809 to 1.044 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1 to 2 | 1748 us/op | 1895 us/op | 0.929x | 0.799 to 1.081 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 2 to 4 | 1768 us/op | 1833 us/op | 0.967x | 0.861 to 1.087 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0 to 0.1 | 1.514e+04 us/op | 1.803e+04 us/op | 0.851x | 0.575 to 1.259 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.1 to 0.2 | 3808 us/op | 4230 us/op | 0.805x | 0.416 to 1.560 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.2 to 0.5 | 2619 us/op | 3150 us/op | 0.825x | 0.580 to 1.173 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.5 to 1 | 2843 us/op | 2870 us/op | 0.990x | 0.634 to 1.547 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 1 to 2 | 1844 us/op | 1843 us/op | 1.000x | 0.932 to 1.073 | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 2 to 4 | 1856 us/op | 1853 us/op | 1.001x | 0.931 to 1.076 | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
