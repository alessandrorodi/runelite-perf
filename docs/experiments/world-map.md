# World map points

**Status:** in review
**Baseline:** `main` at `7529ad0f`, where the code changed here is the same as in upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [warm](../../benchmarks/results/world-map.md) ([JSON](../../benchmarks/results/world-map.json)), [fresh JVM](../../benchmarks/results/world-map-warmup.md) ([JSON](../../benchmarks/results/world-map-warmup.json))

## Bottleneck

With the default settings, the world map plugin adds about 1,600 points to the map, all over the game world. While the map is open, the overlay went through all of them in every frame. For each one it asked the client for the map, its zoom, its position and the bounds of its widget, and then drew the icon, on screen or not. In an earlier test at one zoom level, 77 points were visible.

Two other costs didn't depend on the number of points:

- The area not covered by the two widgets on top of the map was computed twice per frame, and applying such an area as a clip is slow.
- Most points exist only for their tooltip. Their icon has no visible pixel, but Java2D still drew it.

## Alternatives

| Approach | Result, one run of 2 JVMs, 1,600 points |
|---|---|
| Leave out icons outside of the map, keep the clip areas between frames | 1.37x |
| The same, and don't draw icons without a visible pixel | 1.73x, chosen |
| Keep a list of the visible points between frames | Not tried. The remaining loop is cheap, and points can change at any time |

## Chosen solution

The position and zoom of the map are read once per frame. Points whose icon is entirely outside of the map are skipped, unless they stick to its edge, like the arrow of a clue scroll. The clip areas are kept until a widget moves or is hidden. The pixels of an icon are checked in every frame before it is drawn, because a plugin can paint an icon after adding it. Consecutive points with the same empty icon are checked once.

The world map plugin also built a map of all quests by id in every client tick while the map was open. It is now built once. That part was not measured.

## Measurements

A map that is dragged around at five zoom levels, Java 17, 5 JVMs per version. 1,600 points is about what the default settings add.

| Points | Baseline | Candidate | Speedup | 95% interval | Allocated per frame |
|--:|--:|--:|--:|--:|--:|
| 1,600 | 310.2 µs | 173.2 µs | 1.79x | 1.62 to 1.98 | 75.0 to 6.2 KB |
| 200 | 97.1 µs | 50.3 µs | 1.93x | 1.78 to 2.10 | 19.9 to 2.3 KB |

With 1,600 points that is 0.14 ms per frame, or 2% of a 6.9 ms frame, while the map is open. Most of what is left is drawing the visible icons and the tooltip.

In the first 4 seconds of a fresh JVM, 11 of 12 windows are faster and one is inconclusive.

An earlier run showed a window where the new version was slower. The first tooltip loads the fonts, which took 0.4 s in both versions, and the faster version got there in an earlier window. The workload now loads the fonts before it starts.

## Correctness

All 70 output digests are identical, 2 of them new: the image of the overlay, and what it does other than drawing (which point is hovered, whether the game's tooltip is hidden, and when points stick to or leave the edge). They cover five zoom levels, a moving map, a moving mouse, and widgets that move and hide. Two bugs planted in the original code, one that leaves out icons cut off by the edge and one that ignores a hidden widget, are both caught. `WorldMapOverlayTest` checks single pixels for icons across all four edges, moving widgets, icons painted later, tooltips of empty icons, and points that stick to the edge.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- It only matters while the world map is open.
- The points in the lab are random, and a quarter of them have a visible icon. The share with the real points depends on the settings and the place.
- In the lab, the client answers at once. The original code asked it several questions per point, so the difference with a real client may be larger. That was not measured.
- Not run in a real client.
