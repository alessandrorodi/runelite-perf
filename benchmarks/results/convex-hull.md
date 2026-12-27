# compare: 188cf9ea3 vs exp/convex-hull (1f4876e39)

2026-12-27 17:07 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `2debac49fe4a`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 11.0.33.1+1-post-1ubuntu1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ConvexHulls.run[count=50,faces=1000] | 1160 us/op | 324.1 us/op | 3.580x | 3.442 to 3.723 | 217.2 KB → 231.4 KB | faster |
| ConvexHulls.run[count=50,faces=200] | 243.2 us/op | 108.9 us/op | 2.234x | 2.166 to 2.304 | 54.3 KB → 75.8 KB | faster |
| ConvexHulls.run[count=50,faces=3000] | 3404 us/op | 887.9 us/op | 3.838x | 3.605 to 4.086 | 618.3 KB → 628.8 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
