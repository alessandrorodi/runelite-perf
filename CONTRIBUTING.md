# Contributing

For RuneLite features and bugs, go to [upstream](https://github.com/runelite/runelite). This project takes performance work only.

## Proposing an optimization

1. Branch from `main` as `exp/<topic>`.
2. Find out how much the operation matters. If removing it entirely would save 1% of a frame, say so.
3. Add a workload if the lab does not cover the code, and commit that first so it can run against the baseline.
4. Compare your branch, from `benchmarks/`:
   ```sh
   ./lab compare --baseline upstream-commit --candidate ..#exp/my-topic --only 'MyBenchmark'
   ```
5. Copy `docs/experiments/TEMPLATE.md` and fill it in, including what did not work.
6. Open a pull request against `main` in this repository. GitHub suggests upstream as the base, so check it.

## What gets merged

- Behaviour stays the same: gameplay, rendering, timing, networking and the plugin API.
- Existing tests pass, and new code has tests of its own.
- The improvement is measured and worth its complexity. A tiny gain with intricate code is declined and recorded.
- Nothing weakens security, lowers visual quality, automates gameplay or adds telemetry.

Never include game assets, account details, logs from a real client or private plugin code.

Code follows upstream's style, which `./gradlew :buildAll` checks.
