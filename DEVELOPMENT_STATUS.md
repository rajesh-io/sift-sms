# Development Status — Sift SMS Organizer

Last updated: 2026-12-27 (`v1.5.1`, `versionCode = 7`)

## Release History & Fixes

| Version | Highlights |
| --- | --- |
| `v1.0.0` (code 1) | Initial full app: Compose + M3 design system, Room v1, Default SMS role, Indian DLT/OTP classifier, Inbox/Categories/Search/Conversation/Settings, notifications, WorkManager sync |
| `v1.1.0` (code 2) | 12-hour time format (`h:mm a`), copyable SMS links with phishing warning + opt-out toggle, keyboard/IME inset fix, Contacts search & native picker in New Message, bulk Delete all promos, Google Messages–style non-replyable sender bar |
| `v1.2.0` (code 3) | Fixed Android 13+ `SimHelper.getPhoneNumber()` `SecurityException` that emptied active SIM list, reactive SIM refresh + 1-tap Phone permission chip, `subscriptionId` backfill, Room `v1 → v2` non-destructive `MIGRATION_1_2`, 30-day **Recently deleted (Trash)** screen & auto-purge |
| `v1.3.0` (code 4) | Fixed Trash hiding individually deleted messages & `syncMessages()` resetting `deletedAt`; fixed Biometric Lock cold-start bypass (`initialValue = null`, `isUnlocked = false`, `onStop` re-lock, enrollment check); normalized `ContactsResolver` cache keys for queued SMS; circular floating **Create SMS** FAB; **New Message** shows existing chat history |
| `v1.4.0` (code 5) | Removed redundant top-right compose button; added **"Setting up your inbox"** loading screen after onboarding permissions; removed 3-link cap + added **"Copy all (N)"** chip for multi-link SMS; cleaner Privacy Promise sheet; added **Nordic Ocean** & **Emerald Forest** palettes alongside **Sift Vermilion** & Material You; versioned forward/backward-compatible JSON **Export/Import backup**; local **Travel reminders** (flights, trains, buses) with PNR copy & **Add to Calendar** |
| `v1.5.0` (code 6) | **AES-256-GCM encrypted backup export/import** (`PBKDF2WithHmacSHA256`, 120k iterations, random salt & IV, masked passphrase dialogs); renamed `Finance` tab chip to **`Transactions`**; added dedicated **`Travel & Booking`** (`SmsCategory.TRAVEL`, `Travel` chip) category |
| `v1.5.1` (code 7) | Removed legacy unencrypted `v1.4.0` JSON import option (encrypted backups only); reordered tabs to **All, Personal, OTPs, Transactions, Travel, Promos, Other** |

## Current Status

| Area | Status | Notes |
| --- | --- | --- |
| Inbox Header & FAB | Done | Single circular floating **Create SMS** button bottom-right; clean header |
| Setup Loading Screen | Done | Shown after granting permissions until initial SMS sync finishes |
| Multi-link Copy | Done | All unique links shown + **Copy all (N)** chip with warning dialog |
| Themes & Palettes | Done | **Sift Vermilion**, **Nordic Ocean**, **Emerald Forest** (Light & Dark) + Material You |
| Backup Export/Import | Done | Versioned `sift-sms-backup` JSON via Storage Access Framework (`opt*` forward/backward compatible + content signature deduplication) |
| Travel Reminders | Done | Local `TravelParser` (IndiGo, Air India, IRCTC, redBus, etc.) + `TravelRemindersScreen` + **Add to Calendar** |
| Privacy Promise UI | Done | Crisp, clear architectural promise sheet in Settings |

## Environment Limitations (Honest Report)

- **Android Emulator**: No emulator binary or AVD image is installed in this VM, so live emulator visual/biometric testing cannot be performed here.
- **Verification**: Full Gradle compilation (`assembleDebug`, `assembleRelease` with R8 & `lintVitalRelease`), JUnit unit tests, and Robolectric + in-memory Room tests.
