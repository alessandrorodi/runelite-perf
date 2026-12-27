# Removing tags from text

**Status:** in review
**Baseline:** `main` at `7529ad0f`, where the code changed here is the same as in upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [warm](../../benchmarks/results/menu-tags.md) ([JSON](../../benchmarks/results/menu-tags.json)), [fresh JVM](../../benchmarks/results/menu-tags-warmup.md) ([JSON](../../benchmarks/results/menu-tags-warmup.json))

## Bottleneck

`Text.removeTags` strips `<col=ff0000>` and similar from game text with a regular expression. It is called in about 90 places. The menu entry swapper calls it for the option and the target of every menu entry in every client tick, so 50 times per second, whether or not anything is swapped. With 102 entries under the mouse the whole swapper took about 40 µs per tick, in a one-off test outside the lab.

## Alternatives

| Approach | Result |
|---|---|
| Return early if the text has no `<`, and use the regular expression otherwise | Not measured: most targets have a tag, so it would leave about half of the work |
| Keep the result for each text | Rejected without a test: it needs memory and a limit, and a lookup is not much faster than looking for `<` |
| Look for `<` and the next `>` | Chosen |

## Chosen solution

The method finds each `<` and the next `>` with `indexOf`, and copies what is between the tags. Text without tags is returned as it is, as before.

## Measurements

The options and targets of a menu, with no tag, one tag or three tags each.

Java 17, 5 JVMs per version.

| Menu entries | Baseline | Candidate | Speedup | 95% interval | Allocated |
|--:|--:|--:|--:|--:|--:|
| 100 | 19.6 µs | 3.8 µs | 5.1x | 4.3 to 6.0 | 59.1 to 10.1 KB |
| 14 | 2.5 µs | 0.56 µs | 4.5x | 3.9 to 5.1 | 8.3 to 1.4 KB |

In the first 4 seconds of a fresh JVM, all 12 windows are faster, by 4.3x to 7.0x.

## Correctness

All 54 output digests of the core slice are identical, including a new one for menu texts. A new planted bug, which removes only the first tag, checks that the workload notices missing tags.

A new test compares 100,000 random texts, made of tags, single brackets, line breaks and other special characters, with the regular expression.

## Limitations

- These are synthetic, offline measurements. They do not establish in-game FPS.
- The whole saving is a few hundredths of a millisecond per client tick, and only with a large menu. With an ordinary menu of 14 entries it is a few microseconds.
- The rest of the menu entry swapper is unchanged.
