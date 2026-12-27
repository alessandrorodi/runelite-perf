# XP globes

**Status:** in review
**Baseline:** `main` at `4c723a25`, where the code changed here is the same as in upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [warm](../../benchmarks/results/xp-globes.md) ([JSON](../../benchmarks/results/xp-globes.json)), [fresh JVM](../../benchmarks/results/xp-globes-warmup.md) ([JSON](../../benchmarks/results/xp-globes-warmup.json))

## Bottleneck

An XP globe is a filled circle, its outline, a ring and a progress arc, all antialiased. Java2D computed which pixels each of them covers in every frame, about 40 µs per globe. The globes only change with an XP drop.

## Alternatives

| Approach | Result |
|---|---|
| Draw a globe to an image and draw that image | Rejected: blending several translucent layers first and the result later rounds differently, so pixels change |
| Compute the coverage with `ShapeRasterizer` | Not possible: it only supports straight lines |
| Keep the coverage computed by Java2D for each shape, and blend only the color | Chosen |

## Chosen solution

`ShapeCache` draws ellipses and arcs like `Graphics2D.fill` and `draw`. The second time it sees the same shape, stroke and position, it lets Java2D draw the shape in white on a grayscale image, and keeps the covered pixels. The kept area is cut to the pixels that are covered. From then on it blends the color into those pixels with `PixelRasterizer`, which rounds like Java2D. Shapes that are cut off by the clip, larger than 512 pixels, drawn to an unusual image, or closed arcs still go to Java2D. Each overlay has its own cache of at most 64 shapes.

The first frame after an XP drop costs the same as before. The second one is slower, because it also computes the coverage that is kept.

## Measurements

Four globes, at the top of a 1080p canvas (the default place) or at the bottom right of a 4K canvas. An XP drop every 128 frames is about one every 2.5 seconds at 50 FPS. A drop in every second frame is the worst case: the coverage of every arc is kept, and never used again.

| Place | Frames per XP drop | Before | After | Speedup | 95% interval |
|---|--:|--:|--:|--:|--:|
| Top, 1080p | 128 | 219 µs | 44.3 µs | 4.9x | 3.61 to 6.63 |
| Corner, 4K | 128 | 218 µs | 47.4 µs | 4.7x | 3.95 to 5.51 |
| Top, 1080p | 2 | 232 µs | 91.7 µs | 2.5x | 2.11 to 3.01 |
| Corner, 4K | 2 | 210 µs | 97.9 µs | 2.1x | 1.88 to 2.44 |
| Top, 1080p | 1 | 241 µs | 86.6 µs | 2.8x | 2.08 to 3.69 |
| Corner, 4K | 1 | 244 µs | 83.9 µs | 2.9x | 2.50 to 3.36 |

Java 17, 5 JVMs per version. In a fresh JVM, 31 of 36 time windows in the first 4 seconds are faster and none is slower. The 5 inconclusive ones are all in the first 0.2 seconds with a drop in every frame or every second frame.

The second frame with globes in a session is slower once, 9 to 14 ms instead of 3 to 4 ms in a one-off test, mostly because Java2D loads its code for grayscale images. The frames after it were not longer than with Java2D.

Four globes save about 0.17 ms per frame, which is 2.5% of a 6.9 ms frame (144 FPS), only while globes are shown. Memory allocated per frame rises from 3.0 to 14.3 KB, or 28 KB in the worst case. The image for new shapes stays allocated. It takes 0.3 to 0.6 MB for globes at the top of the screen, and 9 MB at the bottom right of a 4K screen.

## Correctness

The lab gives the same output for all of its client workloads. Six of them draw globes, with several sizes, colors and positions, with the GPU plugin on and off. A planted bug that rounds the progress arc is caught.

`ShapeCacheTest` compares random circles and arcs with Java2D, each drawn three times, on three image types. Testing and review found three problems in earlier versions:

- Java2D moves points to pixel centers before it applies the stroke. That can turn the ends of a very short arc, and pixels outside of the kept area were lost. The area is now larger by the stroke width while the coverage is computed.
- That larger area crossed the top of the screen for globes in their default place, so they always fell back to Java2D. The area is now cut to the covered pixels afterwards, and a test makes sure that shapes close to the edge are kept.
- Each new shape was drawn on a new image that reached from the top left of the screen to the shape. At the bottom right of a 4K screen that took about 1 ms for each XP drop. All shapes now share one image, and only the used part is cleared.

Separate runs of 180,000 random shapes found no pixel outside of the area, and 360,000 color comparisons (240,000 on Java 17, 120,000 on Java 21) found no difference.

On images without transparency, the unused upper 8 bits of a pixel can differ. They are never shown.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- It only matters while globes are shown, which is for 10 seconds after an XP drop by default.
- A globe that is hovered also draws text and a tooltip, which are unchanged.
- Not run in a real client.
