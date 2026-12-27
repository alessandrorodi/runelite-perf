# compare: 188cf9ea3 vs exp/clickbox-union (b516c935f)

2026-12-27 16:48 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `6509f89e82ce`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| Clickboxes.run[count=10,faces=1000] | 3720 us/op | 790.5 us/op | 4.702x | 3.807 to 5.807 | 515.8 KB → 373.8 KB | faster |
| Clickboxes.run[count=10,faces=200] | 713.8 us/op | 203.1 us/op | 3.508x | 3.123 to 3.939 | 138.8 KB → 116.0 KB | faster |
| Clickboxes.run[count=10,faces=4000] | 1.482e+04 us/op | 2696 us/op | 5.527x | 4.748 to 6.434 | 1.9 MB → 1.3 MB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
