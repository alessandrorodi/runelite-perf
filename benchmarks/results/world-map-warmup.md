# compare: 7529ad0fa vs 1d2032021

2026-12-27 22:08 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `4bfb1df595ef`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| WorldMapPoints.run[points=1600] | 0 to 0.1 | 976.1 us/op | 516.1 us/op | 1.929x | 1.653 to 2.251 | faster |
| WorldMapPoints.run[points=1600] | 0.1 to 0.2 | 478.4 us/op | 297.8 us/op | 1.576x | 1.266 to 1.962 | faster |
| WorldMapPoints.run[points=1600] | 0.2 to 0.5 | 444.5 us/op | 284.9 us/op | 1.635x | 1.047 to 2.553 | faster |
| WorldMapPoints.run[points=1600] | 0.5 to 1 | 321.5 us/op | 189.4 us/op | 1.708x | 1.579 to 1.846 | faster |
| WorldMapPoints.run[points=1600] | 1 to 2 | 327.8 us/op | 183.3 us/op | 1.796x | 1.668 to 1.935 | faster |
| WorldMapPoints.run[points=1600] | 2 to 4 | 324.2 us/op | 178.4 us/op | 1.816x | 1.742 to 1.893 | faster |
| WorldMapPoints.run[points=200] | 0 to 0.1 | 193.7 us/op | 88.52 us/op | 2.175x | 1.991 to 2.377 | faster |
| WorldMapPoints.run[points=200] | 0.1 to 0.2 | 131.8 us/op | 93.47 us/op | 1.473x | 1.005 to 2.158 | inconclusive |
| WorldMapPoints.run[points=200] | 0.2 to 0.5 | 126.2 us/op | 56.06 us/op | 2.204x | 1.818 to 2.673 | faster |
| WorldMapPoints.run[points=200] | 0.5 to 1 | 107.6 us/op | 50.84 us/op | 2.109x | 1.881 to 2.365 | faster |
| WorldMapPoints.run[points=200] | 1 to 2 | 110 us/op | 52.02 us/op | 2.109x | 1.954 to 2.277 | faster |
| WorldMapPoints.run[points=200] | 2 to 4 | 105.6 us/op | 54.01 us/op | 1.967x | 1.827 to 2.117 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
