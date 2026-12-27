# compare: 188cf9ea3 vs exp/overlay-panel-background (33b110dc0)

2026-12-27 17:19 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `e1589f8c20b9`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment Temurin-11.0.25+9 (build 11.0.25+9), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 490.7 us/op | 348.8 us/op | 1.403x | 1.226 to 1.606 | 34.8 KB → 38.0 KB | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 608.9 us/op | 292.5 us/op | 2.083x | 1.683 to 2.577 | 34.7 KB → 37.9 KB | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 562.1 us/op | 375.8 us/op | 1.499x | 1.332 to 1.687 | 33.9 KB → 37.3 KB | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 560.9 us/op | 295.9 us/op | 1.886x | 1.589 to 2.238 | 34.1 KB → 37.2 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
