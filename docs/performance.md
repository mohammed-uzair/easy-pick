# Performance

Startup and scrolling of a release-like build, with and without the baseline profile. **Measured on an emulator** (Pixel 10 Pro image, API 37, hardware graphics, 10 iterations each), so compare the two columns; they are not device figures.

| Measure | Without profile | With profile |
|---|---|---|
| Cold start, median time to initial display | 1041 ms | 890 ms |
| Route list scroll, frame CPU time P50 / P95 | 22.8 / 40.2 ms | 22.9 / 35.1 ms |
| Route list scroll, frame overrun P95 | 44.7 ms | 26.3 ms |
| Product list scroll, frame CPU time P50 / P95 | 25.1 / 50.8 ms | 24.3 / 37.9 ms |
| Product list scroll, frame overrun P95 | 63.9 ms | 30.0 ms |

The macrobenchmarks and the profile generator are in [`:baselineprofile`](../baselineprofile/src/main/kotlin/com/mohammeduzair/easypick/baselineprofile).
