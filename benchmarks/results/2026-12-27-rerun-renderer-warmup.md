# compare: 188cf9ea3 vs 4e28d0333

2026-12-27 22:00 UTC, profile `standard`, 20 JVMs per variant, slice `client`, harness `a20883d4723d`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| OverlayRendering.run[overlays=100,throwing=5] | 0 to 0.1 | 1.266e+05 us/op | 1.222e+05 us/op | 1.034x | 0.969 to 1.103 | inconclusive |
| OverlayRendering.run[overlays=100,throwing=5] | 0.1 to 0.2 | 971.1 us/op | 766.1 us/op | 1.287x | 1.164 to 1.422 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 0.2 to 0.5 | 549.8 us/op | 315.7 us/op | 1.750x | 1.653 to 1.854 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 0.5 to 1 | 495.7 us/op | 272.6 us/op | 1.819x | 1.770 to 1.870 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 1 to 2 | 498.7 us/op | 282 us/op | 1.768x | 1.716 to 1.822 | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 2 to 4 | 526.8 us/op | 263.4 us/op | 1.999x | 1.903 to 2.100 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
