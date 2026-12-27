# compare: 188cf9ea3 vs exp/model-uploader-warmup (9be23ce35)

2026-12-27 18:50 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `f54736a3119c`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 11.0.33.1+1-post-1ubuntu1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 2.578e+04 us/op | 2.204e+04 us/op | 1.173x | 1.072 to 1.284 | 327 B → 286 B | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 3.036e+04 us/op | 2.64e+04 us/op | 1.145x | 0.976 to 1.343 | 378 B → 335 B | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 2.333e+04 us/op | 2.001e+04 us/op | 1.166x | 1.084 to 1.255 | 300 B → 263 B | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2.645e+04 us/op | 2.439e+04 us/op | 1.086x | 0.998 to 1.181 | 336 B → 313 B | inconclusive |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 2.325e+04 us/op | 1.531e+04 us/op | 1.522x | 1.293 to 1.790 | 298 B → 215 B | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2.769e+04 us/op | 2.125e+04 us/op | 1.302x | 1.207 to 1.404 | 348 B → 277 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 4546 us/op | 2965 us/op | 1.529x | 1.328 to 1.761 | 85 B → 67 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 5035 us/op | 3656 us/op | 1.376x | 1.210 to 1.564 | 91 B → 75 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 4070 us/op | 2777 us/op | 1.465x | 1.368 to 1.569 | 80 B → 65 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 4436 us/op | 3510 us/op | 1.264x | 1.117 to 1.431 | 84 B → 73 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 3409 us/op | 1788 us/op | 1.909x | 1.814 to 2.010 | 40 B → 21 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 4375 us/op | 2791 us/op | 1.566x | 1.413 to 1.735 | 51 B → 33 B | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
