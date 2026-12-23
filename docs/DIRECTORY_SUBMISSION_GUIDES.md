# Open-Source & Independent Android Directory Submission Guides

Clearly distinguishing **catalogue listings**, **repository-based update trackers**, and **app-store distribution**.

| Platform | Distribution Type | Current Readiness | Key Blocker / Next Action |
|---|---|---|---|
| **GitHub Releases** | Direct binary hosting | **Ready to Publish** | Create tag `v2.5.1` + upload signed APK & `SHA256SUMS.txt` |
| **Obtainium** | Repo-based update tracker | **Ready after Release Tag** | Tracks `https://github.com/hackoilll000/Ayush-Khoj-Browser` Releases automatically |
| **Orion Store** | GitHub-powered app catalogue | **Metadata Ready (Pending Review)** | Push assets, publish release tag, add real screenshots, verify FOSS license policy ([guide](./ORION_STORE_SUBMISSION.md)) |
| **IzzyOnDroid** | Third-party F-Droid-style repo | **Blocked (Policy)** | Requires OSI-approved FOSS license, tagged release APK, Fastlane screenshots, clean static scan |
| **F-Droid (Main Repo)** | Source-built FOSS app store | **Blocked (Policy)** | Requires OSI-approved FOSS license, removing `google-services` / `firebase-bom`, reproducible build recipe |
| **Google Play Store** | Commercial app store | **Requires Prep** | Requires release keystore AAB, privacy policy URL, Play listing screenshots, `REQUEST_INSTALL_PACKAGES` justification |

---

## 1. Obtainium (Repository-Based Update Tracker)
- **Eligibility:** Any public GitHub repo with tagged Releases containing APK assets. No FOSS license gate.
- **How Users Track Updates:**
  1. Install Obtainium from `https://github.com/ImranR98/Obtainium/releases`.
  2. Add URL: `https://github.com/hackoilll000/Ayush-Khoj-Browser`.
  3. Recommended asset filter: `AyushKhoj.*\.apk$` (or universal APK filename).
  4. Tip: Users tracking many repos can set a free read-only GitHub PAT in Obtainium Settings to avoid the 60 req/hr API rate limit.
- **Best Practice:** Attach **one** consistently signed universal APK per GitHub Release tag so users get seamless in-place updates.

## 2. F-Droid (Source-Built FOSS App Store)
- **Official Guide:** https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/
- **Requirements Checked Against This Repo:**
  - *License:* **FAIL** — `LICENSE` is *All Rights Reserved* (must be GPL/Apache-2.0/MIT/etc.).
  - *No Proprietary Deps:* **NEEDS CLEANUP** — remove unused `com.google.gms.google-services` plugin and `platform(libs.firebase.bom)` from `app/build.gradle.kts`.
  - *No Hidden Self-Updaters / External Binaries:* Review `GitHubOtaUpdater` & `REQUEST_INSTALL_PACKAGES` (F-Droid typically requires disabling in-app self-updaters in the `fdroid` build flavor).
  - *Reproducible Builds:* Ensure deterministic builds with no hardcoded timestamps or local paths.
  - *Metadata:* Fastlane icon (`fastlane/metadata/android/en-US/images/icon.png` — **Done**), feature graphic (`featureGraphic.png` — **Done**), descriptions & changelog (**Done**), real screenshots (**Pending**).

## 3. IzzyOnDroid (Curated Pre-Built FOSS Repo)
- **Policy:** https://izzyondroid.org/docs/general/AppInclusionPolicy/
- **Requirements:** OSI-approved FOSS license, public tagged GitHub Release APK signed with a consistent key, reproducible/clean dependency scan, Fastlane screenshots, and disclosure of any anti-features.

## 4. GitHub Releases (Direct Distribution)
- Use `.github/workflows/build-apk.yml` (manual `release` dispatch with GitHub Secrets `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) or upload your locally signed release APK and `SHA256SUMS.txt` under a new GitHub Release tag `v2.5.1`.
- Never mix debug-signed APKs and release-signed APKs under the same upgrade stream.
