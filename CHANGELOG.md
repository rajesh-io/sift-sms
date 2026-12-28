# Changelog

All notable changes to Sift are documented in this file.

The format loosely follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and releases use semantic versioning alongside monotonically increasing Android `versionCode` values.

## [Unreleased]

## [1.5.3] — `versionCode 9` (2026-12-28)

### Added
- **Multiple App Icons Personalisation (`Settings → Appearance → App icon`):** Choose from 8 minimalist adaptive launcher icons (**Classic**, **Midnight**, **Sage**, **Ember**, **Mono**, **Lavender**, **Obsidian**, **Snow**).
- Dedicated `evenOdd` cutout monochrome icon layer (`ic_launcher_monochrome.xml`) for crisp Android 13+ Material You themed icons.
- `AppIcon` domain model, DataStore persistence (`app_icon`), `AppIconManager` safe `activity-alias` switcher (enables target before disabling others, `DONT_KILL_APP`, debug/release namespace safe, startup reconciliation in `SiftApplication`), and 8 `<activity-alias>` entries in `AndroidManifest.xml`.
- Polished 2-column `AppIconScreen` with live vector previews, subtle press/selection animations, haptic feedback, accessibility descriptions, live miniature preview row in Settings, and honest launcher caching notice.
- 8 Robolectric unit tests in `AppIconManagerTest` covering defaults, fallback, single active alias switching, repeated switching, debug namespace safety, duplicate reconciliation, and `MainActivity` preservation.

## [1.5.2] — `versionCode 8` (2026-12-27)

### Added
- Official Apache License 2.0 (`LICENSE`) and `NOTICE` file (`Copyright 2026 Rajesh Pradhan`), recognized by GitHub.
- Open-source community files: `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`, `CODE_OF_CONDUCT.md`.
- GitHub issue templates (bug report, feature request) and pull request template.
- Minimalist repository social preview image (`docs/assets/social-preview.png`).
- Real application screenshots in `docs/screenshots/` (light & dark inbox, categories, conversation, OTP banner, search, privacy promise) embedded in `README.md`.
- Continuous integration workflow (`.github/workflows/ci.yml`) running unit tests, lint, and debug/release builds on PRs and pushes to `main`.
- Signed release APK workflow (`.github/workflows/release-apk.yml`) with whitespace-safe base64 keystore decoding, `apksigner verify` validation, SHA-256 checksums, and draft release creation.
- String resources and `<plurals>` across the entire app in `app/src/main/res/values/strings.xml`.

### Changed
- Rewrote `README.md` as a public-facing product landing page and updated `PRIVACY.md`, `ARCHITECTURE.md`, `DEVELOPMENT_STATUS.md`, and `release/README.md` for accuracy.
- Updated GitHub repository description and topics (`android`, `kotlin`, `sms`, `sms-organizer`, `jetpack-compose`, `material3`, `privacy`, `offline-first`, `open-source`).
- Polished `OnboardingScreen` copy, animated step indicator, scrollability on compact displays, and setup card chevron affordances.
- Improved copywriting consistency across Inbox, Categories, Search, Travel, Conversation, New Message, Contact Details, Collections, Notifications, and Settings:
  - Fixed inaccurate "permanently delete" dialogs in bulk Promotions delete and Contact Details to accurately describe moving to Trash for 30 days.
  - Updated notification description in Settings from "finance" to "transaction, and travel".
  - Replaced raw `allowBackup` jargon in the Privacy Promise sheet with plain language.
  - Reused theme palette swatch colors directly from `Theme.kt`.
  - Fixed duplicate `simLabelForSubscription()` helper and compiler warning in `ConversationScreen`.
  - Added `.kotlin/` to `.gitignore`.

## [1.5.1] — `versionCode 7`
### Removed
- Legacy unencrypted `v1.4.0` JSON backup import option (only encrypted Sift backups are accepted).

### Changed
- Updated category tab order to: **All · Personal · OTPs · Transactions · Travel · Promos · Other**.

## [1.5.0] — `versionCode 6`
### Added
- AES-256-GCM encrypted backup export and import (`PBKDF2WithHmacSHA256`, 120,000 iterations, random salt & IV, masked passphrase dialogs).
- Dedicated **Travel & Booking** (`SmsCategory.TRAVEL`, `Travel` tab) category.

### Changed
- Renamed `Finance` category label to **Transactions**.

## [1.4.0] — `versionCode 5`
### Added
- **Setting up your inbox** loading screen between onboarding permissions and initial SMS sync.
- Multi-link extraction (no 3-link cap) with **Copy all (N)** chip and safety prompt.
- **Nordic Ocean** and **Emerald Forest** palettes alongside **Sift Vermilion** and Material You.
- Local **Travel reminders** screen (flights, trains, buses) with PNR copy and **Add to Calendar**.
- Versioned backup export/import via Android Storage Access Framework.

### Changed
- Removed redundant top-right compose icon in favor of the floating bottom-right circular compose button.
- Redesigned the Privacy Promise bottom sheet.

## [1.3.0] — `versionCode 4`
### Added
- Circular floating **New message** FAB on Inbox.
- Previous message history preview when selecting an existing contact or number in **New message**.

### Fixed
- **Recently deleted (Trash)** now displays individually deleted messages and preserves `deletedAt` across resyncs.
- Normalized `ContactsResolver` cache keys so queued outgoing SMS resolve saved contact names.
- Fixed biometric app lock cold-start bypass (waits for DataStore load, starts locked, re-locks in `onStop()`, checks device enrollment in Settings).

## [1.2.0] — `versionCode 3`
### Added
- 30-day **Recently deleted (Trash)** folder with restore, **Delete forever**, **Empty trash**, and auto-purge in `SmsSyncWorker`.
- Room schema `v1 → v2` non-destructive `MIGRATION_1_2` (`deletedAt` column & indices).
- Reactive SIM refresh, `subscriptionId` backfill, and one-tap `READ_PHONE_STATE` chip.

### Fixed
- Android 13+ `SimHelper.getPhoneNumber()` `SecurityException` that caused active dual-SIM detection to return empty.

## [1.1.0] — `versionCode 2`
### Added
- 12-hour timestamp formatting (`h:mm a`).
- Copyable SMS link chips with phishing warning dialog and opt-out toggle.
- Live Contacts search and native contact picker in **New message**.
- Bulk **Delete all** action for promotional SMS.
- Non-replyable automated sender notice bar in conversations.

### Fixed
- Keyboard/IME inset handling so message composer remains visible while typing.

## [1.0.0] — `versionCode 1`
### Added
- Initial release of Sift SMS Organizer: native Kotlin + Jetpack Compose + Material 3 UI, Default SMS role components, Room v1 database, DataStore preferences, WorkManager incremental sync, deterministic local categorization with Indian TRAI DLT & OTP extraction, Inbox, Categories, Search, Conversation, Contacts integration, Notifications, Settings, and Light/Dark themes.
