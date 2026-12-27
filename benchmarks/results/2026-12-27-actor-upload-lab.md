# compare: 188cf9ea3 vs exp/actor-upload-threads (eac810520)

2026-12-27 17:51 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `d3a4f223e68f`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 11.0.33.1+1-post-1ubuntu1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 6427 us/op | 1335 us/op | 4.780x | 4.083 to 5.595 | 77 B → 10.0 KB | faster |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 6361 us/op | 2975 us/op | 2.120x | 1.687 to 2.664 | 74 B → 10.1 KB | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 1252 us/op | 544.7 us/op | 2.308x | 1.812 to 2.941 | 15 B → 6 B | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 1233 us/op | 536.3 us/op | 2.334x | 1.722 to 3.162 | 14 B → 6 B | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 2.114e+04 us/op | 3172 us/op | 6.615x | 5.802 to 7.543 | 254 B → 29.9 KB | faster |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 2.154e+04 us/op | 1.056e+04 us/op | 2.006x | 1.531 to 2.627 | 245 B → 30.0 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
