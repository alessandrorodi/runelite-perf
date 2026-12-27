# Upload actors on worker threads

**Status:** accepted, for scenes with at least 100,000 actor faces on a CPU with spare cores. There it takes about 2x to
3x less wall time than staging alone, as measured by an independent review: 2.2x at 150,000 faces, 3.2x at 450,000. Builds on [staging model vertices](model-uploader-staging.md).
**Baseline:** runelite/runelite `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [lab](../../benchmarks/results/2026-12-27-actor-upload-lab.md), [JMH](../../benchmarks/results/2026-12-27-actor-upload-threads.json), [frame times](../../benchmarks/results/2026-12-27-actor-upload-frame-times.txt)

## Bottleneck

Animated objects can upload on render threads, but players, NPCs and other temporary models arrive through `drawTemp`, which always uploads on the client thread. The cost grows with the number of faces on screen. Nobody has counted faces in a real scene yet, so the share of a frame is unknown.

## Alternatives

Handing the model itself to a worker was rejected without testing. The API does not say that a model's arrays stay valid after the callback, so the client could overwrite them for the next actor.

## Chosen solution

- The client thread copies the model's arrays and reserves the exact space for its vertices in the same buffer as before.
- Batches of about 8,192 faces go to worker threads, which write into the reserved space.
- Before drawing, the client thread runs any batch that has not started, then waits for the rest.
- This only happens if the previous frame had at least 100,000 such faces. Smaller scenes upload directly, because the measurements below show little gain there and a large increase in CPU time.

Workers are only created for cores that the client thread and the render threads leave free:
`min(threads, logical processors - 1 - threads)`, where "threads" is the plugin's "Threads" setting, 3 by default. With the
default, a machine with 4 logical processors gets no queue and uploads directly, one with 6 gets 2 workers, and one with 8
or more gets 3. Setting it to 0 disables this change. The independent review asked for this, because with busy cores
the queue was 8 to 12% slower than staging alone at 150,000 to 180,000 faces.

The copies are kept for reuse and hold an estimated 60 to 80 bytes per queued face at the peak, so about 30 MB for 450,000 faces.

## Why the client can safely reuse a model

The protection is a copy, not an assumption about the client. `ModelUploadQueue.add` runs inside the `drawTemp` callback. Before it returns, `ModelCopy.copy` has copied every array the upload reads, and the workers hold no reference to the client's model or arrays. Whatever the client does to the model afterwards cannot reach them. The test overwrites every source array right after queueing to check this.

What remains is what direct uploads already rely on: the client does not change a model while the callback is running.

## Measurements

**In the shared lab** (`./lab compare --only ActorUpload`, 5 JVMs per variant, 1,000 faces per actor, 3 upload threads,
4 cores), against upstream, so including the gain of staging:

| Actors | Free cores | All cores busy |
|---|---|---|
| 30, below the threshold, so staging only | 2.31x (1.81 to 2.94) | 2.33x (1.72 to 3.16) |
| 150 | 4.78x (4.08 to 5.60) | 2.12x (1.69 to 2.66) |
| 450 | 6.62x (5.80 to 7.54), 21.1 to 3.2 ms | 2.01x (1.53 to 2.63), 21.5 to 10.6 ms |

The actors share 8 models that are animated again before each upload, so this also checks the copying: with one array deliberately shared instead of copied, `./lab verify` reports a
difference. That makes the
workload kinder to the CPU cache than the one below, where every actor has its own arrays. These are wall times. The
extra CPU time is in the tables below. Here, "busy" threads only spin and do not compete for memory.

**After a cold start on Java 17** (`./lab compare --warmup`, 5 fresh JVMs per variant), this version was not slower than
upstream in any window of the first 4 seconds. In the first 0.2 seconds, most results with 150 or more actors are
inconclusive. From 2 to 4 seconds, 450 actors are 6.3x faster than upstream with free cores and 1.9x with all cores
busy. See the [report](../../benchmarks/results/2026-12-27-actor-upload-java17-cold-lab.md).

**Earlier, outside the lab:**

4-core cloud VM, OpenJDK 11.0.33.1. All configurations are interleaved in one JVM, and the output is compared with upstream after each block. The threshold was added after these runs, so they show the queue at every size.

"Wall" is the time from the first actor until all vertices are written, with the client thread doing nothing else. "CPU" is the time used by the whole process, including the JVM's own threads. Values are medians for wall and means for CPU, in ms.

**No other load**

| Version | 30,000 faces: wall / CPU | 60,000 faces: wall / CPU | 120,000 faces: wall / CPU | 450,000 faces: wall / CPU |
|---|---|---|---|---|
| Upstream | 1.01 / 1.08 | 2.06 / 2.38 | 4.21 / 4.73 | 16.98 / 17.96 |
| Staging only | 0.63 / 0.66 | 1.28 / 1.47 | 2.65 / 2.85 | 13.10 / 13.68 |
| 1 worker | 0.58 / 1.00 | | | 8.76 / 17.64 |
| 2 workers | 0.48 / 1.08 | | | 6.21 / 17.68 |
| 3 workers | 0.56 / 1.25 | 0.87 / 2.29 | 1.29 / 4.15 | 4.33 / 16.43 |
| 4 workers | 0.58 / 1.31 | | | 4.60 / 16.07 |
| 8 workers | 0.58 / 1.29 | | | 4.88 / 15.89 |

With the client thread, 3 workers already use all four cores. The rows for 4 and 8 workers therefore only show that extra threads do little harm. They say nothing about scaling on a larger CPU.

**With 3 other threads uploading models the whole time**, as a stand-in for the client's own render threads (median wall time, ms):

| Version | 30,000 faces | 60,000 faces | 120,000 faces | 450,000 faces |
|---|---|---|---|---|
| Upstream | 1.02 | 2.03 | 4.15 | 16.97 |
| Staging only | 0.63 | 1.28 | 2.66 | 12.74 |
| 3 workers | 0.72 | 1.41 | 2.95 | 11.51 |

What this shows:

- With free cores, 450,000 faces take 3.9x less wall time than upstream and 3.0x less than staging alone.
- With no free cores, most of the gain over staging is gone, and at 120,000 faces the queue is about 11% slower than staging alone.
- Compared with staging alone, 3 workers use 20% more CPU time at 450,000 faces and 91% more at 30,000.

A separate JMH run measured the queueing step alone, without waiting for the workers: 1.78 ± 0.16 ms at 450,000 faces. That is the client-thread cost if the workers finish while the client thread does something else.

## Correctness

- `ModelUploaderTest.testUploadQueue` compares the queue with a verbatim copy of the baseline over 30 frames of up to 145 random models.
- Because space is reserved in call order, the buffer content and draw order match a direct upload, including for actors that overlap exactly. Models with transparency still upload directly.
- If a worker fails on a model, its reserved space is filled with zeros, which draws nothing.

**Unverified, because only a real client can show it:**

- That every `drawTemp` call of a frame happens on the client thread and before the opaque pass draws. The existing code already depends on both.
- Draining the queue on shutdown and when the "Threads" setting changes. This was checked by reading only.

## Limitations

- The benchmark writes to ordinary off-heap memory, not memory mapped by a graphics driver.
- Models are synthetic, the 100,000-face threshold comes from this one machine, and no frame rate was measured.
- All measurements used 3 workers on 4 logical processors, which the worker limit above now rules out by default. The gain
  with a core free for every thread was not measured, but the "free cores" results are the closest to it.
- The busy-thread test is harsher than a real frame, where render threads are idle part of the time.
- Below the threshold, actors uploaded about 10% slower than before this change for the first 2 seconds after a cold
  start (2.27 to 2.53 ms for 100,000 faces), and level once warm. The independent review measured this on Java 17.
- In the first quarter second after a cold start, 450 actors with 3 workers on 4 cores were slower than before this
  change, 25 ms against 18 ms, because the JIT compiler competes with the workers.
- Nobody has counted actor faces in a real scene, so how often the threshold is reached is unknown.
- The shutdown and settings paths have not run in a real client.
