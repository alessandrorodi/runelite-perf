# RuneLite performance lab

Compares any two RuneLite versions on one machine. It depends on nothing else in this repository.

```sh
./lab verify  --baseline <ref> --candidate <ref>    # do both produce identical output?
./lab compare --baseline <ref> --candidate <ref>    # verify, then time both
./lab aa      --baseline <ref>                      # how noisy is this machine?
./lab measure --baseline <ref>                      # time one version
./lab selftest --baseline <ref>                     # does verify catch planted bugs?
```

A ref is a commit, tag or branch of upstream RuneLite. For another repository, put its path or URL in front with `#`:

```sh
./lab compare --baseline runelite-parent-1.13.10 --candidate ../#exp/my-topic --only 'Clickboxes'
```

| Option | Effect |
|---|---|
| `--only REGEX` | Run matching benchmarks. The full set takes about 40 minutes per comparison. |
| `--slice core\|client` | `core` (default) builds in seconds from Maven Central. `client` compiles the whole client, which plugin startup, the overlay renderer, settings and GPU upload need. It also downloads from repo.runelite.net. |
| `--profile smoke\|standard\|full` | 1, 5 or 10 JVMs per version |
| `--rounds N` | Override the number of JVMs per version |
| `--param plugins=500` | Override a workload size |
| `--out PATH` | Write `PATH.json` and `PATH.md` |
| `--java 11` | Major version or path of the Java to measure on |
| `--warmup` | Time a fresh JVM from its first call, in steps of 0.1 seconds or one call, whichever is longer. A change can win once it is compiled and still lose for the first seconds. |
| `--fail-on-regression` | Exit with an error if anything is slower |

The lab runs on Java 17, because RuneLite's launcher installs that on nearly every platform. Every report names the Java it ran on. Choose with `--java 11`, a path, or `LAB_JAVA`.

Run one lab command at a time per checkout. Two at once would share the work folder and disturb each other's timings.

**It compiles and runs code from the refs you name.** Compare only versions you trust.

[BENCHMARKS.md](../BENCHMARKS.md) explains the method and how to read a report. [ARCHITECTURE.md](../ARCHITECTURE.md#the-lab) explains the code.

## Adding a workload

1. Write a method in `workload/` that returns a `Workload`. It must be deterministic and return every result, not a count. Its inputs must change between steps, or a cache that never refreshes will pass.
2. Add it to `verify/Digests.java`.
3. Add a class in `bench/`, with sizes as `@Param` fields.
4. If it needs a new RuneLite class, list that class in `slices/core.txt`. If it needs most of the client, put the workload under `src/client` instead.
5. Break the RuneLite code on purpose and save the change as a patch in `selftest/<slice>/`. `./lab selftest` must report it as caught.
