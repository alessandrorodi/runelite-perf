# compare: 7529ad0fa vs 1d2032021

2026-12-27 22:06 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `4bfb1df595ef`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| WorldMapPoints.run[points=1600] | 310.2 us/op | 173.2 us/op | 1.786x | 1.615 to 1.975 | 75.0 KB → 6.2 KB | faster |
| WorldMapPoints.run[points=200] | 97.07 us/op | 50.34 us/op | 1.932x | 1.783 to 2.095 | 19.9 KB → 2.3 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
