# aa: 188cf9ea3 vs 188cf9ea3

2026-12-27 23:08 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 4498 us/op | 4357 us/op | 1.032x | 0.977 to 1.090 | 48.7 KB → 48.6 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 3067 us/op | 2972 us/op | 1.026x | 0.912 to 1.155 | 35.7 KB → 35.7 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=idle] | 70.17 us/op | 71.46 us/op | 0.982x | 0.933 to 1.033 | 9.1 KB → 8.6 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 9359 us/op | 8518 us/op | 1.085x | 0.885 to 1.331 | 279.0 KB → 279.0 KB | inconclusive |
| FrameLatency.run[allocationKb=1331,scenario=crowd] | 3253 us/op | 3124 us/op | 1.040x | 0.987 to 1.097 | 1.4 MB → 1.4 MB | inconclusive |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | 3570 us/op | 3498 us/op | 1.021x | 0.967 to 1.077 | 4.1 MB → 4.1 MB | inconclusive |
| FrameLatency.run[allocationKb=512,scenario=crowd] | 3226 us/op | 3009 us/op | 1.070x | 0.978 to 1.170 | 556.2 KB → 556.2 KB | inconclusive |
| TileOverlay.run[tiles=10] | 355.2 us/op | 351 us/op | 1.012x | 0.991 to 1.033 | 1.9 KB → 1.9 KB | inconclusive |
| TileOverlay.run[tiles=200] | 8149 us/op | 6781 us/op | 1.177x | 0.905 to 1.531 | 31.7 KB → 31.7 KB | inconclusive |

Latency percentiles, median across JVMs:

| Benchmark | Ref | p50 | p95 | p99 | p99.9 |
|---|---|--:|--:|--:|--:|
| FrameLatency.run[allocationKb=1331,scenario=crowd] | baseline | 3260 us/op | 4385 us/op | 5609 us/op | 6619 us/op |
| FrameLatency.run[allocationKb=1331,scenario=crowd] | candidate | 3174 us/op | 3943 us/op | 4813 us/op | 7463 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | baseline | 3617 us/op | 4456 us/op | 5480 us/op | 6636 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | candidate | 3484 us/op | 4264 us/op | 4589 us/op | 6423 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | baseline | 3195 us/op | 4479 us/op | 5435 us/op | 7438 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | candidate | 3072 us/op | 3822 us/op | 5036 us/op | 6554 us/op |

These are synthetic, offline measurements. They do not establish in-game FPS.
