#!/bin/bash
# Builds the Rust library and the harness. Usage: build.sh <dir with the JMH, LWJGL, SLF4J and Lombok jars>
# Both Java uploaders are taken from git and only have their package renamed, so nothing here can drift from them.
set -euo pipefail
cd "$(dirname "$0")"
jars=$(realpath "$1")
java=${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}/bin
upstream=188cf9ea33a66a2e47582f8c0ff746c28b57e7a9
staged=${STAGED:-387e04d} # PR 3, as merged
gpu=runelite-client/src/main/java/net/runelite/client/plugins/gpu
rm -rf build && mkdir -p build/src build/out

for v in upstream staged; do
	mkdir -p build/src/$v
	for f in ModelUploader VAO VBO; do
		git show "${!v}:./../../$gpu/$f.java" | sed "s/net\.runelite\.client\.plugins\.gpu/$v/g" > build/src/$v/$f.java
	done
	cat > build/src/$v/GpuPlugin.java <<J
package $v;

/** Only what ModelUploader and VAO reference. */
class GpuPlugin
{
	static int uniBase, uniEntityProj, uniEntityTint;

	static class RenderThread
	{
		float[] tmp = new float[3];
		ModelUploader modelUploader;
	}
}
J
	cat > build/src/$v/Access.java <<J
package $v;

import java.nio.IntBuffer;
import net.runelite.api.*;

public class Access implements bench.Uploader
{
	final ModelUploader uploader = new ModelUploader();
	final GpuPlugin.RenderThread thread = new GpuPlugin.RenderThread();

	public void temp(Model m, int o, int x, int y, int z, int cx, int cy, int cz, IntBuffer b)
	{
		uploader.uploadTempModel(m, o, x, y, z, cx, cy, cz, b);
	}

	public void sorted(Projection p, Model m, int o, int x, int y, int z, int cx, int cy, int cz, IntBuffer b, IntBuffer a, boolean pri)
	{
		uploader.uploadSortedModel(thread, p, m, o, x, y, z, cx, cy, cz, b, a, pri);
	}
}
J
done

manifest=native/Cargo.toml
cargo build --release --quiet --manifest-path $manifest --target-dir build/portable &
RUSTFLAGS="-C target-cpu=x86-64-v3" cargo build --release --quiet --manifest-path $manifest --target-dir build/v3
wait $!
lombok="$(printf "%s:" "$jars"/*.jar)"
"$java/javac" --release 11 -nowarn -encoding UTF-8 -cp "$jars/*" -processorpath "$lombok" -d build/out \
	$(find ../../runelite-api/src/main/java -name '*.java') 2> build/api.log || { tail -20 build/api.log; exit 1; }
"$java/javac" --release 11 -nowarn -encoding UTF-8 -cp "build/out:$jars/*" -processorpath "$lombok" \
	-d build/out $(find build/src java -name '*.java')
echo built
