# Sift SMS Organizer — Prebuilt APKs

## Latest: v1.5.0 (`versionCode = 6`)

| File | Size | Signed | Notes |
| --- | --- | --- | --- |
| `sift-sms-v1.5.0-debug.apk` | 20 MB | Debug-signed | Ready to sideload and install on Android 8.0+ (API 26+) |
| `sift-sms-v1.5.0-release-unsigned.apk` | 2.6 MB | Unsigned | R8-minified production build; sign with your own keystore before installing |

### What's new in v1.5.0
- **Encrypted Export / Import Backup (`AES-256-GCM`)**: Protects backup files with a user-chosen passphrase derived via `PBKDF2WithHmacSHA256` (120,000 iterations, random 16-byte salt & 12-byte IV, 128-bit GCM auth tag). Plaintext SMS content cannot be read or tampered with outside Sift. Legacy unencrypted `v1.4.0` JSON backups remain importable.
- **Renamed `Finance` → `Transactions`** across inbox category chips
- **Added `Travel & Booking` tab (`Travel` chip)**: Flight, train, bus, hotel, and confirmed booking SMS are now automatically classified into their own dedicated category tab (in addition to the Travel Reminders ticket view)

## Previous Releases
- `v1.4.0` (`versionCode = 5`): Setup loading screen, multi-link Copy all, Ocean/Forest palettes, Privacy promise, JSON backup/restore, Travel reminders
- `v1.3.0` (`versionCode = 4`): Trash individual messages + sync fix, queued contact names, biometric lock fix, circular FAB, New Message history
- `v1.2.0` (`versionCode = 3`): Android 13+ dual-SIM fix, reactive SIM toggle, Room `v2` migration, 30-day Trash
- `v1.1.0` (`versionCode = 2`): 12-hour time, copyable links with warning, IME fix, Contacts search & picker, bulk promo delete, non-replyable sender bar
- `v1.0.0` (`versionCode = 1`): Initial release

Checksums are in [`SHA256SUMS.txt`](SHA256SUMS.txt).

## Install (Debug APK)

```bash
adb install -r sift-sms-v1.5.0-debug.apk
```
