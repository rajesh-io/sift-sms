# Architecture — Sift SMS Organizer

Last updated: 2026-12-27 (`v1.5.2`, `versionCode = 8`)

## Overview

Sift follows **Clean Architecture + MVVM + Repository Pattern**, separating pure Kotlin domain logic, Android telephony integration, local persistence, encrypted backup serialization, background workers, and Jetpack Compose UI.

```text
app/src/main/java/com/sift/sms/
├── domain/
│   ├── model/         # Domain models & enums (Conversation, SmsMessage, SmsCategory, ColorPaletteTheme, ...)
│   ├── classifier/    # SmsClassifier interface, SenderNormalizer, RuleBasedSmsClassifier
│   └── travel/        # TravelParser & TravelReminder models (flights, trains, buses)
├── data/
│   ├── backup/        # BackupCodec (JSON v1 schema) & BackupCrypto (PBKDF2 + AES-256-GCM)
│   ├── local/
│   │   ├── entity/    # Room entities (Conversation, Message, BlockedSender, CategoryOverride, SearchHistory)
│   │   ├── dao/       # SiftDao (Flow, PagingSource, transactions, search, trash purge)
│   │   ├── SiftDatabase.kt (schema v2 + MIGRATION_1_2)
│   │   └── PreferencesDataSource.kt (DataStore Preferences)
│   └── repository/    # SmsRepository (single source of truth coordinating Room, Telephony, Contacts, Backup)
├── sms/
│   ├── receiver/      # SmsDeliverReceiver, MmsDeliverReceiver, SmsStatusReceiver
│   ├── service/       # HeadlessSmsSendService (RESPOND_VIA_MESSAGE)
│   ├── notification/  # NotificationHelper, NotificationActionReceiver
│   ├── SmsRoleHelper.kt
│   ├── ContactsResolver.kt
│   ├── SimHelper.kt
│   ├── SmsContentProviderDataSource.kt
│   └── SmsSender.kt
├── worker/            # SmsSyncWorker (HiltWorker + WorkManager)
├── di/                # AppModule (Hilt bindings)
├── MainActivity.kt    # Edge-to-edge host, biometric gate, onboarding/import gate, deep links
├── SiftApplication.kt # Hilt application + custom WorkManager configuration
└── ui/
    ├── theme/         # Color, Type, SiftShapes, SiftSpacing, SiftSmsTheme (Vermilion, Ocean, Forest, Dynamic)
    ├── components/    # Reusable Compose primitives + DateFormatters
    ├── navigation/    # SiftNavHost (4-tab bottom nav + detail routes)
    └── screens/       # onboarding, inbox, categories, search, travel, conversation, collections, settings
```

## Key Architectural Decisions

### 1. Authoritative SMS Store + Local Metadata Layer
- Android's `Telephony.Sms` ContentProvider remains the authoritative store for system SMS messages.
- Room (`SiftDatabase` v2) caches conversations and messages with a unique index on `systemId` for idempotent incremental imports and fast reactive `Flow` / `PagingSource` queries.
- App-specific metadata (`category`, `isCategoryPinned`, `isArchived`, `isSpam`, `isStarred`, `deletedAt`, `category_overrides`) lives in Room so user organization survives resyncs.
- All user-facing copy lives in `app/src/main/res/values/strings.xml` with proper `<plurals>` and accessibility descriptions.

### 2. Modular On-Device Classification & Travel Parsing
- `SmsClassifier` is a pure Kotlin interface with zero Android dependencies.
- `RuleBasedSmsClassifier` handles global patterns and Indian TRAI DLT headers (`XX-ENTITY-S/P/T/G`), OTP extraction, and six categories ordered in the UI as **All · Personal · OTPs · Transactions · Travel · Promos · Other**.
- Manual category reassignments persist in `category_overrides` (keyed by normalized sender/DLT entity) so future messages from that sender honor the user's choice.
- `TravelParser` extracts confirmed flight, train, and bus bookings (e.g., IndiGo, Air India, IRCTC, redBus) locally for `TravelRemindersScreen` with PNR copy and Calendar intent creation.
- A future on-device ML classifier can be swapped in via `AppModule.provideSmsClassifier()` without modifying repositories or UI.

### 3. No Duplicate Contacts Database
- `ContactsResolver` queries `ContactsContract.PhoneLookup` on demand with a bounded `LruCache(512)` using normalized cache keys so queued outgoing SMS still resolve saved contact names. If `READ_CONTACTS` is denied, it gracefully falls back to raw phone numbers.

### 4. Offline-First & Battery-Friendly Background Work
- Zero network stack and zero `INTERNET` permission.
- `SmsSyncWorker` runs incremental syncs (`date > lastSyncedTimestamp - 5s`) with `setRequiresBatteryNotLow(true)` and purges Trash entries older than 30 days.
- `SmsDeliverReceiver` uses `goAsync()` to persist, classify, and notify incoming SMS without blocking the main thread.

### 5. 30-Day Recently Deleted (`Room v2`, `MIGRATION_1_2`)
- Schema v2 adds indexed nullable `deletedAt: Long?` columns to `conversations` and `messages` via non-destructive `MIGRATION_1_2` registered in `AppModule`.
- Deleting a conversation or message soft-deletes it (`deletedAt = now`), hiding it from Inbox, Categories, Search, Archived, and Spam while keeping it recoverable in **Recently deleted**.
- `syncMessages()` preserves existing `deletedAt` values so resyncs never resurrect trashed items.
- Deletion from `Telephony.Sms` is deferred until the user chooses **Delete forever**, **Empty trash**, or `SmsSyncWorker` runs `purgeExpiredTrash()`.

### 6. AES-256-GCM Encrypted Backups Only
- `BackupCodec` encodes/decodes versioned JSON snapshots (`format = "sift-sms-backup"`) using `opt*` readers and content-signature deduplication for forward/backward compatibility across app versions.
- `BackupCrypto` wraps the snapshot in an authenticated encrypted envelope (`format = "sift-sms-backup-encrypted"`) using `PBKDF2WithHmacSHA256` (120,000 iterations, random 16-byte salt) and `AES/GCM/NoPadding` (256-bit key, random 12-byte IV, 128-bit auth tag).
- Legacy unencrypted backup import was removed in `v1.5.1`; `SettingsScreen` rejects non-encrypted files before decryption.

### 7. Dual-SIM Detection & Android 13+ Safety
- On Android 13+ (API 33+), `SubscriptionManager.getPhoneNumber(subId)` can throw `SecurityException` without `READ_PHONE_NUMBERS`. `SimHelper` isolates `getPhoneNumber()` inside its own `runCatching` so active SIM enumeration remains reliable.
- `ConversationViewModel` and `NewMessageViewModel` refresh `activeSims` dynamically and show a one-tap `READ_PHONE_STATE` chip when permission is missing.
- `syncMessages()` backfills `subscriptionId` on previously imported messages whose stored value was `-1`.

### 8. Biometric App Lock Lifecycle
- `MainActivity` collects DataStore preferences with `initialValue = null` and keeps `isUnlocked = false` until loaded, preventing any flash of unlocked content on cold start.
- Leaving the app (`onStop()`) resets `isUnlocked = false` when biometric lock is active.
- `SettingsScreen` checks `BiometricManager.canAuthenticate(...)` before enabling the toggle.

### 9. In-Place APK Upgrades & Signing
- Android permits updating an APK in place only when `applicationId` matches, `versionCode` increases, and the signing certificate matches.
- `app/build.gradle.kts` reads release signing config exclusively from environment variables (`SIFT_KEYSTORE_PATH`, `SIFT_KEYSTORE_PASSWORD`, `SIFT_KEY_ALIAS`, `SIFT_KEY_PASSWORD`) when all four are present; no signing keys or passwords are committed.

### 10. Design System & Themes
- Material 3 foundation customized with restrained typography, tabular numerals for OTPs/sender IDs, hairline dividers, and cardless list hierarchy.
- Three curated palettes (**Sift Vermilion**, **Nordic Ocean**, **Emerald Forest**) tuned independently for Light and Dark modes, plus Material You dynamic color on Android 12+.

### 11. Dynamic Launcher Icons (`activity-alias`)
- `MainActivity` remains permanently enabled and hosts `SEND`/`SENDTO` (`sms:`, `smsto:`, `mms:`, `mmsto:`) so default SMS behavior, notifications, and deep links are never disrupted.
- The `MAIN`/`LAUNCHER` intent-filter lives on 8 `<activity-alias>` entries (`.launcher.Classic` through `.launcher.Snow`) targeting `.MainActivity`. Only `.launcher.Classic` is enabled by default.
- `AppIcon` (`domain/model/AppIcon.kt`) is the single source of truth for persisted IDs, alias suffixes, and preview colors; `AppIconManager` (`launcher/AppIconManager.kt`) enables the target alias **before** disabling the others using `PackageManager.DONT_KILL_APP`, resolves component classes against `AppIcon.MANIFEST_NAMESPACE` (`com.sift.sms`) so debug builds with `applicationIdSuffix = ".debug"` resolve cleanly, and reconciles drifted states on startup in `SiftApplication`.
- All 8 icons provide adaptive layers in `res/mipmap-anydpi-v26/` and share a dedicated `evenOdd` cutout `res/drawable/ic_launcher_monochrome.xml` for crisp Android 13+ themed icons.
- **Launcher caching caveat:** Some Android launchers cache icons briefly or refresh/reset the task when the previously active alias is disabled. The selected icon is persisted to DataStore **before** calling `PackageManager`.
- **Adding a new icon variant:**
  1. Add `ic_launcher_<id>_background.xml` and `ic_launcher_<id>_foreground.xml` in `res/drawable/` (within the 66×66dp safe zone of the 108×108dp viewport).
  2. Add `ic_launcher_<id>.xml` and `ic_launcher_<id>_round.xml` in `res/mipmap-anydpi-v26/` referencing `@drawable/ic_launcher_monochrome`.
  3. Add an `<activity-alias android:name=".launcher.<Name>" android:enabled="false" android:targetActivity=".MainActivity">` entry in `AndroidManifest.xml`.
  4. Add the new entry to `AppIcon` enum (`domain/model/AppIcon.kt`), string entries in `strings.xml`, and `nameRes()`/`descRes()` mappings in `AppIconScreen.kt`.

## Data Flow

```text
Telephony.Sms / SmsDeliverReceiver
            │
            ▼
      SmsRepository ◄───► ContactsResolver / SimHelper
       │         │
       ▼         ▼
  Room (v2)   BackupCodec + BackupCrypto
       │
       ▼
  ViewModels (StateFlow) ───► Jetpack Compose Screens (strings.xml)
```

## Known Platform Scope Limitations
- **MMS:** `MmsDeliverReceiver` is a compliant default-SMS-role stub; full MMS binary send/receive is deferred.
- **RCS:** Carrier/Google-proprietary protocol unavailable to third-party default SMS apps.
