# Startup: what was changed and what was rejected

**Status:** accepted, more in progress
**Baseline:** upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [lab](../../benchmarks/results/startup-background.md), and raw fixture samples for the [manifest](../../benchmarks/results/startup-hub-manifest-fixture.txt) and [class loading](../../benchmarks/results/startup-class-preload-fixture.txt), in microseconds

All numbers below are from Java 17, which the RuneLite launcher installs on most machines. They are parts of startup, not a full launch.

## Bottleneck

Startup does most of its work on one thread, and that thread waits for things which could already be running:

- It downloads, verifies and parses the plugin hub manifest only after every core plugin has loaded, although the request depends on nothing but the configuration.
- It waits for the client config to download, and then loads every core plugin class itself.
- It then hashes every installed hub plugin to see which need a download, hashes each again right before loading it, and opens it, one file at a time.

## Chosen solution

- [#9](https://github.com/alessandrorodi/runelite-perf/pull/9) requests the manifest as soon as the configuration is loaded.
- [#13](https://github.com/alessandrorodi/runelite-perf/pull/13) loads core plugin classes on a background thread that starts with the client. Classes are never initialized there, so static initializers run where they did before. To find the classes cheaply, it lists only the classpath roots which contain the plugin package.
- Hub plugin jars are checked while the core plugins load, and the second check and the opening run on four threads. Every jar is still hashed right before it is opened, on the same thread. Plugins are still loaded one at a time and in the same order.
- The same threads then load the classes of the opened hub plugins, following field, constructor and method types, without initializing them.

## Measurements

The lab can't see either change. Its startup workload has no network and starts after the point where the background threads would. It reports no significant difference, and shows that nothing it covers got slower beyond its noise.

The gains come from a separate fixture: real injector, configuration and plugin loading, a mocked game client, a local fake hub, and a fresh JVM per sample with baseline and candidate alternating. Times are medians on one 4-core cloud VM, and the saving is the median of 12 pairs.

| Change | Simulated condition | Baseline | Candidate | Saving (95% interval) |
|---|---|--:|--:|--:|
| Manifest | 120 hub plugins, server delay 50 ms | 1606 ms | 1509 ms | 93 ms (73 to 115) |
| Manifest | 120 hub plugins, server delay 500 ms | 2045 ms | 1534 ms | 508 ms (465 to 584) |
| Class loading | no wait for the client config | 1583 ms | 1357 ms | 222 ms (202 to 271) |
| Class loading | 500 ms wait for the client config | 2146 ms | 1645 ms | 490 ms (441 to 511) |
| Hub plugin jars | 120 plugins, files open normally | 1508 ms | 1413 ms | 77 ms (42 to 115) |
| Hub plugin jars | 120 plugins, each jar open takes 10 ms longer | 5372 ms | 1802 ms | 3596 ms (3542 to 3626) |
| Hub plugin classes | 120 plugins of 42 classes, 4 cores | 3458 ms | 3114 ms | 318 ms (224 to 380) |
| Hub plugin classes | the same on 2 cores | 4649 ms | 4355 ms | 232 ms (170 to 470) |

The jar rows compare against the manifest change alone ([raw samples](../../benchmarks/results/startup-hub-jars-fixture.txt)). The class rows compare against the jar change, use larger synthetic plugins and also start them ([raw samples](../../benchmarks/results/startup-hub-classes-fixture.txt)). The 10 ms is a simulation of a machine where opening files is slow, for example because a virus scanner checks them. It assumes that several files can be opened at once without slowing each other down, which was not checked on such a machine.

An independent review with its own fixture measured a smaller gain for class loading, 254 ms without a wait and 289 ms with one, on 4 cores. Expect 0.25 to 0.3 s. The manifest saving is bounded by how long the manifest takes to arrive.

## Rejected

| Idea | Result | Why |
|---|---|---|
| Faster classpath scan alone | 55 to 75 ms on Java 11, although the scan itself took about 370 ms less | The classes it no longer loads are loaded later in startup instead |
| Item variation lookup on arrays | 18 ms (9 to 44) on Java 11 | Too small for the added code |
| Load the classes which core plugins need to start in the background | 90 ms (9 to 115) if every class were already loaded, 12 ms (-29 to 95) for client classes alone | Starting core plugins is not dominated by class loading, and a list of classes would have to be maintained |
| Class data sharing archive | No gain in 3 runs on Java 11 | Inconclusive, and needs launcher support |

## Correctness

- All 60 lab outputs are identical to `main` without these changes.
- The set of loaded plugins and the default settings are identical in the fixture.
- Signature and hash checks are unchanged, and download errors surface at the same point.
- New tests cover single use and errors of the prefetched manifest, plugin discovery, and that background loading never runs a static initializer.

## Limitations

- Real manifest latency and real download waits were not measured.
- On 2 cores the reviewer could not show a gain from class loading.
- The fixture is not part of the lab yet.
