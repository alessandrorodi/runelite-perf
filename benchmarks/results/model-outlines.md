# compare: origin/main (a58514c7a) vs exp/model-outlines (d4d395368)

2026-12-27 18:29 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `b7201625e3ef`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelOutlines.run[faces=600,feather=0,npcs=50,width=2] | 1892 us/op | 1231 us/op | 1.540x | 1.341 to 1.768 | 22 B → 14 B | faster |
| ModelOutlines.run[faces=600,feather=0,npcs=50,width=4] | 2356 us/op | 1291 us/op | 1.827x | 1.663 to 2.008 | 28 B → 15 B | faster |
| ModelOutlines.run[faces=600,feather=4,npcs=50,width=2] | 1917 us/op | 1456 us/op | 1.317x | 1.216 to 1.427 | 22 B → 17 B | faster |
| ModelOutlines.run[faces=600,feather=4,npcs=50,width=4] | 2705 us/op | 1973 us/op | 1.369x | 1.280 to 1.464 | 32 B → 23 B | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
