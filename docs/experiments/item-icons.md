# Item icons for side panels

**Status:** accepted
**Baseline:** `main` at 79d3290 (the class is unchanged from upstream)
**Result files:** [item-icons-fixture.txt](../../benchmarks/results/item-icons-fixture.txt)

## Bottleneck

A panel asks `ItemManager` for item icons on the UI thread, and each icon is rendered from its 3D model on the client thread. All requests of one panel used to run in a single client tick. A skill calculator tab asks for up to about 190 icons, and the cache holds 128, so going back to a tab renders them again. The game can't draw a frame until all of them are done.

## Alternatives

- Render on another thread. Rejected: the game's renderer may only be used on the client thread.
- A bigger icon cache. It would only help the second time, and costs memory.
- One icon per tick. 190 icons would take almost 4 seconds.

## Chosen solution

Icons requested from other threads wait in a queue. Each client tick (20 ms) renders icons in the order they were requested until 3 ms have passed. The panel shows each icon as soon as it is ready, which it already did. Requests made on the client thread are still rendered at once, also if the same icon is waiting in the queue.

## Measurements

The real skill calculator panel on a stub client, with synthetic models drawn by the cache module's software renderer. Five fresh Java 17 JVMs per build in alternating order. Medians in ms, range in brackets:

| Tab | Longest tick before | Longest tick after | Last icon before | Last icon after |
|---|---|---|---|---|
| Smithing, 194 icons, first time | 78.5 (75.4 to 114.6) | 7.0 (6.3 to 10.1) | 95 | 256 |
| Construction, 182, first time | 33.0 (20.6 to 48.2) | 3.6 (3.5 to 7.1) | 49 | 105 |
| Cooking, 148, first time | 19.3 (12.9 to 24.7) | 7.9 (4.2 to 9.0) | 31 | 75 |
| Smithing, again | 25.1 (20.6 to 34.9) | 7.9 (4.1 to 11.1) | 40 | 97 |
| Construction, again | 20.4 (18.6 to 22.5) | 5.9 (3.5 to 13.4) | 33 | 84 |
| Cooking, again | 15.4 (14.0 to 17.9) | 4.0 (3.9 to 4.0) | 29 | 68 |

Where the cost moves: the work is spread over more ticks, so the last icon of a big tab arrives 40 to 160 ms later. The longest tick also contains the panel's other tasks and garbage collections, which is why it can exceed 3 ms.

## Correctness

- The same code renders each icon, in the same order. An icon that can't be rendered yet is retried each tick, as before, and nothing is rendered before the login screen.
- New tests in `ItemManagerTest`: order over several ticks, restarting after the queue is empty, immediate results on the client thread, waiting for the login screen, and an error in one icon not stopping the others.
- Different from before: a task that a plugin queues on the client thread right after requesting an icon from another thread can now run before the icon is ready. `AsyncBufferedImage.onLoaded` is the documented way to wait, and works as before.

## Limitations

- The game's renderer has a different speed than the fixture's, and reading models from the game cache is not included. If one icon takes longer than 3 ms, it still takes a whole tick to itself.
- Not run in a real client.
