# compare: 188cf9ea3 vs 9be23ce35

2026-12-27 19:04 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `309734dcda43`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0 to 0.1 | 1.46e+05 us/op | 5.762e+04 us/op | 2.479x | 1.833 to 3.353 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.1 to 0.2 | 1.276e+05 us/op | 3.216e+04 us/op | 3.850x | 2.714 to 5.461 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.2 to 0.5 | 5.088e+04 us/op | 2.727e+04 us/op | 1.844x | 1.427 to 2.381 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.5 to 1 | 3.293e+04 us/op | 2.135e+04 us/op | 1.501x | 1.084 to 2.079 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 1 to 2 | 2.719e+04 us/op | 2.096e+04 us/op | 1.295x | 1.145 to 1.465 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 2 to 4 | 2.724e+04 us/op | 2.085e+04 us/op | 1.303x | 1.115 to 1.523 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0 to 0.1 | 1.61e+05 us/op | 7.352e+04 us/op | 2.274x | 1.440 to 3.590 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.1 to 0.2 | 1.398e+05 us/op | 3.393e+04 us/op | 4.029x | 2.930 to 5.541 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.2 to 0.5 | 5.914e+04 us/op | 3.17e+04 us/op | 1.810x | 1.262 to 2.597 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.5 to 1 | 3.507e+04 us/op | 2.845e+04 us/op | 1.227x | 0.967 to 1.558 | inconclusive |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 1 to 2 | 3.066e+04 us/op | 2.6e+04 us/op | 1.179x | 1.067 to 1.304 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 2 to 4 | 3.049e+04 us/op | 2.645e+04 us/op | 1.150x | 0.990 to 1.337 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0 to 0.1 | 1.094e+05 us/op | 4.965e+04 us/op | 2.138x | 1.301 to 3.514 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.1 to 0.2 | 9.096e+04 us/op | 2.552e+04 us/op | 2.836x | 1.011 to 7.951 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.2 to 0.5 | 4.402e+04 us/op | 2.708e+04 us/op | 1.611x | 1.301 to 1.995 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.5 to 1 | 3.09e+04 us/op | 2.069e+04 us/op | 1.492x | 1.088 to 2.047 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 1 to 2 | 2.607e+04 us/op | 2.033e+04 us/op | 1.280x | 1.133 to 1.446 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 2 to 4 | 2.544e+04 us/op | 2.002e+04 us/op | 1.272x | 1.188 to 1.361 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0 to 0.1 | 1.554e+05 us/op | 5.878e+04 us/op | 2.618x | 2.221 to 3.084 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.1 to 0.2 | 5.828e+04 us/op | 3.094e+04 us/op | 1.730x | 1.075 to 2.783 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.2 to 0.5 | 3.673e+04 us/op | 3.454e+04 us/op | 1.082x | 0.762 to 1.537 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.5 to 1 | 2.858e+04 us/op | 2.372e+04 us/op | 1.204x | 1.125 to 1.288 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 1 to 2 | 2.9e+04 us/op | 2.405e+04 us/op | 1.207x | 1.093 to 1.334 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2 to 4 | 2.869e+04 us/op | 2.38e+04 us/op | 1.205x | 1.035 to 1.402 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0 to 0.1 | 1.018e+05 us/op | 2.886e+04 us/op | 3.514x | 3.205 to 3.853 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.1 to 0.2 | 5.133e+04 us/op | 1.945e+04 us/op | 2.558x | 1.844 to 3.549 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.2 to 0.5 | 3.138e+04 us/op | 1.495e+04 us/op | 2.099x | 1.862 to 2.367 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.5 to 1 | 2.542e+04 us/op | 1.451e+04 us/op | 1.746x | 1.404 to 2.171 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 1 to 2 | 2.401e+04 us/op | 1.431e+04 us/op | 1.673x | 1.496 to 1.872 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 2 to 4 | 2.387e+04 us/op | 1.42e+04 us/op | 1.678x | 1.515 to 1.859 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0 to 0.1 | 9.9e+04 us/op | 4.327e+04 us/op | 2.285x | 1.773 to 2.943 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.1 to 0.2 | 2.753e+04 us/op | 2.36e+04 us/op | 1.166x | 0.813 to 1.672 | inconclusive |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.2 to 0.5 | 4.496e+04 us/op | 2.502e+04 us/op | 1.749x | 1.330 to 2.299 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.5 to 1 | 2.904e+04 us/op | 2.149e+04 us/op | 1.356x | 1.121 to 1.639 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 1 to 2 | 2.919e+04 us/op | 1.96e+04 us/op | 1.482x | 1.283 to 1.711 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2 to 4 | 2.878e+04 us/op | 2.008e+04 us/op | 1.427x | 1.161 to 1.755 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0 to 0.1 | 5.508e+04 us/op | 1.034e+04 us/op | 5.013x | 2.661 to 9.445 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.1 to 0.2 | 2.947e+04 us/op | 5603 us/op | 4.364x | 1.777 to 10.719 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.2 to 0.5 | 1.597e+04 us/op | 4303 us/op | 3.302x | 1.856 to 5.874 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.5 to 1 | 5549 us/op | 3531 us/op | 1.552x | 1.179 to 2.042 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 1 to 2 | 7333 us/op | 3100 us/op | 2.309x | 1.738 to 3.068 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 2 to 4 | 5625 us/op | 3036 us/op | 1.838x | 1.453 to 2.326 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0 to 0.1 | 3.339e+04 us/op | 9810 us/op | 2.814x | 1.181 to 6.703 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.1 to 0.2 | 1.992e+04 us/op | 1e+04 us/op | 1.655x | 0.756 to 3.626 | inconclusive |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.2 to 0.5 | 1.269e+04 us/op | 5044 us/op | 2.235x | 1.343 to 3.719 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.5 to 1 | 5194 us/op | 4124 us/op | 1.249x | 1.031 to 1.513 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 1 to 2 | 5297 us/op | 3980 us/op | 1.322x | 1.074 to 1.627 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 2 to 4 | 5244 us/op | 3870 us/op | 1.352x | 1.098 to 1.664 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0 to 0.1 | 1.541e+04 us/op | 7696 us/op | 2.013x | 1.654 to 2.451 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.1 to 0.2 | 6995 us/op | 4337 us/op | 1.602x | 1.460 to 1.758 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.2 to 0.5 | 5867 us/op | 3837 us/op | 1.519x | 1.247 to 1.850 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.5 to 1 | 4452 us/op | 3069 us/op | 1.459x | 1.104 to 1.926 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 1 to 2 | 4239 us/op | 2930 us/op | 1.444x | 1.204 to 1.733 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 2 to 4 | 4500 us/op | 2822 us/op | 1.589x | 1.316 to 1.919 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0 to 0.1 | 2.624e+04 us/op | 9208 us/op | 2.461x | 1.181 to 5.127 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.1 to 0.2 | 9136 us/op | 5745 us/op | 1.584x | 1.173 to 2.140 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.2 to 0.5 | 6522 us/op | 4669 us/op | 1.315x | 0.870 to 1.986 | inconclusive |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.5 to 1 | 4997 us/op | 3733 us/op | 1.322x | 1.065 to 1.642 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 1 to 2 | 5129 us/op | 3722 us/op | 1.367x | 1.143 to 1.636 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 2 to 4 | 4904 us/op | 3610 us/op | 1.353x | 1.146 to 1.598 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0 to 0.1 | 1.702e+04 us/op | 4947 us/op | 3.695x | 1.989 to 6.866 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.1 to 0.2 | 1.093e+04 us/op | 2662 us/op | 4.058x | 2.440 to 6.750 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.2 to 0.5 | 4322 us/op | 1905 us/op | 2.169x | 1.485 to 3.168 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.5 to 1 | 3911 us/op | 1829 us/op | 2.130x | 1.540 to 2.947 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 1 to 2 | 3901 us/op | 1720 us/op | 2.259x | 2.031 to 2.512 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 2 to 4 | 3751 us/op | 1756 us/op | 2.125x | 1.785 to 2.529 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0 to 0.1 | 2.061e+04 us/op | 5641 us/op | 3.491x | 2.167 to 5.622 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.1 to 0.2 | 1.328e+04 us/op | 3787 us/op | 3.322x | 2.113 to 5.224 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.2 to 0.5 | 5972 us/op | 2834 us/op | 2.055x | 1.414 to 2.987 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.5 to 1 | 4918 us/op | 2792 us/op | 1.741x | 1.361 to 2.226 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 1 to 2 | 4368 us/op | 2623 us/op | 1.663x | 1.485 to 1.862 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 2 to 4 | 4354 us/op | 2641 us/op | 1.646x | 1.509 to 1.795 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
