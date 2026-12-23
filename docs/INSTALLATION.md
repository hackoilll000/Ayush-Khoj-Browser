# Installation Guide — Ayush Khoj Browser (`v2.5.1`)

## Option 1: Download Pre-Built APK (Project File Explorer → Raw View)

1. Open the repository root in the **Project File Explorer**.
2. Choose the APK file you need:
   - **`AyushKhoj_Debug_Optimized.APK`** — Latest `v2.5.1` (`versionCode = 6`, debug-signed, ~26 MB)
   - **`AyushKhoj-v2.5.0.apk`** — Archived `v2.5.0` (`versionCode = 5`, ~25 MB)
   - **`AyushKhoj-v2.4.apk`** — Archived `v2.4` (~26 MB)
3. Click the APK file to open it.
4. Click **Raw View** / **Download raw file**.
5. Verify the checksum before installing (optional but recommended):
   ```bash
   sha256sum AyushKhoj_Debug_Optimized.APK
   ```
   Expected SHA-256 (`v2.5.1`): `515abd79f1de2783b8a48312e6a03e2dabf0f23015ef5c9f69c86fd60aadb22b`
6. Open the downloaded APK on your Android device (`Android 7.0+`, API 24–37).
7. When prompted, allow **Install unknown apps** for your file manager or browser.
8. Complete installation and launch **Ayush Khoj**.

## Option 2: GitHub Releases (Once Tagged Release Is Published)

Visit `https://github.com/hackoilll000/Ayush-Khoj-Browser/releases` and download the attached APK + `SHA256SUMS.txt`.

## Upgrade & Signing Certificate Note

Android only installs an update in place when both APKs share the **exact same signing certificate**.
- All current workspace APKs (`AyushKhoj_Debug_Optimized.APK`, `AyushKhoj-v2.5.0.apk`, `AyushKhoj-v2.4.apk`) are **debug-signed**.
- If you later install a **release-signed** APK, first export your settings/backup from **Settings → Backup & Restore**, uninstall the debug build, and install the release build.

## Minimum Requirements
- **OS:** Android `7.0` Nougat (`minSdk = 24`) or newer
- **CPU:** Universal (`arm64-v8a`, `armeabi-v7a`, `x86_64`) — pure Kotlin/Java/Compose with no custom NDK `.so` libraries
- **Engine:** Android System WebView (up-to-date version recommended)
