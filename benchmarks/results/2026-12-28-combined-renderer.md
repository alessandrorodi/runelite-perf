# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 02:28 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `55758eff31da`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ConfigReads.run[changing=false,settings=256] | 71.29 us/op | 3.415 us/op | 20.888x | 19.934 to 21.888 | 69.6 KB → 1.0 KB | faster |
| ConfigReads.run[changing=false,settings=512] | 327.8 us/op | 13.82 us/op | 23.858x | 19.885 to 28.626 | 225.0 KB → 2.1 KB | faster |
| ConfigReads.run[changing=false,settings=64] | 3.877 us/op | 0.6852 us/op | 5.614x | 4.679 to 6.736 | 1.8 KB → 272 B | faster |
| ConfigReads.run[changing=true,settings=256] | 104.9 us/op | 31.6 us/op | 3.321x | 3.193 to 3.454 | 102.3 KB → 68.8 KB | faster |
| ConfigReads.run[changing=true,settings=512] | 311.2 us/op | 74.59 us/op | 4.172x | 4.030 to 4.320 | 217.2 KB → 143.3 KB | faster |
| ConfigReads.run[changing=true,settings=64] | 24.85 us/op | 8.218 us/op | 3.024x | 2.949 to 3.101 | 27.7 KB → 20.8 KB | faster |
| ConfigReadsThreaded.run[settings=256] | 242.9 us/op | 4.633 us/op | 52.815x | 45.215 to 61.692 | 30.7 KB → 1.0 KB | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 477.6 us/op | 143.1 us/op | 3.338x | 3.188 to 3.496 | 61.0 KB → 33.3 KB | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 484.7 us/op | 149 us/op | 3.253x | 3.206 to 3.300 | 64.6 KB → 35.1 KB | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 98.08 us/op | 28.92 us/op | 3.391x | 3.300 to 3.484 | 13.4 KB → 8.0 KB | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 102.7 us/op | 33.64 us/op | 3.052x | 3.027 to 3.078 | 16.9 KB → 11.8 KB | faster |
| WorldMapPoints.run[points=1600] | 285.5 us/op | 163.1 us/op | 1.751x | 1.688 to 1.816 | 75.0 KB → 5.9 KB | faster |
| WorldMapPoints.run[points=200] | 94.32 us/op | 46.82 us/op | 2.015x | 1.982 to 2.048 | 19.9 KB → 2.3 KB | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 178.4 us/op | 63.83 us/op | 2.794x | 2.714 to 2.876 | 3.0 KB → 5.6 KB | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 178.3 us/op | 63.42 us/op | 2.811x | 2.753 to 2.870 | 3.0 KB → 5.7 KB | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 166.5 us/op | 31.81 us/op | 5.232x | 5.083 to 5.386 | 3.0 KB → 4.5 KB | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 166.3 us/op | 31.82 us/op | 5.225x | 5.132 to 5.320 | 3.0 KB → 4.5 KB | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 175.5 us/op | 75.5 us/op | 2.324x | 2.255 to 2.395 | 3.0 KB → 19.9 KB | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 175.6 us/op | 76.75 us/op | 2.288x | 2.232 to 2.345 | 3.0 KB → 19.9 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
