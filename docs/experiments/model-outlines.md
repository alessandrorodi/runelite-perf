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
| The same, visiting only the parts of the bitset which have pixels | Chosen, faster than the queue at every width from 1 to 50 for NPCs of 600 faces |
| Cull and sort triangles without branches | Rejected: no measurable change |

## Chosen solution

`OutlineMask` replaces the pixel queue and the table of distances. An opaque outline is each row of the model, widened and combined with the rows around it. A blended outline keeps a list of pixels for each distance, 32 pixels per entry, and moves them from one to the next. At most 32 small lists are kept for reuse. The change removes more code from the renderer than it adds elsewhere.

## Measurements

50 NPCs with 600 faces, Java 17, 5 JVMs per version.

| Width | Feather | Baseline | Candidate | Speedup | 95% interval |
|--:|--:|--:|--:|--:|--:|
| 2 | 0 | 1789 µs | 1137 µs | 1.58x | 1.44 to 1.73 |
| 4 | 0 | 2255 µs | 1180 µs | 1.91x | 1.82 to 2.01 |
| 2 | 4 | 1807 µs | 1312 µs | 1.38x | 1.32 to 1.43 |
| 4 | 4 | 2333 µs | 1782 µs | 1.31x | 1.22 to 1.40 |

That is 0.5 to 1.1 ms per frame for 50 outlines, or 10 to 22 µs for each.

Blending an outline around a shape of 1300 by 1944 pixels on a 4K image keeps 0.2 MB at width 4 and 0.7 MB at width 50. The first version, with a whole bitset for each distance, kept 17 and 153 MB.

## Correctness

All 49 output digests are identical. A separate run drew 1,200 outlines for each of 12 combinations of width, feather, alpha and face count, on top of a noise pattern, and gave the same images as the original. `OutlineMaskTest` compares both kinds of outline to finding the pixels one at a time, for 2,000 random shapes each, and catches two of two planted bugs. The independent review compared 124,000 random outlines on Java 11 and 17 with the first version and found no difference.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- Marking the covered pixels is unchanged, and is now most of the time. Models with many faces gain less, and so do outlines with a width of 1 (18.5 to 16 µs).
- Translucent outlines of a model which fills a 4K screen gain nothing at widths 4 and 10. An independent review measured the first version as slower at width 50, 19.3 to 26.3 ms. The final version was not timed against the original for that case.
- Hovering highlights only one model at a time, so this matters mostly for plugins that outline many NPCs or objects.
