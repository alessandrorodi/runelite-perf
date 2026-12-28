# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 02:51 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `55758eff31da`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| StartupCorePlugins.run | 724 ms/op | 719.9 ms/op | 1.006x | 0.986 to 1.026 | 136.6 MB → 123.5 MB | same |
| StartupRegisterEvents.run[externalPlugins=0] | 69.31 ms/op | 72.74 ms/op | 0.953x | 0.887 to 1.025 | 155.1 MB → 141.9 MB | inconclusive |
| StartupRegisterEvents.run[externalPlugins=120] | 136.6 ms/op | 127.6 ms/op | 1.071x | 0.989 to 1.159 | 204.1 MB → 190.9 MB | inconclusive |
| StartupTotal.run[externalPlugins=0] | 1317 ms/op | 1299 ms/op | 1.014x | 0.999 to 1.029 | 161.8 MB → 148.0 MB | same |
| StartupTotal.run[externalPlugins=120] | 1600 ms/op | 1561 ms/op | 1.026x | 0.987 to 1.066 | 214.7 MB → 200.8 MB | inconclusive |
| StartupTotal.run[externalPlugins=50] | 1451 ms/op | 1409 ms/op | 1.030x | 1.014 to 1.046 | 183.7 MB → 169.9 MB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
