# compare: 188cf9ea3 vs a58514c7a

2026-12-27 20:15 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 0 to 0.1 | 3.843e+04 us/op | 4.588e+04 us/op | 0.802x | 0.429 to 1.499 | inconclusive |
| Frame.run[allocationKb=0,scenario=camera] | 0.1 to 0.2 | 1.203e+04 us/op | 1.554e+04 us/op | 0.796x | 0.353 to 1.791 | inconclusive |
| Frame.run[allocationKb=0,scenario=camera] | 0.2 to 0.5 | 1.014e+04 us/op | 1.108e+04 us/op | 0.899x | 0.561 to 1.442 | inconclusive |
| Frame.run[allocationKb=0,scenario=camera] | 0.5 to 1 | 8169 us/op | 8895 us/op | 0.905x | 0.698 to 1.173 | inconclusive |
| Frame.run[allocationKb=0,scenario=camera] | 1 to 2 | 4881 us/op | 5323 us/op | 0.926x | 0.726 to 1.182 | inconclusive |
| Frame.run[allocationKb=0,scenario=camera] | 2 to 4 | 5364 us/op | 5070 us/op | 1.062x | 0.881 to 1.281 | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 0 to 0.1 | 1.701e+04 us/op | 2.268e+04 us/op | 0.755x | 0.552 to 1.033 | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 0.1 to 0.2 | 5701 us/op | 5848 us/op | 0.976x | 0.738 to 1.289 | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 0.2 to 0.5 | 5198 us/op | 4540 us/op | 1.120x | 0.707 to 1.775 | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 0.5 to 1 | 3684 us/op | 3836 us/op | 0.965x | 0.822 to 1.133 | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 1 to 2 | 3439 us/op | 3226 us/op | 1.066x | 0.876 to 1.298 | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 2 to 4 | 3406 us/op | 3262 us/op | 1.045x | 0.884 to 1.236 | inconclusive |
| Frame.run[allocationKb=0,scenario=idle] | 0 to 0.1 | 144.5 us/op | 126.8 us/op | 1.127x | 0.816 to 1.554 | inconclusive |
| Frame.run[allocationKb=0,scenario=idle] | 0.1 to 0.2 | 107.1 us/op | 53.91 us/op | 2.012x | 1.681 to 2.408 | faster |
| Frame.run[allocationKb=0,scenario=idle] | 0.2 to 0.5 | 75.94 us/op | 40.39 us/op | 1.884x | 1.789 to 1.984 | faster |
| Frame.run[allocationKb=0,scenario=idle] | 0.5 to 1 | 81.65 us/op | 45.2 us/op | 1.841x | 1.159 to 2.923 | faster |
| Frame.run[allocationKb=0,scenario=idle] | 1 to 2 | 80.29 us/op | 46.46 us/op | 1.740x | 1.345 to 2.252 | faster |
| Frame.run[allocationKb=0,scenario=idle] | 2 to 4 | 82.63 us/op | 43 us/op | 1.923x | 1.539 to 2.402 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0 to 0.1 | 5.381e+04 us/op | 7.95e+04 us/op | 0.715x | 0.452 to 1.132 | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 0.1 to 0.2 | 2.793e+04 us/op | 4.807e+04 us/op | 0.609x | 0.273 to 1.361 | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 0.2 to 0.5 | 2.49e+04 us/op | 1.818e+04 us/op | 1.351x | 0.805 to 2.268 | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 0.5 to 1 | 1.049e+04 us/op | 1.081e+04 us/op | 0.976x | 0.839 to 1.134 | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 1 to 2 | 9217 us/op | 9230 us/op | 1.006x | 0.765 to 1.323 | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 2 to 4 | 1.144e+04 us/op | 8900 us/op | 1.273x | 1.057 to 1.531 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
