# 1. Keep upstream on its own branch

`master` is an exact copy of upstream, moved only by fast-forward. Project work lives on `main`.

Comparisons need an untouched baseline, and `git diff master main` always shows exactly what this project changes. The cost is that upstream changes must be merged into `main` regularly.

Since 27 December 2026 `master` only moves to stable releases, and `main` merges each one with a merge commit. The merge base of the two is then the release that `main` is built on. [Merging upstream releases](../upstream-releases.md) has the steps.
