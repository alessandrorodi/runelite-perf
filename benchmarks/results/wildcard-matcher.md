# compare: 188cf9ea3 vs exp/wildcard-matcher (f807537f0)

2026-12-27 17:03 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `e03a96756915`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| NameMatching.run[names=100,patterns=50] | 3252 us/op | 379.5 us/op | 8.556x | 7.955 to 9.202 | 8.0 MB → 53.2 KB | faster |
| NameMatching.run[names=100,patterns=5] | 385.4 us/op | 69.2 us/op | 5.571x | 5.048 to 6.149 | 964.2 KB → 50.8 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
