# Beauty — Personal AI Assistant (Android / Jetpack Compose)

**Beauty** is a modular Kotlin + Jetpack Compose Android personal AI assistant featuring a dark cosmic orbital UI, mandatory Owner Voice Lock enrollment & verification, multilingual Hindi/Hinglish/English Gemini conversations via Firebase AI Logic, local Room persistence, tiered Action Routing, and a live Permissions & Diagnostics Center.

## Architecture Overview
- `AppCheckInit.kt` — Configures Firebase App Check before Compose initialization (debug token persistence with `.commit()` + release reCAPTCHA Enterprise lookup).
- `core/AssistantModels.kt` — 7-state reactive machine (`IDLE`, `LISTENING`, `VERIFYING_OWNER`, `THINKING`, `SPEAKING`, `EXECUTING`, `BLOCKED`), language, execution mode, action tiers, and diagnostics contracts.
- `data/` — Room database (`memories`, `tasks`, `audit_logs`, `chat_messages`) + Preferences DataStore (`SettingsStore`) for local voiceprint embedding, sensitivity slider, and SHA-256 PIN fallback (demo default: `2026`).
- `services/VoiceLockService.kt` — `AudioRecord` PCM capture extracting a normalized 16-dimensional acoustic voiceprint embedding with cosine-similarity verification and safe offline fallback.
- `services/SpeechService.kt` — Android `SpeechRecognizer` (STT) + `TextToSpeech` (TTS) supporting `hi-IN` and `en-IN` locales, barge-in interruption, and cancellation.
- `services/GeminiAiService.kt` — Firebase AI Logic (`Firebase.ai`) streaming assistant using `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
- `services/ActionRouter.kt` — Multilingual router for **Tier 1** (Timers, Alarms, Reminders, Notes, Memory CRUD, Search, App Launch, Share), **Tier 2** (editable WhatsApp/SMS drafts), and **Tier 3** (Native Bridge diagnostics).
- `services/NativeDeviceBridge.kt` — Explicit `NativeDeviceBridge` interface and safe default diagnostic stub.
- `services/PermissionsDiagnostics.kt` — Live permission inspector, Android `Settings.ACTION_*` deep-link launcher, and capability test runner.
- `ui/` — Custom 60fps Canvas `OrbitalAvatarCanvas`, interactive `MemoryGraphCanvas`, mandatory `EnrollmentScreen`, and adaptive `DashboardScreen`.

## Wiring Native Android Bridges (Tier 3 Production Setup)
1. **Direct Telephony (`placeDirectCall`)**: Implement `NativeDeviceBridge` using `TelecomManager` or `Intent.ACTION_CALL` after confirming `Manifest.permission.CALL_PHONE`. Keep `Intent.ACTION_DIAL` as the zero-risk fallback.
2. **Screen Lock (`lockDeviceScreen`)**: Register a custom `AccessibilityService` declaring `android:canPerformGestures="false"` and call `performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)` (API 28+).
3. **Background Automation (`runBackgroundAutomation`)**: Combine `WorkManager` for scheduled routines with an explicit foreground service and battery optimization exemption.
4. **Hardware Voiceprint Upgrade**: Replace `VoiceLockService.extract16DimEmbedding()` with an on-device speaker-verification TFLite / ECAPA-TDNN model for biometric-grade accuracy.
