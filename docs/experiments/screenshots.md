# Screenshots: save and read them in the background

**Status:** in review
**Baseline:** `main` at `aa1e202`, where these classes are the same as upstream
**Result files:** raw fixture samples for [saving](../../benchmarks/results/screenshot-thread-fixture.txt) and [reading](../../benchmarks/results/screenshot-readback-software.txt)

## Bottleneck

A screenshot is encoded as a PNG on the one background thread which nearly all plugins and many client services share. Encoding takes 0.2 s at 1920x1080 and 0.7 to 1 s at 3840x2160. Until it is done, everything else on that thread waits, such as config saves, timers and price updates. The scouting screenshot of the raids plugin was even encoded and written to disk on the client thread, which stops the game meanwhile.

With the GPU plugin, the client thread also waits until the GPU has drawn the frame, copies it, and flips it. That is a stutter at the moment of a level up or a drop.

## Chosen solution

Screenshots are saved on a thread of their own, in the order they were taken. The thread only starts with the first screenshot. The image is still captured at the same point of the same frame.

With the GPU plugin, the GPU copies the frame to a buffer right after it was drawn, at the same point as before. The following frames only check whether the copy is done. The image is then created and flipped on the screenshot thread. Plugins which use `requestNextFrameListener` still get their image immediately, because they may depend on that. The new `requestNextFrameImage` is for those which don't, and works with any renderer.

Closing the client could wait for screenshots by accident, when another plugin waited for a task on the shared thread. Now it always waits for them explicitly, within the existing limit of 10 s.

## Measurements

Java 17, 3 fresh JVMs per version with 4 screenshots each, median and range.

| Wait of another background task | Before | After |
|---|--:|--:|
| 1920x1080 | 191 ms (177 to 219) | 0.24 ms (0.11 to 5.8) |
| 3840x2160 | 761 ms (716 to 970) | 0.20 ms (0.08 to 0.98) |

The time until a screenshot is saved does not change.

Time on the client thread to read a frame, Java 17, software rendering, first screenshot of 5 fresh JVMs per version:

| Resolution | Before | After, frame of the screenshot | After, longest later frame |
|---|--:|--:|--:|
| 1920x1080 | 11.9 ms (11.3 to 12.6) | 7.8 ms (6.4 to 8.5) | 2.6 ms (up to 3.6) |
| 3840x2160 | 51.7 ms (50.6 to 70.1) | 22.1 ms (21.5 to 27.1) | 2.5 ms (up to 3.4) |

These are not GPU measurements. Software rendering does the copy on the client thread, and there is no GPU to wait for. The benchmark in `benchmarks/gpu` now covers both ways, for a run on real hardware.

## Correctness

- A test blocks the saving of a screenshot, and checks that drawing goes on, that two screenshots are both saved, and that closing the client waits for them.
- `benchmarks/gpu` reads frames in both ways, several in a row, with odd sizes, and stops while images are still being read. All pixels are equal in software rendering. It caught four of four planted bugs: rows not flipped, a buffer freed too early, images lost when the plugin stops, and the wrong frame.
- The date shown on the report button is still restored after the screenshot was saved.

## Limitations

- `ScreenshotTaken` is now posted on the new thread. No core plugin subscribes to it. It was never posted on the client thread, except for the raids screenshot.
- The time saved on a real GPU is not measured yet.
- The changed parts of `GpuPlugin` have not run in a client. Try a screenshot, a resize and a plugin restart before any build is released.
- A screenshot requested in the last frames before the client closes can be lost, because no later frame completes it.
