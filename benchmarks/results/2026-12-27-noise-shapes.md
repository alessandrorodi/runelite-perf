# aa: 188cf9ea3 vs 188cf9ea3

2026-12-27 21:11 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Clickboxes.run[count=10,faces=1000] | 2821 us/op | 2747 us/op | 1.026x | 0.959 to 1.097 | 515.2 KB → 515.1 KB | inconclusive |
| Clickboxes.run[count=10,faces=200] | 517 us/op | 513.4 us/op | 1.007x | 1.001 to 1.013 | 139.2 KB → 139.2 KB | same |
| Clickboxes.run[count=10,faces=4000] | 1.122e+04 us/op | 1.172e+04 us/op | 0.958x | 0.892 to 1.029 | 1.9 MB → 1.9 MB | inconclusive |
| ConvexHulls.run[count=50,faces=1000] | 901.7 us/op | 900.1 us/op | 1.002x | 0.991 to 1.012 | 217.2 KB → 217.2 KB | same |
| ConvexHulls.run[count=50,faces=200] | 216.2 us/op | 221.3 us/op | 0.978x | 0.925 to 1.034 | 54.3 KB → 54.3 KB | inconclusive |
| ConvexHulls.run[count=50,faces=3000] | 2877 us/op | 2868 us/op | 1.003x | 0.854 to 1.179 | 618.3 KB → 618.3 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=1] | 1.744e+04 us/op | 1.751e+04 us/op | 0.996x | 0.988 to 1.004 | 2.6 MB → 2.6 MB | same |
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 1.742e+04 us/op | 1.772e+04 us/op | 0.983x | 0.945 to 1.023 | 2.5 MB → 2.5 MB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 2889 us/op | 2876 us/op | 1.005x | 0.965 to 1.046 | 222.8 KB → 222.8 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 2783 us/op | 2796 us/op | 0.996x | 0.946 to 1.048 | 222.7 KB → 222.7 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 1717 us/op | 1730 us/op | 0.992x | 0.965 to 1.019 | 12.9 KB → 12.9 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 1737 us/op | 1900 us/op | 0.918x | 0.817 to 1.032 | 12.9 KB → 12.9 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
