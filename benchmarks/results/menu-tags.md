# compare: 7529ad0fa vs b5f7f210c

2026-12-27 22:12 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `80a80246f52a`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| MenuTags.run[entries=100] | 19.61 us/op | 3.83 us/op | 5.081x | 4.298 to 6.008 | 59.1 KB → 10.1 KB | faster |
| MenuTags.run[entries=14] | 2.526 us/op | 0.5638 us/op | 4.464x | 3.911 to 5.095 | 8.3 KB → 1.4 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
