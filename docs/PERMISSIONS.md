# Permissions Reference — Ayush Khoj Browser

Every permission below is verified directly against `app/src/main/AndroidManifest.xml`.

## Install-Time Permissions (Normal)

| Permission | Why It Is Needed |
|---|---|
| `INTERNET` | Loading web pages, search queries, downloads, and optional GitHub update checks |
| `ACCESS_NETWORK_STATE` | Detecting offline status to show the Offline Hub / retry controls |
| `FOREGROUND_SERVICE` | Keeping active downloads and media playback reliable in the background |
| `FOREGROUND_SERVICE_DATA_SYNC` | Used by `BrowserDownloadService` for resumable downloads |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Supporting uninterrupted foreground media playback controls |
| `WAKE_LOCK` | Preventing interrupted active file downloads |
| `USE_BIOMETRIC` | Optional Biometric App Lock & Password Vault unlock |

## Runtime-Requested Permissions (Optional / User-Triggered)

| Permission | When Requested |
|---|---|
| `POST_NOTIFICATIONS` | Android 13+: download progress, media controls, and privacy alert notifications |
| `CAMERA` | Only when a website requests camera access (e.g. web video call or QR scan) |
| `RECORD_AUDIO` | Only when a website requests microphone access |
| `MODIFY_AUDIO_SETTINGS` | Web audio routing for media/calls |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Only when a website requests location and hardware lockdown/Ghost mode allows it |

## Special & Legacy Permissions

| Permission | Justification & Store Note |
|---|---|
| `REQUEST_INSTALL_PACKAGES` | Allows launching Android's package installer for user-confirmed APK updates from GitHub Releases / downloads. *Note: Google Play requires strict policy justification for this permission.* |
| `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) | Legacy storage compatibility **strictly capped at Android 9 (API 28)** for Scoped Storage compliance. On Android 10+, files use app-private storage + Android SAF export. |

## Optional Hardware Features (`android:required="false"`)

- `android.hardware.camera`
- `android.hardware.microphone`
- `android.hardware.location.gps`
- `android.hardware.fingerprint`

Devices lacking these sensors (tablets, Chromebooks, budget phones) are **never** excluded.
