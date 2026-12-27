# Screenshots: save them on their own thread

**Status:** in review
**Baseline:** `main` at `aa1e202`, where these classes are the same as upstream
**Result files:** [raw fixture samples](../../benchmarks/results/screenshot-thread-fixture.txt)

## Bottleneck

A screenshot is encoded as a PNG on the one background thread which nearly all plugins and many client services share. Encoding takes 0.2 s at 1920x1080 and 0.7 to 1 s at 3840x2160. Until it is done, everything else on that thread waits, such as config saves, timers and price updates. The scouting screenshot of the raids plugin was even encoded and written to disk on the client thread, which stops the game meanwhile.

## Chosen solution

Screenshots are saved on a thread of their own, in the order they were taken. The thread only starts with the first screenshot. The image is still captured at the same point of the same frame.

Closing the client could wait for screenshots by accident, when another plugin waited for a task on the shared thread. Now it always waits for them explicitly, within the existing limit of 10 s.

## Measurements

Java 17, 3 fresh JVMs per version with 4 screenshots each, median and range.

| Wait of another background task | Before | After |
|---|--:|--:|
| 1920x1080 | 191 ms (177 to 219) | 0.24 ms (0.11 to 5.8) |
| 3840x2160 | 761 ms (716 to 970) | 0.20 ms (0.08 to 0.98) |

The time until a screenshot is saved does not change.

## Correctness

- A test blocks the saving of a screenshot, and checks that drawing goes on, that two screenshots are both saved, and that closing the client waits for them.
- The date shown on the report button is still restored after the screenshot was saved.

## Limitations

- `ScreenshotTaken` is now posted on the new thread. No core plugin subscribes to it. It was never posted on the client thread, except for the raids screenshot.
- With the GPU plugin, reading the image back and flipping it still happens on the client thread.
- Measured in a fixture, not in a running client.
