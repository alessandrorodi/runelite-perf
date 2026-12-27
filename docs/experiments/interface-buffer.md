# Persistently mapped interface buffer

**Status:** accepted
**Baseline:** `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [final class](../../benchmarks/results/2026-12-27-interface-buffer.json), [prototype and four threads](../../benchmarks/results/2026-12-27-gpu-offscreen.json)

## Bottleneck

The client draws its interface into an `int[]` the size of the window. Every frame the GPU plugin copies
it to a pixel buffer and from there to a texture, whether or not anything changed: 33 MB at 4K.

For each copy, `GpuPlugin.prepareInterfaceTexture` allocated a new buffer with `glBufferData`, mapped it,
filled it and unmapped it. On the client thread that took 4.31 ms at 4K and 1.06 ms at 1080p on an
NVIDIA RTX 4090. A frame at 144 Hz lasts 6.94 ms.

## Alternatives

The two mapped variants were compared as prototypes in the first run.

| Approach | Result |
|---|---|
| Skip the upload when nothing changed | Rejected earlier. The client gives no signal that it drew, and comparing the pixels costs as much as copying them. |
| Persistently mapped buffer, one thread copies | 1.57 ms less on the client thread at 4K, 0.72 ms less at 1080p |
| Same, four threads copy | 2.19 ms less at 4K, 0.73 ms less at 1080p. Rejected: the whole test frame gets no faster than 2.5 ms at 4K, which is 0.1 ms better than one thread, and it needs three more threads. |

## Chosen solution

`InterfaceBuffer` allocates one buffer with `glBufferStorage`, keeps it mapped, and uses it in three parts
in turn. A fence follows the transfer from each part. Before a part is written again, the client thread
waits for that part's fence, so pixels are never overwritten while the GPU may still read them. With three
parts it waits only if the GPU is three frames behind.

- **No persistent mapping** (needs OpenGL 4.4 or the driver function, so never on macOS): the old
  path is used unchanged. The same happens if mapping fails.
- **Resize:** the buffer is replaced when the number of pixels changes. OpenGL keeps the old one alive
  until pending transfers finish.
- **Plugin restart:** the buffer and its fences are deleted on shutdown and created again on start.

Cost: 100 MB of buffer memory at 4K, 25 MB at 1080p. The driver also keeps several copies when a buffer is
reallocated every frame, but how many was not measured.

## Measurements

Real hardware: NVIDIA RTX 4090. 16 rounds of 240 frames per variant, median ms and a 95% t interval over rounds.
From the [offscreen GPU benchmark](../../benchmarks/gpu/README.md), which does nothing but upload. It times the
plugin's own `InterfaceBuffer` class.

| Size | | Upstream | Persistent | Speedup | Fallback |
|---|---|--:|--:|--:|--:|
| 3840x2160 | client thread | 4.314 | 2.659 | 1.60x (1.54 to 1.66) | 4.318 |
| 3840x2160 | whole test frame | 4.365 | 2.688 | 1.60x (1.54 to 1.65) | 4.363 |
| 1920x1080 | client thread | 1.061 | 0.397 | 2.60x (2.51 to 2.70) | 1.048 |
| 1920x1080 | whole test frame | 1.097 | 0.511 | 2.10x (2.06 to 2.15) | 1.084 |

The fallback costs the same as upstream: both intervals include 1.

The file also holds a `gpu_ms` column for the uploads. It includes time the GPU spends waiting for the
copy on the CPU, so it is not a saving in GPU work. `outputs_identical` is false in both files because of the
rejected scene variants. Every interface upload matched.

## Correctness

The benchmark uses the plugin's class. Before timing it runs, with persistent mapping and with the
fallback, twelve frames in a row without waiting for the GPU at each of six sizes, then restarts the buffer
and does it again. Every frame goes to its own texture, and all textures are compared with their pixels.
This passes on the RTX 4090 and with software rendering.

Software rendering finishes each transfer at once, so it cannot show a missing fence: the check still passed
there with the fences deliberately removed. Only the run on the real GPU exercises them. That run used the
correct fences, and nobody has shown that the check fails on a real GPU without them.

The wiring in `GpuPlugin` compiles but has not run in a client.

## Limitations

- The saving in a real frame may differ. There, the GPU also draws the scene.
- AMD, Intel and Linux drivers were not measured.
