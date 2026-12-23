# Orion Store Submission Guide — Ayush Khoj Browser

**Official Orion Store Resources:**
- Website: https://orionstore.io/
- Client Repository: https://github.com/RookieEnough/Orion-Store
- Catalog Data Repository: https://github.com/RookieEnough/Orion-Data
- Docs: https://rookieenough.github.io/Orion-Docs/

> **Honest Status:** This file prepares the verified metadata and steps for submission. **The app has NOT yet been submitted or approved on Orion Store.**

---

## 1. Current Metadata Status (`metadata/orion-store-entry.json`)

| Field | Value | Status |
|---|---|---|
| `name` | `Ayush Khoj Browser` | Verified |
| `id` | `ayush-khoj-browser` | Verified (unique slug) |
| `packageName` | `com.ayushkhoj.browser` | Verified (`app/build.gradle.kts`) |
| `latestVersion` | `2.5.1` (`versionCode = 6`) | Verified |
| `category` | `Browser` | Verified |
| `platform` | `Android` | Verified |
| `author` | `Ayush Mondal` | Verified |
| `repoUrl` | `https://github.com/hackoilll000/Ayush-Khoj-Browser` | Verified |
| `githubRepo` | `hackoilll000/Ayush-Khoj-Browser` | Verified |
| `icon` | `https://raw.githubusercontent.com/hackoilll000/Ayush-Khoj-Browser/main/assets/icons/app-icon-512.png` | **Needs push to `main`** to go live |
| `screenshots` | 8 UI & feature showcase PNGs (`assets/screenshots/01..08-*.png`) | Populated in `metadata/orion-store-entry.json` (needs push to `main` to go live) |
| Release APK | Tagged GitHub Release `v2.5.1` | **Pending manual release publish** |

> **Important License Check:** Orion Store focuses on handpicked FOSS and cleaned apps. Because `LICENSE` is currently **All Rights Reserved**, confirm Orion Store's acceptance policy before submitting — or explicitly decide whether to adopt an OSI-approved license (e.g., Apache 2.0, MIT, GPL-3.0-or-later).

---

## 2. Step-by-Step Submission Procedure

### Prerequisites
1. Push all committed assets (including `assets/icons/app-icon-512.png` and real screenshots) to the `main` branch of `https://github.com/hackoilll000/Ayush-Khoj-Browser`.
2. Publish a **tagged GitHub Release** (e.g. `v2.5.1`) attaching a consistently signed APK (`AyushKhoj-v2.5.1.apk`) and `SHA256SUMS.txt`.
3. Update `"screenshots"` in `metadata/orion-store-entry.json` with the verified `https://raw.githubusercontent.com/hackoilll000/Ayush-Khoj-Browser/main/assets/screenshots/...` URLs.
4. Validate JSON syntax:
   ```bash
   python3 -m json.tool metadata/orion-store-entry.json
   ```

### Submitting via `RookieEnough/Orion-Data`
1. Fork `https://github.com/RookieEnough/Orion-Data`.
2. Open `apps.json` and append the object from `metadata/orion-store-entry.json` (preserving repository formatting and camelCase keys).
3. Keep the Pull Request scoped strictly to adding `ayush-khoj-browser`.
4. Open a PR against `main` of `RookieEnough/Orion-Data` — or submit through the Orion Store Android client's built-in submission flow.
5. Wait for maintainer review and approval.

---

## 3. Official Orion Store Developer Badge Integration (After Approval)

Once approved and live in Orion Store:
1. Open the **Orion Store** app on your Android device.
2. Tap the **"Orion Store"** title in the header **7 times** to unlock **Developer Mode**.
3. Open your **Ayush Khoj Browser** detail page inside Orion Store.
4. Expand **Developer Deep Links**.
5. Copy the official **Markdown Badge** and paste it into the badges row at the top of `README.md` (do **not** invent a fake badge before approval).
