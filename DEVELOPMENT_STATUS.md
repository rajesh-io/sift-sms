# Development Status — Sift SMS Organizer

Last updated: 2026-12-24 (`v1.2.0`, `versionCode = 3`)

## Release History & Fixes

| Version | Highlights |
| --- | --- |
| `v1.0.0` (code 1) | Initial full app: Compose + M3 design system, Room v1, Default SMS role, Indian DLT/OTP classifier, Inbox/Categories/Search/Conversation/Settings, notifications, WorkManager sync |
| `v1.1.0` (code 2) | 12-hour time format (`h:mm a`), copyable SMS links with phishing warning + opt-out toggle, keyboard/IME inset fix, Contacts search & native picker in New Message, bulk Delete all promos, Google Messages–style non-replyable sender bar |
| `v1.2.0` (code 3) | Fixed Android 13+ `SimHelper.getPhoneNumber()` `SecurityException` that emptied active SIM list, added reactive SIM refresh + 1-tap Phone permission chip, `subscriptionId` backfill on sync, Room `v1 → v2` non-destructive `MIGRATION_1_2`, 30-day **Recently deleted (Trash)** screen with restore/delete-forever/empty & automatic purge in `SmsSyncWorker` |

## Current Status

| Area | Status | Notes |
| --- | --- | --- |
| Core SMS Engine & Role | Done | `SmsRoleHelper`, `SmsDeliverReceiver`, `MmsDeliverReceiver`, `HeadlessSmsSendService`, `SmsSender` |
| Dual-SIM Support | Fixed in v1.2.0 | Isolated `getPhoneNumber()` exception, reactive refresh, 1-tap `READ_PHONE_STATE` prompt, `subscriptionId` backfill |
| Room DB & Migration | Done (v2) | `MIGRATION_1_2` adds `deletedAt` + indices without wiping user data |
| 30-Day Trash Retention | Done | Soft-delete in Room, **Recently deleted** screen in Collections & Inbox menu, auto-purge after 30 days |
| Documentation | Up to date | `README.md`, `ARCHITECTURE.md`, `PRIVACY.md`, `DEVELOPMENT_STATUS.md`, `release/README.md` |

## In-Place Updates Note

To update over a previously installed build without uninstalling, every build must be signed with the **same keystore** (and have a higher `versionCode`). Different machines/ephemeral CI runners generate different `debug.keystore` files. Signing with a single persistent release keystore solves this permanently.

## Environment Limitations (Honest Report)

- **Android Emulator**: No emulator binary or AVD image is installed in this VM, so live emulator screenshot capture and carrier SIM testing cannot be executed here.
- **Verification**: Full Gradle compilation (`assembleDebug`, `assembleRelease` with R8 & `lintVitalRelease`), JUnit unit tests, and Robolectric + in-memory Room tests.
