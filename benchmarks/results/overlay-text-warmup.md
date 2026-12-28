# compare: 246262884 vs 5f6a36048

2026-12-28 00:30 UTC, profile `standard`, 8 JVMs per variant, slice `core`, harness `0d2e90bbc223`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0 to 0.1 | 426.2 us/op | 396 us/op | 1.077x | 1.035 to 1.122 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.1 to 0.2 | 276.2 us/op | 238.1 us/op | 1.163x | 1.093 to 1.237 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.2 to 0.5 | 237.5 us/op | 186.3 us/op | 1.275x | 1.237 to 1.315 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 0.5 to 1 | 218.5 us/op | 172.2 us/op | 1.269x | 1.246 to 1.292 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 1 to 2 | 203.2 us/op | 160.3 us/op | 1.268x | 1.242 to 1.294 | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 2 to 4 | 202 us/op | 163 us/op | 1.240x | 1.219 to 1.261 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0 to 0.1 | 417.4 us/op | 359.5 us/op | 1.162x | 1.114 to 1.212 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.1 to 0.2 | 279.9 us/op | 211 us/op | 1.325x | 1.200 to 1.462 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.2 to 0.5 | 230 us/op | 170.2 us/op | 1.352x | 1.262 to 1.449 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 0.5 to 1 | 206.5 us/op | 150.8 us/op | 1.369x | 1.326 to 1.414 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 1 to 2 | 196.2 us/op | 141.2 us/op | 1.389x | 1.365 to 1.415 | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 2 to 4 | 193 us/op | 142.7 us/op | 1.353x | 1.328 to 1.380 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
