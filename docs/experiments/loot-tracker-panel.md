# Loot tracker: build the panel when it is opened

**Status:** in review
**Baseline:** `main` at `78f816f`, where these classes are the same as upstream
**Result files:** raw fixture samples for [loading and updating](../../benchmarks/results/loot-tracker-panel-fixture.txt) and [opening](../../benchmarks/results/loot-tracker-panel-open-fixture.txt)

## Bottleneck

After login the loot tracker loads the saved loot and builds its whole side panel on the Swing thread, even if the panel is never opened. Every item gets a panel, a label and a popup menu. Mouse and keyboard events go through the same thread, so input waits until the panel is done. The same happens on every profile switch, change of the ignored items, and first kill of a source with saved loot that is not in the panel yet.

## Chosen solution

- While the panel is closed, the loot is recorded as before but nothing is drawn. The panel is built from those records when it is opened, before it is painted.
- When it is opened, the totals are shown first. The boxes are then built from top to bottom in steps of about 6 ms, and other events are handled in between. A kill which arrives meanwhile puts its box at the top as usual. An action which needs all boxes, such as collapsing them all, builds the rest at once.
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

The table is for building all boxes at once. Building in steps, in a real window on a virtual display with layout and painting, medians and ranges of 7 fresh JVMs per version:

| First opening of the panel | At once | In steps |
|---|--:|--:|
| Longest time without handling input | 232 ms (220 to 249) | 30 ms (28 to 32) |
| Second longest | 72 ms (65 to 97) | 20 ms (19 to 22) |
| Total work until the last box is shown | 315 ms (292 to 346) | 458 ms (417 to 507) |

The 30 ms are for the very first box, mostly loading classes. It happens once per session.

With 30 sources, loading takes 0.6 ms instead of 193 ms and the first opening takes 174 ms.

So the work moves from login to the first opening of the panel, and is gone for sessions which never open it.

## Correctness

- A test applies the same random updates to a panel which is always open, and so updates immediately, and to one which is opened and closed. It covers kills, saved loot, ignored items and sources, price settings, profile switches, grouping, the details view and collapsed boxes. Order, texts, tooltips, colors, sizes and menus are equal whenever the second panel is open.
- While boxes are being built, the test also adds kills, collapses boxes, changes settings and opens other views, and the finished panel must be equal. The order of kills which arrive between steps is tested separately.
- Separate tests cover loot which is removed before the panel is opened, dropped kills without grouping, and the popup menu of an item.
- Five bugs planted one at a time were all caught.

## Limitations

- Boxes further down appear up to about half a second after the panel is opened, with a long loot history.
- If the panel is out of date and was scrolled down when it was closed, or doesn't group loot, it is still built at once. Building in steps would lose the scroll position.
- Item images are requested when the panel opens, so they can appear slightly later than the panel.
- Measured in a fixture, not in a running client.
