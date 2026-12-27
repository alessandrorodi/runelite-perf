# compare: 35cb8ef67 vs aabf6e04d

2026-12-27 22:41 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `b89d88b2af79`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| XpGlobes.run[framesPerDrop=1,globes=1] | 0 to 0.1 | 388.8 us/op | 260.6 us/op | 1.501x | 1.194 to 1.886 | faster |
| XpGlobes.run[framesPerDrop=1,globes=1] | 0.1 to 0.2 | 123.4 us/op | 58.65 us/op | 2.379x | 1.316 to 4.304 | faster |
| XpGlobes.run[framesPerDrop=1,globes=1] | 0.2 to 0.5 | 51.72 us/op | 19.57 us/op | 2.639x | 2.433 to 2.863 | faster |
| XpGlobes.run[framesPerDrop=1,globes=1] | 0.5 to 1 | 44.86 us/op | 16.87 us/op | 2.660x | 2.559 to 2.764 | faster |
| XpGlobes.run[framesPerDrop=1,globes=1] | 1 to 2 | 45.19 us/op | 17.57 us/op | 2.572x | 2.463 to 2.685 | faster |
| XpGlobes.run[framesPerDrop=1,globes=1] | 2 to 4 | 44.83 us/op | 17.69 us/op | 2.534x | 2.457 to 2.614 | faster |
| XpGlobes.run[framesPerDrop=1,globes=4] | 0 to 0.1 | 1672 us/op | 1187 us/op | 1.418x | 1.306 to 1.540 | faster |
| XpGlobes.run[framesPerDrop=1,globes=4] | 0.1 to 0.2 | 451 us/op | 167.2 us/op | 2.768x | 1.776 to 4.313 | faster |
| XpGlobes.run[framesPerDrop=1,globes=4] | 0.2 to 0.5 | 200.2 us/op | 85.46 us/op | 2.375x | 1.841 to 3.064 | faster |
| XpGlobes.run[framesPerDrop=1,globes=4] | 0.5 to 1 | 187.4 us/op | 67.47 us/op | 2.778x | 2.728 to 2.829 | faster |
| XpGlobes.run[framesPerDrop=1,globes=4] | 1 to 2 | 185.4 us/op | 70.93 us/op | 2.612x | 2.493 to 2.737 | faster |
| XpGlobes.run[framesPerDrop=1,globes=4] | 2 to 4 | 183.7 us/op | 71.34 us/op | 2.575x | 2.530 to 2.621 | faster |
| XpGlobes.run[framesPerDrop=128,globes=1] | 0 to 0.1 | 345.6 us/op | 62.23 us/op | 5.464x | 4.309 to 6.930 | faster |
| XpGlobes.run[framesPerDrop=128,globes=1] | 0.1 to 0.2 | 84.84 us/op | 11.65 us/op | 7.090x | 5.087 to 9.881 | faster |
| XpGlobes.run[framesPerDrop=128,globes=1] | 0.2 to 0.5 | 56.62 us/op | 8.895 us/op | 6.350x | 5.694 to 7.081 | faster |
| XpGlobes.run[framesPerDrop=128,globes=1] | 0.5 to 1 | 39.78 us/op | 9.806 us/op | 4.054x | 3.816 to 4.306 | faster |
| XpGlobes.run[framesPerDrop=128,globes=1] | 1 to 2 | 38.4 us/op | 9.681 us/op | 3.967x | 3.870 to 4.067 | faster |
| XpGlobes.run[framesPerDrop=128,globes=1] | 2 to 4 | 38.86 us/op | 8.368 us/op | 4.644x | 4.535 to 4.756 | faster |
| XpGlobes.run[framesPerDrop=128,globes=4] | 0 to 0.1 | 1814 us/op | 313.8 us/op | 5.502x | 3.303 to 9.164 | faster |
| XpGlobes.run[framesPerDrop=128,globes=4] | 0.1 to 0.2 | 380.6 us/op | 51.63 us/op | 7.192x | 4.899 to 10.557 | faster |
| XpGlobes.run[framesPerDrop=128,globes=4] | 0.2 to 0.5 | 199.1 us/op | 42.81 us/op | 4.619x | 4.036 to 5.287 | faster |
| XpGlobes.run[framesPerDrop=128,globes=4] | 0.5 to 1 | 180.5 us/op | 43.12 us/op | 4.185x | 4.056 to 4.318 | faster |
| XpGlobes.run[framesPerDrop=128,globes=4] | 1 to 2 | 175.8 us/op | 43.33 us/op | 4.058x | 3.938 to 4.181 | faster |
| XpGlobes.run[framesPerDrop=128,globes=4] | 2 to 4 | 174.8 us/op | 37.7 us/op | 4.636x | 4.554 to 4.718 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
