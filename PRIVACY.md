# Privacy Policy & Security Model — Sift

Last updated: 2026-12-27 (`v1.5.1`)

Sift is built to be **offline-first** and **privacy-focused**. This document describes what Sift accesses, stores, and does—verified directly against the source code and `AndroidManifest.xml`.

## Core Privacy Guarantees

- **No `INTERNET` permission:** `app/src/main/AndroidManifest.xml` does not declare `android.permission.INTERNET`. The Android operating system blocks Sift from opening network connections.
- **No ads, trackers, or analytics SDKs:** Sift does not bundle advertising frameworks, telemetry libraries, crash-reporting services, or remote AI APIs. All sorting, OTP detection, travel parsing, and search run locally on your device.
- **No account required:** Sift works immediately without registration, email, or cloud sign-in.
- **Automatic cloud backup disabled:** `android:allowBackup="false"` is set in `AndroidManifest.xml`. (Note: Android 12+ also supports an explicit `android:dataExtractionRules` XML attribute; adding one is tracked as a future hardening improvement.)

## Permissions Used & Why

| Permission | Required? | Purpose | If Declined |
| --- | --- | --- | --- |
| `READ_SMS` | Core | Reads existing SMS messages from Android's Telephony provider for local display and indexing | Inbox cannot import existing messages; you can still try sample messages |
| `RECEIVE_SMS` | Core | Receives incoming SMS messages as the default SMS app | Incoming messages will not be delivered to Sift |
| `SEND_SMS` | Core | Sends single and multipart outgoing SMS messages | Outgoing SMS cannot be sent |
| `RECEIVE_MMS` | Default SMS role | Required by Android to hold the Default SMS App role | Android will not allow Sift to act as the default SMS app |
| `RECEIVE_WAP_PUSH` | Default SMS role | Required by Android to hold the Default SMS App role | Android will not allow Sift to act as the default SMS app |
| `READ_CONTACTS` | Optional | Looks up phone numbers to show contact names and photos on demand (never duplicates your contacts database) | Unknown/saved numbers display as raw phone numbers |
| `READ_PHONE_STATE` | Optional | Lists active SIM cards for `SIM 1` / `SIM 2` labels, composer SIM switching, and default SIM preference | Dual-SIM labels and switcher stay hidden until granted |
| `POST_NOTIFICATIONS` | Optional (Android 13+) | Displays incoming message alerts, OTP copy actions, and quick replies | Messages still arrive in the inbox without notifications |
| `USE_BIOMETRIC` | Optional | Powers the biometric / screen-lock gate in Settings | Biometric lock toggle cannot be enabled |
| `VIBRATE` / `WAKE_LOCK` | System | Standard notification vibration and brief wake handling during message/worker processing | Managed automatically by Android |
| `RECEIVE_BOOT_COMPLETED` | System (WorkManager) | Allows AndroidX WorkManager to reschedule Sift's local periodic inbox sync / Trash purge job after device reboot | No custom boot receiver is registered by Sift |

## Data Processing & Local Storage

- **Authoritative SMS store:** Android's built-in `Telephony.Sms` ContentProvider remains the authoritative store for system SMS data.
- **Local Room cache:** Sift maintains a local SQLite database (`Room`) inside private app storage for fast reactive queries, search, categories, category overrides, stars, archives, spam flags, blocked senders, and 30-day Trash timestamps.
- **Preferences:** Theme, palette, notification privacy, SIM preference, link warning toggle, and biometric lock toggle are stored locally via Jetpack DataStore Preferences.
- **Contacts lookup:** `ContactsResolver` queries `ContactsContract.PhoneLookup` on demand with a bounded in-memory `LruCache(512)`. Contacts are not copied to disk.
- **Search history:** Recent search queries are stored locally in Room and can be removed individually or cleared all at once in the **Search** tab.

## Data Retention & Deletion

- **30-day Recently deleted (Trash):** Deleting a conversation or message moves it to **Recently deleted** (`deletedAt` timestamp) instead of deleting it from Android immediately. After 30 days, `SmsSyncWorker` automatically purges expired items from both Room and Android's SMS provider. You can also restore items or choose **Delete forever** / **Empty trash** at any time.
- **Archive:** Archiving only sets `isArchived = true` inside Sift and never deletes messages.
- **Uninstalling Sift:** Android deletes Sift's private Room database and DataStore preferences. Messages stored in Android's system SMS provider remain accessible to whichever SMS app you switch to.

## Backup Behavior

- **Manual encrypted backups only:** You can export your Sift data via Android's Storage Access Framework (**Settings → Backup & Data**).
- **Encryption details (`BackupCrypto.kt`):**
  - Key derivation: `PBKDF2WithHmacSHA256` (120,000 iterations, random 16-byte salt)
  - Cipher: `AES/GCM/NoPadding` (256-bit key, random 12-byte IV, 128-bit authentication tag)
  - Passphrase minimum: 6 characters (never stored by Sift; backups cannot be decrypted without it)
- **No legacy unencrypted import:** Only encrypted Sift backup files (`format = "sift-sms-backup-encrypted"`) are accepted for import.

## On-Device Privacy Controls

- **Notification preview privacy:** Choose **Show sender & message**, **Sender name only**, or **Hide everything** ("New message").
- **Quiet promotions:** Promotional message notifications are disabled by default.
- **Biometric app lock:** Requires strong biometrics or device credentials on launch and re-locks whenever Sift moves to the background (`onStop`).
- **Link safety prompt:** Shows a phishing warning before copying URLs from SMS (can be toggled in Settings or dismissed via "Don't show this warning again").

## Known Privacy & Security Limitations

- **Room database encryption:** Sift's local Room cache relies on Android's private app sandbox and full-disk/file-based encryption rather than SQLCipher database-level encryption.
- **Rooted devices / OS backup tools:** Users on rooted devices or with custom backup utilities bypass standard app sandboxing.
- **Carrier SMS itself:** Standard SMS messages are unencrypted at the cellular/carrier protocol level. Sift cannot change how carriers transmit SMS.
- **Clipboard exposure:** When you tap **Copy** on an OTP, link, or message, it is placed on Android's system clipboard, which other apps may read on older Android versions.
- **Android 12+ `dataExtractionRules`:** While `android:allowBackup="false"` is set, an explicit `dataExtractionRules` XML policy is not yet declared.
- **Public source / no external audit:** Sift has not undergone an independent third-party security audit.
