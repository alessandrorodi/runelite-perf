# compare: 188cf9ea3 vs 4e28d0333

2026-12-27 21:39 UTC, profile `standard`, 20 JVMs per variant, slice `core`, harness `c27c9e41da38`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0 to 0.1 | 1.58e+04 us/op | 1.091e+04 us/op | 1.454x | 1.108 to 1.908 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.1 to 0.2 | 4805 us/op | 2552 us/op | 1.848x | 1.600 to 2.134 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.2 to 0.5 | 4559 us/op | 1595 us/op | 2.776x | 2.447 to 3.149 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 0.5 to 1 | 2129 us/op | 1452 us/op | 1.466x | 1.379 to 1.557 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1 to 2 | 2146 us/op | 1430 us/op | 1.496x | 1.376 to 1.627 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 2 to 4 | 2132 us/op | 1485 us/op | 1.434x | 1.372 to 1.500 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0 to 0.1 | 1.887e+04 us/op | 6917 us/op | 2.842x | 2.269 to 3.561 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.1 to 0.2 | 5507 us/op | 1271 us/op | 3.923x | 3.231 to 4.762 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.2 to 0.5 | 4012 us/op | 1214 us/op | 3.089x | 2.536 to 3.763 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 0.5 to 1 | 3188 us/op | 900.7 us/op | 3.545x | 3.172 to 3.961 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 1 to 2 | 2190 us/op | 847.8 us/op | 2.563x | 2.347 to 2.799 | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 2 to 4 | 2115 us/op | 881.5 us/op | 2.387x | 2.270 to 2.511 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
