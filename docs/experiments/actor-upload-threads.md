# Upload actors on worker threads

**Status:** in progress. Not yet reproduced by the shared lab. Builds on [staging model vertices](model-uploader-staging.md).
**Baseline:** runelite/runelite `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [JSON](../../benchmarks/results/2026-12-27-actor-upload-threads.json)

## Bottleneck

Animated objects can upload on render threads, but players, NPCs and other temporary models arrive through `drawTemp`, which always uploads on the client thread. The cost grows with the number of faces on screen. Nobody has counted faces in a real scene yet, so the share of a frame is unknown.

## Alternatives

Handing the model itself to a worker was rejected without testing. The API does not say that a model's arrays stay valid after the callback, so the client could overwrite them for the next actor.

## Chosen solution

- The client thread copies the model's arrays and reserves the exact space for its vertices in the same buffer as before.
- Batches of about 8,192 faces go to worker threads, which write into the reserved space.
- Before drawing, the client thread runs any batch that has not started, then waits for the rest.

Because space is reserved in call order, the buffer content and draw order match a direct upload, including for actors that overlap exactly. Models with transparency still upload directly.

The worker count follows the existing "Threads" setting, which is 3 by default. Setting it to 0 disables this change. The copies are kept for reuse and hold an estimated 60 to 80 bytes per queued face at the peak, so about 30 MB for 450,000 faces.

## Measurements

JMH 1.37, OpenJDK 11.0.33.1, 4-core cloud VM, 3 workers, 2 forks of 4 one-second iterations. Client-thread time per frame, mean and 99.9% confidence interval, in µs.

| Version | 30 actors, 1,000 faces each | 300 actors, 1,500 faces each |
|---|---|---|
| Upstream | 1,103 ± 276 | 19,878 ± 7,582 |
| Staging only | 695 ± 240 | 14,622 ± 5,539 |
| Worker threads, waiting immediately | 600 ± 22 | 4,185 ± 309 |
| Worker threads, queueing only | 179 ± 9 | 1,776 ± 160 |

"Waiting immediately" is the worst case, where the client thread has nothing else to do. "Queueing only" is the best case, where the workers finish before the client thread needs the result. A real frame should fall between the two.

In the crowded scene that is 4.7x less client-thread time than upstream in the worst case. In the small scene, the worst case is not clearly better than staging alone.

## Correctness

- `ModelUploaderTest.testUploadQueue` compares the queue with a verbatim copy of the baseline over 30 frames of up to 145 random models. It overwrites each source model right after queueing it.
- If a worker fails on a model, its reserved space is filled with zeros, which draws nothing.
- By reasoning only: the wiring in `GpuPlugin`, meaning when the queue is drained relative to drawing, configuration changes and shutdown. No client was launched.

## Limitations

- This lowers client-thread time, not total CPU time. Total work goes up slightly because of the copy.
- The client's own render threads run at the same time and compete for cores. That was not measured, and it matters most on machines with few cores.
- The benchmark writes to ordinary off-heap memory, not memory mapped by a graphics driver.
- Models are synthetic, and no frame rate was measured.
