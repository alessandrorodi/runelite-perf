# runelite-perf

[![CI](https://github.com/alessandrorodi/runelite-perf/actions/workflows/CI.yml/badge.svg?branch=main)](https://github.com/alessandrorodi/runelite-perf/actions/workflows/CI.yml)
[![License: BSD 2-Clause](https://img.shields.io/badge/license-BSD_2--Clause-blue)](LICENSE)

Making [RuneLite](https://github.com/runelite/runelite) faster, and proving it. This repository holds a set of optimizations and the lab that measures any two RuneLite versions against each other.

> [!IMPORTANT]
> **Independent and unofficial.** Not affiliated with, endorsed by or approved by RuneLite or Jagex. There are no playable builds here, only source and measurements. To play, use the [official client](https://runelite.net).

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/benchmarks-dark.svg">
  <img src="docs/charts/benchmarks-light.svg" alt="Speedup of 83 benchmarks over upstream RuneLite: 41 are faster, none is slower and 42 are inconclusive. The gains lie between 1.1x and 61x. Five of seven whole test frames are inconclusive, and so are all benchmarks of plugin loading, model outlines, tile shapes, items and events.">
</picture>

**[See every result on the results page](https://alessandrorodi.github.io/runelite-perf/)**, with times, intervals and raw data.

Each dot is one synthetic benchmark, run on Java 17 against [upstream of 25 December 2026](https://github.com/runelite/runelite/commit/188cf9ea33a66a2e47582f8c0ff746c28b57e7a9). It covers `main` at [`a58514c7`](https://github.com/alessandrorodi/runelite-perf/commit/a58514c7), so changes merged later are not in it. The ratios above 16x come from stress cases that read 256 or more settings, for the largest one from several threads at once, which a real session may never reach.

[Will I notice?](#will-i-notice) · [What changed](#what-changed) · [What did not work](#what-did-not-work) · [How it is measured](#how-it-is-measured) · [Run the lab](#run-the-lab) · [Contribute](#contribute)

## Will I notice?

Nobody knows yet. An operation that gets 5x faster barely matters if it takes 1% of a frame, so the lab also times whole test frames that combine events, tiles, outlines and panels.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/frames-dark.svg">
  <img src="docs/charts/frames-light.svg" alt="Speedup of whole test frames: idle 1.78x and crowd 1.14x are faster. Many overlays 1.10x, turning camera 1.00x and three crowd runs with extra garbage, 0.96x to 1.03x, are inconclusive.">
</picture>

The idle frame drops from 0.08 to 0.05 ms, so its large ratio saves almost nothing. The crowded frame drops from 3.4 to 3.0 ms, but the same crowd with extra memory pressure shows no clear gain. These frames leave out game logic and the GPU, and no in-game frame rate has been measured.

Gains are most likely where a client draws many highlights, clickboxes, tile markers or panels, or runs the GPU plugin at a high resolution.

## What changed

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/operations-dark.svg">
  <img src="docs/charts/operations-light.svg" alt="Milliseconds before and after: 10 clickboxes 2.79 to 0.62, 100 NPC names 2.51 to 0.31, 40 tile markers with a still camera 1.52 to 0.28, with a turning camera 1.38 to 1.45 (inconclusive), 50 hulls 0.96 to 0.27, 100 overlays 0.50 to 0.27, 4 panels 0.34 to 0.19.">
</picture>

The chart shows `a58514c7`, before highlight shapes ([#28](https://github.com/alessandrorodi/runelite-perf/pull/28)) made tiles faster with a turning camera too. All numbers are against upstream unless noted.

| Operation | Speedup | How | When it helps |
|---|--:|---|---|
| Matching NPC names ([#12](https://github.com/alessandrorodi/runelite-perf/pull/12)) | 6.3x to 8.0x | Matches wildcards directly instead of compiling a regex each time | When NPCs spawn or the list changes, not on every frame |
| Tile markers ([#11](https://github.com/alessandrorodi/runelite-perf/pull/11)) | 5.4x | Keeps the pixels of a tile until it moves on screen | Only while the camera is still |
| Highlight shapes ([#28](https://github.com/alessandrorodi/runelite-perf/pull/28)) | 1.4x to 2.4x | Computes pixel coverage without Java2D and keeps it for shapes that repeat | Moving tiles gain 1.4x to 1.5x. Shapes that hold for 5 frames gain more: 2.4x for tiles, 1.75x for hulls. Hulls that change on every frame show no clear gain. Measured against `main` with #11, not upstream |
| Clickbox outlines ([#10](https://github.com/alessandrorodi/runelite-perf/pull/10)) | 3.1x to 5.6x | Each edge visits only the rows it covers | Computing only, while an overlay draws clickboxes. With drawing included it is 2.9x |
| Reading settings ([#4](https://github.com/alessandrorodi/runelite-perf/pull/4)) | 3.2x to 4.3x | One cache slot per setting instead of a shared cache of 256 | About 13 µs per pass over 165 settings, measured on Java 11 |
| Highlight hulls ([#17](https://github.com/alessandrorodi/runelite-perf/pull/17)) | 2.5x to 4.0x | Builds the hull from the outer points of each pixel column | Computing only. With drawing included it is 1.3x |
| Overlay panels ([#7](https://github.com/alessandrorodi/runelite-perf/pull/7)) | 1.3x to 1.8x | Blends backgrounds straight into the image | Every panel, infobox and tooltip. More with the GPU plugin on |
| Moving models ([#3](https://github.com/alessandrorodi/runelite-perf/pull/3), [#25](https://github.com/alessandrorodi/runelite-perf/pull/25)) | 1.2x to 2.0x | Collects vertices in an array and copies them once | GPU plugin on. Measured with 500 faces per model |
| Large crowds ([#6](https://github.com/alessandrorodi/runelite-perf/pull/6)) | 2.2x to 3.2x | Uploads actors [on up to 3 worker threads](docs/experiments/actor-upload-threads.md) | From about 100,000 actor faces, on a CPU with spare cores. Off by default with 4 logical processors. Measured against `main` with #25, not upstream, and not run in a real client yet |
| Interface upload ([#23](https://github.com/alessandrorodi/runelite-perf/pull/23)) | 1.6x to 2.1x | Reuses one mapped buffer instead of allocating one per frame | GPU plugin on, with a driver that supports it. Not on macOS |

The same work also [fixed a settings cache that could return an outdated value](https://github.com/alessandrorodi/runelite-perf/pull/4), [stopped repeated errors from flooding the log](https://github.com/alessandrorodi/runelite-perf/pull/21) and [kept slow web lookups from holding up other background tasks](https://github.com/alessandrorodi/runelite-perf/pull/5).

### On a real graphics card

With the GPU plugin on, the client copies its whole interface to the graphics card every frame. At 4K that is 33 MB.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/interface-upload-dark.svg">
  <img src="docs/charts/interface-upload-light.svg" alt="Interface upload on an RTX 4090: 4.36 to 2.69 ms at 4K and 1.10 to 0.51 ms at 1080p.">
</picture>

This comes from a [standalone benchmark](benchmarks/gpu/README.md) on one card that only uploads the interface. The new code has not run in a real client yet, where the GPU also draws the scene. [Write-up](docs/experiments/interface-buffer.md)

### Startup

Work that used to wait its turn now runs in the background while the client starts.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/charts/startup-dark.svg">
  <img src="docs/charts/startup-light.svg" alt="Parts of startup: splash screen shown after 0.57 s, now 0.30 s. Core plugin loading 1.58 s, now 1.36 s. Plugin hub loading 1.61 s, now 1.51 s.">
</picture>

The splash screen shows about 0.26 s sooner, but startup itself gains only about 0.09 s from that change, because the first download still waits for the same setup. The three savings overlap and cannot be added up. The plugin hub test assumes a server that answers in 50 ms. With 2 cores, loading classes early showed no clear gain. Installed hub plugins are now also checked in the background, which showed no measurable gain with a normal disk and 1.2 s when opening each file was made 10 ms slower. Sorting each overlay layer once takes 0.12 s off adding 300 overlays, and too little to measure with only the core plugins. The lab's own plugin loading benchmarks start too late to see any of this, which is why they are inconclusive in the first chart. [Write-up](docs/experiments/startup.md)

### After login

The loot tracker used to build its whole side panel after login, even if nobody opened it, and input waited meanwhile. It is now built when it is opened. In a test with 100 saved sources of 10 items each, loading them blocks input for 0.8 ms instead of 413 ms. The work moves to the first time the panel is opened, which then takes about 0.3 s. [Write-up](docs/experiments/loot-tracker-panel.md)

## What did not work

Failed experiments are kept, so nobody has to repeat them.

| Idea | Why it was dropped |
|---|---|
| [Faster event bus](https://github.com/alessandrorodi/runelite-perf/pull/2) | Registering is faster, but saves less than 0.1 s once per launch. No confirmed gain in sending events |
| [Drawing the scene with fewer GPU calls](docs/experiments/gpu-zone-drawing.md) | An RTX 4090 draws millions of faces in a third of a millisecond, so there was nothing to win |
| [Copying the interface with four threads](docs/experiments/interface-buffer.md) | The whole test frame got only 0.1 ms faster than with one thread |
| [First version of the model upload](docs/experiments/model-uploader-staging.md#cold-start) | Faster once warm, but slower than upstream just after launch. It was merged, caught and fixed |

More in [docs/experiments](docs/experiments/).

## How it is measured

```mermaid
flowchart LR
    A[Upstream] --> C{Identical<br/>output?}
    B[Candidate] --> C
    C -- no --> D[Stop]
    C -- yes --> E[Time both in turns,<br/>in fresh JVMs]
    E --> F[Speedup with<br/>95% interval]
```

- **Same output first.** Pixels, shapes and strings are hashed for both versions. If a hash differs, nothing is timed.
- **Same machine, in turns.** Each round starts one fresh JVM per version and flips the order, so drift favours neither.
- **A verdict needs a margin.** "Faster" means the whole 95% interval lies more than 3% above upstream. "Inconclusive" means the run cannot tell, not that nothing changed.
- **The noise is checked.** Upstream compared with itself on 27 of the 83 benchmarks came out at most 8.9% apart, and none was called faster or slower. Model upload, overlay rendering and settings have not had this check yet, and they hold 22 of the 41 gains.
- **The first seconds count.** 35 benchmarks were also timed during the first four seconds of a fresh JVM, in six time windows each. The lab called 154 of the 210 windows faster and none slower. The first half second is noisy: some moving tiles, whole frames and failing overlays looked slower there, without a clear result. The first version of the model upload was clearly slower, which is why it was replaced.
- **The checks are checked.** `./lab selftest` plants bugs in RuneLite and expects the lab to notice each one. The output check only covers what the workloads exercise.

All workloads are generated, and nothing starts a game client. [BENCHMARKS.md](BENCHMARKS.md) has the full method and its limits. The raw data is in [`benchmarks/results/`](benchmarks/results/).

## Run the lab

You need Linux or macOS, Git, Python 3.9 or later and JDK 17. On macOS, set `JAVA_HOME_17_X64` to the JDK's folder.

```sh
git clone https://github.com/alessandrorodi/runelite-perf
cd runelite-perf/benchmarks
./lab compare --baseline 188cf9ea33a66a2e47582f8c0ff746c28b57e7a9 --candidate ..#main --only 'TileMarkers|Clickboxes'
```

The lab depends on nothing else in this repository, so it can compare any two commits, tags or branches of RuneLite or of a fork. It compiles and runs their code, so use only versions you trust. See the [lab's README](benchmarks/README.md) for all options.

## Find your way around

| Path or branch | Contents |
|---|---|
| [`benchmarks/`](benchmarks/) | The lab, the GPU benchmark and all results |
| [`docs/experiments/`](docs/experiments/) | Write-ups, accepted and rejected |
| [`docs/charts/`](docs/charts/) | The charts above. `python3 docs/charts/build.py` redraws them from the result files |
| `main` | Upstream plus accepted optimizations, the lab and these documents |
| `master` | Unmodified upstream RuneLite |
| `exp/*` | Experiments under evaluation |

[Roadmap](ROADMAP.md) · [Architecture](ARCHITECTURE.md) · [Changelog](CHANGELOG.md) · [Security](SECURITY.md) · [Upstream's README](docs/upstream-README.md)

## Contribute

The [top 50 list](docs/TOP-50.md) ranks what could be worth doing next, and what is not. Ideas, new workloads and attempts to disprove a number are all welcome. A change is merged when behaviour stays the same, the gain is measured and it is worth its complexity. Start with [CONTRIBUTING.md](CONTRIBUTING.md). For RuneLite features and bugs, go to [upstream](https://github.com/runelite/runelite).

## Credit and license

RuneLite is the work of its [contributors](https://github.com/runelite/runelite/graphs/contributors). It is licensed under the [BSD 2-Clause license](LICENSE), as is everything added here.
