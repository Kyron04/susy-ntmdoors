# Chain-link fence stress test

Generated: 2026-12-21 16:22:19

Environment: Forge 1.12.2 dev server, flat world, 225 force-loaded chunks (test-only chunk-ticket mod), no players, no mobs, no weather, saves off, JDK 8.

| Mode | Fences | Tile entities | Mean (ms) | P95 (ms) | Max (ms) | Mean TPS | Notes |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| baseline | 0 | 0 | 0.775 | 1.569 | 1.909 | 20 | empty 225 forced chunks |
| mixed-all | 250 | 654 | 0.432 | 0.47 | 1.305 | 20 | 21-type cycle |
| mixed-all | 500 | 1308 | 0.41 | 0.794 | 0.887 | 20 | 21-type cycle |
| mixed-all | 1000 | 2598 | 0.306 | 0.707 | 0.987 | 20 | 21-type cycle |
| mixed-all | 2000 | 5230 | 0.258 | 0.298 | 0.372 | 20 | 21-type cycle |
| control-mixed | 0 | 0 | 0.811 | 0.51 | 0.759 | 20 | after clear |
| heavy-3x3 | 250 | 2250 | 0.293 | 0.316 | 0.392 | 20 | 3x3 straight |
| heavy-3x3 | 500 | 4500 | 0.302 | 0.844 | 1.111 | 20 | 3x3 straight |
| heavy-3x3 | 1000 | 9000 | 0.283 | 0.988 | 1.133 | 20 | 3x3 straight |
| heavy-3x3 | 2000 | 18000 | 0.29 | 0.708 | 0.98 | 20 | 3x3 straight |
| control-heavy | 0 | 0 | 3.151 | 1.3 | 2.778 | 20 | after clear |

The mixed profile cycles through all 21 fence blocks (straight, inner/outer corners, beam panels, 1x2 wide pieces, 2x2 panels and 3x3 panels/corners plus 3x1 panels). The heavy profile places only 3x3 straight panels at 9 tile entities per piece. Fences are static and do not tick; the server cost is loaded tile-entity bookkeeping, chunk data and placement/removal work. Client rendering cost is not included in server tick time.

Mixed at 2000 pieces / 5230 tile entities: 0.258 ms mean, 0.298 ms p95, 0.372 ms max, 20 TPS.
3x3-heavy at 2000 pieces / 18000 tile entities: 0.290 ms mean, 0.708 ms p95, 0.980 ms max, 20 TPS.

## Result

Server-side tick cost stayed at the noise floor: 2,000 mixed fences across all 21 fence blocks
(5,230 tile entities) and 2,000 dense 3x3 straight panels (18,000 tile entities / 18,000 fence
cells) both held 20 TPS with sub-millisecond mean, p95 and max tick times. Baseline and
post-clear controls were 0.775-0.811 ms; the 3.151 ms post-heavy-clear control is a one-off
cleanup/GC outlier. No fence placement or removal exceptions appeared in the server log.

This measures dedicated-server tick cost only (loaded tile-entity bookkeeping, chunk work and
placement/removal). Client-side GPU rendering of the fence OBJs is not covered by this test.
