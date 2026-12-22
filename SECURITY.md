# Security Policy — Ayush Khoj Browser

## Supported Versions

| Version | Supported |
|---|---|
| `2.5.x` (`versionCode 5`) | Yes |
| `2.4.x` and earlier | No (upgrade recommended) |

## Reporting a Vulnerability

If you discover a security vulnerability in **Ayush Khoj Browser (`com.ayushkhoj.browser`)**:

1. **Do not** disclose the exploit publicly in an open issue before a fix is ready.
2. Open a **private Security Advisory** via GitHub:
   `https://github.com/hackoilll000/Ayush-Khoj-Browser/security/advisories/new`
3. Include:
   - App version (`versionName` / `versionCode`) and Android OS version
   - Exact steps to reproduce
   - Impact assessment and suggested fix (if any)

## Security Architecture Highlights (Verified)

- **Zero personal telemetry** and no analytics/tracking SDKs.
- **Network Security:** `cleartextTrafficPermitted="false"` with loopback-only exception for optional local MCP/proxy.
- **Local Cryptography:** Hardware-backed `AndroidKeyStore` AES-256-GCM Password Vault and encrypted profile backups (PBKDF2-HMAC-SHA256).
- **Ghost Mode Isolation:** Separate session storage, blocks JS cookies/storage/beacons, and enables `FLAG_SECURE` screenshot blocking.
- **On-Device MCP Bridge:** Loopback-only (`127.0.0.1`), OFF by default, 256-bit Bearer-token protected, Ghost tabs excluded.
- **No Fake Guarantees:** No software can honestly claim to be 100% immune to compromised devices, malicious OS firmware, or nation-state adversaries.

## Verifying APK Checksums

Always verify downloaded APKs before installing:

```bash
sha256sum AyushKhoj_Debug_Optimized.APK
```

Compare the output against the checksum published in [`README.md`](./README.md) or `SHA256SUMS.txt`.
