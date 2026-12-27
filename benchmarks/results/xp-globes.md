# compare: 4c723a25f vs eb6fa273f

2026-12-27 23:35 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `d812de2a7a02`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| XpGlobes.run[framesPerDrop=1,place=corner] | 244.1 us/op | 83.88 us/op | 2.895x | 2.498 to 3.356 | 3.0 KB → 12.8 KB | faster |
| XpGlobes.run[framesPerDrop=1,place=top] | 240.9 us/op | 86.59 us/op | 2.769x | 2.080 to 3.686 | 3.0 KB → 12.7 KB | faster |
| XpGlobes.run[framesPerDrop=128,place=corner] | 218 us/op | 47.44 us/op | 4.664x | 3.948 to 5.510 | 3.0 KB → 14.3 KB | faster |
| XpGlobes.run[framesPerDrop=128,place=top] | 219 us/op | 44.34 us/op | 4.892x | 3.611 to 6.629 | 3.0 KB → 14.3 KB | faster |
| XpGlobes.run[framesPerDrop=2,place=corner] | 209.8 us/op | 97.94 us/op | 2.141x | 1.879 to 2.439 | 3.0 KB → 28.1 KB | faster |
| XpGlobes.run[framesPerDrop=2,place=top] | 232.4 us/op | 91.66 us/op | 2.518x | 2.108 to 3.007 | 3.0 KB → 28.2 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
