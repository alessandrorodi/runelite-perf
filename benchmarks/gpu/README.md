# Offscreen GPU benchmark

Measures upstream's GPU plugin draw path against candidate changes on a real GPU, without the client.
It compiles upstream's own `Zone`, `VBO`, `Shader` and GLSL files from the pinned commit
(`188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`) and feeds them a generated scene.

It does not contain or start the client, does not sign in, does not use the network, and creates only a
hidden window. Its own files (results, temporary files, a crash log if the JVM dies) stay in its folder.
The graphics driver may still add compiled shaders to its own cache, as for any OpenGL program.

## Run

    run.cmd smoke     (Windows, 1 to 3 minutes)
    run.cmd region    (Windows, only the region change and the screenshots, 5 to 10 minutes)
    run.cmd full      (Windows, everything, 6 to 17 minutes)
    ./run.sh smoke    (Linux)

Leave the machine alone during a full run: other GPU or CPU work changes the numbers. The folder brings
its own Java runtime and needs no installation or administrator rights.

`results/` receives one JSON file named after the mode, and two PNG files per scene. The JSON names the
GPU, driver, Java version, operating system family and processor count, but no machine or user name.

## What is compared

Scene, opaque zones only:

| Variant | Change |
|---|---|
| `upstream` | One uniform, one VAO bind and one `glMultiDrawArrays` per zone, upstream shaders |
| `fragment` | Leaves out an HSL to RGB conversion per fragment that is multiplied by zero when smooth banding is on (the default) |
| `fragment+table` | Also looks vertex colours up in a 256x256 table |
| `indirect` | Upstream shaders, all zones in one `glMultiDrawArraysIndirect` |
| `indirect+fragment+table` | All of the above |
| `indirect+fragment+table+nearest` | Also draws the nearest zones first |

Interface upload: upstream's new buffer per frame, against the plugin's `InterfaceBuffer` from the working
tree, with persistent mapping and with its fallback. The first published results used a prototype of it,
with one and with four threads.

Screenshots: upstream's blocking read, against the plugin's `ScreenshotReader` from the working tree. One frame
of these results is a frame with a screenshot and the three frames after it.

Region change: the longest single frame while a new scene loads. As in the plugin, a loader thread fills
mapped buffers while the old scene is drawn, and one frame swaps the scenes.

| Variant | Change |
|---|---|
| `upstream` | One frame creates and maps two buffers for every new zone. The swap frame frees the old zones and unmaps every new buffer |
| `spread-0.5ms`, `spread-2ms` | Each frame spends at most about that long on creating, unmapping and freeing. The loader starts filling as soon as the first buffer exists |
| `pool` | One buffer for all new zones |
| `pool+spread-0.5ms` | One buffer, with vertex arrays and frees spread over frames |

The scenarios are a teleport (529 new zones, 1,058 buffers), a region border (172 new zones) and a teleport with
more faces. Frames are paced to 144 per second, because spreading work over frames makes the load take longer, and
the load time is reported too. The loader takes 41 ns per face, as measured for `SceneUploader`.

## Method

- Every variant draws the same camera path. Blocks of frames are interleaved in a shuffled order, and
  each block is compared with upstream's block of the same round. Intervals are 95% t intervals.
- GPU time comes from `GL_TIME_ELAPSED` queries. At most two frames are in flight.
- Before timing, four views per scene are drawn every way and compared with upstream pixel by pixel. The
  JSON reports how many pixels differ and by how much.

- For the region change, the time of a frame is the client thread's work plus waiting for the GPU to be at most one
  frame behind. The same frames without a load give the longest frame that the machine's own noise causes.
- Before the region change is timed, every frame of a load must match the whole old scene up to the swap and
  the whole new scene from it on, and all buffers are read back and compared, also for zones out of view.

## Results

[2026-12-27, NVIDIA RTX 4090](../results/2026-12-27-gpu-offscreen.json), discussed in
[gpu-zone-drawing.md](../../docs/experiments/gpu-zone-drawing.md). A full run took about 2 minutes there. Published
files leave out the driver, operating system and processor count.

## Limits

- The scene is synthetic, and its faces per zone are guesses. Results are not in-game FPS.
- Sorted transparent models, actors, the interface draw and presenting to a window are not covered.
- Upstream's zone order in the real client is unknown here. `upstream` draws zones in scene order, so the
  gain of `nearest` may already exist in the client.
- The indirect candidate keeps a second copy of the zone vertices and needs OpenGL 4.4, so macOS would
  keep the current path.
- With software rendering the benchmark only checks correctness. Its times then say nothing about a GPU.

- The region change covers buffers only. The client's own loading, which may block frames for longer, is not in it.
- With `pool`, zones that carry over to the next scene keep the whole old buffer in memory. That is not measured.

## Build

    ./build.sh windows <JDK 11> <Windows JDK 11> <jar folder> <output folder>

See the comment at the top of `build.sh` for the jars it needs.
