# compare: a58514c7a vs exp/model-outlines (f34587e74)

2026-12-27 18:53 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `b7201625e3ef`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelOutlines.run[faces=600,feather=0,npcs=50,width=2] | 1789 us/op | 1137 us/op | 1.575x | 1.435 to 1.730 | 21 B → 13 B | faster |
| ModelOutlines.run[faces=600,feather=0,npcs=50,width=4] | 2255 us/op | 1180 us/op | 1.912x | 1.822 to 2.006 | 26 B → 14 B | faster |
| ModelOutlines.run[faces=600,feather=4,npcs=50,width=2] | 1807 us/op | 1312 us/op | 1.377x | 1.322 to 1.434 | 21 B → 16 B | faster |
| ModelOutlines.run[faces=600,feather=4,npcs=50,width=4] | 2333 us/op | 1782 us/op | 1.310x | 1.224 to 1.402 | 27 B → 21 B | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
