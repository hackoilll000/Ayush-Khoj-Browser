# Screenshot & Visual Showcase Guide — Ayush Khoj Browser (`v2.5.1`)

## 1. Studio-Edited UI & Feature Showcase (8 Store Cards)

Because this cloud workspace has no connected ADB device or streaming emulator access, **8 high-resolution (`1080×2280`) professionally edited UI & feature showcase renders** are generated deterministically by `scripts/generate_ui_showcase.py` using the app's real Kotlin color tokens, bundled **SIL OFL 1.1 `.ttf` fonts**, official adaptive app icon, and creator portrait:

| File | Showcase Focus |
|---|---|
| `assets/screenshots/01-home-liquid-glass.png` | Clean Discovery home screen, 4×2 speed dial, thumb-zone Liquid Glass omnibox & ergonomic bottom dock |
| `assets/screenshots/02-all-20-color-themes.png` | All **20 color presets** (14 Dark-Fused + 6 Light) with filter tabs & WCAG AA+ badges |
| `assets/screenshots/03-ui-styles-bento-glass.png` | All **8 Home Layouts** (`Minimal Zen`, `Botanical Bento`, `Liquid Glass`, etc.) & **10 Surface Design Styles** |
| `assets/screenshots/04-buttons-fonts-studio.png` | **Customizable Button Studio** (Pill/Squircle/Soft/Sharp, 48–60 dp) & **12 bundled SIL OFL fonts** + `.ttf/.otf` import |
| `assets/screenshots/05-browsing-liquid-top-media-pill.png` | Liquid Glass Top Bar over active webpage + thumb-zone **Floating Media Pill** (Mute + 1×–2× speed) |
| `assets/screenshots/06-privacy-downloads-profiles.png` | Smart **Safe-Download Threat Shield**, DoH/AES-256 stack & **4 Family Profiles** (`Default`, `Minor`, `Adult`, `Old / Senior`) |
| `assets/screenshots/07-tabs-devtools-offline-games.png` | Sleeping/Split tabs, Resumable SHA-256 download vault, DevTools Inspector & **5 Offline Arcade Mini-Games** |
| `assets/screenshots/08-about-creator-youtube.png` | **About Creator (`Ayush Mondal`)** screen with red **Subscribe on YouTube (`@trbfireops`)** button |

> **Important Exclusion Policy (Protected Modes):**  
> **Stealth Onion Mode** is **intentionally excluded** from all public screenshots and store graphics because screenshot-blocked / `FLAG_SECURE`-protected screens should not be captured or simulated as screenshots.

All 8 files are automatically synced into `fastlane/metadata/android/en-US/images/phoneScreenshots/`.

## 2. Regenerating the Showcase Assets
```bash
python3 scripts/generate_ui_showcase.py
```

## 3. Capturing Real Device Screenshots Later (Optional)
If you want to capture unedited device frames on a physical Android phone:
```bash
adb exec-out screencap -p > assets/screenshots/device-capture.png
```
Never capture personal emails, logins, or sensitive browsing history, and never attempt captures inside screenshot-protected modes.
