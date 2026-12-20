# Copyright & Legal Disclaimers — Ayush Khoj Browser

**Copyright © 2026 Ayush Mondal (Class 9th). All Rights Reserved.**

## Ownership Declaration
- **App Display Name:** Ayush Khoj
- **Code Name:** AetherBrowse
- **Android Package ID:** `com.ayushkhoj.browser`
- **Repository Name:** `Ayush-Khoj-Browser`
- **Creator & Sole Author:** Ayush Mondal (Class 9th)

All original source code, visual identity, UI layouts, themes, icons, creator portrait asset, and documentation contained in this repository are protected under applicable copyright laws. **Do not copy, clone, rebrand, redistribute, or claim this project as your own** without explicit written permission from Ayush Mondal.

## Independent Browser Disclaimer
Ayush Khoj Browser is an independent personal browser application built from scratch by Ayush Mondal. It is **not affiliated with, endorsed by, or sponsored by** any third-party browser vendor, search engine operator, or website listed within the app. All third-party trademarks belong to their respective owners.

## AI-Generated Content Filter (BETA TESTING) Disclaimer
The optional **AI & Synthetic Content Filter (BETA)** feature uses on-device DOM heuristics, known content-farm domain filters, and standard web-only search parameters to *reduce* suspected AI-generated overviews, synthetic badges, and low-quality filler blocks.
- This feature is currently in **BETA TESTING**.
- It does **not** guarantee detection or removal of all AI-generated, synthetic, or factually inaccurate content on the internet.
- Heuristic filtering may occasionally hide legitimate human-written sections. Users can toggle this option ON or OFF anytime inside **Privacy Shield** or **Settings**.

## Privacy, Encryption & Stealth Statement
- Ayush Khoj Browser collects **zero personal telemetry** and runs **no analytics trackers**.
- Browsing history, bookmarks, settings, and userscripts remain strictly local on the user's device.
- **Unified Sessions:** Normal-mode logins/cookies persist across search engine switches so users do not have to sign in repeatedly. Ghost Mode keeps sessions isolated, does not persist history/cookies, and enables screenshot blocking (`FLAG_SECURE`).
- **Stealth Onion Mode:** Masks WebRTC, Geolocation, timezone, device/hardware APIs, and User-Agent inside WebView, and routes traffic through a local SOCKS5 proxy (`127.0.0.1:9050`) when available. Without a running local proxy, network IP anonymity is not provided by the browser alone.
- **Local Cryptography:** App Lock, Password Vault, and encrypted profile backups use hardware-backed `AndroidKeyStore`, PBKDF2-HMAC-SHA256, and AES-256-GCM cryptography. Note that no software on earth can honestly claim to be "100% unhackable" against compromised devices or nation-state adversaries.
