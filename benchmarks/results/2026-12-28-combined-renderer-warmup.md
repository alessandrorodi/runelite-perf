# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 04:17 UTC, profile `standard`, 10 JVMs per variant, slice `client`, harness `55758eff31da`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| ConfigReads.run[changing=false,settings=256] | 0 to 0.1 | 608.9 us/op | 42.57 us/op | 14.032x | 12.363 to 15.927 | faster |
| ConfigReads.run[changing=false,settings=256] | 0.1 to 0.2 | 335.9 us/op | 7.149 us/op | 44.663x | 36.119 to 55.228 | faster |
| ConfigReads.run[changing=false,settings=256] | 0.2 to 0.5 | 157 us/op | 4.411 us/op | 35.303x | 32.218 to 38.684 | faster |
| ConfigReads.run[changing=false,settings=256] | 0.5 to 1 | 99.83 us/op | 3.751 us/op | 26.523x | 24.736 to 28.439 | faster |
| ConfigReads.run[changing=false,settings=256] | 1 to 2 | 86.96 us/op | 4.03 us/op | 21.555x | 19.561 to 23.753 | faster |
| ConfigReads.run[changing=false,settings=256] | 2 to 4 | 74.65 us/op | 4.147 us/op | 18.143x | 16.639 to 19.782 | faster |
| ConfigReads.run[changing=false,settings=512] | 0 to 0.1 | 2139 us/op | 133.1 us/op | 15.845x | 13.883 to 18.084 | faster |
| ConfigReads.run[changing=false,settings=512] | 0.1 to 0.2 | 1007 us/op | 106.7 us/op | 9.084x | 7.342 to 11.240 | faster |
| ConfigReads.run[changing=false,settings=512] | 0.2 to 0.5 | 714.3 us/op | 40.41 us/op | 17.616x | 15.436 to 20.103 | faster |
| ConfigReads.run[changing=false,settings=512] | 0.5 to 1 | 628.7 us/op | 17.34 us/op | 36.306x | 33.914 to 38.867 | faster |
| ConfigReads.run[changing=false,settings=512] | 1 to 2 | 514.8 us/op | 12.75 us/op | 40.293x | 37.978 to 42.749 | faster |
| ConfigReads.run[changing=false,settings=512] | 2 to 4 | 376.5 us/op | 13.91 us/op | 27.154x | 23.789 to 30.994 | faster |
| ConfigReads.run[changing=false,settings=64] | 0 to 0.1 | 11.56 us/op | 1.91 us/op | 6.069x | 5.092 to 7.234 | faster |
| ConfigReads.run[changing=false,settings=64] | 0.1 to 0.2 | 3.527 us/op | 0.8105 us/op | 4.312x | 3.647 to 5.099 | faster |
| ConfigReads.run[changing=false,settings=64] | 0.2 to 0.5 | 4.099 us/op | 0.7585 us/op | 5.393x | 4.881 to 5.959 | faster |
| ConfigReads.run[changing=false,settings=64] | 0.5 to 1 | 4.52 us/op | 0.8121 us/op | 5.496x | 4.751 to 6.359 | faster |
| ConfigReads.run[changing=false,settings=64] | 1 to 2 | 4.355 us/op | 0.794 us/op | 5.449x | 4.890 to 6.071 | faster |
| ConfigReads.run[changing=false,settings=64] | 2 to 4 | 4.099 us/op | 0.751 us/op | 5.415x | 4.873 to 6.018 | faster |
| ConfigReads.run[changing=true,settings=256] | 0 to 0.1 | 808.6 us/op | 221.3 us/op | 3.714x | 3.179 to 4.338 | faster |
| ConfigReads.run[changing=true,settings=256] | 0.1 to 0.2 | 346.9 us/op | 99.67 us/op | 3.343x | 2.746 to 4.070 | faster |
| ConfigReads.run[changing=true,settings=256] | 0.2 to 0.5 | 254 us/op | 58.89 us/op | 4.288x | 3.871 to 4.750 | faster |
| ConfigReads.run[changing=true,settings=256] | 0.5 to 1 | 159.9 us/op | 42.58 us/op | 3.732x | 3.404 to 4.090 | faster |
| ConfigReads.run[changing=true,settings=256] | 1 to 2 | 145.4 us/op | 34.24 us/op | 4.174x | 3.666 to 4.752 | faster |
| ConfigReads.run[changing=true,settings=256] | 2 to 4 | 114.3 us/op | 33.76 us/op | 3.378x | 3.209 to 3.556 | faster |
| ConfigReads.run[changing=true,settings=512] | 0 to 0.1 | 2113 us/op | 698.7 us/op | 3.037x | 2.586 to 3.567 | faster |
| ConfigReads.run[changing=true,settings=512] | 0.1 to 0.2 | 1067 us/op | 321.2 us/op | 3.290x | 2.618 to 4.135 | faster |
| ConfigReads.run[changing=true,settings=512] | 0.2 to 0.5 | 757.1 us/op | 251.3 us/op | 2.982x | 2.598 to 3.422 | faster |
| ConfigReads.run[changing=true,settings=512] | 0.5 to 1 | 648 us/op | 185.3 us/op | 3.489x | 3.245 to 3.752 | faster |
| ConfigReads.run[changing=true,settings=512] | 1 to 2 | 530.4 us/op | 103.9 us/op | 5.145x | 4.571 to 5.791 | faster |
| ConfigReads.run[changing=true,settings=512] | 2 to 4 | 370.6 us/op | 89.23 us/op | 4.174x | 3.884 to 4.485 | faster |
| ConfigReads.run[changing=true,settings=64] | 0 to 0.1 | 167.7 us/op | 42.7 us/op | 4.073x | 3.111 to 5.334 | faster |
| ConfigReads.run[changing=true,settings=64] | 0.1 to 0.2 | 56.38 us/op | 16.75 us/op | 3.371x | 2.861 to 3.972 | faster |
| ConfigReads.run[changing=true,settings=64] | 0.2 to 0.5 | 36.8 us/op | 14.65 us/op | 2.512x | 2.281 to 2.766 | faster |
| ConfigReads.run[changing=true,settings=64] | 0.5 to 1 | 34.58 us/op | 9.432 us/op | 3.683x | 3.387 to 4.004 | faster |
| ConfigReads.run[changing=true,settings=64] | 1 to 2 | 27.19 us/op | 9.131 us/op | 2.992x | 2.774 to 3.227 | faster |
| ConfigReads.run[changing=true,settings=64] | 2 to 4 | 26.93 us/op | 8.874 us/op | 3.042x | 2.853 to 3.243 | faster |
| ConfigReadsThreaded.run[settings=256] | 0 to 0.1 | 2122 us/op | 164.6 us/op | 13.163x | 10.822 to 16.010 | faster |
| ConfigReadsThreaded.run[settings=256] | 0.1 to 0.2 | 1151 us/op | 60.83 us/op | 20.157x | 15.109 to 26.893 | faster |
| ConfigReadsThreaded.run[settings=256] | 0.2 to 0.5 | 839.9 us/op | 22.48 us/op | 38.231x | 31.127 to 46.956 | faster |
| ConfigReadsThreaded.run[settings=256] | 0.5 to 1 | 419.5 us/op | 4.679 us/op | 88.993x | 77.080 to 102.747 | faster |
| ConfigReadsThreaded.run[settings=256] | 1 to 2 | 305.7 us/op | 4.942 us/op | 62.043x | 58.795 to 65.471 | faster |
| ConfigReadsThreaded.run[settings=256] | 2 to 4 | 251 us/op | 4.92 us/op | 51.171x | 48.442 to 54.054 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 0 to 0.1 | 1.155e+05 us/op | 1.197e+05 us/op | 0.963x | 0.878 to 1.055 | inconclusive |
| OverlayRendering.run[overlays=100,throwing=0] | 0.1 to 0.2 | 861.2 us/op | 402.1 us/op | 2.237x | 1.860 to 2.690 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 0.2 to 0.5 | 526.8 us/op | 193.2 us/op | 2.802x | 2.357 to 3.330 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 0.5 to 1 | 479.4 us/op | 162.6 us/op | 2.970x | 2.721 to 3.241 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 1 to 2 | 487.6 us/op | 169.7 us/op | 2.885x | 2.734 to 3.045 | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 2 to 4 | 520 us/op | 168 us/op | 3.108x | 2.929 to 3.298 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 0 to 0.1 | 1.091e+05 us/op | 1.175e+05 us/op | 0.884x | 0.673 to 1.161 | inconclusive |
| OverlayRendering.run[overlays=100,throwing=5] | 0.1 to 0.2 | 902.4 us/op | 393.7 us/op | 2.311x | 1.958 to 2.729 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 0.2 to 0.5 | 539.8 us/op | 194 us/op | 2.822x | 2.533 to 3.143 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 0.5 to 1 | 496.1 us/op | 167.3 us/op | 2.967x | 2.737 to 3.217 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 1 to 2 | 493.6 us/op | 182.7 us/op | 2.724x | 2.487 to 2.984 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 2 to 4 | 520.6 us/op | 175.8 us/op | 2.974x | 2.749 to 3.217 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 0 to 0.1 | 1.05e+05 us/op | 1.024e+05 us/op | 1.108x | 0.435 to 2.819 | inconclusive |
| OverlayRendering.run[overlays=20,throwing=0] | 0.1 to 0.2 | 208.1 us/op | 107.1 us/op | 1.989x | 1.720 to 2.300 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 0.2 to 0.5 | 112.2 us/op | 38.21 us/op | 2.950x | 2.831 to 3.075 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 0.5 to 1 | 101.9 us/op | 32.96 us/op | 3.104x | 2.955 to 3.260 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 1 to 2 | 100.3 us/op | 35.68 us/op | 2.835x | 2.657 to 3.026 | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 2 to 4 | 101.7 us/op | 33.61 us/op | 3.047x | 2.854 to 3.252 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 0 to 0.1 | 1.142e+05 us/op | 1.083e+05 us/op | 1.183x | 0.748 to 1.873 | inconclusive |
| OverlayRendering.run[overlays=20,throwing=5] | 0.1 to 0.2 | 231.7 us/op | 131.1 us/op | 1.806x | 1.526 to 2.137 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 0.2 to 0.5 | 118.6 us/op | 45.56 us/op | 2.618x | 2.349 to 2.918 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 0.5 to 1 | 104.9 us/op | 39.09 us/op | 2.695x | 2.480 to 2.930 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 1 to 2 | 107.3 us/op | 41.48 us/op | 2.602x | 2.458 to 2.754 | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 2 to 4 | 108.7 us/op | 38.98 us/op | 2.820x | 2.587 to 3.074 | faster |
| WorldMapPoints.run[points=1600] | 0 to 0.1 | 906.3 us/op | 415.8 us/op | 2.179x | 2.051 to 2.315 | faster |
| WorldMapPoints.run[points=1600] | 0.1 to 0.2 | 382.8 us/op | 272.2 us/op | 1.383x | 1.281 to 1.495 | faster |
| WorldMapPoints.run[points=1600] | 0.2 to 0.5 | 423.4 us/op | 223.8 us/op | 1.867x | 1.604 to 2.174 | faster |
| WorldMapPoints.run[points=1600] | 0.5 to 1 | 310.3 us/op | 178.5 us/op | 1.740x | 1.651 to 1.834 | faster |
| WorldMapPoints.run[points=1600] | 1 to 2 | 323.6 us/op | 185.1 us/op | 1.765x | 1.607 to 1.938 | faster |
| WorldMapPoints.run[points=1600] | 2 to 4 | 312.8 us/op | 178.9 us/op | 1.756x | 1.681 to 1.834 | faster |
| WorldMapPoints.run[points=200] | 0 to 0.1 | 192 us/op | 90.14 us/op | 2.146x | 1.911 to 2.411 | faster |
| WorldMapPoints.run[points=200] | 0.1 to 0.2 | 118.2 us/op | 60.28 us/op | 1.966x | 1.858 to 2.079 | faster |
| WorldMapPoints.run[points=200] | 0.2 to 0.5 | 108 us/op | 55.58 us/op | 1.953x | 1.813 to 2.104 | faster |
| WorldMapPoints.run[points=200] | 0.5 to 1 | 97.44 us/op | 49.19 us/op | 1.981x | 1.944 to 2.018 | faster |
| WorldMapPoints.run[points=200] | 1 to 2 | 105.7 us/op | 50.55 us/op | 2.095x | 2.004 to 2.189 | faster |
| WorldMapPoints.run[points=200] | 2 to 4 | 104.2 us/op | 50.94 us/op | 2.056x | 1.935 to 2.184 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 0 to 0.1 | 2479 us/op | 1079 us/op | 2.194x | 1.478 to 3.258 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 0.1 to 0.2 | 487.5 us/op | 153.4 us/op | 3.084x | 2.592 to 3.670 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 0.2 to 0.5 | 216.9 us/op | 79.57 us/op | 2.720x | 2.461 to 3.007 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 0.5 to 1 | 196.9 us/op | 65.28 us/op | 3.018x | 2.897 to 3.144 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 1 to 2 | 192.7 us/op | 66.29 us/op | 2.909x | 2.704 to 3.129 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 2 to 4 | 191.5 us/op | 65.31 us/op | 2.930x | 2.757 to 3.114 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0 to 0.1 | 2115 us/op | 992.3 us/op | 2.035x | 1.346 to 3.075 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0.1 to 0.2 | 575.8 us/op | 160.1 us/op | 3.251x | 2.314 to 4.568 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0.2 to 0.5 | 216.5 us/op | 75.74 us/op | 2.843x | 2.583 to 3.129 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0.5 to 1 | 187.9 us/op | 63.71 us/op | 2.949x | 2.913 to 2.985 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 1 to 2 | 202 us/op | 65.81 us/op | 3.037x | 2.868 to 3.215 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 2 to 4 | 193.4 us/op | 65.19 us/op | 2.952x | 2.783 to 3.130 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0 to 0.1 | 2138 us/op | 290.1 us/op | 6.775x | 4.865 to 9.434 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0.1 to 0.2 | 747.5 us/op | 51.89 us/op | 11.340x | 7.263 to 17.707 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0.2 to 0.5 | 226.2 us/op | 36.28 us/op | 6.131x | 5.416 to 6.940 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0.5 to 1 | 183.5 us/op | 33.57 us/op | 5.475x | 5.244 to 5.717 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 1 to 2 | 182.5 us/op | 34.33 us/op | 5.320x | 4.865 to 5.818 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 2 to 4 | 181.6 us/op | 34.43 us/op | 5.279x | 5.054 to 5.514 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0 to 0.1 | 1829 us/op | 236.8 us/op | 7.416x | 6.543 to 8.405 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0.1 to 0.2 | 428.1 us/op | 49.86 us/op | 8.573x | 7.241 to 10.150 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0.2 to 0.5 | 212 us/op | 35.79 us/op | 5.873x | 5.342 to 6.456 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0.5 to 1 | 185.4 us/op | 33.27 us/op | 5.584x | 5.362 to 5.817 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 1 to 2 | 184.9 us/op | 34.14 us/op | 5.404x | 4.973 to 5.871 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 2 to 4 | 184.4 us/op | 34.26 us/op | 5.373x | 5.118 to 5.640 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0 to 0.1 | 1982 us/op | 1219 us/op | 1.558x | 1.225 to 1.983 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0.1 to 0.2 | 519 us/op | 236.4 us/op | 2.235x | 1.806 to 2.767 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0.2 to 0.5 | 232.5 us/op | 99.88 us/op | 2.323x | 2.098 to 2.573 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0.5 to 1 | 198.4 us/op | 80.86 us/op | 2.443x | 2.234 to 2.672 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 1 to 2 | 192.6 us/op | 83.24 us/op | 2.302x | 2.134 to 2.482 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 2 to 4 | 187.4 us/op | 82.52 us/op | 2.276x | 2.195 to 2.360 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 0 to 0.1 | 1926 us/op | 1316 us/op | 1.482x | 1.080 to 2.034 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 0.1 to 0.2 | 463.3 us/op | 199.6 us/op | 2.340x | 2.062 to 2.656 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 0.2 to 0.5 | 222 us/op | 101 us/op | 2.204x | 1.842 to 2.638 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 0.5 to 1 | 191.7 us/op | 80.94 us/op | 2.370x | 2.195 to 2.559 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 1 to 2 | 197.4 us/op | 81.43 us/op | 2.397x | 2.143 to 2.682 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 2 to 4 | 186.2 us/op | 80.33 us/op | 2.316x | 2.226 to 2.409 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
