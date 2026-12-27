# compare: 188cf9ea3 vs exp/model-uploader-staging (b51aaf2f0)

2026-12-27 17:23 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `bf6f05b029de`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 11.0.33.1+1-post-1ubuntu1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 2.853e+04 us/op | 2.533e+04 us/op | 1.124x | 1.028 to 1.228 | 355 B → 322 B | inconclusive |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 3.077e+04 us/op | 2.883e+04 us/op | 1.069x | 0.952 to 1.201 | 382 B → 361 B | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 2.711e+04 us/op | 2.247e+04 us/op | 1.201x | 1.003 to 1.438 | 341 B → 291 B | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2.903e+04 us/op | 2.395e+04 us/op | 1.213x | 1.137 to 1.295 | 364 B → 307 B | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 2.506e+04 us/op | 1.636e+04 us/op | 1.528x | 1.345 to 1.737 | 318 B → 224 B | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2.999e+04 us/op | 2.29e+04 us/op | 1.295x | 1.126 to 1.490 | 372 B → 296 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 4888 us/op | 2985 us/op | 1.633x | 1.345 to 1.984 | 89 B → 67 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 5295 us/op | 3967 us/op | 1.341x | 1.091 to 1.648 | 94 B → 78 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 4021 us/op | 2851 us/op | 1.411x | 1.262 to 1.577 | 79 B → 65 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 4621 us/op | 3731 us/op | 1.239x | 1.112 to 1.380 | 86 B → 76 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 3673 us/op | 1961 us/op | 1.866x | 1.473 to 2.362 | 43 B → 23 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 5051 us/op | 3286 us/op | 1.538x | 1.314 to 1.801 | 59 B → 38 B | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
