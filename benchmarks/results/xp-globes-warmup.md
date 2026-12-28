# compare: 4c723a25f vs eb6fa273f

2026-12-27 23:41 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `d812de2a7a02`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| XpGlobes.run[framesPerDrop=1,place=corner] | 0 to 0.1 | 3310 us/op | 2733 us/op | 1.249x | 0.639 to 2.443 | inconclusive |
| XpGlobes.run[framesPerDrop=1,place=corner] | 0.1 to 0.2 | 535.4 us/op | 283.6 us/op | 1.950x | 1.238 to 3.072 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 0.2 to 0.5 | 281.3 us/op | 149.8 us/op | 2.120x | 1.106 to 4.063 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 0.5 to 1 | 222.5 us/op | 71.69 us/op | 3.104x | 2.929 to 3.289 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 1 to 2 | 218.9 us/op | 77.32 us/op | 2.832x | 2.557 to 3.137 | faster |
| XpGlobes.run[framesPerDrop=1,place=corner] | 2 to 4 | 223.2 us/op | 78.15 us/op | 2.832x | 2.377 to 3.375 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0 to 0.1 | 4310 us/op | 2318 us/op | 1.912x | 1.292 to 2.831 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0.1 to 0.2 | 702.4 us/op | 259.2 us/op | 2.644x | 1.491 to 4.687 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0.2 to 0.5 | 300.3 us/op | 107.6 us/op | 2.943x | 1.624 to 5.333 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 0.5 to 1 | 224.2 us/op | 75.7 us/op | 2.969x | 2.398 to 3.677 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 1 to 2 | 213.4 us/op | 78.48 us/op | 2.681x | 2.145 to 3.352 | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 2 to 4 | 208.5 us/op | 79.08 us/op | 2.640x | 2.299 to 3.031 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0 to 0.1 | 3294 us/op | 601.4 us/op | 5.463x | 2.830 to 10.546 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0.1 to 0.2 | 564.1 us/op | 71.35 us/op | 8.019x | 6.106 to 10.532 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0.2 to 0.5 | 284.6 us/op | 49.51 us/op | 5.514x | 3.526 to 8.623 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 0.5 to 1 | 200.1 us/op | 45.64 us/op | 4.355x | 3.623 to 5.235 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 1 to 2 | 203.1 us/op | 49.5 us/op | 4.101x | 3.749 to 4.486 | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 2 to 4 | 210.1 us/op | 43.28 us/op | 4.825x | 3.772 to 6.171 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0 to 0.1 | 4102 us/op | 698.3 us/op | 5.829x | 2.669 to 12.731 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0.1 to 0.2 | 656.9 us/op | 74.57 us/op | 8.815x | 5.020 to 15.479 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0.2 to 0.5 | 268 us/op | 50.1 us/op | 5.089x | 3.499 to 7.403 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 0.5 to 1 | 231.4 us/op | 46.1 us/op | 4.937x | 4.191 to 5.815 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 1 to 2 | 199.5 us/op | 53.16 us/op | 3.737x | 3.569 to 3.912 | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 2 to 4 | 209.9 us/op | 45.7 us/op | 4.577x | 3.765 to 5.565 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0 to 0.1 | 2851 us/op | 4054 us/op | 0.728x | 0.434 to 1.222 | inconclusive |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0.1 to 0.2 | 596.3 us/op | 459.8 us/op | 1.246x | 0.759 to 2.045 | inconclusive |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0.2 to 0.5 | 304 us/op | 160.6 us/op | 1.863x | 1.478 to 2.350 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 0.5 to 1 | 224.6 us/op | 96.15 us/op | 2.282x | 1.798 to 2.897 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 1 to 2 | 203 us/op | 99.09 us/op | 2.049x | 1.878 to 2.237 | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 2 to 4 | 222 us/op | 96.66 us/op | 2.292x | 1.878 to 2.796 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 0 to 0.1 | 2885 us/op | 3345 us/op | 0.877x | 0.512 to 1.503 | inconclusive |
| XpGlobes.run[framesPerDrop=2,place=top] | 0.1 to 0.2 | 635.2 us/op | 410.7 us/op | 1.560x | 0.956 to 2.546 | inconclusive |
| XpGlobes.run[framesPerDrop=2,place=top] | 0.2 to 0.5 | 345.8 us/op | 151 us/op | 2.283x | 1.590 to 3.278 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 0.5 to 1 | 223.3 us/op | 93.39 us/op | 2.338x | 1.799 to 3.039 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 1 to 2 | 214.3 us/op | 103.5 us/op | 2.070x | 1.792 to 2.390 | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 2 to 4 | 222.7 us/op | 96.48 us/op | 2.287x | 1.738 to 3.010 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
