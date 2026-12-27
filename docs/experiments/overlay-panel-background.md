# Panel backgrounds

**Status:** accepted
**Baseline:** upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [report](../../benchmarks/results/overlay-panel-background.md), [JSON](../../benchmarks/results/overlay-panel-background.json)

## Bottleneck

`BackgroundComponent` fills a translucent rectangle and draws two outlines around it. Overlays draw with antialiasing on, so Java2D sends even these axis-aligned rectangles through its shape rasterizer, computes coverage for each tile, and blends through a mask. That costs about 45 µs per panel, or 0.7% of a 6.9 ms frame (144 Hz).

## Alternatives

| Approach | Result |
|---|---|
| Turn antialiasing off around the rectangle calls | 4 to 10 times slower on the premultiplied image the GPU plugin uses |
| Blend the rectangles directly into the image's pixels | Chosen |

## Chosen solution

`BackgroundRasterizer` reaches the destination pixels through a custom `Composite` and blends two color channels at a time, with the rounding Java2D uses. Rows of a single color are blended once and filled. Anything unusual (rotation, scaling, other image types, another composite) falls back to the original Java2D calls. It adds one class and about 3 KB of allocation per frame of four panels.

## Measurements

Four panels of six lines, 5 JVMs per version. `changes` is the number of panels whose text changed since the last frame, and `gpu` selects the premultiplied image.

| Case | Baseline | Candidate | Speedup | 95% interval |
|---|--:|--:|--:|--:|
| `changes=0,gpu=true` | 608.9 µs | 292.5 µs | 2.08x | 1.68 to 2.58 |
| `changes=1,gpu=true` | 560.9 µs | 295.9 µs | 1.89x | 1.59 to 2.24 |
| `changes=0,gpu=false` | 490.7 µs | 348.8 µs | 1.40x | 1.23 to 1.61 |
| `changes=1,gpu=false` | 562.1 µs | 375.8 µs | 1.50x | 1.33 to 1.69 |

The saving is 35 to 79 µs per panel, or 0.5% to 1.1% of a 144 Hz frame each.

An independent review on another machine measured 1.60x (1.51 to 1.70) with the premultiplied image, and 1.26x (1.05 to 1.53) with the opaque one. The gain without the GPU plugin is therefore less certain than the table suggests.

## Correctness

All 39 output digests are identical. `BackgroundComponentTest` compares about 6,800 drawings with Java2D pixel by pixel, over several image types, clips, colors and positions, on Java 11 and 21. The independent review compared another 86,807 backgrounds and found no difference.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- That the interface image is premultiplied with the GPU plugin is inferred from the plugin's blend mode, not observed. Other image types take the fallback.
- The report names commit `33b110dc`, from before this branch was rebased. The client code is the same.
