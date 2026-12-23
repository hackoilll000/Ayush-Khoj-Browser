# Building from Source — Ayush Khoj Browser

## Toolchain Requirements (Verified in `gradle/libs.versions.toml`)
- **Android Gradle Plugin (AGP):** `9.1.1`
- **Kotlin:** `2.4.21`
- **KSP:** `2.3.14`
- **JDK:** `17` (Java 11 bytecode compatibility target)
- **SDK:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`

## Commands

```bash
# Clone the repository
git clone https://github.com/hackoilll000/Ayush-Khoj-Browser.git
cd Ayush-Khoj-Browser

# Build Debug APK
./gradlew assembleDebug

# Compile unit tests
./gradlew :app:compileDebugUnitTestKotlin

# Compute checksum
sha256sum app/build/outputs/apk/debug/app-debug.apk
```

## Release Builds (R8 Minified & Resource Shrunk)

Release builds enable `isMinifyEnabled = true`, `isShrinkResources = true`, `-allowaccessmodification`, and release `Log` stripping via `app/proguard-rules.pro`.

Provide your own private keystore via environment variables (never commit `.jks` files or passwords):

```bash
export KEYSTORE_PATH=/path/to/your-release.jks
export STORE_PASSWORD='your-store-password'
export KEY_PASSWORD='your-key-password'
./gradlew assembleRelease
```

Outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`

## Important Build Notes
- `dependenciesInfo { includeInApk = false }` is enabled for cleaner APK metadata.
- Never commit `local.properties`, `.env`, `*.jks`, or signing passwords.
- `app/build.gradle.kts` keeps `google-services` plugin (`MissingGoogleServicesStrategy.WARN`) from the project template; all Firebase runtime SDKs are commented out.
