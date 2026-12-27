# Contributing to Sift

Thank you for considering a contribution to Sift. Because Sift is an offline-first, privacy-focused SMS organizer, contributions should prioritize reliability, clarity, minimal dependencies, and respect for user privacy.

## Ways to Contribute

- **Report bugs:** Use the [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.yml). Never include real personal SMS content, OTP codes, bank details, or private phone numbers in issues or pull requests.
- **Suggest features:** Use the [Feature Request template](.github/ISSUE_TEMPLATE/feature_request.yml). Keep suggestions aligned with Sift's offline-first, no-account, no-ads scope.
- **Improve docs or copy:** Clear wording, accessibility labels, and documentation fixes are always appreciated.
- **Submit code & tests:** Bug fixes, classifier improvements (with synthetic fixtures), and unit/database tests are welcome.

## Development Setup

### Prerequisites
- JDK 17 or JDK 21
- Android Studio (Koala / Ladybug or newer)
- Android SDK Platform 35 & Build Tools 35.0.0
- Gradle 8.8

### Getting Started
```bash
git clone https://github.com/rajesh-io/sift-sms.git
cd sift-sms

gradle testDebugUnitTest
gradle lintDebug
gradle assembleDebug
```

## Coding Conventions

- **Language & UI:** Kotlin with Jetpack Compose and Material 3. Follow existing package layout (`domain`, `data`, `sms`, `worker`, `di`, `ui`).
- **Strings & accessibility:** Place all user-facing text and `<plurals>` in `app/src/main/res/values/strings.xml`. Avoid hardcoded English strings in Composables. Provide clear `contentDescription` labels on interactive icons.
- **Privacy rules:**
  - Do **not** add `android.permission.INTERNET` or any networking, analytics, tracking, or advertising SDK.
  - Do **not** commit signing keys, passwords, tokens, or personal SMS data.
  - Use **synthetic SMS fixtures only** in tests.
- **Database changes:** Increment Room schema version and provide a non-destructive `Migration` registered in `AppModule`. Commit the exported schema JSON if Room schema generation updates it.
- **Dependencies:** Avoid introducing unnecessary third-party libraries; verify license compatibility with Apache License 2.0.
- **Existing behavior:** Preserve user-facing workflows, swipe gestures, dual-SIM handling, encrypted backup compatibility, and existing tests.

## Branch & Commit Conventions

- Branch off `main` using descriptive names: `fix/sim-label-refresh`, `feat/search-filter`, `docs/privacy-note`.
- Use clear, imperative [Conventional Commits](https://www.conventionalcommits.org/) style messages when practical (e.g., `fix:`, `feat:`, `refactor:`, `docs:`, `test:`, `ci:`).
- Keep pull requests focused on one logical change.

## Pull Request Process

1. Run `gradle testDebugUnitTest`, `gradle lintDebug`, and `gradle assembleDebug` locally.
2. Verify your change on an Android device or emulator whenever UI, permissions, SMS, dual-SIM, or biometrics are touched.
3. Fill out the pull request template clearly, noting what changed and what was (or could not be) tested.
4. Wait for maintainer review and address any feedback.

## License

By contributing to Sift, you agree that your contributions will be licensed under the [Apache License 2.0](LICENSE).
