# compare: 188cf9ea3 vs a58514c7a

2026-12-27 20:11 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `309734dcda43`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| ConfigReads.run[changing=false,settings=256] | 0 to 0.1 | 690.4 us/op | 50.49 us/op | 13.557x | 10.122 to 18.158 | faster |
| ConfigReads.run[changing=false,settings=256] | 0.1 to 0.2 | 528.9 us/op | 8.405 us/op | 59.591x | 37.653 to 94.309 | faster |
| ConfigReads.run[changing=false,settings=256] | 0.2 to 0.5 | 228.2 us/op | 5.125 us/op | 42.059x | 26.615 to 66.464 | faster |
| ConfigReads.run[changing=false,settings=256] | 0.5 to 1 | 114.3 us/op | 4.167 us/op | 27.562x | 20.269 to 37.479 | faster |
| ConfigReads.run[changing=false,settings=256] | 1 to 2 | 91.5 us/op | 4.304 us/op | 21.350x | 15.653 to 29.122 | faster |
| ConfigReads.run[changing=false,settings=256] | 2 to 4 | 78.2 us/op | 4.439 us/op | 17.678x | 16.000 to 19.533 | faster |
| ConfigReads.run[changing=false,settings=512] | 0 to 0.1 | 2223 us/op | 169.7 us/op | 13.431x | 9.607 to 18.778 | faster |
| ConfigReads.run[changing=false,settings=512] | 0.1 to 0.2 | 1126 us/op | 123.3 us/op | 8.935x | 6.486 to 12.309 | faster |
| ConfigReads.run[changing=false,settings=512] | 0.2 to 0.5 | 755 us/op | 60.88 us/op | 12.545x | 9.118 to 17.260 | faster |
| ConfigReads.run[changing=false,settings=512] | 0.5 to 1 | 611.5 us/op | 19.05 us/op | 32.185x | 27.709 to 37.384 | faster |
| ConfigReads.run[changing=false,settings=512] | 1 to 2 | 553.5 us/op | 13.97 us/op | 39.383x | 31.650 to 49.005 | faster |
| ConfigReads.run[changing=false,settings=512] | 2 to 4 | 413.4 us/op | 14.18 us/op | 29.588x | 24.477 to 35.766 | faster |
| ConfigReads.run[changing=false,settings=64] | 0 to 0.1 | 10.7 us/op | 2.086 us/op | 5.218x | 3.945 to 6.902 | faster |
| ConfigReads.run[changing=false,settings=64] | 0.1 to 0.2 | 3.771 us/op | 0.8855 us/op | 4.267x | 3.156 to 5.768 | faster |
| ConfigReads.run[changing=false,settings=64] | 0.2 to 0.5 | 4.167 us/op | 0.7627 us/op | 5.442x | 4.774 to 6.203 | faster |
| ConfigReads.run[changing=false,settings=64] | 0.5 to 1 | 4.206 us/op | 0.9804 us/op | 4.322x | 3.537 to 5.283 | faster |
| ConfigReads.run[changing=false,settings=64] | 1 to 2 | 4.395 us/op | 0.9659 us/op | 4.527x | 3.793 to 5.403 | faster |
| ConfigReads.run[changing=false,settings=64] | 2 to 4 | 4.176 us/op | 0.9629 us/op | 4.325x | 3.416 to 5.475 | faster |
| ConfigReads.run[changing=true,settings=256] | 0 to 0.1 | 960.2 us/op | 286.6 us/op | 3.363x | 2.041 to 5.541 | faster |
| ConfigReads.run[changing=true,settings=256] | 0.1 to 0.2 | 589.3 us/op | 136.8 us/op | 3.911x | 1.823 to 8.391 | faster |
| ConfigReads.run[changing=true,settings=256] | 0.2 to 0.5 | 310 us/op | 79.1 us/op | 3.829x | 2.755 to 5.321 | faster |
| ConfigReads.run[changing=true,settings=256] | 0.5 to 1 | 187.2 us/op | 58.19 us/op | 3.281x | 3.030 to 3.553 | faster |
| ConfigReads.run[changing=true,settings=256] | 1 to 2 | 141.6 us/op | 37.44 us/op | 3.753x | 3.291 to 4.280 | faster |
| ConfigReads.run[changing=true,settings=256] | 2 to 4 | 128 us/op | 38.13 us/op | 3.368x | 2.574 to 4.406 | faster |
| ConfigReads.run[changing=true,settings=512] | 0 to 0.1 | 2684 us/op | 873.6 us/op | 2.897x | 1.682 to 4.990 | faster |
| ConfigReads.run[changing=true,settings=512] | 0.1 to 0.2 | 1294 us/op | 456 us/op | 2.883x | 1.464 to 5.678 | faster |
| ConfigReads.run[changing=true,settings=512] | 0.2 to 0.5 | 744.1 us/op | 324.1 us/op | 2.291x | 2.064 to 2.543 | faster |
| ConfigReads.run[changing=true,settings=512] | 0.5 to 1 | 640.8 us/op | 245.8 us/op | 2.646x | 2.014 to 3.476 | faster |
| ConfigReads.run[changing=true,settings=512] | 1 to 2 | 591.3 us/op | 140.6 us/op | 4.339x | 3.098 to 6.079 | faster |
| ConfigReads.run[changing=true,settings=512] | 2 to 4 | 411.3 us/op | 112.7 us/op | 3.646x | 3.232 to 4.112 | faster |
| ConfigReads.run[changing=true,settings=64] | 0 to 0.1 | 218 us/op | 59.04 us/op | 3.740x | 2.420 to 5.779 | faster |
| ConfigReads.run[changing=true,settings=64] | 0.1 to 0.2 | 63.22 us/op | 19.37 us/op | 3.240x | 2.513 to 4.177 | faster |
| ConfigReads.run[changing=true,settings=64] | 0.2 to 0.5 | 40.57 us/op | 16.12 us/op | 2.527x | 2.108 to 3.030 | faster |
| ConfigReads.run[changing=true,settings=64] | 0.5 to 1 | 34.64 us/op | 10.74 us/op | 3.255x | 2.655 to 3.990 | faster |
| ConfigReads.run[changing=true,settings=64] | 1 to 2 | 31.51 us/op | 10.28 us/op | 3.051x | 2.270 to 4.100 | faster |
| ConfigReads.run[changing=true,settings=64] | 2 to 4 | 28.86 us/op | 9.903 us/op | 2.921x | 2.543 to 3.355 | faster |
| ConfigReadsThreaded.run[settings=256] | 0 to 0.1 | 2808 us/op | 180.5 us/op | 14.908x | 7.982 to 27.844 | faster |
| ConfigReadsThreaded.run[settings=256] | 0.1 to 0.2 | 1527 us/op | 56.86 us/op | 28.600x | 15.841 to 51.638 | faster |
| ConfigReadsThreaded.run[settings=256] | 0.2 to 0.5 | 1063 us/op | 30.16 us/op | 37.400x | 24.854 to 56.278 | faster |
| ConfigReadsThreaded.run[settings=256] | 0.5 to 1 | 556.7 us/op | 6.515 us/op | 83.978x | 64.668 to 109.055 | faster |
| ConfigReadsThreaded.run[settings=256] | 1 to 2 | 341.2 us/op | 5.542 us/op | 61.968x | 51.222 to 74.969 | faster |
| ConfigReadsThreaded.run[settings=256] | 2 to 4 | 265.4 us/op | 5.514 us/op | 48.416x | 40.882 to 57.337 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 0 to 0.1 | 1.357e+05 us/op | 1.359e+05 us/op | 0.996x | 0.847 to 1.172 | inconclusive |
| OverlayRendering.run[overlays=100,throwing=0] | 0.1 to 0.2 | 1016 us/op | 821.1 us/op | 1.280x | 0.821 to 1.995 | inconclusive |
| OverlayRendering.run[overlays=100,throwing=0] | 0.2 to 0.5 | 584 us/op | 345.1 us/op | 1.700x | 1.530 to 1.889 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 0.5 to 1 | 528.4 us/op | 327 us/op | 1.632x | 1.385 to 1.924 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 1 to 2 | 639.1 us/op | 365.3 us/op | 1.753x | 1.370 to 2.243 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 2 to 4 | 592.4 us/op | 369.5 us/op | 1.620x | 1.195 to 2.196 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 0 to 0.1 | 1.276e+05 us/op | 1.457e+05 us/op | 0.879x | 0.782 to 0.989 | inconclusive |
| OverlayRendering.run[overlays=100,throwing=5] | 0.1 to 0.2 | 981.8 us/op | 881.9 us/op | 1.158x | 0.788 to 1.701 | inconclusive |
| OverlayRendering.run[overlays=100,throwing=5] | 0.2 to 0.5 | 552.1 us/op | 422.8 us/op | 1.323x | 1.060 to 1.651 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 0.5 to 1 | 504.2 us/op | 343.8 us/op | 1.486x | 1.224 to 1.804 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 1 to 2 | 528.5 us/op | 344.1 us/op | 1.535x | 1.361 to 1.731 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 2 to 4 | 594.9 us/op | 378.3 us/op | 1.581x | 1.465 to 1.707 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 0 to 0.1 | 1.306e+05 us/op | 1.241e+05 us/op | 1.056x | 0.924 to 1.208 | inconclusive |
| OverlayRendering.run[overlays=20,throwing=0] | 0.1 to 0.2 | 279.8 us/op | 183.8 us/op | 1.494x | 1.079 to 2.070 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 0.2 to 0.5 | 116 us/op | 66.98 us/op | 1.731x | 1.574 to 1.903 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 0.5 to 1 | 107.4 us/op | 56.3 us/op | 1.900x | 1.690 to 2.135 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 1 to 2 | 107.8 us/op | 66.15 us/op | 1.617x | 1.260 to 2.075 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 2 to 4 | 119.9 us/op | 63.41 us/op | 1.880x | 1.532 to 2.308 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 0 to 0.1 | 1.265e+05 us/op | 1.404e+05 us/op | 0.907x | 0.804 to 1.023 | inconclusive |
| OverlayRendering.run[overlays=20,throwing=5] | 0.1 to 0.2 | 303.1 us/op | 228.3 us/op | 1.334x | 0.728 to 2.444 | inconclusive |
| OverlayRendering.run[overlays=20,throwing=5] | 0.2 to 0.5 | 135.1 us/op | 87.93 us/op | 1.536x | 1.098 to 2.148 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 0.5 to 1 | 116.3 us/op | 68.4 us/op | 1.690x | 1.358 to 2.101 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 1 to 2 | 108.6 us/op | 83.18 us/op | 1.314x | 1.079 to 1.599 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 2 to 4 | 115.2 us/op | 75.27 us/op | 1.530x | 1.319 to 1.774 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
