# compare: 188cf9ea3 vs 7fcdc4682

2026-12-27 22:25 UTC, profile `standard`, 20 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 0 to 0.1 | 2.454e+04 us/op | 1.395e+04 us/op | 1.731x | 1.474 to 2.032 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 0.1 to 0.2 | 8480 us/op | 4721 us/op | 1.793x | 1.688 to 1.904 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 0.2 to 0.5 | 6748 us/op | 3980 us/op | 1.680x | 1.569 to 1.799 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 0.5 to 1 | 6303 us/op | 3225 us/op | 1.941x | 1.837 to 2.052 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 1 to 2 | 4376 us/op | 3098 us/op | 1.412x | 1.391 to 1.433 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 2 to 4 | 4506 us/op | 3170 us/op | 1.422x | 1.395 to 1.449 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0 to 0.1 | 3.794e+04 us/op | 2.065e+04 us/op | 1.906x | 1.667 to 2.178 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0.1 to 0.2 | 2.404e+04 us/op | 7498 us/op | 2.827x | 2.224 to 3.593 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0.2 to 0.5 | 1.772e+04 us/op | 5501 us/op | 3.112x | 2.754 to 3.516 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0.5 to 1 | 8059 us/op | 5187 us/op | 1.551x | 1.512 to 1.590 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 1 to 2 | 7636 us/op | 5650 us/op | 1.352x | 1.327 to 1.377 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 2 to 4 | 8422 us/op | 6034 us/op | 1.396x | 1.355 to 1.437 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
