# compare: 188cf9ea3 vs e27efe589

2026-12-27 18:13 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `b7201625e3ef`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Highlights.run[count=50,faces=1000,kind=tile,still=5] | 3313 us/op | 3272 us/op | 1.007x | 0.888 to 1.143 | 12.9 KB → 296.5 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
