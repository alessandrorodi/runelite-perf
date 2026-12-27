#!/bin/sh
# Usage: ./run.sh [smoke|region|full]
cd "$(dirname "$0")" || exit 1
mkdir -p tmp results
exec ./jre/bin/java -Xms1g -Xmx1g -XX:MaxDirectMemorySize=1g -XX:-UsePerfData -XX:ErrorFile=results/crash.log \
	-Djava.io.tmpdir=tmp -Dorg.lwjgl.librarypath=natives -Dorg.lwjgl.system.SharedLibraryExtractPath=tmp \
	-cp 'app/*' net.runelite.client.plugins.gpu.GpuBench "${1:-smoke}" results
