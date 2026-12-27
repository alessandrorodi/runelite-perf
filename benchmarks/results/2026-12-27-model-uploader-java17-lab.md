# compare: 188cf9ea3 vs exp/model-uploader-warmup (11f75f0fb)

2026-12-27 18:32 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `f54736a3119c`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Speedup is baseline time divided by candidate time, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs.

| Benchmark | Baseline | Candidate | Speedup | 95% interval | Alloc/op | Verdict |
|---|--:|--:|--:|--:|--:|---|
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 4231 us/op | 2839 us/op | 1.493x | 1.362 to 1.635 | 81 B → 65 B | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 4760 us/op | 3596 us/op | 1.324x | 1.232 to 1.422 | 88 B → 74 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 3936 us/op | 2708 us/op | 1.453x | 1.380 to 1.530 | 78 B → 64 B | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 4347 us/op | 3499 us/op | 1.243x | 1.158 to 1.334 | 83 B → 73 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 3268 us/op | 1662 us/op | 1.966x | 1.825 to 2.119 | 38 B → 19 B | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 3941 us/op | 2614 us/op | 1.507x | 1.269 to 1.791 | 46 B → 31 B | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
