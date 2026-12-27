# compare: 188cf9ea3 vs a58514c7a

2026-12-27 19:03 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Clickboxes.run[count=10,faces=1000] | 2794 us/op | 619.4 us/op | 4.520x | 3.966 to 5.152 | 515.1 KB → 373.2 KB | faster |
| Clickboxes.run[count=10,faces=200] | 522.1 us/op | 170.8 us/op | 3.074x | 2.680 to 3.526 | 139.2 KB → 116.8 KB | faster |
| Clickboxes.run[count=10,faces=4000] | 1.16e+04 us/op | 2066 us/op | 5.622x | 5.180 to 6.103 | 1.9 MB → 1.3 MB | faster |
| ConvexHulls.run[count=50,faces=1000] | 962.3 us/op | 269.4 us/op | 3.562x | 3.198 to 3.968 | 217.2 KB → 231.4 KB | faster |
| ConvexHulls.run[count=50,faces=200] | 218.2 us/op | 87.78 us/op | 2.486x | 2.386 to 2.591 | 54.3 KB → 75.8 KB | faster |
| ConvexHulls.run[count=50,faces=3000] | 3040 us/op | 755.8 us/op | 4.007x | 3.511 to 4.573 | 618.3 KB → 628.8 KB | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 1.799e+04 us/op | 6202 us/op | 2.896x | 2.582 to 3.249 | 2.6 MB → 1.9 MB | faster |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 1.784e+04 us/op | 6034 us/op | 2.957x | 2.845 to 3.074 | 2.6 MB → 1.9 MB | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 2957 us/op | 2253 us/op | 1.313x | 1.229 to 1.403 | 222.8 KB → 237.1 KB | faster |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 2825 us/op | 2184 us/op | 1.294x | 1.254 to 1.335 | 222.7 KB → 237.2 KB | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1756 us/op | 1824 us/op | 0.964x | 0.894 to 1.039 | 12.9 KB → 20.2 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 1781 us/op | 1790 us/op | 0.995x | 0.968 to 1.023 | 12.9 KB → 292.1 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
