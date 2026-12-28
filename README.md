<div align="center">

<img src="docs/assets/social-preview.png" alt="Sift — Offline-first SMS organizer for Android" width="760" />

# sift.

**An offline-first, privacy-focused SMS organizer for Android.**

Automatically sort everyday messages into clean categories, copy OTPs in one tap, find anything instantly, and keep every message on your phone—with no accounts, no ads, and no internet permission.

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26)-3DDC84?logo=android&logoColor=white)](#compatibility)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?logo=kotlin&logoColor=white)](#development)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](#development)

[Download Latest Release](https://github.com/rajesh-io/sift-sms/releases/latest) ·
[Features](#features) ·
[Privacy](#privacy) ·
[FAQ](#frequently-asked-questions) ·
[Documentation](#documentation)

</div>

---

## Why Sift?

Text message inboxes quickly fill up with one-time passwords, bank alerts, delivery updates, booking confirmations, and promotions—burying the conversations that actually matter.

Sift keeps your SMS inbox calm and easy to scan by sorting messages locally on your device. It is built for anyone who wants the convenience of an organized inbox without handing their messages over to a cloud service or an ad-supported app.

- **Offline-first:** Core features work entirely without an internet connection—Sift does not even request the `INTERNET` permission.
- **Simple by design:** Minimal typography, warm-paper light mode, OLED graphite dark mode, and restrained accents inspired by modern hardware design.
- **Under your control:** No sign-in required, manual category overrides that stick, 30-day Recently deleted recovery, and passphrase-encrypted local backups.
- **Open source:** Licensed under Apache License 2.0 so anyone can inspect, verify, or contribute.

---

## Screenshots

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/01-inbox-light.jpg" alt="Inbox — Light theme" width="220" /><br /><sub><b>Inbox (Light)</b></sub></td>
    <td align="center"><img src="docs/screenshots/02-inbox-dark.jpg" alt="Inbox — Dark theme" width="220" /><br /><sub><b>Inbox (Dark)</b></sub></td>
    <td align="center"><img src="docs/screenshots/03-categories.jpg" alt="Categories & Collections" width="220" /><br /><sub><b>Categories</b></sub></td>
    <td align="center"><img src="docs/screenshots/04-conversation.jpg" alt="Conversation view" width="220" /><br /><sub><b>Conversation</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/05-otp-experience.jpg" alt="OTP quick-copy banner" width="220" /><br /><sub><b>OTP Experience</b></sub></td>
    <td align="center"><img src="docs/screenshots/06-search.jpg" alt="Search with highlighted matches" width="220" /><br /><sub><b>Search</b></sub></td>
    <td align="center"><img src="docs/screenshots/08-privacy-settings.jpg" alt="Privacy promise sheet" width="220" /><br /><sub><b>Privacy Promise</b></sub></td>
    <td align="center"><sub><i>Captured using synthetic sample messages only.</i></sub></td>
  </tr>
</table>

See [`docs/screenshots/README.md`](docs/screenshots/README.md) for screenshot notes.

---

## Features

### Organized Inbox
- Clean conversation list sorted by latest activity with unread indicators and unread counts.
- Quick category tabs in order: **All · Personal · OTPs · Transactions · Travel · Promos · Other**.
- Swipe right to archive (with Undo) or swipe left to move to Trash.
- Long-press multi-select for bulk mark-as-read, archive, or delete.
- Floating compose button with live contact search, native Android contact picker, and preview of previous messages when picking an existing contact.
- One-tap **Delete all** banner inside Promotions to move promotional threads to Trash together.

### Smart Local Categorization
- Deterministic, on-device sorting that supports global patterns and Indian TRAI DLT sender headers (such as `VM-HDFCBK`, `AD-ICICIB-S`, and `BP-MYNTRA-P`).
- Recognizes travel bookings (flights, trains, and buses such as IndiGo, Air India, IRCTC, and redBus) in a dedicated **Travel reminders** view with PNR copy and **Add to Calendar** actions.
- Change any conversation's category manually—your choice is saved locally and remembered for future messages from the same sender.

### Conversation Management
- Clean incoming and outgoing bubbles, date separators, 12-hour timestamps (`h:mm a`), and delivery status indicators where provided by the carrier.
- Non-replyable automated senders display a clear notice instead of an active reply box.
- Copyable link chips for one or multiple links in an SMS, plus a **Copy all (N)** chip and an optional phishing safety prompt before copying URLs.
- Star messages, forward or share text, inspect full message details, mark conversations as unread, or delete individual or multiple messages.

### Fast Local Search
- Search across message text, contact names, and phone numbers.
- Inline match highlighting, date range filters (**All time**, **Today**, **7 days**, **30 days**), quick filter chips, and clearable recent search history.

### OTP Convenience
- Automatically detects one-time verification codes inside messages.
- Shows one-tap **Copy** pills directly in the inbox and a sticky code banner inside the conversation.
- Offers a direct **Copy** action in notifications when full notification previews are enabled.

### Dual-SIM Support
- Displays `SIM 1` / `SIM 2` labels on messages where Android provides subscription metadata.
- Switch which SIM to send from right above the message composer in both existing and new conversations, or set a default SIM in Settings.
- Surfaces a one-tap prompt to grant the optional Phone permission if SIM info is unavailable.

### Privacy Controls & Encrypted Backups
- Lock-screen notification preview modes: **Show sender & message**, **Sender name only**, or **Hide everything**.
- Promotional notifications are muted by default.
- Optional biometric app lock (fingerprint, face unlock, or device screen lock) that re-locks when you leave the app.
- Block unwanted senders and view them in **Spam & blocked**.
- **AES-256-GCM encrypted backup export and import** (`PBKDF2WithHmacSHA256`, 120,000 iterations) through Android's file picker—only encrypted Sift backups are accepted for import.

### Recently Deleted & Archive
- **Archived** hides conversations from the main inbox without deleting them.
- **Recently deleted** keeps deleted conversations and individual messages for **30 days** before permanent removal, with one-tap restore, **Delete forever**, and **Empty trash**.

### Themes & App Icons
- Independently tuned **Light**, **Dark**, and **Follow system** modes.
- Three built-in palettes: **Sift Vermilion** (warm paper & vermilion), **Nordic Ocean** (cool slate & cerulean), and **Emerald Forest** (soft sage & botanical green), plus **Dynamic color (Material You)** on Android 12+.
- **8 launcher app icons** (**Classic**, **Midnight**, **Sage**, **Ember**, **Mono**, **Lavender**, **Obsidian**, **Snow**) selectable in **Settings → Appearance → App icon**, all with adaptive layers and dedicated Android 13+ monochrome themed icon cutouts. *(Some launchers may take a few seconds to refresh cached icons.)*

---

## Privacy

Sift is designed to keep your messages strictly on your device:

- **No internet access:** `android.permission.INTERNET` is not declared in `AndroidManifest.xml`, so Android blocks Sift from opening network connections.
- **Local processing and storage:** Messages are read from Android's SMS provider and cached locally in an on-device Room database for fast search, categories, stars, archives, and 30-day Trash retention.
- **Automatic cloud backups disabled:** `android:allowBackup="false"` is set in the manifest. Backups only happen when you manually export an encrypted backup file.
- **No ads, trackers, or accounts:** No analytics SDKs, no advertising frameworks, and no sign-in required.
- **Minimal permissions:** SMS permissions are required to act as your SMS app; Contacts (`READ_CONTACTS`), SIM details (`READ_PHONE_STATE`), Notifications (`POST_NOTIFICATIONS`), and Biometric lock (`USE_BIOMETRIC`) are optional.

For full technical details—including `RECEIVE_BOOT_COMPLETED` usage, Android 12+ backup notes, and known platform limitations—see [PRIVACY.md](PRIVACY.md).

---

## Download and Installation

The official source for signed Sift APKs is this repository's [GitHub Releases](https://github.com/rajesh-io/sift-sms/releases) page. Archived prebuilt APKs from earlier milestones remain in [`release/`](release/README.md).

### Installing an APK
1. Download the signed APK (`sift-sms-vX.Y.Z.apk`) and checksum file from the [latest GitHub Release](https://github.com/rajesh-io/sift-sms/releases/latest).
2. Open the APK on your Android device and allow installing from that source if prompted.
3. Launch **Sift**.
4. Follow the two-step setup screen to:
   - Set Sift as your **default SMS app** (required by Android to send, receive, and delete messages).
   - Grant **SMS** access, plus optional **Contacts** and **Notifications** permissions.
5. Wait briefly on the **Setting up your inbox** screen while Sift imports and sorts your existing messages locally.

### Updating Sift
- Install the newer APK signed with the **same signing key** to update in place while keeping your categories, stars, archives, Trash, and settings.
- Switching between builds signed with different keys (for example, a debug build from a different machine) requires uninstalling the old version first. Export an encrypted backup in **Settings → Backup & Data** before switching.

---

## Compatibility

| Requirement | Details |
| --- | --- |
| Minimum Android version | **Android 8.0 (Oreo, API 26)** |
| Target / Compile SDK | **Android 15 (API 35)** |
| Telephony hardware | Optional in manifest (`required="false"`), SMS sending/receiving requires cellular SMS support |
| Default SMS role | Android 10+ uses `RoleManager.ROLE_SMS`; Android 8.0–9 uses `Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT` |
| Dual SIM | Supported where the device exposes active subscriptions (`READ_PHONE_STATE` required on Android 13+) |
| Dynamic color | Android 12+ (API 31+) |
| MMS / RCS | Full MMS binary send/receive and carrier RCS are **not** currently implemented |

---

## Frequently Asked Questions

**Is Sift free?**  
Yes. Sift is completely free with no subscriptions, ads, or in-app purchases.

**Is Sift open source?**  
Yes. The full source code is published under the [Apache License 2.0](LICENSE).

**Does Sift require an internet connection?**  
No. Sift does not declare the `INTERNET` permission and performs all sorting, OTP detection, travel parsing, search, and backups locally.

**Are my messages uploaded anywhere?**  
No. Sift cannot access the internet, has no backend server, and disables automatic cloud backup in its manifest.

**Where are my messages stored?**  
Your system SMS database remains Android's authoritative store. Sift stores a local indexed cache and your organization metadata (categories, stars, archives, Trash timestamps, and preferences) inside its private app storage using Room and DataStore.

**Can Sift be my default SMS app?**  
Yes. Sift implements the required default SMS role components (`SMS_DELIVER`, `WAP_PUSH_DELIVER`, and `RESPOND_VIA_MESSAGE`). Note that MMS handling is currently a role-compliance stub and RCS is not supported by third-party Android SMS apps.

**Does Sift support dual SIM?**  
Yes. Grant the optional Phone permission to display `SIM 1` / `SIM 2` labels on messages, choose a sending SIM in the composer, and set a default SIM in Settings.

**Can I use Sift without granting every permission?**  
Yes. Contacts, Phone (dual-SIM), Notifications, and Biometric lock are optional—features that need them degrade gracefully or show a one-tap enable chip. You can also skip SMS setup and try **Preview with samples**.

**How do I update Sift?**  
Install a newer APK signed with the same key directly over the installed version. See [Download and Installation](#updating-sift) for notes on switching signing keys.

**How do I report a bug?**  
Open an issue using the [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.yml). Please do not attach real personal SMS messages or private phone numbers.

**What happens when I uninstall Sift?**  
Sift's private app storage (local category overrides, stars, archives, Trash metadata, search history, and settings) is removed by Android. Messages already stored in Android's system SMS database remain on your device unless you permanently deleted them (for example, by emptying Trash). Export an encrypted backup before uninstalling if you want to keep Sift-specific metadata.

---

## Development

### Prerequisites
- **JDK 17** or **JDK 21**
- **Android Studio** (Koala / Ladybug or newer) with **Android SDK 35** and **Build Tools 35.0.0**
- **Gradle 8.8** (or use Android Studio's synced Gradle; note that no `gradlew` wrapper is currently committed in the repository)

### Clone, build, and test
```bash
git clone https://github.com/rajesh-io/sift-sms.git
cd sift-sms

# Run unit and Robolectric/Room database tests
gradle testDebugUnitTest

# Run Android lint
gradle lintDebug

# Build debug APK (app/build/outputs/apk/debug/app-debug.apk)
gradle assembleDebug

# Build R8-minified release APK (app/build/outputs/apk/release/)
gradle assembleRelease
```

---

## Contributing

Contributions are welcome—bug reports, documentation improvements, tests, and pull requests. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and our [Code of Conduct](CODE_OF_CONDUCT.md) before getting started.

---

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — Clean Architecture layers, Room v2 schema, SMS sync, dual-SIM handling, and design system
- [PRIVACY.md](PRIVACY.md) — Verified privacy guarantees, permissions, retention, and encrypted backup details
- [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) — Honest matrix of implemented, partial, unimplemented, and unverified areas
- [CHANGELOG.md](CHANGELOG.md) — Version history from `v1.0.0` to `v1.5.3`
- [CONTRIBUTING.md](CONTRIBUTING.md) — Development setup, conventions, and pull request workflow
- [SECURITY.md](SECURITY.md) — Responsible disclosure guidelines
- [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) — Community expectations
- [docs/screenshots/README.md](docs/screenshots/README.md) — App screenshots & capture notes

---

## License

Sift is free and open-source software distributed under the **Apache License 2.0**.

Copyright 2026 Rajesh Pradhan.

You may use, modify, and distribute the software subject to the terms of the [LICENSE](LICENSE) file. See [NOTICE](NOTICE) for third-party software notices.

Official reference: https://www.apache.org/licenses/LICENSE-2.0
