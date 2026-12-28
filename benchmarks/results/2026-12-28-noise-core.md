# aa: 188cf9ea3 vs 188cf9ea3

2026-12-28 04:43 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| MenuTags.run[entries=100] | 18.29 us/op | 18.78 us/op | 0.979x | 0.764 to 1.256 | 60.4 KB → 60.0 KB | inconclusive |
| MenuTags.run[entries=14] | 2.343 us/op | 2.521 us/op | 0.931x | 0.822 to 1.054 | 8.2 KB → 8.2 KB | inconclusive |
| ModelOutlines.run[faces=600,feather=0,npcs=1,width=2] | 26.49 us/op | 25.6 us/op | 1.033x | 0.925 to 1.154 | 0 B → 0 B | inconclusive |
| ModelOutlines.run[faces=600,feather=0,npcs=50,width=2] | 1393 us/op | 1460 us/op | 0.955x | 0.884 to 1.031 | 16 B → 17 B | inconclusive |
| ModelOutlines.run[faces=600,feather=4,npcs=1,width=2] | 25.13 us/op | 25.42 us/op | 0.989x | 0.950 to 1.030 | 0 B → 0 B | inconclusive |
| ModelOutlines.run[faces=600,feather=4,npcs=50,width=2] | 1383 us/op | 1390 us/op | 0.995x | 0.957 to 1.034 | 16 B → 16 B | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
