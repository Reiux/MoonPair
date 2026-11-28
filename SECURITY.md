# Security Policy

## Supported Versions

Only the latest stable release of **MoonPair** (distributed via [GitHub Releases](https://github.com/Reiux/MoonPair/releases)) receives security fixes.

| Version | Supported |
| --- | --- |
| `1.0.x` | Yes |
| `< 1.0.0` | No |

## Reporting a Vulnerability

Please do **not** open a public issue for security vulnerabilities.

- Use GitHub's **Private Vulnerability Reporting** under the **Security → Advisories** tab on [Reiux/MoonPair](https://github.com/Reiux/MoonPair/security/advisories), or reach out privately to [@Reiux](https://github.com/Reiux).
- Include the affected MoonPair version, Android version, steps to reproduce, and any relevant redacted logs (never attach personal keys, tokens, or unredacted hardware identifiers).

## Security & Hardware Boundaries

- **Read-only firmware checks:** MoonPair never downloads or flashes firmware onto Bluetooth or USB-C hardware.
- **Offline by default:** No accounts, analytics, or telemetry. Optional HTTPS requests (target curves, artwork, update checks) use strict host allowlists with cleartext HTTP disabled.
- **Release verification:** Official APKs published on GitHub Releases are signed with RSA-4096 (APK Signature Scheme v2). Every release lists its APK SHA-256 checksums and signing certificate SHA-256 fingerprint (`1f7b3fa0e7764a6d1d1f40514ca4fe8c33f38c2d5907e7f123b39f86350b0524`).
