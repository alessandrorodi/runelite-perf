# aa: 188cf9ea3 vs 188cf9ea3

2026-12-27 20:53 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 4427 us/op | 4408 us/op | 1.004x | 0.938 to 1.073 | 48.5 KB → 48.4 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 2929 us/op | 2978 us/op | 0.984x | 0.903 to 1.073 | 35.6 KB → 35.6 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=idle] | 67.11 us/op | 66.06 us/op | 1.016x | 0.981 to 1.052 | 8.3 KB → 8.5 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 8420 us/op | 8316 us/op | 1.012x | 0.986 to 1.039 | 278.8 KB → 278.8 KB | inconclusive |
| FrameLatency.run[allocationKb=1331,scenario=crowd] | 3114 us/op | 3153 us/op | 0.988x | 0.927 to 1.054 | 1.4 MB → 1.4 MB | inconclusive |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | 3449 us/op | 3430 us/op | 1.006x | 0.979 to 1.033 | 4.1 MB → 4.1 MB | inconclusive |
| FrameLatency.run[allocationKb=512,scenario=crowd] | 3023 us/op | 3038 us/op | 0.996x | 0.952 to 1.041 | 556.1 KB → 556.0 KB | inconclusive |

Latency percentiles, median across JVMs:

| Benchmark | Ref | p50 | p95 | p99 | p99.9 |
|---|---|--:|--:|--:|--:|
| FrameLatency.run[allocationKb=1331,scenario=crowd] | baseline | 3170 us/op | 3945 us/op | 4645 us/op | 6750 us/op |
| FrameLatency.run[allocationKb=1331,scenario=crowd] | candidate | 3195 us/op | 3911 us/op | 4746 us/op | 6504 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | baseline | 3473 us/op | 4293 us/op | 4611 us/op | 6324 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | candidate | 3518 us/op | 4268 us/op | 4827 us/op | 6283 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | baseline | 3088 us/op | 3854 us/op | 4566 us/op | 6595 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | candidate | 3105 us/op | 3799 us/op | 4445 us/op | 6668 us/op |

These are synthetic, offline measurements. They do not establish in-game FPS.
