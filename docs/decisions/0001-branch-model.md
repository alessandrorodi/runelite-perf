# 1. Keep upstream on its own branch

`master` is an exact copy of upstream, moved only by fast-forward. Project work lives on `main`.

Comparisons need an untouched baseline, and `git diff master main` always shows exactly what this project changes. The cost is that upstream changes must be merged into `main` regularly.
