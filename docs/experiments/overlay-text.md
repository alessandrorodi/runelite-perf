# Overlay text

**Status:** accepted
**Baseline:** `64d8bdb7`, `main` with the [shape changes](shape-rasterizer.md) of #56
**Result file:** [overlay-text.md](../../benchmarks/results/overlay-text.md) ([JSON](../../benchmarks/results/overlay-text.json))

## Bottleneck

Text on overlays is drawn twice for a shadow, or five times for an outline. Java2D looks up the font, lays out the string and blends its letters each time. A string of 19 characters takes about 1.9 µs with a shadow and 4.6 µs with an outline.

## Alternatives

| Approach | Result |
|---|---|
| Keep an image of each string | Rejected earlier: 2.0 to 1.8 µs with a shadow, and timers need a new image all the time |
| Keep the rows of pixels of each letter | 1.25x with a shadow |
| Keep the position of each pixel of each letter | Chosen: 1.9 to 0.7 µs with a shadow, 4.6 to 1.4 µs with an outline |

These are single timings of a prototype without antialiasing, on Java 17.

## Chosen solution

The letters of the RuneScape fonts consist of whole pixels, also when antialiasing is on. `TextRasterizer` takes the pixels of the 95 printable ASCII characters from Java2D once per font, and blends them directly into the image. It draws the shadow or outline and the text in one step.

A font is checked before it is used. If a letter has a partially covered pixel, or if all letters in one string don't give the same pixels as Java2D, the font is left to Java2D. So are other characters, scaled or rotated graphics, and text with other rendering hints.

Loading a font took up to 13 ms in a new JVM. It is therefore done on a background thread, after the font was used 50 times. Fonts are recognized by identity, because two fonts from different files can be equal. The letters of 16 fonts are kept.

## Measurements

Java 17, 5 JVMs per version, 4 panels with 6 lines:

| Panels | Text | Baseline | Candidate | Speedup | 95% interval |
|---|---|--:|--:|--:|--:|
| GPU plugin on | same | 200.8 µs | 151.6 µs | 1.33x | 1.22 to 1.44 |
| GPU plugin on | 1 panel changes | 202.9 µs | 146.2 µs | 1.39x | 1.37 to 1.40 |
| GPU plugin off | same | 208.9 µs | 167.7 µs | 1.25x | 1.21 to 1.28 |
| GPU plugin off | 1 panel changes | 208.4 µs | 170.4 µs | 1.22x | 1.18 to 1.27 |

These were measured before the loading moved to the background, which does not change the drawing. In a profile, about 70% of what is left is the background of the panels.

## Correctness

`TextRasterizerTest` compares random strings with Java2D: 7 fonts, 3 image types, any color and alpha, clips, translations, with and without antialiasing. It found no difference in 60,000 strings on each of Java 11 and 17. Planted bugs in the clip, the image width, the drawing order, the drawn area and the checks of fonts and hints are caught.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- Overlay fonts which are not made of whole pixels gain nothing.
- Only text with a shadow or outline that goes through `TextComponent` or `OverlayUtil.renderTextLocation` is faster. Some plugins draw text on their own.
