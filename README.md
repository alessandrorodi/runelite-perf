# runelite-perf

**A faster RuneLite, with every gain measured.**

[RuneLite](https://github.com/runelite/runelite) is the open-source client many people use to play Old School RuneScape. This project finds the slow parts of its code, makes them faster without changing what they do, and publishes the before and after.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/wins-dark.svg">
  <img src="docs/charts/wins-light.svg" width="100%" alt="Before and after: login with a long loot history 413 to 0.8 ms, splash screen 568 to 301 ms, 50 highlighted clickboxes 18.0 to 6.20 ms, finding NPCs to highlight 2.51 to 0.31 ms, interface at 4K 4.36 to 2.69 ms, 40 marked tiles with a still camera 1.52 to 0.28 ms.">
</picture>

**[See every result](https://alessandrorodi.github.io/runelite-perf/)** · [Run the lab yourself](#run-the-lab) · [What comes next](docs/TOP-50.md)

> [!NOTE]
> These are test results for single parts of the client. **In-game FPS has not been measured yet.**
> This is an independent, unofficial project, not affiliated with or approved by RuneLite or Jagex. There is nothing to download and play here. To play, use the [official client](https://runelite.net).

## How the client works, and what got faster

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/diagram-dark.svg">
  <img src="docs/charts/diagram-light.svg" width="100%" alt="Steps of starting the client: splash screen 568 to 301 ms, core plugins load 1583 to 1357 ms, hub plugins load 1606 to 1509 ms, plugins start 1025 to 934 ms, login with a long loot history 413 to 0.8 ms. Steps of drawing one frame: 200 moving models 4.35 to 3.50 ms, 50 clickboxes 18.0 to 6.20 ms, 40 tile markers with a still camera 1.52 to 0.28 ms, 4 panels 0.34 to 0.19 ms, interface at 4K 4.36 to 2.69 ms. Game logic, plugin events and the GPU have no number here.">
</picture>

## What you might notice

These are expectations from the tests above. Nobody has measured them in a running client yet.

- **Logging in:** the loot tracker no longer blocks input while it loads a long history. The work moves to the first time you open its panel, and is done there in short steps of about 30 ms at most.
- **Starting up:** the splash screen appears sooner, and plugins load a little faster.
- **Busy screens:** less work per frame with many highlights, clickboxes or info panels. Marked tiles gain most while the camera is still.
- **High resolutions:** less work per frame with the GPU plugin on, most of all at 4K. Not on macOS, and this code has not run in a real client yet.

With few overlays on screen, expect little difference.

<details>
<summary><b>Every change, and when it helps</b></summary>

<br>

**While playing**

| Operation | Speedup | How | When it helps |
|---|--:|---|---|
| Matching NPC names ([#12](https://github.com/alessandrorodi/runelite-perf/pull/12)) | 6.3x to 8.0x | Matches wildcards directly instead of compiling a regex each time | When NPCs spawn or the list changes, not on every frame |
| Tile markers ([#11](https://github.com/alessandrorodi/runelite-perf/pull/11)) | 5.4x | Keeps the pixels of a tile until it moves on screen | Only while the camera is still |
| Highlight shapes ([#28](https://github.com/alessandrorodi/runelite-perf/pull/28)) | 1.4x to 2.4x | Computes pixel coverage without Java2D and keeps it for shapes that repeat | Moving tiles gain 1.4x to 1.5x. Shapes that hold for 5 frames gain more: 2.4x for tiles, 1.75x for hulls. Hulls that change on every frame show no clear gain. Measured against `main` with #11, not upstream |
| Clickbox outlines ([#10](https://github.com/alessandrorodi/runelite-perf/pull/10)) | 3.1x to 5.6x | Each edge visits only the rows it covers | Computing only, while an overlay draws clickboxes. With drawing included it is 2.9x |
| Model outlines ([#26](https://github.com/alessandrorodi/runelite-perf/pull/26)) | 1.3x to 1.9x | [Finds outline pixels 32 at a time](docs/experiments/model-outlines.md) | With many outlined NPCs or objects, here 50 of 600 faces. Hovering outlines only one at a time |
| Reading settings ([#4](https://github.com/alessandrorodi/runelite-perf/pull/4)) | 3.2x to 4.3x | One cache slot per setting instead of a shared cache of 256 | About 13 µs per pass over 165 settings, measured on Java 11 |
| Highlight hulls ([#17](https://github.com/alessandrorodi/runelite-perf/pull/17)) | 2.5x to 4.0x | Builds the hull from the outer points of each pixel column | Computing only. With drawing included it is 1.3x |
| Overlay panels ([#7](https://github.com/alessandrorodi/runelite-perf/pull/7)) | 1.3x to 1.8x | Blends backgrounds straight into the image | Every panel, infobox and tooltip. More with the GPU plugin on |
| Moving models ([#3](https://github.com/alessandrorodi/runelite-perf/pull/3), [#25](https://github.com/alessandrorodi/runelite-perf/pull/25)) | 1.2x to 2.0x | Collects vertices in an array and copies them once | GPU plugin on. Measured with 500 faces per model |
| Large crowds ([#6](https://github.com/alessandrorodi/runelite-perf/pull/6)) | 2.2x to 3.2x | Uploads actors [on up to 3 worker threads](docs/experiments/actor-upload-threads.md) | From about 100,000 actor faces, on a CPU with spare cores. Off by default with 4 logical processors. Measured against `main` with #25, not upstream, and not run in a real client yet |
| Interface upload ([#23](https://github.com/alessandrorodi/runelite-perf/pull/23)) | 1.6x to 2.1x | Reuses one mapped buffer instead of allocating one per frame | GPU plugin on, with a driver that supports it. Not on macOS |

All numbers are against upstream RuneLite unless noted.

**Starting up and logging in**

| Change | Before and after | Conditions |
|---|--:|---|
| Splash screen opens before the HTTPS setup ends ([#30](https://github.com/alessandrorodi/runelite-perf/pull/30)) | 568 to 301 ms | Startup itself gains only about 90 ms, because the first download still waits for that setup |
| Core plugin classes load in the background ([#13](https://github.com/alessandrorodi/runelite-perf/pull/13)) | 1583 to 1357 ms | On 4 cores. No clear gain on 2 |
| Plugin hub list is requested early ([#9](https://github.com/alessandrorodi/runelite-perf/pull/9)) | 1606 to 1509 ms | 120 hub plugins and a server that answers in 50 ms. A slower server saves more |
| Hub plugins are checked in the background ([#29](https://github.com/alessandrorodi/runelite-perf/pull/29)) | 5210 to 3956 ms | Only when opening files is slow, here 10 ms extra per file. No measurable gain on a normal disk |
| Plugin list is no longer rebuilt for every plugin ([#38](https://github.com/alessandrorodi/runelite-perf/pull/38)) | 1025 to 934 ms | 250 plugins. Inconclusive with 130 |
| Overlay layers are sorted once ([#32](https://github.com/alessandrorodi/runelite-perf/pull/32)) | 148 to 29 ms | Adding 300 overlays. Too small to measure with only the core plugins |
| Loot tracker panel is built when opened ([#36](https://github.com/alessandrorodi/runelite-perf/pull/36), [#41](https://github.com/alessandrorodi/runelite-perf/pull/41)) | 413 to 0.8 ms | 100 saved sources of 10 items each. The first opening then takes about 0.5 s, and blocks input for at most about 30 ms at a time |

These come from separate tests with a mocked game client, so they cannot be added up. Details: [startup](docs/experiments/startup.md), [plugin list](docs/experiments/plugin-list.md), [loot tracker](docs/experiments/loot-tracker-panel.md).

**Not yet run in a real client:** the interface upload ([write-up](docs/experiments/interface-buffer.md)) and the upload of large crowds ([write-up](docs/experiments/actor-upload-threads.md)).

The same work also [fixed a settings cache that could return an outdated value](https://github.com/alessandrorodi/runelite-perf/pull/4), [stopped repeated errors from flooding the log](https://github.com/alessandrorodi/runelite-perf/pull/21) and [kept slow web lookups from holding up other background tasks](https://github.com/alessandrorodi/runelite-perf/pull/5).

</details>

## All benchmarks

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/benchmarks-dark.svg">
  <img src="docs/charts/benchmarks-light.svg" width="100%" alt="74 benchmarks against upstream RuneLite: 39 are faster, none is slower and 35 are inconclusive. The gains lie between 1.2x and 61x. All benchmarks of plugin loading, model outlines, tile shapes, items and events are inconclusive.">
</picture>

The dots beyond 16x are stress cases that a real session may never reach. The run covers `main` at [`a58514c7`](https://github.com/alessandrorodi/runelite-perf/commit/a58514c7), so later changes are not in it.

A faster step does not make the whole frame faster by as much. That is why the lab also times whole test frames, here with `main` at [`7fcdc468`](https://github.com/alessandrorodi/runelite-perf/commit/7fcdc4682b227cbee1db8e3754e88eaefba6a211):

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/frames-dark.svg">
  <img src="docs/charts/frames-light.svg" width="100%" alt="Speedup of whole test frames, all faster than upstream: idle 2.44x, crowd 1.43x, many overlays 1.33x, turning camera 1.42x, and three crowd runs with extra garbage 1.45x to 1.51x.">
</picture>

The gain costs memory. Each frame creates more short-lived objects, which gives the garbage collector more work:

| Test frame | Time per frame | New objects per frame |
|---|--:|--:|
| Idle | 0.07 to 0.03 ms | 8 to 10 KB |
| Crowd | 2.9 to 2.1 ms | 37 to 89 KB |
| Turning camera | 4.6 to 3.2 ms | 50 to 383 KB |
| Many overlays | 8.5 to 6.4 ms | 286 to 1,081 KB |

A second run of the crowd frames with extra garbage, done for the review, came out slightly lower, at 1.38x to 1.44x. These numbers replace lower ones from before 27 December 2026, when the lab drew frames without the clip area that the client always sets.

## How it is measured

```mermaid
flowchart LR
    A[RuneLite] --> C{Same<br/>output?}
    B[Changed<br/>version] --> C
    C -- no --> D[Rejected]
    C -- yes --> E[Time both<br/>in turns]
    E --> F[Faster only if<br/>beyond the noise]
```

Most numbers come from the lab in this repository. It first checks that both versions produce the same pixels, shapes and text. Then it times them in turns on the same machine. A separate review within the project tries to disprove a speedup before it is merged.

Some numbers come from tests outside the lab, and its output check does not cover them: startup, the loot tracker and the [interface upload](benchmarks/gpu/README.md), which needs a real graphics card.

<details>
<summary><b>What the checks cover</b></summary>

<br>

- **A verdict needs a margin.** "Faster" means the whole 95% interval lies more than 3% above upstream. "Inconclusive" means the run cannot tell, not that nothing changed.
- **The noise is checked.** Upstream compared with itself on 20 of the 74 benchmarks above came out at most 8.9% apart, and none was called faster or slower. Model upload, overlay rendering and settings have not had this check yet, and they hold 22 of the 39 gains. The whole test frames were checked only before their correction.
- **The first seconds count.** 31 of these benchmarks were also timed during the first four seconds of a fresh JVM, in six time windows each. The lab called 148 of the 186 windows faster and none slower. Moving tiles, tile highlights and failing overlays had looked slower at first, without a clear result, so they were timed again on a newer version with 20 JVMs per side instead of 5. The crowd, turning camera and many overlays frames were timed the same way. All were faster in every window, except failing overlays, which showed no clear difference in the first 0.1 seconds. The first version of the model upload was clearly slower, which is why it was replaced.
- **The checks are checked.** `./lab selftest` plants bugs in RuneLite and expects the lab to notice each one. The output check only covers what the workloads exercise.
- **Everything is synthetic.** Workloads are generated, and nothing starts a game client.

[BENCHMARKS.md](BENCHMARKS.md) has the full method and its limits.

</details>

## What did not work

| Idea | Why it was dropped |
|---|---|
| [Faster event bus](https://github.com/alessandrorodi/runelite-perf/pull/2) | Registering is faster, but saves less than 0.1 s once per launch. No confirmed gain in sending events |
| [Drawing the scene with fewer GPU calls](docs/experiments/gpu-zone-drawing.md) | An RTX 4090 draws millions of faces in a third of a millisecond, so there was nothing to win |
| [Copying the interface with four threads](docs/experiments/interface-buffer.md) | The whole test frame got only 0.1 ms faster than with one thread |
| [First version of the model upload](docs/experiments/model-uploader-staging.md#cold-start) | Faster once warm, but slower than upstream just after launch. It was merged, caught and fixed |

More in [docs/experiments](docs/experiments/).

## Run the lab

The lab compares any two versions of RuneLite. You need Linux or macOS, Git, Python 3.9 or later and JDK 17. On macOS, set `JAVA_HOME_17_X64` to the JDK's folder.

```sh
git clone https://github.com/alessandrorodi/runelite-perf
cd runelite-perf/benchmarks
./lab compare --baseline 188cf9ea33a66a2e47582f8c0ff746c28b57e7a9 --candidate ..#main --only 'TileMarkers|Clickboxes'
```

It compiles and runs the code you point it at, so use only versions you trust. All options are in the [lab's README](benchmarks/README.md).

## Contribute

Ideas, new workloads and attempts to disprove a number are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md) and the [top 50 list](docs/TOP-50.md). For RuneLite features and bugs, go to [upstream](https://github.com/runelite/runelite).

`main` is RuneLite plus the accepted changes, and `master` is unmodified RuneLite. The graphics on this page are drawn from the result files by [`docs/charts/build.py`](docs/charts/build.py).

[Architecture](ARCHITECTURE.md) · [Roadmap](ROADMAP.md) · [Changelog](CHANGELOG.md) · [Security](SECURITY.md) · [Upstream's README](docs/upstream-README.md)

RuneLite is the work of its [contributors](https://github.com/runelite/runelite/graphs/contributors). It is licensed under the [BSD 2-Clause license](LICENSE), as is everything added here.
