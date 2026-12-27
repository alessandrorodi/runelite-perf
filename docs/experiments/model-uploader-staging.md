# Stage dynamic model vertices before copying them to the GPU buffer

**Status:** in progress. Reproduced in the shared lab, awaiting review.
**Baseline:** runelite/runelite `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [lab](../../benchmarks/results/2026-12-27-model-uploader-lab.md), [first run](../../benchmarks/results/2026-12-27-model-uploader.json), [rerun of one case](../../benchmarks/results/2026-12-27-model-uploader-rerun.json)

## Bottleneck

`ModelUploader` rebuilds every player, NPC and animated object on the CPU each frame. For each face the baseline:

- makes 18 separate bounds-checked writes to the vertex buffer (`uploadTempModel`), or one small bulk copy (`uploadSortedModel`);
- calls about ten model getters in `computeFaceUvs`, even for faces without a texture projection, whose UVs are always the same;
- in the sorted path, builds the vertices in face order and copies them again in draw order.

Its share of a real frame has not been measured. At an assumed 450,000 dynamic faces per frame the baseline costs 14 to 25 ms on the benchmark machine, and at 30,000 faces it costs 0.9 to 1.6 ms.

## Alternatives

Only this approach was benchmarked. Uploading indexed vertices and transforming them on the GPU could save more, but needs real hardware to evaluate.

## Chosen solution

- Sort first, then write each visible face once, in draw order, into an `int[]`.
- Copy that array to the vertex buffer once per model.
- Use constant UVs when a face has no texture projection.
- Read the color override once per model.

The priority sort now fills an order array, which replaces five copies of the same write loop. Memory cost is about 620 KB more per render thread.

`uploadSortedModel` now returns the number of vertices written. It always returned 0 before, and no caller reads it.

## Measurements

**In the shared lab** (`./lab compare`, 5 JVMs per variant), 9 of 12 cases are faster, by 1.24x to 1.87x, and 3 are
inconclusive. None is slower. The inconclusive ones have 3,000 faces per model: both priority-sorted cases, and the
sorted case without textures. All outputs matched. See the [report](../../benchmarks/results/2026-12-27-model-uploader-lab.md).

**Earlier, outside the lab:**

JMH 1.37, OpenJDK 11.0.33.1, 4-core cloud VM, 3 forks of 4 one-second iterations. Each operation uploads 200 distinct synthetic models. Values are the mean and 99.9% confidence interval, in µs.

| Path | Faces per model | Faces with a texture | Baseline | Candidate | Mean ratio | Median ratio |
|---|---|---|---|---|---|---|
| temp | 500 | 0% | 3,109 ± 263 | 1,619 ± 107 | 1.92x | 1.88x |
| temp | 500 | 20% | 3,908 ± 507 | 2,614 ± 399 | 1.49x | 1.53x |
| temp | 3,000 | 0% | 21,075 ± 4,842 | 10,891 ± 1,647 | 1.93x | 1.92x |
| temp | 3,000 | 20% | 32,854 ± 15,940 | 17,128 ± 3,198 | 1.92x | 1.58x |
| sorted | 500 | 0% | 3,564 ± 445 | 2,205 ± 582 | 1.62x | 1.70x |
| sorted | 500 | 20% | 4,573 ± 1,186 | 2,590 ± 249 | 1.77x | 1.60x |
| sorted | 3,000 | 0% | 18,020 ± 1,276 | 13,587 ± 830 | 1.33x | 1.33x |
| sorted | 3,000 | 20% | 23,889 ± 6,672 | 17,009 ± 1,129 | 1.40x | 1.26x |

The machine was noisy. In both rows with 3,000 faces and 20% textured, the confidence intervals overlap, so those two rows alone do not prove a gain. The temp row of that pair comes from the rerun, because a build overlapped the end of the first run.

## Correctness

- `ModelUploaderTest` compares the new code with a verbatim copy of the baseline on 900 random models. It covers textures, transparency, color overrides, both sort modes, models around the camera, and models larger than the staging buffer.
- A separate run on 20,000 random models produced identical output, about 269 million integers.
- By reasoning only: coordinates are now stored with `floatToRawIntBits`, which differs from `floatToIntBits` only for NaN.

## Limitations

- The benchmark writes to ordinary off-heap memory. Real frames write to memory mapped by the graphics driver, which was not measured.
- Models, projection and textures are synthetic, and the projection is a stand-in for the client's own.
- No frame rate was measured, and this result does not establish one.
