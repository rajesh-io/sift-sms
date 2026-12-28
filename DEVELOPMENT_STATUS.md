# Development Status — Sift SMS Organizer

Last updated: 2026-12-28 (`v1.5.3`, `versionCode = 9`)

## Implemented

| Area | Status | Notes |
| --- | --- | --- |
| Default SMS App Role | Implemented | `RoleManager.ROLE_SMS` (API 29+) & pre-Q fallback; `SMS_DELIVER`, `WAP_PUSH_DELIVER`, `RESPOND_VIA_MESSAGE` |
| Inbox & Multi-Select | Implemented | Cardless list, unread indicators, swipe-to-archive (with Undo), swipe-to-Trash, multi-select bulk actions, circular floating **New message** FAB |
| Category Tabs & Overrides | Implemented | Ordered **All · Personal · OTPs · Transactions · Travel · Promos · Other**; deterministic `RuleBasedSmsClassifier` with Indian TRAI DLT support; persistent manual overrides |
| Conversation & Composer | Implemented | Bubbles, date separators, 12-hour timestamps (`h:mm a`), delivery status indicators, sticky OTP banner, non-replyable sender banner, IME inset handling |
| Multi-Link Copy & Safety | Implemented | Extracts all unique links per SMS, individual chips + **Copy all (N)** chip, optional phishing warning dialog with "Don't show this warning again" |
| New Message & Contacts | Implemented | Live contact search, native contact picker, existing thread message preview, on-demand `ContactsResolver` with normalized cache keys |
| Dual-SIM Support | Implemented | Android 13+ safe `SimHelper`, `SIM 1` / `SIM 2` labels, composer switcher, Settings default SIM preference, `subscriptionId` backfill, 1-tap `READ_PHONE_STATE` chip |
| Bulk Promo Delete | Implemented | Moves all promotional conversations to Trash (30-day recovery) from Inbox banner or Promotions category view |
| Search | Implemented | Debounced search across bodies, contact names, and numbers; date filters, quick filter chips, inline match highlighting, recent search history |
| 30-Day Recently Deleted (Trash) | Implemented | Room `v2` (`MIGRATION_1_2`) soft-delete for both conversations and individual messages; `syncMessages()` preserves `deletedAt`; restore, delete forever, empty trash, and 30-day auto-purge |
| Starred, Archive, Spam & Blocked | Implemented | Dedicated screens under **Categories → Collections** and Inbox overflow menu |
| Travel Reminders | Implemented | Local `TravelParser` (IndiGo, Air India, IRCTC, redBus, etc.) + `TravelRemindersScreen` with PNR copy and **Add to Calendar** intent |
| Notifications | Implemented | Category channels, preview privacy (`Full`, `Sender only`, `Hidden`), quiet promotions by default, grouping, Mark read / Copy OTP / Inline Reply actions |
| Biometric App Lock | Implemented | Cold-start safe DataStore load, `onStop()` re-lock, `BiometricManager` enrollment check before enabling |
| Themes & Palettes | Implemented | Light / Dark / System; **Sift Vermilion**, **Nordic Ocean**, **Emerald Forest**; Dynamic color on Android 12+ |
| Multiple App Icons | Implemented | 8 adaptive launcher icons (`Classic`, `Midnight`, `Sage`, `Ember`, `Mono`, `Lavender`, `Obsidian`, `Snow`) via `activity-alias`, dedicated `evenOdd` monochrome cutout, DataStore persistence, startup reconciliation, `Settings → Appearance → App icon` grid UI |
| Encrypted Backup Export/Import | Implemented | `PBKDF2WithHmacSHA256` (120k) + `AES/GCM/NoPadding` (256-bit) via Storage Access Framework; legacy unencrypted JSON import rejected |
| Setup Loading Screen | Implemented | **Setting up your inbox** screen shown between permission grant and completion of initial sync |
| String Resources & Copywriting | Implemented | User-facing strings, `<plurals>`, and accessibility descriptions centralized in `app/src/main/res/values/strings.xml`; fixed inaccurate "permanent delete" and stale "finance" wording |
| Open-Source Readiness | Implemented | Official `LICENSE` (Apache-2.0), `NOTICE`, `README.md`, `PRIVACY.md`, `ARCHITECTURE.md`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`, `CODE_OF_CONDUCT.md`, GitHub templates, social preview, CI & draft signed release workflows |

## Partially Implemented

| Area | Status | Notes |
| --- | --- | --- |
| MMS Support | Role stub only | `MmsDeliverReceiver` satisfies Android's default SMS role requirement; binary MMS download/send/display is not implemented |
| Notification Small Icon | Reuses foreground drawable | Uses `R.drawable.ic_launcher_foreground`; a dedicated monochrome silhouette vector is recommended for cleaner status-bar rendering |
| Android 12+ Data Extraction Rules | Partial | `android:allowBackup="false"` is set; explicit `android:dataExtractionRules` XML is not yet added |
| Gradle Wrapper | Missing | Repository currently relies on system-installed `gradle` 8.8; committing `gradlew` is recommended for reproducible builds |

## Unimplemented (Out of Scope)

- RCS messaging (carrier/Google-proprietary protocol)
- Online bank account linking, financial aggregation, cloud sync, or external AI APIs
- SQLCipher database-level encryption for the local Room cache
- Dedicated Compose/Espresso `androidTest` suite

## Verified Release & Visuals

- **App Screenshots:** 7 real JPEG screenshots (using synthetic sample data) are captured in `docs/screenshots/` and embedded in `README.md`.
- **Signed Release APK (`v1.5.2`, `versionCode = 8`):** Built in GitHub Actions (`release-apk.yml`), verified with `apksigner verify` (APK Signature Scheme v2, 1 signer, 2.82 MB), and packaged with `SHA256SUMS.txt`.

## Unverified in This Environment

- **Full Hardware Regression Testing:** No Android emulator or physical device is available inside the automated build VM, so cellular SMS send/receive, carrier delivery reports, dual-SIM hardware switching, biometric prompts, and `Add to Calendar` intents still rely on physical device testing.
- **Release History Summary:** `v1.0.0` (initial app) → `v1.1.0` (12h time, link chips, IME, contacts, bulk promo delete, non-replyable bar) → `v1.2.0` (dual-SIM fix, Room v2 Trash) → `v1.3.0` (Trash individual msgs, queued contact names, biometric fix, FAB, New Message history) → `v1.4.0` (loading screen, multi-link Copy all, Ocean/Forest palettes, Privacy promise, JSON backup, travel reminders) → `v1.5.0` (AES-256-GCM encrypted backup, Transactions/Travel categories) → `v1.5.1` (encrypted-only import, updated tab order) → `v1.5.2` (copywriting centralization in `strings.xml`, Apache-2.0 license, docs, real screenshots, GitHub templates, CI & signed release workflow).
