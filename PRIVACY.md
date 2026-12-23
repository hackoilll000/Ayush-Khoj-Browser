# Privacy Policy — Ayush Khoj Browser (`AetherBrowse`)

**Effective Date:** 2026-12-22  
**Package ID:** `com.ayushkhoj.browser` · **Developer:** Ayush Mondal (`Class 9th`)  
**Version:** `2.5.1` (`versionCode = 6`)

> This policy accurately describes the actual runtime behavior verified in the source code. It does not make unsupported guarantees.

---

## 1. Summary

- **No developer-operated analytics, telemetry, crash-reporting, or advertising SDKs** are integrated.
- **No user account is required** to use Ayush Khoj Browser.
- **Browsing data stays locally on your device** in Room SQLite (`ayush_khoj_browser.db`), DataStore Preferences (`ayush_khoj_prefs`), and hardware-backed `AndroidKeyStore` encrypted vault storage (`ayush_khoj_secure_vault`).
- **Network traffic occurs only when you request it** — websites you visit, search engines you query, optional DNS-over-HTTPS presets you choose, and optional in-app GitHub release checks.

---

## 2. Data Stored Locally on Your Device

| Data Category | Storage Mechanism | Purpose |
|---|---|---|
| Open tabs, bookmarks, history, userscripts, download records | Room SQLite (`ayush_khoj_browser.db`) | Core browser functionality |
| Theme, layout, font, button, privacy, and profile settings | DataStore Preferences (`ayush_khoj_prefs`) | Persisting customization choices |
| Saved site passwords & backup encryption keys | `AndroidKeyStore` AES-256-GCM (`ayush_khoj_secure_vault`) | Local Password Vault & encrypted backups |
| Downloaded files | App-private storage (exported only when you choose via Android SAF) | Offline viewing & download management |

---

## 3. Ghost Mode (Zero-Trace Sessions)

When using **Ghost Mode**:
- Cookies, DOM storage, and session databases are isolated from Normal mode.
- Closing Ghost tabs or running **Burn Vault** clears Ghost history, form data, SSL preferences, and cached matches.
- Optional **Block Screenshots in Ghost Mode** sets `WindowManager.LayoutParams.FLAG_SECURE`.
- **Important limitation:** Ghost Mode cannot hide your traffic from your ISP, Wi-Fi administrator, or the websites you visit unless you separately use a trusted VPN or local Tor/SOCKS5 proxy.

---

## 4. Network Communication & Third-Party Services

Because this is a web browser, it connects to third-party servers **when you navigate, search, or trigger an action**:
1. **Websites & Search Engines You Open:** Subject to each site's own privacy policy and cookies (subject to your ad/tracker blocking & third-party cookie settings).
2. **Optional DNS-over-HTTPS (DoH) Presets:** If enabled, DNS queries are routed to your selected resolver (`System`, `Cloudflare`, `Quad9`, `AdGuard`, or custom URL).
3. **Optional GitHub OTA Update Check:** Fetches release metadata from `https://api.github.com/repos/hackoilll000/Ayush-Khoj-Browser/releases/latest`.
4. **Android System WebView:** Web pages are rendered by your device's installed Chromium-based Android System WebView, which is maintained by Google/OEM updates outside this app.
5. **Firebase Gradle Plugin Note:** `app/build.gradle.kts` currently retains the `com.google.gms.google-services` plugin and `platform(libs.firebase.bom)` declaration from the project template, **however all Firebase runtime SDK dependencies (`firebase-ai`, `firebase-firestore`, `firebase-auth`, App Check) are commented out** and unused at runtime.
6. **Optional On-Device MCP Bridge:** Loopback-only (`127.0.0.1`), **OFF by default**, Bearer-token protected, and excludes Ghost tabs.
7. **YouTube Link in About:** Tapping the red **Subscribe on YouTube** button launches an external browser/YouTube intent to `https://www.youtube.com/@trbfireops?sub_confirmation=1`.

---

## 5. Permissions Used

See [`docs/PERMISSIONS.md`](./docs/PERMISSIONS.md) for the complete manifest permission breakdown and justification. All dangerous permissions (`CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS`) are requested at runtime only when needed.

---

## 6. Android Backup Settings

- `android:allowBackup="false"` is set in `AndroidManifest.xml` so Android cloud backup does **not** automatically upload your browsing history, bookmarks, or vault data.
- Manual profile backups exported through **Settings → Backup & Restore** use password-derived AES-256-GCM encryption (PBKDF2-HMAC-SHA256).

---

## 7. Children's Safety & Profile Modes

- **Minor (Kids)** mode locks **18+ Content Protection & SafeSearch ON**.
- No personal data is collected from children or adults by the developer.

---

## 8. Contact & Policy Updates

- **Repository & Issues:** https://github.com/hackoilll000/Ayush-Khoj-Browser/issues
- **Security Advisories:** [`SECURITY.md`](./SECURITY.md)
