# Model upload in Rust

Throwaway prototype behind [the Rust assessment](../../docs/experiments/rust-rewrite.md). Not used by the client and not meant to be merged into it.

It needs Rust, JDK 17 and a folder with these jars from Maven Central: jmh-core, jmh-generator-annprocess, jopt-simple, commons-math3, jsr305, lombok, slf4j-api, lwjgl, lwjgl-opengl and annotations.

```
./build.sh <jars>      # Rust library, both Java uploaders (taken from git) and the harness
./run.sh <jars> 5      # differential test, then 5 rounds of the benchmark, about 25 minutes
./report.py            # results/report.md
```

`results/raw` holds the JMH output, `results/fixed` a run against the Java version from PR 25 (`STAGED=11f75f0 ./build.sh`), `results/rerun` a repeat of the one noisy case, and `results/warmup.txt` the cold-start runs from `bench.ColdStart`.
