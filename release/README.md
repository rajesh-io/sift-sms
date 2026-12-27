# Sift SMS Organizer — Prebuilt APKs

> **Primary distribution channel:** Going forward, public releases will be distributed via [GitHub Releases](https://github.com/rajesh-io/sift-sms/releases) with SHA-256 checksums and signed release APKs (once a persistent release keystore is configured). The files in this folder are historical prebuilt artifacts from earlier milestones.

## Latest Archived Build: v1.5.1 (`versionCode = 7`)

| File | Size | Signed | Notes |
| --- | --- | --- | --- |
| `sift-sms-v1.5.1-debug.apk` | 20 MB | Debug-signed | Test/sideload build for Android 8.0+ (API 26+) |
| `sift-sms-v1.5.1-release-unsigned.apk` | 2.6 MB | Unsigned | R8-minified production build; sign with your own keystore before installing |

### What's new in v1.5.1
- **Encrypted backups only:** Removed the legacy unencrypted `v1.4.0` JSON import option—unencrypted files are rejected with a clear message.
- **Updated category tab order:** **All → Personal → OTPs → Transactions → Travel → Promos → Other**

## Previous Archived Builds
- `v1.5.0` (`versionCode = 6`): AES-256-GCM encrypted backup export/import, `Transactions` label, `Travel & Booking` category tab
- `v1.4.0` (`versionCode = 5`): Setup loading screen, multi-link Copy all, Ocean/Forest palettes, Privacy promise, JSON backup/restore, Travel reminders
- `v1.3.0` (`versionCode = 4`): Trash individual messages + sync fix, queued contact names, biometric lock fix, circular FAB, New Message history
- `v1.2.0` (`versionCode = 3`): Android 13+ dual-SIM fix, reactive SIM toggle, Room `v2` migration, 30-day Trash
- `v1.1.0` (`versionCode = 2`): 12-hour time, copyable links with warning, IME fix, Contacts search & picker, bulk promo delete, non-replyable sender bar
- `v1.0.0` (`versionCode = 1`): Initial release

Checksums are in [`SHA256SUMS.txt`](SHA256SUMS.txt).

## Verify Checksum & Install (Debug Build)

```bash
sha256sum -c SHA256SUMS.txt --ignore-missing
adb install -r sift-sms-v1.5.1-debug.apk
```
