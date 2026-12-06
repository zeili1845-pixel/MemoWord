# MomeWord

[简体中文](./README.md) | **English**

An offline-first native Android vocabulary app (Android 9–17, API 28–36) built with Kotlin, Jetpack Compose, and Room.

MomeWord focuses on four fundamentals: a personal memory curve calibrated by every recall rating, a zero-API-key bilingual dictionary with downloadable exam wordbooks, review scheduling decoupled from learning plans, and a local-encrypted BYOK AI assistant.

---

## Key Features

### 1. Adaptive Personal Memory Curve
- **Four-Parameter Online Calibration**: Instead of locking every learner to one static forgetting curve, MomeWord maintains a personal profile with decay exponent $\alpha$, stability scale $\kappa$, initial encoding $\gamma$, and lapse recovery $\lambda$. Every rating (`Know / Vague / Forgot`) computes the prediction residual and updates your curve in real time.
- **Interactive Onboarding & Live Comparison**: The onboarding flow includes an interactive simulator where tapping the three ratings bends the curve live. Both the Home and Schedule screens plot your calibrated curve against the generic baseline, with one-tap reset in Settings.

### 2. Sovereign Review Scheduling
- **Decoupled Plan & Review Control**: Every word, phrase, and idiom has two independent switches: learning-plan membership and review driver (`System Curve / Custom Schedule / None`). Mastered items removed from daily study can still carry standalone long-term reminders.
- **Custom Alarm Closure Loop**: Custom schedules fire exact notifications via `AlarmManager`. Right after you finish reviewing a due item, a dialog lets you pick the next step (reschedule, return to the memory curve, or remove from plan).
- **Anti-Spam Notifications**: Low-retention curve items are bundled into a digest by `WorkManager`, while custom schedules fire individually. Supports custom quiet hours and automatic alarm restoration after reboot.

### 3. Zero-API-Key Dictionary, Wordbooks & Dictation
- **Automatic Bilingual Hydration**: Even without configuring any API key, cards fetch English/Chinese definitions (with common and rare sense tags), word forms, collocations, and bilingual examples, caching everything permanently in Room while prefetching upcoming cards.
- **Wordbook Plaza & Local Import**: Includes 14 downloadable open-source exam wordbooks (CET-4/6, IELTS, TOEFL, GRE, Oxford 3000, BEC, SAT, and more; 50,000+ entries) plus local import for `JSON`, `CSV`, `TXT`, and Anki `.apkg` decks.
- **Instant Lookup & Random Dictation**: Search words directly from the top bar and save them to your notebook. Learned words can be selected for shuffled dictation in either voice read-aloud or blind-typing mode, with mistakes synced straight back to your memory curve.
- **Three-Tier Pronunciation**: Plays and caches UK/US human word audio and online neural sentence audio locally, falling back to Android `TextToSpeech` offline.

### 4. Bring-Your-Own-Key (BYOK) AI Assistant
- **OpenAI-Compatible & Hardware Encrypted**: Supports DeepSeek, OpenAI, Gemini, SiliconFlow, Qwen, and custom OpenAI Chat Completions endpoints. Your API key is stored locally via `AndroidKeyStore` (AES-256-GCM) and never sent to any third-party relay.
- **Root Mnemonics & Idiom Origins**: Tap **Associate (`联想`)** for root breakdowns and memorable mnemonics cached inline on the card. Tap **Origin (`问起源`)** beside any idiom for a structured origin story with reasoning-model thinking traces automatically filtered out.
- **Context-Aware Tutor Chat**: A dedicated AI Tutor tab with native Compose Markdown rendering can optionally read your active wordbook, weak words, and progress to tailor drills and quizzes.

### 5. Dusk Horizon UI & Offline Privacy
- **Interface & Motion**: Ships calibrated Dawn Mist (Light) and Midnight Nebula (Dark) themes, Double-Bezel cards, a compact collapsible Home archive for wordbooks and 7-day rhythm, predictive back gestures on Android 9–17, tablet `NavigationRail` layout, 6 built-in launcher icons, and custom gallery icon import.
- **Local-Only Privacy**: No accounts, no cloud lock-in, and no tracking. One-click local JSON backup and restore covers all wordbooks, memory states, and caches (excluding API keys by default).

---

## Compatibility & Import Formats

| Area | Details |
| :--- | :--- |
| **Android Support** | Android 9–17 (`minSdk = 28`, `targetSdk = 36`), edge-to-edge display, predictive back, and `>= 600dp` tablet rail |
| **Notifications & Alarms** | Runtime `SCHEDULE_EXACT_ALARM` (Android 12+) with graceful fallback and `POST_NOTIFICATIONS` (Android 13+) |
| **Wordbook Import** | `JSON` (full phrases/idioms/examples), `CSV`, `TXT` (tab/colon/comma/word-per-line), and Anki `.apkg` |

---

## Local Build

Open the project in Android Studio or build via the Gradle Wrapper:

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Release APK (R8 minification & resource shrinking enabled)
./gradlew assembleRelease
```

---

## Privacy

MomeWord runs completely offline-first on your device. No usage telemetry or API credentials ever leave your phone, and all study history can be exported or restored locally at any time.
