# Universal Android Distribution Compatibility Matrix & Diagnostic Report

**App:** Ayush Khoj Browser (`AetherBrowse`) · **Package ID:** `com.ayushkhoj.browser`  
**Version:** `2.5.1` (`versionCode = 6`) · **SDK Range:** `minSdk = 24` (Android 7.0+) → `targetSdk = 37` (`compileSdk = 37`)  
**Audit Date:** 2026-12-22

---

## 1. Master Platform Compatibility Matrix

| Platform | Source Compatibility | Binary Format | Update Support | Current Eligibility & Status |
|---|---|---|---|---|
| **GitHub File Explorer / Raw View** | Public repo | Pre-built APK (`AyushKhoj_Debug_Optimized.APK`, archived APKs) | Manual download via Raw View | **Ready (Active)** — APKs stored directly in repo root |
| **GitHub Releases** | Public repo + tags | Developer-signed APK + `SHA256SUMS.txt` | Release-based | **Ready (Needs Release Tag/Upload)** — Publish tagged release (`v2.5.1`) with consistent signing key |
| **Obtainium** | GitHub Releases URL | Universal APK | Automatic release tracking | **Ready once Release Asset published** — Use stable naming like `AyushKhoj-v2.5.1.apk` |
| **F-Droid (Main Repo)** | Source build required | Reproducible F-Droid-built APK | Repository-managed | **BLOCKED (Policy)** — Current `LICENSE` is *All Rights Reserved* (must be OSI-approved FOSS license); remove unused `google-services` plugin & `firebase-bom` before submitting |
| **IzzyOnDroid** | Public GitHub Releases | Developer-signed APK | Repository-managed | **BLOCKED (Policy)** — Requires OSI-approved FOSS license, tagged GitHub Release APK, and clean dependency scan |
| **Direct APK Sideload (Android Installer)** | N/A | Universal Debug APK (pure Kotlin/Java + Compose, no custom NDK `.so`) | Same-signature upgrade only | **Ready (Active)** — Verified build; requires *Install unknown apps* toggle |
| **Codeberg / Forgejo / GitLab Mirrors** | Git mirror | APK / release assets | Mirror release-based | **Optional** — Requires manual mirroring by repository owner |
| **Self-Hosted F-Droid Repo (`fdroidserver`)** | N/A (binary index) | Developer-signed APK | Repository client (Neo Store, Droid-ify, F-Droid) | **Compatible for private/personal repo** once release signing & metadata icons/screenshots are added |
| **Google Play Store** | N/A | Signed AAB (required) | Store-managed | **Requires Prep** — Needs release upload keystore, privacy policy URL, Play listing screenshots, and review of `REQUEST_INSTALL_PACKAGES` justification |

> **Policy References:**  
> - F-Droid Quick Start: https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/  
> - IzzyOnDroid Inclusion Policy: https://izzyondroid.org/docs/general/AppInclusionPolicy/

---

## 2. Diagnostic Findings (Real Verified Audit)

### CRITICAL
- None blocking compilation or installation. `compile_applet`, `:app:compileDebugUnitTestKotlin`, and `assembleDebug` all succeed cleanly.

### HIGH
1. **License Blocks FOSS Stores (`LICENSE`):** Repository uses **All Rights Reserved**. F-Droid, IzzyOnDroid, and most FOSS catalogues strictly require an OSI-approved license (e.g., Apache 2.0, MIT, GPL-3.0-or-later). *Action:* Only change if the author (Ayush Mondal) explicitly chooses to relicense.
2. **Debug Signing on Workspace APKs:** Workspace APKs are signed with `debug.keystore` (`androiddebugkey`). Do **not** mix debug-signed and release-signed APKs for updates—Android rejects mismatched certificates. *Action:* Keep a single private release keystore outside Git for public GitHub Releases.
3. **Sensitive Permission (`REQUEST_INSTALL_PACKAGES`):** Declared in `AndroidManifest.xml:17`. Some app stores (especially Google Play) require a strict policy justification or removal if not core to an APK manager/updater flow.

### MEDIUM
1. **Unused Google Services Gradle Plugin & `firebase-bom`:** `app/build.gradle.kts` applies `com.google.gms.google-services` and declares `platform(libs.firebase.bom)` even though all Firebase runtime SDK dependencies are commented out. FOSS build scanners (F-Droid/IzzyOnDroid) may flag this during static analysis.
2. **Fastlane Visual Assets Populated:** `fastlane/metadata/android/en-US/images/icon.png`, `featureGraphic.png`, and 8 studio-edited `phoneScreenshots/` are now synced cleanly via `scripts/generate_ui_showcase.py`. (Physical-device raw screencaps can optionally replace or supplement them using `docs/SCREENSHOT_GUIDE.md`.)
3. **No Published Release Tag Yet:** Creating a tagged GitHub Release (`v2.5.1`) with attached APK + `SHA256SUMS.txt` unlocks Obtainium and release-based update tracking.

### LOW
1. **Stale `NOTICE` and `README.md`:** **Fixed** — updated to reflect all 12 bundled Google Fonts, ZXing, `v2.5.1` features, 8 UI showcase screenshots, and Project File Explorer Raw View instructions.
2. **Missing Issue/PR Templates & Community Docs:** **Fixed** — added `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, `CHANGELOG.md`, and `.github/` templates.
3. **Missing `SHA256SUMS.txt` Automation:** **Fixed** — upgraded `.github/workflows/build-apk.yml` to run `scripts/verify_repo.py`, Android Lint, unit tests, APK size validation, and `SHA256SUMS.txt` generation.

### INFORMATIONAL
- **Universal CPU Architecture Support:** Pure Kotlin/Java/Jetpack Compose app with no custom NDK native libraries (`.so`), so the universal APK works across `arm64-v8a`, `armeabi-v7a`, and `x86_64` Android devices on API 24+ (using system WebView).
- **`dependenciesInfo { includeInApk = false }`:** Already enabled in `app/build.gradle.kts` — great for privacy/reproducibility!
- **Hardware Requirements:** Camera, Microphone, GPS, and Fingerprint all have `android:required="false"`, so tablets and budget phones without those sensors are never excluded.

---

## 3. Signing & Update Identity Record

- **Debug Keystore:** Used strictly for workspace/testing builds (`AyushKhoj_Debug_Optimized.APK`). Do not distribute debug builds as permanent Play Store releases.
- **Release Keystore:** Configured via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload`). Never commit `.jks` files or passwords to Git.
- **Upgrade Rule:** Users updating from `debug` → `release` (or vice versa) must export backups/settings first, uninstall the old certificate build, then install the new one.

---

## 4. Testing Matrix Status (Honest Cloud Environment Disclosure)

- **Verified in Cloud:** Kotlin compilation (`compile_applet`), unit-test source compilation (`:app:compileDebugUnitTestKotlin`), Debug APK packaging (`assembleDebug`), manifest inspection, and SHA-256 checksum computation.
- **Not Executed in Cloud:** Physical-device / Android Emulator UI tests (no ADB/emulator available in this build container). Please run smoke tests on a real Android 7.0–15+ device before publishing a production release tag.
