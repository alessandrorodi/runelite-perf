# runelite-perf

Performance research on [RuneLite](https://github.com/runelite/runelite), and a lab that benchmarks any two RuneLite versions against each other.

**This is an independent, unofficial project.** It is not affiliated with, endorsed by or approved by RuneLite or Jagex. It publishes source and measurements, not playable builds. If you want to play, use the [official client](https://runelite.net).

## What is here

- **The lab** in [`benchmarks/`](benchmarks/) builds two RuneLite refs, checks that they produce identical output, then times them alternately on the same machine. It runs offline on generated data and never starts a game client.
- **Optimizations** on `main`, each merged only after a lab comparison and an output check.
- **Results**, including experiments that failed, in [`benchmarks/results/`](benchmarks/results/) and [`docs/experiments/`](docs/experiments/).

## Try it

You need Linux or macOS, Git, Python 3.9 or later and a JDK (11 preferred).

```sh
cd benchmarks
./lab compare --baseline runelite-parent-1.13.9 --candidate master --only 'EventPost|TilePolys'
```

## What the numbers mean

The lab measures individual client-side operations on synthetic workloads. A 10x faster operation that takes 1% of a frame makes the frame about 0.9% faster. Nothing here is a claim about in-game FPS. See [BENCHMARKS.md](BENCHMARKS.md) for the method and its limits.

## Branches

| Branch | Contents |
|---|---|
| `master` | Unmodified upstream RuneLite, updated by fast-forward only |
| `main` | Upstream plus accepted optimizations, the lab and these documents |
| `exp/*` | Experiments under evaluation |

## More

[Roadmap](ROADMAP.md) · [Architecture](ARCHITECTURE.md) · [Accepted improvements](PERFORMANCE.md) · [Contributing](CONTRIBUTING.md) · [Changelog](CHANGELOG.md) · [Upstream's README](docs/upstream-README.md)

RuneLite is the work of its [contributors](https://github.com/runelite/runelite/graphs/contributors) and is licensed under the [BSD 2-Clause license](LICENSE), as is everything added here.
