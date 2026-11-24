# Xoiper - Neobrutalist Android SIP Softphone Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a 1:1 SIP VoIP softphone Android application with Linphone SDK, featuring a high-contrast Neobrutalism UI design, dialer with DTMF, active call controls (mute, speaker, hold, blind transfer), incoming call screen, call history via Room, device contacts, and SIP settings.

**Architecture:** Single-activity Android application built with Kotlin and Jetpack Compose. SIP signaling and RTP audio streaming are orchestrated by `SipManager` wrapping Linphone Core running inside a persistent `SipForegroundService`. Persistent data uses Jetpack DataStore (Preferences) for SIP credentials and Room Database for call logs.

**Tech Stack:** Kotlin 2.0+, Jetpack Compose (BOM 2024.09+), Material 3, Linphone SDK Android (5.3.+), Jetpack DataStore, Room 2.6+, AndroidX Lifecycle & Navigation Compose, SoundPool for DTMF.

**Spec:** [docs/superpowers/specs/2026-11-24-xoiper-voip-design.md](file:///d:/Xoiper/docs/superpowers/specs/2026-11-24-xoiper-voip-design.md)

## Global Constraints

- **Platform Target:** Android 14/15 ready (`targetSdk = 35`, `minSdk = 26`).
- **Distribution Model:** Direct APK sideloading with `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` for persistent background SIP connectivity.
- **Design Language:** Neobrutalism (2.5dp black border `#121212`, 4dp zero-blur hard offset shadow `offset(4.dp, 4.dp)`, tactile button press translation `+4.dp, +4.dp`, vibrant palette).
- **Audio Stack:** Linphone SDK Android for SIP RFC 3261, RTP/RTCP, codecs (G.711 PCMU/PCMA, Opus), AEC, and AGC.
- **Service Type:** `ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL` on Android 14+ with sticky notification.

## Review Focus

1. **Audio Focus Loss on Incoming GSM Call:** When a native cellular call arrives while a SIP call is active, `SipManager` must automatically put the SIP call on hold or pause audio without crashing.
2. **Proximity Sensor Screen-Off:** Screen must turn off when holding the phone to ear during an active call and immediately turn back on when removed, without touching screen elements accidentally.
3. **Network Handover (Wi-Fi to LTE):** Changing networks during registration or an active call must trigger Linphone Core network refresh without app crash or socket freeze.
4. **Invalid SIP Credentials Feedback:** Entering wrong password or unreachable PBX domain must surface clear `FAILED: Bad Credentials` or `TIMEOUT: Server Unreachable` in the UI rather than hanging indefinitely.
5. **Lockscreen Incoming Call Interaction:** Receiving a call while the phone is locked must turn on the screen (`setShowWhenLocked(true)`, `setTurnScreenOn(true)`) and allow answering directly from the lock screen.

---

### Task 1: Android Project Scaffolding & Gradle Setup

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `app/build.gradle.kts`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/values/colors.xml`
- Test: `app/src/test/java/com/xoiper/android/SanityTest.kt`

**Interfaces:**
- Consumes: None (Root project initialization)
- Produces: Compilable Android Gradle project with Compose BOM, Linphone SDK repository, and Room/DataStore dependencies.

- [ ] **Step 1: Write root and app Gradle build configuration**
Create `settings.gradle.kts`, `build.gradle.kts`, and `app/build.gradle.kts` with plugins:
`com.android.application`, `org.jetbrains.kotlin.android`, `org.jetbrains.kotlin.plugin.compose`.
Add Linphone Maven repository: `maven { url = uri("https://linphone.org/maven_repository") }` and `google()`, `mavenCentral()`.
Configure dependencies:
- Compose BOM: `androidx.compose:compose-bom:2024.09.02`
- Compose UI, Material 3, Material Icons Extended
- Navigation Compose: `androidx.navigation:navigation-compose:2.8.2`
- Linphone SDK: `org.linphone:linphone-sdk-android:5.3.+`
- DataStore: `androidx.datastore:datastore-preferences:1.1.1`
- Room: `androidx.room:room-runtime:2.6.1`, `androidx.room:room-ktx:2.6.1`
- JUnit 4, Kotlin Test, MockK, Coroutines Test

- [ ] **Step 2: Configure AndroidManifest.xml**
Create `app/src/main/AndroidManifest.xml` with permissions:
`INTERNET`, `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_PHONE_CALL`, `WAKE_LOCK`, `READ_CONTACTS`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `VIBRATE`.
Register `MainActivity`, `IncomingCallActivity`, and `SipForegroundService`.

- [ ] **Step 3: Write SanityTest.kt**
Create unit test `app/src/test/java/com/xoiper/android/SanityTest.kt` asserting that test harness runs.

- [ ] **Step 4: Verify Gradle build and test run**
Run: `./gradlew testDebugUnitTest`
Expected: BUILD SUCCESSFUL with SanityTest passing.

- [ ] **Step 5: Commit**
`git add settings.gradle.kts build.gradle.kts app/`
`git commit -m "chore: setup Android project scaffolding with Linphone and Compose dependencies"`

---

### Task 2: Neobrutalism Design System Foundation (`core/designsystem`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/core/designsystem/NeoColor.kt`
- Create: `app/src/main/java/com/xoiper/android/core/designsystem/NeoTheme.kt`
- Create: `app/src/main/java/com/xoiper/android/core/designsystem/components/NeoButton.kt`
- Create: `app/src/main/java/com/xoiper/android/core/designsystem/components/NeoCard.kt`
- Create: `app/src/main/java/com/xoiper/android/core/designsystem/components/NeoTextField.kt`
- Create: `app/src/main/java/com/xoiper/android/core/designsystem/components/NeoBadge.kt`
- Create: `app/src/main/java/com/xoiper/android/core/designsystem/components/NeoKeypadButton.kt`
- Test: `app/src/test/java/com/xoiper/android/core/designsystem/NeoColorTest.kt`

**Interfaces:**
- Consumes: Compose Graphics & Layout
- Produces: `NeoButton`, `NeoCard`, `NeoTextField`, `NeoBadge`, `NeoKeypadButton`, `NeoColor` tokens used across all feature screens.

- [ ] **Step 1: Write NeoColorTest.kt**
Verify color tokens: `NeoBackground` (`#F5F2EB`), `NeoSurface` (`#FFFFFF`), `NeoBorder` (`#121212`), `NeoPrimary` (`#48E588`), `NeoDanger` (`#FF4D6D`), `NeoWarning` (`#FFD13B`), `NeoCyan` (`#40D3F5`), `NeoLilac` (`#C77DFF`).

- [ ] **Step 2: Implement NeoColor.kt and NeoTheme.kt**
Define Color constants and Compose Theme wrapper setting background to `NeoBackground`.

- [ ] **Step 3: Implement NeoButton with tactile physics**
Create `NeoButton(onClick: () -> Unit, modifier: Modifier, backgroundColor: Color, borderStroke: Dp = 2.5.dp, shadowOffset: Dp = 4.dp, content: @Composable () -> Unit)`:
Uses `InteractionSource` to detect pressed state: when pressed, content translates `+shadowOffset, +shadowOffset` and shadow collapses to `0.dp`, providing an authentic physical push click.

- [ ] **Step 4: Implement NeoCard, NeoTextField, and NeoBadge**
- `NeoCard`: Border `2.5.dp` solid `#121212`, hard offset shadow `4.dp`, rounded corners `12.dp`.
- `NeoTextField`: Solid border, high-contrast label, monospace text support, clear button.
- `NeoBadge`: Pill shape with solid border showing registration state (`● CONNECTED` in green, `● FAILED` in red).

- [ ] **Step 5: Implement NeoKeypadButton**
`NeoKeypadButton(digit: String, letters: String, onClick: () -> Unit)`:
Sized min `72.dp × 72.dp`, bold digit text, small uppercase letter captions (e.g. `2` with `ABC`), tactile press effect.

- [ ] **Step 6: Run tests and verify**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 7: Commit**
`git add app/src/main/java/com/xoiper/android/core/designsystem/`
`git commit -m "feat(designsystem): implement neobrutalism design tokens and components"`

---

### Task 3: Local Persistence - SIP Account Settings & Call History (`core/data` & `core/database`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/core/data/model/SipAccountConfig.kt`
- Create: `app/src/main/java/com/xoiper/android/core/data/repository/AccountPreferencesRepository.kt`
- Create: `app/src/main/java/com/xoiper/android/core/database/CallType.kt`
- Create: `app/src/main/java/com/xoiper/android/core/database/CallRecordEntity.kt`
- Create: `app/src/main/java/com/xoiper/android/core/database/CallDao.kt`
- Create: `app/src/main/java/com/xoiper/android/core/database/XoiperDatabase.kt`
- Create: `app/src/main/java/com/xoiper/android/core/data/repository/CallHistoryRepository.kt`
- Test: `app/src/test/java/com/xoiper/android/core/data/SipAccountConfigTest.kt`
- Test: `app/src/test/java/com/xoiper/android/core/database/CallRecordEntityTest.kt`

**Interfaces:**
- Consumes: Jetpack DataStore, Room Database
- Produces: `AccountPreferencesRepository` (CRUD for SIP settings), `CallHistoryRepository` (CRUD for call logs).

- [ ] **Step 1: Write SipAccountConfigTest.kt and CallRecordEntityTest.kt**
Verify model validation: valid SIP URI generation `sip:username@domain:port`, transport parsing (`UDP`, `TCP`, `TLS`), and call record duration formatting (`mm:ss`).

- [ ] **Step 2: Implement SipAccountConfig and AccountPreferencesRepository**
Define `SipAccountConfig(domain: String, port: Int = 5060, username: String, password: String, transport: SipTransport = SipTransport.UDP)`.
Implement DataStore read/write returning `Flow<SipAccountConfig?>`.

- [ ] **Step 3: Implement Room Entities and DAO**
Define `CallRecordEntity(id: Long = 0, remoteNumber: String, remoteName: String?, timestamp: Long, durationSeconds: Long, type: CallType)`.
Create `CallDao` with `@Query("SELECT * FROM calls ORDER BY timestamp DESC") Flow<List<CallRecordEntity>>`, `@Insert suspend fun insert(call: CallRecordEntity)`.

- [ ] **Step 4: Implement CallHistoryRepository**
Expose `fun getCallHistory(): Flow<List<CallRecord>>` and `suspend fun logCall(...)`.

- [ ] **Step 5: Run tests and verify**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 6: Commit**
`git add app/src/main/java/com/xoiper/android/core/data/ app/src/main/java/com/xoiper/android/core/database/`
`git commit -m "feat(data): implement sip account preferences and room call history repository"`

---

### Task 4: Device Contacts Integration (`core/contacts`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/core/contacts/ContactModel.kt`
- Create: `app/src/main/java/com/xoiper/android/core/contacts/ContactsRepository.kt`
- Test: `app/src/test/java/com/xoiper/android/core/contacts/ContactsRepositoryTest.kt`

**Interfaces:**
- Consumes: Android `ContactsContract`
- Produces: `ContactsRepository.getContacts(query: String?): Flow<List<ContactModel>>`, `resolveContactName(phoneNumber: String): String?`.

- [ ] **Step 1: Write ContactsRepositoryTest.kt**
Test query filter logic: filtering contacts by name or phone number, normalization of phone numbers (stripping spaces, hyphens).

- [ ] **Step 2: Implement ContactModel and ContactsRepository**
Define `ContactModel(id: String, displayName: String, phoneNumber: String, photoUri: String? = null)`.
Implement `ContactsRepository` with Android `ContentResolver` queries on `ContactsContract.CommonDataKinds.Phone`. Handle absence of `READ_CONTACTS` permission gracefully by emitting empty list.

- [ ] **Step 3: Run unit tests**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 4: Commit**
`git add app/src/main/java/com/xoiper/android/core/contacts/`
`git commit -m "feat(contacts): implement device contacts query repository with search filter"`

---

### Task 5: SIP Core Engine & Manager (`core/sip`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/core/sip/model/SipState.kt`
- Create: `app/src/main/java/com/xoiper/android/core/sip/audio/DtmfTonePlayer.kt`
- Create: `app/src/main/java/com/xoiper/android/core/sip/SipManager.kt`
- Test: `app/src/test/java/com/xoiper/android/core/sip/SipStateTest.kt`

**Interfaces:**
- Consumes: Linphone SDK Core, `AccountPreferencesRepository`, `CallHistoryRepository`
- Produces: `SipManager` with `registrationState: StateFlow<RegistrationState>`, `activeCall: StateFlow<ActiveCallInfo?>`, audio controls, and DTMF tones.

- [ ] **Step 1: Write SipStateTest.kt**
Test `RegistrationState` (None, Progress, Ok, Failed(reason)) and `CallState` transitions (Idle, OutgoingInit, OutgoingRinging, Connected, Paused, Ending, Released).

- [ ] **Step 2: Implement DtmfTonePlayer**
Use Android `ToneGenerator` (stream `STREAM_VOICE_CALL`) or `SoundPool` to generate standard ITU-T DTMF tones (0-9, *, #) on keypress with volume control.

- [ ] **Step 3: Implement SipManager**
Wraps Linphone `Core`:
- `initCore(context: Context)`
- `registerAccount(config: SipAccountConfig)`: creates `AccountParams`, sets identity, server address, transport protocol (UDP/TCP/TLS), and adds account to Linphone Core.
- `makeCall(destination: String)`: creates outgoing call, configures audio codecs.
- `answerCall()`: answers incoming call.
- `hangupCall()`: terminates active call.
- `toggleMute(muted: Boolean)`: mutes/unmutes local microphone.
- `toggleSpeaker(speakerOn: Boolean)`: routes audio to speakerphone or earpiece via `AudioManager`.
- `toggleHold(hold: Boolean)`: pauses or resumes active call via Linphone `call.pause()` / `call.resume()`.
- `sendDtmf(char: Char)`: sends SIP DTMF tone via RFC 2833 / SIP INFO and plays local tone.
- `transferCall(targetNumber: String)`: executes blind call transfer via Linphone `call.transfer(targetNumber)`.
- Listens to Linphone Core callbacks and logs ended calls to `CallHistoryRepository`.

- [ ] **Step 4: Run unit tests**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 5: Commit**
`git add app/src/main/java/com/xoiper/android/core/sip/`
`git commit -m "feat(sip): implement sip core manager, audio control, and dtmf tone player"`

---

### Task 6: Background Service, Incoming Call Alerting & Proximity Sensor (`core/sip/service`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/core/sip/service/SipForegroundService.kt`
- Create: `app/src/main/java/com/xoiper/android/core/sip/service/ProximitySensorManager.kt`
- Create: `app/src/main/java/com/xoiper/android/core/sip/service/CallNotificationHelper.kt`
- Test: `app/src/test/java/com/xoiper/android/core/sip/service/CallNotificationHelperTest.kt`

**Interfaces:**
- Consumes: `SipManager`, Android `NotificationManager`, Android `SensorManager`
- Produces: Running foreground service keeping SIP socket connected, lock-screen full-screen intent launcher, and ear proximity screen sleep.

- [ ] **Step 1: Write CallNotificationHelperTest.kt**
Verify notification channel creation (`xoiper_service_channel`, `xoiper_incoming_calls_channel`) and full-screen intent creation.

- [ ] **Step 2: Implement ProximitySensorManager**
Wraps Android `Sensor.TYPE_PROXIMITY` with `PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK`. Activates during active calls when audio is on earpiece; releases when call ends or speaker is active.

- [ ] **Step 3: Implement CallNotificationHelper**
Creates:
- Ongoing service notification showing registration extension pill.
- High-priority heads-up notification with action buttons "Answer" and "Decline" with `PendingIntent` launching `IncomingCallActivity`.

- [ ] **Step 4: Implement SipForegroundService**
Subclasses `android.app.Service`. Starts in foreground with `ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL`. Keeps Linphone Core iterated in background and acquires partial wake lock when required.

- [ ] **Step 5: Run tests and verify**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 6: Commit**
`git add app/src/main/java/com/xoiper/android/core/sip/service/`
`git commit -m "feat(service): implement sip foreground service, notification helper, and proximity manager"`

---

### Task 7: Dialer & Keypad UI (`ui/dialer`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/ui/dialer/DialerViewModel.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/dialer/DialerScreen.kt`
- Test: `app/src/test/java/com/xoiper/android/ui/dialer/DialerViewModelTest.kt`

**Interfaces:**
- Consumes: `SipManager`, `NeoButton`, `NeoKeypadButton`, `NeoBadge`, `DtmfTonePlayer`
- Produces: `DialerScreen` Composable with keypad, number display, DTMF audio, and call trigger.

- [ ] **Step 1: Write DialerViewModelTest.kt**
Test digit input, backspace, long-press `0` to insert `+`, clear all, and `initiateCall` dispatching to `SipManager`.

- [ ] **Step 2: Implement DialerViewModel**
Exposes `uiState: StateFlow<DialerUiState>` containing current input number, SIP registration status, and formatting helpers.

- [ ] **Step 3: Implement DialerScreen**
Renders Neobrutalist dialer:
- Top bar with account status pill (`● 101@sip.example.com`).
- Number display card with monospace font, backspace button, and cursor.
- 3x4 Neobrutalist Keypad grid (1-9, *, 0+, #) using `NeoKeypadButton`.
- Big Green `NeoButton` for "CALL" with phone icon.
- Audio and haptic feedback triggered on each key press.

- [ ] **Step 4: Run unit tests**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 5: Commit**
`git add app/src/main/java/com/xoiper/android/ui/dialer/`
`git commit -m "feat(ui): implement neobrutalist dialer screen with tactile dtmf keypad"`

---

### Task 8: Active In-Call Screen & Incoming Call UI (`ui/incall` & `ui/incoming`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/ui/incall/InCallViewModel.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/incall/InCallScreen.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/incall/TransferDialog.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/incoming/IncomingCallActivity.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/incoming/IncomingCallScreen.kt`
- Test: `app/src/test/java/com/xoiper/android/ui/incall/InCallViewModelTest.kt`

**Interfaces:**
- Consumes: `SipManager`, `NeoButton`, `NeoCard`, `NeoBadge`
- Produces: `InCallScreen` with audio toggles, blind transfer dialog, and `IncomingCallActivity` displaying lock-screen alert.

- [ ] **Step 1: Write InCallViewModelTest.kt**
Test timer tick formatting (`00:00`), mute toggle state, speaker toggle state, hold state, and transfer call delegation.

- [ ] **Step 2: Implement InCallViewModel**
Maintains call duration timer, remote caller info, mute/speaker/hold/transfer actions.

- [ ] **Step 3: Implement TransferDialog and InCallScreen**
- `TransferDialog`: Neobrutalist dialog with extension input field, "Transfer" green button, and "Cancel" button.
- `InCallScreen`: Caller ID card, duration timer, 6 control buttons in grid (Mute, Speaker, Hold, Keypad sheet for in-call DTMF, Transfer, Bluetooth), and full-width Red "END CALL" button at the bottom thumb zone.

- [ ] **Step 4: Implement IncomingCallActivity and IncomingCallScreen**
Configure `IncomingCallActivity` with flags `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, `FLAG_KEEP_SCREEN_ON`.
`IncomingCallScreen` shows pulsing caller badge, Decline (Red NeoButton), and Accept (Green NeoButton).

- [ ] **Step 5: Run unit tests**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 6: Commit**
`git add app/src/main/java/com/xoiper/android/ui/incall/ app/src/main/java/com/xoiper/android/ui/incoming/`
`git commit -m "feat(ui): implement active in-call screen with blind transfer and incoming call activity"`

---

### Task 9: Call History (Recents) & Contacts Screens (`ui/history` & `ui/contacts`)

**Files:**
- Create: `app/src/main/java/com/xoiper/android/ui/history/HistoryViewModel.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/history/HistoryScreen.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/contacts/ContactsViewModel.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/contacts/ContactsScreen.kt`
- Test: `app/src/test/java/com/xoiper/android/ui/history/HistoryViewModelTest.kt`
- Test: `app/src/test/java/com/xoiper/android/ui/contacts/ContactsViewModelTest.kt`

**Interfaces:**
- Consumes: `CallHistoryRepository`, `ContactsRepository`, `SipManager`, `NeoCard`, `NeoButton`
- Produces: `HistoryScreen` and `ContactsScreen` for bottom navigation tabs.

- [ ] **Step 1: Write HistoryViewModelTest.kt and ContactsViewModelTest.kt**
Test filter tabs (All, Missed, Outgoing, Incoming) on history records, and contact search query filtering.

- [ ] **Step 2: Implement HistoryViewModel and HistoryScreen**
- Filter chips: All, Missed, Outgoing, Incoming.
- List of `NeoCard` items displaying caller name/number, call type badge (colored arrow), timestamp, duration, and one-tap redial button.

- [ ] **Step 3: Implement ContactsViewModel and ContactsScreen**
- Top Neobrutalist search text field.
- Alphabetically sorted contact items with avatar placeholder, name, phone number, and phone call action icon.
- Handles permission request when `READ_CONTACTS` is not yet granted.

- [ ] **Step 4: Run unit tests**
Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 5: Commit**
`git add app/src/main/java/com/xoiper/android/ui/history/ app/src/main/java/com/xoiper/android/ui/contacts/`
`git commit -m "feat(ui): implement call history and device contacts screens"`

---

### Task 10: Settings Screen, Navigation Assembly & APK Verification Build

**Files:**
- Create: `app/src/main/java/com/xoiper/android/ui/settings/SettingsViewModel.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/settings/SettingsScreen.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/navigation/Screen.kt`
- Create: `app/src/main/java/com/xoiper/android/ui/navigation/AppNavigation.kt`
- Modify: `app/src/main/java/com/xoiper/android/MainActivity.kt`
- Test: `app/src/test/java/com/xoiper/android/ui/settings/SettingsViewModelTest.kt`

**Interfaces:**
- Consumes: All screens (`DialerScreen`, `HistoryScreen`, `ContactsScreen`, `SettingsScreen`, `InCallScreen`)
- Produces: Fully integrated Android application and testable APK (`app-debug.apk`).

- [ ] **Step 1: Write SettingsViewModelTest.kt**
Test validation of SIP fields (non-empty username, domain, port range 1-65535), saving to `AccountPreferencesRepository`, and triggering `SipManager.registerAccount()`.

- [ ] **Step 2: Implement SettingsViewModel and SettingsScreen**
Neobrutalist form fields:
- Server Domain / IP (e.g. `sip.mycompany.com`)
- Port (default `5060`)
- Username / Extension (e.g. `101`)
- Auth Username (optional)
- Password (obscured with eye toggle)
- Transport Selector chips: `UDP`, `TCP`, `TLS`
- Big "SAVE & CONNECT" Neobrutalist button with live registration status banner.

- [ ] **Step 3: Implement AppNavigation and BottomNavigationBar**
Neobrutalist Bottom Navigation with 4 tabs:
- `Keypad` (Dialer)
- `Recents` (History)
- `Contacts`
- `Settings`
Selected tab highlighted with solid black outline and vibrant yellow/lime background.

- [ ] **Step 4: Update MainActivity.kt**
Wire Compose theme, request runtime permissions (`RECORD_AUDIO`, `POST_NOTIFICATIONS`, `READ_CONTACTS`), and launch `SipForegroundService`.

- [ ] **Step 5: Run all unit tests and assemble APK**
Run: `./gradlew testDebugUnitTest`
Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL, producing `app/build/outputs/apk/debug/app-debug.apk`.

- [ ] **Step 6: Commit**
`git add app/src/main/java/com/xoiper/android/ui/settings/ app/src/main/java/com/xoiper/android/ui/navigation/ app/src/main/java/com/xoiper/android/MainActivity.kt`
`git commit -m "feat: complete navigation assembly, settings screen, and verify debug apk build"`
