# Home hover animation

The v0.5.9 home screen uses nine pre-rendered PNG frames for each button shape.
Only buttons transitioning into or out of hover draw an extra texture. There are no
runtime Gaussian blur passes, shaders, framebuffer copies, or continuous idle effects.

Timing:
- Hover in: ~160 ms
- Hover out: ~190 ms
- Frame delta is clamped to 50 ms to avoid jumps after stalls

This keeps the Lunar-like sliding sheen while minimizing GPU work on Intel HD 5500.
