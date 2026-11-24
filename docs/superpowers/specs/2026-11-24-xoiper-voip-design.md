# Design Document: Xoiper - Neobrutalist Android SIP Softphone

**Date:** 2026-11-24  
**Topic:** Xoiper Android VoIP/SIP Softphone App  
**Status:** In Review  
**Author:** Antigravity + User  

---

## 1. Intent & The "Why"
Zoiper is one of the most widely used SIP softphones for connecting to VoIP PBX systems (Asterisk, FreePBX, Kamailio, 3CX, OpenSIPS), but its mobile user interface is dated, utilitarian, and complex.

The goal of **Xoiper** is to build a modern, high-performance Android SIP softphone that provides a 1:1 functional VoIP feature set comparable to Zoiper, wrapped in a bold, fresh, high-contrast **Neobrutalism** UI design (thick dark borders, vibrant pastel & retro accents, tactile offset hard drop-shadows, and punchy typography).

---

## 2. Goals, Non-Goals, & Anti-Goals

### 2.1 Goals
1. **RFC 3261 SIP Compliance & Audio Engine**:
   - Register against any standard SIP server/PBX (UDP, TCP, TLS).
   - Audio transmission via RTP with standard VoIP codecs (G.711 μ-law/A-law, Opus, Speex).
   - Low latency, acoustic echo cancellation (AEC), automatic gain control (AGC), and jitter buffering.
2. **Core 1:1 Softphone Features**:
   - **Dialpad / Keypad**: Tactile DTMF numpad (0-9, *, #), number display, paste support, and quick call button.
   - **Active Call Management**: Two-way voice, mute microphone, speakerphone toggle, hold/resume, in-call DTMF pad, call duration timer, one-tap hangup, and **Blind Call Transfer** to another extension.
   - **Incoming Call Handling**: Background notifications and full-screen incoming call activity allowing accept/decline even when the device is locked or the app is closed.
   - **Call History / Recents**: Tabbed logs (All, Missed, Outgoing, Incoming) stored locally with timestamps, duration, and one-tap redial.
   - **Contacts Integration**: Dedicated Contacts tab querying Android device contacts (`ContactsContract`), instant search filter, caller name resolution, and one-tap calling.
   - **Account Settings**: SIP profile configuration (Server Domain/IP, Port, Username/Extension, Auth User, Password, Transport). Single active account at a time for v1 stored in DataStore.
3. **Neobrutalism Design System**:
   - Custom Jetpack Compose design system featuring 2.5dp solid black borders, 4dp zero-blur hard offset shadows, tactile pressed button animations (translation on tap to collapse shadow), high-contrast badges, and vibrant accent colors.
4. **Android Integration**:
   - Modern Android 14/15 support (`FOREGROUND_SERVICE_PHONE_CALL`, `POST_NOTIFICATIONS`, `TelecomManager`/`ConnectionService`).

### 2.2 Non-Goals (Scope for v1)
- **Video Calling**: Voice calls first; video calling can be added in a subsequent release.
- **Instant Messaging / SMS / Presence (SIMPLE)**: Focus purely on crisp voice telephony in v1.
- **Custom Proprietary Backend**: Does not require a custom backend; connects directly to standard open-standard SIP PBX infrastructure.

### 2.3 Anti-Goals
- **No generic/bland Material You design**: Avoid washed-out pastels with soft blurry shadows; strictly enforce the bold, tactile Neobrutalist aesthetic.
- **No fragile audio routing**: Avoid unstable raw audio thread hacks; leverage Linphone SDK's native hardware audio drivers and Android `AudioManager`.

---

## 3. Approaches Evaluated

| Approach | Architecture | Pros | Cons | Decision |
|---|---|---|---|---|
| **Approach 1 (Selected)** | **Kotlin + Jetpack Compose + Linphone SDK Android** | • Industry-standard C/C++ audio engine<br>• Full SIP RFC 3261, UDP/TCP/TLS, STUN/ICE<br>• Pre-compiled Android AARs<br>• Super fast UI development with Compose | Android-focused (KMP/iOS requires separate UI later) | **APPROVED BY USER** |
| **Approach 2** | Kotlin + PJSIP manual NDK | • Closest to raw Zoiper C engine | • Complex C++ NDK compilation, fragile ABI setup, difficult maintenance | Rejected |
| **Approach 3** | React Native + WebRTC / SIP.js | • Cross-platform | • Requires WebSockets (WSS) on PBX, cannot do standard UDP 5060, poor background call handling | Rejected |

---

## 4. Architecture & Technical Design

### 4.1 Tech Stack
- **Language**: Kotlin 2.x
- **UI Framework**: Jetpack Compose + Material 3 foundation with custom Neobrutalist design system
- **SIP & Media Engine**: `org.linphone:linphone-sdk-android:5.3.+` (or prebuilt Linphone Core AAR)
- **Architecture**: Single-Activity, MVI / MVVM pattern with Android Jetpack ViewModel & StateFlow
- **Dependency Injection**: Koin or Hilt (Koin lightweight recommended for clean coroutine binding)
- **Local Persistence**:
  - Jetpack DataStore (Preferences) for SIP Account settings
  - Room Database for Call History logs
- **Audio Routing**: Android `AudioManager` + Linphone Audio Device API (Speaker, Earpiece, Bluetooth SCO)
- **Background Execution**: Android `ForegroundService` with `ServiceType.PHONE_CALL`

### 4.2 Module / Package Structure
```
app/src/main/java/com/xoiper/android/
├── XoiperApplication.kt
├── MainActivity.kt
├── core/
│   ├── designsystem/          # Neobrutalism Design System
│   │   ├── Color.kt           # NeoPalette (Yellow, Lime, Coral, Cream, Black, Lilac)
│   │   ├── Type.kt            # Bold punchy typography
│   │   ├── Shape.kt           # Rounded corners (8dp-16dp) with solid borders
│   │   └── components/        # NeoButton, NeoCard, NeoTextField, NeoBadge, NeoKeypadKey
│   ├── sip/                   # VoIP & SIP Wrapper
│   │   ├── SipService.kt      # Android Foreground Service for persistent SIP lifecycle
│   │   ├── SipManager.kt      # LinphoneCore wrapper exposing Kotlin StateFlows
│   │   ├── SipState.kt        # RegistrationState, CallState, AudioRoute sealed classes
│   │   └── DtmfPlayer.kt      # SoundPool DTMF tone generator for tactile keypad feedback
│   ├── contacts/              # Device Contacts Repository
│   │   ├── ContactModel.kt
│   │   └── ContactsRepository.kt
│   └── database/              # Room DB for Call History
│       ├── CallRecord.kt
│       ├── CallDao.kt
│       └── XoiperDatabase.kt
└── ui/
    ├── navigation/            # Compose Navigation (Keypad, Recents, Contacts, Settings)
    ├── dialer/                # Keypad, DTMF, Number Display, Call Button
    ├── incall/                # Active Call Screen (Mute, Hold, Speaker, Transfer Dialog, End)
    ├── incoming/              # Incoming Call Screen / Heads-Up Notification
    ├── contacts/              # Contacts List Screen with Search & One-tap Call
    ├── history/               # Call History list with filter chips
    └── settings/              # SIP Account configuration form
```

---

## 5. Neobrutalism Design System Specification

### 5.1 Color Palette
- `NeoBackground`: `#F5F2EB` (Warm retro canvas)
- `NeoSurface`: `#FFFFFF` (Card & Key surfaces)
- `NeoBorder`: `#121212` (Solid pure black)
- `NeoPrimary / Call`: `#48E588` (Vibrant electric mint / lime)
- `NeoHangup / Danger`: `#FF4D6D` (Hot coral red)
- `NeoWarning / Hold`: `#FFD13B` (Canary yellow)
- `NeoAccent / Cyan`: `#40D3F5` (Electric blue)
- `NeoAccent / Lilac`: `#C77DFF` (Playful purple)

### 5.2 Visual Rules
- **Border**: Solid `2.5.dp` stroke `NeoBorder` on all cards, buttons, dialogs, and key elements.
- **Hard Shadow**: Hard offset `offset(x = 4.dp, y = 4.dp)` using `NeoBorder` with zero blur (`blur = 0.dp`).
- **Tactile Click Animation**: When pressed, `NeoButton` translates `+4.dp, +4.dp` and collapses shadow to `0.dp`, mimicking physical push buttons.
- **Keypad Buttons**: Large touch targets (min `72.dp × 72.dp`), bold number text, small uppercase letter captions (e.g. `2` with `ABC`), with audio and haptic feedback.
- **Status Indicator**: Pill badge with black border showing `● CONNECTED` in green, `● CONNECTING` in yellow, or `● OFFLINE` in red.

---

## 6. Key Screen Flows

### 6.1 Screen Mockup / Layout Blueprint

#### 1. Dialer Screen
```
+------------------------------------------+
|  [XOIPER]         [● 101@sip.pbx.com]    | <- Top Bar & Account Status Badge
+------------------------------------------+
|                                          |
|            +------------------+          |
|            |  08123456789     | [ <x ]   | <- NeoTextField (Monospace, clear button)
|            +------------------+          |
|                                          |
|        [ 1 ]       [ 2 ]       [ 3 ]     |
|                    ABC         DEF       |
|        [ 4 ]       [ 5 ]       [ 6 ]     | <- 3x4 Neobrutalist Keypad Grid
|        GHI         JKL         MNO       |    (2.5dp black border, 4dp hard shadow)
|        [ 7 ]       [ 8 ]       [ 9 ]     |
|        PQRS        TUV         WXYZ      |
|        [ * ]       [ 0 ]       [ # ]     |
|                      +                   |
|                                          |
|            +------------------+          |
|            |     [ CALL ]     |          | <- Big Green NeoButton (Electric Lime)
|            +------------------+          |
+------------------------------------------+
|  [Keypad]   [Recents]   [Contacts]  [⚙]  | <- Bottom Navigation Bar
+------------------------------------------+
```

#### 2. Active Call Screen
```
+------------------------------------------+
|              CALL IN PROGRESS            |
|                                          |
|             +-----------------+          |
|             |   ALEX JOHNSON  |          | <- Caller ID Card
|             |    Ext: 1002    |          |
|             +-----------------+          |
|                  02 : 45                 | <- Duration Timer
|                                          |
|        [ Mute ]   [ Speaker ]  [ Hold ]  |
|                                          | <- In-Call Control Grid
|        [ Keypad ] [ Bluetooth ][ Transfer|
|                                          |
|        +-------------------------+       |
|        |       END CALL          |       | <- Big Red NeoButton (Hot Coral)
|        +-------------------------+       |
+------------------------------------------+
```

---

## 7. Android System Integration & Background Strategy
1. **Target Distribution Model**:
   - Sideload / Direct APK installation & developer testing.
   - Prompts user on first launch for `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` so Android OS does not kill the persistent SIP socket in Doze mode.
2. **Background Service & Audio Management**:
   - `SipForegroundService` runs in the background with `ServiceType.PHONE_CALL` and a sticky notification.
   - Audio routing handled via Android `AudioManager` (request audio focus, toggle speakerphone, Bluetooth SCO) and proximity sensor wake lock (`PROXIMITY_SCREEN_OFF_WAKE_LOCK`) to turn off the screen when the phone is held against the ear.
3. **Incoming Call Alerting**:
   - When Linphone Core triggers `Call.State.IncomingReceived`, service fires a high-priority Notification with full-screen intent launching `IncomingCallActivity` (`setShowWhenLocked(true)`, `setTurnScreenOn(true)`).
   - Plays custom ringing audio and triggers device vibrator.
4. **Permissions**:
   - `RECORD_AUDIO`, `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_PHONE_CALL`, `WAKE_LOCK`, `READ_CONTACTS`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.

---

## 8. Development Phases & Milestones
- **Phase 1: Project Setup & Neobrutalism Design System**
  - Android Gradle setup (JDK 21, Compose BOM, Android 15 ready).
  - Implementation of core Neobrutalist design components (`NeoButton`, `NeoCard`, `NeoKeypadButton`, `NeoTextField`, `NeoBadge`, theme).
- **Phase 2: SIP Engine Integration (Linphone SDK)**
  - Integrate Linphone Android SDK dependencies.
  - Implement `SipManager` wrapper (Lifecycle, Registration, Call State, Audio routing).
  - Background `SipForegroundService` with notification channel.
- **Phase 3: Core UI Screens**
  - Dialer Screen with tactile DTMF audio feedback.
  - SIP Account Settings screen with validation and test connect.
  - Contacts Screen with search and one-tap dialing.
  - Active In-Call Screen with Mute, Speaker, Hold, DTMF sheet, Blind Call Transfer dialog, and End Call.
  - Incoming Call Screen & Heads-Up Notification.
  - Call History & Recents with Room database.
- **Phase 4: Verification & Polish**
  - Unit tests for SIP state mappers and Room DB.
  - End-to-end testing against standard SIP echo test / PBX server.

---

## 9. What's Left to the Builder
- Choosing exact Linphone SDK version / maven repository URL (e.g. `https://linphone.org/maven_repository`).
- Local sound synthesis vs bundled `.wav` DTMF sound assets for keypress audio.
- Fine-tuning specific corner radii (8.dp vs 12.dp) for the neobrutalist aesthetic.
