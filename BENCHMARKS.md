# Benchmark method

## How a comparison works

1. Both refs are fetched, and the classes under test are compiled from each with everything they reference. The harness code is identical for both.
2. Each ref runs every workload and hashes what it produces: pixels, shape vertices, strings and handler order. If any hash differs, the comparison stops, because timing two programs that do different things means nothing.
3. Each round runs one fresh JVM per ref per benchmark. The order flips every round, so slow drift in the machine does not favour one side.
4. Speedup is baseline time divided by candidate time, paired by round, with a 95% t interval. The sample size is the number of JVMs, not iterations, because iterations within a JVM share one JIT outcome.

| Verdict | Meaning |
|---|---|
| faster, slower | The whole interval lies more than 3% from 1 |
| same | The whole interval lies within 3% of 1 |
| inconclusive | Neither. Run more rounds. |

A run covers dozens of benchmarks, so expect an occasional false verdict at 95%. Confirm a surprising result with a second run before relying on it.

## Noise floor

`./lab aa --baseline <ref>` compares a ref with itself. Any "faster" or "slower" it reports is noise. Run it on a machine before trusting small differences there.

## Rules for results

- Compare only within one run. Numbers from different machines, or from different runs on hosted machines, are not comparable.
- Commit the JSON next to the Markdown report. It holds every iteration, the commits, the JVM and the CPU.
- State the share of a frame an operation accounts for before calling an improvement significant.
- Record rejected experiments too, in `docs/experiments/`.

## Limits

- Workloads are generated. They cover realistic shapes and sizes, but nobody has yet shown how closely they match a live session.
- Drawing uses Java's software renderer, as RuneLite's overlays do. GPU measurements come only from the separate [offscreen GPU benchmark](benchmarks/gpu/README.md) on real hardware, and software OpenGL timings will not be presented as GPU performance. `ModelUpload` writes to ordinary memory, while the client writes to memory mapped by the graphics driver, which can behave differently.
- The `Frame` benchmarks combine several operations to compare their weight. They leave out game logic, scene upload and GPU time, so they are not frame times.
- Measurements use a fixed 1 GB heap and G1, not the settings RuneLite's launcher passes.
- Several scene benchmarks move the camera all the time, so they cannot show a gain from work that is reused while it is still. `TileOverlay` turns it every frame, and `Highlights` moves everything every 1 or 5 frames unless `still` is set higher. `TileMarkers` measures both a still and a turning camera.

## Coverage

| Scenario | Benchmark |
|---|---|
| Idle, crowds, many overlays, turning camera | `Frame` |
| Memory pressure from the rest of the client | `FrameLatency` |
| Plugin events, broken handlers, plugin toggling | `EventPost`, `EventToggle`, `EventRegisterAll`, `SchedulerTick`, `ClientThreadDrain` |
| Entity visibility checks | `RenderCallbacks` |
| Tiles, hover shapes, outlines, collision | `TilePolys`, `TileOverlay`, `TileMarkers`, `Clickboxes`, `ConvexHulls`, `Highlights`, `ModelOutlines`, `Pathing` |
| Panels, names, numbers, items, icons | `OverlayPanels`, `NameMatching`, `Quantities`, `ItemLookups`, `IconOutline` |
| Overlays through the real renderer, including broken ones | `OverlayRendering` (client slice) |
| Reading settings, also while they change and from three threads | `ConfigReads`, `ConfigReadsThreaded` (client slice) |
| Filling GPU vertex buffers with moving models | `ModelUpload` (client slice) |
| Uploading a crowd of actors, with free and with busy cores | `ActorUpload` (client slice) |
| Plugin loading in a fresh JVM, with 0, 50 and 120 extra plugins | `StartupCorePlugins`, `StartupTotal` (client slice) |
| Subscribing all core plugins to events in a fresh JVM | `StartupRegisterEvents` (client slice) |
| Scene loading, projectiles, plugin `startUp` methods | Not covered yet |
