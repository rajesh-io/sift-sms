# Architecture — Sift SMS Organizer

## Overview

Sift follows **Clean Architecture + MVVM + Repository Pattern** with strict separation between domain rules, platform SMS integration, local persistence, and Jetpack Compose UI.

```
app/src/main/java/com/sift/sms/
├── domain/
│   ├── model/         # Pure Kotlin domain models (Conversation, SmsMessage, SmsCategory, ...)
│   └── classifier/    # SmsClassifier interface, SenderNormalizer, RuleBasedSmsClassifier
├── data/
│   ├── local/
│   │   ├── entity/    # Room entities (Conversation, Message, BlockedSender, CategoryOverride, SearchHistory)
│   │   ├── dao/       # SiftDao (Flow, PagingSource, transactions, search)
│   │   ├── SiftDatabase.kt
│   │   └── PreferencesDataSource.kt (DataStore Preferences)
│   └── repository/    # SmsRepository (single source of truth coordinating Room + Telephony + Contacts)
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
└── ui/
    ├── theme/         # Color, Type, SiftShapes, SiftSpacing, SiftSmsTheme
    ├── components/    # Reusable Compose primitives + DateFormatters
    ├── navigation/    # SiftNavHost (4-tab bottom nav + animated detail routes)
    └── screens/       # onboarding, inbox, categories, search, conversation, collections, settings
```

## Key Architectural Decisions

1. **Authoritative SMS Source + Local Metadata Layer**:
   - Android's `Telephony.Sms` ContentProvider remains the authoritative store for system SMS messages.
   - Room caches conversations and messages with unique indexing on `systemId` to guarantee idempotent incremental imports and fast reactive queries.
   - App-specific metadata (`category`, `isCategoryPinned`, `isArchived`, `isSpam`, `isStarred`, `category_overrides`) lives in Room so user organization choices survive resyncs.

2. **Modular Local Classification**:
   - `SmsClassifier` is a pure Kotlin interface with zero Android dependencies.
   - `RuleBasedSmsClassifier` handles global patterns and Indian TRAI DLT headers (`XX-ENTITY-S/P/T/G`).
   - Manual category reassignments persist in `category_overrides` (keyed by normalized sender/DLT entity) so future messages from that sender honor the user's choice.
   - A future on-device ML/TFLite classifier can be swapped in via `AppModule.provideSmsClassifier()` without modifying repositories or UI.

3. **No Duplicate Contacts Database**:
   - `ContactsResolver` queries `ContactsContract.PhoneLookup` directly on demand with a bounded `LruCache(512)` and gracefully returns raw phone numbers if `READ_CONTACTS` is denied.

4. **Offline-First & Battery-Friendly**:
   - Zero network stack, zero `INTERNET` permission.
   - `SmsSyncWorker` runs incremental syncs (`date > lastSyncedTimestamp - 5s`) with `setRequiresBatteryNotLow(true)`.
   - `SmsDeliverReceiver` uses `goAsync()` safely to persist and notify incoming SMS without blocking the main thread.

5. **30-Day Trash / Recently Deleted (`Room v2`, `MIGRATION_1_2`)**:
   - Schema v2 adds an indexed nullable `deletedAt: Long?` column to `conversations` and `messages` via a non-destructive `MIGRATION_1_2` registered in `AppModule`.
   - Deleting a conversation or message soft-deletes it (`deletedAt = now`), hiding it from Inbox, Categories, Search, Archived, and Spam while keeping it recoverable in **Categories → Collections → Recently deleted** (and Inbox overflow menu).
   - System `Telephony.Sms` provider deletion is deferred until the user explicitly chooses **Delete forever**, **Empty trash**, or `SmsSyncWorker` runs `purgeExpiredTrash(30 days)`.

6. **Dual-SIM Detection & Android 13+ Safety**:
   - On Android 13+ (API 33+), `SubscriptionManager.getPhoneNumber(subId)` throws `SecurityException` without `READ_PHONE_NUMBERS`. `SimHelper` isolates `getPhoneNumber()` inside its own `runCatching` so it never breaks active SIM enumeration.
   - `ConversationViewModel` and `NewMessageViewModel` refresh `activeSims` dynamically and expose a 1-tap `READ_PHONE_STATE` permission chip when Phone permission is missing.
   - `SmsRepository.syncMessages()` backfills `subscriptionId` on previously imported messages whose stored `subscriptionId` was `-1`.

7. **In-Place APK Upgrades & Signing**:
   - Android permits installing an updated APK directly over the previous version only when `applicationId` matches, `versionCode` increases, and the **signing certificate (keystore) is identical**.
   - Debug builds compiled on different machines/runners use different generated `debug.keystore` files, requiring uninstall before reinstall. Configure one persistent release keystore outside Git for seamless in-place updates.

8. **Known Platform Scope Limitations**:
   - MMS binary send/receive (`MmsDeliverReceiver` is a compliant role stub) is intentionally deferred to keep this release focused on reliable SMS.
   - RCS is a carrier/Google-proprietary protocol and is not accessible to third-party default SMS apps.
