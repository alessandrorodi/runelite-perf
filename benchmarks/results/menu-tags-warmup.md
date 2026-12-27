# compare: 7529ad0fa vs b5f7f210c

2026-12-27 22:14 UTC, profile `standard`, 5 JVMs per variant, slice `core`, harness `80a80246f52a`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| MenuTags.run[entries=100] | 0 to 0.1 | 44.42 us/op | 6.412 us/op | 6.921x | 6.324 to 7.574 | faster |
| MenuTags.run[entries=100] | 0.1 to 0.2 | 34.25 us/op | 6.922 us/op | 4.968x | 4.090 to 6.034 | faster |
| MenuTags.run[entries=100] | 0.2 to 0.5 | 32.02 us/op | 6.141 us/op | 5.195x | 4.446 to 6.071 | faster |
| MenuTags.run[entries=100] | 0.5 to 1 | 19 us/op | 3.839 us/op | 4.914x | 4.128 to 5.850 | faster |
| MenuTags.run[entries=100] | 1 to 2 | 18.93 us/op | 3.842 us/op | 4.889x | 4.094 to 5.837 | faster |
| MenuTags.run[entries=100] | 2 to 4 | 18.88 us/op | 3.843 us/op | 4.872x | 4.046 to 5.867 | faster |
| MenuTags.run[entries=14] | 0 to 0.1 | 6.284 us/op | 0.8911 us/op | 7.047x | 6.641 to 7.477 | faster |
| MenuTags.run[entries=14] | 0.1 to 0.2 | 5.054 us/op | 0.9533 us/op | 5.295x | 4.981 to 5.628 | faster |
| MenuTags.run[entries=14] | 0.2 to 0.5 | 4.43 us/op | 0.8978 us/op | 4.922x | 4.494 to 5.391 | faster |
| MenuTags.run[entries=14] | 0.5 to 1 | 2.46 us/op | 0.5629 us/op | 4.341x | 3.707 to 5.082 | faster |
| MenuTags.run[entries=14] | 1 to 2 | 2.465 us/op | 0.5652 us/op | 4.333x | 3.688 to 5.091 | faster |
| MenuTags.run[entries=14] | 2 to 4 | 2.468 us/op | 0.5614 us/op | 4.365x | 3.731 to 5.108 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
