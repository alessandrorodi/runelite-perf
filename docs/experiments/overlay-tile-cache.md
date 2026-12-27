# Tile outlines

**Status:** accepted
**Baseline:** upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [both cases](../../benchmarks/results/overlay-tile-cache.md) ([JSON](../../benchmarks/results/overlay-tile-cache.json)), [moving camera with 20 JVMs](../../benchmarks/results/overlay-tile-cache-moving.md) ([JSON](../../benchmarks/results/overlay-tile-cache-moving.json))

## Bottleneck

`OverlayUtil.renderPolygon` strokes and fills an antialiased polygon for every marked tile on every frame. Java2D computes the coverage of each pixel again even when the polygon has not moved. A tile costs 40 to 75 µs in the benchmarks, depending on the run, so 40 tiles take 1.7 to 3 ms. That is 24% to 43% of a 6.9 ms frame (144 Hz).

## Alternatives

| Approach | Result |
|---|---|
| Keep coverage per shape and shift it when the tile moves by whole pixels | Rejected: Java2D rounds by absolute position, so a pixel differed in rare cases |
| Keep coverage from the second draw | 0.97x with a moving camera, because tiles drawn twice in one frame were cached for nothing |
| Keep coverage from the fourth draw, for the exact position | Chosen |

## Chosen solution

`PolygonRasterizer` keeps the coverage of up to 1,024 polygons, keyed by their exact position and stroke, and drops the least recently used. The coverage comes from Java2D itself, drawn once onto a grayscale image. Later frames only blend it. Shapes that are clipped, very large, have thin strokes or use an unusual graphics state take the original path.

With all 1,024 entries used by tile-sized shapes, the review measured 3.7 MB of coverage. The scratch image takes one byte per pixel up to the furthest polygon, or about 8 MB at 4K.

## Measurements

40 tiles.

| Camera | JVMs | Baseline | Candidate | Speedup | 95% interval |
|---|--:|--:|--:|--:|--:|
| Still | 5 | 2986 µs | 568.1 µs | 5.27x | 4.53 to 6.13 |
| Moving | 5 | 2481 µs | 2865 µs | 0.86x | 0.71 to 1.03 |
| Moving | 20 | 2898 µs | 2861 µs | 1.01x | 0.95 to 1.08 |

The first moving run was inconclusive, so it was repeated with more JVMs. An independent review on another machine measured 4.8x (4.4 to 5.2) with the camera still and 0.98x (0.93 to 1.03) while it turns.

## Correctness

All 39 output digests are identical. `OverlayUtilTest` compares the first five draws of random polygons with Java2D. It found no difference in 180,000 polygons on the final version, on Java 11 and 21. An earlier version passed 480,000, and its tests caught three of three planted bugs. The independent review compared another 150,471 polygons, nine draws each, and found no difference.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- There is no gain while the camera moves. A slowdown of up to about 7% is not excluded there. How often the camera is still in real play was not measured.
- Only `java.awt.Polygon` shapes are kept, so NPC hulls and clickboxes are drawn as before.
- The reports name commit `e4a3916d`, from before this branch was rebased. The client code is the same.
