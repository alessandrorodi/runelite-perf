# compare: 188cf9ea3 vs 740563745

2026-12-27 23:14 UTC, profile `standard`, 2 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 5902 us/op | 3215 us/op | 1.835x | n/a | 48.9 KB → 94.4 KB | not enough rounds |
| Frame.run[allocationKb=0,scenario=crowd] | 3685 us/op | 2132 us/op | 1.728x | n/a | 35.8 KB → 24.0 KB | not enough rounds |
| Frame.run[allocationKb=0,scenario=idle] | 82.24 us/op | 36.72 us/op | 2.240x | n/a | 9.0 KB → 3.3 KB | not enough rounds |
| Frame.run[allocationKb=0,scenario=overlays] | 1.054e+04 us/op | 6180 us/op | 1.706x | n/a | 279.0 KB → 236.0 KB | not enough rounds |
| TileOverlay.run[tiles=10] | 453.9 us/op | 239 us/op | 1.901x | n/a | 1.9 KB → 8.5 KB | not enough rounds |
| TileOverlay.run[tiles=200] | 8861 us/op | 5054 us/op | 1.753x | n/a | 31.8 KB → 199.3 KB | not enough rounds |

These are synthetic, offline measurements. They do not establish in-game FPS.
