# compare: 4efc2670d vs exp/direct-shapes (e624ca099)

2026-12-27 22:17 UTC, profile `standard`, 8 JVMs per variant, slice `core`, harness `d2ae030e358e`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 4031 us/op | 3532 us/op | 1.141x | 1.074 to 1.213 | 374.6 KB → 377.1 KB | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 2332 us/op | 2261 us/op | 1.032x | 0.987 to 1.078 | 88.4 KB → 88.4 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=idle] | 39.68 us/op | 40.36 us/op | 0.983x | 0.956 to 1.011 | 9.2 KB → 9.2 KB | inconclusive |
| Frame.run[allocationKb=0,scenario=overlays] | 7729 us/op | 6732 us/op | 1.146x | 1.068 to 1.229 | 1.0 MB → 1.0 MB | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 8497 us/op | 8336 us/op | 1.021x | 0.951 to 1.096 | 2.4 MB → 2.4 MB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 5987 us/op | 6165 us/op | 0.972x | 0.922 to 1.024 | 2.2 MB → 2.2 MB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 2952 us/op | 2703 us/op | 1.092x | 1.044 to 1.142 | 447.5 KB → 447.5 KB | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 1693 us/op | 1747 us/op | 0.973x | 0.899 to 1.052 | 406.7 KB → 407.4 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1589 us/op | 1370 us/op | 1.160x | 1.122 to 1.200 | 134.7 KB → 134.1 KB | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 965.9 us/op | 918.6 us/op | 1.053x | 0.984 to 1.128 | 147.3 KB → 148.6 KB | inconclusive |
| TileOverlay.run[tiles=10] | 321.3 us/op | 263.2 us/op | 1.223x | 1.170 to 1.278 | 24.9 KB → 24.6 KB | faster |
| TileOverlay.run[tiles=200] | 6161 us/op | 5521 us/op | 1.121x | 1.043 to 1.204 | 798.1 KB → 796.3 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
