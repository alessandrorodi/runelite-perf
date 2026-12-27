# compare: 188cf9ea3 vs a58514c7a

2026-12-27 20:30 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `452b479c8707`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelOutlines.run[faces=600,feather=0,npcs=1,width=2] | 25.73 us/op | 27 us/op | 0.954x | 0.879 to 1.035 | 0 B → 0 B | inconclusive |
| ModelOutlines.run[faces=600,feather=0,npcs=50,width=2] | 1413 us/op | 1446 us/op | 0.978x | 0.936 to 1.021 | 17 B → 17 B | inconclusive |
| ModelOutlines.run[faces=600,feather=4,npcs=1,width=2] | 26.13 us/op | 26.43 us/op | 0.991x | 0.875 to 1.121 | 0 B → 0 B | inconclusive |
| ModelOutlines.run[faces=600,feather=4,npcs=50,width=2] | 1573 us/op | 1488 us/op | 1.053x | 0.907 to 1.223 | 18 B → 18 B | inconclusive |
| Pathing.run[areas=100] | 12.59 us/op | 12.79 us/op | 0.984x | 0.854 to 1.134 | 24 B → 24 B | inconclusive |
| TileOverlay.run[tiles=10] | 388.4 us/op | 371.2 us/op | 1.042x | 0.868 to 1.251 | 1.9 KB → 3.4 KB | inconclusive |
| TileOverlay.run[tiles=200] | 7367 us/op | 7407 us/op | 0.997x | 0.869 to 1.144 | 31.7 KB → 81.8 KB | inconclusive |
| TilePolys.run[tiles=1000] | 185.7 us/op | 180.3 us/op | 1.029x | 0.933 to 1.135 | 93.8 KB → 93.8 KB | inconclusive |
| TilePolys.run[tiles=100] | 17.74 us/op | 18.36 us/op | 0.967x | 0.935 to 0.999 | 9.4 KB → 9.4 KB | inconclusive |
| TilePolys.run[tiles=10] | 1.886 us/op | 1.87 us/op | 1.009x | 0.936 to 1.088 | 984 B → 984 B | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
