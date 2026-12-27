# Results page

`python3 site/build.py` turns `catalog.json` and the lab's result files into `site/dist/index.html`.

To add a merged change:

1. Commit the JSON and Markdown that `./lab compare --out` wrote to `benchmarks/results/`.
2. Add an entry to `merged` in `catalog.json`. List the benchmarks to show, including any that did not improve.

```json
{
  "title": "Clickbox outlines",
  "pr": 10,
  "what": "What was slow and what changed, in one or two sentences.",
  "per": "10 clickboxes",
  "runs": [
    { "results": "clickbox-union.json", "benchmarks": { "Clickboxes.run[count=10,faces=200]": "200 faces" } }
  ],
  "limits": "When it does not help.",
  "writeup": "docs/experiments/clickbox-union.md"
}
```

`combined` lists the result files of one upstream-against-main run, as `{ "results": ["file.json"] }`. The Performance lab workflow produces them after every merge.

Numbers are never typed into the catalog's `merged` or `combined` entries. The build reads them from the result files.
