# compare: 314db6d76 vs 740563745

2026-12-27 23:11 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 3734 us/op | 2996 us/op | 1.246x | 1.208 to 1.286 | 374.3 KB → 93.9 KB | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 2245 us/op | 2044 us/op | 1.098x | 1.077 to 1.121 | 88.2 KB → 24.0 KB | faster |
| Frame.run[allocationKb=0,scenario=idle] | 37.4 us/op | 35.84 us/op | 1.042x | 0.978 to 1.110 | 9.6 KB → 3.5 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 7146 us/op | 6002 us/op | 1.190x | 1.150 to 1.232 | 1.0 MB → 235.4 KB | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 7913 us/op | 7678 us/op | 1.030x | 0.996 to 1.065 | 2.4 MB → 2.2 MB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 5654 us/op | 6165 us/op | 0.919x | 0.827 to 1.021 | 2.2 MB → 2.0 MB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 2826 us/op | 2459 us/op | 1.150x | 1.115 to 1.185 | 447.3 KB → 330.8 KB | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 1605 us/op | 1552 us/op | 1.034x | 0.988 to 1.082 | 406.9 KB → 286.5 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1521 us/op | 1184 us/op | 1.285x | 1.228 to 1.346 | 134.8 KB → 41.3 KB | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 931.5 us/op | 824.4 us/op | 1.128x | 1.046 to 1.217 | 147.4 KB → 34.4 KB | faster |
| TileOverlay.run[tiles=10] | 309.6 us/op | 229.5 us/op | 1.349x | 1.304 to 1.395 | 24.9 KB → 8.5 KB | faster |
| TileOverlay.run[tiles=200] | 5928 us/op | 4766 us/op | 1.244x | 1.170 to 1.323 | 796.0 KB → 198.5 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
