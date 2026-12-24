# Sift SMS Organizer — Prebuilt APKs

## Latest: v1.2.0 (`versionCode = 3`)

| File | Size | Signed | Notes |
| --- | --- | --- | --- |
| `sift-sms-v1.2.0-debug.apk` | 20 MB | Debug-signed | Ready to sideload and install on Android 8.0+ (API 26+) |
| `sift-sms-v1.2.0-release-unsigned.apk` | 2.6 MB | Unsigned | R8-minified production build; sign with your own keystore before installing |

### What's new in v1.2.0
- **Fixed SIM 1 / SIM 2 detection & switcher** on Android 13+: `SubscriptionManager.getPhoneNumber()` is now isolated inside its own `runCatching` so a missing `READ_PHONE_NUMBERS` permission can never wipe out the active SIM list
- Added reactive SIM refresh + a 1-tap `READ_PHONE_STATE` permission chip in Conversation and New Message screens
- Added `subscriptionId` backfill on sync for older messages stored with `-1`
- Added **30-day Recently deleted (Trash)** (`Room v2`, non-destructive `MIGRATION_1_2`) under **Categories → Collections → Recently deleted** and the Inbox overflow menu, with Restore, Delete forever, Empty trash, and automatic 30-day purge in `SmsSyncWorker`

## Previous Releases
- `v1.1.0` (`versionCode = 2`): 12-hour time, copyable links with warning, keyboard/IME fix, Contacts search & picker, bulk delete promos, non-replyable sender bar
- `v1.0.0` (`versionCode = 1`): Initial release

Checksums are in [`SHA256SUMS.txt`](SHA256SUMS.txt).

## Install (Debug APK)

```bash
adb install -r sift-sms-v1.2.0-debug.apk
```
