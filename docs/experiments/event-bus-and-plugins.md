# Event bus and plugin dispatch: what was not worth changing

**Status:** rejected
**Baseline:** upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [warm](../../benchmarks/results/event-bus-warm.json), [fresh JVM](../../benchmarks/results/event-bus-cold.json)

All runs used OpenJDK 11 on one 4-core cloud VM.

An idea had to be able to save about 1% of a 16.7 ms frame (167 µs) or of startup. Nothing measured here did. Only the numbers marked "Lab" come from `./lab compare`; the others come from separate JMH fixtures and are less certain. These are synthetic, offline measurements and say nothing direct about in-game FPS.

## Results

| Idea | Result | Decision |
|---|---|---|
| Sorted arrays in place of the event bus multimap | Lab: subscribing the core plugins in a fresh JVM takes 57 ms instead of 90 ms (1.58x, 95% interval 1.44 to 1.74), and 118 instead of 200 ms with 120 extra plugins (1.70x, 1.47 to 1.95). Toggling one of 120 plugins is 1.30x faster. Dispatch and warm registration are inconclusive | Not merged: 33 to 82 ms once per launch is too little for the added code. See draft [#2](https://github.com/alessandrorodi/runelite-perf/pull/2) |
| Cache the generated lambda factory per subscriber class | Re-registering drops from 212 to 24 µs on top of the arrays, but first registration does not improve (281 against 278 ms) | Rejected: it only helps repeated toggling |
| Rewrite the scheduler | A tick over 11 scheduled methods costs 0.33 µs and runs once per 600 ms | Rejected |
| Make throwing event handlers cheaper | 6 µs per exception on a shallow stack, 17 µs with 60 more frames, including the deduplicating logger. One throw every frame is about 0.1% of the frame | Rejected: fix the broken handler instead |
| Skip the player walk when minimap names are off | See below. At most 46 µs, or 0.27% of a frame | Below the bar, not implemented |

## Repeated player and NPC walks

Most core plugins do not walk all players or NPCs on every frame. They keep their own sets, updated by spawn and despawn events. The main exception is player indicators, whose name and minimap overlays each walk every player and work out a colour and rank for each one.

`PlayerIndicatorsMinimapOverlay` does this even when minimap names are off, which is the default, and then discards the result. Timing its real `render` method with simulated players, all of it wasted work:

| Players | No highlighted players | All clan members |
|---|---|---|
| 50 | 3.6 ± 0.2 µs | 12.5 ± 3.4 µs |
| 250 | 14.9 ± 6.2 µs | 45.7 ± 3.1 µs, 43 KB allocated |

Checking the setting before the walk would remove it. The simulated clan lookup is a hash map. The game client's own lookup could be slower, so the real cost may be higher. Revisit this if a profile of a crowded area shows it.

## Not measured

- **World map quest icons.** `WorldMapPlugin.onClientTick` rebuilds a map of every quest and rescans all loaded icons on each client tick, but only while the world map is open.
- **Ground item menu collapse.** `GroundItemsPlugin.onClientTick` compares menu entries pairwise, but only with that option on and many items on one tile.
- **Lambda generation at registration.** It is probably most of what remains of the registration time. Deferring it to the first event would move the stall into gameplay.

## Found along the way

`DeduplicationFilter` evicts its newest entry instead of its oldest once it holds eight stack traces. More than eight distinct repeating exceptions therefore keep writing full traces to the log. This is a log-size bug, not a performance one. The filter now remembers 64 stack traces and evicts the oldest.
