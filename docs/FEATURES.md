# Complete Feature Documentation — Ayush Khoj Browser (`v2.5.1`)

Every feature listed below is verified directly against the Kotlin source code under `app/src/main/java/com/example/`. Features are strictly tagged as **Implemented**, **Beta / Experimental**, or **Planned**.

---

## 1. Browsing, Search & Navigation (`Implemented`)

- **23 Built-in Search Engines + Custom `%s` Engines** (`DefaultSeeds.kt`, `OmniboxIntelligence.kt`)
  - *What it does:* Lets you search across DuckDuckGo, Google, Startpage, Perplexity, Kagi, Bing, Yahoo, Ecosia, Qwant, Mojeek, SearXNG, Yandex, Baidu, Wikipedia, YouTube, GitHub, Reddit, Stack Overflow, MDN, WolframAlpha, Internet Archive, Amazon, and Play Store — or add your own `%s` template.
  - *Access:* Tap the engine pill inside the search bar or **Menu → Search Engines**.
- **Unified Login Sessions vs. Zero-Trace Ghost Mode** (`WebViewEngine.kt`, `BurnVaultController.kt`)
  - *What it does:* Normal mode keeps cookies and OAuth 2.0 logins active when switching search engines. Ghost mode isolates cookies/storage, blocks JS storage/beacons, optionally enables `FLAG_SECURE`, and wipes session artifacts on close.
  - *Limitation:* Ghost mode does not mask traffic from your ISP/Wi-Fi without an external VPN or local Tor proxy.
- **Smart Omnibox** (`OmniboxIntelligence.kt`)
  - *What it does:* Local autocomplete, bookmark/history suggestions, `!bang` shortcuts, Paste & Go, and Voice Search (`RecognizerIntent`).
- **Multi-Tab Management, Sleeping Tabs & Split Screen** (`TabSwitcherScreen.kt`, `VerticalTabDrawerContent.kt`)
  - *What it does:* Visual Grid, Minimal List, Stacked Carousel, Compact Strip, vertical drawer, Sleeping Tabs (`maxLiveWebViews = 3` default), pin/mute/duplicate, Undo Close, and Dual Split Screen.
- **Reader Mode & Extractive Page Summarizer** (`PageSummarizer.kt`)
  - *What it does:* Distraction-free reading and strictly on-device extractive bullet summaries (no cloud LLM required).
- **Resumable Download Manager & Private Viewer** (`DownloadEngine.kt`, `BrowserDownloadService.kt`, `InternalMediaViewers.kt`)
  - *What it does:* Foreground `dataSync` download service, category sorting, SHA-256 verification, internal image/PDF/media viewers, and explicit SAF export.
- **Additional Power Tools**
  - QR Code Scanner/Generator (`QrCodeDialog.kt`, ZXing `3.5.3`), Userscripts (`LibraryAndDevToolsPanels.kt`), Netscape HTML Bookmark Import/Export (`BookmarkHtmlCodec.kt`), Find in Page, Mobile DevTools (Console/Network log), Forced Algorithmic Dark Mode, Picture-in-Picture (`supportsPictureInPicture="true"`), and **5 Built-in Offline Games** (Dino Runner, Carrom, Ludo, 2048, Tic-Tac-Toe under `ui/games/`).

---

## 2. Customization Studio & Visual Design (`Implemented`)

- **20 Color Palettes (Dark-Fused & Light)** (`BrowserConfig.kt`, `LuxuryPalettes.kt`)
  - *Access:* **Menu → Settings → Customization Studio** (filter by **All / Dark / Light**).
- **8 Home Layout Styles:** Clean Discovery, Glass Luxury, Liquid Glass, Minimal Zen, Neon Cyber, Botanical Bento, Editorial Minimal, Classic Compact.
- **10 Surface Design Styles:** Glassmorphism, Glass Morph 2.0, Liquid Glass, Botanical Bento, Metallic M3, Editorial Minimal, Minimalist Zen, Material Soft, Neobrutalism, Cyber Terminal.
- **12 Bundled Local Fonts (SIL OFL 1.1) + Custom `.ttf/.otf` Import** (`app/src/main/res/font/`, `Type.kt`): Plus Jakarta Sans, Inter, Outfit, DM Sans, Manrope, Sora, Lexend, Space Grotesk, Lora, Playfair Display, JetBrains Mono, Fira Code.
- **Typography & Button Studio:** Font Weight (`Light`, `Regular`, `Medium`), Letter Spacing, UI Scale, Web Text Zoom (50%–200%), Button Shape (`Pill`, `Squircle`, `Soft`, `Sharp`), Button Style (`Filled`, `Tonal`, `Outlined`, `Liquid Glass`), and Height (`48–60 dp`).
- **Motion & Ergonomics:** Animation speed presets, `Reduced Motion`, **Thumb-Zone Anchored Controls**, **Liquid Glass Floating Top Bar**, **Floating Media Control Pill** (real Mute/Unmute & `1× / 1.25× / 1.5× / 2×` speed), **Emerald AI Accent Lining**, **Restrict Blur to Floating Layers**, JSON theme export/import, and procedural PCM sound effects (`BrowserSoundEngine.kt`).

---

## 3. Privacy, Security & Safety (`Implemented` + `Beta`)

- **Safe Downloads & Threat Shield** (`ThreatShieldEngine.kt`) — **`Implemented`**
  - Trusted HTTPS software/APK sources (GitHub & release CDNs, F-Droid, IzzyOnDroid, GitLab, Codeberg, SourceForge, APKMirror, APKPure, Uptodown, Google Play, etc., matched strictly by exact domain or `.domain` suffix) download cleanly without warnings.
  - Flags credential-in-URL spoofs, Punycode (`xn--`), raw/obfuscated IP URLs, known phishing/malware domains, unencrypted `http://` installers, spoofed subdomains (`github.com.evil.xyz`), and unknown executables — with a working **Download Anyway / Proceed Anyway** bypass window.
- **Ad & Tracker Blocking + DoH Presets** (`AdBlockerEngine.kt`, `NetworkOptimizationEngine.kt`) — **`Implemented`**
- **Website Lock** (`WebsiteLockController.kt`) — **`Implemented`** (3-state origin/same-site navigation guard blocking unexpected redirects/popups).
- **4 Family Profile Modes** (`OnboardingScreen.kt`, `BrowserPreferences.kt`) — **`Implemented`**
  - `Default` (unrestricted, 18+ OFF), `Minor` (locked 18+ Protection & SafeSearch ON), `Adult` (user-toggleable), `Old / Senior` (enlarged UI scale & typography).
- **Local Cryptography & Vault** (`SecureVault.kt`, `BiometricAuthHelper.kt`, `EncryptedBackupManager.kt`) — **`Implemented`** (`AndroidKeyStore` AES-256-GCM Password Vault, PBKDF2-HMAC-SHA256 encrypted backups, Biometric App Lock, Burn Vault).
- **AI & Synthetic Content Filter** (`AiContentFilter.kt`) — **`Beta / Experimental`**
  - Heuristic on-device filter reducing suspected AI overview cards and known content-farm domains. Not guaranteed to catch all synthetic content.
- **Stealth Onion Mode** (`StealthOnionController.kt`) — **`Partially Implemented / Proxy-Dependent`**
  - Masks WebRTC/Geolocation/timezone/hardware hints and User-Agent; routes traffic via `127.0.0.1:9050` **only if the user runs a local Tor/SOCKS5 proxy app separately**.
- **On-Device MCP Bridge** (`BrowserMcpServer.kt`) — **`Implemented (Advanced, OFF by default)`**
  - Loopback-only (`127.0.0.1`), 256-bit Bearer-token protected, Ghost tabs strictly excluded.

---

## 4. Planned / Not Yet Implemented

- Physical-device demo video & optional raw screencaps (8 edited UI showcase PNGs are included in `assets/screenshots/`; Stealth Onion Mode is intentionally excluded from screenshots).
- Consistent private release keystore & published GitHub Release tag (enabling Obtainium and Orion Store submission).
- Optional FOSS-compatible relicensing & plugin cleanup if targeting F-Droid / IzzyOnDroid.
