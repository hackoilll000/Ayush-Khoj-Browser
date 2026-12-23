# Release Process & Store Publishing — Ayush Khoj Browser

This guide defines the repeatable release checklist for **Ayush Khoj Browser (`com.ayushkhoj.browser`)**.

## 1. Pre-Release Checklist
1. Confirm `versionCode` and `versionName` in `app/build.gradle.kts` match:
   - `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`
   - `CHANGELOG.md`
   - `metadata/app-metadata.json` and `metadata/orion-store-entry.json`
   - `docs/COMPATIBILITY_MATRIX.md` and `docs/INSTALLATION.md`
2. Refresh professionally edited UI showcase assets if any UI/palette/font changed:
   ```bash
   python3 scripts/generate_ui_showcase.py
   ```
3. Run repository integrity validation:
   ```bash
   python3 scripts/verify_repo.py
   ```
4. Run Android Lint and targeted unit tests:
   ```bash
   ./gradlew :app:lintDebug
   ./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.AyushKhojAuditTest"
   ```

## 2. Building Signed Release & Checksums
Set external signing environment variables (never commit `.jks` keystores or passwords):
```bash
export KEYSTORE_PATH=/path/to/upload.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
./gradlew assembleRelease
```
Update `SHA256SUMS.txt` alongside root APK files:
```bash
sha256sum AyushKhoj_Debug_Optimized.APK AyushKhoj-v2.5.0.apk AyushKhoj-v2.4.apk > SHA256SUMS.txt
sha256sum -c SHA256SUMS.txt
```

## 3. Publishing on GitHub & Directories
1. Push verified commits to `main`.
2. Create an annotated tag (`git tag -a v2.5.1 -m "Release v2.5.1"`) and publish a **GitHub Release** attaching the signed APK and `SHA256SUMS.txt`.
3. Follow [`docs/ORION_STORE_SUBMISSION.md`](./ORION_STORE_SUBMISSION.md) to submit `metadata/orion-store-entry.json` to `RookieEnough/Orion-Data`.
