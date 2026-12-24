# Sift SMS Organizer — Prebuilt APKs

## Latest: v1.1.0

| File | Size | Signed | Notes |
| --- | --- | --- | --- |
| `sift-sms-v1.1.0-debug.apk` | 20 MB | Debug-signed | Ready to sideload and install immediately on Android 8.0+ (API 26+) |
| `sift-sms-v1.1.0-release-unsigned.apk` | 2.6 MB | Unsigned | R8-minified production build; sign with your own keystore before installing |

### What's fixed in v1.1.0
- 12-hour time format (`h:mm a` / AM–PM) across inbox, conversations, and details
- `SIM 1` / `SIM 2` badge on received & sent messages and inside message details
- Copyable link chips below SMS messages with a phishing warning dialog and "Don't show this warning again" toggle (also configurable in Settings)
- Dual-SIM sender selector (`SIM 1` / `SIM 2`) when replying or composing a new SMS
- Fixed keyboard/IME inset handling so the reply box and typed text stay clearly visible above the keyboard
- Live contact search + native Contact Picker button on the New Message screen
- One-tap **Delete all** button for promotional SMS (with confirmation dialog) in both Inbox (Promos tab) and Categories → Promotions
- Disabled reply bar with a Google Messages–style info message for non-replyable automated/alphanumeric/short-code senders

## Previous: v1.0.0
- `sift-sms-v1.0.0-debug.apk` (20 MB)
- `sift-sms-v1.0.0-release-unsigned.apk` (2.5 MB)

Checksums are in [`SHA256SUMS.txt`](SHA256SUMS.txt).

## Install (Debug APK)

```bash
adb install -r sift-sms-v1.1.0-debug.apk
```
