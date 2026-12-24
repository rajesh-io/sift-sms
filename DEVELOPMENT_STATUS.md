# Development Status — Sift SMS Organizer

Last updated: 2026-12-24 (`v1.3.0`, `versionCode = 4`)

## Release History & Fixes

| Version | Highlights |
| --- | --- |
| `v1.0.0` (code 1) | Initial full app: Compose + M3 design system, Room v1, Default SMS role, Indian DLT/OTP classifier, Inbox/Categories/Search/Conversation/Settings, notifications, WorkManager sync |
| `v1.1.0` (code 2) | 12-hour time format (`h:mm a`), copyable SMS links with phishing warning + opt-out toggle, keyboard/IME inset fix, Contacts search & native picker in New Message, bulk Delete all promos, Google Messages–style non-replyable sender bar |
| `v1.2.0` (code 3) | Fixed Android 13+ `SimHelper.getPhoneNumber()` `SecurityException` that emptied active SIM list, reactive SIM refresh + 1-tap Phone permission chip, `subscriptionId` backfill, Room `v1 → v2` non-destructive `MIGRATION_1_2`, 30-day **Recently deleted (Trash)** screen & auto-purge |
| `v1.3.0` (code 4) | Fixed Trash hiding individually deleted messages & `syncMessages()` resetting `deletedAt` to `null`; fixed Biometric Lock cold-start bypass (`initialValue = null`, `isUnlocked = false`, `onStop` re-lock, enrollment check in Settings); normalized `ContactsResolver` cache keys & stopped caching unknown numbers so queued SMS keep contact names; added circular floating **Create SMS** button (FAB) hovering bottom-right on Inbox; **New Message** now shows existing conversation history when selecting a contact/number with prior messages |

## Current Status

| Area | Status | Notes |
| --- | --- | --- |
| Trash / Recently Deleted | Fixed in v1.3.0 | Shows both deleted conversations and individually deleted messages; `syncMessages()` preserves `deletedAt` |
| Biometric App Lock | Fixed in v1.3.0 | Waits for DataStore before deciding unlock state; re-locks on `onStop()`; validates enrollment when enabled |
| Contact Names (Queued SMS) | Fixed in v1.3.0 | Normalized cache key, no negative caching, preserves known contact name on send |
| Inbox Create SMS FAB | Done in v1.3.0 | `56.dp` circular floating action button hovering bottom-right above messages |
| New Message History | Done in v1.3.0 | Loads existing bubbles, timestamps & SIM labels when picking a contact/number with prior chats |

## Environment Limitations (Honest Report)

- **Android Emulator**: No emulator binary or AVD image is installed in this VM, so live emulator UI/biometric testing cannot be executed here.
- **Verification**: Full Gradle compilation (`assembleDebug`, `assembleRelease` with R8 & `lintVitalRelease`), JUnit unit tests, and Robolectric + in-memory Room tests.
