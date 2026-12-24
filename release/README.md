# Sift SMS Organizer — Prebuilt APKs

## Latest: v1.3.0 (`versionCode = 4`)

| File | Size | Signed | Notes |
| --- | --- | --- | --- |
| `sift-sms-v1.3.0-debug.apk` | 20 MB | Debug-signed | Ready to sideload and install on Android 8.0+ (API 26+) |
| `sift-sms-v1.3.0-release-unsigned.apk` | 2.6 MB | Unsigned | R8-minified production build; sign with your own keystore before installing |

### What's fixed in v1.3.0
- **Trash / Recently deleted fix:** Now shows both deleted conversations AND individually deleted messages, and `syncMessages()` preserves `deletedAt` so deleted items are never silently resurrected
- **Queued SMS contact names fix:** Normalized `ContactsResolver` cache keys, stopped caching unknown numbers, and preserved known contact names on send
- **Biometric lock fix:** Waits for DataStore (`initialValue = null`) before deciding unlock state, starts locked (`isUnlocked = false`), re-locks on `onStop()`, and validates device biometric/PIN enrollment in Settings
- **Circular floating Create SMS button:** Added a `56.dp` circular Signal Vermilion FAB hovering bottom-right on the Inbox screen
- **New Message history:** Picking a contact or number with previous messages now shows the existing conversation bubbles right above the composer (with an **Open full chat** link)

## Previous Releases
- `v1.2.0` (`versionCode = 3`): Android 13+ dual-SIM fix, reactive SIM toggle, Room `v2` migration, 30-day Trash
- `v1.1.0` (`versionCode = 2`): 12-hour time, copyable links with warning, IME fix, Contacts search & picker, bulk promo delete, non-replyable sender bar
- `v1.0.0` (`versionCode = 1`): Initial release

Checksums are in [`SHA256SUMS.txt`](SHA256SUMS.txt).

## Install (Debug APK)

```bash
adb install -r sift-sms-v1.3.0-debug.apk
```
