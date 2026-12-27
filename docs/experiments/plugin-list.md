# Updating the plugin list

## Bottleneck

Whenever a plugin starts or stops, the plugin list in the configuration panel took out every row, searched and sorted them, added them back and laid them out. Startup does this once per plugin, before the window is even shown.

Which rows are shown and their order depend on the search text, the pins and the names, and not on which plugins are on. Only the switches have to change.

## Alternatives

| Option | Verdict |
|---|---|
| Hold updates back until startup ends | Not needed once an update is cheap, and it would add a second code path |
| Refresh only when the list is shown | Same startup gain, but a toggle in the open list stays slow |
| Change only the switch of the plugin in the event | A plugin which failed to start would keep its switch on, which the full refresh corrected |
| Update all switches, and leave the rows alone | Chosen |

Building the list only when it is first opened was not tried. It could save more at startup, but would move that time to the first click.

## Measurements

Java 17, a 768 MB heap, 4 cores, a virtual display, and 12 pairs of fresh JVMs in alternating order. The fixture starts the real core plugins against a mocked game client, plus synthetic plugins. The saving is the median of the pairs, with a 95% interval ([raw samples](../../benchmarks/results/startup-plugin-list-fixture.txt)). The lab doesn't cover this panel.

| Measured | Rows | Baseline | Candidate | Saving |
|---|--:|--:|--:|--:|
| Starting all plugins | 250 | 1025 ms | 934 ms | 78 ms (41 to 118) |
| Starting all plugins | 130 | 764 ms | 726 ms | 43 ms (-2 to 76), inconclusive |
| Update while the list is open, first | 250 | 24.5 ms | 1.3 ms | 23.4 ms (20.4 to 27.5) |
| Update while the list is open, median of 100 | 250 | 5.5 ms | 0.4 ms | 5.0 ms (4.8 to 5.4) |

The update rows don't include starting or stopping the plugin itself. In the fixture, 250 rows means 120 synthetic hub plugins, all of which start.

## Correctness

- The rows, their order and their switches were the same as after a full refresh in all 48 runs, and the same with and without the change.
- New tests cover pins, a search filter, and a switch which is wrong because its plugin failed to start.
- The search field still gets the focus after a change, as before.
