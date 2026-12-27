# Upload less of the interface each frame

**Status:** rejected for now. Needs GPU hardware to reconsider.
**Baseline:** runelite/runelite `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [JSON](../../benchmarks/results/2026-12-27-interface-upload.json)

## Bottleneck

`GpuPlugin.prepareInterfaceTexture` copies the whole interface to the GPU every frame, even if nothing changed.

## Alternatives

JMH on a 4-core cloud VM, OpenJDK 11, into ordinary off-heap memory. Mean and 99.9% confidence interval, in µs.

| Approach | 1920x1080 | 3840x2160 |
|---|---|---|
| Copy everything (today) | 671 ± 106 | 2,847 ± 333 |
| Copy changed rows, nothing changed | 625 ± 101 | 2,887 ± 510 |
| Copy changed rows, a quarter changed | 796 ± 96 | 3,829 ± 789 |
| Copy changed rows, all changed | 1,152 ± 208 | 11,134 ± 1,020 |
| Copy everything on 2 threads | 567 ± 59 | 1,838 ± 172 |
| Copy everything on 4 threads | 316 ± 45 | 1,379 ± 84 |

## Why it was rejected

- **No change signal.** The game client draws into the pixel array directly, and the API does not report when it does. Tracking overlays alone would miss those writes and show a stale interface.
- **Comparing pixels saves no CPU time.** Finding that nothing changed costs as much as copying everything. Any gain would have to come from the skipped GPU transfer, which this machine cannot measure.
- **Copying on several threads works,** but it saves about 0.4 ms at 1080p and 1.5 ms at 4K while occupying four cores. Whether that holds for memory mapped by a graphics driver is unknown.

## Limitations

An earlier, shorter run measured about 6 ms for the 4K copy with very wide error bars. This run replaces it.
