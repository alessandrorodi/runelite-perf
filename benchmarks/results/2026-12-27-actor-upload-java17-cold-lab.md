# compare: 188cf9ea3 vs exp/actor-upload-threads (a5704d9cd)

2026-12-27 19:25 UTC, profile `standard`, 5 JVMs per variant, slice `client`, harness `a20883d4723d`.

Intel(R) Xeon(R) Processor @ 2.10GHz, 4 cores, OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu), `-Xms1g -Xmx1g -XX:+UseG1GC -Djava.awt.headless=true`.

Each JVM is timed from its first call. Speedup is baseline time divided by candidate time within a window, so above 1 means the candidate is faster. Intervals are 95% t intervals over paired JVMs. The client calls this code far less often than the benchmark does, so its warmup lasts longer than these seconds.

| Benchmark | Seconds | Baseline | Candidate | Speedup | 95% interval | Verdict |
|---|---|--:|--:|--:|--:|---|
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 0 to 0.1 | 2.361e+04 us/op | 2.573e+04 us/op | 0.973x | 0.579 to 1.633 | inconclusive |
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 0.1 to 0.2 | 1.654e+04 us/op | 1.062e+04 us/op | 2.044x | 0.725 to 5.765 | inconclusive |
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 0.2 to 0.5 | 6388 us/op | 1536 us/op | 4.217x | 2.380 to 7.470 | faster |
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 0.5 to 1 | 5009 us/op | 1178 us/op | 4.250x | 3.326 to 5.430 | faster |
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 1 to 2 | 4855 us/op | 1104 us/op | 4.382x | 3.607 to 5.323 | faster |
| ActorUpload.run[actors=150,busy=0,faces=1000,threads=3] | 2 to 4 | 4708 us/op | 1072 us/op | 4.391x | 3.957 to 4.874 | faster |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 0 to 0.1 | 2.837e+04 us/op | 3.554e+04 us/op | 0.820x | 0.459 to 1.466 | inconclusive |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 0.1 to 0.2 | 1.757e+04 us/op | 1.638e+04 us/op | 1.092x | 0.682 to 1.746 | inconclusive |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 0.2 to 0.5 | 1.157e+04 us/op | 5572 us/op | 2.220x | 1.325 to 3.720 | faster |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 0.5 to 1 | 4809 us/op | 2513 us/op | 1.917x | 1.785 to 2.057 | faster |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 1 to 2 | 5035 us/op | 2399 us/op | 2.090x | 1.695 to 2.576 | faster |
| ActorUpload.run[actors=150,busy=3,faces=1000,threads=3] | 2 to 4 | 4797 us/op | 2454 us/op | 1.957x | 1.786 to 2.144 | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 0 to 0.1 | 4805 us/op | 1492 us/op | 3.373x | 2.341 to 4.861 | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 0.1 to 0.2 | 3040 us/op | 478.1 us/op | 6.300x | 4.434 to 8.952 | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 0.2 to 0.5 | 955.9 us/op | 410.4 us/op | 2.326x | 1.965 to 2.753 | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 0.5 to 1 | 912.8 us/op | 401.8 us/op | 2.273x | 2.194 to 2.354 | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 1 to 2 | 958.3 us/op | 413.7 us/op | 2.331x | 2.017 to 2.693 | faster |
| ActorUpload.run[actors=30,busy=0,faces=1000,threads=3] | 2 to 4 | 949 us/op | 417.5 us/op | 2.276x | 2.094 to 2.473 | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 0 to 0.1 | 1.01e+04 us/op | 1630 us/op | 4.748x | 1.668 to 13.514 | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 0.1 to 0.2 | 6169 us/op | 900.9 us/op | 6.757x | 3.874 to 11.788 | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 0.2 to 0.5 | 1514 us/op | 491.6 us/op | 3.014x | 1.996 to 4.554 | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 0.5 to 1 | 896.6 us/op | 393.7 us/op | 2.280x | 1.923 to 2.705 | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 1 to 2 | 1042 us/op | 398.1 us/op | 2.613x | 2.145 to 3.184 | faster |
| ActorUpload.run[actors=30,busy=3,faces=1000,threads=3] | 2 to 4 | 1070 us/op | 445.4 us/op | 2.383x | 2.082 to 2.726 | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 0 to 0.1 | 6.524e+04 us/op | 6.252e+04 us/op | 1.045x | 0.918 to 1.190 | inconclusive |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 0.1 to 0.2 | 1.71e+04 us/op | 6014 us/op | 2.849x | 1.852 to 4.382 | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 0.2 to 0.5 | 1.767e+04 us/op | 3503 us/op | 4.958x | 3.959 to 6.209 | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 0.5 to 1 | 1.65e+04 us/op | 2704 us/op | 6.109x | 5.588 to 6.679 | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 1 to 2 | 1.586e+04 us/op | 2571 us/op | 6.187x | 5.422 to 7.059 | faster |
| ActorUpload.run[actors=450,busy=0,faces=1000,threads=3] | 2 to 4 | 1.599e+04 us/op | 2533 us/op | 6.320x | 5.626 to 7.099 | faster |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 0 to 0.1 | 8.348e+04 us/op | 7.279e+04 us/op | 1.155x | 0.891 to 1.498 | inconclusive |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 0.1 to 0.2 | 5.104e+04 us/op | 2.904e+04 us/op | 1.864x | 0.714 to 4.865 | inconclusive |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 0.2 to 0.5 | 1.92e+04 us/op | 1.122e+04 us/op | 1.709x | 1.413 to 2.066 | faster |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 0.5 to 1 | 1.815e+04 us/op | 9079 us/op | 1.987x | 1.658 to 2.380 | faster |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 1 to 2 | 1.63e+04 us/op | 8790 us/op | 1.843x | 1.484 to 2.288 | faster |
| ActorUpload.run[actors=450,busy=3,faces=1000,threads=3] | 2 to 4 | 1.565e+04 us/op | 8087 us/op | 1.937x | 1.593 to 2.355 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0 to 0.1 | 1.566e+05 us/op | 5.04e+04 us/op | 3.085x | 2.108 to 4.516 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.1 to 0.2 | 8.688e+04 us/op | 2.841e+04 us/op | 3.001x | 2.250 to 4.004 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.2 to 0.5 | 4.886e+04 us/op | 3.001e+04 us/op | 1.577x | 1.090 to 2.282 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 0.5 to 1 | 3.018e+04 us/op | 2.096e+04 us/op | 1.421x | 1.081 to 1.868 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 1 to 2 | 2.515e+04 us/op | 2.091e+04 us/op | 1.203x | 1.137 to 1.273 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.0] | 2 to 4 | 2.594e+04 us/op | 2.022e+04 us/op | 1.282x | 1.217 to 1.350 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0 to 0.1 | 1.238e+05 us/op | 6.124e+04 us/op | 2.007x | 1.775 to 2.269 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.1 to 0.2 | 7.956e+04 us/op | 2.676e+04 us/op | 2.903x | 2.128 to 3.961 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.2 to 0.5 | 4.569e+04 us/op | 2.514e+04 us/op | 1.805x | 1.447 to 2.251 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 0.5 to 1 | 3.16e+04 us/op | 2.614e+04 us/op | 1.203x | 1.020 to 1.419 | inconclusive |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 1 to 2 | 2.86e+04 us/op | 2.525e+04 us/op | 1.132x | 1.063 to 1.205 | faster |
| ModelUpload.run[faces=3000,mode=priority,models=200,textured=0.2] | 2 to 4 | 2.808e+04 us/op | 2.584e+04 us/op | 1.087x | 1.003 to 1.178 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0 to 0.1 | 1.332e+05 us/op | 5.668e+04 us/op | 2.625x | 1.363 to 5.055 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.1 to 0.2 | 7.844e+04 us/op | 2.817e+04 us/op | 2.655x | 1.163 to 6.058 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.2 to 0.5 | 3.432e+04 us/op | 3.048e+04 us/op | 1.160x | 0.866 to 1.554 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 0.5 to 1 | 2.392e+04 us/op | 1.934e+04 us/op | 1.236x | 1.172 to 1.303 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 1 to 2 | 2.41e+04 us/op | 1.87e+04 us/op | 1.285x | 1.151 to 1.435 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.0] | 2 to 4 | 2.403e+04 us/op | 1.836e+04 us/op | 1.308x | 1.273 to 1.345 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0 to 0.1 | 1.114e+05 us/op | 5.486e+04 us/op | 2.008x | 1.657 to 2.433 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.1 to 0.2 | 5.319e+04 us/op | 3.113e+04 us/op | 1.660x | 1.302 to 2.116 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.2 to 0.5 | 3.857e+04 us/op | 2.547e+04 us/op | 1.494x | 1.225 to 1.822 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 0.5 to 1 | 2.853e+04 us/op | 2.475e+04 us/op | 1.156x | 1.035 to 1.291 | faster |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 1 to 2 | 2.817e+04 us/op | 2.489e+04 us/op | 1.127x | 0.944 to 1.346 | inconclusive |
| ModelUpload.run[faces=3000,mode=sorted,models=200,textured=0.2] | 2 to 4 | 2.646e+04 us/op | 2.311e+04 us/op | 1.145x | 1.113 to 1.178 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0 to 0.1 | 9.772e+04 us/op | 3.175e+04 us/op | 3.063x | 2.520 to 3.724 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.1 to 0.2 | 4.048e+04 us/op | 1.857e+04 us/op | 1.945x | 0.951 to 3.977 | inconclusive |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.2 to 0.5 | 3.139e+04 us/op | 1.592e+04 us/op | 1.979x | 1.547 to 2.532 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 0.5 to 1 | 2.378e+04 us/op | 1.451e+04 us/op | 1.635x | 1.398 to 1.912 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 1 to 2 | 2.304e+04 us/op | 1.423e+04 us/op | 1.629x | 1.371 to 1.935 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.0] | 2 to 4 | 2.3e+04 us/op | 1.401e+04 us/op | 1.642x | 1.505 to 1.791 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0 to 0.1 | 1.247e+05 us/op | 3.204e+04 us/op | 3.762x | 2.513 to 5.632 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.1 to 0.2 | 3.253e+04 us/op | 2.095e+04 us/op | 1.523x | 1.237 to 1.876 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.2 to 0.5 | 3.867e+04 us/op | 2.232e+04 us/op | 1.739x | 1.157 to 2.614 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 0.5 to 1 | 2.874e+04 us/op | 2.085e+04 us/op | 1.373x | 1.098 to 1.717 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 1 to 2 | 2.716e+04 us/op | 2.07e+04 us/op | 1.315x | 1.199 to 1.442 | faster |
| ModelUpload.run[faces=3000,mode=temp,models=200,textured=0.2] | 2 to 4 | 2.755e+04 us/op | 2.025e+04 us/op | 1.361x | 1.163 to 1.593 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0 to 0.1 | 2.269e+04 us/op | 1.128e+04 us/op | 1.937x | 1.107 to 3.389 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.1 to 0.2 | 1.565e+04 us/op | 5702 us/op | 2.168x | 0.897 to 5.243 | inconclusive |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.2 to 0.5 | 1.417e+04 us/op | 4273 us/op | 2.597x | 1.050 to 6.427 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 0.5 to 1 | 6116 us/op | 3511 us/op | 1.611x | 0.856 to 3.033 | inconclusive |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 1 to 2 | 6210 us/op | 3238 us/op | 1.911x | 1.680 to 2.174 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.0] | 2 to 4 | 5000 us/op | 3206 us/op | 1.561x | 1.383 to 1.763 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0 to 0.1 | 3.424e+04 us/op | 8865 us/op | 3.184x | 1.440 to 7.037 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.1 to 0.2 | 2.403e+04 us/op | 8737 us/op | 2.027x | 0.813 to 5.053 | inconclusive |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.2 to 0.5 | 1.875e+04 us/op | 4105 us/op | 3.814x | 1.614 to 9.011 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 0.5 to 1 | 5081 us/op | 3851 us/op | 1.321x | 1.132 to 1.541 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 1 to 2 | 4832 us/op | 4009 us/op | 1.206x | 1.104 to 1.318 | faster |
| ModelUpload.run[faces=500,mode=priority,models=200,textured=0.2] | 2 to 4 | 4771 us/op | 3928 us/op | 1.216x | 1.088 to 1.359 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0 to 0.1 | 2.749e+04 us/op | 7832 us/op | 3.212x | 2.083 to 4.954 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.1 to 0.2 | 8152 us/op | 3779 us/op | 2.083x | 1.458 to 2.978 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.2 to 0.5 | 5084 us/op | 3685 us/op | 1.365x | 1.016 to 1.834 | inconclusive |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 0.5 to 1 | 4133 us/op | 2997 us/op | 1.375x | 1.145 to 1.651 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 1 to 2 | 4357 us/op | 2817 us/op | 1.541x | 1.345 to 1.764 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.0] | 2 to 4 | 3944 us/op | 2877 us/op | 1.372x | 1.242 to 1.515 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0 to 0.1 | 1.746e+04 us/op | 8464 us/op | 2.150x | 1.331 to 3.475 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.1 to 0.2 | 8361 us/op | 4453 us/op | 1.834x | 1.324 to 2.540 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.2 to 0.5 | 5380 us/op | 3488 us/op | 1.532x | 1.150 to 2.042 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 0.5 to 1 | 4912 us/op | 3787 us/op | 1.296x | 1.122 to 1.496 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 1 to 2 | 4936 us/op | 3952 us/op | 1.247x | 1.036 to 1.503 | faster |
| ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2] | 2 to 4 | 4523 us/op | 3572 us/op | 1.266x | 1.165 to 1.376 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0 to 0.1 | 2.061e+04 us/op | 4163 us/op | 4.757x | 3.229 to 7.007 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.1 to 0.2 | 1.483e+04 us/op | 2347 us/op | 6.071x | 2.851 to 12.926 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.2 to 0.5 | 4918 us/op | 1831 us/op | 2.599x | 1.760 to 3.837 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 0.5 to 1 | 3628 us/op | 1751 us/op | 2.032x | 1.495 to 2.761 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 1 to 2 | 3403 us/op | 1765 us/op | 1.930x | 1.740 to 2.141 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.0] | 2 to 4 | 3525 us/op | 1744 us/op | 2.020x | 1.879 to 2.171 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0 to 0.1 | 1.754e+04 us/op | 6413 us/op | 2.798x | 1.806 to 4.335 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.1 to 0.2 | 8392 us/op | 2754 us/op | 3.025x | 2.360 to 3.876 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.2 to 0.5 | 4868 us/op | 3050 us/op | 1.594x | 1.086 to 2.338 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 0.5 to 1 | 4151 us/op | 2959 us/op | 1.411x | 1.110 to 1.793 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 1 to 2 | 4184 us/op | 2961 us/op | 1.413x | 1.353 to 1.477 | faster |
| ModelUpload.run[faces=500,mode=temp,models=200,textured=0.2] | 2 to 4 | 4109 us/op | 2891 us/op | 1.426x | 1.232 to 1.650 | faster |

These are synthetic, offline measurements. They do not establish in-game FPS.
