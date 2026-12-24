# Privacy Policy & Security Model — Sift

Sift is built from the ground up to be **offline-first** and **privacy-first**.

## Hard Technical Guarantees

- **No `INTERNET` permission**: Sift does not declare `android.permission.INTERNET` in `AndroidManifest.xml`. Android itself prevents the app from making network connections.
- **No cloud backup**: `android:allowBackup="false"` prevents SMS databases or preferences from being silently copied to third-party cloud backups.
- **No ads, trackers, or analytics SDKs**: Only standard AndroidX, Kotlin, Room, Hilt, and Coil (local URI loading) libraries are bundled.
- **No account required**: Core functionality works immediately without sign-in.

## Permissions Used & Why

| Permission | Purpose |
| --- | --- |
| `READ_SMS` | Import and display existing SMS messages from the device's Telephony provider |
| `RECEIVE_SMS` | Receive incoming SMS messages when set as the default SMS app |
| `SEND_SMS` | Send outgoing single and multipart SMS messages |
| `RECEIVE_MMS` / `RECEIVE_WAP_PUSH` | Required by Android to hold the Default SMS App role |
| `READ_CONTACTS` | Optional — resolves phone numbers to contact names and photos without copying your contacts database |
| `READ_PHONE_STATE` | Optional — enumerates active SIM cards for dual-SIM sending and default SIM preference |
| `POST_NOTIFICATIONS` | Show incoming SMS alerts (Android 13+) |
| `USE_BIOMETRIC` | Optional — powers the biometric app lock toggle in Settings |

## On-Device Privacy Features

- **Lock-screen notification privacy**: Choose between showing sender & message, sender only, or hiding everything ("New message").
- **Quiet promotions**: Promotional notifications are silenced by default.
- **Biometric app lock**: Optional fingerprint/face/device credential gate on launch.
- **Local categorization**: All OTP, transaction, and promotion sorting runs deterministically on your phone.
