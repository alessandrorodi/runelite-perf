# Accepted improvements

An entry appears here once a change is merged to `main` with:

- a lab comparison against a pinned upstream commit, with its raw JSON
- identical output digests
- an independent review
- an estimate of its effect on a whole frame or on startup, not just on the operation

| Change | Operation speedup | Estimated overall effect | Write-up |
|---|--:|--:|---|
| Panel backgrounds are blended directly ([#7](https://github.com/alessandrorodi/runelite-perf/pull/7)) | 1.9x to 2.1x with the GPU plugin on, 1.4x to 1.5x with it off | 0.5% to 1.1% of a 6.9 ms frame per panel | [Panel backgrounds](docs/experiments/overlay-panel-background.md) |
