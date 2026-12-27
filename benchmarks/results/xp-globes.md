# compare: 35cb8ef67 vs aabf6e04d

2026-12-27 22:37 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `b89d88b2af79`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| XpGlobes.run[framesPerDrop=1,globes=1] | 44.4 us/op | 17.29 us/op | 2.568x | 2.537 to 2.599 | 1.0 KB → 3.4 KB | faster |
| XpGlobes.run[framesPerDrop=1,globes=4] | 183 us/op | 71.08 us/op | 2.575x | 2.488 to 2.665 | 3.0 KB → 12.6 KB | faster |
| XpGlobes.run[framesPerDrop=128,globes=1] | 38.99 us/op | 8.701 us/op | 4.481x | 4.203 to 4.778 | 1.0 KB → 3.8 KB | faster |
| XpGlobes.run[framesPerDrop=128,globes=4] | 175 us/op | 39.91 us/op | 4.404x | 3.941 to 4.921 | 3.0 KB → 15.5 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
