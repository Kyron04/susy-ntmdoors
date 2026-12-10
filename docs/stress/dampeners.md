# Cognitive Dampener stress test

Generated: 2026-12-10 18:10:16

Environment: Forge 1.12.2 dev server, flat world, 225 force-loaded chunks (test-only chunk-ticket mod), no players, no mobs, no weather, saves off, JDK 8.

| Mode | Dampeners | Chunks | Per chunk | Mean (ms) | P95 (ms) | Max (ms) | Mean TPS | Notes |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| baseline | 0 | 0 | 0 | 0.122 | 0.131 | 0.143 | 20 | no dampeners |
| single-chunk | 1 | 1 | 1 | 0.103 | 0.149 | 0.169 | 20 |  |
| single-chunk | 4 | 1 | 4 | 0.095 | 0.131 | 0.158 | 20 |  |
| single-chunk | 16 | 1 | 16 | 0.157 | 0.192 | 0.251 | 20 |  |
| single-chunk | 64 | 1 | 64 | 0.096 | 0.137 | 0.147 | 20 |  |
| single-chunk | 256 | 1 | 256 | 0.095 | 0.142 | 0.179 | 20 |  |
| single-chunk | 512 | 1 | 512 | 0.28 | 0.215 | 18.184 | 20 |  |
| single-chunk | 1024 | 1 | 1024 | 0.115 | 0.146 | 0.187 | 20 |  |
| single-chunk | 2048 | 1 | 2048 | 0.162 | 0.22 | 0.504 | 20 |  |
| single-chunk | 4096 | 1 | 4096 | 0.187 | 0.213 | 0.512 | 20 |  |
| single-chunk | 8192 | 1 | 8192 | 0.319 | 0.376 | 1.087 | 20 |  |
| single-chunk | 12288 | 1 | 12288 | 0.46 | 0.493 | 1.795 | 20 |  |
| single-chunk | 16384 | 1 | 16384 | 0.597 | 0.515 | 2.577 | 20 |  |
| single-chunk | 24576 | 1 | 24576 | 0.864 | 0.786 | 3.733 | 20 |  |
| single-chunk | 32768 | 1 | 32768 | 1.21 | 1.22 | 5.495 | 20 |  |
| single-chunk | 49152 | 1 | 49152 | 1.735 | 3.308 | 9.452 | 20 |  |
| single-chunk | 64512 | 1 | 64512 | 2.258 | 4.188 | 9.496 | 20 |  |
| control | 0 | 0 | 0 | 0.083 | 0.102 | 0.139 | 20 | after clearing |

The per-chunk controller scan is O(n^2) in the worst case, but the lowest-position early exit keeps the measured cost near-linear up to a full chunk.

## Result

A full chunk (64,512 dampeners) measured 2.258 ms mean, 4.188 ms p95 and 9.496 ms max; the post-clear control was 0.083 ms mean. One full chunk is not a lag risk on an otherwise idle server.

At that marginal cost, about 22.1 full chunks would consume the 50 ms mean tick budget; p95 and max will reach it sooner. That is roughly 11.9 full chunks for p95 and 5.3 full chunks for the worst-case max if the scans align. The max column is sensitive to GC and one-off stalls (see the 512 row); mean and p95 are the stable indicators.
