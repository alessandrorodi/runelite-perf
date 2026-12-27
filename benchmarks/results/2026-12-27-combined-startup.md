# compare: 188cf9ea3 vs a58514c7a

2026-12-27 19:43 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `309734dcda43`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| StartupCorePlugins.run | 812.2 ms/op | 788.7 ms/op | 1.029x | 0.908 to 1.167 | 136.6 MB → 136.7 MB | inconclusive |
| StartupRegisterEvents.run[externalPlugins=0] | 76.62 ms/op | 70.52 ms/op | 1.080x | 0.886 to 1.315 | 155.0 MB → 154.9 MB | inconclusive |
| StartupRegisterEvents.run[externalPlugins=120] | 154.2 ms/op | 144.6 ms/op | 1.065x | 0.979 to 1.158 | 204.0 MB → 203.9 MB | inconclusive |
| StartupTotal.run[externalPlugins=0] | 1488 ms/op | 1430 ms/op | 1.039x | 0.904 to 1.193 | 161.7 MB → 161.5 MB | inconclusive |
| StartupTotal.run[externalPlugins=120] | 1700 ms/op | 1753 ms/op | 0.969x | 0.884 to 1.062 | 214.5 MB → 214.7 MB | inconclusive |
| StartupTotal.run[externalPlugins=50] | 1570 ms/op | 1546 ms/op | 1.016x | 0.946 to 1.092 | 183.6 MB → 183.5 MB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
