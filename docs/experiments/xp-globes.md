# XP globes

**Status:** in review
**Baseline:** `main` at `35cb8ef6`, where the code changed here is the same as in upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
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

`ShapeCache` draws ellipses and arcs like `Graphics2D.fill` and `draw`. The second time it sees the same shape, stroke and position, it lets Java2D draw the shape in white on a grayscale image, and keeps the covered pixels. The kept area is cut to the pixels that are covered. From then on it blends the color into those pixels with `PixelRasterizer`, which rounds like Java2D. Shapes that are cut off by the clip, larger than 512 pixels, or drawn to an unusual image still go to Java2D. Each overlay has its own cache of at most 64 shapes.

The first frame after an XP drop costs the same as before. The second one is slower, because it also computes the coverage that is kept.

## Measurements

`framesPerDrop=128` is an XP drop about every 2.5 seconds at 50 FPS. `framesPerDrop=1` is the worst case, a different globe in every frame, where nothing can be reused except the circles.

| Globes | Frames per XP drop | Before | After | Speedup | 95% interval |
|--:|--:|--:|--:|--:|--:|
| 1 | 128 | 39.0 µs | 8.7 µs | 4.5x | 4.20 to 4.78 |
| 4 | 128 | 175 µs | 39.9 µs | 4.4x | 3.94 to 4.92 |
| 1 | 1 | 44.4 µs | 17.3 µs | 2.6x | 2.54 to 2.60 |
| 4 | 1 | 183 µs | 71.1 µs | 2.6x | 2.49 to 2.67 |

Java 17, 5 JVMs per version. In a fresh JVM all 24 time windows of the first 4 seconds are faster, by 1.4x to 7.2x.

Four globes save about 0.14 ms per frame, which is 2% of a 6.9 ms frame (144 FPS), only while globes are shown. Memory allocated per frame rises from 3.0 to 15.5 KB with four globes, or from 1.0 to 3.8 KB with one.

## Correctness

The lab compares 72 images of globes, with several sizes, colors and positions, with the GPU plugin on and off. All are identical. A planted bug that rounds the progress arc is caught.

`ShapeCacheTest` compares random circles and arcs with Java2D, each drawn three times, on three image types. Testing found two problems in earlier versions:

- Java2D moves points to pixel centers before it applies the stroke. That can turn the ends of a very short arc, and pixels outside of the kept area were lost. The area is now larger by the stroke width while the coverage is computed.
- That larger area crossed the top of the screen for globes in their default place, so they always fell back to Java2D. The area is now cut to the covered pixels afterwards, and a test makes sure that shapes close to the edge are kept.

Separate runs of 180,000 random shapes found no pixel outside of the area, and 360,000 color comparisons (240,000 on Java 17, 120,000 on Java 21) found no difference.

On images without transparency, the unused upper 8 bits of a pixel can differ. They are never shown.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- It only matters while globes are shown, which is for 10 seconds after an XP drop by default.
- A globe that is hovered also draws text and a tooltip, which are unchanged.
- Not run in a real client.
