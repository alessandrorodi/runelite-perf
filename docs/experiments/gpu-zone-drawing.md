# Drawing opaque zones with less GPU and driver work

**Status:** rejected, nearest-first order deferred
**Baseline:** `188cf9ea33a66a2e47582f8c0ff746c28b57e7a9`
**Result files:** [2026-12-27-gpu-offscreen.json](../../benchmarks/results/2026-12-27-gpu-offscreen.json)

## Bottleneck

`Zone.renderOpaque` sets one uniform, binds one vertex array and issues one `glMultiDrawArrays` per zone.
The fragment shader converts HSL to RGB for every fragment, even when smooth banding, on by default,
multiplies the result by zero. The vertex shader does the same conversion for every vertex.

## Alternatives

Real hardware: NVIDIA RTX 4090, 4K, 2x MSAA. Upstream's zones and shaders on a generated scene of 1.3 to 4.2
million faces. Whole test frames, median ms, over three 4K scenes:

| Change | Upstream | Candidate | Verdict |
|---|--:|--:|---|
| No HSL conversion per fragment | 0.154 to 0.336 | 0.147 to 0.324 | At most 0.012 ms. Not worth a change. |
| Also a table for vertex colours | 0.154 to 0.336 | 0.151 to 0.328 | Nothing on top of the first |
| All zones in one `glMultiDrawArraysIndirect` | 0.154 to 0.336 | 0.146 to 0.377 | Rejected. GPU time rises 10 to 15%. |
| All of the above, nearest zones first | 0.154 to 0.336 | 0.121 to 0.234 | Deferred, see below |

Indirect drawing cuts the time to submit the draws by 3.9x to 14x, but that is 0.03 to 0.07 ms per frame. The
14x comes from a scene in which upstream's own time was unstable between rounds.

Nearest-first saves 0.03 to 0.10 ms, because hidden surfaces are rejected earlier. The real client chooses
the zone order and may already do this. It also changes the image where surfaces lie at equal depth: up to
6 of 33 million pixels, by up to 67 of 255.

## Conclusion

Drawing millions of opaque faces takes this GPU a third of a millisecond at most. Work on the zone draw path
cannot pay off on such hardware. The client-thread copy of the interface costs more than ten times as much.

## Limitations

A weak or integrated GPU could rank these differently, above all the fragment shader and the draw order. Faces
per zone are guesses. Transparent models and actors were not drawn.
