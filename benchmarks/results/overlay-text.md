# compare: 64d8bdb71 vs d158d73f7

2026-12-27 23:30 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `4f691342a40b`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| OverlayPanels.run[changes=0,gpu=false,lines=6,panels=4] | 208.9 us/op | 167.7 us/op | 1.246x | 1.209 to 1.284 | 12.5 KB → 12.7 KB | faster |
| OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4] | 200.8 us/op | 151.6 us/op | 1.326x | 1.222 to 1.438 | 12.6 KB → 12.6 KB | faster |
| OverlayPanels.run[changes=1,gpu=false,lines=6,panels=4] | 208.4 us/op | 170.4 us/op | 1.223x | 1.180 to 1.268 | 10.9 KB → 11.1 KB | faster |
| OverlayPanels.run[changes=1,gpu=true,lines=6,panels=4] | 202.9 us/op | 146.2 us/op | 1.387x | 1.371 to 1.403 | 11.0 KB → 11.1 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
