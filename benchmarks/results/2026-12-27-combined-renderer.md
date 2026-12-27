# compare: 188cf9ea3 vs a58514c7a

2026-12-27 19:36 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `309734dcda43`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ConfigReads.run[changing=false,settings=256] | 73.82 us/op | 3.776 us/op | 19.573x | 17.706 to 21.636 | 69.0 KB → 1.0 KB | faster |
| ConfigReads.run[changing=false,settings=512] | 363.7 us/op | 14.79 us/op | 24.285x | 19.510 to 30.229 | 225.0 KB → 2.1 KB | faster |
| ConfigReads.run[changing=false,settings=64] | 3.726 us/op | 0.7146 us/op | 5.209x | 4.829 to 5.619 | 1.8 KB → 272 B | faster |
| ConfigReads.run[changing=true,settings=256] | 112.2 us/op | 32.82 us/op | 3.414x | 3.136 to 3.716 | 102.3 KB → 68.8 KB | faster |
| ConfigReads.run[changing=true,settings=512] | 345.9 us/op | 82.63 us/op | 4.203x | 3.765 to 4.692 | 217.2 KB → 143.3 KB | faster |
| ConfigReads.run[changing=true,settings=64] | 25.59 us/op | 8.586 us/op | 2.980x | 2.940 to 3.021 | 27.7 KB → 20.9 KB | faster |
| ConfigReadsThreaded.run[settings=256] | 250.3 us/op | 4.094 us/op | 61.269x | 56.363 to 66.603 | 31.3 KB → 1.0 KB | faster |
| OverlayRendering.run[overlays=100,throwing=0] | 496 us/op | 265.1 us/op | 1.871x | 1.781 to 1.966 | 60.6 KB → 78.0 KB | faster |
| OverlayRendering.run[overlays=100,throwing=5] | 497.6 us/op | 279.2 us/op | 1.783x | 1.724 to 1.843 | 64.6 KB → 81.5 KB | faster |
| OverlayRendering.run[overlays=20,throwing=0] | 98.32 us/op | 52.77 us/op | 1.863x | 1.815 to 1.913 | 13.4 KB → 16.7 KB | faster |
| OverlayRendering.run[overlays=20,throwing=5] | 106.3 us/op | 58.34 us/op | 1.821x | 1.749 to 1.897 | 16.9 KB → 20.2 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
