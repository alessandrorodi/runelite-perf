# compare: 188cf9ea3 vs a58514c7a

2026-12-27 19:23 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `309734dcda43`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 2.076e+04 us/op | 1.716e+04 us/op | 1.214x | 1.063 to 1.385 | 272 B → 231 B | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 2.268e+04 us/op | 2.063e+04 us/op | 1.101x | 1.014 to 1.195 | 294 B → 270 B | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 1.925e+04 us/op | 1.557e+04 us/op | 1.241x | 1.103 to 1.396 | 255 B → 214 B | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2.171e+04 us/op | 1.832e+04 us/op | 1.187x | 1.087 to 1.297 | 283 B → 244 B | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 1.791e+04 us/op | 1.014e+04 us/op | 1.783x | 1.465 to 2.170 | 239 B → 139 B | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2.127e+04 us/op | 1.507e+04 us/op | 1.416x | 1.281 to 1.566 | 275 B → 212 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 3507 us/op | 2273 us/op | 1.557x | 1.283 to 1.889 | 73 B → 59 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 3883 us/op | 2730 us/op | 1.423x | 1.379 to 1.468 | 78 B → 64 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 3181 us/op | 1994 us/op | 1.598x | 1.467 to 1.741 | 69 B → 55 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 3617 us/op | 2509 us/op | 1.442x | 1.357 to 1.532 | 74 B → 62 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 2699 us/op | 1318 us/op | 2.044x | 1.878 to 2.224 | 32 B → 16 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 3220 us/op | 2072 us/op | 1.555x | 1.495 to 1.617 | 38 B → 24 B | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
