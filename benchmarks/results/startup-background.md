# compare: e31514429 vs 235c8a43f

2026-12-27 18:42 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `f54736a3119c`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| StartupCorePlugins.run | 1074 ms/op | 1003 ms/op | 1.068x | 0.994 to 1.148 | 136.8 MB → 123.3 MB | inconclusive |
| StartupRegisterEvents.run[externalPlugins=0] | 105.3 ms/op | 129.8 ms/op | 0.817x | 0.557 to 1.199 | 155.1 MB → 141.8 MB | inconclusive |
| StartupRegisterEvents.run[externalPlugins=120] | 194.3 ms/op | 179 ms/op | 1.089x | 0.965 to 1.228 | 204.1 MB → 190.7 MB | inconclusive |
| StartupTotal.run[externalPlugins=0] | 1928 ms/op | 1969 ms/op | 0.981x | 0.921 to 1.045 | 161.6 MB → 147.9 MB | inconclusive |
| StartupTotal.run[externalPlugins=120] | 2350 ms/op | 2327 ms/op | 1.010x | 0.924 to 1.104 | 214.7 MB → 200.9 MB | inconclusive |
| StartupTotal.run[externalPlugins=50] | 2167 ms/op | 2163 ms/op | 1.001x | 0.918 to 1.090 | 183.6 MB → 169.9 MB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
