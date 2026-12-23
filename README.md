<div align="center">

<img src="./assets/banners/project-banner.png" alt="Ayush Khoj Browser Banner" width="100%" />

# Ayush Khoj Browser (`AetherBrowse`)

**Fast, Privacy-First, Zero-Telemetry Android Web Browser Built with Kotlin & Jetpack Compose**

[![Version](https://img.shields.io/badge/version-2.5.1-0EA5E9?style=for-the-badge)](./CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--37)-34D399?style=for-the-badge&logo=android&logoColor=white)](./docs/COMPATIBILITY_MATRIX.md)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](./docs/BUILDING.md)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](./docs/ARCHITECTURE.md)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-EF4444?style=for-the-badge)](./LICENSE)

<br />

[![Subscribe on YouTube](https://img.shields.io/badge/YouTube-Subscribe%20%40trbfireops-CC0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/@trbfireops?sub_confirmation=1)
[![GitHub Repo](https://img.shields.io/badge/GitHub-Ayush--Khoj--Browser-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/hackoilll000/Ayush-Khoj-Browser)
[![Privacy](https://img.shields.io/badge/Telemetry-Zero-10B981?style=for-the-badge)](./PRIVACY.md)

*Original independent Android browser by **Ayush Mondal (Class 9th)** · Package ID: `com.ayushkhoj.browser`*

</div>

---

## Quick Navigation

[Overview](#project-overview) · [Download APK](#download--install) · [Features](#key-features) · [Screenshots & Demo](#screenshots--demonstration) · [Store Availability](#app-store--directory-availability) · [Privacy](#privacy--security) · [Docs](#documentation-index) · [FAQ](./FAQ.md) · [Support](./SUPPORT.md)

---

## Project Overview

**Ayush Khoj Browser (`AetherBrowse`)** is a lightweight, privacy-first **Android web browser** built in **Kotlin 2.4.21** and **Jetpack Compose (Material 3)**. It combines fast WebView browsing, **23 built-in search engines** (plus custom `%s` engines), unified Normal-mode login persistence across engine switches, zero-trace **Ghost Mode**, **safe HTTPS APK download verification**, deep visual customization (**20 palettes, 8 home layouts, 10 surface styles, 12 bundled SIL OFL fonts, customizable buttons, Liquid Glass top bar**), and **4 family-friendly user profile modes** (`Default`, `Minor`, `Adult`, and `Old / Senior`).

---

## Download & Install

### Download via Project File Explorer → Raw View
1. Open the repository root in the **Project File Explorer**.
2. Click the APK you want:
   - **`AyushKhoj_Debug_Optimized.APK`** — Latest `v2.5.1` (`versionCode = 6`, debug-signed, ~25 MB)
   - **`AyushKhoj-v2.5.0.apk`** — Archived `v2.5.0` (`versionCode = 5`, ~25 MB)
   - **`AyushKhoj-v2.4.apk`** — Archived `v2.4` (~26 MB)
3. Click **Raw View** / **Download raw file**.
4. On Android (`7.0+`, API 24–37), open the file and enable **Install unknown apps** when prompted.

### APK Artifacts & Verified SHA-256 Checksums

| File | Version | Variant | Size | Package ID | SHA-256 Checksum |
|---|---|---|---|---|---|
| `AyushKhoj_Debug_Optimized.APK` | `2.5.1` (code `6`) | Debug | 25 MB | `com.ayushkhoj.browser` | `4c6e1efd806aca169782715921096a621576af3f94341d2b33e44b1ea8011b60` |
| `AyushKhoj-v2.5.0.apk` | `2.5.0` (code `5`) | Debug | 25 MB | `com.ayushkhoj.browser` | `0122610de9b8bcd7a9c3b2bcd8ef8acbce67fea9385ddd7d1a80581e8aabb379` |
| `AyushKhoj-v2.4.apk` | `2.4` | Debug | 26 MB | `com.ayushkhoj.browser` | `6a0ad37a2619ab4c5a4e3d8a1034ff3541b32bfd865be9d439edcc6552115d77` |

*(Full installation & signing upgrade guide: [`docs/INSTALLATION.md`](./docs/INSTALLATION.md))*

---

## Official YouTube Channel

Follow updates, feature walkthroughs, and Android builds on **[@trbfireops](https://youtube.com/@trbfireops?si=guiDun6X6PYZ9Ri8)**:

[![Subscribe on YouTube](https://img.shields.io/badge/▶%20SUBSCRIBE-%40trbfireops%20on%20YouTube-CC0000?style=for-the-badge&logo=youtube&logoColor=white)](https://www.youtube.com/@trbfireops?sub_confirmation=1)

*Clicking the red Subscribe button opens YouTube with the official **Subscribe confirmation prompt** (neither YouTube nor Android allows silent auto-subscribing without user confirmation).*

---

## Key Features

- **23 Built-in Search Engines + Custom `%s` Engines** with unified Normal-mode cookie & OAuth 2.0 session persistence.
- **Zero-Trace Ghost Mode** with isolated cookies/storage, optional `FLAG_SECURE` screenshot blocking, and one-tap **Burn Vault**.
- **Safe APK Downloads & Threat Shield (`v2.5.1`):** Trusted HTTPS software sources (GitHub & release CDNs, F-Droid, IzzyOnDroid, GitLab, Codeberg, SourceForge, APKMirror, APKPure, Uptodown, Google Play, etc., strict exact/suffix match) download without warnings. Phishing hosts, Punycode (`xn--`), raw IPs, spoofed subdomains, HTTP installers, and unknown executables still warn with a working **Download Anyway / Proceed Anyway** bypass window.
- **Customization Studio:** **20 Dark-Fused & Light palettes** (All / Dark / Light filter), **8 Home Layouts**, **10 Surface Styles** (including **Liquid Glass**, **Glass Morph 2.0**, **Botanical Bento**, **Metallic M3**, **Editorial Minimal**), **12 bundled SIL OFL 1.1 fonts** + custom `.ttf/.otf` import, font weight & letter spacing, and **customizable buttons** (`Pill`, `Squircle`, `Soft`, `Sharp`).
- **One-Handed Ergonomics:** **Thumb-Zone Anchored Controls**, floating high-contrast Liquid Glass top bar, **Floating Media Control Pill** (real Mute/Unmute & `1×–2×` speed), and **Emerald AI Accent Lining**.
- **4 Family Profile Modes:** `Default` (unrestricted, 18+ OFF), `Minor` (locked 18+ Protection ON), `Adult` (toggleable), and `Old / Senior` (enlarged UI scale & typography).
- **Power & Offline Tools:** Resumable download manager, Reader Mode & on-device extractive summarizer, QR scanner/generator, Userscripts, Netscape HTML bookmark import/export, Mobile DevTools, **5 built-in offline games**, and optional loopback-only MCP bridge (OFF by default).

*(Full verified feature matrix including Beta/Experimental tags: [`docs/FEATURES.md`](./docs/FEATURES.md))*

---

## Brand Assets & Preview

<p align="center">
  <img src="./assets/promotional/social-preview-1280x640.png" alt="Ayush Khoj Browser Social Preview" width="48%" />
  &nbsp;
  <img src="./assets/promotional/feature-graphic-1024x500.png" alt="Ayush Khoj Browser Feature Graphic" width="48%" />
</p>

## Screenshots & Demonstration

- **Real Device Screenshots:** Pending capture on a physical Android device or local emulator (this cloud build environment has no ADB/emulator; no fake mockups are published). Capture checklist: [`assets/screenshots/README.md`](./assets/screenshots/README.md).
- **Demo Video & GIFs:** Complete storyboard, thumbnail (`assets/branding/video-thumbnail-1280x720.png`), and recording checklist: [`docs/DEMO_VIDEO_PLAN.md`](./docs/DEMO_VIDEO_PLAN.md) and [`assets/gifs/README.md`](./assets/gifs/README.md).

---

## App Store & Directory Availability

| Platform | Type | Status | Notes |
|---|---|---|---|
| **GitHub File Explorer / Raw View** | Direct APK | **Available** | `AyushKhoj_Debug_Optimized.APK` + archived APKs in root |
| **GitHub Releases** | Release Hosting | **Pending Tag Publish** | Ready to tag `v2.5.1` with signed APK + `SHA256SUMS.txt` |
| **Obtainium** | Update Tracker | **Ready after Release Tag** | Add `https://github.com/hackoilll000/Ayush-Khoj-Browser` |
| **Orion Store** | App Catalogue | **Metadata Prepared** | Entry at [`metadata/orion-store-entry.json`](./metadata/orion-store-entry.json); guide at [`docs/ORION_STORE_SUBMISSION.md`](./docs/ORION_STORE_SUBMISSION.md) (not yet submitted/approved; no fake badge added) |
| **F-Droid / IzzyOnDroid** | FOSS App Stores | **Blocked (Policy)** | Requires OSI-approved FOSS license, plugin cleanup & screenshots — see [`docs/DIRECTORY_SUBMISSION_GUIDES.md`](./docs/DIRECTORY_SUBMISSION_GUIDES.md) |

---

## Privacy & Security

- **Zero personal telemetry**, zero analytics SDKs, and zero ad SDKs.
- **On-device storage** via Room SQLite, DataStore Preferences, and hardware-backed `AndroidKeyStore` AES-256-GCM vault (`android:allowBackup="false"`).
- **Network Security:** `cleartextTrafficPermitted="false"` (loopback-only exception).
- Read the full policy in [`PRIVACY.md`](./PRIVACY.md), security reporting instructions in [`SECURITY.md`](./SECURITY.md), and every manifest permission in [`docs/PERMISSIONS.md`](./docs/PERMISSIONS.md).

---

## Repository Structure

```text
.
├── app/                     # Android Kotlin/Compose application source & resources
├── assets/
│   ├── banners/             # README hero banner (project-banner.png)
│   ├── branding/            # Dark/light logos, SVG mark, transparent PNG, adaptive layers, thumbnail
│   ├── gifs/                # GIF recording checklist & FFmpeg recipe
│   ├── icons/               # 1024/512/round/transparent PNG icons & favicons
│   ├── promotional/         # GitHub social preview (1280×640) & feature graphic (1024×500)
│   └── screenshots/         # Real-device screenshot capture checklist
├── docs/                    # Architecture, Building, Features, Installation, Permissions, Stores, Video
├── fastlane/                # Store metadata, changelogs (5 & 6), icon & feature graphic
├── metadata/                # app-metadata.json & orion-store-entry.json
├── .github/                 # CI workflow (build-apk.yml), Issue/PR templates, FUNDING.yml
├── AyushKhoj*.apk / .APK    # Pre-built latest (v2.5.1) & archived (v2.5.0, v2.4) APKs
├── SHA256SUMS.txt           # Verified SHA-256 checksums for all root APKs
├── PRIVACY.md               # Source-verified privacy policy
├── SECURITY.md              # Vulnerability reporting & checksum instructions
├── SUPPORT.md / FAQ.md      # Help & frequently asked questions
├── CHANGELOG.md             # Version history
├── CONTRIBUTING.md          # Contribution guide & coding standards
├── CODE_OF_CONDUCT.md       # Community conduct standards
├── NOTICE                   # Third-party Apache 2.0 / SIL OFL 1.1 attributions
└── LICENSE                  # All Rights Reserved license (Ayush Mondal)
```

---

## Documentation Index

- **Features & Status:** [`docs/FEATURES.md`](./docs/FEATURES.md)
- **Installation & Checksums:** [`docs/INSTALLATION.md`](./docs/INSTALLATION.md)
- **Building from Source:** [`docs/BUILDING.md`](./docs/BUILDING.md)
- **Architecture:** [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md)
- **Permissions:** [`docs/PERMISSIONS.md`](./docs/PERMISSIONS.md)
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
