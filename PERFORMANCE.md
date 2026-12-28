# Accepted improvements

An entry appears here once a change is merged to `main` with:

- a lab comparison against a pinned upstream commit, with its raw JSON
- identical output digests
- an independent review
- an estimate of its effect on a whole frame or on startup, not just on the operation

| Change | Operation speedup | Estimated overall effect | Write-up |
|---|--:|--:|---|
| Panel backgrounds are blended directly ([#7](https://github.com/alessandrorodi/runelite-perf/pull/7)) | 1.9x to 2.1x with the GPU plugin on, 1.4x to 1.5x with it off | 0.5% to 1.1% of a 6.9 ms frame per panel | [Panel backgrounds](docs/experiments/overlay-panel-background.md) |
| Tile outlines are kept between frames ([#11](https://github.com/alessandrorodi/runelite-perf/pull/11)) | 5.3x while the camera is still, no gain while it moves | 21% to 35% of a 6.9 ms frame for 40 marked tiles, only while the camera is still | [Tile outlines](docs/experiments/overlay-tile-cache.md) |
| Model outlines are found 32 pixels at a time ([#26](https://github.com/alessandrorodi/runelite-perf/pull/26)) | 1.3x to 1.9x (Java 17) | 7% to 16% of a 6.9 ms frame for 50 outlined NPCs, 0.1% to 0.3% for one | [Model outlines](docs/experiments/model-outlines.md) |
| Highlight shapes are drawn without Java2D ([#28](https://github.com/alessandrorodi/runelite-perf/pull/28)) | 1.4x to 1.5x for moving tiles, 2.4x for tiles and 1.75x for hulls which hold for 5 frames (Java 17, against `main` with #11) | 8% to 12% of a 6.9 ms frame for 40 to 50 moving tiles, 20% for 50 hulls holding for 5 frames | [Highlight shapes](docs/experiments/shape-rasterizer.md) |
| Shapes which change every frame are blended while their coverage is computed, and Java2D is only set up once per graphics ([#56](https://github.com/alessandrorodi/runelite-perf/pull/56)) | 1.1x to 1.3x for moving tiles and hulls (Java 17, against `main` with #28) | Whole synthetic frames, against `main`: 1.25x with a moving camera, 1.19x with many overlays. A crowd shows no clear gain | [Highlight shapes](docs/experiments/shape-rasterizer.md#shapes-which-change-every-frame) |
| Overlay text is drawn from kept letters ([#64](https://github.com/alessandrorodi/runelite-perf/pull/64)) | About 1.2x to 1.35x for whole panels (Java 17, against #56) | 0.03 to 0.05 ms for 4 panels with 6 lines | [Overlay text](docs/experiments/overlay-text.md) |
| The world map overlay skips hidden points ([#52](https://github.com/alessandrorodi/runelite-perf/pull/52)) | 1.8x with 1,600 points, 1.9x with 200 (Java 17, against `main`) | 2% of a 6.9 ms frame, only while the world map is open | [World map](docs/experiments/world-map.md) |
| Tags are removed from menu text without a regular expression ([#55](https://github.com/alessandrorodi/runelite-perf/pull/55)) | 4x to 5x (Java 17, against `main`) | At most 16 µs per client tick, with 100 menu entries | [Removing tags](docs/experiments/remove-tags.md) |
| XP globes keep the pixels they cover ([#60](https://github.com/alessandrorodi/runelite-perf/pull/60)) | 4.7x to 4.9x between XP drops, 2.1x to 2.5x in the worst case (Java 17, against `main`) | 2.5% of a 6.9 ms frame for 4 globes, only while they are shown. Costs a one-time 9 to 14 ms frame, and up to 9 MB of memory at 4K | [XP globes](docs/experiments/xp-globes.md) |
