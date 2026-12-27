# Instructions for coding agents

Read [CONTRIBUTING.md](CONTRIBUTING.md) and [BENCHMARKS.md](BENCHMARKS.md) first. In addition:

- Never start RuneLite, a launcher or any game client, including headless. Do not run `:client:run` or the `RuneLite` main class.
- Never push to `runelite/runelite` or open a pull request there. Set the base repository explicitly.
- `master` mirrors upstream. Do not commit to it.
- Quote a speedup only from a `./lab compare` run whose JSON is committed. Separate what was measured from what you expect.
- Nothing else should load the machine during a measurement.
- Do not claim in-game FPS from synthetic results.
- Do not skip, disable or weaken a test to make a change pass.
