# Model outlines

**Status:** in progress, not reviewed yet
**Baseline:** `main` at `a58514c3`, where the outline code is the same as in upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [report](../../benchmarks/results/model-outlines.md) ([JSON](../../benchmarks/results/model-outlines.json))

## Bottleneck

`ModelOutlineRenderer` marks the pixels covered by a model in a bitset, and then finds the pixels around them. For opaque outlines it checked every pixel within reach of every pixel at the edge. For others it queued each pixel up to four times. One outline of an NPC with 600 faces took about 25 µs at the default width of 2, of which roughly 15 µs went to marking the covered pixels.

## Alternatives

| Approach | Result |
|---|---|
| Shift and combine rows of the bitset, 32 pixels at a time | Chosen |
| The same for blended outlines, visiting the whole bitset for each distance | Rejected: 0.67x at width 20 and 0.21x at width 50 (Java 11) |
| The same, visiting only the parts of the bitset which have pixels | Chosen, faster than the queue at every width that was tried |
| Cull and sort triangles without branches | Rejected: no measurable change |

## Chosen solution

`OutlineMask` replaces the pixel queue and the table of distances. An opaque outline is each row of the model, widened and combined with the rows around it. A blended outline keeps a bitset for each distance, and moves pixels from one to the next. Those bitsets are reused. The change removes more code from the renderer than it adds elsewhere.

## Measurements

50 NPCs with 600 faces, Java 17, 5 JVMs per version.

| Width | Feather | Baseline | Candidate | Speedup | 95% interval |
|--:|--:|--:|--:|--:|--:|
| 2 | 0 | 1892 µs | 1231 µs | 1.54x | 1.34 to 1.77 |
| 4 | 0 | 2356 µs | 1291 µs | 1.83x | 1.66 to 2.01 |
| 2 | 4 | 1917 µs | 1456 µs | 1.32x | 1.22 to 1.43 |
| 4 | 4 | 2705 µs | 1973 µs | 1.37x | 1.28 to 1.46 |

That is 0.5 to 1.1 ms per frame for 50 outlines, or 9 to 21 µs for each.

## Correctness

All 49 output digests are identical. A separate run drew 1,200 outlines for each of 12 combinations of width, feather, alpha and face count, on top of a noise pattern, and gave the same images as the original. `OutlineMaskTest` compares both kinds of outline to finding the pixels one at a time, for 2,000 random shapes each, and catches two of two planted bugs.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- Marking the covered pixels is unchanged, and is now most of the time. Models with many faces gain less, and so do outlines with a width of 1 (18.5 to 16 µs).
- Hovering highlights only one model at a time, so this matters mostly for plugins that outline many NPCs or objects.
