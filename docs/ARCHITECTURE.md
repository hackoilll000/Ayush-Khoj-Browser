# Architecture Overview — Ayush Khoj Browser (`AetherBrowse`)

Ayush Khoj Browser follows a clean modular **MVVM + Repository** layout built with **Kotlin 2.4.21**, **Jetpack Compose (Material 3)**, **Coroutines/Flow**, **Room 2.7.0**, **DataStore 1.1.7**, **OkHttp 4.10.0**, **Moshi 1.15.2**, and **AndroidX WebKit 1.12.1**.

## Module & Package Layout

```text
app/src/main/java/com/example/
├── AyushKhojApp.kt              # Application entry point, ServiceLocator init, IO DB seeding
├── MainActivity.kt              # Single-activity Compose host, edge-to-edge, fullscreen & intent handling
├── core/
│   ├── audio/                   # Procedural PCM sound engine & TTS voice guide
│   ├── backup/                  # Password-encrypted AES-256-GCM backup export/import
│   ├── config/                  # BrowserConfig, Theme/Home/Surface/Font/Button/Profile enums
│   ├── di/                      # Lightweight manual ServiceLocator (no heavy DI framework)
│   ├── network/                 # ConnectivityHelper & DoH/network optimization engine
│   ├── notifications/           # Downloads, Media Playback & Privacy alert channels
│   ├── preferences/             # BrowserPreferences, DataStore PreferencesManager, ThemeConfigJson
│   ├── security/                # AndroidKeyStore SecureVault & RuntimeIntegrityGuard
│   └── utils/                   # Netscape HTML bookmark codec & PDF/MHTML/screenshot helpers
├── data/
│   ├── local/                   # BrowserDatabase (Room), Entities, DAOs & DefaultSeeds (23 engines)
│   └── repository/              # Repositories wrapping Room DAOs
├── downloads/
│   ├── BrowserDownloadService.kt # Foreground dataSync service
│   ├── DownloadEngine.kt        # Resumable OkHttp download manager
│   ├── MediaDetectionEngine.kt  # DOM inspection for long-press media downloads
│   └── PrivateExportManager.kt  # Explicit Android SAF export
├── engine/
│   ├── BrowserEngine.kt         # Engine abstraction interface
│   ├── WebViewEngine.kt         # Hardened Android WebView wrapper & lazy WebGL probe
│   ├── OmniboxIntelligence.kt   # Suggestions, URL detection & !bang parser
│   ├── PageSummarizer.kt        # On-device extractive summarizer
│   ├── FullscreenController.kt  # CustomView fullscreen video/game host
│   └── PerformanceAndGamingEngine.kt # Frame monitor & lazy GPU capability probe
├── mcp/
│   └── BrowserMcpServer.kt      # Loopback-only optional MCP bridge (OFF by default)
├── privacy/
│   ├── AdBlockerEngine.kt       # Tracker/ad request & cosmetic filtering
│   ├── AdultContentProtectionEngine.kt # Minor/Adult 18+ & SafeSearch enforcement
│   ├── AiContentFilter.kt       # Heuristic synthetic/AI-overview filter (BETA)
│   ├── BiometricAuthHelper.kt   # AndroidX Biometric prompt
│   ├── BurnVaultController.kt   # Ghost/session wipe workflow
│   ├── PrivacyScripts.kt        # GPC & anti-tracking JS injections
│   ├── StealthOnionController.kt # Local SOCKS5 & fingerprint hardening
│   ├── ThreatShieldEngine.kt    # Trusted HTTPS APK allowlist + phishing/raw-IP/HTTP interceptor
│   ├── UrlTrackingStripper.kt   # Tracking query parameter removal
│   ├── WebsiteLockController.kt # Same-origin / same-site navigation guard
│   └── YouTubeCompatibilityManager.kt
├── update/
│   └── GitHubOtaUpdater.kt      # GitHub Releases API check & SHA-256 verification
└── ui/
    ├── theme/                   # Theme.kt, LuxuryPalettes.kt, Color.kt, Type.kt, Shapes.kt
    ├── components/              # GlassPrimitives, AetherActionButton, InteractiveHomeMiniPreview
    ├── browser/                 # BrowserScreen, HomeSearchScreen, BrowserViewModel, TabSwitcher
    ├── games/                   # 5 built-in offline mini-games
    ├── onboarding/              # 4-stage onboarding & profile mode selector
    ├── panels/                  # Shield, SSL, Downloads, Bookmarks, History, DevTools, Security dialogs
    └── settings/                # SettingsScreen, CustomizationStudioScreen, AboutCreatorScreen
```

## Key Engineering Highlights
- **Cycle-Safe WebView Context Attachment:** `WebViewEngine.attachActivityContext` prevents `MutableContextWrapper` self-referential loops (`StackOverflowError`) across configuration changes and overlays.
- **Zero Heavy Blur Over Web Content:** Liquid Glass floating bars stay razor sharp without expensive GPU blur passes over live scrolling WebView surfaces.
- **Lazy Graphics Probing:** WebGL/WebGL2 capabilities are probed on separate canvases with immediate `WEBGL_lose_context` cleanup and only when the user opens **Performance Center**.
- **Strict Safe-Download Separation:** `ThreatShieldEngine` maintains a strict exact/suffix-matched allowlist for reputable HTTPS app sources while preserving full blocks and short-lived user-confirmed bypass tokens for unverified downloads.
