# Startup: what was changed and what was rejected

**Status:** accepted, more in progress
**Baseline:** upstream `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [lab](../../benchmarks/results/startup-background.md), and raw fixture samples for the [manifest](../../benchmarks/results/startup-hub-manifest-fixture.txt) and [class loading](../../benchmarks/results/startup-class-preload-fixture.txt), in microseconds

All numbers below are from Java 17, which the RuneLite launcher installs on most machines. They are parts of startup, not a full launch.

## Bottleneck

Startup does most of its work on one thread, and that thread waits for things which could already be running:

- It downloads, verifies and parses the plugin hub manifest only after every core plugin has loaded, although the request depends on nothing but the configuration.
- It waits for the client config to download, and then loads every core plugin class itself.
- It loads the trusted certificates and seeds the first `SecureRandom` before the splash screen opens. On Windows the seeding lists the network adapters, which can take over a second.
- It then hashes every installed hub plugin to see which need a download, hashes each again right before loading it, and opens it, one file at a time.

## Chosen solution

- [#9](https://github.com/alessandrorodi/runelite-perf/pull/9) requests the manifest as soon as the configuration is loaded.
- [#13](https://github.com/alessandrorodi/runelite-perf/pull/13) loads core plugin classes on a background thread that starts with the client. Classes are never initialized there, so static initializers run where they did before. To find the classes cheaply, it lists only the classpath roots which contain the plugin package.
- Every added overlay rebuilds the overlay layers. The rebuild sorted each layer once per overlay in it, because it looped over the keys of a multimap with duplicates. It now sorts each layer once.
- The HTTP client is set up on its own thread while the splash screen opens, and background class loading starts before the wait for it. The certificates, the random number generator and its seed sources are unchanged.
- The first check of the hub plugin jars runs on four threads while the core plugins load. It keeps the bytes it hashed, and plugins are loaded from the bytes that were verified, so each file is opened once. The jars stay in memory in compressed form.
- Four threads open the hub plugins and then load their classes, following field, constructor and method types, without initializing them. Only the verified bytes are used.

## Measurements

The lab can't see either change. Its startup workload has no network and starts after the point where the background threads would. It reports no significant difference, and shows that nothing it covers got slower beyond its noise.

The gains come from a separate fixture: real injector, configuration and plugin loading, a mocked game client, a local fake hub, and a fresh JVM per sample with baseline and candidate alternating. Times are medians on one 4-core cloud VM, and the saving is the median of 12 pairs.

| Change | Simulated condition | Baseline | Candidate | Saving (95% interval) |
|---|---|--:|--:|--:|
| Manifest | 120 hub plugins, server delay 50 ms | 1606 ms | 1509 ms | 93 ms (73 to 115) |
| Manifest | 120 hub plugins, server delay 500 ms | 2045 ms | 1534 ms | 508 ms (465 to 584) |
| Class loading | no wait for the client config | 1583 ms | 1357 ms | 222 ms (202 to 271) |
| Class loading | 500 ms wait for the client config | 2146 ms | 1645 ms | 490 ms (441 to 511) |
| Overlay layers | adding 100 overlays | 25 ms | 11 ms | 14 ms (12 to 19) |
| Overlay layers | adding 300 overlays | 148 ms | 29 ms | 120 ms (110 to 128) |
| HTTP client | until the splash screen shows | 568 ms | 301 ms | 261 ms (253 to 289) |
| HTTP client | until the splash screen shows, seeding takes 1.5 s longer | 2076 ms | 288 ms | 1786 ms (1771 to 1815) |
| HTTP client | until both are done | 568 ms | 466 ms | 94 ms (87 to 123) |
| HTTP client | until both are done, seeding takes 1.5 s longer | 2076 ms | 1876 ms | 191 ms (179 to 216) |
| Hub plugin jars | 120 plugins, files open normally | 1426 ms | 1409 ms | 31 ms (-13 to 90), no measurable change |
| Hub plugin jars | 120 plugins, each jar open takes 10 ms longer | 5210 ms | 3956 ms | 1242 ms (1219 to 1292) |
| Loading from verified bytes | 120 plugins of 42 classes, files open normally | 3496 ms | 3400 ms | 75 ms (1 to 144) |
| Loading from verified bytes | the same, each jar open takes 10 ms longer | 6049 ms | 3440 ms | 2626 ms (2505 to 2736) |
| Hub plugin classes | 120 plugins of 42 classes, 4 cores | 3321 ms | 2928 ms | 480 ms (347 to 546) |
| Hub plugin classes | the same on 2 cores | 4471 ms | 4212 ms | 179 ms (98 to 310) |

The overlay rows are 10 pairs, compared against `main` ([raw samples](../../benchmarks/results/startup-overlay-layers-fixture.txt)). With only the core plugins the gain is too small to measure. It grows quickly with the number of overlays that hub plugins add.

The HTTP client rows run only those first steps, on a virtual display, with 14 pairs ([raw samples](../../benchmarks/results/startup-http-client-fixture.txt)). The splash screen shows much sooner, but startup itself gains little, because the first download still needs the finished client. An independent review also timed core plugin class loading, which now starts before the wait for the HTTP client. On 4 cores the splash screen showed 241 ms sooner and the classes were loaded 189 ms sooner.

The jar rows compare against the manifest change alone ([raw samples](../../benchmarks/results/startup-hub-jars-fixture.txt)). The 10 ms is a simulation of a machine where opening files is slow, for example because a virus scanner checks them. It assumes that several files can be opened at once without slowing each other down, which was not checked on such a machine.

The verified bytes rows compare against the background check alone, use larger synthetic plugins and also start them ([raw samples](../../benchmarks/results/startup-hub-memory-fixture.txt)). At normal speed, an independent review measured 222 ms (123 to 379) on 4 cores and nothing conclusive on 2.

The class rows compare against loading from verified bytes ([raw samples](../../benchmarks/results/startup-hub-classes-fixture.txt)). The class count per plugin is a guess, and the saving grows with it. An independent review with a 768 MB heap measured 484 ms (290 to 541) on 4 cores and 246 ms (50 to 423) on 2.

An independent review with its own fixture measured a smaller gain for class loading, 254 ms without a wait and 289 ms with one, on 4 cores. Expect 0.25 to 0.3 s. The manifest saving is bounded by how long the manifest takes to arrive.

## Rejected

| Idea | Result | Why |
|---|---|---|
| Faster classpath scan alone | 55 to 75 ms on Java 11, although the scan itself took about 370 ms less | The classes it no longer loads are loaded later in startup instead |
| Item variation lookup on arrays | 18 ms (9 to 44) on Java 11 | Too small for the added code |
| Class data sharing archive | On Java 17, 298 ms (273 to 306) off creating the core plugins and 157 ms (126 to 192) off starting them | Not something this repository can turn on. It needs a JVM flag from the launcher and a 49 MB archive rebuilt for each version. A dynamic archive does not cover hub plugins, which have their own class loaders |
| Pack class files into a jar for development builds | No measurable change in starting core plugins, 20 ms (-1 to 70). With 1 ms added to each class file open, starting them takes 193 ms longer (163 to 212) and creating them 994 ms longer | Slow class file opens only affect development builds. Released clients load classes from jars ([raw samples](../../benchmarks/results/startup-class-files-and-cds-fixture.txt), 12 pairs) |
| Load the classes which core plugins need to start in the background | 90 ms (9 to 115) if every class were already loaded, 12 ms (-29 to 95) for client classes alone | Starting core plugins is not dominated by class loading, and a list of classes would have to be maintained |
| Windows' own random number generator for HTTPS | Not tried | It would skip the slow seeding, but it changes the source of randomness |
| Also do the second check and the opening of hub jars ahead of time | 3.6 s instead of 1.2 s with slow file opens | Replaced by loading plugins from the bytes that were verified |

## Correctness

- All 60 lab outputs are identical to `main` without these changes.
- The set of loaded plugins and the default settings are identical in the fixture.
- Signature and hash checks are unchanged, and download errors surface at the same point.
- Every one of the 19,033 entries of 63 library jars had the same contents and URL as with Java's own class loader.
- New tests cover single use and errors of the prefetched manifest, plugin discovery, and that background loading never runs a static initializer.

## Limitations

- Real manifest latency and real download waits were not measured.
- On 2 cores the reviewer could not show a gain from class loading.
- On 2 cores the splash screen shows 171 ms sooner and core plugin classes are loaded 94 ms sooner, but the HTTP client may be ready slightly later (41 ms, inconclusive).
- Keeping the jars in memory costs heap equal to their size, 32 MB for the 120 plugins of one real installation.
- A hub plugin which casts a resource connection to `JarURLConnection`, or relies on a `Class-Path` in its manifest, would break. `new URL(resource, "/a.txt")` throws `MalformedURLException`. No real hub plugin was tried.
- The fixture is not part of the lab yet.
