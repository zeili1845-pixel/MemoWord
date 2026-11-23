# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Native Android (Kotlin + Jetpack Compose + Material 3 foundation + Room SQLite + WorkManager + AlarmManager + OkHttp + Android Keystore Encrypted Storage), targeting Android 9 through Android 17 (`minSdk = 28`, latest stable/preview `compileSdk`/`targetSdk` with full forward compatibility). Local command-line JDK + Android SDK build producing an installable APK directly on this machine.

## Users

Chinese-speaking English learners on Android phones and tablets (preparing for CET-4/CET-6/IELTS/考研 or expanding everyday academic and idiomatic English) who want deep memory retention rather than mechanical rote drilling, plus full personal sovereignty over their review cadence and AI-powered memory aids.

## Product Purpose

MomeWord is an offline-first Android English vocabulary learning application that combines the progressive context-rich active-recall study experience inspired by "不背单词", an AI-assisted etymology/root-comparison and playful mnemonic engine ("联想") plus idiom origin storytelling ("问起源"), and a continuous retention-curve memory scheduler paired with unrestricted user-defined review control. Success means a learner can import or start a wordbook in seconds, study words, phrases, and idioms in calm editorial focus, summon cached AI associations/origins effortlessly with their own API key, and trust the app to notify them precisely when memory drops below threshold or when their custom review alarm fires.

## Positioning

Unlike conventional flashcard apps that lock users into a rigid opaque algorithm and static dictionary glosses, MomeWord decouples learning-plan membership from review scheduling (even excluded/mastered items can hold independent custom review reminders), elevates phrases and idioms to first-class schedulable study units with on-demand origin stories, and pairs a continuous Ebbinghaus/FSRS retention curve with a user-owned BYOK (Bring Your Own Key) LLM assistant wrapped in museum-grade graphic typography and mask-driven transitions.

## Operating Context

- Daily commuting, desk study, and late-night review sessions on Android 9–17 phones and tablets (both bright daylight and low-light environments, hence first-class Light and Dark themes following system polarity by default).
- Pure offline-first local database (no user registration or cloud lock-in), with one-click full JSON local backup/restore (excluding API keys by default for safety).
- Pronunciation relies on offline Android TTS plus online UK/US real human dictionary audio cached locally to disk.
- Custom review notifications and low-retention curve digests fire in the background respecting user-defined Do Not Disturb windows and Android 12–17 notification/exact-alarm permission semantics.

## Capabilities and Constraints

- **Core Study Flow ("不背单词" benchmark):**
  - Progressive active-recall cards: headword + phonetic + audio + contextual hint -> three-state self-rating (`认识 / 模糊 / 忘记`) revealing complete definitions, collocation phrases (expandable example sentences), idioms/slang (expandable example sentences + `问起源` button to the right of the idiom meaning), and bilingual sentences.
  - Optional spelling reinforcement mode alongside primary card recall.
  - Curated built-in starter wordbooks (CET-4, CET-6, IELTS, 考研精选) rich with root families (e.g., `compute / impute / dispute / repute`), mnemonics (e.g., `gloom`), phrases, idioms, and bilingual examples.
  - Wordbook importer supporting `CSV`, `TXT`, `JSON`, and Anki `.apkg` packages.
- **AI Learning Assistant ("联想" & "问起源"):**
  - Configured under `设置 -> 配置学习助手`: OpenAI-compatible protocol with one-tap presets (DeepSeek, OpenAI, Gemini OpenAI-compatible, 硅基流动, 通义千问, Custom Base URL + Model + API Key), Keystore-encrypted local storage, and connection test button.
  - When API key is unconfigured, tapping `联想` or `问起源` opens a confirmation dialog letting the user confirm navigation to `配置学习助手` or decline and remain on the current card.
  - Bottom `联想` button displays a smooth, high-framerate iridescent back-and-forth flowing animation while the LLM is thinking, then reveals: (1) root/affix breakdown & cognate differentiation when roots exist; (2) playful/memorable mnemonic tricks.
  - Idiom `问起源` button sits directly to the right of the idiom's meaning and queries the LLM for the idiom's origin story.
  - All AI outputs are persisted in local Room cache (instant reload without re-spending tokens) with a manual `重新生成` option.
  - For sparse user-imported word lists lacking phrases/idioms/examples, an on-demand user-triggered AI enrichment button is available inside the card.
- **Continuous Retention Curve & Sovereign Review Scheduling:**
  - Modified Ebbinghaus / FSRS continuous retention model $R(t) \in [0\%, 100\%]$ dynamically updating memory stability after each rating; triggers bundled digest notifications when items drop below a user-configurable threshold (default `75%`).
  - Orthogonal state model for every Word, Phrase, and Idiom:
    - Learning plan membership (`IN_PLAN` vs `EXCLUDED_FROM_LEARNING`).
    - Review driver (`SYSTEM_CURVE` vs `CUSTOM_SCHEDULE` vs `NONE`).
    - Items marked mastered/irrelevant (`EXCLUDED_FROM_LEARNING`) leave routine daily learning/auto-curve queues yet can STILL carry an independent custom review schedule.
  - Review plan customization available both on the post-daily-goal summary screen and inline on any card.
  - Custom schedule expiry loop: exact notification fires at scheduled time -> tapping notification (or entering app with expired custom items) opens review for that item (with one-tap snooze available) -> immediately after completing recall rating, a decision dialog prompts the user to choose the next round (`继续自由定时 / 切回系统曲线 / 移出学习计划并可选留远期提醒`).
  - Phrases and idioms have global review toggles in Settings AND per-item schedule/exclusion controls, appearing as independent recall cards with expandable examples and `问起源`.
  - Tiered notifications: bundled summary for below-threshold curve items (anti-spam) + dedicated exact notification for user-scheduled items + configurable DND hours.
- **Deliverable:** Working Android APK compiled locally plus a comprehensive summary `README.md`.

## Brand Commitments

- **App Name:** `MomeWord` (English primary brand mark, Simplified Chinese default UI copy).
- **Binding Aesthetic & Motion Reference:** Must follow the `impeccable` design skill while synthesizing the editorial graphic design discipline & choreographed mask-driven transitions studied from the user-supplied Arknights graphic-design reference video (NOT a sci-fi/anime game skin) with Apple's calm spacious minimalism, translucent layering, and fluid zero-overshoot spring physics.

## Evidence on Hand

- User-supplied reference video (`media_1795362493532_3e1b4f87.mp4` — 8 Arknights graphic-design entrance compilations) analyzed frame-by-frame to distill concrete editorial typography, polarity contrast, hairline registration marks, and mask-driven transition choreography.
- Greenfield repository (`d:\MomeWord`); no prior legacy code or external backend.

## Product Principles

1. **Calm Focus First, Precision Delight Second:** Studying vocabulary is a high-frequency reading and recall task; every visual layer and animation must clarify memory state, word hierarchy, or navigation continuity—never distract with game-UI clutter.
2. **Sovereign Memory Control:** Algorithms advise, learners decide. Every word, phrase, and idiom lets the user override, exclude, or hand-schedule reviews without fighting the system.
3. **Zero-Waste Offline-First Reliability:** Instant startup, local SQLite caching for AI associations/origins and audio, encrypted local keys, and portable JSON backups mean the learner owns their study data forever.
4. **Honest Android Craft (API 28–37):** Native edge-to-edge layout, predictive back gesture support, 48dp+ touch targets, dynamic font-scale resilience, and graceful Android 9–17 notification/exact-alarm handling.

## Accessibility & Inclusion

- Minimum 48×48 dp touch targets with ≥8 dp spacing on all interactive controls.
- Full `sp` typography scaling resilience (tested at up to 1.3x system font scale).
- WCAG AA+ contrast (≥4.5:1 body text, ≥3:1 large display text) across both Light and Dark themes.
- Honors Android system `Remove animations` / `ANIMATOR_DURATION_SCALE == 0` setting by degrading geometric mask transitions and iridescent animations to clean crossfades / subtle static states without losing state clarity.
