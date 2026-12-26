# Gem

A minimal, **pure Java + XML** Android personal assistant built with a **Papery Kindle monochrome (e-ink)** aesthetic.

---

## Overview

Gem is hosted by a single `MainActivity` with a custom 4-tab bar swapping four flat, high-contrast fragments:
1. **Modes** — One-tap system profile switcher (`SLEEP`, `WORK`, `SPRINT`, `NORMAL`) controlling Do Not Disturb, ringer mode, media/ring volumes, and screen brightness.
2. **Calendar** — Native Android `<CalendarView>` paired with a local SQLite event list and a multimodal input dock (text, mic audio recording, camera photo capture, audio/video file picker).
3. **Chat** — Persisted monochrome chat interface backed by local SQLite.
4. **Settings** — Theme toggle (`[LIGHT]`/`[DARK]`), AI provider toggle (`GEMINI`/`GROQ`), configurable model ID, BYO API key storage, Sign Out, and Account Deletion.

---

## Structural & Technical Decisions

| Decision | Choice | Rationale |
|---|---|---|
| **Language & UI** | Pure **Java 17 + XML** (zero Kotlin, zero JS/Python) | Cleanest portability in Android Studio with minimal plugin overhead. |
| **Build System** | **Groovy Gradle** (`build.gradle`, not `.kts`) | Avoids Kotlin DSL plugin friction. |
| **SDK Targets** | `compileSdk 35`, `minSdk 26`, `targetSdk 35` | Broad compatibility with modern Android 15 support. |
| **Theme System** | `Theme.AppCompat.DayNight.NoActionBar` | Avoids Material 3 dynamic tints/pills/elevations for strict flat e-ink black-and-white styling (`#F4F3EE` paper light / `#0A0A0A` inverted dark). |
| **Navigation** | Custom 4-tab `LinearLayout` (`MODES`, `CALENDAR`, `CHAT`, `SETTINGS`) | Crisp inverted active state with subtle `fade_in`/`fade_out` transitions; no Material ripple bloat. |
| **Display Mode** | Immersive sticky mode + `adjustResize` / `WindowInsetsCompat.Type.ime()` | Auto-hides status/navigation bars; input docks smoothly lift with the keyboard. |
| **Auth Gate** | Mandatory **Google Sign-In** via **Android Credential Manager** (`androidx.credentials`) + **Firebase Auth** | Modern replacement for deprecated `GoogleSignInClient`. |
| **Storage & Sync** | **Offline-first** local SQLite (`AppDbHelper`) with `updated_at` (epoch ms) **Last-Write-Wins** schema designed for **Cloud Firestore** (`users/{uid}/`) | Instant offline reads/writes with minimal Room/annotation-processor overhead. |
| **AI Backend** | Dual REST client (**Gemini** + **Groq**) via **OkHttp 4.12.0** + built-in **`org.json`** | Configurable provider and model IDs in `AiConfig`; avoids Gson and heavy SDK bloat. |
| **Calendar Parsing** | Strict JSON-only mode (`responseMimeType: "application/json"` / `json_object`) | Resilient parser strips markdown code fences and accepts both `JSONObject` and `JSONArray`. |
| **Audio Recording** | `MediaRecorder` **AAC-LC `.m4a`, 16 kHz mono, 32 kbps** | Tiny files (~240 KB/min) tuned for speech recognition. |
| **Camera Capture** | `ActivityResultContracts.TakePicturePreview()` with runtime `CAMERA` permission | Saves JPEG to cache and sends inline Base64 to Gemini for event extraction. |
| **API Key Storage** | Plain app-private `SharedPreferences` (with `local.properties` → `BuildConfig` fallback) | Simplest zero-dependency approach; no hardcoded keys in source. |
| **App Icon** | Resolution-independent Android **Adaptive Vector Icon** | Matte black `#0A0A0A` background with off-white `#F0F0EC` "Gem" lettering. |

---

## Mode Presets

| Mode | DND Filter | Ringer | Media Vol | Ring Vol | Brightness |
|---|---|---|---|---|---|
| `SLEEP` | Priority | Silent | 0% | 0% | 10% |
| `WORK` | Alarms only | Vibrate | 20% | 0% | 50% |
| `SPRINT` | All (Off) | Vibrate | 50% | 0% | 70% |
| `NORMAL` | All (Off) | Normal | 70% | 70% | Auto |

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/gem/assistant/
│   ├── MainActivity.java
│   ├── ThemeHelper.java
│   ├── api/
│   │   ├── AgentApiClient.java
│   │   └── AiConfig.java
│   ├── auth/
│   │   └── AuthActivity.java
│   ├── db/
│   │   ├── AppDbHelper.java
│   │   ├── CalendarEvent.java
│   │   └── ChatMessage.java
│   ├── modes/
│   │   ├── ModeController.java
│   │   ├── ModeProfile.java
│   │   └── ModesFragment.java
│   ├── calendar/
│   │   ├── AudioRecorderHelper.java
│   │   ├── CalendarFragment.java
│   │   └── EventAdapter.java
│   ├── chat/
│   │   ├── ChatAdapter.java
│   │   └── ChatFragment.java
│   └── settings/
│       └── SettingsFragment.java
└── res/
    ├── drawable/       # bg_eink_box, bg_eink_box_active, bg_eink_divider, ic_launcher_*
    ├── layout/         # activity_auth, activity_main, fragment_*, item_*
    ├── mipmap-anydpi-v26/ic_launcher.xml
    ├── values/         # Paper Light palette, strings, themes
    └── values-night/   # Inverted E-Ink Dark palette
```

---

## Setup & Build

1. Copy `local.properties.example` to `local.properties` and add your keys:
   ```properties
   GEMINI_API_KEY=your_gemini_key
   GROQ_API_KEY=your_groq_key
   ```
2. Create a Firebase project, enable **Authentication → Google** and **Cloud Firestore**, add your Android app (`com.gem.assistant`) with your debug **SHA-1** fingerprint, and place the downloaded file at `app/google-services.json`.
3. Update `default_web_client_id` in `app/src/main/res/values/strings.xml` with your Web Client ID (`client_type: 3`).
4. Open the project in Android Studio, sync Gradle, and run or build via **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
