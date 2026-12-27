# compare: 188cf9ea3 vs a58514c7a

2026-12-27 20:46 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ClientThreadDrain.run[tasks=1000] | 31.46 us/op | 31.19 us/op | 1.009x | 0.978 to 1.040 | 70.4 KB → 70.4 KB | inconclusive |
| ClientThreadDrain.run[tasks=10] | 0.3022 us/op | 0.2938 us/op | 1.027x | 0.953 to 1.107 | 808 B → 808 B | inconclusive |
| EventPost.run[plugins=10,throwing=0] | 0.04165 us/op | 0.04231 us/op | 0.984x | 0.960 to 1.009 | 24 B → 24 B | inconclusive |
| EventPost.run[plugins=10,throwing=3] | 2.794 us/op | 2.777 us/op | 1.006x | 0.979 to 1.034 | 2.1 KB → 2.1 KB | inconclusive |
| EventPost.run[plugins=100,throwing=0] | 0.4158 us/op | 0.4282 us/op | 0.973x | 0.884 to 1.071 | 24 B → 24 B | inconclusive |
| EventPost.run[plugins=100,throwing=3] | 3.27 us/op | 3.074 us/op | 1.059x | 0.931 to 1.205 | 2.1 KB → 2.1 KB | inconclusive |
| EventRegisterAll.run[plugins=120] | 1.119e+04 us/op | 1.153e+04 us/op | 0.972x | 0.906 to 1.042 | 6.7 MB → 6.7 MB | inconclusive |
| EventRegisterAll.run[plugins=50] | 5157 us/op | 4646 us/op | 1.103x | 0.899 to 1.353 | 2.6 MB → 2.6 MB | inconclusive |
| EventToggle.run[plugins=120] | 99.3 us/op | 98.99 us/op | 1.003x | 0.959 to 1.049 | 78.2 KB → 78.6 KB | inconclusive |
| EventToggle.run[plugins=30] | 93.77 us/op | 94.87 us/op | 0.989x | 0.892 to 1.096 | 60.4 KB → 60.5 KB | inconclusive |
| RenderCallbacks.run[callbacks=1,entities=2000] | 7.088 us/op | 7.176 us/op | 0.988x | 0.965 to 1.011 | 24 B → 24 B | inconclusive |
| RenderCallbacks.run[callbacks=4,entities=2000] | 19.58 us/op | 19.86 us/op | 0.985x | 0.943 to 1.029 | 24 B → 24 B | inconclusive |
| SchedulerTick.run[methods=100] | 1.699 us/op | 1.763 us/op | 0.967x | 0.885 to 1.056 | 0 B → 0 B | inconclusive |
| SchedulerTick.run[methods=10] | 0.2056 us/op | 0.2047 us/op | 1.005x | 0.977 to 1.032 | 0 B → 0 B | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
