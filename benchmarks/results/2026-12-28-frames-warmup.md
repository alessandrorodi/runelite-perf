# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 01:37 UTC, profile `standard`, 20 JVMs per variant, slice `core`, harness `9f87fe20b82f`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| Frame.run[allocationKb=0,scenario=camera] | 0 to 0.1 | 1.892e+04 us/op | 7777 us/op | 2.424x | 2.267 to 2.593 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 0.1 to 0.2 | 8943 us/op | 3775 us/op | 2.276x | 1.989 to 2.605 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 0.2 to 0.5 | 6370 us/op | 2961 us/op | 2.141x | 2.038 to 2.250 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 0.5 to 1 | 5743 us/op | 2369 us/op | 2.413x | 2.299 to 2.532 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 1 to 2 | 4143 us/op | 2410 us/op | 1.719x | 1.703 to 1.736 | faster |
| Frame.run[allocationKb=0,scenario=camera] | 2 to 4 | 4244 us/op | 2327 us/op | 1.824x | 1.803 to 1.846 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 0 to 0.1 | 8752 us/op | 5639 us/op | 1.557x | 1.478 to 1.640 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 0.1 to 0.2 | 4169 us/op | 1821 us/op | 2.273x | 2.141 to 2.413 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 0.2 to 0.5 | 3562 us/op | 1698 us/op | 2.063x | 1.898 to 2.242 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 0.5 to 1 | 2790 us/op | 1552 us/op | 1.798x | 1.775 to 1.821 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 1 to 2 | 2669 us/op | 1544 us/op | 1.728x | 1.708 to 1.748 | faster |
| Frame.run[allocationKb=0,scenario=crowd] | 2 to 4 | 2711 us/op | 1594 us/op | 1.701x | 1.681 to 1.722 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0 to 0.1 | 3.567e+04 us/op | 1.145e+04 us/op | 3.113x | 2.878 to 3.367 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0.1 to 0.2 | 2.071e+04 us/op | 5235 us/op | 3.429x | 2.724 to 4.317 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0.2 to 0.5 | 1.307e+04 us/op | 3915 us/op | 3.244x | 2.912 to 3.614 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 0.5 to 1 | 7698 us/op | 3822 us/op | 2.002x | 1.905 to 2.105 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 1 to 2 | 7332 us/op | 4013 us/op | 1.827x | 1.804 to 1.851 | faster |
| Frame.run[allocationKb=0,scenario=overlays] | 2 to 4 | 7994 us/op | 4439 us/op | 1.799x | 1.761 to 1.838 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
