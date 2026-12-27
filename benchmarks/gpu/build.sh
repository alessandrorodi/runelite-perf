#!/bin/bash
# Builds the standalone benchmark folder for one platform.
# Usage: build.sh <platform: windows|linux> <JDK 11 to build with> <JDK 11 of the target platform> <jar folder> <output folder>
# The jar folder needs lwjgl, lwjgl-opengl and lwjgl-glfw 3.3.2 with their natives, runelite-api,
# slf4j-api, slf4j-simple, guava (compile only) and lombok. Fails if upstream's source is not the pinned commit's.
set -euo pipefail
platform=$1 jdk=$2 target=$3 jars=$(realpath "$4") out=$5
[ "$platform" = windows ] && lib=dll || lib=so
here=$(cd "$(dirname "$0")" && pwd)
baseline=188cf9ea33a66a2e47582f8c0ff746c28b57e7a9
pkg=net/runelite/client/plugins/gpu

rm -rf "$out/work" "$out/app" "$out/natives" && mkdir -p "$out/work/src/$pkg/template" "$out/work/classes/$pkg" "$out/app" "$out/natives"
upstream() { git -C "$here" show "$baseline:runelite-client/src/main/$1"; }
for f in Zone VBO VAO Mat4 Shader ShaderException GpuIntBuffer ModelUploader template/Template; do
	upstream "java/$pkg/$f.java" > "$out/work/src/$pkg/$f.java"
done
# the candidates under test come from the working tree
cp "$here/../../runelite-client/src/main/java/$pkg/"{InterfaceBuffer,ScreenshotReader}.java "$out/work/src/$pkg/"
for f in vert frag hsl_to_rgb colorblind; do
	upstream "resources/$pkg/$f.glsl" > "$out/work/classes/$pkg/$f.glsl"
done

"$jdk/bin/javac" -nowarn -encoding UTF-8 -processorpath "$(ls "$jars"/lombok*.jar)" -cp "$jars/*" \
	-d "$out/work/classes" $(find "$out/work/src" "$here/src" -name '*.java')
"$jdk/bin/jar" cf "$out/app/gpu-bench.jar" -C "$out/work/classes" .
cp "$jars"/{lwjgl-3.3.2,lwjgl-opengl-3.3.2,lwjgl-glfw-3.3.2}.jar "$jars"/{runelite-api,slf4j-api,slf4j-simple}*.jar "$out/app/"
zip -qd "$out"/app/runelite-api*.jar 'net/runelite/api/gameval/*' # large id lists, unused here
for j in lwjgl lwjgl-opengl lwjgl-glfw; do
	unzip -qojd "$out/natives" "$jars/$j-3.3.2-natives-$platform.jar" "*.$lib"
done
rm -rf "$out/work" "$out/jre"
"$jdk/bin/jlink" --module-path "$target/jmods" --add-modules java.base,java.desktop,java.logging,jdk.unsupported \
	--strip-debug --no-header-files --no-man-pages --output "$out/jre"
if [ "$platform" = windows ]; then
	cp "$here/run.cmd" "$out/"
else
	cp "$here/run.sh" "$out/"
fi
cp "$here/README.md" "$out/"
