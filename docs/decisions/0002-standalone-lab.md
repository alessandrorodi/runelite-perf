# 2. Build the lab as a standalone project

The lab lives in `benchmarks/` with its own Gradle build and takes refs from any repository. It never compiles against the working tree around it.

Adding JMH to RuneLite's own build would have been simpler. But the benchmark code would then differ between the two versions being compared, older upstream versions could not be measured at all, and every upstream build change could break it. Keeping it separate also lets it move to its own repository later.

The cost is a list of entry-point classes in `slices/`, and simulated game state that must be extended when a workload calls something new.
