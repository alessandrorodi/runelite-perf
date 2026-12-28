# aa: 188cf9ea3 vs 188cf9ea3

2026-12-28 04:56 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `55758eff31da`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 3760 us/op | 3956 us/op | 0.952x | 0.898 to 1.008 | 44 B → 46 B | inconclusive |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 3738 us/op | 3821 us/op | 0.979x | 0.935 to 1.024 | 43 B → 44 B | inconclusive |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 734.8 us/op | 763.9 us/op | 0.963x | 0.896 to 1.035 | 9 B → 9 B | inconclusive |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 785.7 us/op | 767.6 us/op | 1.019x | 0.834 to 1.244 | 9 B → 9 B | inconclusive |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 1.207e+04 us/op | 1.269e+04 us/op | 0.952x | 0.882 to 1.028 | 140 B → 153 B | inconclusive |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 1.196e+04 us/op | 1.233e+04 us/op | 0.970x | 0.927 to 1.016 | 138 B → 142 B | inconclusive |
| WorldMapPoints.run[points=1600] | 300 us/op | 337.6 us/op | 0.895x | 0.764 to 1.050 | 75.0 KB → 75.0 KB | inconclusive |
| WorldMapPoints.run[points=200] | 98.48 us/op | 97.32 us/op | 1.011x | 0.948 to 1.078 | 19.9 KB → 19.1 KB | inconclusive |
| XpGlobes.run[framesPerDrop=1,place=corner] | 185.2 us/op | 193.1 us/op | 0.960x | 0.878 to 1.050 | 3.0 KB → 3.0 KB | inconclusive |
| XpGlobes.run[framesPerDrop=1,place=top] | 184.2 us/op | 195.1 us/op | 0.947x | 0.856 to 1.049 | 3.0 KB → 3.0 KB | inconclusive |
| XpGlobes.run[framesPerDrop=128,place=corner] | 179.9 us/op | 180.5 us/op | 0.998x | 0.868 to 1.147 | 3.0 KB → 3.0 KB | inconclusive |
| XpGlobes.run[framesPerDrop=128,place=top] | 173.4 us/op | 181.7 us/op | 0.956x | 0.875 to 1.044 | 3.0 KB → 3.0 KB | inconclusive |
| XpGlobes.run[framesPerDrop=2,place=corner] | 181.9 us/op | 182.6 us/op | 0.996x | 0.975 to 1.017 | 3.0 KB → 3.0 KB | same |
| XpGlobes.run[framesPerDrop=2,place=top] | 192.7 us/op | 193.3 us/op | 1.002x | 0.900 to 1.117 | 3.0 KB → 3.0 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
