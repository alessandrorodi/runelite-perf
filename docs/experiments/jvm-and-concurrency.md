# JVM memory and concurrency: what was changed and what was rejected

**Baseline:** upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`

All runs used OpenJDK 11 on one 4-core cloud VM. These are synthetic, offline measurements and do not establish in-game FPS. Frame shares use a 6.9 ms frame, which is 144 Hz.

## Changed

| Change | Lab result | When it matters |
|---|---|---|
| Clickbox outlines without walking every edge, [#10](https://github.com/alessandrorodi/runelite-perf/pull/10) | 10 clickboxes of 1,000 faces: 3.51 to 0.75 ms, 4.7x (95% interval 4.0 to 5.5) | Every frame, while an overlay draws clickboxes |
| Wildcard names without compiling a regex, [#12](https://github.com/alessandrorodi/runelite-perf/pull/12) | 100 names against 50 patterns: 3.25 to 0.38 ms, 8.6x (8.0 to 9.2) | When NPCs spawn |
| One cache per config interface, [#4](https://github.com/alessandrorodi/runelite-perf/pull/4) | 165 settings, about what the default plugins read: 16.8 to 3.9 µs, 4.3x (3.3 to 5.7) | Every frame, but only 0.2% of one. It reaches 35x at 512 settings, where upstream's 256-entry cache thrashes, and how many settings a heavily configured client reads is unknown |
| Chat and hiscore lookups on their own thread, [#5](https://github.com/alessandrorodi/runelite-perf/pull/5) | Not a lab result. In a test with simulated 500 ms responses, 10 queued lookups delayed other background work by 5.0 s, and by under 1 ms after the change | When chat commands are used. No effect on FPS |

Clickboxes ranked third on paper, behind work that turned out to be worth less. Wildcard matching was not on the list at all, and only appeared when every lab workload was run once and compared. Measuring everything cheaply first would have found both sooner.

## Rejected

| Idea | Result | Why |
|---|---|---|
| Remove the global lock in `QuantityFormatter` | 106 ± 17 ns per call with the lock, 113 ± 23 ns without | Within noise. The lab's 100 mixed values take 44 µs, 0.6% of a frame |
| Remove the two nested locks in `Zone.addTempAlphaModel` | 15.2 ± 1.1 ns with them, 13.9 ± 2.3 ns without. 364 ns with three threads doing nothing but adding to one zone | 1,000 models would cost at most 0.4 ms of thread time in that worst case. Real threads upload vertices between adds, so they collide far less |
| Raise the config cache limit to 8,192 | Fixes the thrashing above 256 settings, but reads and invalidation stay slow | #4 is faster in both cases |
| Swap the whole config cache on every change | Slightly faster reads than #4, but 2 to 4 times slower after a change | It also keeps unloaded plugins reachable |
| Move item prices, NPC data and the world list to the second thread | Not measured | Other work depends on their order on the original thread |
| Tune the garbage collector | Not measured | The launcher sets JVM flags outside this repository |

The two lock measurements come from a standalone replica of the code, not from the lab. The config cache alternatives were measured before the lab had a config workload.

## Left to other work

- Creating and uploading scene buffers over several frames or threads needs real GPU hardware to measure.
- Projection helpers allocate a `Point` per call. Caching tile outlines avoids most of those calls.
