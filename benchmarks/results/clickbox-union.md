# compare: 188cf9ea3 vs exp/clickbox-union (8ef96e09e)

2026-12-27 17:01 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `e03a96756915`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Clickboxes.run[count=10,faces=1000] | 3510 us/op | 745.6 us/op | 4.721x | 4.048 to 5.505 | 515.6 KB → 373.2 KB | faster |
| Clickboxes.run[count=10,faces=200] | 655.6 us/op | 201.9 us/op | 3.254x | 3.016 to 3.510 | 139.8 KB → 116.8 KB | faster |
| Clickboxes.run[count=10,faces=4000] | 1.432e+04 us/op | 2298 us/op | 6.232x | 5.655 to 6.868 | 1.9 MB → 1.3 MB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
