<div align="center">

# Ayush Khoj Browser (`AetherBrowse`)

**Fast, Privacy-First, Zero-Telemetry Android Web Browser Built with Kotlin & Jetpack Compose**

[![Version](https://img.shields.io/badge/version-2.5.0-0EA5E9?style=for-the-badge)](./CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--37)-34D399?style=for-the-badge&logo=android&logoColor=white)](#system-requirements--compatibility)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#technology-stack)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](#technology-stack)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-EF4444?style=for-the-badge)](./LICENSE)

<br />

[![Subscribe on YouTube](https://img.shields.io/badge/YouTube-Subscribe%20%40trbfireops-CC0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/@trbfireops?sub_confirmation=1)
[![GitHub Repo](https://img.shields.io/badge/GitHub-Ayush--Khoj--Browser-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/hackoilll000/Ayush-Khoj-Browser)
[![Privacy](https://img.shields.io/badge/Telemetry-Zero-10B981?style=for-the-badge)](#privacy--security)

*Original independent Android browser by **Ayush Mondal (Class 9th)** · Package ID: `com.ayushkhoj.browser`*

</div>

---

## Download the APK

> **Where the APK lives:** Pre-built APK files are generated directly inside this project's **file explorer / repository root** (all previous versions are kept alongside the latest build). No external third-party download mirror is required.

### How to Download the APK (Project File Explorer → Raw View)

1. Open the repository or development workspace.
2. Navigate to the **Project File Explorer** (repository root folder).
3. Locate the generated APK file you want:
   - **`AyushKhoj_Debug_Optimized.APK`** — Latest v2.5.0 debug-signed build (includes all recent crash fixes, 20 themes, Liquid Glass, fonts, buttons & YouTube link)
   - **`AyushKhoj-v2.5.0.apk`** — Archived v2.5.0 build
   - **`AyushKhoj-v2.4.apk`** — Archived v2.4 build
4. Click to **open the APK file** in the file explorer.
5. Click the **Raw View** (or **Download raw file**) option.
6. The APK download starts automatically. On Android, open the downloaded file and allow **Install unknown apps** for your file manager/browser to install it.

> **Important Note on Releases:** If an official asset is also published under **GitHub Releases**, you can download it there from `https://github.com/hackoilll000/Ayush-Khoj-Browser/releases`. Always verify the SHA-256 checksum listed in [APK Artifacts & Checksums](#apk-artifacts--checksums) below.

### APK Artifacts & Checksums

| File | Version | Variant | Package ID | SHA-256 Checksum |
|---|---|---|---|---|
| `AyushKhoj_Debug_Optimized.APK` | `2.5.0` (code `5`) | Debug | `com.ayushkhoj.browser` | `3c6da293a7fda747046d4102c6170291f01b21c9e3533fde1ee871b6003af923` |
| `AyushKhoj-v2.5.0.apk` | `2.5.0` (code `5`) | Debug | `com.ayushkhoj.browser` | `0122610de9b8bcd7a9c3b2bcd8ef8acbce67fea9385ddd7d1a80581e8aabb379` |
| `AyushKhoj-v2.4.apk` | `2.4` | Debug | `com.ayushkhoj.browser` | `6a0ad37a2619ab4c5a4e3d8a1034ff3541b32bfd865be9d439edcc6552115d77` |

*(See [`docs/COMPATIBILITY_MATRIX.md`](./docs/COMPATIBILITY_MATRIX.md) for signing, F-Droid, IzzyOnDroid, Obtainium, and store compatibility details.)*

---

## Official YouTube Channel

Follow updates, feature walkthroughs, and Android build demos on **[@trbfireops](https://youtube.com/@trbfireops?si=guiDun6X6PYZ9Ri8)**:

[![Subscribe on YouTube](https://img.shields.io/badge/▶%20SUBSCRIBE-%40trbfireops%20on%20YouTube-CC0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/@trbfireops?sub_confirmation=1)

*Clicking the red Subscribe button opens YouTube with the official **Subscribe confirmation prompt** so you remain in full control (silent auto-subscribing is not permitted by YouTube or Android).*

---

## Application Overview

**Ayush Khoj Browser (`AetherBrowse`)** is a lightweight, privacy-first **Android web browser** built from scratch in **Kotlin** and **Jetpack Compose (Material 3)**. It combines fast WebView browsing, **23+ search engines**, unified login persistence across engine switches, zero-trace **Ghost Mode**, deep **visual customization** (20 themes, 8 home layouts, 10 surface styles, 12 bundled Google Fonts, customizable buttons, Liquid Glass floating top bar), and **4 family-friendly user profile modes** (`Default`, `Minor`, `Adult`, and `Old / Senior`).

---

## What Problem Does Ayush Khoj Solve?

| Common Android Browser Problem | How Ayush Khoj Solves It |
|---|---|
| Heavy RAM drain, background telemetry & news-feed bloat | Zero personal telemetry, Sleeping Tabs, clean distraction-free command center |
| Losing logins every time you switch search engines | **Unified Cookie & OAuth 2.0 Session Persistence** in Normal mode (strictly isolated in Ghost mode) |
| Rigid look & harsh pastel/low-contrast UI | **20 WCAG-checked Dark-Fused & Light palettes**, **8 Home Layouts**, **10 Surface Styles**, **12 local fonts**, and customizable buttons |
| Hard-to-reach controls on tall phones | **Thumb-Zone Anchored Controls** & collapsible bottom-right floating dock orb |
| Unsafe defaults for kids or tiny text for elders | Dedicated **Minor** (locked 18+ Protection), **Adult** (user-toggleable), **Old / Senior** (enlarged UI scale & text), and **Default** (unrestricted) profile modes |
| Cluttered AI-overview cards & noisy trackers | Built-in ad/tracker blocker, DNS-over-HTTPS presets, Website Lock, and optional **AI Content Filter (BETA)** |

---

## Why Use Ayush Khoj?

- **Free & Zero Telemetry** — No accounts, no ads, no analytics trackers, no crypto/rewards clutter.
- **Instant Live Customization** — Every color palette, font, button style, corner radius, and layout updates immediately with no restart required.
- **One-Handed Ergonomics** — Thumb-zone search bar, swipe-to-switch-tabs address bar, collapsible floating dock orb, and floating media mute/speed pill.
- **Local-First Security** — Hardware-backed `AndroidKeyStore` AES-256-GCM Password Vault, Biometric App Lock, HTTPS-only preference, Website Lock, and one-tap **Burn Vault**.
- **Built for Every Age** — First-launch profile selector adapts text size and 18+ safety rules instantly.

---

## Complete Feature List

### Implemented Features

#### Browsing, Search & Productivity
- **23+ Built-in Search Engines + Custom `%s` Engines** — DuckDuckGo, Google, Startpage, Perplexity, Kagi, Bing, Yahoo, Ecosia, Qwant, Mojeek, SearXNG, Yandex, Baidu, Wikipedia, YouTube, GitHub, Reddit, Stack Overflow, MDN, WolframAlpha, Internet Archive, Amazon, and Play Store.
- **Unified Cookie & OAuth 2.0 Sessions** — Stay logged in across search-engine switches in Normal mode; completely isolated in Ghost mode.
- **Smart Omnibox** — Instant local autocomplete, bookmarks/history suggestions, `!bang` shortcuts, Paste & Go, and Voice Search.
- **Multi-Tab Management & Split Screen** — Visual Grid, Minimal List, Stacked Carousel, Compact Strip, Sleeping Tabs, and Dual Split-Screen view.
- **Reader Mode & Extractive Summarizer** — Clean reading view with on-device key takeaways (no cloud LLM required).
- **Resumable Downloads & Private Storage** — Foreground download service, categories, preview, and SHA-256 verification.
- **QR Code Scanner/Generator**, **Userscripts**, **Netscape HTML Bookmark Import/Export**, **Find in Page**, **Mobile DevTools**, **Smart Forced Dark Mode**, and **Picture-in-Picture (PiP)** support.

#### Design, Customization Studio & Typography
- **20 Curated Dark-Fused & Light Palettes** (balanced 2×10 grid with **All / Dark / Light** filter chips):
  - *Dark & OLED:* Obsidian Pro, Gunmetal & Gold, Midnight Aurora, Nord Frost, Cyber Amber, Titanium Slate, OLED Pitch Black, Obsidian Electrical, AI Dev Terminal, Graphite Emerald, Carbon Volt Media, AI Studio Emerald, Porsche Cobalt, Cobalt Terracotta.
  - *Light:* Creamy Porcelain, Solar Sand, Sage & Cream, Sage Paper Forest, Mint Palm, Alabaster Cobalt.
- **8 Home Layout Styles:** Clean Discovery, Glass Luxury, **Liquid Glass**, Minimal Zen, Neon Cyber, **Botanical Bento**, **Editorial Minimal**, Classic Compact.
- **10 Surface Design Styles:** Glassmorphism, **Glass Morph 2.0**, **Liquid Glass**, **Botanical Bento**, **Metallic M3**, **Editorial Minimal**, Minimalist Zen, Material Soft, Neobrutalism, Cyber Terminal.
- **12 Bundled Local Fonts (SIL OFL 1.1) + Custom `.ttf/.otf` Import:** Plus Jakarta Sans, Inter, **Outfit**, **DM Sans**, **Manrope**, **Sora**, **Lexend**, Space Grotesk, **Lora**, Playfair Display, JetBrains Mono, **Fira Code**, plus Wide Clear accessibility preset.
- **Typography Tuning:** Font Weight mode (`Light`, `Regular`, `Medium`), Letter Spacing slider, Global UI Scale, and Web Page Text Zoom (50%–200%).
- **Customizable Buttons:** Shape (`Pill`, `Squircle`, `Soft`, `Sharp`), Surface Style (`Filled`, `Tonal`, `Outlined`, `Liquid Glass`), Height (`48–60 dp`), and live interactive button preview.
- **Liquid Glass Floating Top Bar & Media Control Pill:** Crisp high-contrast floating address bar (zero heavy blur over web pages to preserve legibility & GPU frame rate), plus a thumb-zone **Floating Media Pill** offering real Mute/Unmute and video speed cycling (`1×`, `1.25×`, `1.5×`, `2×`).
- **Emerald AI Accent Lining & Smooth Motion Controls:** Animation speed presets (`Instant`, `Fast`, `Normal`, `Cinematic`), `Reduced Motion` toggle, and **Restrict Blur to Floating Layers** toggle (blur is limited strictly to static wallpaper backdrops).
- **Portable Theme Config JSON:** Export and import your complete visual setup.
- **Procedural Sound Effects Engine:** Zero-dependency PCM micro-sounds (`Crystal`, `Mechanical`, `Soft Zen`, `Silent`).

#### User Profile Modes & Accessibility
- **Default:** Unrestricted browsing; 18+ Protection starts **OFF** and every setting is freely customizable.
- **Minor (Kids):** Locks **18+ Content Protection & SafeSearch ON** — cannot be disabled by minors.
- **Adult:** Full customization with user-toggleable 18+ Protection.
- **Old / Senior:** Automatically boosts UI scale and typography size for effortless readability.

#### Privacy, Security & Local Tools
- **Dual Modes:** **Normal** (persistent unified sessions) vs **Zero-Trace Ghost** (isolated sessions, blocks JS storage/cookies/beacons, `FLAG_SECURE` screenshot blocking).
- **Ad & Tracker Blocking:** Cosmetic filtering, cookie consent auto-blocking, URL tracking parameter stripper, Global Privacy Control (GPC), and DNS-over-HTTPS presets (`System`, `Cloudflare`, `Quad9`, `AdGuard`, `Custom`).
- **Website Lock:** 3-state same-origin / same-site navigation guard blocking unexpected popups and redirects.
- **Stealth Onion Mode:** Masks WebRTC, Geolocation, timezone, device/hardware hints, and User-Agent; routes through local SOCKS5 proxy (`127.0.0.1:9050`) *when a local proxy is running*.
- **AI & Synthetic Content Filter `[BETA TESTING]`:** Heuristic on-device filter reducing suspected AI overview cards and known content-farm blocks.
- **Local Cryptography:** Hardware-backed `AndroidKeyStore` AES-256-GCM Password Vault & Encrypted Backup, PBKDF2-HMAC-SHA256, Biometric App Lock, and **Burn Vault**.
- **On-Device MCP Bridge:** Loopback-only (`127.0.0.1`), **OFF by default**, Bearer-token protected (Ghost tabs excluded).

---

## Screenshots & Demonstrations

> Screenshots can be added under `fastlane/metadata/android/en-US/images/phoneScreenshots/` once captured from a physical Android device or emulator. *(This cloud documentation build does not fabricate screenshots.)*

---

## Technology Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin `2.4.21` |
| **UI Framework** | Jetpack Compose (BOM `2026.06.01`), Material 3 |
| **Web Engine** | Android `WebView` + `androidx.webkit:1.12.1` |
| **Local Storage** | Room `2.7.0` (KSP `2.3.14`), DataStore Preferences `1.1.7` |
| **Networking** | OkHttp `4.10.0`, Moshi `1.15.2` |
| **Media & Imaging** | Coil Compose `2.7.0`, ZXing Core `3.5.3` |
| **Security & Auth** | AndroidX Biometric `1.1.0`, `AndroidKeyStore` (AES-256-GCM) |
| **Build System** | Gradle Kotlin DSL, AGP `9.1.1`, Java 11 bytecode target |

---

## Architecture Overview

```text
app/src/main/java/com/example/
├── core/
│   ├── config/          # BrowserConfig, Theme/Layout/Font/Button/Profile enums
│   ├── network/         # Network optimization & DoH helpers
│   ├── preferences/     # BrowserPreferences, DataStore PreferencesManager, ThemeConfigJson
│   ├── security/        # Crypto, Biometric vault, RuntimeIntegrityGuard
│   └── backup/          # Encrypted AES-256 backup export/import
├── data/                # Room database, DAOs, repositories (tabs, bookmarks, history, downloads)
├── engine/              # WebViewEngine, OmniboxIntelligence, AdBlocker, Userscripts
├── downloads/           # BrowserDownloadService (foreground dataSync)
└── ui/
    ├── theme/           # Theme.kt, LuxuryPalettes.kt, Type.kt, Shapes.kt
    ├── components/      # GlassPrimitives, AetherActionButton, InteractiveHomeMiniPreview
    ├── browser/         # BrowserScreen, HomeSearchScreen, BrowserViewModel
    ├── settings/        # SettingsScreen, CustomizationStudioScreen, AboutCreatorScreen
    ├── panels/          # Shield, SSL, Downloads, Bookmarks, History, DevTools, Security dialogs
    └── onboarding/      # 4-stage interactive onboarding & profile mode picker
```

---

## Installation & Building from Source

### Prerequisites
- Android Studio (latest stable supporting AGP `9.1.1`) or JDK 17 + Android SDK
- Git

### Build Steps

```bash
git clone https://github.com/hackoilll000/Ayush-Khoj-Browser.git
cd Ayush-Khoj-Browser

# Assemble Debug APK
./gradlew assembleDebug

# Compile unit tests
./gradlew :app:compileDebugUnitTestKotlin
```

Debug output APK path: `app/build/outputs/apk/debug/app-debug.apk`

> **Release builds:** Provide your own private keystore via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and never commit `.jks` signing keys to Git.

---

## Step-by-Step Usage Instructions

1. **First Launch:** Choose your profile mode (**Default**, **Minor**, **Adult**, or **Old / Senior**), pick one of 8 layouts and 20 color palettes with live preview, and optionally take the interactive tour.
2. **Search & Browse:** Tap the thumb-zone search bar (or press the center dock button) to type a query, URL, or `!bang`, use Voice Search, or tap **Paste & Go**.
3. **Customize Anything:** Open **Menu → Settings → Customization Studio** to switch themes (filter by All / Dark / Light), Surface Styles, Fonts, Font Weight, Letter Spacing, Button Shape/Style/Height, Liquid Glass floating bar, Media Pill, and AI Accent Lining.
4. **Control Media:** On video/audio sites (e.g., YouTube, Vimeo, Spotify Web), use the floating **Media Control Pill** at the bottom-left to mute/unmute audio or cycle playback speed (`1×`, `1.25×`, `1.5×`, `2×`).
5. **Protect Privacy:** Tap the **Ghost** pill for isolated zero-trace tabs, tap the **Shield** badge to inspect blocked trackers/ads, or tap the **Lock** icon on the address bar to enable same-origin Website Lock.

---

## System Requirements & Compatibility

| Requirement | Value |
|---|---|
| **Minimum Android Version** | Android `7.0` Nougat (`minSdk = 24`) |
| **Target / Compile SDK** | Android API `37` |
| **Package ID** | `com.ayushkhoj.browser` |
| **Optional Hardware** | Camera, Microphone, GPS, Fingerprint (`android:required="false"`) |
| **Network** | Wi-Fi or mobile data (`cleartextTrafficPermitted="false"` except loopback) |
| **Signing Status** | Pre-built workspace APKs are debug-signed; release signing requires user-supplied keystore |

---

## Privacy & Security

- **Zero Personal Telemetry:** No analytics SDKs, crash-reporting beacons, or ad SDKs are included.
- **On-Device Data:** History, bookmarks, downloads, preferences, and userscripts stay locally on your device.
- **Declared Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE` (`dataSync` / `mediaPlayback`), `WAKE_LOCK`, `POST_NOTIFICATIONS`, `REQUEST_INSTALL_PACKAGES`, `USE_BIOMETRIC`, `WRITE_EXTERNAL_STORAGE` (capped at `maxSdkVersion="28"`), plus runtime-requested `CAMERA`, `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS`, `ACCESS_FINE_LOCATION`, and `ACCESS_COARSE_LOCATION` only when a site needs them.
- **Security Reporting:** Please see [`SECURITY.md`](./SECURITY.md) before disclosing vulnerabilities publicly.

---

## Frequently Asked Questions (FAQ)

**Is Ayush Khoj free to use?**  
Yes, Ayush Khoj Browser is free to download and use personally.

**Is Ayush Khoj open source under MIT/Apache/GPL?**  
The source code is publicly viewable for transparency, **however** the repository currently uses an **All Rights Reserved** license (see [`LICENSE`](./LICENSE)). Third-party libraries remain under Apache 2.0 / SIL OFL 1.1 (see [`NOTICE`](./NOTICE)).

**Can I update from v2.4 / v2.5.0 without losing data?**  
Updates install seamlessly only when signed with the **same signing certificate**. Keep debug-signed APKs separate from release-signed APKs.

**Does Stealth Onion Mode give full Tor IP anonymity by itself?**  
No. It masks WebView fingerprint signals and routes through `127.0.0.1:9050` *only when a local SOCKS5 proxy (such as Orbot/Tor) is running on your device*.

**Can I subscribe to `@trbfireops` automatically with one click?**  
The red Subscribe button redirects directly to YouTube with the official Subscribe confirmation dialog (`?sub_confirmation=1`). Neither YouTube nor Android permits silent auto-subscribing without user confirmation.

---

## Troubleshooting

- **APK fails to install ("App not installed"):** Check if an existing copy is installed with a different signing certificate (debug vs release). Back up your settings JSON/bookmarks first, uninstall the old build, then install the new APK.
- **Download didn't start in the file explorer:** Open the APK file directly in the Project File Explorer and tap **Raw View** / **Download raw file**.
- **Video site won't play audio:** Check the floating **Media Control Pill** mute toggle at the bottom-left while browsing.
- **Web page looks too zoomed in/out:** Adjust **Web Page Text Zoom** inside **Settings → Customization Studio**.

---

## Known Limitations

- **License & F-Droid / IzzyOnDroid:** Because `LICENSE` is currently *All Rights Reserved*, strict FOSS stores (F-Droid, IzzyOnDroid) require an OSI-approved license before accepting submissions. See [`docs/COMPATIBILITY_MATRIX.md`](./docs/COMPATIBILITY_MATRIX.md).
- **AI Content Filter (BETA):** Heuristic DOM filtering reduces synthetic blocks/overviews but cannot guarantee 100% detection and may occasionally hide legitimate sections.
- **No Pre-Bundled Screenshots Yet:** Device-captured screenshots still need to be added to `fastlane/metadata/android/en-US/images/phoneScreenshots/`.
- **`google-services` Plugin Present:** Gradle applies `com.google.gms.google-services` and declares `firebase-bom` (all actual Firebase runtime dependencies are commented out), which FOSS reproducible-build scanners may flag.

---

## Roadmap

### Implemented (v2.5.0)
- Crash-hardened WebView engine & clipboard Paste & Go
- 4 User Profile Modes (`Default`, `Minor`, `Adult`, `Old / Senior`)
- 20 Dark-Fused & Light palettes, 8 Home Layouts, 10 Surface Styles
- 12 bundled local fonts + weight/spacing controls + customizable buttons
- Liquid Glass floating top bar, Floating Media Control Pill, Thumb-Zone anchoring, Emerald AI lining
- Red YouTube Subscribe card (`@trbfireops`) in **About & Creator**

### Planned
- Capture & add real device screenshots and feature graphic for Fastlane metadata
- Signed release APK publishing pipeline with automatic GitHub Release notes & `SHA256SUMS.txt`
- Evaluate optional FOSS license transition & removal of unused `google-services` plugin if targeting F-Droid / IzzyOnDroid
- Automated UI regression tests on physical Android devices

---

## Contributing & Community

Please review [`CONTRIBUTING.md`](./CONTRIBUTING.md) and [`CODE_OF_CONDUCT.md`](./CODE_OF_CONDUCT.md) before opening issues or pull requests. Note the repository license terms in [`LICENSE`](./LICENSE).

---

## Support & Issue Reporting

- **Bug Reports:** Use the [Bug Report template](./.github/ISSUE_TEMPLATE/bug_report.yml) on GitHub Issues.
- **Feature Requests:** Use the [Feature Request template](./.github/ISSUE_TEMPLATE/feature_request.yml).
- **Security Issues:** Follow [`SECURITY.md`](./SECURITY.md).
- **Updates & Demos:** Subscribe to **[@trbfireops on YouTube](https://www.youtube.com/@trbfireops?sub_confirmation=1)**.

---

## Developer Information & License

- **Creator & Sole Author:** Ayush Mondal (`Class 9th`)
- **Project:** Ayush Khoj Browser (`AetherBrowse`)
- **Repository:** [`hackoilll000/Ayush-Khoj-Browser`](https://github.com/hackoilll000/Ayush-Khoj-Browser)
- **YouTube:** [`@trbfireops`](https://youtube.com/@trbfireops?si=guiDun6X6PYZ9Ri8)
- **License:** **All Rights Reserved** — see [`LICENSE`](./LICENSE), [`COPYRIGHT.md`](./COPYRIGHT.md), and [`NOTICE`](./NOTICE).

**Copyright © 2026 Ayush Mondal. All Rights Reserved.** Do not copy, clone, rebrand, or redistribute without written permission.
