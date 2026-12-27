# Downloading plugin hub updates during startup

## Bottleneck

When installed hub plugins have updates, startup downloaded the new jars one at a time, and only after all core plugins had loaded. Every update cost at least one round trip to the server while nothing else happened.

## Chosen solution

The background threads that already read and check the installed jars now also download the ones that are missing or out of date, at most four at a time. That starts as soon as the manifest arrives, while the core plugins load. Installing or updating plugins later uses the same code.

## Measurements

Java 17, a 768 MB heap and fresh JVMs in alternating order. The fixture loads the real core plugins and 120 synthetic hub plugins of about 0.4 MB, from a local server that takes 50 ms to answer each request. It covers loading core and hub plugins and starting the hub plugins, not a full startup ([raw samples](../../benchmarks/results/startup-hub-updates-fixture.txt)). The saving is the median of the pairs, with a 95% interval. The lab has no plugin hub workload.

| Updates | Cores | Pairs | Baseline | Candidate | Saving |
|--:|--:|--:|--:|--:|--:|
| 20 | 4 | 12 | 3837 ms | 2798 ms | 1041 ms (984 to 1095) |
| 20 | 2 | 10 | 5123 ms | 3996 ms | 1075 ms (925 to 1198) |
| 5 | 4 | 10 | 3040 ms | 2714 ms | 320 ms (254 to 362) |
| 0 | 4 | 10 | 2831 ms | 2794 ms | 85 ms (-33 to 199), no measurable change |

Most launches have no updates, and those don't get faster. The saving is about 50 ms per update here, the same as the delay of the server.

## Correctness

- The manifest's signature, the hash of each download and the hash of the bytes a plugin is loaded from are all still checked.
- In the fixture, the same plugins loaded with and without the change, also when three of the downloads had the wrong contents. Each file was requested once.
- New tests cover wrong contents, a missing file, a connection which is cut off, and the limit of four downloads.
- The reviewer repeated the run with 20 updates and saw 1021 ms (812 to 1106) less over 8 pairs. Two clients which started together with the same plugins folder loaded all plugins in 16 of 16 runs.

## Limitations

- Bandwidth was not limited in the fixture. Large updates on a slow connection are limited by the connection, and gain less.
- The splash screen only shows the progress of downloads that are still running once the core plugins have loaded.
- Old plugin files are now deleted after the downloads instead of before.
- A download that fails while the core plugins load is not tried again until the next refresh or start. Before, the first try came a few seconds later.
