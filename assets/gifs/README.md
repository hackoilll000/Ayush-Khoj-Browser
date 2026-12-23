# GIF Demonstrations Directory

> **Honest Status:** Screen-recording tools and Android emulators are not available in this cloud environment. Record short 5–10 second clips on a real Android device or local emulator and convert them to optimized GIFs using the commands below.

## Recommended Feature GIFs
1. `theme-switching.gif` — Live switching between Obsidian Electrical, AI Studio Emerald, and Mint Palm in Customization Studio
2. `ghost-mode-toggle.gif` — Switching between Normal mode and Zero-Trace Ghost Mode
3. `thumb-zone-media-pill.gif` — Using the thumb-zone search bar and Floating Media Control Pill (`1× → 1.5×`)

## FFmpeg Conversion Recipe (High Quality, Small Size)

```bash
ffmpeg -i input.mp4 -vf "fps=12,scale=360:-1:flags=lanczos,split[s0][s1];[s0]palettegen[p];[s1][p]paletteuse" -loop 0 assets/gifs/theme-switching.gif
```
