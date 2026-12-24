# Sift — SMS Organizer

A calm, offline-first, privacy-first Android SMS organizer built natively with Kotlin, Jetpack Compose, and Material 3.

Sift combines automatic local categorization (Personal, Transactions, OTP & Auth, Promotions, Other) with a minimalist Swiss/Nothing-inspired visual identity, fast local search, dual-SIM support, and zero network dependencies.

## Key Features

- **Default SMS App Role**: Proper Android 10+ `RoleManager.ROLE_SMS` and pre-Q fallback, with `SMS_DELIVER`, `WAP_PUSH_DELIVER`, and `RESPOND_VIA_MESSAGE` components.
- **Zero Internet Permission**: Sift does **not** declare `android.permission.INTERNET` in its manifest. All classification, storage, and search happen locally on-device.
- **Smart Local Categorization**: Modular, deterministic `RuleBasedSmsClassifier` with support for Indian TRAI DLT sender headers (`VM-HDFCBK`, `AD-ICICIB-S`, `BP-MYNTRA-P`), UPI/bank alerts, and OTP code extraction.
- **Minimalist Inbox & Design System**: Independently tuned warm-paper light theme and OLED graphite dark theme with Signal Vermilion accents, tabular numerals, swipe-to-archive/delete, multi-select bulk actions, and one-tap OTP copy pills.
- **Full Conversation Experience**: Incoming/outgoing bubbles, date separators, delivery status ticks, sticky OTP copy banner, dual-SIM selector, message starring, forwarding/sharing, message details sheet, and category reassignment.
- **Fast Local Search**: Debounced search across message text, contact names, and phone numbers with date filters, quick filters, recent search history, and inline match highlighting.
- **30-Day Recently Deleted (Trash)**: Soft-deletes conversations and messages for 30 days with one-tap restore, manual delete-forever/empty trash, and automatic expiry purge in `SmsSyncWorker` (Room `v2` non-destructive migration).
- **Dual-SIM & Link Safety**: Displays `SIM 1` / `SIM 2` labels on messages, lets you switch SIMs before sending, uses 12-hour time (`h:mm a`), and offers copyable SMS link chips with an optional phishing warning dialog.
- **Privacy Controls**: Configurable notification preview privacy (`Full`, `Sender only`, `Hidden`), quiet promotions by default, and optional biometric app lock.

## Tech Stack

- **Language**: Kotlin 2.0.20
- **UI**: Jetpack Compose (BOM 2024.09.03), Material 3, Navigation Compose
- **Architecture**: Clean Architecture, MVVM, Repository Pattern
- **DI**: Hilt 2.52 (with KSP)
- **Persistence**: Room 2.6.1 (with Paging 3), DataStore Preferences 1.1.1, Android SMS ContentProvider
- **Background**: WorkManager 2.9.1 (`HiltWorker`), Android BroadcastReceivers
- **Security**: Android BiometricPrompt, zero `INTERNET` permission, `allowBackup="false"`
- **SDK**: `minSdk 26` (Android 8.0), `targetSdk 35`, `compileSdk 35`

## Build & Test

```bash
# Build debug APK
gradle assembleDebug

# Run unit & Room database tests
gradle testDebugUnitTest

# Build release APK (minified)
gradle assembleRelease
```

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — Layered architecture, database schema, SMS sync flow, and design system decisions
- [PRIVACY.md](PRIVACY.md) — Permissions justification and offline-first privacy guarantees
- [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) — Verified build/test status and honest environment notes

## License

Original project created for local, privacy-focused SMS management. No proprietary third-party branding or assets are used.
