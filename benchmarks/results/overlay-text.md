# compare: 246262884 vs 5f6a36048

2026-12-28 00:27 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `0d2e90bbc223`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 199.1 us/op | 164.8 us/op | 1.208x | 1.155 to 1.263 | 10.4 KB → 10.4 KB | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 190.6 us/op | 141.3 us/op | 1.349x | 1.303 to 1.397 | 10.4 KB → 10.4 KB | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 196.1 us/op | 160.7 us/op | 1.220x | 1.189 to 1.253 | 9.4 KB → 9.4 KB | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 191.3 us/op | 142.4 us/op | 1.344x | 1.326 to 1.362 | 9.4 KB → 9.4 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
