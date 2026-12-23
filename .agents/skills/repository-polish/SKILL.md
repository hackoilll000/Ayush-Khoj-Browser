---
name: repository-polish
description: Maintains Ayush Khoj Browser visual showcase screenshots, diagrams, metadata parity, and repository integrity checks cleanly without touching protected Stealth Onion views.
---

# Repository Polish & Visual Showcase Workflow (`Ayush Khoj Browser`)

## When to Apply
Use this skill whenever updating themes, fonts, layouts, buttons, documentation, release versions, or Orion Store / Fastlane assets in `hackoilll000/Ayush-Khoj-Browser`.

## Mandatory Rules
1. **Exclude Protected Screens:** Never capture or showcase **Stealth Onion Mode** in screenshots (`assets/screenshots/` or `fastlane/metadata/.../phoneScreenshots/`).
2. **Preserve Repository Identity:** Keep `applicationId = "com.ayushkhoj.browser"`, `Ayush Khoj` / `AetherBrowse`, `Ayush Mondal`, existing `LICENSE` (`All Rights Reserved`), and `@trbfireops` attribution untouched unless explicitly instructed otherwise.
3. **Sync Checksums & Metadata:** Whenever `app/build.gradle.kts` or root APKs change, refresh `SHA256SUMS.txt`, `metadata/app-metadata.json`, `metadata/orion-store-entry.json`, and `docs/INSTALLATION.md`.

## Standard Execution Pipeline
1. Regenerate all 8 `1080×2280` showcase screenshots, `assets/promotional/ui-showcase-overview.png`, diagrams, and Fastlane copies:
   ```bash
   python3 scripts/generate_ui_showcase.py
   ```
2. Visually inspect updated PNGs before updating README tables or store JSONs.
3. Run the automated repository integrity verifier:
   ```bash
   python3 scripts/verify_repo.py
   ```
4. Verify Android build & Lint:
   ```bash
   ./gradlew :app:lintDebug assembleDebug
   ```
