# compare: 188cf9ea3 vs 4e28d0333

2026-12-27 21:22 UTC, profile `standard`, 20 JVMs per variant, slice `core`, harness `c27c9e41da38`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| TileMarkers.run[moving=true,tiles=40] | 0 to 0.1 | 7443 us/op | 5413 us/op | 1.374x | 1.195 to 1.581 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0.1 to 0.2 | 4049 us/op | 1710 us/op | 2.346x | 2.103 to 2.617 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0.2 to 0.5 | 3139 us/op | 1149 us/op | 2.460x | 2.019 to 2.996 | faster |
| TileMarkers.run[moving=true,tiles=40] | 0.5 to 1 | 1553 us/op | 1054 us/op | 1.472x | 1.415 to 1.531 | faster |
| TileMarkers.run[moving=true,tiles=40] | 1 to 2 | 1475 us/op | 1046 us/op | 1.406x | 1.367 to 1.447 | faster |
| TileMarkers.run[moving=true,tiles=40] | 2 to 4 | 1454 us/op | 1049 us/op | 1.388x | 1.358 to 1.418 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
