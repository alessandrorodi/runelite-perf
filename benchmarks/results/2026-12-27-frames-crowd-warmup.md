# compare: 188cf9ea3 vs 7fcdc4682

2026-12-27 22:11 UTC, profile `standard`, 20 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=crowd] | 0 to 0.1 | 1.365e+04 us/op | 9577 us/op | 1.403x | 1.219 to 1.616 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 0.1 to 0.2 | 5373 us/op | 2946 us/op | 1.812x | 1.551 to 2.117 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 0.2 to 0.5 | 4296 us/op | 2130 us/op | 1.960x | 1.746 to 2.199 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 0.5 to 1 | 3136 us/op | 2010 us/op | 1.564x | 1.500 to 1.632 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 1 to 2 | 2950 us/op | 1905 us/op | 1.547x | 1.483 to 1.613 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 2 to 4 | 2992 us/op | 1994 us/op | 1.499x | 1.465 to 1.534 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
