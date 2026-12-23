# Frequently Asked Questions (FAQ)

## General

**Q: Is Ayush Khoj Browser free to use?**  
Yes. Pre-built APKs in this repository are free to download and use personally.

**Q: Is the project open source under MIT / Apache / GPL?**  
No. The source code is publicly viewable for transparency, but the repository uses an **All Rights Reserved** license (see [`LICENSE`](./LICENSE)). Third-party libraries and bundled Google Fonts remain under Apache 2.0 / SIL Open Font License 1.1 (see [`NOTICE`](./NOTICE)).

**Q: Why does the codebase reference `AetherBrowse`?**  
`AetherBrowse` is the internal engine/codename defined in `BrowserConfig.kt` for **Ayush Khoj Browser (`com.ayushkhoj.browser`)**.

**Q: Is there an iOS or desktop version?**  
No. Ayush Khoj Browser is currently Android-only (`minSdk = 24`, Android 7.0+).

---

## Downloading & Updating

**Q: How do I download the latest APK from this repository?**  
Open the **Project File Explorer** (repository root), click `AyushKhoj_Debug_Optimized.APK`, and select **Raw View / Download raw file**. See [`docs/INSTALLATION.md`](./docs/INSTALLATION.md) for full steps.

**Q: Why did Android block installing an update over an older copy?**  
Android requires identical signing certificates for in-place updates. Workspace builds (`AyushKhoj_Debug_Optimized.APK`) are debug-signed; if you switch between a debug-signed APK and a release-signed APK, export your backup first, uninstall the old build, and install the new one.

**Q: Does Ayush Khoj block safe APK downloads from GitHub or F-Droid?**  
No (fixed in `v2.5.1`). Reputable HTTPS software sources (GitHub & release CDNs, F-Droid, IzzyOnDroid, GitLab, Codeberg, SourceForge, APKMirror, APKPure, Uptodown, Google Play, and official vendor sites) download without warnings. Unencrypted `http://` installers, spoofed domains (`github.com.evil.xyz`), known phishing hosts, and unknown executables still show a warning with a working **Download Anyway** button.

---

## Privacy & Profiles

**Q: Does the app collect telemetry or track me?**  
No. There are zero developer analytics, ad SDKs, or crash beacons. See [`PRIVACY.md`](./PRIVACY.md).

**Q: What is the difference between Default, Minor, Adult, and Old / Senior modes?**  
- **Default:** Unrestricted browsing with 18+ Protection **OFF** by default and full customization.
- **Minor (Kids):** Locks **18+ Content Protection & SafeSearch ON** so children cannot disable it.
- **Adult:** Full customization with user-toggleable 18+ Protection.
- **Old / Senior:** Automatically enlarges UI scale and typography for clearer reading.

**Q: Does clicking the red YouTube Subscribe button auto-subscribe silently?**  
No. Neither YouTube nor Android permits silent auto-subscribing without user consent. The button opens `https://www.youtube.com/@trbfireops?sub_confirmation=1`, which displays YouTube's official Subscribe confirmation dialog.
