# Security Policy

## Scope

Sift is an offline-first Android SMS organizer that handles sensitive local data (SMS messages, OTP codes, phone numbers, and encrypted backups). Security reports affecting any of the following are especially helpful:

- Unexpected network access or permission escalation
- Vulnerabilities in encrypted backup export/import (`BackupCrypto.kt`, `BackupCodec.kt`)
- Biometric app lock bypasses
- Intent handling, BroadcastReceivers, or exported components in `AndroidManifest.xml`
- Data leakage across Trash, Archive, notifications, or logs
- Unsafe handling of untrusted SMS content or links

## Reporting a Vulnerability

Please **do not** disclose security vulnerabilities in public GitHub issues, pull requests, or discussions.

To report a vulnerability privately:

1. Open the repository's **Security** tab on GitHub (`https://github.com/rajesh-io/sift-sms/security`).
2. If **Private vulnerability reporting** is enabled, use **Report a vulnerability** to send a private report directly to the maintainer.
3. Include:
   - Affected Sift version (e.g., `v1.5.1`) and Android version
   - Steps to reproduce using **synthetic** messages only
   - Expected vs. actual behavior and potential impact
   - A suggested fix, if you have one

Please **never** include real personal SMS messages, OTP codes, bank account numbers, or private phone numbers in a security report.

> If private vulnerability reporting is not yet enabled on the GitHub repository settings page, please note that on the repository's **Security** tab (the maintainer can enable it under **Settings → Code security → Private vulnerability reporting**).

## Disclosure & Updates

- This is a community-maintained open-source project without a dedicated 24/7 security team or guaranteed SLA.
- Reports are reviewed on a best-effort basis. Please allow reasonable time for investigation and a fix before any public disclosure.

## Supported Versions

Only the latest release on the `main` branch receives security fixes. Older prebuilt APKs in `release/` are kept for historical reference only.

| Version | Supported |
| --- | --- |
| Latest release (`v1.5.1` / `main`) | Yes |
| Older versions (`<= v1.5.0`) | No |

## Verification Note

Users should install Sift only from official [GitHub Releases](https://github.com/rajesh-io/sift-sms/releases) (or builds they compile from source) and verify SHA-256 checksums when provided.
