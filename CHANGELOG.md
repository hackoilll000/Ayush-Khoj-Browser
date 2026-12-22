# Changelog

All notable changes to **Ayush Khoj Browser (`com.ayushkhoj.browser`)** are documented in this file.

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
