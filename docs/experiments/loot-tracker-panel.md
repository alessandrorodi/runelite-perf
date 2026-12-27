# Loot tracker: build the panel when it is opened

**Status:** in review
**Baseline:** `main` at `78f816f`, where these classes are the same as upstream
**Result files:** [raw fixture samples](../../benchmarks/results/loot-tracker-panel-fixture.txt)

## Bottleneck

After login the loot tracker loads the saved loot and builds its whole side panel on the Swing thread, even if the panel is never opened. Every item gets a panel, a label and a popup menu. Mouse and keyboard events go through the same thread, so input waits until the panel is done. The same happens on every profile switch, change of the ignored items, and first kill of a source with saved loot that is not in the panel yet.

## Chosen solution

- While the panel is closed, the loot is recorded as before but nothing is drawn. The panel is built from those records when it is opened, before it is painted.
- The popup menu of an item is created when it is first needed.

Once the panel was opened, it keeps updating after each kill while it is closed, so boxes that were collapsed stay collapsed. Without grouping it also still rebuilds while closed: records are dropped after 1,024 kills but their boxes stay, so a later rebuild could show fewer.

## Measurements

Java 17, medians of 7 fresh JVMs per version, 100 sources with 10 items each. The game client is mocked, and layout, painting and loading item images are not included.

| Operation | Before | After |
|---|--:|--:|
| Load the saved loot, panel closed | 413 ms | 0.8 ms |
| One more kill, panel closed | 5.4 ms | 0.4 ms |
| Change the ignored items, panel closed | 183 ms | 6.2 ms |
| Memory kept by the closed panel | 10.2 MB | 0.05 MB |
| Open the panel for the first time | 0.01 ms | 313 ms |
| Memory kept by the open panel | 10.2 MB | 8.0 MB |
| Rebuild the open panel, warmed up | 76 ms | 44 ms |

With 30 sources, loading takes 0.6 ms instead of 193 ms and the first opening takes 174 ms.

So the wait moves from login to the first opening of the panel, and is gone for sessions which never open it. It is somewhat shorter there because of the popup menus.

## Correctness

- A test applies the same random updates to a panel which is always open, and so updates immediately, and to one which is opened and closed. It covers kills, saved loot, ignored items and sources, price settings, profile switches, grouping, the details view and collapsed boxes. Order, texts, tooltips, colors, sizes and menus are equal whenever the second panel is open.
- Separate tests cover loot which is removed before the panel is opened, dropped kills without grouping, and the popup menu of an item.
- Five bugs planted one at a time were all caught.

## Limitations

- The first opening still takes a visible moment with a long loot history. Building only the boxes in view would fix that, but needs a different layout.
- Item images are requested when the panel opens, so they can appear slightly later than the panel.
- Measured in a fixture, not in a running client.
