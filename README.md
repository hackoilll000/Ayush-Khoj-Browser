<div align="center">

<img src="./assets/banners/project-banner.png" alt="Ayush Khoj Browser Banner" width="100%" />

# Ayush Khoj Browser (`AetherBrowse`)

**Fast, Privacy-First, Zero-Telemetry Android Web Browser Built with Kotlin & Jetpack Compose**

[![Version](https://img.shields.io/badge/version-2.5.1-0EA5E9?style=for-the-badge)](./CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--37)-34D399?style=for-the-badge&logo=android&logoColor=white)](./docs/COMPATIBILITY_MATRIX.md)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](./docs/BUILDING.md)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](./docs/DESIGN_SYSTEM.md)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-EF4444?style=for-the-badge)](./LICENSE)

<br />

[![Subscribe on YouTube](https://img.shields.io/badge/YouTube-Subscribe%20%40trbfireops-CC0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/@trbfireops?sub_confirmation=1)
[![GitHub Repo](https://img.shields.io/badge/GitHub-Ayush--Khoj--Browser-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/hackoilll000/Ayush-Khoj-Browser)
[![Privacy](https://img.shields.io/badge/Telemetry-Zero-10B981?style=for-the-badge)](./PRIVACY.md)

*Original independent Android browser by **Ayush Mondal (Class 9th)** · Package ID: `com.ayushkhoj.browser`*

</div>

---

## Quick Navigation

[Overview](#project-overview) · [UI Showcase & Screenshots](#ui-showcase--screenshots) · [Download APK](#download--install) · [Features & Status](#key-features--status) · [Architecture Diagrams](#architecture--safe-download-diagrams) · [Store Availability](#app-store--directory-availability) · [Privacy](#privacy--security) · [Docs](#documentation-index) · [Support](./SUPPORT.md)

---

## Project Overview

**Ayush Khoj Browser (`AetherBrowse`)** is a lightweight, privacy-first **Android web browser** written in **Kotlin 2.4.21** and **Jetpack Compose (Material 3)**. It combines fast WebView browsing, **23 built-in search engines** (plus custom `%s` templates), unified Normal-mode login persistence across engine switches, zero-trace **Ghost Mode**, **safe HTTPS APK download verification**, deep visual customization (**20 Dark-Fused & Light palettes, 8 home layouts, 10 surface styles, 12 bundled SIL OFL fonts, customizable buttons, Liquid Glass top bar**), and **4 family profile modes** (`Default`, `Minor`, `Adult`, and `Old / Senior`).

---

## UI Showcase & Screenshots

<p align="center">
  <img src="./assets/promotional/ui-showcase-overview.png" alt="Ayush Khoj Browser v2.5.1 Complete UI Showcase" width="100%" />
</p>

> **Showcase Note:** The 8 screens below are **professionally edited UI & feature showcase graphics** (`1080×2280`) generated cleanly from Ayush Khoj Browser's exact color tokens, bundled fonts, and icons (`scripts/generate_ui_showcase.py`). **Stealth Onion Mode** is **intentionally excluded** because screenshot-blocked / `FLAG_SECURE`-protected modes cannot and should not be captured as public screenshots.

<table>
  <tr>
    <td align="center" width="25%">
      <a href="./assets/screenshots/01-home-liquid-glass.png">
        <img src="./assets/screenshots/01-home-liquid-glass.png" alt="01 Home Command Center & Liquid Glass" width="100%" />
      </a>
      <br /><strong>01 · Home & Liquid Glass</strong><br /><sub>Thumb-zone bar, 23+ engines & dock</sub>
    </td>
    <td align="center" width="25%">
      <a href="./assets/screenshots/02-all-20-color-themes.png">
        <img src="./assets/screenshots/02-all-20-color-themes.png" alt="02 All 20 Dark-Fused & Light Themes" width="100%" />
      </a>
      <br /><strong>02 · All 20 Color Themes</strong><br /><sub>14 Dark-Fused + 6 Light presets</sub>
    </td>
    <td align="center" width="25%">
      <a href="./assets/screenshots/03-ui-styles-bento-glass.png">
        <img src="./assets/screenshots/03-ui-styles-bento-glass.png" alt="03 Home Layouts and Surface Design Styles" width="100%" />
      </a>
      <br /><strong>03 · 8 Layouts & 10 Styles</strong><br /><sub>Bento, Liquid Glass, Morph 2.0 & Zen</sub>
    </td>
    <td align="center" width="25%">
      <a href="./assets/screenshots/04-buttons-fonts-studio.png">
        <img src="./assets/screenshots/04-buttons-fonts-studio.png" alt="04 Button Studio & 12 Local Fonts" width="100%" />
      </a>
      <br /><strong>04 · Buttons & 12 Fonts</strong><br /><sub>Pill/Squircle/Soft/Sharp + SIL OFL</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <a href="./assets/screenshots/05-browsing-liquid-top-media-pill.png">
        <img src="./assets/screenshots/05-browsing-liquid-top-media-pill.png" alt="05 Liquid Glass Top Bar & Media Pill" width="100%" />
      </a>
      <br /><strong>05 · Browsing & Media Pill</strong><br /><sub>Zero-blur clarity + Mute & 1x–2x speed</sub>
    </td>
    <td align="center" width="25%">
      <a href="./assets/screenshots/06-privacy-downloads-profiles.png">
        <img src="./assets/screenshots/06-privacy-downloads-profiles.png" alt="06 Safe Downloads & 4 Family Profiles" width="100%" />
      </a>
      <br /><strong>06 · Threat Shield & Profiles</strong><br /><sub>Safe APK downloads + Default/Minor/Adult/Senior</sub>
    </td>
    <td align="center" width="25%">
      <a href="./assets/screenshots/07-tabs-devtools-offline-games.png">
        <img src="./assets/screenshots/07-tabs-devtools-offline-games.png" alt="07 Tabs, DevTools & 5 Offline Games" width="100%" />
      </a>
      <br /><strong>07 · Tabs, Tools & 5 Games</strong><br /><sub>Sleeping/Split tabs, DevTools & Arcade</sub>
    </td>
    <td align="center" width="25%">
      <a href="./assets/screenshots/08-about-creator-youtube.png">
        <img src="./assets/screenshots/08-about-creator-youtube.png" alt="08 About Creator & @trbfireops YouTube" width="100%" />
      </a>
      <br /><strong>08 · Creator & @trbfireops</strong><br /><sub>Ayush Mondal + YouTube Subscribe CTA</sub>
    </td>
  </tr>
</table>

<p align="center">
  <img src="./assets/promotional/social-preview-1280x640.png" alt="Ayush Khoj Browser Social Preview" width="48%" />
  &nbsp;
  <img src="./assets/promotional/feature-graphic-1024x500.png" alt="Ayush Khoj Browser Feature Graphic" width="48%" />
</p>

---

## Download & Install

### Download via Project File Explorer → Raw View
1. Open the repository root in the **Project File Explorer**.
2. Click the APK you want:
   - **`AyushKhoj_Debug_Optimized.APK`** — Latest `v2.5.1` (`versionCode = 6`, debug-signed, ~26 MB)
   - **`AyushKhoj-v2.5.0.apk`** — Archived `v2.5.0` (`versionCode = 5`, ~25 MB)
   - **`AyushKhoj-v2.4.apk`** — Archived `v2.4` (~26 MB)
3. Click **Raw View** / **Download raw file**.
4. On Android (`7.0+`, API 24–37), open the APK and allow **Install unknown apps** when prompted.

### APK Artifacts & Verified SHA-256 Checksums

| File | Version | Variant | Size | Package ID | SHA-256 Checksum |
|---|---|---|---|---|---|
| `AyushKhoj_Debug_Optimized.APK` | `2.5.1` (code `6`) | Debug | 26 MB | `com.ayushkhoj.browser` | `515abd79f1de2783b8a48312e6a03e2dabf0f23015ef5c9f69c86fd60aadb22b` |
| `AyushKhoj-v2.5.0.apk` | `2.5.0` (code `5`) | Debug | 25 MB | `com.ayushkhoj.browser` | `0122610de9b8bcd7a9c3b2bcd8ef8acbce67fea9385ddd7d1a80581e8aabb379` |
| `AyushKhoj-v2.4.apk` | `2.4` | Debug | 26 MB | `com.ayushkhoj.browser` | `6a0ad37a2619ab4c5a4e3d8a1034ff3541b32bfd865be9d439edcc6552115d77` |

*(Full installation & certificate-upgrade guide: [`docs/INSTALLATION.md`](./docs/INSTALLATION.md))*

---

## Official YouTube Channel

Follow updates, UI showcases, and Android builds on **[@trbfireops](https://youtube.com/@trbfireops?si=guiDun6X6PYZ9Ri8)**:

[![Subscribe on YouTube](https://img.shields.io/badge/▶%20SUBSCRIBE-%40trbfireops%20on%20YouTube-CC0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/@trbfireops?sub_confirmation=1)

*Clicking the red Subscribe button opens YouTube with the official **Subscribe confirmation prompt** (neither YouTube nor Android permits silent auto-subscribing without user consent).*

---

## Key Features & Status

| Capability | Status | Summary |
|---|---|---|
| **23+ Search Engines & Unified Logins** | `Implemented` | Switch DuckDuckGo, Google, Perplexity, GitHub, Kagi, or custom `%s` engines while keeping Normal-mode logins synced |
| **20 Dark-Fused & Light Palettes** | `Implemented` | Filterable (`All / Dark / Light`) presets including *Obsidian Electrical*, *AI Studio Emerald*, *Porsche Cobalt*, *Mint Palm* + RGB sliders |
| **8 Layouts, 10 Surface Styles & Custom Buttons** | `Implemented` | *Liquid Glass*, *Glass Morph 2.0*, *Botanical Bento*, *Editorial Minimal*, `Pill/Squircle/Soft/Sharp` buttons (`48–60 dp`) |
| **12 Bundled SIL OFL Fonts + Custom Import** | `Implemented` | Offline UI/Serif/Mono typefaces (`Plus Jakarta Sans`, `Inter`, `Lora`, `JetBrains Mono`, etc.) + `.ttf/.otf` picker |
| **Safe APK Downloads & Threat Shield (`v2.5.1`)** | `Implemented` | Clean HTTPS downloads from GitHub, F-Droid, APKMirror & GitLab; blocks phishing/Punycode/raw IPs with working 20s bypass |
| **4 Family Profile Modes** | `Implemented` | `Default` (unrestricted), `Minor` (locked 18+ ON), `Adult` (toggleable), `Old / Senior` (125% readable UI scale) |
| **Zero-Trace Ghost Mode & Burn Vault** | `Implemented` | Isolated storage/cookies, `FLAG_SECURE` option, and one-tap vault burn |
| **Media Control Pill & Power Tools** | `Implemented` | Thumb-zone Mute + `1×–2×` speed, Sleeping/Split tabs, Resumable SHA-256 downloads, QR, Userscripts, DevTools, 5 Offline Games |
| **AI / Synthetic Content Filter** | `Beta / Experimental` | Heuristic on-device filter reducing suspected AI overviews |
| **On-Device Loopback MCP Server** | `Implemented (OFF)` | Disabled by default; strict `127.0.0.1` + Bearer-token access (Ghost tabs excluded) |

*(Detailed module verification: [`docs/FEATURES.md`](./docs/FEATURES.md))*

---

## Architecture & Safe Download Diagrams

<p align="center">
  <img src="./assets/diagrams/architecture-overview.png" alt="Ayush Khoj Browser MVVM Architecture Diagram" width="49%" />
  &nbsp;
  <img src="./assets/diagrams/safe-download-threat-flow.png" alt="Safe APK Download & Threat Shield Decision Flow" width="49%" />
</p>

*(Interactive Mermaid flowcharts & full package tree: [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md))*

---

## App Store & Directory Availability

| Platform | Type | Status | Notes |
|---|---|---|---|
| **GitHub File Explorer / Raw View** | Direct APK | **Available** | `AyushKhoj_Debug_Optimized.APK` + archived APKs in root |
| **GitHub Releases** | Release Hosting | **Pending Tag Publish** | Ready to tag `v2.5.1` with signed APK + `SHA256SUMS.txt` |
| **Obtainium** | Update Tracker | **Ready after Release Tag** | Add `https://github.com/hackoilll000/Ayush-Khoj-Browser` |
| **Orion Store** | App Catalogue | **Metadata + Screenshots Ready** | Populated [`metadata/orion-store-entry.json`](./metadata/orion-store-entry.json); guide at [`docs/ORION_STORE_SUBMISSION.md`](./docs/ORION_STORE_SUBMISSION.md) (not yet submitted/approved) |
| **F-Droid / IzzyOnDroid** | FOSS App Stores | **Blocked (Policy)** | Requires OSI-approved FOSS license & plugin cleanup — see [`docs/DIRECTORY_SUBMISSION_GUIDES.md`](./docs/DIRECTORY_SUBMISSION_GUIDES.md) |

---

## Privacy & Security

- **Zero personal telemetry**, zero analytics SDKs, and zero ad SDKs.
- **On-device storage** via Room SQLite, DataStore Preferences, and hardware-backed `AndroidKeyStore` AES-256-GCM vault (`android:allowBackup="false"`).
- **Network Security:** `cleartextTrafficPermitted="false"` (loopback-only exception).
- Read [`PRIVACY.md`](./PRIVACY.md), [`SECURITY.md`](./SECURITY.md), and [`docs/PERMISSIONS.md`](./docs/PERMISSIONS.md).

---

## Repository Structure

```text
.
├── app/                     # Android Kotlin/Compose application source & resources
├── assets/
│   ├── banners/             # README hero banner (project-banner.png)
│   ├── branding/            # Dark/light logos, SVG mark, transparent PNG, adaptive layers, thumbnail
│   ├── diagrams/            # MVVM architecture & safe-download Threat Shield diagrams
│   ├── gifs/                # GIF recording checklist & FFmpeg recipe
│   ├── icons/               # 1024/512/round/transparent PNG icons & favicons
│   ├── promotional/         # Social preview (1280×640), feature graphic (1024×500) & UI showcase board
│   ├── screenshots/         # 8 professionally edited 1080×2280 UI & feature showcase PNGs
│   └── social/              # Curated social sharing & UI overview media
├── docs/                    # Architecture, Design System, Features, Install, Troubleshooting, Stores
├── fastlane/                # Store metadata, changelogs (5 & 6), icon, feature graphic & phoneScreenshots
├── metadata/                # app-metadata.json & orion-store-entry.json
├── scripts/                 # generate_ui_showcase.py & verify_repo.py validation tooling
├── .github/                 # CI workflow (build-apk.yml), Issue/PR templates, FUNDING.yml
├── AyushKhoj*.apk / .APK    # Pre-built latest (v2.5.1) & archived (v2.5.0, v2.4) APKs
├── SHA256SUMS.txt           # Verified SHA-256 checksums for all root APKs
└── LICENSE / NOTICE         # All Rights Reserved (Ayush Mondal) & third-party Apache 2.0 / SIL OFL 1.1 notices
```

---

## Documentation Index

- **Design System & Color Tokens:** [`docs/DESIGN_SYSTEM.md`](./docs/DESIGN_SYSTEM.md)
- **Screenshot & Showcase Guide:** [`docs/SCREENSHOT_GUIDE.md`](./docs/SCREENSHOT_GUIDE.md)
- **Features & Status:** [`docs/FEATURES.md`](./docs/FEATURES.md)
- **Installation & Checksums:** [`docs/INSTALLATION.md`](./docs/INSTALLATION.md)
- **Building from Source:** [`docs/BUILDING.md`](./docs/BUILDING.md)
- **Architecture & Diagrams:** [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md)
- **Troubleshooting Guide:** [`docs/TROUBLESHOOTING.md`](./docs/TROUBLESHOOTING.md)
- **Release & Tagging Checklist:** [`docs/RELEASE_PROCESS.md`](./docs/RELEASE_PROCESS.md)
- **Permissions Audit:** [`docs/PERMISSIONS.md`](./docs/PERMISSIONS.md)
- **Compatibility Matrix:** [`docs/COMPATIBILITY_MATRIX.md`](./docs/COMPATIBILITY_MATRIX.md)
- **Orion Store Submission:** [`docs/ORION_STORE_SUBMISSION.md`](./docs/ORION_STORE_SUBMISSION.md)
- **Other Directories (F-Droid, IzzyOnDroid, Obtainium):** [`docs/DIRECTORY_SUBMISSION_GUIDES.md`](./docs/DIRECTORY_SUBMISSION_GUIDES.md)
- **Demo Video Plan:** [`docs/DEMO_VIDEO_PLAN.md`](./docs/DEMO_VIDEO_PLAN.md)
- **GitHub SEO & Launch Kit:** [`docs/DISTRIBUTION_AND_SEO.md`](./docs/DISTRIBUTION_AND_SEO.md)

---

## License & Developer Info

- **License:** **All Rights Reserved** — see [`LICENSE`](./LICENSE). Third-party libraries and bundled Google Fonts remain under Apache 2.0 / SIL OFL 1.1 — see [`NOTICE`](./NOTICE).
- **Author:** Ayush Mondal (`Class 9th`)
- **Repository:** https://github.com/hackoilll000/Ayush-Khoj-Browser
- **YouTube:** [@trbfireops](https://www.youtube.com/@trbfireops?sub_confirmation=1)
- **Bugs & Features:** [`Issues`](https://github.com/hackoilll000/Ayush-Khoj-Browser/issues) · [`SUPPORT.md`](./SUPPORT.md) · [`CONTRIBUTING.md`](./CONTRIBUTING.md)
