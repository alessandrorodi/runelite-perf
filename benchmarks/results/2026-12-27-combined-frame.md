# compare: 188cf9ea3 vs a58514c7a

2026-12-27 18:52 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 4933 us/op | 4940 us/op | 0.998x | 0.849 to 1.174 | 48.6 KB → 66.4 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=crowd] | 3378 us/op | 2955 us/op | 1.140x | 1.055 to 1.231 | 35.6 KB → 42.6 KB | faster |
| Frame.run[allocationKb=0,scenario=idle] | 80.68 us/op | 45.42 us/op | 1.783x | 1.548 to 2.053 | 8.5 KB → 9.1 KB | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 1.012e+04 us/op | 9172 us/op | 1.102x | 0.995 to 1.221 | 278.9 KB → 374.4 KB | inconclusive |
| FrameLatency.run[allocationKb=1331,scenario=crowd] | 3405 us/op | 3382 us/op | 1.006x | 0.934 to 1.084 | 1.4 MB → 1.4 MB | inconclusive |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | 4150 us/op | 4010 us/op | 1.034x | 0.918 to 1.165 | 4.1 MB → 4.1 MB | inconclusive |
| FrameLatency.run[allocationKb=512,scenario=crowd] | 3207 us/op | 3367 us/op | 0.955x | 0.862 to 1.058 | 556.2 KB → 563.3 KB | inconclusive |

Latency percentiles, median across JVMs:

| Benchmark | Ref | p50 | p95 | p99 | p99.9 |
|---|---|--:|--:|--:|--:|
| FrameLatency.run[allocationKb=1331,scenario=crowd] | baseline | 3396 us/op | 5135 us/op | 5700 us/op | 6578 us/op |
| FrameLatency.run[allocationKb=1331,scenario=crowd] | candidate | 3330 us/op | 4864 us/op | 5876 us/op | 8929 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | baseline | 4157 us/op | 5861 us/op | 6502 us/op | 8110 us/op |
| FrameLatency.run[allocationKb=4096,scenario=crowd] | candidate | 4051 us/op | 5828 us/op | 6407 us/op | 7881 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | baseline | 3236 us/op | 4235 us/op | 5299 us/op | 8094 us/op |
| FrameLatency.run[allocationKb=512,scenario=crowd] | candidate | 3260 us/op | 4989 us/op | 5654 us/op | 8110 us/op |

These are synthetic, offline measurements. They do not establish in-game FPS.
