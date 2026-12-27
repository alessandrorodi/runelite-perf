# compare: 188cf9ea3 vs exp/actor-upload-threads (618a6797d)

2026-12-27 17:32 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `3484db55045f`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 11.0.33.1+1-post-1ubuntu1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 5692 us/op | 1222 us/op | 4.648x | 4.193 to 5.152 | 67 B → 10.0 KB | faster |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 6537 us/op | 2770 us/op | 2.341x | 1.977 to 2.771 | 76 B → 10.1 KB | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 1135 us/op | 450.3 us/op | 2.506x | 2.161 to 2.905 | 13 B → 5 B | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 1276 us/op | 533.1 us/op | 2.381x | 1.866 to 3.038 | 15 B → 6 B | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 1.95e+04 us/op | 2885 us/op | 6.750x | 6.231 to 7.312 | 234 B → 29.9 KB | faster |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 1.944e+04 us/op | 9538 us/op | 2.031x | 1.867 to 2.210 | 221 B → 30.0 KB | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
