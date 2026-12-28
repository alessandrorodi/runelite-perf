# runelite-perf

**A faster RuneLite, with every gain measured.**

[RuneLite](https://github.com/runelite/runelite) is the open-source client many people use to play Old School RuneScape. This project finds the slow parts of its code, makes them faster without changing what they do, and publishes the before and after.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/wins-dark.svg">
  <img src="docs/charts/wins-light.svg" width="100%" alt="Before and after: login with a long loot history 413 to 0.8 ms, splash screen 568 to 301 ms, 50 highlighted clickboxes 16.6 to 5.83 ms, finding NPCs to highlight 2.43 to 0.26 ms, interface at 4K 4.36 to 2.69 ms, 40 marked tiles with a still camera 1.47 to 0.24 ms.">
</picture>

**[See every result](https://alessandrorodi.github.io/runelite-perf/)** · [Run the lab yourself](#run-the-lab) · [What comes next](docs/TOP-50.md)

> [!NOTE]
> These are test results for single parts of the client. **In-game FPS has not been measured yet.**
> This is an independent, unofficial project, not affiliated with or approved by RuneLite or Jagex. There is nothing to download and play here. To play, use the [official client](https://runelite.net).

## How the client works, and what got faster

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/diagram-dark.svg">
  <img src="docs/charts/diagram-light.svg" width="100%" alt="Steps of starting the client: splash screen 568 to 301 ms, core plugins load 1583 to 1357 ms, hub plugins load 1606 to 1509 ms, plugins start 1025 to 934 ms, login with a long loot history 413 to 0.8 ms. Steps of drawing one frame: 200 moving models 3.50 to 2.69 ms, 50 clickboxes 16.6 to 5.83 ms, 40 tile markers with a still camera 1.47 to 0.24 ms, 4 panels 0.33 to 0.13 ms, interface at 4K 4.36 to 2.69 ms. Game logic, plugin events and the GPU have no number here.">
</picture>

## What you might notice

These are expectations from the tests above. Nobody has measured them in a running client yet.

- **Logging in:** the loot tracker no longer blocks input while it loads a long history. The work moves to the first time you open its panel, and is done there in short steps of about 30 ms at most.
- **Starting up:** the splash screen appears sooner, and plugins load a little faster.
- **Busy screens:** less work per frame with many highlights, clickboxes or info panels. Synthetic test frames with a crowd, many overlays or a turning camera are about 1.7x faster, without game logic or the GPU. Marked tiles gain most while the camera is still.
- **Fewer hitches:** shorter pauses when you search for an item, or open a panel tab with many item icons. The results can appear a little later.
- **High resolutions:** less work per frame with the GPU plugin on, most of all at 4K. Not on macOS, and this code has not run in a real client yet.

With few overlays on screen, expect little difference.

<details>
<summary><b>Every change, and when it helps</b></summary>

<br>

**While playing**

| Operation | Speedup | How | When it helps |
|---|--:|---|---|
| Matching NPC names ([#12](https://github.com/alessandrorodi/runelite-perf/pull/12)) | 8.2x to 9.3x | Matches wildcards directly instead of compiling a regex each time | When NPCs spawn or the list changes, not on every frame |
| Tile markers ([#11](https://github.com/alessandrorodi/runelite-perf/pull/11)) | 6.1x | Keeps the pixels of a tile until it moves on screen | While the camera is still. When it moves, 1.8x with the later changes to shapes |
| Highlight shapes ([#28](https://github.com/alessandrorodi/runelite-perf/pull/28)) | 1.4x to 2.4x | Computes pixel coverage without Java2D and keeps it for shapes that repeat | Moving tiles gain 1.4x to 1.5x. Shapes that hold for 5 frames gain more: 2.4x for tiles, 1.75x for hulls. Hulls that change on every frame show no clear gain. Measured against `main` with #11, not upstream |
| Clickbox outlines ([#10](https://github.com/alessandrorodi/runelite-perf/pull/10)) | 3.1x to 5.9x | Each edge visits only the rows it covers | Computing only, while an overlay draws clickboxes. With drawing included it is 2.9x to 3.6x |
| Model outlines ([#26](https://github.com/alessandrorodi/runelite-perf/pull/26)) | 1.4x to 1.7x | [Finds outline pixels 32 at a time](docs/experiments/model-outlines.md) | One or 50 outlined NPCs of 600 faces. Hovering outlines only one at a time |
| Highlight shapes that change on every frame ([#56](https://github.com/alessandrorodi/runelite-perf/pull/56)) | about 1.2x | Draws them directly instead of storing their coverage first | Whole test frames with many overlays or a turning camera, and 200 tile overlays. Measured against `main` before the change |
| XP globes ([#60](https://github.com/alessandrorodi/runelite-perf/pull/60)) | 2.3x to 5.2x | Keeps the pixel coverage of circles and arcs between frames | While globes are shown, most between XP drops. The second frame with globes in a session takes 9 to 14 ms once, instead of 3 to 4 ms. Keeps up to 9 MB in memory in the corner of a 4K screen |
| Overlay text ([#64](https://github.com/alessandrorodi/runelite-perf/pull/64)) | 1.2x to 1.35x | Draws text into the image without Java2D | Four whole panels, only with the RuneScape fonts. A plugin that derives a new font for every text can make a frame 13 to 28 µs slower. Measured against `main` with #56 |
| World map points ([#52](https://github.com/alessandrorodi/runelite-perf/pull/52)) | 1.8x to 2.0x | Skips points that are off screen or have no icon | Only while the world map is open |
| Tags in menu text ([#55](https://github.com/alessandrorodi/runelite-perf/pull/55)) | 4.2x to 4.3x | Looks for the brackets directly instead of using a regex | Small: about 2 µs per client tick with an ordinary menu |
| Reading settings ([#4](https://github.com/alessandrorodi/runelite-perf/pull/4)) | 3.0x to 5.6x | One cache slot per setting instead of a shared cache of 256 | Reading 64 settings, which saves 3 to 17 µs per pass. Stress cases with 256 or more gain up to 53x |
| Highlight hulls ([#17](https://github.com/alessandrorodi/runelite-perf/pull/17)) | 2.4x to 3.9x | Builds the hull from the outer points of each pixel column | Computing only. With drawing included it is 1.5x to 2.2x |
| Overlay panels ([#7](https://github.com/alessandrorodi/runelite-perf/pull/7)) | 1.9x to 2.5x | Blends backgrounds straight into the image | Every panel, infobox and tooltip. More with the GPU plugin on. Includes the faster text of #64 |
| Moving models ([#3](https://github.com/alessandrorodi/runelite-perf/pull/3), [#25](https://github.com/alessandrorodi/runelite-perf/pull/25)) | 1.3x to 2.0x | Collects vertices in an array and copies them once | GPU plugin on. Measured with 500 faces per model |
| Large crowds ([#6](https://github.com/alessandrorodi/runelite-perf/pull/6)) | 2.2x to 3.2x | Uploads actors [on up to 3 worker threads](docs/experiments/actor-upload-threads.md) | From about 100,000 actor faces, on a CPU with spare cores. Off by default with 4 logical processors. Measured against `main` with #25, not upstream, and not run in a real client yet |
| Interface upload ([#23](https://github.com/alessandrorodi/runelite-perf/pull/23)) | 1.6x to 2.1x | Reuses one mapped buffer instead of allocating one per frame | GPU plugin on, with a driver that supports it. Not on macOS. Measured in a separate test on an RTX 4090 |

All numbers are against upstream RuneLite unless noted. Rows against upstream come from the full run below, unless they say otherwise, so they include later changes to the same code.

**Starting up and logging in**

| Change | Before and after | Conditions |
|---|--:|---|
| Splash screen opens before the HTTPS setup ends ([#30](https://github.com/alessandrorodi/runelite-perf/pull/30)) | 568 to 301 ms | Startup itself gains only about 90 ms, because the first download still waits for that setup |
| Core plugin classes load in the background ([#13](https://github.com/alessandrorodi/runelite-perf/pull/13)) | 1583 to 1357 ms | On 4 cores. No clear gain on 2 |
| Plugin hub list is requested early ([#9](https://github.com/alessandrorodi/runelite-perf/pull/9)) | 1606 to 1509 ms | 120 hub plugins and a server that answers in 50 ms. A slower server saves more |
| Hub plugins are checked in the background ([#29](https://github.com/alessandrorodi/runelite-perf/pull/29)) | 5210 to 3956 ms | Only when opening files is slow, here 10 ms extra per file. No measurable gain on a normal disk |
| Hub plugin classes load in the background ([#31](https://github.com/alessandrorodi/runelite-perf/pull/31)) | about 480 ms less | 120 hub plugins on 4 cores. 180 to 250 ms less on 2 |
| Hub plugins load from the bytes that were verified ([#33](https://github.com/alessandrorodi/runelite-perf/pull/33)) | 80 to 200 ms less | 120 hub plugins on 4 cores. Inconclusive on 2. Keeps about 32 MB in memory |
| Hub plugin updates download four at a time ([#58](https://github.com/alessandrorodi/runelite-perf/pull/58)) | 3.84 to 2.80 s | 20 updates among 120 hub plugins, and a server that answers in 50 ms. Bandwidth was not limited, so large updates on a slow connection gain less. No measurable change without updates |
| Largest side panels are built when opened ([#54](https://github.com/alessandrorodi/runelite-perf/pull/54)) | 848 to 590 ms | Starting 250 plugins. The first opening is slower once per launch: by 90 to 100 ms for the plugin list, and about 35 ms each for the skill calculator and time tracking |
| Plugin list is no longer rebuilt for every plugin ([#38](https://github.com/alessandrorodi/runelite-perf/pull/38)) | 1025 to 934 ms | 250 plugins. Inconclusive with 130 |
| Overlay layers are sorted once ([#32](https://github.com/alessandrorodi/runelite-perf/pull/32)) | 148 to 29 ms | Adding 300 overlays. Too small to measure with only the core plugins |
| Loot tracker panel is built when opened ([#36](https://github.com/alessandrorodi/runelite-perf/pull/36), [#41](https://github.com/alessandrorodi/runelite-perf/pull/41)) | 413 to 0.8 ms | 100 saved sources of 10 items each. The first opening then takes about 0.5 s, and blocks input for at most about 30 ms at a time |

**Shorter pauses**

| Change | Longest pause or wait | Conditions and costs |
|---|--:|---|
| First item search, for a key press ([#47](https://github.com/alessandrorodi/runelite-perf/pull/47)) | 46 to 4.4 ms | 30,000 items. Opening the search takes 20.7 ms the first time instead of 10.8 ms, and some results appear a tick or more later |
| Panel tab with 194 new item icons ([#48](https://github.com/alessandrorodi/runelite-perf/pull/48)) | 78.5 to 7 ms | The last icon appears after 256 ms instead of 95 ms |
| World list arrives while its panel is closed ([#50](https://github.com/alessandrorodi/runelite-perf/pull/50)) | 71.9 to 2.7 ms | 300 worlds. Opening the panel gets slower: 76.9 ms instead of 42 ms the first time, and 58.2 ms instead of 22.9 ms after a refresh |
| Login while another client holds the settings lock ([#49](https://github.com/alessandrorodi/runelite-perf/pull/49)) | 302 to 0.2 ms | Needs two open clients with synced profiles. Other background tasks wait instead |
| Background tasks behind a 4K screenshot ([#39](https://github.com/alessandrorodi/runelite-perf/pull/39)) | 761 to 0.2 ms | Saving a screenshot takes as long as before |

These come from separate tests with a mocked game client, so they cannot be added up. Details: [startup](docs/experiments/startup.md), [plugin list](docs/experiments/plugin-list.md), [loot tracker](docs/experiments/loot-tracker-panel.md).

**Not yet run in a real client:** among others, the interface upload ([write-up](docs/experiments/interface-buffer.md)), the upload of large crowds ([write-up](docs/experiments/actor-upload-threads.md)), and #47 to #50, #52, #55, #60 and #64.

The same work also [fixed a settings cache that could return an outdated value](https://github.com/alessandrorodi/runelite-perf/pull/4), [stopped repeated errors from flooding the log](https://github.com/alessandrorodi/runelite-perf/pull/21) and [kept slow web lookups from holding up other background tasks](https://github.com/alessandrorodi/runelite-perf/pull/5).

</details>

## All benchmarks

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/benchmarks-dark.svg">
  <img src="docs/charts/benchmarks-light.svg" width="100%" alt="90 benchmarks against upstream RuneLite: 63 are faster, none is slower, 9 are unchanged and 18 are inconclusive. The gains lie between 1.25x and 53x. No benchmark of plugin loading, tile shapes, items or events shows a gain.">
</picture>

The dots beyond 16x are stress cases that a real session may never reach. The run covers `main` at [`bd50b4f0`](https://github.com/alessandrorodi/runelite-perf/commit/bd50b4f04), so later changes are not in it. The plugin loading rows leave out the network and the plugin hub, so they miss most of the startup changes above. The crowd rows use three upload threads set by hand. A machine with 4 logical processors gets none by default, and 4 of the 63 gains, those with 150 and 450 actors, depend on them.

A faster step does not make the whole frame faster by as much. That is why the lab also times whole test frames, here with the same version of `main`:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/frames-dark.svg">
  <img src="docs/charts/frames-light.svg" width="100%" alt="Speedup of whole test frames, all faster than upstream: crowd 1.75x, turning camera 1.76x, many overlays 1.74x, three crowd runs with extra garbage 1.50x to 1.66x, and idle 4.40x.">
</picture>

These frames are synthetic. They leave out game logic and the GPU, so they say nothing about in-game FPS.

| Test frame | Time per frame | New objects per frame |
|---|--:|--:|
| Crowd | 2.84 to 1.62 ms | 36 to 23 KB |
| Turning camera | 4.25 to 2.41 ms | 49 to 95 KB |
| Many overlays | 8.23 to 4.74 ms | 279 to 257 KB |
| Idle | 0.07 to 0.02 ms | 9 to 4 KB |

The idle frame has the largest ratio, but that is only about 0.05 ms per frame.

A turning camera still creates more short-lived objects than upstream, which gives the garbage collector more work. The same goes for a separate test with 200 tile overlays: it is 1.76x faster, but creates 198 KB per frame instead of 32 KB.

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

- **A verdict needs a margin.** "Faster" means the whole 95% interval lies more than 3% above upstream. "Unchanged" means the whole interval lies within 3% of upstream. "Inconclusive" means the run cannot tell, not that nothing changed.
- **The noise is checked.** Upstream was compared with itself on 43 of the 90 benchmarks above and on the seven whole test frames. None was called faster or slower, and none came out more than 8.9% apart. A separate test with 200 tile overlays is noisier: two runs of the same version differed by 17.7%. Another 13 benchmarks were checked on a second machine: none was called faster or slower, and the largest difference was 12%, for menu tags. Seven of the 63 gains have not had this check yet: three of the XP globes and four of the large crowds.
- **The first seconds count.** 31 of these benchmarks were also timed, with an older version of `main`, during the first four seconds of a fresh JVM, in six time windows each. The lab called 148 of the 186 windows faster and none slower. Moving tiles, tile highlights and failing overlays had looked slower at first, without a clear result, so they were timed again on a newer version with 20 JVMs per side instead of 5. The crowd, turning camera and many overlays frames were timed the same way. All were faster in every window, except failing overlays, which showed no clear difference in the first 0.1 seconds. The first version of the model upload was clearly slower, which is why it was replaced.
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
