# Item search in the chatbox

**Status:** accepted
**Baseline:** `main` at 79d3290 (the class is unchanged from upstream)
**Result files:** [item-search-fixture.txt](../../benchmarks/results/item-search-fixture.txt)

## Bottleneck

The chatbox item search (used to pick a bank tag tab icon, and available to hub plugins) looked at the game's items from the start on every key press, on the client thread. For each item it read the definition, resolved notes and placeholders, and lowercased the name. It stops at 24 results, so common words were cheap, but a specific name went through all of the roughly 30,000 items. The game can't draw a frame during that time.

## Alternatives

- Search on another thread. Rejected: item definitions may only be read on the client thread.
- Keep the names after the search closes. Rejected: it holds a few MB for something rarely open, and the names have to be read again on another world anyway.
- Only split the scan over ticks. Every key press would still read all items again.

## Chosen solution

While the search is open, each item is read once and its lowercase name is kept. Reading and searching stop after 4 ms and continue in the next client tick (20 ms). When no search is running, the remaining items are read ahead the same way. Closing the search drops everything.

## Measurements

The real `ChatboxItemSearch` on a stub client with 30,000 synthetic items, typing "dragon platebody 7" one key at a time. Six fresh Java 17 JVMs per build in alternating order. Longest single client tick for a key press, in ms:

| | Before | After, typing at once | After, 25 ticks (0.5 s) before the first key |
|---|---|---|---|
| First search in a fresh JVM, worst key, median | 46.0 (44.1 to 52.9) | 4.4 (4.3 to 5.3) | 1.9 (1.8 to 4.3) |
| Second search | 17.2 (16.6 to 18.0) | 12.1 (10.6 to 14.9) | 0.9 (0.9 to 1.0) |
| Fourth search | 16.2 (15.4 to 16.5) | 4.1 (4.1 to 4.2) | 1.1 (1.0 to 2.1) |
| Keys over 5 ms, first search of 18 keys | 12 | 0 | 0 |

The 12 ms in the second search is a garbage collection: a logged run showed a 13.1 ms pause in that tick. With the half-second wait, the same collection falls into a tick before the first key (12.5 ms).

Where the cost moves:

- Opening the search now starts reading items. The opening tick goes from 10.8 to 20.7 ms the first time and from 0.2 to 4.2 ms later.
- While items are being read, ticks take about 4 ms each. A search that needs unread items finishes over several ticks. In this fixture that was at most 2, but a client that reads definitions more slowly needs more.
- Names and ids of all items stay in memory while the search is open.

## Correctness

- All 18 result lists are the same as before in every run.
- `ChatboxItemSearchTest` compares the shown items with the old algorithm on 2,000 random items with duplicates, notes, unknown items and shared icons. It also covers typing during a running search, changing worlds, closing and reopening, and searching again after an error.
- Different from before: the old results stay visible until the new ones are complete, usually the next tick, and a search still waiting when the chatbox closes no longer draws into it. The selection is cleared at once, as before.

## Limitations

- How fast the real client reads item definitions, and how many it keeps decoded, is not known. The fixture keeps 64. Real pauses can be shorter or longer.
- Not run in a real client.
