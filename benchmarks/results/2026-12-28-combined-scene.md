# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 02:07 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelOutlines.run[faces=600,feather=0,npcs=1,width=2] | 24.54 us/op | 15.7 us/op | 1.563x | 1.515 to 1.612 | 0 B → 0 B | faster |
| ModelOutlines.run[faces=600,feather=0,npcs=50,width=2] | 1388 us/op | 831.8 us/op | 1.669x | 1.626 to 1.714 | 16 B → 10 B | faster |
| ModelOutlines.run[faces=600,feather=4,npcs=1,width=2] | 24.52 us/op | 17.92 us/op | 1.368x | 1.333 to 1.404 | 0 B → 0 B | faster |
| ModelOutlines.run[faces=600,feather=4,npcs=50,width=2] | 1374 us/op | 978.7 us/op | 1.403x | 1.333 to 1.477 | 16 B → 12 B | faster |
| Pathing.run[areas=100] | 11.31 us/op | 11.29 us/op | 1.003x | 0.959 to 1.048 | 24 B → 24 B | inconclusive |
| TilePolys.run[tiles=1000] | 170.6 us/op | 169.1 us/op | 1.009x | 0.990 to 1.028 | 93.8 KB → 93.8 KB | same |
| TilePolys.run[tiles=100] | 17 us/op | 16.88 us/op | 1.007x | 0.987 to 1.027 | 9.4 KB → 9.4 KB | same |
| TilePolys.run[tiles=10] | 1.764 us/op | 1.751 us/op | 1.007x | 0.995 to 1.020 | 984 B → 984 B | same |

These are synthetic, offline measurements. They do not establish in-game FPS.
