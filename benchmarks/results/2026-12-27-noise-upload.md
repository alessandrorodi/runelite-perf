# aa: 188cf9ea3 vs 188cf9ea3

2026-12-27 23:00 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `923fb8bbe8e9`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 2.053e+04 us/op | 2.062e+04 us/op | 0.996x | 0.963 to 1.030 | 269 B → 270 B | inconclusive |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 2.267e+04 us/op | 2.245e+04 us/op | 1.009x | 0.961 to 1.060 | 293 B → 291 B | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 1.894e+04 us/op | 1.868e+04 us/op | 1.015x | 0.984 to 1.046 | 251 B → 249 B | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2.168e+04 us/op | 2.122e+04 us/op | 1.022x | 1.003 to 1.041 | 282 B → 277 B | inconclusive |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 1.78e+04 us/op | 1.757e+04 us/op | 1.013x | 0.974 to 1.053 | 238 B → 236 B | inconclusive |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2.117e+04 us/op | 2.096e+04 us/op | 1.010x | 0.986 to 1.034 | 277 B → 275 B | inconclusive |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 3518 us/op | 3490 us/op | 1.006x | 0.923 to 1.097 | 73 B → 73 B | inconclusive |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 3921 us/op | 3905 us/op | 1.004x | 0.989 to 1.020 | 78 B → 78 B | same |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 3130 us/op | 3186 us/op | 0.983x | 0.931 to 1.037 | 69 B → 70 B | inconclusive |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 3576 us/op | 3540 us/op | 1.010x | 0.974 to 1.047 | 74 B → 74 B | inconclusive |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 2535 us/op | 2536 us/op | 0.999x | 0.981 to 1.018 | 30 B → 30 B | same |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 3166 us/op | 3156 us/op | 1.003x | 0.974 to 1.034 | 37 B → 37 B | inconclusive |

These are synthetic, offline measurements. They do not establish in-game FPS.
