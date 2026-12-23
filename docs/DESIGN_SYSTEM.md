# Design System — Ayush Khoj Browser (`AetherBrowse`)

**Visual Direction:** Optical clarity, thumb-zone ergonomics, zero heavy GPU blur over scrolling WebView surfaces, and crisp WCAG AA+ contrast across **20 curated palettes**, **8 home layouts**, **10 surface design styles**, **12 locally bundled Google Fonts (SIL OFL 1.1)**, and **4 customizable button geometries**.

---

## 1. Color System — 20 Curated Presets (14 Dark-Fused + 6 Light)

Filterable live inside **Customization Studio** via `All (20)` · `Dark (14)` · `Light (6)`:

### Dark-Fused Themes (14)
| Preset | Primary Accent | Secondary / Highlight | Background | Intent |
|---|---|---|---|---|
| **Obsidian Pro** | `#3B82F6` | `#60A5FA` | `#0A0D14` | Balanced default dark chrome |
| **Obsidian Electrical** | `#38BDF8` | `#818CF8` | `#080B12` | High-energy cyan-indigo electrical glow |
| **AI Dev Terminal** | `#10B981` | `#38BDF8` | `#090D11` | Emerald developer console aesthetic |
| **Graphite Emerald** | `#34D399` | `#10B981` | `#101417` | Soft slate graphite with emerald lining |
| **Carbon Volt Media** | `#A3E635` | `#34D399` | `#0B0D0F` | Vivid lime volt accents for media players |
| **AI Studio Emerald** | `#2DD4BF` | `#10B981` | `#07110F` | Deep teal-emerald studio glass look |
| **Porsche Cobalt** | `#60A5FA` | `#3B82F6` | `#090C14` | Precision automotive cobalt blue |
| **Cobalt Terracotta** | `#E07A5F` | `#60A5FA` | `#0E121A` | Warm copper contrast over deep cobalt |
| **Gunmetal & Gold** | `#EAB308` | `#FDE047` | `#0D0E12` | Metallic gold executive trim |
| **Midnight Aurora** | `#8B5CF6` | `#22D3EE` | `#070B19` | Violet-cyan night gradient |
| **Nord Frost** | `#88C0D0` | `#81A1C1` | `#242933` | Polar arctic slate comfort |
| **Cyber Amber** | `#F59E0B` | `#FBBF24` | `#0B0B0D` | Warm amber terminal instrument |
| **Titanium Slate** | `#E2E8F0` | `#7DD3FC` | `#12151C` | Brushed neutral titanium contrast |
| **OLED Pitch Black** | `#60A5FA` | `#A5C8FF` | `#000000` | True `#000000` pixel-off battery saver |

### Clean Light Themes (6)
| Preset | Primary Accent | Secondary / Highlight | Background | Intent |
|---|---|---|---|---|
| **Creamy Porcelain** | `#1D4ED8` | `#3B82F6` | `#FAF8F5` | Warm paper daylight reading |
| **Solar Sand** | `#C2410C` | `#EA580C` | `#FCF7EE` | Sunlit terracotta editorial canvas |
| **Sage & Cream** | `#047857` | `#10B981` | `#F4F6F0` | Botanical calm daytime workspace |
| **Sage Paper Forest** | `#2D6A4F` | `#40916C` | `#F2F4EE` | Organic forest note-taking feel |
| **Mint Palm** | `#0F766E` | `#14B8A6` | `#EEF7F4` | Crisp cool mint productivity |
| **Alabaster Cobalt** | `#1E40AF` | `#3B82F6` | `#F4F6FA` | High-clarity alpine white + cobalt |

Plus **Custom Hex & R/G/B Sliders** and **Dynamic Gradient Background Sync** persisted via DataStore (`ThemeConfigJson`).

---

## 2. Typography — 12 Bundled SIL OFL 1.1 Fonts + Custom Import

All `.ttf` fonts live offline in `app/src/main/res/font/`:
- **Modern UI & Sans:** `Plus Jakarta Sans`, `Inter`, `Outfit`, `DM Sans`, `Manrope`, `Sora`, `Lexend`, `Space Grotesk`
- **Editorial Serif:** `Lora`, `Playfair Display`
- **Code & Technical Monospace:** `JetBrains Mono`, `Fira Code`
- **Controls:** Weight presets (`Light / Regular / Medium`), Letter Spacing slider, UI Scale (`75%–150%`), Web Text Zoom (`50%–200%`), and custom `.ttf` / `.otf` file picker import.

---

## 3. Home Layouts (8) & Surface Design Styles (10)

- **8 Home Layouts:** `Clean Discovery`, `Glass Luxury`, `Liquid Glass`, `Minimal Zen`, `Neon Cyber`, `Botanical Bento`, `Editorial Minimal`, `Classic Compact` (thumb-zone bottom dock).
- **10 Surface Styles:** `Glassmorphism`, `Glass Morph 2.0`, `Liquid Glass`, `Botanical Bento`, `Metallic M3`, `Editorial Minimal`, `Minimalist Zen`, `Material Soft`, `Neobrutalism`, `Cyber Terminal`.

---

## 4. Button Studio, Touch Targets & Liquid Glass Rules

- **Button Geometries:** `Pill` (`999.dp`), `Squircle` (`16.dp`), `Soft` (`12.dp`), `Sharp` (`6.dp`)
- **Button Styles:** `Filled`, `Tonal`, `Outlined`, `Liquid Glass Rim + Emerald AI Lining`
- **Accessible Touch Targets:** Configurable **48–60 dp** height slider (`Modifier.minimumInteractiveComponentSize()` enforced across controls).
- **Optical Blur Budget:** Heavy blur passes are never applied over live scrolling WebView content; floating bars rely on crisp dark/light scrims + subtle `1–2.dp` specular highlights so contrast stays legible over video thumbnails and busy articles.

---

## 5. Brand & Visual Assets

| Asset | Path | Dimensions |
|---|---|---|
| Adaptive App Icon | `assets/icons/app-icon-512.png` / `app-icon-1024.png` | `512×512`, `1024×1024` |
| Monochrome Adaptive Icon | `app/src/main/res/drawable/ic_launcher_monochrome.xml` | `108×108 dp` vector |
| Repo Banner | `assets/banners/project-banner.png` | `1280×420` |
| Social Preview / Open Graph | `assets/promotional/social-preview-1280x640.png` | `1280×640` |
| Play / Orion Feature Graphic | `assets/promotional/feature-graphic-1024x500.png` | `1024×500` |
| Complete UI Showcase Collage | `assets/promotional/ui-showcase-overview.png` | `1600×900` |
| 8 Edited UI Showcase Screens | `assets/screenshots/01..08-*.png` | `1080×2280` |
