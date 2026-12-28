# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 03:07 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ClientThreadDrain.run[tasks=1000] | 31.09 us/op | 30.81 us/op | 1.009x | 0.991 to 1.027 | 70.4 KB → 70.4 KB | same |
| ClientThreadDrain.run[tasks=10] | 0.2925 us/op | 0.2945 us/op | 0.993x | 0.978 to 1.008 | 808 B → 808 B | same |
| EventPost.run[plugins=10,throwing=0] | 0.04266 us/op | 0.04165 us/op | 1.025x | 0.964 to 1.090 | 24 B → 24 B | inconclusive |
| EventPost.run[plugins=10,throwing=3] | 2.735 us/op | 2.831 us/op | 0.966x | 0.926 to 1.008 | 2.1 KB → 2.1 KB | inconclusive |
| EventPost.run[plugins=100,throwing=0] | 0.4209 us/op | 0.4029 us/op | 1.043x | 0.978 to 1.113 | 24 B → 24 B | inconclusive |
| EventPost.run[plugins=100,throwing=3] | 3.032 us/op | 3.053 us/op | 0.993x | 0.955 to 1.033 | 2.1 KB → 2.1 KB | inconclusive |
| EventRegisterAll.run[plugins=120] | 1.13e+04 us/op | 1.129e+04 us/op | 1.000x | 0.908 to 1.100 | 6.7 MB → 6.7 MB | inconclusive |
| EventRegisterAll.run[plugins=50] | 4803 us/op | 4764 us/op | 1.007x | 0.877 to 1.155 | 2.6 MB → 2.7 MB | inconclusive |
| EventToggle.run[plugins=120] | 104.7 us/op | 101.5 us/op | 1.030x | 0.952 to 1.114 | 78.6 KB → 78.5 KB | inconclusive |
| EventToggle.run[plugins=30] | 90.58 us/op | 93.11 us/op | 0.974x | 0.922 to 1.029 | 60.3 KB → 60.5 KB | inconclusive |
| RenderCallbacks.run[callbacks=1,entities=2000] | 7.136 us/op | 7.084 us/op | 1.007x | 0.997 to 1.018 | 24 B → 24 B | same |
| RenderCallbacks.run[callbacks=4,entities=2000] | 19.6 us/op | 18.99 us/op | 1.031x | 0.955 to 1.112 | 24 B → 24 B | inconclusive |
| SchedulerTick.run[methods=100] | 1.697 us/op | 1.683 us/op | 1.008x | 0.980 to 1.037 | 0 B → 0 B | inconclusive |
| SchedulerTick.run[methods=10] | 0.2069 us/op | 0.2019 us/op | 1.024x | 0.961 to 1.091 | 0 B → 0 B | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
