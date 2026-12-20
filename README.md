# Ayush Khoj Browser (`AetherBrowse`)

**Built by Ayush Mondal — Class 9th**  
**Package ID:** `com.ayushkhoj.browser` · **Repo:** `Ayush-Khoj-Browser`  
**Copyright © 2026 Ayush Mondal. All Rights Reserved.**

> Ultra-clean, privacy-first, high-speed Android Search Browser designed to fix the bloat, clutter, tracking, and AI-slop problems found across modern web browsers.

## Problems Solved Across Modern Browsers
| Browser Category | Common Problem | Ayush Khoj Solution |
|---|---|---|
| Heavy Legacy Browsers | High RAM usage, telemetry, AI overview clutter | Intelligent Sleeping Tabs, zero telemetry, optional **AI Content Filter (BETA)** |
| Rigid Mobile Browsers | Limited customization & locked search choices | **23+ Search Engines**, custom `%s` engines, full **Customization Studio** |
| Cluttered Search UIs | Rewards/crypto bloat & busy home screens | Pure distraction-free centered search command center |
| Slower Multi-Tab Apps | Laggy tab switching & lost logins | Hardware-accelerated rendering, DNS prefetch, **Unified Session & OAuth 2.0 Persistence** |
| Complex Power Apps | Steep learning curve & hard menus | Effortless gesture dock, floating pill toolbar, clean Settings-only customization |

## Key Features
- **First-Launch Onboarding & Full Engine Choice:** Pick from **23+ search engines** (DuckDuckGo, Google, Startpage, Perplexity, Kagi, Bing, Yahoo, Ecosia, Qwant, Mojeek, SearXNG, Yandex, Baidu, Wikipedia, YouTube, GitHub, Reddit, Stack Overflow, MDN, WolframAlpha, Internet Archive, Amazon, Play Store) for Normal and Ghost modes.
- **Unified Cookie & OAuth 2.0 Session Persistence:** Sign in once on YouTube, Google, Microsoft, or any website and stay signed in seamlessly when switching between search engines and across app restarts (isolated in Ghost Mode).
- **Stealth Onion Mode:** One-tap home/menu/shield toggle that masks WebRTC IP leaks, Geolocation, UTC timezone, CPU/RAM/platform/vendor/battery/connection/GPU/screen info, and User-Agent inside the browser — and automatically routes traffic through a local SOCKS5 onion proxy (`127.0.0.1:9050`) when reachable via `ProxyController`, with honest real-time status reporting.
- **Dual Corner Modes (Normal vs. Zero-Trace Ghost):** Top-left **Normal** mode keeps logins synced across all search engines; top-right **Ghost** mode activates Zero-Trace isolation (blocks JS cookies, `localStorage`, `sessionStorage`, `indexedDB`, `caches`, `sendBeacon`, `WebRTC`, GPS, USB/Bluetooth, form data, history, and screenshots via `FLAG_SECURE`).
- **4-Stage Interactive Onboarding:** Animated intro loader with synthesized startup chime, **UI Style & 8-Palette Theme Picker** (`Clean Discovery`, `Glass Luxury`, `Minimal Zen`, `Neon Cyber`), **Interactive Live Button Tour** with optional Auto-Play Demo, and an optional **TTS Voice Guide** (OFF by default).
- **Procedural Sound Effects Engine:** Zero-dependency PCM micro-sounds (`Crystal`, `Mechanical`, `Soft Zen`, or `Silent`) with volume control and haptics.
- **Original Hexagonal Aperture Brand Logo & 8 Flagship Themes:** `Obsidian Pro`, `Titanium Slate`, `Midnight Aurora`, `Minimalist Porcelain`, `Solar Sand`, `Sage & Cream`, `Cyber Amber`, and `Nord Frost`.
- **AI & Synthetic Content Filter `[BETA TESTING]`:** Optional filter suppressing web-search AI summary cards, known content-farm domains, and DOM-labeled synthetic blocks.
- **Local Security & Encryption:** Hardware-backed `AndroidKeyStore` AES-256-GCM Password Vault & Backup Encryption, PBKDF2-HMAC-SHA256, `cleartextTrafficPermitted="false"` (loopback-only exception for local MCP/proxy), Biometric App Lock, and one-tap **Burn Vault**.
- **On-Device MCP Bridge:** Loopback-only (`127.0.0.1`), OFF by default, 256-bit Bearer-token authenticated MCP server for connecting authorized local tools (Ghost tabs strictly excluded).
- **Power Suite:** Reader Mode + extractive Page Summarizer, Smart Forced Dark Mode, Split Screen, QR Code Scanner/Generator, Voice Search, Bookmarks (Netscape HTML Import/Export), History, Resumable Downloads with SHA-256 checksums, Userscripts, and Mobile DevTools.

## Build & Pre-Built APK
A verified debug APK is included at **`./AyushKhoj-v2.1.apk`** (and built by `.github/workflows/build-apk.yml`). To rebuild and run tests locally:
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

## Legal
See `LICENSE`, `COPYRIGHT.md`, and `NOTICE`. **Do not copy or redistribute without written permission from Ayush Mondal.**
