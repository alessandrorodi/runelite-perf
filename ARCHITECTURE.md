# Architecture

## Repository

The RuneLite modules (`runelite-client`, `runelite-api`, `cache` and the build plugins) are upstream's and keep upstream's layout, so its changes merge cleanly. Project files live beside them:

- `benchmarks/` is the lab, a separate Gradle build that the RuneLite build does not know about.
- `docs/decisions/` records choices that would be expensive to reverse.
- `docs/experiments/` has one write-up per optimization, accepted or rejected.

## The lab

```
lab                       fetches refs, builds variants, runs rounds, computes statistics
slices/                   which classes to extract from each ref
src/main/java/perflab/
  sim/                    stand-ins for game state: client, world, NPCs, models
  workload/               deterministic operations on RuneLite classes
  bench/                  JMH wrappers that time a workload
  verify/                 hashes workload output for the equivalence check
```

**A slice, not the whole client.** The lab copies the listed classes and follows their references. A build takes seconds, and a candidate can move or split classes without a change to the lab. The `client` slice takes everything, for code that cannot be cut out. It loads plugins but never starts them, and it never starts the client.

**Planted bugs.** `selftest/` holds patches that each break RuneLite in one way. The lab must notice every one. A benchmark whose output check misses a bug cannot support a speedup claim.

**Simulated state without mocks.** RuneLite's interfaces have hundreds of methods. Each `Sim` class implements the ones the workloads use, and the rest are generated to throw. The JIT inlines them like ordinary classes. A mocking library would dominate the timings.

**One workload, two uses.** The code that is timed is the code whose output is hashed.
