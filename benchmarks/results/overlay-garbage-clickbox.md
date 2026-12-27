# compare: 314db6d76 vs 740563745

2026-12-27 23:17 UTC, profile `standard`, 12 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Highlights.run[count=50,faces=1000,kind=clickbox,still=5] | 6464 us/op | 6569 us/op | 0.983x | 0.939 to 1.029 | 2.2 MB → 2.0 MB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
