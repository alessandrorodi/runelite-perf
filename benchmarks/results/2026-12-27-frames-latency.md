# compare: 188cf9ea3 vs 7fcdc4682

2026-12-27 22:35 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| FrameLatency.run[allocationKb=1331,scenario=crowd] | 3120 us/op | 2148 us/op | 1.452x | 1.357 to 1.555 | 1.4 MB → 1.4 MB | faster |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | 3596 us/op | 2458 us/op | 1.461x | 1.365 to 1.564 | 4.1 MB → 4.1 MB | faster |
| FrameLatency.run[allocationKb=512,scenario=crowd] | 3034 us/op | 2008 us/op | 1.511x | 1.421 to 1.606 | 556.2 KB → 608.3 KB | faster |

Latency percentiles, median across JVMs:

| Benchmark | Ref | p50 | p95 | p99 | p99.9 |
|---|---|--:|--:|--:|--:|
| FrameLatency.run[allocationKb=1331,scenario=crowd] | baseline | 3127 us/op | 3888 us/op | 5064 us/op | 6701 us/op |
| FrameLatency.run[allocationKb=1331,scenario=crowd] | candidate | 2089 us/op | 2988 us/op | 3724 us/op | 6047 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | baseline | 3633 us/op | 4456 us/op | 5328 us/op | 6578 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | candidate | 2425 us/op | 2947 us/op | 4191 us/op | 6358 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | baseline | 3076 us/op | 3820 us/op | 4896 us/op | 7897 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | candidate | 1970 us/op | 2593 us/op | 3385 us/op | 5352 us/op |

These are synthetic, offline measurements. They do not establish in-game FPS.
