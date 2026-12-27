# compare: 188cf9ea3 vs exp/wildcard-matcher (2137f6a4c)

2026-12-27 16:55 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `6509f89e82ce`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| NameMatching.run[names=100,patterns=50] | 3586 us/op | 467.9 us/op | 7.661x | 7.086 to 8.282 | 8.0 MB → 53.1 KB | faster |
| NameMatching.run[names=100,patterns=5] | 410.3 us/op | 78.92 us/op | 5.213x | 4.568 to 5.949 | 963.7 KB → 50.8 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
