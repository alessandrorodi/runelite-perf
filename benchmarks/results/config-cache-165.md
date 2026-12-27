# compare: 188cf9ea3 vs 7ec4b9f7b

2026-12-27 17:33 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `5f027be11729`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ConfigReads.run[changing=false,settings=165] | 16.8 us/op | 3.878 us/op | 4.291x | 3.250 to 5.666 | 4.5 KB → 680 B | faster |
| ConfigReads.run[changing=true,settings=165] | 93.71 us/op | 28.99 us/op | 3.234x | 2.815 to 3.715 | 65.3 KB → 46.6 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
