Median of the per-round medians, in ns per input face.

| Mode | Faces per model / textured | upstream | staged | portable | pin | copy | unchecked | ceiling |
|---|---|--:|--:|--:|--:|--:|--:|--:|
| temp | 60/0.0 | 24.4 | 12.3 | 19.7 | 17.9 | 17.8 | 19.8 | 10.4 |
| temp | 500/0.0 | 25.4 | 17.5 | 13.3 | 12.7 | 14.2 | 12.9 | 10.9 |
| temp | 500/0.2 | 33.0 | 22.3 | 18.8 | 22.0 | 19.5 | 17.8 | 18.2 |
| temp | 3000/0.0 | 31.4 | 16.4 | 12.2 | 12.0 | 16.8 | 10.8 | 11.0 |
| priority | 60/0.0 | 39.3 | 21.7 | 31.7 | 32.5 | 30.0 | 29.4 | 22.4 |
| priority | 500/0.0 | 36.5 | 22.3 | 22.3 | 24.1 | 23.5 | 21.2 | 20.8 |
| priority | 500/0.2 | 41.5 | 36.9 | 26.3 | 28.3 | 29.1 | 26.4 | 24.6 |
| priority | 3000/0.0 | 33.8 | 27.4 | 23.1 | 23.3 | 23.0 | 23.2 | 21.3 |

Speedup, above 1 means the second one is faster. 95% interval over rounds.

| Mode | Faces / textured | upstream to staged Java | upstream to Rust (pin) | staged Java to Rust (pin) | staged Java to ceiling |
|---|---|--:|--:|--:|--:|
| temp | 60/0.0 | 1.95x (1.72 to 2.20) | 1.29x (1.07 to 1.56) | 0.66x (0.61 to 0.72) | 1.18x (1.09 to 1.28) |
| temp | 500/0.0 | 1.50x (1.38 to 1.63) | 1.96x (1.86 to 2.08) | 1.31x (1.17 to 1.46) | 1.47x (1.17 to 1.85) |
| temp | 500/0.2 | 1.63x (1.27 to 2.08) | 1.82x (1.32 to 2.50) | 1.12x (0.94 to 1.34) | 1.27x (1.19 to 1.35) |
| temp | 3000/0.0 | 1.82x (1.70 to 1.94) | 2.49x (2.35 to 2.63) | 1.37x (1.25 to 1.50) | 1.46x (1.25 to 1.70) |
| priority | 60/0.0 | 1.83x (1.61 to 2.07) | 1.20x (1.12 to 1.29) | 0.66x (0.61 to 0.71) | 0.92x (0.81 to 1.05) |
| priority | 500/0.0 | 1.57x (1.43 to 1.73) | 1.46x (1.37 to 1.56) | 0.93x (0.88 to 0.99) | 1.08x (1.01 to 1.15) |
| priority | 500/0.2 | 0.82x (0.36 to 1.86) | 1.43x (1.35 to 1.50) | 1.74x (0.77 to 3.92) | 1.98x (0.86 to 4.57) |
| priority | 3000/0.0 | 1.25x (1.06 to 1.48) | 1.52x (1.25 to 1.85) | 1.21x (1.03 to 1.43) | 1.32x (1.23 to 1.42) |

- `emptyCall`: median 9 ns per call (9 to 10)
- `modelCall`: median 629 ns per call (622 to 721)
