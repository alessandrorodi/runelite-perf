# compare: origin/main (a58514c7a) vs exp/shape-rasterizer (dda5185d3)

2026-12-27 18:34 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `b7201625e3ef`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Highlights.run[count=50,faces=1000,kind=hull,still=1] | 3223 us/op | 3180 us/op | 1.013x | 0.936 to 1.096 | 237.1 KB → 447.9 KB | inconclusive |
| Highlights.run[count=50,faces=1000,kind=hull,still=5] | 3145 us/op | 1794 us/op | 1.751x | 1.549 to 1.979 | 237.2 KB → 407.6 KB | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 2660 us/op | 1816 us/op | 1.465x | 1.182 to 1.816 | 20.2 KB → 136.0 KB | faster |
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 2715 us/op | 1134 us/op | 2.397x | 2.060 to 2.788 | 292.3 KB → 146.8 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
