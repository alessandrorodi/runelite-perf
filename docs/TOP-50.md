# Top 50 performance opportunities

Ranked by what a player would notice, not by the largest speedup. Frame time that repeats, freezes and launch time come first. Ideas without a gain come last, with the reason. State of `main` at `967c11b`, 27 December 2026. Code links are pinned to that commit.

A frame lasts 6.9 ms at 144 Hz. No entry is a claim about frames per second in the game, because no frame times from real play exist yet.

- **Measured** means a benchmark of the change exists. **Cost measured** means only today's cost was timed, so the gain is what could be removed. **Estimate** and **Guess** come from reading the code.
- Times are for Java 17, which the launcher installs, unless an entry says Java 11. All CPU times come from cloud machines with 4 cores.
- Costs of untested ideas come from [one-off timings](../benchmarks/results/2026-12-27-top-50-sizing.md), not from the lab. An idea needs a lab comparison before anyone quotes a speedup.
- Gains can't be added up. Several launch entries may be parts of the same time, and the ones that run while plugins start may explain some of the 3.9 s in the first untested idea.
- The order of ideas with unknown gains is a judgment and will change once they are measured.

## Best five untested ideas

1. [Time each plugin's start, then fix what it shows](#2-time-each-plugins-start-then-fix-what-it-shows): unknown, at most 3.9 s. Ceiling measured, gain unknown.
2. [Upload zones on more than one thread](#31-upload-zones-on-more-than-one-thread): perhaps 20 to 60 ms shorter scene loads. Guess.
3. [Match bank tags without parsing them again](#37-match-bank-tags-without-parsing-them-again): unknown, on each key press. Estimate from code.
4. [Resolve roof overrides by chunk](#38-resolve-roof-overrides-by-chunk): unknown, part of the scene load. Estimate from code.
5. [Reuse item bounds and overlay text between frames](#39-reuse-item-bounds-and-overlay-text-between-frames): unknown, probably under 0.2 ms per frame. Estimate from code.

## Ranking

| # | Opportunity | Gain | When | Basis | Status |
|--:|---|---|---|---|---|
| 1 | [Keep the interface buffer mapped](#1-keep-the-interface-buffer-mapped) | 1.68 ms per frame at 4K, 0.59 ms at 1080p | Every frame with the GPU plugin | Measured | merged [#23](https://github.com/alessandrorodi/runelite-perf/pull/23) |
| 2 | [Time each plugin's start, then fix what it shows](#2-time-each-plugins-start-then-fix-what-it-shows) | Unknown, at most 3.9 s | Every launch | Ceiling measured, gain unknown | untested |
| 3 | [Prepare model vertices with less work](#3-prepare-model-vertices-with-less-work) | 1.4 ms per frame for 200 models of 500 faces, 7.8 ms at 3,000 faces | Crowds, with the GPU plugin | Measured | merged [#3](https://github.com/alessandrorodi/runelite-perf/pull/3), [#25](https://github.com/alessandrorodi/runelite-perf/pull/25) |
| 4 | [Spread scene buffer creation over several frames](#4-spread-scene-buffer-creation-over-several-frames) | Unknown, a hitch when a region loads | Crossing a region border, teleporting, entering an instance | Estimate from code | in progress, benchmark in [#40](https://github.com/alessandrorodi/runelite-perf/pull/40) |
| 5 | [Seed HTTPS from the Windows random generator](#5-seed-https-from-the-windows-random-generator) | About 1.5 s | Launches on Windows where listing network adapters is slow | Cost measured, gain estimated | needs a decision |
| 6 | [Check hub jars in the background and load them from the checked bytes](#6-check-hub-jars-in-the-background-and-load-them-from-the-checked-bytes) | 0.08 to 0.2 s normally, 2.6 s when opening files is slow | Launches with many hub plugins, mostly where antivirus slows file opens | Measured, slow case simulated | merged [#29](https://github.com/alessandrorodi/runelite-perf/pull/29), [#33](https://github.com/alessandrorodi/runelite-perf/pull/33) |
| 7 | [Build the loot tracker panel when it is first opened](#7-build-the-loot-tracker-panel-when-it-is-first-opened) | 0.4 s less freeze of input and side panels, and 5 ms per kill | Logging in or switching profile with a long loot history | Measured | merged [#36](https://github.com/alessandrorodi/runelite-perf/pull/36), [#41](https://github.com/alessandrorodi/runelite-perf/pull/41) |
| 8 | [Give chat and hiscore lookups their own threads](#8-give-chat-and-hiscore-lookups-their-own-threads) | Up to 5 s less delay for other background work | Many slow lookups at once | Measured | merged [#5](https://github.com/alessandrorodi/runelite-perf/pull/5) |
| 9 | [Build sidebar panels when they are first opened](#9-build-sidebar-panels-when-they-are-first-opened) | 0.26 s at launch with 250 plugins, 0.15 s with 130, and a 0.07 s input pause every 10 minutes | Every launch, and whenever the world list refreshes | Measured | in progress [#54](https://github.com/alessandrorodi/runelite-perf/pull/54), [#50](https://github.com/alessandrorodi/runelite-perf/pull/50) |
| 10 | [Find the default profile without waiting for another client](#10-find-the-default-profile-without-waiting-for-another-client) | Up to as long as another client holds the lock, 0.3 s in the test | Logging in while a second client syncs its settings | Measured, lock time simulated | in progress [#49](https://github.com/alessandrorodi/runelite-perf/pull/49) |
| 11 | [Save screenshots on their own thread](#11-save-screenshots-on-their-own-thread) | 0.76 s less wait for other background work at 4K, 0.19 s at 1080p | Automatic screenshots on level-ups, pets and rewards | Measured | merged [#39](https://github.com/alessandrorodi/runelite-perf/pull/39) |
| 12 | [Draw item icons a few at a time](#12-draw-item-icons-a-few-at-a-time) | 72 ms shorter freeze for 194 icons | Opening a large skill calculator tab for the first time | Measured | merged [#48](https://github.com/alessandrorodi/runelite-perf/pull/48) |
| 13 | [Search items in short steps](#13-search-items-in-short-steps) | 42 ms shorter freeze on the worst key press of the first search, 5 to 12 ms later | Typing in the chatbox item search | Measured | merged [#47](https://github.com/alessandrorodi/runelite-perf/pull/47) |
| 14 | [Load hub plugin classes in the background](#14-load-hub-plugin-classes-in-the-background) | 0.48 s on 4 cores, 0.2 s on 2 | Launches with many hub plugins | Measured | merged [#31](https://github.com/alessandrorodi/runelite-perf/pull/31) |
| 15 | [Set up the HTTP client while the splash screen opens](#15-set-up-the-http-client-while-the-splash-screen-opens) | Splash 0.26 s sooner, up to 1.8 s with slow seeding. Total 0.1 to 0.2 s | Every launch | Measured | merged [#30](https://github.com/alessandrorodi/runelite-perf/pull/30) |
| 16 | [Load core plugin classes in the background](#16-load-core-plugin-classes-in-the-background) | 0.25 to 0.3 s on 4 cores | Every launch | Measured | merged [#13](https://github.com/alessandrorodi/runelite-perf/pull/13) |
| 17 | [Request the hub manifest early](#17-request-the-hub-manifest-early) | 0.09 s with a fast server, 0.5 s with a slow one | Every launch with hub plugins | Measured, network simulated | merged [#9](https://github.com/alessandrorodi/runelite-perf/pull/9) |
| 18 | [Download changed hub jars in parallel](#18-download-changed-hub-jars-in-parallel) | 1.0 s for 20 updated plugins, 0.3 s for 5 | Launches after hub plugins were updated, or a first launch | Measured, network simulated | in progress [#58](https://github.com/alessandrorodi/runelite-perf/pull/58) |
| 19 | [Read screenshots back without waiting for the GPU](#19-read-screenshots-back-without-waiting-for-the-gpu) | At least 7.8 ms once per screenshot at 4K, 1.8 ms at 1080p | Automatic screenshots on level-ups, pets and rewards | Cost measured in part, no GPU result yet | in progress [#45](https://github.com/alessandrorodi/runelite-perf/pull/45) |
| 20 | [Upload actors on worker threads](#20-upload-actors-on-worker-threads) | 1.8 ms per frame at 150,000 actor faces, 8.8 ms at 450,000 | Very large crowds, on a CPU with spare cores | Measured | merged [#6](https://github.com/alessandrorodi/runelite-perf/pull/6) |
| 21 | [Compute clickbox outlines faster](#21-compute-clickbox-outlines-faster) | 2.2 ms per frame for 10 objects of 1,000 faces | Object highlights, agility courses | Measured | merged [#10](https://github.com/alessandrorodi/runelite-perf/pull/10) |
| 22 | [Reuse tile outlines while the camera is still](#22-reuse-tile-outlines-while-the-camera-is-still) | 1.2 ms per frame for 40 tiles | Marked tiles, only while the camera is still | Measured | merged [#11](https://github.com/alessandrorodi/runelite-perf/pull/11) |
| 23 | [Draw highlight shapes without Java2D](#23-draw-highlight-shapes-without-java2d) | 0.8 ms per frame for 50 moving tiles, 1.4 ms for 50 hulls that hold a pose for 5 frames | Tile markers and NPC highlights while moving | Measured | merged [#28](https://github.com/alessandrorodi/runelite-perf/pull/28) |
| 24 | [Compute convex hulls by columns](#24-compute-convex-hulls-by-columns) | 0.7 ms per frame for 50 NPCs of 1,000 faces | NPC and object hull highlights | Measured | merged [#17](https://github.com/alessandrorodi/runelite-perf/pull/17) |
| 25 | [Find model outline pixels 32 at a time](#25-find-model-outline-pixels-32-at-a-time) | 0.65 ms per frame for 50 NPCs | NPC, object or player outlines | Measured | merged [#26](https://github.com/alessandrorodi/runelite-perf/pull/26) |
| 26 | [Match highlight names faster](#26-match-highlight-names-faster) | 2.2 ms for 50 patterns against 100 names | When names are matched again, such as after a settings change | Measured | merged [#12](https://github.com/alessandrorodi/runelite-perf/pull/12) |
| 27 | [Limit how long launch waits for remote profiles](#27-limit-how-long-launch-waits-for-remote-profiles) | Unknown, up to the network timeout | Launches of signed-in users with a slow connection | Estimate from code | needs a decision |
| 28 | [Sort each overlay layer once](#28-sort-each-overlay-layer-once) | 0.12 s with 300 overlays | Launches with many overlay plugins | Measured | merged [#32](https://github.com/alessandrorodi/runelite-perf/pull/32) |
| 29 | [Update only the switches of the plugin list](#29-update-only-the-switches-of-the-plugin-list) | 0.08 s at launch with 250 plugins, 5 ms for each toggle | Every launch with many plugins, and each toggle while the list is open | Measured | merged [#38](https://github.com/alessandrorodi/runelite-perf/pull/38) |
| 30 | [Remove double work from inventory tag fills](#30-remove-double-work-from-inventory-tag-fills) | Up to 0.5 ms per frame | Over 32 differently tagged item stacks visible, with fill turned on | Cost measured, case constructed | merged [#51](https://github.com/alessandrorodi/runelite-perf/pull/51) |
| 31 | [Upload zones on more than one thread](#31-upload-zones-on-more-than-one-thread) | Perhaps 20 to 60 ms shorter scene loads | Region loads | Guess | untested |
| 32 | [Draw the last clickbox plugins through the shared rasterizer](#32-draw-the-last-clickbox-plugins-through-the-shared-rasterizer) | 0.34 ms per frame for 10 large clickboxes with a still camera, 0.05 ms with a moving one | Agility courses, Pyramid Plunder, Blast Furnace, the Abyss | Measured | merged [#63](https://github.com/alessandrorodi/runelite-perf/pull/63) |
| 33 | [Skip hidden points on the world map](#33-skip-hidden-points-on-the-world-map) | 0.14 ms per frame | World map open | Measured | merged [#52](https://github.com/alessandrorodi/runelite-perf/pull/52) |
| 34 | [Blend changing shapes without storing them first](#34-blend-changing-shapes-without-storing-them-first) | 0.2 ms per frame for 50 moving tiles or hulls | Tile markers and NPC highlights while moving | Measured | merged [#56](https://github.com/alessandrorodi/runelite-perf/pull/56) |
| 35 | [Cache the drawing of XP globes](#35-cache-the-drawing-of-xp-globes) | 0.17 ms per frame for 4 globes | XP globes shown while training | Measured | merged [#60](https://github.com/alessandrorodi/runelite-perf/pull/60) |
| 36 | [Draw panel backgrounds faster](#36-draw-panel-backgrounds-faster) | 0.16 ms per frame for 4 panels with the GPU plugin | Info panels, tooltips, infoboxes | Measured | merged [#7](https://github.com/alessandrorodi/runelite-perf/pull/7) |
| 37 | [Match bank tags without parsing them again](#37-match-bank-tags-without-parsing-them-again) | Unknown, on each key press | Searching a large bank with bank tags | Estimate from code | untested |
| 38 | [Resolve roof overrides by chunk](#38-resolve-roof-overrides-by-chunk) | Unknown, part of the scene load | Loading regions that have roof overrides | Estimate from code | untested |
| 39 | [Reuse item bounds and overlay text between frames](#39-reuse-item-bounds-and-overlay-text-between-frames) | Unknown, probably under 0.2 ms per frame | Bank open with several item overlays, large loot piles, dozens of labelled tiles | Estimate from code | untested |
| 40 | [Save settings on their own thread](#40-save-settings-on-their-own-thread) | Unknown delay of other background work | Settings changes on a slow disk or with a large profile | Estimate from code | untested |
| 41 | [Read settings without copying](#41-read-settings-without-copying) | About 0.013 ms per frame at 165 settings | Every frame with many plugins | Measured on Java 11 | merged [#4](https://github.com/alessandrorodi/runelite-perf/pull/4) |
| 42 | [Handle object spawns once for all plugins](#42-handle-object-spawns-once-for-all-plugins) | About 9 ms on the first region load, uncertain, and 1.5 to 3 ms on later ones | Region loads | Measured | rejected [#59](https://github.com/alessandrorodi/runelite-perf/pull/59) |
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

- Where: [`GpuPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java)
- Risk: The plugin wiring has not run in a real client yet. Other drivers are unmeasured.
- Effort: Done
- Status: merged [#23](https://github.com/alessandrorodi/runelite-perf/pull/23)

### 2. Time each plugin's start, then fix what it shows

In one recorded launch of a development build, starting plugins took 5 to 6 s, and 3.9 s of that matched no known cost. It has not been reproduced in the cloud. A release build may not have it. The first step is a log line with the slowest plugins, because nothing records this today. One known part is small: comparing every plugin with every other for conflicts takes about 0.02 s in all.

- Where: [`PluginManager:218`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/PluginManager.java#L218)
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

One client thread task creates and maps up to two buffers for each of 529 zones, and `swapScene` later unmaps all of them in one frame. Both block drawing. Zones that carry over are reused, so a region border costs less than a teleport. The loader thread already waits for the first task, so it can be split into batches. The unmaps can start once each zone is filled. A benchmark of the longest frame, with four alternatives, is ready but has not run on a real GPU.

- Where: [`GpuPlugin:1889`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L1889), [`GpuPlugin:2084`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L2084)
- Risk: Medium. The scene swap must stay atomic, and drivers differ. Needs a real GPU to measure.
- Effort: Medium
- Status: in progress, benchmark in [#40](https://github.com/alessandrorodi/runelite-perf/pull/40)

### 5. Seed HTTPS from the Windows random generator

The recorded launch spent about 1.5 s seeding `SecureRandom`, because the JDK lists network adapters. [#30](https://github.com/alessandrorodi/runelite-perf/pull/30) already hides it behind the splash screen, but the first download still waits for it.

- Where: HTTP client setup in `RuneLite.java`
- Risk: It changes the source of randomness for HTTPS, so it is a security decision and not only a speed one.
- Effort: Small
- Status: needs a decision

### 6. Check hub jars in the background and load them from the checked bytes

At normal speed the author measured 75 ms, and the review 222 ms (123 to 379) for the second change on 4 cores with the launcher's heap size, with nothing conclusive on 2. The 2.6 s needs a simulated 10 ms for each jar open, with 120 plugins. With [#33](https://github.com/alessandrorodi/runelite-perf/pull/33), hub plugins load from the bytes that were verified.

- Where: [`ExternalPluginManager:372`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java#L372)
- Risk: 32 MB of heap for 120 plugins.
- Effort: Done
- Status: merged [#29](https://github.com/alessandrorodi/runelite-perf/pull/29), [#33](https://github.com/alessandrorodi/runelite-perf/pull/33)

### 7. Build the loot tracker panel when it is first opened

Loading 100 saved sources with 10 items each went from 413 to 0.8 ms while the panel is closed, and one more kill from 5.4 to 0.4 ms. The closed panel no longer keeps 10 MB. The work moves to the first opening, where [#41](https://github.com/alessandrorodi/runelite-perf/pull/41) splits it into short steps: input waits at most 30 instead of 232 ms, and the last box shows after about half a second. Fixture with a mocked game client on Java 17.

- Where: [`LootTrackerPanel`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/loottracker/LootTrackerPanel.java), [`LootTrackerBox`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/loottracker/LootTrackerBox.java)
- Risk: Low. A test compares the panel with one that is always open.
- Effort: Done
- Status: merged [#36](https://github.com/alessandrorodi/runelite-perf/pull/36), [#41](https://github.com/alessandrorodi/runelite-perf/pull/41)

### 8. Give chat and hiscore lookups their own threads

Ten queued lookups delayed unrelated background work by 5.0 s, now by under 1 ms, with simulated slow servers.

- Where: Chat command and hiscore lookups
- Risk: Low
- Effort: Done
- Status: merged [#5](https://github.com/alessandrorodi/runelite-perf/pull/5)

### 9. Build sidebar panels when they are first opened

Starting 250 plugins took 848 ms and now 590 ms, a paired saving of 259 ms (248 to 297), when the plugin list, skill calculator and time tracking panels wait until they are opened. A refresh of the closed World Hopper panel goes from 39 to 60 ms down to 0.3 to 1.1 ms, and its first fill from 72 to 2.7 ms. Both were measured in fixtures on Java 17 with a mocked game client.

- Where: [`ConfigPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/config/ConfigPlugin.java), [`TimeTrackingPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/timetracking/TimeTrackingPlugin.java), [`WorldSwitcherPanel`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/worldhopper/WorldSwitcherPanel.java)
- Risk: Low to medium. The first opening of each panel gets slower, for the plugin list from 71 to 159 ms.
- Effort: Done, not merged
- Status: in progress [#54](https://github.com/alessandrorodi/runelite-perf/pull/54), [#50](https://github.com/alessandrorodi/runelite-perf/pull/50)

### 10. Find the default profile without waiting for another client

The client thread needs the lock on `profiles.json` at login. With the lock held for 300 ms elsewhere, it waited 302 ms, and now under 0.2 ms.

- Where: [`ConfigManager`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/config/ConfigManager.java)
- Risk: Medium, it touches saved settings.
- Effort: Done, not merged
- Status: in progress [#49](https://github.com/alessandrorodi/runelite-perf/pull/49)

### 11. Save screenshots on their own thread

Another background task waited 761 ms behind a 4K screenshot and 191 ms at 1080p, now 0.2 ms, on Java 17 in a fixture. The image is still read on the client thread.

- Where: [`ImageCapture`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/util/ImageCapture.java)
- Risk: Low. Closing the client waits for screenshots that are still being saved.
- Effort: Done
- Status: merged [#39](https://github.com/alessandrorodi/runelite-perf/pull/39)

### 12. Draw item icons a few at a time

The longest client tick went from 78.5 to 7.0 ms the first time and from 25 to 8 ms later, on Java 17 with synthetic models and a software renderer. The last icon shows 40 to 160 ms later.

- Where: [`ItemManager`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/game/ItemManager.java)
- Risk: Low. One ordering detail for plugins that request icons off the client thread changes.
- Effort: Done
- Status: merged [#48](https://github.com/alessandrorodi/runelite-perf/pull/48)

### 13. Search items in short steps

The longest client tick for a key press went from 46.0 to 4.4 ms in the first search, from 17.2 to 12.1 ms in the second and from 16.2 to 4.1 ms in the fourth, with 30,000 synthetic items on Java 17. How fast the real client reads item definitions is unmeasured.

- Where: `ChatboxItemSearch`
- Risk: Low. Opening the search takes 10 ms longer the first time.
- Effort: Done
- Status: merged [#47](https://github.com/alessandrorodi/runelite-perf/pull/47)

### 14. Load hub plugin classes in the background

Measured in the startup fixture with 120 synthetic plugins on Java 17. On 2 cores the author measured 0.18 s and the review 0.25 s.

- Where: [`ExternalPluginManager`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java)
- Risk: Class loading order. Classes are never initialized early.
- Effort: Done
- Status: merged [#31](https://github.com/alessandrorodi/runelite-perf/pull/31)

### 15. Set up the HTTP client while the splash screen opens

568 to 301 ms until the splash shows, and 2,076 to 288 ms with 1.5 s of simulated slow seeding.

- Where: `RuneLite.java`
- Risk: Low
- Effort: Done
- Status: merged [#30](https://github.com/alessandrorodi/runelite-perf/pull/30)

### 16. Load core plugin classes in the background

The author measured 222 ms without waiting for the client config, the reviewer 254 ms. No gain was shown on 2 cores.

- Where: [`PluginManager:258`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/PluginManager.java#L258)
- Risk: Low
- Effort: Done
- Status: merged [#13](https://github.com/alessandrorodi/runelite-perf/pull/13)

### 17. Request the hub manifest early

93 ms saved at a 50 ms server delay and 508 ms at 500 ms.

- Where: [`ExternalPluginManager`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java)
- Risk: Low
- Effort: Done
- Status: merged [#9](https://github.com/alessandrorodi/runelite-perf/pull/9)

### 18. Download changed hub jars in parallel

With a server that takes 50 ms for each request, loading and starting 120 hub plugins went from 3,837 to 2,798 ms with 20 updates and from 3,040 to 2,714 ms with 5, on Java 17. Up to four downloads run at once, while core plugins load. Without updates there is no measurable change. Bandwidth was not limited, so a slow connection gains less.

- Where: [`ExternalPluginManager:423`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/externalplugins/ExternalPluginManager.java#L423)
- Risk: Low. All signature and hash checks stay.
- Effort: Done, not merged
- Status: in progress [#58](https://github.com/alessandrorodi/runelite-perf/pull/58)

### 19. Read screenshots back without waiting for the GPU

Allocating and flipping the image on the client thread took 7.8 ms at 4K. That leaves out `glReadPixels`, which also waits for the GPU. The change copies the frame into a buffer on the GPU and creates the image on the screenshot thread. It waits for a run on a real GPU.

- Where: [`GpuPlugin:1625`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L1625)
- Risk: Low to medium. The image must still show the frame that triggered it.
- Effort: Medium
- Status: in progress [#45](https://github.com/alessandrorodi/runelite-perf/pull/45)

### 20. Upload actors on worker threads

The review measured 3.27 to 1.51 ms at 150,000 faces with 3 workers on Java 17. At the extreme of 450,000 faces it was 13.1 to 4.3 ms. There is no gain below about 100,000 faces, and nobody has counted the faces of a real crowd.

- Where: [`GpuPlugin:883`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L883)
- Risk: Threading. About 20% more CPU time. Shutdown and settings paths have not run in a real client.
- Effort: Done
- Status: merged [#6](https://github.com/alessandrorodi/runelite-perf/pull/6)

### 21. Compute clickbox outlines faster

2,794 to 619 µs on Java 17, 522 to 171 µs at 200 faces.

- Where: `Perspective.getClickbox` in `runelite-api`
- Risk: Low
- Effort: Done
- Status: merged [#10](https://github.com/alessandrorodi/runelite-perf/pull/10)

### 22. Reuse tile outlines while the camera is still

1,518 to 279 µs on Java 17. The gain with a moving camera came later, from [#28](https://github.com/alessandrorodi/runelite-perf/pull/28).

- Where: [`OverlayUtil`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/OverlayUtil.java)
- Risk: Low
- Effort: Done
- Status: merged [#11](https://github.com/alessandrorodi/runelite-perf/pull/11)

### 23. Draw highlight shapes without Java2D

2,660 to 1,816 µs and 3,145 to 1,794 µs on Java 17. Shapes that change every frame, apart from tiles, show no clear gain. How long an NPC pose lasts in play is unmeasured.

- Where: [`OverlayUtil`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/OverlayUtil.java)
- Risk: Low on Java 17. Unusual clipped shapes can differ on Java 21.
- Effort: Done
- Status: merged [#28](https://github.com/alessandrorodi/runelite-perf/pull/28)

### 24. Compute convex hulls by columns

962 to 269 µs on Java 17.

- Where: `Jarvis.convexHull` in `runelite-api`
- Risk: Low
- Effort: Done
- Status: merged [#17](https://github.com/alessandrorodi/runelite-perf/pull/17)

### 25. Find model outline pixels 32 at a time

1,789 to 1,137 µs on Java 17, 1.3x to 1.9x over all cases. Marking the covered pixels is now the largest part, an estimated 11 of 16 µs per NPC, and nobody has tried to speed that up.

- Where: [`ModelOutlineRenderer`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/outline/ModelOutlineRenderer.java)
- Risk: Low, output compared pixel by pixel.
- Effort: Done
- Status: merged [#26](https://github.com/alessandrorodi/runelite-perf/pull/26)

### 26. Match highlight names faster

2,513 to 312 µs on Java 17. This is not a cost of every frame.

- Where: [`WildcardMatcher`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/util/WildcardMatcher.java)
- Risk: Low
- Effort: Done
- Status: merged [#12](https://github.com/alessandrorodi/runelite-perf/pull/12)

### 27. Limit how long launch waits for remote profiles

Remote profiles are listed and synced one after the other before the client starts.

- Where: [`ConfigManager:510`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/config/ConfigManager.java#L510)
- Risk: A shorter wait can start with older settings, or cause a conflict later.
- Effort: Medium
- Status: needs a decision

### 28. Sort each overlay layer once

Each added overlay sorted its layer several times.

- Where: [`OverlayManager`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/OverlayManager.java)
- Risk: Low
- Effort: Done
- Status: merged [#32](https://github.com/alessandrorodi/runelite-perf/pull/32)

### 29. Update only the switches of the plugin list

Starting 250 plugins went from 1,025 to 934 ms, a paired saving of 78 ms (41 to 118) on Java 17. With 130 plugins the 43 ms are inconclusive. The one-off timing had suggested 0.28 s for 250. The first update of an open list takes 1.3 instead of 24.5 ms.

- Where: [`PluginListPanel`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/config/PluginListPanel.java)
- Risk: Low
- Effort: Done
- Status: merged [#38](https://github.com/alessandrorodi/runelite-perf/pull/38)

### 30. Remove double work from inventory tag fills

The fill cache holds 32 images, but the inventory and worn items can show 39. Going through them in order can evict each image before it is used again. A miss costs 14.6 µs and a hit 1.9 µs. The change raises both caches of the overlay to 256.

- Where: [`InventoryTagsOverlay:67`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/inventorytags/InventoryTagsOverlay.java#L67)
- Risk: Up to 1.2 MB of memory
- Effort: Done
- Status: merged [#51](https://github.com/alessandrorodi/runelite-perf/pull/51)

### 31. Upload zones on more than one thread

Uploading costs about 41 ns per face on Java 11, so 1 to 2 million new faces would take 40 to 80 ms on one loader thread. The face count is a guess. Players see it only if the loader makes them wait.

- Where: [`SceneUploader`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/SceneUploader.java), [`GpuPlugin:1682`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java#L1682)
- Risk: Medium. The uploader keeps state between zones.
- Effort: Medium
- Status: untested

### 32. Draw the last clickbox plugins through the shared rasterizer

These called `draw` and `fill` themselves, so they missed [#11](https://github.com/alessandrorodi/runelite-perf/pull/11), [#28](https://github.com/alessandrorodi/runelite-perf/pull/28) and [#56](https://github.com/alessandrorodi/runelite-perf/pull/56). They now call `OverlayUtil`.

10 clickboxes of models with 1,000 faces, median of 8 rounds in each of 3 JVMs, Java 17. The pixels were the same.

| Clickboxes | Java2D | Shared rasterizer | Speedup |
|---|--:|--:|--:|
| Change every frame | 596 to 607 µs | 549 to 561 µs | 1.08x to 1.10x |
| Hold for 5 frames | 595 to 603 µs | 261 to 264 µs | 2.26x to 2.30x |

- Where: [`AgilityOverlay:153`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/agility/AgilityOverlay.java#L153), [`PyramidPlunderOverlay:160`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/pyramidplunder/PyramidPlunderOverlay.java#L160), [`BlastFurnaceClickBoxOverlay:113`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/blastfurnace/BlastFurnaceClickBoxOverlay.java#L113), [`HerbiboarOverlay:122`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/herbiboars/HerbiboarOverlay.java#L122), [`WoodcuttingSceneOverlay:113`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/woodcutting/WoodcuttingSceneOverlay.java#L113), [`AbyssOverlay:101`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/runecraft/AbyssOverlay.java#L101)
- Risk: Low
- Effort: Done
- Status: merged [#63](https://github.com/alessandrorodi/runelite-perf/pull/63)

### 33. Skip hidden points on the world map

310 to 173 µs in the lab with 1,600 synthetic points on Java 17, 1.6x to 2.0x. Icons that are off screen or empty are skipped.

- Where: [`WorldMapOverlay`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/worldmap/WorldMapOverlay.java)
- Risk: Low, output compared pixel by pixel.
- Effort: Done
- Status: merged [#52](https://github.com/alessandrorodi/runelite-perf/pull/52)

### 34. Blend changing shapes without storing them first

1,589 to 1,370 µs for tiles and 2,952 to 2,703 µs for hulls on Java 17, against `main` with [#28](https://github.com/alessandrorodi/runelite-perf/pull/28). Clickboxes show no clear difference. Computing the outline of a moving hull without the general stroker is still untried.

- Where: [`ShapeRasterizer`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/ShapeRasterizer.java)
- Risk: Low. Also fixes a case on Java 21.
- Effort: Done
- Status: merged [#56](https://github.com/alessandrorodi/runelite-perf/pull/56)

### 35. Cache the drawing of XP globes

219 to 44 µs for 4 globes on Java 17, with an XP drop every 128 frames. In the worst case, a drop in every second frame, it is still 2.1x to 2.5x faster. Regeneration arcs and timer pies cost 7 µs each in a one-off timing and are not worth it.

- Where: [`XpGlobesOverlay`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/xpglobes/XpGlobesOverlay.java)
- Risk: Low, output compared pixel by pixel. Uses a little more memory per frame.
- Effort: Done
- Status: merged [#60](https://github.com/alessandrorodi/runelite-perf/pull/60)

### 36. Draw panel backgrounds faster

342 to 187 µs on Java 17, and 294 to 223 µs without the GPU plugin.

- Where: [`BackgroundComponent`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/components/BackgroundComponent.java)
- Risk: Low
- Effort: Done
- Status: merged [#7](https://github.com/alessandrorodi/runelite-perf/pull/7)

### 37. Match bank tags without parsing them again

Each bank item reads two settings, splits a comma-separated list and standardizes the search text again for each tag. Bank value search also runs a regular expression for every item, although the text is the same.

- Where: [`TagManager:116`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/banktags/TagManager.java#L116)
- Risk: Low. The cache must follow tag edits.
- Effort: Small
- Status: untested

### 38. Resolve roof overrides by chunk

It can convert up to about 135,000 tiles to world points one by one, although a chunk of 8 by 8 tiles shares one mapping.

- Where: [`RoofRemovalPlugin:249`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/roofremoval/RoofRemovalPlugin.java#L249)
- Risk: Low
- Effort: Small
- Status: untested

### 39. Reuse item bounds and overlay text between frames

Each item overlay asks each item for its parent, bounds and clip, although the result is the same for all of them. Ground items build new text for names, prices and timers in every frame, and ground markers measure their label again.

- Where: [`WidgetItemOverlay:58`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/WidgetItemOverlay.java#L58), [`GroundItemsOverlay:226`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/grounditems/GroundItemsOverlay.java#L226), [`GroundMarkerOverlay:123`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/groundmarkers/GroundMarkerOverlay.java#L123)
- Risk: Low
- Effort: Small
- Status: untested

### 40. Save settings on their own thread

Each save locks, reads, patches and rewrites the whole file on the shared background thread.

- Where: [`ConfigData:131`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/config/ConfigData.java#L131)
- Risk: Medium. Saves must keep their order and finish before exit.
- Effort: Small
- Status: untested

### 41. Read settings without copying

4.3x in the lab at 165 settings on Java 11. On Java 17, reading 256 settings went from 73.8 to 3.8 µs.

- Where: [`ConfigManager`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/config/ConfigManager.java)
- Risk: Low
- Effort: Done
- Status: merged [#4](https://github.com/alessandrorodi/runelite-perf/pull/4)

### 42. Handle object spawns once for all plugins

With 15,000 synthetic objects on Java 17, all core plugins together took 31.6 ms on the first region load, 10.7 ms on the second and 4.2 ms on the twelfth. The best simple fix saves 9 ms on the first load, but that is uncertain: five pairs of runs range from 14.6 ms faster to 3.6 ms slower. It saves 1.5 to 3 ms later, and an index for all plugins could save at most the rest. That is little next to the load itself.

- Where: Core plugins
- Effort: Not planned
- Status: rejected [#59](https://github.com/alessandrorodi/runelite-perf/pull/59)

### 43. Share a class archive between launches

On Java 17 it took 298 ms (273 to 306) off creating the core plugins and 157 ms (126 to 192) off starting them, see [the startup write-up](experiments/startup.md). It needs a launcher flag this repository doesn't control and a 49 MB archive, and it doesn't cover hub plugins.

- Where: Launcher flags
- Risk: The archive must match the exact jars.
- Effort: Not planned
- Status: rejected

### 44. Draw near zones first

Saves shading of hidden pixels, but pixels change where two surfaces have the same depth. The game may already sort zones.

- Where: [`GpuPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java)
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

- Where: [`GpuPlugin`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/plugins/gpu/GpuPlugin.java)
- Effort: Not planned
- Status: rejected

### 47. Rewrite event dispatch

Registration would drop from 90 to 57 ms, but dispatch is too small a part of a frame to matter.

- Where: [`EventBus`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/eventbus/EventBus.java)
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

- Where: [`TextComponent`](https://github.com/alessandrorodi/runelite-perf/blob/967c11bf002788d2c307d4f640b2225449e2f8e3/runelite-client/src/main/java/net/runelite/client/ui/overlay/components/TextComponent.java)
- Effort: Not planned
- Status: rejected
