# Sift SMS Organizer — Prebuilt APKs

## Latest: v1.4.0 (`versionCode = 5`)

| File | Size | Signed | Notes |
| --- | --- | --- | --- |
| `sift-sms-v1.4.0-debug.apk` | 20 MB | Debug-signed | Ready to sideload and install on Android 8.0+ (API 26+) |
| `sift-sms-v1.4.0-release-unsigned.apk` | 2.6 MB | Unsigned | R8-minified production build; sign with your own keystore before installing |

### What's new in v1.4.0
- Removed the redundant top-right Create SMS button (keeping the circular floating FAB at bottom-right)
- Added **"Setting up your inbox"** loading screen after granting onboarding permissions until initial SMS sync completes
- Removed the 3-link cap on SMS messages and added a **"Copy all (N)"** chip when an SMS contains multiple links (respects the phishing warning dialog & opt-out toggle)
- Redesigned **Privacy promise** sheet in Settings (*"Private by architecture, not just by policy."*)
- Added **Nordic Ocean** & **Emerald Forest** built-in color palettes alongside **Sift Vermilion** and Material You (Light & Dark modes)
- Added **Export / Import backup** (versioned `sift-sms-backup` JSON via Storage Access Framework, forward/backward compatible across app versions with content-signature deduplication)
- Added local **Travel reminders** (flights, trains, buses — IndiGo, Air India, IRCTC, redBus, etc.) under **Categories → Collections → Travel reminders** with PNR copy and **Add to Calendar**

## Previous Releases
- `v1.3.0` (`versionCode = 4`): Trash individual messages + sync fix, queued contact names, biometric lock fix, circular FAB, New Message history
- `v1.2.0` (`versionCode = 3`): Android 13+ dual-SIM fix, reactive SIM toggle, Room `v2` migration, 30-day Trash
- `v1.1.0` (`versionCode = 2`): 12-hour time, copyable links with warning, IME fix, Contacts search & picker, bulk promo delete, non-replyable sender bar
- `v1.0.0` (`versionCode = 1`): Initial release

Checksums are in [`SHA256SUMS.txt`](SHA256SUMS.txt).

## Install (Debug APK)

```bash
adb install -r sift-sms-v1.4.0-debug.apk
```
