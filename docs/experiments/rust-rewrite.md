# Should RuneLite be rewritten in Rust?

**Status:** rejected as a rewrite and as a way to speed up model upload. Prototype kept in [`experiments/rust-model-upload`](../../experiments/rust-model-upload).
**Baseline:** runelite/runelite `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [report](../../experiments/rust-model-upload/results/report.md), [raw JMH output](../../experiments/rust-model-upload/results/raw). Measured with a standalone harness, not with `./lab compare`.

## Verdict

| Option | Verdict | What decides it |
|---|---|---|
| 1. Full rewrite | No | The game itself is closed Jagex code. Without it there is nothing to rewrite, and replacing it is out of scope here |
| 2. Rust inside the Java client | Not for model upload | At best 1.4x over our optimized Java, and slower on small models |
| 3. Rust renderer (wgpu, Vulkan) | Not for speed | Drawing a synthetic 4K scene already takes under 0.4 ms on an RTX 4090 |
| 4. Better algorithms in Java | Continue | Same hot path: 1.5x to 1.95x over upstream in most cases, with no native code |

## 1. Full rewrite

What is open, under the BSD 2-Clause license, and could legally be ported with attribution:

- `runelite-client`: 1,225 Java files, 223,000 lines, 131 plugin folders. 146 files use Swing and 162 use `Graphics2D`.
- `runelite-api`: 634,000 lines, mostly generated ID tables. It is largely interfaces that something else implements.

What implements them is `net.runelite:injected-client`, a runtime-only dependency published as a 4.3 MB jar with no source here. It is Jagex's Java client with RuneLite's hooks added. Networking, game logic, animation, and the arrays every model is read from all live there.

A Rust client would therefore need its own game client and protocol implementation. This project excludes both: no changes to proprietary game code, and game protocol behaviour stays as it is. What remains possible is a Rust shell around the same Java game, which still needs a JVM.

Two more blockers:

- **Jagex's rules.** Only [RuneLite and HDOS](https://secure.runescape.com/m=news/third-party-client-guidelines?oldschool=1) are approved, and using another client can lead to permanent action. In June 2022 Jagex said it was [not looking to add clients](https://secure.runescape.com/m=news/third-party-clients-update?oldschool=1). I found no later statement that changes this.
- **Plugins.** The [Plugin Hub](https://runelite.net/plugin-hub/) lists about 3,000 plugins, shipped as jars that call the Java API, Swing and `Graphics2D`. A Rust client would have to embed a JVM and emulate those, or drop them.

## 2. Rust inside the Java client

**Which bridge.** RuneLite compiles for Java 11. The [launcher](https://github.com/runelite/launcher/blob/master/.jdk-versions.sh) bundles Java 17 on every platform except Windows on ARM, which gets 21. The Foreign Function and Memory API became final in [Java 22](https://docs.oracle.com/en/java/javase/25/migrate/significant-changes-jdk-22.html), so JNI is the only stable choice.

**Prototype.** `ModelUploader` turns every player, NPC and animated object into vertices each frame. The port covers the plain path and both sorted paths. It writes the same integers as upstream for 20,000 random models (269 million integers). 40 of those models were deliberately broken: Rust refused them and Java took over.

**Results.** ns per input face, lower is better. JDK 17 with the launcher's flags, 4-core 2.1 GHz cloud VM, 5 rounds with a fresh JVM each.

| Path | Faces per model / textured | Upstream Java | Our Java (PR 3) | Rust through JNI | Rust, no boundary | Our Java to Rust |
|---|---|--:|--:|--:|--:|--:|
| plain | 60 / 0% | 24.4 | 12.3 | 17.9 | 10.4 | 0.66x (0.61 to 0.72) |
| plain | 500 / 0% | 25.4 | 17.5 | 12.7 | 10.9 | 1.31x (1.17 to 1.46) |
| plain | 500 / 20% | 33.0 | 22.3 | 22.0 | 18.2 | 1.12x (0.94 to 1.34) |
| plain | 3,000 / 0% | 31.4 | 16.4 | 12.0 | 11.0 | 1.37x (1.25 to 1.50) |
| priority sort | 60 / 0% | 39.3 | 21.7 | 32.5 | 22.4 | 0.66x (0.61 to 0.71) |
| priority sort | 500 / 0% | 36.5 | 22.3 | 24.1 | 20.8 | 0.93x (0.88 to 0.99) |
| priority sort | 500 / 20% | 41.5 | 36.9 | 28.3 | 24.6 | 1.74x (0.77 to 3.92), see below |
| priority sort | 3,000 / 0% | 33.8 | 27.4 | 23.3 | 21.3 | 1.21x (1.03 to 1.43) |

"No boundary" is the limit for a Rust engine: models already in native memory, one call for all of them, no bounds checks. The real client cannot do that, because it owns and animates the models in Java.

**What this says.**

- An empty JNI call costs 9 ns. A real one, passing a model's 17 arrays, costs about 630 ns before any work, more than half of the Rust time for a 60-face model.
- The bottleneck is mostly the work itself. Removing the boundary entirely gives at most about 1.5x over our Java in the cases with a narrow interval.
- Unchecked Rust and an AVX2 build gained little over checked, portable Rust.
- In milliseconds, on this VM: about 0.14 ms per frame at an assumed 30,000 faces, and 2.2 ms at an assumed 450,000, using the plain 500-face row. PR 6 gets more in crowds by using more threads, in Java.

**Where Rust is better: warm-up.** Rust runs at full speed from the first frame. Java has to compile first, and our PR 3 code does it badly on JDK 17: for 0.5 to 4 seconds after a cold start, priority-sorted textured models take 9 to 32 ms per 200 models, against 4 to 6 ms upstream and about 3 ms once settled. That is why one row above has a wide interval. See [warmup.txt](../../experiments/rust-model-upload/results/warmup.txt). The lab runs JDK 11, where this showed in one of four runs.

**Against the warm-up fix.** The table above uses PR 3 as merged. [PR 25](https://github.com/alessandrorodi/runelite-perf/pull/25) (commit `11f75f0`) then fixed its warm-up, and a second run of 5 rounds compared that version with Rust. The noisy row settles, and Rust's lead shrinks to 1.32x at most:

| Path | Faces per model / textured | Our Java (PR 25) | Rust through JNI | Our Java to Rust |
|---|---|--:|--:|--:|
| plain | 60 / 0% | 11.8 | 17.6 | 0.67x (0.66 to 0.67) |
| plain | 500 / 0% | 14.1 | 12.5 | 1.09x (1.01 to 1.18) |
| plain | 500 / 20% | 21.4 | 17.8 | 1.16x (1.05 to 1.28) |
| plain | 3,000 / 0% | 15.6 | 11.8 | 1.32x (1.30 to 1.35) |
| priority sort | 60 / 0% | 22.0 | 29.8 | 0.74x (0.71 to 0.76) |
| priority sort | 500 / 0% | 23.3 | 23.0 | 1.01x (0.99 to 1.03) |
| priority sort | 500 / 20% | 30.3 | 27.1 | 1.10x (0.99 to 1.23) |
| priority sort | 3,000 / 0% | 24.7 | 21.9 | 1.11x (1.10 to 1.13) |

Raw output is in [`results/fixed`](../../experiments/rust-model-upload/results/fixed).

**Other costs.**

- **Garbage collection.** Reading Java arrays without copying them uses JNI critical sections, and G1 [cannot collect](https://openjdk.org/jeps/423) while one is open before Java 22. Copying first avoids that. It cost 40% more in one case and nothing clear in the others.
- **Crashes.** A Java indexing bug is an exception that the GPU plugin catches. An unchecked native one can take down the client.
- **Builds.** RuneLite bundles native libraries for 7 platforms, so a new one must be built, tested and, where the platform requires it, signed for each.

## 3. Rust renderer

[wgpu](https://docs.rs/wgpu/latest/) runs on Vulkan, Metal, Direct3D 12 and OpenGL. The part to replace is 6,600 lines of Java and 1,000 lines of shaders.

The speed case is weak on the one real GPU measured. In the offscreen benchmark on an RTX 4090, a synthetic 4K scene with 4.2 million faces took 0.34 ms for the whole frame, so no renderer can save more than that there. Uploading the interface took 4.2 ms, and a persistent buffer in Java cut that to about 2.5 ms. Integrated and older GPUs were not measured and could look different.

It would also break plugins that draw with OpenGL in the client's context, and every model would still cross from Java each frame.

The honest reason to do it would be compatibility: Apple has deprecated OpenGL, and wgpu would use Metal. That is a platform project, not a performance one.

## 4. Staying in Java

On this same path, the Java rewrite in PR 3 gained 1.5x to 1.95x over upstream in six of eight cases and 1.25x in a seventh. The eighth is the warm-up case above. It runs on every platform RuneLite supports with no new binaries.

## Effort

Effort is for an AI agent like the one that wrote this, unless noted.

| Option | Effort | Basis |
|---|---|---|
| 1. Full rewrite | Not estimated | Typing is not the constraint. The game client is, and that is excluded |
| 2. One hot path in Rust | Minutes for the port, then roughly a day to ship | The port and its test harness took about 10 minutes here. The day is a guess, mostly waiting on builds and tests for 7 platforms |
| 3. Rust renderer | Hours for a first image, then open-ended | 7,600 lines to replace. Checking it on real GPUs and drivers needs people and hardware, and there is no basis here for a figure |
| 4. Next Java change | Minutes to a few hours each | The pull requests in this repository so far |

## Next step

1. Land the warm-up fix (PR 25), and run the lab on JDK 17 as well as 11. This matters more than anything Rust offers.
2. Look at Rust again only for work that has few, large inputs, does not need the game's objects, and stays slow after its algorithm is fixed. Set the bar at 2x over the best Java, including the boundary.

## Limitations

- Models and projection are synthetic. Output went to ordinary memory, not to memory mapped by a graphics driver.
- Only x86-64 Linux was measured, on a shared VM. Nothing here measures frame rate.
- The Rust code computes the harness's stand-in projection itself. The real one belongs to the closed client and might not match bit for bit.
- Face counts per frame are assumptions. No real scene has been counted.
