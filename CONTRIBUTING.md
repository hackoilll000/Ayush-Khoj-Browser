# Contributing to Ayush Khoj Browser

Thank you for your interest in improving **Ayush Khoj Browser (`com.ayushkhoj.browser`)**!

> **Important License Notice:** This repository is currently published under an **All Rights Reserved** license (see [`LICENSE`](./LICENSE)). Please read it carefully before copying, redistributing, or submitting code. By submitting a pull request, you agree to grant the copyright holder (Ayush Mondal) permission to review and incorporate your contribution into Ayush Khoj Browser.

## Ways to Help

- **Report Bugs:** Use the [Bug Report template](./.github/ISSUE_TEMPLATE/bug_report.yml) with your Android version, device model, and exact reproduction steps.
- **Suggest Enhancements:** Use the [Feature Request template](./.github/ISSUE_TEMPLATE/feature_request.yml).
- **Improve Documentation:** Fix typos, clarify troubleshooting steps, or add verified device compatibility notes.
- **Accessibility & UI Polish:** Help catch contrast issues, small touch targets (`< 48dp`), or layout glitches on tablets/foldables.

## Development Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/hackoilll000/Ayush-Khoj-Browser.git
   ```
2. Open in Android Studio (AGP `9.1.1`, Kotlin `2.4.21`, JDK 17).
3. Verify compilation before opening a PR:
   ```bash
   ./gradlew assembleDebug :app:compileDebugUnitTestKotlin
   ```
4. Never commit private keystores (`*.jks`), passwords, API keys, or `.env` files.

## Coding Standards

- Follow Kotlin + Jetpack Compose + Material 3 conventions.
- Use `MaterialTheme.colorScheme` / `LocalAetherTokens` instead of hardcoded hex strings.
- Enforce `>= 48.dp` touch targets and meaningful `contentDescription` values.
- Keep `signingConfigs` and `debug.keystore` untouched.
- Never fabricate benchmarks, features, or screenshots.
