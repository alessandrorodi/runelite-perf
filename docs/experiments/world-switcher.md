# World switcher side panel

**Status:** accepted
**Baseline:** `main` at 79d3290 (the panel is unchanged from upstream)
**Result files:** [world-switcher-fixture.txt](../../benchmarks/results/world-switcher-fixture.txt)

## Bottleneck

The World Hopper plugin is on by default. Its side panel has one row with several labels, icons and listeners for each of about 300 worlds. The rows are built on the UI thread as soon as the world list arrives, and built again with every refresh, every 10 minutes, also if nobody ever opens the panel. Clicks and key presses wait during that time.

## Alternatives

- Reuse rows on a refresh. It helps only refreshes, and every field of a row would need an update path.
- Build rows in steps like the loot tracker. Possible on top of this change, to shorten the opening. Not done.

## Chosen solution

While the panel is closed, changes to it are collected and applied in order when it is opened. A new world list replaces everything collected before it, so the list stays short. The rows are sorted once at the end. Player counts from the game's own world list and the highlight of the current world used to change the panel from the client thread. They now go through the UI thread like all other changes.

## Measurements

The real panel in a real window with 300 synthetic worlds. Five fresh Java 17 JVMs per build in alternating order. Longest event on the UI thread, median and range, in ms. The first two values after the change come from three later runs of the final version, whose opening times were the same as in the table:

| | Before | After |
|---|---|---|
| World list arrives, panel closed | 71.9 (65.3 to 80.3) | 2.7 (2.7 to 2.8) |
| Refreshes, panel closed | 60, 43, 40, 39 | 0.3 to 1.1 |
| First opening | 42.0 (40.1 to 43.4) | 76.9 (70.9 to 80.2) |
| Opening after a refresh | 22.9 (22.2 to 27.3) | 58.2 (54.0 to 73.8) |
| Opening again | 10.5 (9.9 to 10.7) | 13.5 (12.7 to 14.2) |

Where the cost moves: to opening the panel. All events of the first opening together take 120 instead of 57 ms, and 79 instead of 34 ms after a refresh. "Opening again" does the same work in both builds. Its 3 ms difference is not explained.

## Correctness

- `WorldSwitcherPanelTest` applies the same changes to an open and a closed panel, including pings that are turned off and a current world that changes while the panel is closed. After opening, text, colours and order of all rows are the same.
- What the rows show (current world, favourites, stored pings, locations) is read when the change arrives, as before. Only building the rows waits.
- If the panel is open, nothing is deferred.

## Limitations

- The pause is on the UI thread. It delays input, not the drawing of frames.
- Not run in a real client.
