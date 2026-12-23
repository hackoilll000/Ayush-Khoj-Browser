# Troubleshooting Guide — Ayush Khoj Browser (`v2.5.1`)

## 1. APK Installation Fails ("App not installed" / Conflict)
- **Cause:** Switching between a **debug-signed** APK (`AyushKhoj_Debug_Optimized.APK`) and a **release-signed** APK rejects in-place updates on Android due to mismatched signing certificates.
- **Fix:**
  1. Open **Settings → Backup & Restore** and export an encrypted `.akb` backup.
  2. Uninstall the existing **Ayush Khoj** package.
  3. Install the new APK and verify **Install unknown apps** is allowed for your file manager/browser.
  4. Import your `.akb` backup to restore tabs, bookmarks, and themes.

## 2. APK Download Shows "Harmful App / Website Warning"
- **Expected in `v2.5.1`:** Trusted HTTPS sources (`github.com`, `objects.githubusercontent.com`, `f-droid.org`, `apt.izzysoft.de`, `gitlab.com`, `codeberg.org`, `apkmirror.com`, `apkpure.com`, `uptodown.com`, `sourceforge.net`, `play.google.com`) download cleanly without false popups.
- **If an unknown or HTTP APK triggers the warning:**
  - Tap **Close Site Safely** if you did not expect an installer download.
  - Only tap **Proceed Anyway / Download Anyway** if you verified the host and SHA-256 checksum; this grants a **20-second** scoped bypass token (`allowTemporarily`) for that exact host/download.

## 3. Page Rendering / Video Playback Issues
- Ensure **Android System WebView** is up to date from your app store or system updater.
- If a site breaks under strict tracker/script blocking, toggle **Shield** from the top bar or **AdBlocker** for that session.
- If external apps fail to play background audio cleanly, use the thumb-zone **Floating Media Control Pill** for direct in-page **Mute / Unmute** and **1×–2×** speed control.

## 4. Minor / Senior Profile Controls Look Locked or Enlarged
- **Minor (Kids) Profile:** Intentionally locks **18+ Content Protection** and **SafeSearch** ON. Switch profile under **Settings → Profile Mode**.
- **Old / Senior Profile:** Automatically bumps UI & font scale for high-contrast readability (`125%`). Adjust scale back under **Customization Studio** or switch to `Default` profile.

## 5. Build Errors in Cloud or Offline Environments
- Verify Java **JDK 17** and Android `compileSdk = 37`.
- Never place secrets in `local.properties`; see [`docs/BUILDING.md`](./BUILDING.md).
- Run `python3 scripts/verify_repo.py` to catch broken documentation links, invalid JSON metadata, or mismatched `SHA256SUMS.txt` entries.
