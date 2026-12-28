# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 02:45 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `55758eff31da`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 3674 us/op | 617.1 us/op | 5.956x | 5.712 to 6.210 | 43 B → 10.0 KB | faster |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 3723 us/op | 1689 us/op | 2.204x | 2.127 to 2.285 | 43 B → 10.1 KB | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 723.5 us/op | 306.5 us/op | 2.365x | 2.208 to 2.534 | 9 B → 4 B | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 735.9 us/op | 315.8 us/op | 2.333x | 2.182 to 2.494 | 9 B → 4 B | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 1.146e+04 us/op | 1587 us/op | 7.218x | 6.907 to 7.542 | 133 B → 29.8 KB | faster |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 1.153e+04 us/op | 4677 us/op | 2.476x | 2.133 to 2.873 | 133 B → 30.0 KB | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 1.981e+04 us/op | 1.309e+04 us/op | 1.512x | 1.414 to 1.618 | 261 B → 194 B | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 2.217e+04 us/op | 1.777e+04 us/op | 1.249x | 1.153 to 1.354 | 286 B → 238 B | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 1.79e+04 us/op | 1.207e+04 us/op | 1.482x | 1.333 to 1.649 | 239 B → 182 B | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2.062e+04 us/op | 1.635e+04 us/op | 1.260x | 1.163 to 1.365 | 269 B → 227 B | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 1.668e+04 us/op | 8064 us/op | 2.068x | 1.872 to 2.285 | 228 B → 107 B | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2.03e+04 us/op | 1.331e+04 us/op | 1.525x | 1.391 to 1.671 | 268 B → 193 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 3471 us/op | 2272 us/op | 1.529x | 1.425 to 1.640 | 73 B → 59 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 3784 us/op | 2894 us/op | 1.307x | 1.258 to 1.358 | 76 B → 66 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 3135 us/op | 2123 us/op | 1.476x | 1.453 to 1.500 | 69 B → 57 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 3505 us/op | 2686 us/op | 1.305x | 1.262 to 1.349 | 73 B → 64 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 2503 us/op | 1263 us/op | 1.982x | 1.961 to 2.003 | 29 B → 15 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 3114 us/op | 2099 us/op | 1.483x | 1.450 to 1.518 | 37 B → 25 B | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
