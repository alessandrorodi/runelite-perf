# Highlight shapes

**Status:** accepted
**Baseline:** `main` at `a58514c7`, which already has [tile outlines](overlay-tile-cache.md) kept between frames
**Result files:** [shapes which change](../../benchmarks/results/direct-shapes.md) ([JSON](../../benchmarks/results/direct-shapes.json)), [highlights](../../benchmarks/results/shape-highlights.md) ([JSON](../../benchmarks/results/shape-highlights.json)), [tile markers](../../benchmarks/results/shape-tiles.md) ([JSON](../../benchmarks/results/shape-tiles.json))

## Bottleneck

NPC hulls, clickboxes and tiles are antialiased shapes. Java2D computes the coverage of every pixel in the bounds of a shape, although nearly all of them are either empty or entirely covered. On `main`, 50 tiles which move take 2.7 ms and 50 hulls take 3.2 ms, including the work to find the shapes. The coverage of tiles was only kept from the fourth frame, because taking it from Java2D is expensive, and the coverage of other shapes was never kept.

## Alternatives

| Approach | Result |
|---|---|
| Compute coverage from the edges in every frame, keep nothing | Moving tiles 1.78x and hulls 1.13x (Java 11, against upstream), but nothing gained when a shape repeats |
| Also keep the coverage from the second draw | Chosen |
| Add the edges of a stroke without sorting them | Not tried: strokes overlap themselves at corners, so pixels there would count twice |

## Chosen solution

`ShapeCoverage` samples the same points as the rasterizer of Java 11 and 17, with the same rounding. It handles each edge once per row of pixels and gives runs of pixels with the same coverage. `ShapeRasterizer` blends those, and keeps them from the second time a shape is drawn at the same position. It replaces `PolygonRasterizer` and supports every shape made of straight lines.

When the class is loaded it draws 8 shapes both ways. If any pixel differs, as for strokes on Java 21, coverage is taken from Java2D on the fourth draw, as before. Clipped shapes, curves, thin strokes and unusual graphics states are left to Java2D.

The cache holds up to 1,024 shapes of up to 512 by 512 pixels, and at most 16 MB. When it was filled with tiles of 90 by 40 pixels it took 5.5 MB. Shapes of 480 by 480 pixels take about 71 KB each, so 235 of those fit. The limit in bytes was added after the measurements below.

## Measurements

Java 17, 5 JVMs per version. "Still" is for how many frames nothing moves.

| Benchmark | Still | Baseline | Candidate | Speedup | 95% interval |
|---|--:|--:|--:|--:|--:|
| 50 hulls | 1 | 3223 µs | 3180 µs | 1.01x | 0.94 to 1.10 |
| 50 hulls | 5 | 3145 µs | 1794 µs | 1.75x | 1.55 to 1.98 |
| 50 tiles | 1 | 2660 µs | 1816 µs | 1.47x | 1.18 to 1.82 |
| 50 tiles | 5 | 2715 µs | 1134 µs | 2.40x | 2.06 to 2.79 |
| 40 tile markers | 1 | 1956 µs | 1399 µs | 1.40x | 1.30 to 1.50 |
| 40 tile markers | always | 376.3 µs | 361.9 µs | 1.04x | 0.95 to 1.14 |

Cold start, median of 5 new JVMs, total for the first 100 frames: hulls 621 ms before and 551 ms after, hulls which hold for 5 frames 529 and 459 ms, tile markers 602 and 308 ms. The first frame took between 9 ms less and 16 ms more.

## Correctness

All 49 output digests are identical. `OverlayUtilTest` compares five draws of each random shape with Java2D, and found no difference in 60,000 shapes on Java 17, 24,000 on Java 11 and 24,000 on Java 21. It caught two of two planted bugs. An independent review compared 40,800 other shapes on Java 11 and 17 and found no difference.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- Hulls which change in every frame gain nothing measurable in the lab. The review timed only the drawing, and measured 5.07 to 4.00 ms for 50. How many frames a pose lasts in real play was not measured, 5 is an assumption.
- On Java 21, which RuneLite uses on Windows on ARM, only shapes that stay in place for four frames gain.
- Clickboxes which change in every frame show no clear gain in the independent review (warm, 5.55 ms upstream, 6.06 ms on `main` and 5.46 ms with this change for 50).
- On Java 21, some unusual clipped shapes differ from upstream from the fourth draw on. The review found 87 in 45,282 draws of deliberately strange shapes, and none in 217,000 draws of tiles, hulls, clickboxes and rectangle areas. Java2D strokes some shapes differently when they are clipped, and coverage is taken without a clip, which is the likely cause.

## Shapes which change every frame

A shape was still stored as runs of coverage before it was drawn, although a shape which changes in every frame is never drawn from them again. Now such a shape is blended while its coverage is computed, and runs are only made when a shape repeats. The colour is multiplied by each possible coverage once, and kept for the last 16 colours.

Java 17, 8 JVMs per version, against `main` at `4efc2670`, which has the version above:

| Benchmark | Still | Baseline | Candidate | Speedup | 95% interval |
|---|--:|--:|--:|--:|--:|
| Frame with many overlays | 1 | 7729 µs | 6732 µs | 1.15x | 1.07 to 1.23 |
| Frame with a moving camera | 1 | 4031 µs | 3532 µs | 1.14x | 1.07 to 1.21 |
| 10 tile overlays | 1 | 321 µs | 263 µs | 1.22x | 1.17 to 1.28 |
| 200 tile overlays | 1 | 6161 µs | 5521 µs | 1.12x | 1.04 to 1.20 |
| 50 tiles | 1 | 1589 µs | 1370 µs | 1.16x | 1.12 to 1.20 |
| 50 hulls | 1 | 2952 µs | 2703 µs | 1.09x | 1.04 to 1.14 |

Clickboxes, the crowded and idle frames, and shapes which hold for 5 frames show no clear difference. All 53 output digests are identical.

What was tried and left out: reading the canvas ahead (no effect), handling the 8 samples of an edge without a loop (about 3%), and a special case for empty pixels (no gain).

### Fixed: Java 21 and shapes off whole pixels

Java 21 takes strokes from Java2D. The area to read was measured from the shape before Java2D moves its points to pixel centres, so a sharp corner could reach outside of it. It was then cut off, or drawn with the next shape. This happened to 332 of 20,000 random shapes, and to none after the fix. Tiles and hulls use whole coordinates and were not affected. It is a likely cause of the 87 different draws listed above, but those were not repeated.

### Fixed: checks which did not check

`OverlayUtilTest` compared random shapes without setting a clip. Shapes without a clip are left to Java2D, so that test compared Java2D with itself. The independent review above used its own comparison. The test now sets the same kind of clip as the overlay renderer, and passes for 40,000 iterations on each of Java 11, 17 and 21.

## Garbage per frame

The versions above made drawing faster, but created more garbage than upstream: 1,081 KB instead of 286 KB in the frame with many overlays. The independent review and the lab's allocation figures showed it. There were three causes:

- Each shape was added to the cache and, if it was drawn a second time, its coverage was copied. When every shape changes, all of that is soon thrown away. The objects and arrays of removed shapes are now used for the next ones. Up to 128 arrays of at most 16 KB are held for that.
- Java2D was set up with a custom composite for every shape and panel, which copies its rendering hints. A `Graphics2D` always draws to the same image, so `PixelRasterizer` now remembers the pixels of the last one. While the clip is a whole rectangle, it blends the next shapes without Java2D. It only holds weak references, so an old image can be freed.
- Panel text created a regular expression matcher for each string, also when there are no tags in it, and long lines were broken again in each frame. The last 256 broken texts are now kept.

Java 17, whole synthetic frames. `main` is `314db6d7`, 5 JVMs per version ([result](../../benchmarks/results/overlay-garbage.md)). Upstream was only run in 2 JVMs, for its garbage, which hardly varies ([result](../../benchmarks/results/overlay-garbage-upstream.md)). The candidate includes the change above.

| Frame | Upstream | `main` | Candidate | Time, `main` | Time, candidate | Speedup over `main` | 95% interval |
|---|--:|--:|--:|--:|--:|--:|--:|
| Many overlays | 279 KB | 1.0 MB | 235 KB | 7146 µs | 6002 µs | 1.19x | 1.15 to 1.23 |
| Moving camera | 49 KB | 374 KB | 94 KB | 3734 µs | 2996 µs | 1.25x | 1.21 to 1.29 |
| Crowd | 36 KB | 88 KB | 24 KB | 2245 µs | 2044 µs | 1.10x | 1.08 to 1.12 |
| Idle | 9 KB | 10 KB | 3.5 KB | 37 µs | 36 µs | 1.04x | 0.98 to 1.11 |

The independent review repeated this with 5 JVMs per version: 1.26x (1.19 to 1.33) with a moving camera and 1.17x (1.15 to 1.19) with many overlays. The crowd was inconclusive there at 1.10x (1.00 to 1.20), so its gain is not claimed.

The moving camera still creates more garbage than upstream, and so do tiles which move on their own. Clickboxes that hold for 5 frames looked slower in this run (0.92x, 0.83 to 1.02). 12 more JVMs per version gave 0.98x (0.94 to 1.03, [result](../../benchmarks/results/overlay-garbage-clickbox.md)).

What is left in the frame with a moving camera is mostly a copy which Java makes of each stroked outline. Avoiding it needs our own stroke code with the exact rounding of Java's. Stroking takes about 0.9 of 22 µs per tile, so that was not tried.

`OverlayUtilTest` and `BackgroundComponentTest` draw with new and with used graphics, clips with fractions or several parts, and parts of an image. They also check that nothing is drawn after a graphics is disposed, and that the image can be freed. Planted bugs in the clip, the image size, the reuse of arrays and the weak references are caught.
