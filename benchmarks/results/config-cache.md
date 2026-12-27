# compare: 188cf9ea3 vs exp/config-cache (7ec4b9f7b)

2026-12-27 17:30 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `5f027be11729`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ConfigReads.run[changing=false,settings=256] | 107 us/op | 5.826 us/op | 18.292x | 14.590 to 22.934 | 68.1 KB → 1.0 KB | faster |
| ConfigReads.run[changing=false,settings=512] | 714.8 us/op | 20.53 us/op | 34.944x | 28.622 to 42.662 | 226.6 KB → 2.1 KB | faster |
| ConfigReads.run[changing=false,settings=64] | 5.483 us/op | 1.256 us/op | 4.304x | 3.048 to 6.078 | 1.8 KB → 272 B | faster |
| ConfigReads.run[changing=true,settings=256] | 177.2 us/op | 44.25 us/op | 3.988x | 3.045 to 5.225 | 102.9 KB → 68.8 KB | faster |
| ConfigReads.run[changing=true,settings=512] | 741.2 us/op | 194.3 us/op | 3.815x | 3.206 to 4.541 | 218.9 KB → 143.3 KB | faster |
| ConfigReads.run[changing=true,settings=64] | 33.68 us/op | 11.79 us/op | 2.863x | 2.468 to 3.322 | 27.8 KB → 20.9 KB | faster |
| ConfigReadsThreaded.run[settings=256] | 457.9 us/op | 5.679 us/op | 80.541x | 71.602 to 90.596 | 34.7 KB → 1.0 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
