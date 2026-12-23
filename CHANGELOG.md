# Changelog

All notable changes to **Ayush Khoj Browser (`com.ayushkhoj.browser`)** are documented in this file.

## [2.5.1] - 2026-12-22

### Added
- **Android 13+ Monochrome Adaptive Launcher Icon:** Added `ic_launcher_monochrome.xml` inside `mipmap-anydpi-v26` matching the brushed-titanium compass-prism emblem.
- **Complete Brand & Store Presentation Suite:** Added `assets/icons/`, `assets/branding/` (dark/light logos, transparent PNG, SVG mark, YouTube thumbnail), `assets/banners/project-banner.png`, `assets/promotional/social-preview-1280x640.png`, `assets/promotional/feature-graphic-1024x500.png`, and synced Fastlane icon/feature graphic.
- **Full Technical & Directory Documentation:** Added `PRIVACY.md`, `SUPPORT.md`, `FAQ.md`, `docs/INSTALLATION.md`, `docs/FEATURES.md`, `docs/BUILDING.md`, `docs/ARCHITECTURE.md`, `docs/PERMISSIONS.md`, `docs/DEMO_VIDEO_PLAN.md`, `docs/ORION_STORE_SUBMISSION.md`, `docs/DIRECTORY_SUBMISSION_GUIDES.md`, and `metadata/orion-store-entry.json`.

### Fixed
- **Safe APK Downloads & "Proceed Anyway":** Trusted HTTPS software/APK sources (GitHub & release CDNs, F-Droid, IzzyOnDroid, GitLab, Codeberg, SourceForge, APKMirror, APKPure, Uptodown, Google Play, etc., matched strictly by exact domain or `.domain` suffix) and normal HTTPS `.zip` archives no longer trigger false harmful-app warnings. Spoofed subdomains (`github.com.evil.xyz`), unencrypted `http://` installers, and unknown executables still warn, and tapping **Download Anyway / Proceed Anyway** now uses a short-lived bypass window and starts the download immediately with inferred MIME type.
- **Lazy WebGL Capability Probe:** Fixed `PerformanceAndGamingMonitor.PROBE_GRAPHICS_CAPABILITIES_SCRIPT` to use separate `<canvas>` elements for 2D/WebGL/WebGL2, immediately release temporary GL contexts via `WEBGL_lose_context`, and run lazily only when opening the **Performance Center**.

### Optimized
- Kept promotional branding assets outside `app/src/main/res/drawable/` so the APK remains lean (~25 MB debug universal APK).
- Bumped `versionCode` to `6` and `versionName` to `2.5.1` (`DEFAULT_USER_AGENT_TAG = "AyushKhoj/2.5.1"`).

## [2.5.0] - 2026-12-22

### Added
- **20 Balanced Color Palettes (Dark-Fused & Light):** Added Obsidian Electrical, AI Dev Terminal, Graphite Emerald, Carbon Volt Media, AI Studio Emerald, Porsche Cobalt, Cobalt Terracotta, Sage Paper Forest, Mint Palm, and Alabaster Cobalt — with **All / Dark / Light** filter chips in Customization Studio.
- **New Home & Surface Styles:** Added **Liquid Glass**, **Editorial Minimal**, **Glass Morph 2.0**, **Botanical Bento**, and **Metallic M3 Expressive** treatments with specular rim highlights and zero heavy blur over web/list content.
- **7 New Bundled Local Fonts (12 total):** Added `Outfit`, `DM Sans`, `Manrope`, `Sora`, `Lexend`, `Lora`, and `Fira Code` (SIL OFL 1.1), plus **Font Weight** (`Light`, `Regular`, `Medium`) and **Letter Spacing** controls.
- **Customizable Buttons & Live Preview:** Added button shape (`Pill`, `Squircle`, `Soft`, `Sharp`), style (`Filled`, `Tonal`, `Outlined`, `Liquid Glass`), and accessible height (`48–60 dp`) controls with live `AetherActionButton` preview.
- **Liquid Glass Floating Top Bar & Media Control Pill:** Added floating high-contrast address bar pill, thumb-zone **Floating Media Control Pill** (real Mute/Unmute & `1× / 1.25× / 1.5× / 2×` playback speed), **Thumb-Zone Anchored Controls**, **Emerald AI Accent Lining**, and **Restrict Blur to Floating Layers**.
- **Official YouTube Subscribe Card:** Added a red **Subscribe on YouTube** button (`@trbfireops`) in **About & Creator** using YouTube's official `?sub_confirmation=1` link.
- **Restored 4 User Profile Modes:** `Default` (unrestricted, 18+ OFF), `Minor` (locked 18+ Protection ON), `Adult` (toggleable 18+ Protection), and `Old / Senior` (enlarged UI scale & typography).
- **Documentation & Distribution Readiness:** Transformed `README.md` with Project File Explorer Raw View APK instructions, added `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, issue/PR templates, Fastlane metadata, centralized `metadata/app-metadata.json`, compatibility matrix, and SEO/social sharing guide.

### Fixed
- Fixed critical search/open-website/paste-link crash (`MutableContextWrapper` self-referential cycle causing `StackOverflowError` in `WebViewEngine.attachActivityContext`).
- Hardened `pasteAndGo()` clipboard handling, `submitOmnibox()` fallback, `secondaryTab` safe local access, and Omnibox IME/focus dismissal.
- Harmonized Ghost mode and status colors for strict WCAG AA+ contrast and cleaned up unused variables in `Theme.kt` and `InteractiveHomeMiniPreview.kt`.

## [2.4.0]
- Previous archived workspace APK (`AyushKhoj-v2.4.apk`). Preserved in repository root alongside v2.5.0 builds.
