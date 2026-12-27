# Top 50 performance opportunities

Ranked by what a player would notice, not by the largest speedup. Frame time that repeats, freezes and launch time come first. Ideas without a gain come last, with the reason. State of `main` at `85fe527`, 27 December 2026. Code links are pinned to that commit.

A frame lasts 6.9 ms at 144 Hz. No entry is a claim about frames per second in the game, because no frame times from real play exist yet.

- **Measured** means a benchmark of the change exists. **Cost measured** means only today's cost was timed, so the gain is what could be removed. **Estimate** and **Guess** come from reading the code.
- Times are for Java 17, which the launcher installs, unless an entry says Java 11. All CPU times come from cloud machines with 4 cores.
- Costs of untested ideas come from [one-off timings](../benchmarks/results/2026-12-27-top-50-sizing.md), not from the lab. An idea needs a lab comparison before anyone quotes a speedup.
- Gains can't be added up. Several launch entries may be parts of the same time, and the ones that run while plugins start may explain some of the 3.9 s in the first untested idea.
- The order of ideas with unknown gains is a judgment and will change once they are measured.

## Best five untested ideas

1. [Time each plugin's start, then fix what it shows](#2-time-each-plugins-start-then-fix-what-it-shows): unknown, at most 3.9 s. Ceiling measured, gain unknown.
2. [Spread scene buffer creation over several frames](#4-spread-scene-buffer-creation-over-several-frames): unknown, a hitch when a region loads. Estimate from code.
3. [Build the loot tracker panel when it is first opened](#7-build-the-loot-tracker-panel-when-it-is-first-opened): 0.4 s freeze of input and side panels, then 4 to 8 ms per kill. Cost measured, gain estimated.
4. [Update one row of the plugin list, and build the list when first opened](#9-update-one-row-of-the-plugin-list-and-build-the-list-when-first-opened): 0.3 to 0.7 s at launch, 11 to 13 ms per toggle. Cost measured, gain estimated.
5. [Take screenshots without blocking the client thread or other background work](#10-take-screenshots-without-blocking-the-client-thread-or-other-background-work): at least 7.8 ms hitch at 4K, 1.8 ms at 1080p, and 0.8 s of blocked background work. Cost measured in part.

## Ranking

| # | Opportunity | Gain | When | Basis | Status |
|--:|---|---|---|---|---|
| 1 | [Keep the interface buffer mapped](#1-keep-the-interface-buffer-mapped) | 1.68 ms per frame at 4K, 0.59 ms at 1080p | Every frame with the GPU plugin | Measured | merged [#23](https://github.com/alessandrorodi/runelite-perf/pull/23) |
| 2 | [Time each plugin's start, then fix what it shows](#2-time-each-plugins-start-then-fix-what-it-shows) | Unknown, at most 3.9 s | Every launch | Ceiling measured, gain unknown | untested |
| 3 | [Prepare model vertices with less work](#3-prepare-model-vertices-with-less-work) | 1.4 ms per frame for 200 models of 500 faces, 7.8 ms at 3,000 faces | Crowds, with the GPU plugin | Measured | merged [#3](https://github.com/alessandrorodi/runelite-perf/pull/3), [#25](https://github.com/alessandrorodi/runelite-perf/pull/25) |
| 4 | [Spread scene buffer creation over several frames](#4-spread-scene-buffer-creation-over-several-frames) | Unknown, a hitch when a region loads | Crossing a region border, teleporting, entering an instance | Estimate from code | untested |
| 5 | [Seed HTTPS from the Windows random generator](#5-seed-https-from-the-windows-random-generator) | About 1.5 s | Launches on Windows where listing network adapters is slow | Cost measured, gain estimated | needs a decision |
| 6 | [Check hub jars in the background and load them from the checked bytes](#6-check-hub-jars-in-the-background-and-load-them-from-the-checked-bytes) | 0.08 to 0.2 s normally, 2.6 s when opening files is slow | Launches with many hub plugins, mostly where antivirus slows file opens | Measured, slow case simulated | merged [#29](https://github.com/alessandrorodi/runelite-perf/pull/29), in progress [#33](https://github.com/alessandrorodi/runelite-perf/pull/33) |
| 7 | [Build the loot tracker panel when it is first opened](#7-build-the-loot-tracker-panel-when-it-is-first-opened) | 0.4 s freeze of input and side panels, then 4 to 8 ms per kill | Logging in or switching profile with a long loot history | Cost measured, gain estimated | untested |
| 8 | [Give chat and hiscore lookups their own threads](#8-give-chat-and-hiscore-lookups-their-own-threads) | Up to 5 s less delay for other background work | Many slow lookups at once | Measured | merged [#5](https://github.com/alessandrorodi/runelite-perf/pull/5) |
| 9 | [Update one row of the plugin list, and build the list when first opened](#9-update-one-row-of-the-plugin-list-and-build-the-list-when-first-opened) | 0.3 to 0.7 s at launch, 11 to 13 ms per toggle | Every launch with many plugins, and each toggle while the list is open | Cost measured, gain estimated | untested |
| 10 | [Take screenshots without blocking the client thread or other background work](#10-take-screenshots-without-blocking-the-client-thread-or-other-background-work) | At least 7.8 ms hitch at 4K, 1.8 ms at 1080p, and 0.8 s of blocked background work | Automatic screenshots on level-ups, pets and rewards | Cost measured in part | untested |
| 11 | [Load hub plugin classes in the background](#11-load-hub-plugin-classes-in-the-background) | 0.48 s on 4 cores, 0.2 s on 2 | Launches with many hub plugins | Measured | in progress [#31](https://github.com/alessandrorodi/runelite-perf/pull/31) |
| 12 | [Set up the HTTP client while the splash screen opens](#12-set-up-the-http-client-while-the-splash-screen-opens) | Splash 0.26 s sooner, up to 1.8 s with slow seeding. Total 0.1 to 0.2 s | Every launch | Measured | merged [#30](https://github.com/alessandrorodi/runelite-perf/pull/30) |
| 13 | [Load core plugin classes in the background](#13-load-core-plugin-classes-in-the-background) | 0.25 to 0.3 s on 4 cores | Every launch | Measured | merged [#13](https://github.com/alessandrorodi/runelite-perf/pull/13) |
| 14 | [Request the hub manifest early](#14-request-the-hub-manifest-early) | 0.09 s with a fast server, 0.5 s with a slow one | Every launch with hub plugins | Measured, network simulated | merged [#9](https://github.com/alessandrorodi/runelite-perf/pull/9) |
| 15 | [Upload actors on worker threads](#15-upload-actors-on-worker-threads) | 1.8 ms per frame at 150,000 actor faces, 8.8 ms at 450,000 | Very large crowds, on a CPU with spare cores | Measured | merged [#6](https://github.com/alessandrorodi/runelite-perf/pull/6) |
| 16 | [Compute clickbox outlines faster](#16-compute-clickbox-outlines-faster) | 2.2 ms per frame for 10 objects of 1,000 faces | Object highlights, agility courses | Measured | merged [#10](https://github.com/alessandrorodi/runelite-perf/pull/10) |
| 17 | [Reuse tile outlines while the camera is still](#17-reuse-tile-outlines-while-the-camera-is-still) | 1.2 ms per frame for 40 tiles | Marked tiles, only while the camera is still | Measured | merged [#11](https://github.com/alessandrorodi/runelite-perf/pull/11) |
| 18 | [Draw highlight shapes without Java2D](#18-draw-highlight-shapes-without-java2d) | 0.8 ms per frame for 50 moving tiles, 1.4 ms for 50 hulls that hold a pose for 5 frames | Tile markers and NPC highlights while moving | Measured | merged [#28](https://github.com/alessandrorodi/runelite-perf/pull/28) |
| 19 | [Compute convex hulls by columns](#19-compute-convex-hulls-by-columns) | 0.7 ms per frame for 50 NPCs of 1,000 faces | NPC and object hull highlights | Measured | merged [#17](https://github.com/alessandrorodi/runelite-perf/pull/17) |
| 20 | [Find model outline pixels 32 at a time](#20-find-model-outline-pixels-32-at-a-time) | 0.65 ms per frame for 50 NPCs | NPC, object or player outlines | Measured | in progress [#26](https://github.com/alessandrorodi/runelite-perf/pull/26) |
| 21 | [Match highlight names faster](#21-match-highlight-names-faster) | 2.2 ms for 50 patterns against 100 names | When names are matched again, such as after a settings change | Measured | merged [#12](https://github.com/alessandrorodi/runelite-perf/pull/12) |
| 22 | [Load sidebar panels when they are first opened](#22-load-sidebar-panels-when-they-are-first-opened) | 0.1 to 0.2 s for each large panel | Every launch | Cost measured on Java 11, gain estimated | untested |
| 23 | [Download changed hub jars in parallel](#23-download-changed-hub-jars-in-parallel) | Roughly one server round trip for each jar after the first few | Launches after hub plugins were updated, or a first launch | Estimate from code | untested |
| 24 | [Limit how long launch waits for remote profiles](#24-limit-how-long-launch-waits-for-remote-profiles) | Unknown, up to the network timeout | Launches of signed-in users with a slow connection | Estimate from code | needs a decision |
| 25 | [Sort each overlay layer once](#25-sort-each-overlay-layer-once) | 0.12 s with 300 overlays | Launches with many overlay plugins | Measured | merged [#32](https://github.com/alessandrorodi/runelite-perf/pull/32) |
| 26 | [Upload zones on more than one thread](#26-upload-zones-on-more-than-one-thread) | Perhaps 20 to 60 ms shorter scene loads | Region loads | Guess | untested |
| 27 | [Draw the last clickbox plugins through the shared rasterizer](#27-draw-the-last-clickbox-plugins-through-the-shared-rasterizer) | Up to about 0.3 ms per frame for 10 large clickboxes | Agility courses, Pyramid Plunder, Blast Furnace, the Abyss | Guess from related measurements | untested |
| 28 | [Remove double work from inventory tag fills](#28-remove-double-work-from-inventory-tag-fills) | Up to 0.5 ms per frame | Over 32 differently tagged item stacks visible, with fill turned on | Cost measured, case constructed | untested |
| 29 | [Skip hidden points on the world map](#29-skip-hidden-points-on-the-world-map) | 0.10 to 0.17 ms per frame | World map open | Measured on a prototype input, not on a patch | untested |
| 30 | [Cache the drawing of XP globes](#30-cache-the-drawing-of-xp-globes) | About 0.06 ms per frame for each globe | XP globes shown while training | Cost measured, gain estimated | in review [#PRNUM](https://github.com/alessandrorodi/runelite-perf/pull/PRNUM) |
| 31 | [Draw panel backgrounds faster](#31-draw-panel-backgrounds-faster) | 0.16 ms per frame for 4 panels with the GPU plugin | Info panels, tooltips, infoboxes | Measured | merged [#7](https://github.com/alessandrorodi/runelite-perf/pull/7) |
| 32 | [Stroke moving hulls directly](#32-stroke-moving-hulls-directly) | Perhaps 0.5 ms per frame for 50 hulls | NPC highlights during movement | Guess | untested |
| 33 | [Mark covered outline pixels with fewer writes](#33-mark-covered-outline-pixels-with-fewer-writes) | Perhaps 0.2 ms per frame for 50 outlines | NPC outlines | Guess | untested |
| 34 | [Match bank tags without parsing them again](#34-match-bank-tags-without-parsing-them-again) | Unknown, on each key press | Searching a large bank with bank tags | Estimate from code | untested |
| 35 | [Look up item bounds once for all item overlays](#35-look-up-item-bounds-once-for-all-item-overlays) | Unknown, probably under 0.2 ms per frame | Bank open with several item overlays | Estimate from code | untested |
| 36 | [Prepare ground item text when it changes](#36-prepare-ground-item-text-when-it-changes) | Unknown, probably under 0.2 ms per frame | Large loot piles | Estimate from code | untested |
| 37 | [Save settings on their own thread](#37-save-settings-on-their-own-thread) | Unknown delay of other background work | Settings changes on a slow disk or with a large profile | Estimate from code | untested |
| 38 | [Handle object spawns once for all plugins](#38-handle-object-spawns-once-for-all-plugins) | Unknown, part of the region load hitch | Region loads with many plugins | Estimate from code | untested |
| 39 | [Resolve roof overrides by chunk](#39-resolve-roof-overrides-by-chunk) | Unknown, part of the scene load | Loading regions that have roof overrides | Estimate from code | untested |
| 40 | [Index plugin conflicts by name](#40-index-plugin-conflicts-by-name) | About 0.02 s | Every launch | Cost measured, gain estimated | untested |
| 41 | [Read settings without copying](#41-read-settings-without-copying) | About 0.013 ms per frame at 165 settings | Every frame with many plugins | Measured on Java 11 | merged [#4](https://github.com/alessandrorodi/runelite-perf/pull/4) |
| 42 | [Reuse colours and label positions of ground markers](#42-reuse-colours-and-label-positions-of-ground-markers) | Under 0.1 ms per frame | Dozens of labelled tiles | Guess | untested |
| 43 | [Share a class archive between launches](#43-share-a-class-archive-between-launches) | About 0.45 s | Every launch | Measured | rejected |
| 44 | [Draw near zones first](#44-draw-near-zones-first) | 0.03 to 0.10 ms per frame | GPU plugin | Measured on an RTX 4090 | deferred |
| 45 | [Batch zone draws with indirect draws](#45-batch-zone-draws-with-indirect-draws) | None, 10 to 15% more GPU time | GPU plugin | Measured on an RTX 4090 | rejected |
| 46 | [Upload only changed parts of the interface](#46-upload-only-changed-parts-of-the-interface) | None | GPU plugin | Measured | rejected |
| 47 | [Rewrite event dispatch](#47-rewrite-event-dispatch) | Under 1% of a frame | Every frame | Measured | rejected, [#2](https://github.com/alessandrorodi/runelite-perf/pull/2) not merged |
| 48 | [Rewrite in Rust or native code](#48-rewrite-in-rust-or-native-code) | At best about 1.4x over the improved Java, on isolated loops | Not applicable | Measured | rejected, [#24](https://github.com/alessandrorodi/runelite-perf/pull/24) |
| 49 | [Tune the garbage collector](#49-tune-the-garbage-collector) | Pauses average 2 to 3 ms, 5 ms at most | Long sessions | Measured | rejected |
| 50 | [Cache overlay text as images](#50-cache-overlay-text-as-images) | 0.2 µs for each shadowed string, 2.6 µs for each outlined one | Text overlays | Measured | rejected |

## Details

### 1. Keep the interface buffer mapped

The offscreen GPU benchmark on an RTX 4090 went from 4.37 to 2.69 ms per test frame at 4K and from 1.10 to 0.51 ms at 1080p. The test frame is not a game frame.

- Where: [`GpuPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java)
- Risk: The plugin wiring has not run in a real client yet. Other drivers are unmeasured.
- Effort: Done
- Status: merged [#23](https://github.com/alessandrorodi/runelite-perf/pull/23)

### 2. Time each plugin's start, then fix what it shows

In one recorded launch of a development build, starting plugins took 5 to 6 s, and 3.9 s of that matched no known cost. It has not been reproduced in the cloud. A release build may not have it. The first step is a log line with the slowest plugins, because nothing records this today.

- Where: [`PluginManager:218`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/PluginManager.java#L218)
- Risk: None for the timing itself.
- Effort: Small for the timing, unknown for the fix
- Status: untested

### 3. Prepare model vertices with less work

2.70 to 1.32 ms and 17.9 to 10.1 ms for unsorted, untextured models on Java 17. Depth-sorted models of 500 faces gain 1.2x to 1.5x.

- Where: `plugins/gpu`
- Risk: Low. The first version was slow for the first seconds, which [#25](https://github.com/alessandrorodi/runelite-perf/pull/25) fixed.
- Effort: Done
- Status: merged [#3](https://github.com/alessandrorodi/runelite-perf/pull/3), [#25](https://github.com/alessandrorodi/runelite-perf/pull/25)

### 4. Spread scene buffer creation over several frames

One client thread task creates and maps up to two buffers for each of 529 zones, and `swapScene` later unmaps all of them in one frame. Both block drawing. Zones that carry over are reused, so a region border costs less than a teleport. The loader thread already waits for the first task, so it can be split into batches. The unmaps can start once each zone is filled.

- Where: [`GpuPlugin:1889`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L1889), [`GpuPlugin:2084`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L2084)
- Risk: Medium. The scene swap must stay atomic, and drivers differ. Needs a real GPU to measure.
- Effort: Medium
- Status: untested

### 5. Seed HTTPS from the Windows random generator

The recorded launch spent about 1.5 s seeding `SecureRandom`, because the JDK lists network adapters. [#30](https://github.com/alessandrorodi/runelite-perf/pull/30) already hides it behind the splash screen, but the first download still waits for it.

- Where: HTTP client setup in `RuneLite.java`
- Risk: It changes the source of randomness for HTTPS, so it is a security decision and not only a speed one.
- Effort: Small
- Status: needs a decision

### 6. Check hub jars in the background and load them from the checked bytes

At normal speed the author measured 75 ms, and the review 222 ms (123 to 379) for the second change on 4 cores with the launcher's heap size, with nothing conclusive on 2. The 2.6 s needs a simulated 10 ms for each jar open, with 120 plugins. With [#33](https://github.com/alessandrorodi/runelite-perf/pull/33), hub plugins load from the bytes that were verified.

- Where: [`ExternalPluginManager:325`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java#L325)
- Risk: 32 MB of heap for 120 plugins.
- Effort: Done, [#33](https://github.com/alessandrorodi/runelite-perf/pull/33) is approved
- Status: merged [#29](https://github.com/alessandrorodi/runelite-perf/pull/29), in progress [#33](https://github.com/alessandrorodi/runelite-perf/pull/33)

### 7. Build the loot tracker panel when it is first opened

After login the panel builds every box on the UI thread, even if it is never opened. Every item gets a panel, a label and its own popup menu. 100 saved sources with 10 items each took 395 to 471 ms and kept 10 MB, 30 sources took 238 ms. Those are first builds in a new JVM, without layout and painting. Mouse and keyboard events go through the same thread. Changing the ignore list rebuilds everything, 94 to 237 ms.

- Where: [`LootTrackerPanel:507`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/loottracker/LootTrackerPanel.java#L507), [`LootTrackerBox:232`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/loottracker/LootTrackerBox.java#L232)
- Risk: Low. Totals must still be right when the panel opens.
- Effort: Medium
- Status: untested

### 8. Give chat and hiscore lookups their own threads

Ten queued lookups delayed unrelated background work by 5.0 s, now by under 1 ms, with simulated slow servers.

- Where: Chat command and hiscore lookups
- Risk: Low
- Effort: Done
- Status: merged [#5](https://github.com/alessandrorodi/runelite-perf/pull/5)

### 9. Update one row of the plugin list, and build the list when first opened

Each plugin start queues a refresh that updates, removes, sorts and adds back every row. With 250 plugins the refreshes cost 255 to 298 ms, with 130 they cost 65 to 78 ms. The order does not depend on which plugins are on, so only one switch has to change. The first build costs another 388 to 408 ms with 250 rows, partly for loading Swing classes that something else may load anyway.

- Where: [`PluginListPanel:230`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/config/PluginListPanel.java#L230), [`PluginListPanel:349`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/config/PluginListPanel.java#L349)
- Risk: Low
- Effort: Small for the row, medium for the lazy build
- Status: untested

### 10. Take screenshots without blocking the client thread or other background work

Allocating and flipping the image took 7.8 ms at 4K. That leaves out `glReadPixels`, which also waits for the GPU. Encoding the PNG took 805 to 856 ms at 4K and 218 to 300 ms at 1080p on the one shared background thread, where timers and config saves wait. Read through a pixel buffer a frame later, flip on another thread and encode on its own thread.

- Where: [`GpuPlugin:1625`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L1625), [`ImageCapture:225`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/util/ImageCapture.java#L225)
- Risk: Low to medium. The image must still show the frame that triggered it.
- Effort: Medium
- Status: untested

### 11. Load hub plugin classes in the background

Measured in the startup fixture with 120 synthetic plugins on Java 17. On 2 cores the author measured 0.18 s and the review 0.25 s.

- Where: [`ExternalPluginManager`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java)
- Risk: Class loading order. Classes are never initialized early.
- Effort: Done, approved
- Status: in progress [#31](https://github.com/alessandrorodi/runelite-perf/pull/31)

### 12. Set up the HTTP client while the splash screen opens

568 to 301 ms until the splash shows, and 2,076 to 288 ms with 1.5 s of simulated slow seeding.

- Where: `RuneLite.java`
- Risk: Low
- Effort: Done
- Status: merged [#30](https://github.com/alessandrorodi/runelite-perf/pull/30)

### 13. Load core plugin classes in the background

The author measured 222 ms without waiting for the client config, the reviewer 254 ms. No gain was shown on 2 cores.

- Where: [`PluginManager:258`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/PluginManager.java#L258)
- Risk: Low
- Effort: Done
- Status: merged [#13](https://github.com/alessandrorodi/runelite-perf/pull/13)

### 14. Request the hub manifest early

93 ms saved at a 50 ms server delay and 508 ms at 500 ms.

- Where: [`ExternalPluginManager`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java)
- Risk: Low
- Effort: Done
- Status: merged [#9](https://github.com/alessandrorodi/runelite-perf/pull/9)

### 15. Upload actors on worker threads

The review measured 3.27 to 1.51 ms at 150,000 faces with 3 workers on Java 17. At the extreme of 450,000 faces it was 13.1 to 4.3 ms. There is no gain below about 100,000 faces, and nobody has counted the faces of a real crowd.

- Where: [`GpuPlugin:883`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L883)
- Risk: Threading. About 20% more CPU time. Shutdown and settings paths have not run in a real client.
- Effort: Done
- Status: merged [#6](https://github.com/alessandrorodi/runelite-perf/pull/6)

### 16. Compute clickbox outlines faster

2,794 to 619 µs on Java 17, 522 to 171 µs at 200 faces.

- Where: `Perspective.getClickbox` in `runelite-api`
- Risk: Low
- Effort: Done
- Status: merged [#10](https://github.com/alessandrorodi/runelite-perf/pull/10)

### 17. Reuse tile outlines while the camera is still

1,518 to 279 µs on Java 17. The gain with a moving camera came later, from [#28](https://github.com/alessandrorodi/runelite-perf/pull/28).

- Where: [`OverlayUtil`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/OverlayUtil.java)
- Risk: Low
- Effort: Done
- Status: merged [#11](https://github.com/alessandrorodi/runelite-perf/pull/11)

### 18. Draw highlight shapes without Java2D

2,660 to 1,816 µs and 3,145 to 1,794 µs on Java 17. Shapes that change every frame, apart from tiles, show no clear gain. How long an NPC pose lasts in play is unmeasured.

- Where: [`OverlayUtil`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/OverlayUtil.java)
- Risk: Low on Java 17. Unusual clipped shapes can differ on Java 21.
- Effort: Done
- Status: merged [#28](https://github.com/alessandrorodi/runelite-perf/pull/28)

### 19. Compute convex hulls by columns

962 to 269 µs on Java 17.

- Where: `Jarvis.convexHull` in `runelite-api`
- Risk: Low
- Effort: Done
- Status: merged [#17](https://github.com/alessandrorodi/runelite-perf/pull/17)

### 20. Find model outline pixels 32 at a time

1,789 to 1,137 µs on Java 17, 1.3x to 1.9x over all cases.

- Where: [`ModelOutlineRenderer`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/outline/ModelOutlineRenderer.java)
- Risk: Low, output compared pixel by pixel.
- Effort: Done, approved
- Status: in progress [#26](https://github.com/alessandrorodi/runelite-perf/pull/26)

### 21. Match highlight names faster

2,513 to 312 µs on Java 17. This is not a cost of every frame.

- Where: [`WildcardMatcher`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/util/WildcardMatcher.java)
- Risk: Low
- Effort: Done
- Status: merged [#12](https://github.com/alessandrorodi/runelite-perf/pull/12)

### 22. Load sidebar panels when they are first opened

The config, time tracking and world map plugins each took 110 to 190 ms to start in an earlier fixture on Java 11. That includes class loading, and it overlaps with the plugin list entry.

- Where: [`TimeTrackingPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/timetracking/TimeTrackingPlugin.java) and other `startUp` methods
- Risk: Low to medium. Plugins expect their panel to exist after `startUp`.
- Effort: Medium
- Status: untested

### 23. Download changed hub jars in parallel

Jars are requested one after the other. At 50 ms each, 20 updated plugins wait 1 s. Four at a time would wait about 0.25 s.

- Where: [`ExternalPluginManager:359`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java#L359)
- Risk: Low if hash checks stay as they are. More load on the server at once.
- Effort: Small
- Status: untested

### 24. Limit how long launch waits for remote profiles

Remote profiles are listed and synced one after the other before the client starts.

- Where: [`ConfigManager:510`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/config/ConfigManager.java#L510)
- Risk: A shorter wait can start with older settings, or cause a conflict later.
- Effort: Medium
- Status: needs a decision

### 25. Sort each overlay layer once

Each added overlay sorted its layer several times.

- Where: [`OverlayManager`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/OverlayManager.java)
- Risk: Low
- Effort: Done
- Status: merged [#32](https://github.com/alessandrorodi/runelite-perf/pull/32)

### 26. Upload zones on more than one thread

Uploading costs about 41 ns per face on Java 11, so 1 to 2 million new faces would take 40 to 80 ms on one loader thread. The face count is a guess. Players see it only if the loader makes them wait.

- Where: [`SceneUploader`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/SceneUploader.java), [`GpuPlugin:1682`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L1682)
- Risk: Medium. The uploader keeps state between zones.
- Effort: Medium
- Status: untested

### 27. Draw the last clickbox plugins through the shared rasterizer

These call `draw` and `fill` themselves, so they miss [#11](https://github.com/alessandrorodi/runelite-perf/pull/11) and [#28](https://github.com/alessandrorodi/runelite-perf/pull/28). An NPC hull that held its pose got 27 µs cheaper through the rasterizer. A clickbox that changes every frame would gain nothing clear.

- Where: [`AgilityOverlay:153`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/agility/AgilityOverlay.java#L153), [`PyramidPlunderOverlay:160`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/pyramidplunder/PyramidPlunderOverlay.java#L160), [`BlastFurnaceClickBoxOverlay:113`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/blastfurnace/BlastFurnaceClickBoxOverlay.java#L113), [`HerbiboarOverlay:122`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/herbiboars/HerbiboarOverlay.java#L122), [`WoodcuttingSceneOverlay:113`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/woodcutting/WoodcuttingSceneOverlay.java#L113), [`AbyssOverlay:101`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/runecraft/AbyssOverlay.java#L101)
- Risk: Low
- Effort: Small
- Status: untested

### 28. Remove double work from inventory tag fills

The fill cache holds 32 images, but the inventory and worn items can show 39. Going through them in order can evict each image before it is used again. A miss costs 14.6 µs and a hit 1.9 µs. The cache of looked-up tags next to it already holds 39.

- Where: [`InventoryTagsOverlay:67`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/inventorytags/InventoryTagsOverlay.java#L67)
- Risk: None
- Effort: One line
- Status: untested

### 29. Skip hidden points on the world map

The overlay goes through all 1,587 default points. At one zoom level 77 of them were visible. All points took 238 to 265 µs, only the visible ones 81 to 155 µs. `WorldMapPlugin` also rebuilds a map of all quests on every client tick while the map is open.

- Where: [`WorldMapOverlay:136`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/worldmap/WorldMapOverlay.java#L136)
- Risk: Low. Points that snap to the edge must stay.
- Effort: Small
- Status: untested

### 30. Cache the drawing of XP globes

One globe takes 61.5 µs, because two circles and two arcs are drawn with antialiasing in every frame. It changes only on an XP drop. Regeneration arcs and timer pies cost 7 µs each and are not worth it.

- Where: [`XpGlobesOverlay`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/xpglobes/XpGlobesOverlay.java)
- Risk: Low
- Effort: Small
- Status: in review [#PRNUM](https://github.com/alessandrorodi/runelite-perf/pull/PRNUM)

### 31. Draw panel backgrounds faster

342 to 187 µs on Java 17, and 294 to 223 µs without the GPU plugin.

- Where: [`BackgroundComponent`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/components/BackgroundComponent.java)
- Risk: Low
- Effort: Done
- Status: merged [#7](https://github.com/alessandrorodi/runelite-perf/pull/7)

### 32. Stroke moving hulls directly

About half of drawing a hull that changes every frame is widening its outline. A one-pixel outline might be computed straight from the edges.

- Where: [`OverlayUtil`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/OverlayUtil.java)
- Risk: Medium. It must match Java2D pixel by pixel, including the joins.
- Effort: Large
- Status: untested

### 33. Mark covered outline pixels with fewer writes

After [#26](https://github.com/alessandrorodi/runelite-perf/pull/26) this step is an estimated 11 of 16 µs per NPC.

- Where: [`ModelOutlineRenderer`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/outline/ModelOutlineRenderer.java)
- Risk: Medium
- Effort: Large
- Status: untested

### 34. Match bank tags without parsing them again

Each bank item reads two settings, splits a comma-separated list and standardizes the search text again for each tag. Bank value search also runs a regular expression for every item, although the text is the same.

- Where: [`TagManager:116`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/banktags/TagManager.java#L116)
- Risk: Low. The cache must follow tag edits.
- Effort: Small
- Status: untested

### 35. Look up item bounds once for all item overlays

Each overlay asks each item for its parent, bounds and clip, although the result is the same for all overlays.

- Where: [`WidgetItemOverlay:58`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/WidgetItemOverlay.java#L58)
- Risk: Low
- Effort: Small
- Status: untested

### 36. Prepare ground item text when it changes

Names, quantities, prices and timers become new strings in every frame. The collapsed menu compares each entry with all others.

- Where: [`GroundItemsOverlay:226`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/grounditems/GroundItemsOverlay.java#L226)
- Risk: Low
- Effort: Small
- Status: untested

### 37. Save settings on their own thread

Each save locks, reads, patches and rewrites the whole file on the shared background thread.

- Where: [`ConfigData:131`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/config/ConfigData.java#L131)
- Risk: Medium. Saves must keep their order and finish before exit.
- Effort: Small
- Status: untested

### 38. Handle object spawns once for all plugins

14 core plugins look at every object that spawns, usually to compare its id with a short list. An index by id would skip most calls. Dispatch itself is cheap, so the gain depends on the handlers.

- Where: `GameEventManager`, core plugins
- Risk: Medium. Hub plugins must see the same events.
- Effort: Large
- Status: untested

### 39. Resolve roof overrides by chunk

It can convert up to about 135,000 tiles to world points one by one, although a chunk of 8 by 8 tiles shares one mapping.

- Where: [`RoofRemovalPlugin:249`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/roofremoval/RoofRemovalPlugin.java#L249)
- Risk: Low
- Effort: Small
- Status: untested

### 40. Index plugin conflicts by name

Every plugin is compared with every other through annotations when it starts. One pass took 24 ms for 250 plugins and 19 ms for 130 on a cold JVM. The plugin list build does another pass.

- Where: [`PluginManager:646`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/PluginManager.java#L646)
- Risk: Low
- Effort: Small
- Status: untested

### 41. Read settings without copying

4.3x in the lab at 165 settings on Java 11. On Java 17, reading 256 settings went from 73.8 to 3.8 µs.

- Where: [`ConfigManager`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/config/ConfigManager.java)
- Risk: Low
- Effort: Done
- Status: merged [#4](https://github.com/alessandrorodi/runelite-perf/pull/4)

### 42. Reuse colours and label positions of ground markers

Each tile creates a colour and measures its label in every frame.

- Where: [`GroundMarkerOverlay:123`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/groundmarkers/GroundMarkerOverlay.java#L123)
- Risk: None
- Effort: Small
- Status: untested

### 43. Share a class archive between launches

On Java 17 it took 298 ms (273 to 306) off creating the core plugins and 157 ms (126 to 192) off starting them, see [the startup write-up](experiments/startup.md). It needs a launcher flag this repository doesn't control and a 49 MB archive, and it doesn't cover hub plugins.

- Where: Launcher flags
- Risk: The archive must match the exact jars.
- Effort: Not planned
- Status: rejected

### 44. Draw near zones first

Saves shading of hidden pixels, but pixels change where two surfaces have the same depth. The game may already sort zones.

- Where: [`GpuPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java)
- Risk: Visible differences
- Effort: Not planned
- Status: deferred

### 45. Batch zone draws with indirect draws

Drawing 1.3 to 4.2 million faces takes only 0.15 to 0.34 ms of a frame, so there is little to win.

- Where: `plugins/gpu`
- Effort: Not planned
- Status: rejected

### 46. Upload only changed parts of the interface

Finding the changes costs as much as copying everything, and the game gives no signal of what changed.

- Where: [`GpuPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java)
- Effort: Not planned
- Status: rejected

### 47. Rewrite event dispatch

Registration would drop from 90 to 57 ms, but dispatch is too small a part of a frame to matter.

- Where: [`EventBus`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/eventbus/EventBus.java)
- Risk: Plugin compatibility
- Effort: Not planned
- Status: rejected, [#2](https://github.com/alessandrorodi/runelite-perf/pull/2) not merged

### 48. Rewrite in Rust or native code

The game and all plugins are Java, so data would cross the border all the time.

- Where: Whole client
- Risk: Every plugin would break or need a bridge.
- Effort: Not planned
- Status: rejected, [#24](https://github.com/alessandrorodi/runelite-perf/pull/24)

### 49. Tune the garbage collector

In one set of real session logs the pauses are short already, and the flags live outside this repository.

- Where: Launcher flags
- Effort: Not planned
- Status: rejected

### 50. Cache overlay text as images

2.0 to 1.8 µs with a shadow and 5.0 to 2.4 µs with an outline, for more memory and invalidation.

- Where: [`TextComponent`](https://github.com/alessandrorodi/runelite-perf/blob/85fe527a3753b88e8d4d3bfc067faaa61f047a56/runelite-client/src/main/java/net/runelite/client/ui/overlay/components/TextComponent.java)
- Effort: Not planned
- Status: rejected
