# Plugin work for each object when a region loads

**Status:** rejected, the gain is too small
**Baseline:** `main` at e50300f
**Result files:** [region-load-objects-fixture.txt](../../benchmarks/results/region-load-objects-fixture.txt)

## Bottleneck

The game posts one event for each object that appears when a region loads. Most core plugins that listen compare the object's id with a list. All of this happens on the client thread, in one go.

All core plugins on a stub client, 15,000 synthetic objects per load, fresh Java 17 JVMs:

| Region load | All handlers together, median and range |
|---|---|
| First after start | 31.6 ms (22.3 to 36.9) |
| Second | 10.7 ms (9.9 to 11.8) |
| Seventh | 5.9 ms (5.0 to 13.5) |
| Twelfth | 4.2 ms (4.1 to 7.6) |

The number of objects is an assumption. In single runs, the twelfth load took 1.9 ms with 4,000 objects and 7.9 ms with 30,000. The largest part belongs to the agility plugin, with 2.7 ms once warm, followed by herbiboars with 1.4 ms. Those two were timed one plugin at a time, which adds some overhead.

## Alternatives

- **One merged id set in the agility plugin.** It looks an id up in six sets. Checking a single bit set first saves 9 ms on the first load, 3 ms on the second and 1.5 ms once warm.
- **An index by id for all plugins.** Not built. It could save at most the 4 to 11 ms above, and every plugin would have to declare its ids.

## Result

Not merged. After the first load, the best simple change saves 1.5 to 3 ms, once per region load. Loading a region is a far longer pause than that.

## Limitations

- Reading object definitions, which the object markers plugin does in regions with marked objects, is not included. A stub returns them at once.
- Not measured in a real client.
