# compare: 188cf9ea3 vs e27efe589

2026-12-27 18:12 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `b7201625e3ef`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Highlights.run[count=50,faces=1000,kind=tile,still=1] | 3071 us/op | 3376 us/op | 0.915x | 0.665 to 1.257 | 12.9 KB → 20.9 KB | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
