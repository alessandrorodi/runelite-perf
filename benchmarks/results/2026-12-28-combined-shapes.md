# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 01:50 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Clickboxes.run[count=10,faces=1000] | 2624 us/op | 558.2 us/op | 4.705x | 4.441 to 4.983 | 515.1 KB → 373.2 KB | faster |
| Clickboxes.run[count=10,faces=200] | 498.8 us/op | 163.4 us/op | 3.061x | 2.728 to 3.434 | 139.2 KB → 116.8 KB | faster |
| Clickboxes.run[count=10,faces=4000] | 1.078e+04 us/op | 1837 us/op | 5.865x | 5.694 to 6.041 | 1.9 MB → 1.3 MB | faster |
| ConvexHulls.run[count=50,faces=1000] | 863.4 us/op | 256.7 us/op | 3.364x | 3.226 to 3.509 | 217.2 KB → 231.4 KB | faster |
| ConvexHulls.run[count=50,faces=200] | 202.6 us/op | 82.75 us/op | 2.446x | 2.206 to 2.711 | 54.3 KB → 75.8 KB | faster |
| ConvexHulls.run[count=50,faces=3000] | 2754 us/op | 700.1 us/op | 3.924x | 3.584 to 4.296 | 618.3 KB → 628.8 KB | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 1.661e+04 us/op | 5834 us/op | 2.850x | 2.643 to 3.074 | 2.6 MB → 2.2 MB | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 1.682e+04 us/op | 4721 us/op | 3.566x | 3.310 to 3.841 | 2.5 MB → 2.0 MB | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 2788 us/op | 1885 us/op | 1.478x | 1.431 to 1.528 | 222.9 KB → 331.4 KB | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 2664 us/op | 1194 us/op | 2.231x | 2.169 to 2.295 | 222.8 KB → 285.8 KB | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1662 us/op | 915 us/op | 1.816x | 1.780 to 1.853 | 12.9 KB → 41.3 KB | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 1660 us/op | 636 us/op | 2.610x | 2.503 to 2.721 | 12.9 KB → 33.5 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
