#!/bin/bash
# Usage: run.sh <jar dir> <rounds>. Each round runs every variant once in a fresh JVM, so slow drift hits all alike.
set -euo pipefail
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
java=${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}/bin/java
flags="-Xms768m -Xmx768m -Xss2m -XX:CompileThreshold=1500" # the launcher's settings, with a fixed heap
cp="build/out:$(realpath "$1")/*"
mkdir -p results/raw
"$java" $flags -Drustup.lib="$PWD/build/v3/release/librlupload.so" -cp "$cp" bench.Diff | tee results/diff.txt
"$java" $flags -Drustup.lib="$PWD/build/portable/release/librlupload.so" -cp "$cp" bench.Diff | tee -a results/diff.txt
for ((r = 1; r <= $2; r++)); do
	"$java" -cp "$cp" org.openjdk.jmh.Main 'RustBench|BoundaryBench' -jvm "$java" \
		-jvmArgs "$flags -Drustup.lib=$PWD/build/v3/release/librlupload.so" -prof gc \
		-rf json -rff "results/raw/v3-$r.json" > "build/v3-$r.log"
	"$java" -cp "$cp" org.openjdk.jmh.Main RustBench -p impl=pin -jvm "$java" \
		-jvmArgs "$flags -Drustup.lib=$PWD/build/portable/release/librlupload.so" -prof gc \
		-rf json -rff "results/raw/portable-$r.json" > "build/portable-$r.log"
done
