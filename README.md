# Xoiper

Native Android SIP VoIP Softphone with a Neobrutalism UI, powered by the Linphone SDK and Jetpack Compose.

## Screenshots

| Account Setup Wizard | Neobrutalist Dialer |
| :---: | :---: |
| <img src="docs/screenshots/screen_setup.png" alt="Setup Screen" width="280" /> | <img src="docs/screenshots/screen_dialer.png" alt="Dialer Screen" width="280" /> |

## Features

- **SIP Setup Wizard & Transport Auto-Detection:** Onboarding wizard (`OnboardingScreen`, `TransportDetector`) supporting UDP, TCP, and TLS transport detection.
- **Neobrutalism Design System:** Custom tactile components (`NeoButton`, `NeoCard`, `NeoKeypadButton`, `NeoBadge`, `NeoTextField`) built with Jetpack Compose.
- **Full VoIP Calling Flow:** Foreground SIP service (`SipForegroundService`), lock-screen incoming call UI (`IncomingCallActivity`), proximity sensor handling, DTMF tone playback (`DtmfTonePlayer`), and active in-call controls including blind transfer (`TransferDialog`).
- **Contacts & Call History:** Local call log persistence with Room (`XoiperDatabase`), account settings via DataStore Preferences, and device contact search (`ContactsRepository`).

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose (Material 3), Navigation Compose
- **VoIP Engine:** Linphone Android SDK (`org.linphone:linphone-sdk-android:5.3.110`)
- **Storage:** Room Database (KSP), Jetpack DataStore Preferences
- **Testing:** JUnit 4, Kotlin Test, Coroutines Test, MockK, Maestro E2E (`.maestro/`)

## Build & Testing

1. Clone the repository and open it in Android Studio (JDK 21 required).
2. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
3. *(Optional)* For release signing, copy `keystore.properties.example` to `keystore.properties` (ignored by Git) and configure your keystore credentials:
   ```bash
   ./gradlew assembleRelease
   ```

## License

This project is licensed under the MIT License — see [LICENSE](LICENSE).
