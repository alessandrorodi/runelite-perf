# compare: 188cf9ea3 vs bd50b4f04

2026-12-28 04:37 UTC, profile `standard`, 10 JVMs per variant, slice `client`, harness `55758eff31da`.

Intel(R) Xeon(R) Processor @ 2.30GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0 to 0.1 | 1.297e+05 us/op | 4.756e+04 us/op | 2.722x | 2.261 to 3.278 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.1 to 0.2 | 1.062e+05 us/op | 2.436e+04 us/op | 4.108x | 3.123 to 5.403 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.2 to 0.5 | 3.6e+04 us/op | 2.337e+04 us/op | 1.542x | 1.325 to 1.796 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.5 to 1 | 2.247e+04 us/op | 1.793e+04 us/op | 1.249x | 1.086 to 1.435 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 1 to 2 | 2.131e+04 us/op | 1.759e+04 us/op | 1.216x | 1.121 to 1.318 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 2 to 4 | 2.143e+04 us/op | 1.804e+04 us/op | 1.194x | 1.088 to 1.311 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0 to 0.1 | 1.101e+05 us/op | 5.761e+04 us/op | 1.878x | 1.495 to 2.359 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.1 to 0.2 | 9.574e+04 us/op | 2.344e+04 us/op | 3.705x | 2.580 to 5.321 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.2 to 0.5 | 3.896e+04 us/op | 2.372e+04 us/op | 1.629x | 1.350 to 1.965 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.5 to 1 | 2.367e+04 us/op | 2.397e+04 us/op | 0.996x | 0.890 to 1.116 | inconclusive |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 1 to 2 | 2.332e+04 us/op | 2.336e+04 us/op | 1.004x | 0.916 to 1.100 | inconclusive |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 2 to 4 | 2.452e+04 us/op | 2.267e+04 us/op | 1.081x | 0.989 to 1.181 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0 to 0.1 | 1.066e+05 us/op | 3.789e+04 us/op | 2.834x | 2.238 to 3.590 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.1 to 0.2 | 4.316e+04 us/op | 2.126e+04 us/op | 1.784x | 1.248 to 2.551 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.2 to 0.5 | 2.57e+04 us/op | 1.928e+04 us/op | 1.326x | 1.160 to 1.516 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.5 to 1 | 2.128e+04 us/op | 1.558e+04 us/op | 1.366x | 1.231 to 1.515 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 1 to 2 | 2.124e+04 us/op | 1.565e+04 us/op | 1.362x | 1.207 to 1.538 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 2 to 4 | 2.049e+04 us/op | 1.53e+04 us/op | 1.342x | 1.240 to 1.451 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0 to 0.1 | 1.157e+05 us/op | 5.088e+04 us/op | 2.262x | 1.891 to 2.706 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.1 to 0.2 | 3.144e+04 us/op | 2.074e+04 us/op | 1.479x | 1.242 to 1.763 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.2 to 0.5 | 2.586e+04 us/op | 2.083e+04 us/op | 1.241x | 1.161 to 1.326 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.5 to 1 | 2.364e+04 us/op | 2.077e+04 us/op | 1.133x | 0.984 to 1.303 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 1 to 2 | 2.342e+04 us/op | 2.062e+04 us/op | 1.133x | 1.025 to 1.253 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2 to 4 | 2.377e+04 us/op | 2.05e+04 us/op | 1.154x | 1.057 to 1.260 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0 to 0.1 | 7.894e+04 us/op | 2.492e+04 us/op | 3.144x | 2.350 to 4.206 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.1 to 0.2 | 1.932e+04 us/op | 1.761e+04 us/op | 1.111x | 0.938 to 1.316 | inconclusive |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.2 to 0.5 | 2.341e+04 us/op | 1.147e+04 us/op | 2.039x | 1.796 to 2.316 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.5 to 1 | 1.917e+04 us/op | 1.12e+04 us/op | 1.724x | 1.443 to 2.060 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 1 to 2 | 1.901e+04 us/op | 1.088e+04 us/op | 1.753x | 1.542 to 1.994 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 2 to 4 | 1.985e+04 us/op | 1.116e+04 us/op | 1.788x | 1.553 to 2.058 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0 to 0.1 | 7.183e+04 us/op | 2.614e+04 us/op | 2.677x | 2.240 to 3.200 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.1 to 0.2 | 2.191e+04 us/op | 2.03e+04 us/op | 1.083x | 1.004 to 1.169 | inconclusive |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.2 to 0.5 | 2.95e+04 us/op | 1.728e+04 us/op | 1.684x | 1.470 to 1.929 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.5 to 1 | 2.354e+04 us/op | 1.713e+04 us/op | 1.363x | 1.226 to 1.516 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 1 to 2 | 2.445e+04 us/op | 1.741e+04 us/op | 1.397x | 1.209 to 1.614 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2 to 4 | 2.327e+04 us/op | 1.701e+04 us/op | 1.362x | 1.247 to 1.488 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0 to 0.1 | 2.241e+04 us/op | 8685 us/op | 2.287x | 1.527 to 3.425 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.1 to 0.2 | 1.192e+04 us/op | 4083 us/op | 2.545x | 1.708 to 3.794 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.2 to 0.5 | 5716 us/op | 2899 us/op | 1.828x | 1.392 to 2.401 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.5 to 1 | 4982 us/op | 2530 us/op | 1.946x | 1.754 to 2.159 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 1 to 2 | 5131 us/op | 2432 us/op | 2.081x | 1.853 to 2.337 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 2 to 4 | 3784 us/op | 2407 us/op | 1.562x | 1.420 to 1.718 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0 to 0.1 | 2.096e+04 us/op | 8369 us/op | 2.167x | 1.376 to 3.412 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.1 to 0.2 | 1.477e+04 us/op | 4603 us/op | 2.633x | 1.610 to 4.305 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.2 to 0.5 | 5370 us/op | 3110 us/op | 1.700x | 1.400 to 2.064 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.5 to 1 | 4133 us/op | 3117 us/op | 1.331x | 1.172 to 1.512 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 1 to 2 | 4326 us/op | 3069 us/op | 1.404x | 1.238 to 1.594 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 2 to 4 | 4131 us/op | 3077 us/op | 1.342x | 1.231 to 1.462 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0 to 0.1 | 2.272e+04 us/op | 6680 us/op | 2.953x | 1.817 to 4.800 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.1 to 0.2 | 7635 us/op | 3252 us/op | 2.159x | 1.599 to 2.914 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.2 to 0.5 | 3909 us/op | 2823 us/op | 1.362x | 1.203 to 1.542 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.5 to 1 | 3442 us/op | 2326 us/op | 1.480x | 1.304 to 1.679 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 1 to 2 | 3452 us/op | 2256 us/op | 1.530x | 1.413 to 1.657 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 2 to 4 | 3533 us/op | 2222 us/op | 1.580x | 1.477 to 1.690 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0 to 0.1 | 2.592e+04 us/op | 7415 us/op | 2.963x | 1.803 to 4.872 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.1 to 0.2 | 7084 us/op | 3373 us/op | 1.999x | 1.580 to 2.528 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.2 to 0.5 | 4214 us/op | 2842 us/op | 1.462x | 1.274 to 1.678 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.5 to 1 | 3854 us/op | 2968 us/op | 1.305x | 1.190 to 1.431 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 1 to 2 | 3808 us/op | 2893 us/op | 1.318x | 1.214 to 1.431 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 2 to 4 | 3714 us/op | 2903 us/op | 1.282x | 1.212 to 1.356 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0 to 0.1 | 1.561e+04 us/op | 3862 us/op | 4.080x | 3.479 to 4.784 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.1 to 0.2 | 6512 us/op | 1751 us/op | 3.659x | 2.575 to 5.201 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.2 to 0.5 | 2877 us/op | 1371 us/op | 2.095x | 1.969 to 2.228 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.5 to 1 | 2894 us/op | 1414 us/op | 2.053x | 1.888 to 2.232 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 1 to 2 | 2845 us/op | 1416 us/op | 2.012x | 1.845 to 2.194 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 2 to 4 | 2948 us/op | 1395 us/op | 2.107x | 1.938 to 2.291 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0 to 0.1 | 1.508e+04 us/op | 4393 us/op | 3.536x | 2.837 to 4.408 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.1 to 0.2 | 7035 us/op | 2474 us/op | 2.660x | 1.951 to 3.627 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.2 to 0.5 | 3404 us/op | 2284 us/op | 1.491x | 1.478 to 1.504 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.5 to 1 | 3641 us/op | 2404 us/op | 1.508x | 1.292 to 1.760 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 1 to 2 | 3526 us/op | 2335 us/op | 1.500x | 1.369 to 1.643 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 2 to 4 | 3554 us/op | 2307 us/op | 1.535x | 1.392 to 1.693 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
