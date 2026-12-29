# INFLUMANAGE

**Create. Manage. Grow.**

An all-in-one native Android workspace for content creators and influencers to plan content, generate AI-assisted ideas and scripts, read scripts on a built-in teleprompter, track manual growth metrics, manage brand collaborations, and run creator finances—available both as a **cloud-synced Firebase account** and as a **persistent offline Guest Mode**.

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [Dual Storage Mode: Guest & Authenticated](#dual-storage-mode-guest--authenticated)
- [Design System](#design-system)
- [Tech Stack](#tech-stack)
- [Architecture & Project Structure](#architecture--project-structure)
- [Data Model & Persistence](#data-model--persistence)
  - [Firestore Schema & Security Rules](#firestore-schema--security-rules)
  - [Local Room Database (Guest Mode)](#local-room-database-guest-mode)
  - [DataStore Preferences](#datastore-preferences)
  - [Guest-to-Account Cloud Migration](#guest-to-account-cloud-migration)
- [AI Integration (Firebase AI Logic)](#ai-integration-firebase-ai-logic)
- [Authentication & Permissions](#authentication--permissions)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Local Setup](#local-setup)
  - [Firebase Configuration](#firebase-configuration)
  - [Build & Run](#build--run)
- [Testing](#testing)
  - [JVM & Robolectric Unit Tests](#jvm--robolectric-unit-tests)
  - [Firestore Security Rules Tests](#firestore-security-rules-tests)
- [Navigation Routes](#navigation-routes)
- [Security & Privacy Highlights](#security--privacy-highlights)
- [Known Limitations & Setup Notes](#known-limitations--setup-notes)

---

## Overview

**INFLUMANAGE** is built for solo creators, YouTubers, Instagram/TikTok influencers, podcasters, educators, streamers, and digital entrepreneurs who want a calm, distraction-free business and creative studio on Android.

The application runs with clean **MVVM + Repository** architecture using **Kotlin**, **Jetpack Compose**, and **Material Design 3**, targeting **API 24–37** (`minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`).

---

## Key Features

1. **Home Dashboard** — Quick-glance workspace overview with profile context, monthly goals, upcoming schedule items, and shortcuts across creation, planning, and business tools.
2. **AI Idea Studio** — Generates structured content ideas (title, summary, target audience, 3–5 second hook, value proposition, thumbnail concept, suggested duration, CTA, and 5–8 outline beats) tailored to niche, platform, language, format, objective, and tone. Save, favorite, edit, delete, or queue ideas for the Content Planner.
3. **Script Studio & Editor** — Streams full, speakable creator scripts organized with clear section headings (`Opening Hook`, `Introduction`, `Main Content`, `Supporting Examples`, `Transitions`, `Key Takeaways`, `Conclusion`, `Call to Action`). Supports live word-count and speaking-time estimates, folders, favorites, duplication, revision tracking, and AI-powered script refinement actions.
4. **Creator Brain** — Context-aware AI strategy chat grounded strictly in the creator's saved profile, ideas, and scripts (without fabricating live social media analytics). Supports saving key messages and managing chat history.
5. **Content Planner & Production Tasks** — Calendar and workflow tracking across `Idea`, `Draft`, `In Progress`, `Ready`, and `Published` states with `Low` / `Medium` / `High` priority, optional links to source ideas/scripts, checklist tasks, and scheduled local reminders via **WorkManager** (`ContentReminderWorker` / `ReminderScheduler`).
6. **Teleprompter** — Built-in reading view linked directly to saved scripts so creators can record straight from their phone.
7. **Growth Tracker** — Manual periodic metric snapshots by platform (`followers`, `views`, `engagementRate`, `postsCount`, and notes) visualized with custom Compose charts.
8. **Brand Deal Manager** — 9-stage sponsorship pipeline (`Inquiry` → `Negotiation` → `Contract Sent` → `Signed` → `In Production` → `Submitted` → `Revision` → `Approved` → `Paid`) tracking deliverables, contacts, due dates, deal value, amount received, and pending balances.
9. **Creator Finance** — Income and expense ledger supporting `INR`, `USD`, `EUR`, and `GBP`, with payment status tracking (`Received`, `Pending`, `Paid`), optional deal linking, net profit summaries, and monthly cashflow breakdowns.
10. **Profile & Settings** — Editable creator profile, monthly content and follower goals, Light/Dark/System theme selection, currency preference, notification toggles, Guest Mode management, account upgrade flow, and full-cascade account/data deletion controls.

---

## Dual Storage Mode: Guest & Authenticated

INFLUMANAGE implements a three-state session model (`AppSessionMode`):

| Session State | Description | Backing Store |
| :--- | :--- | :--- |
| `UNAUTHENTICATED` | First launch or signed-out state; displays **Continue with Google**, **Sign in / Create account with email**, and **Continue as Guest**. | None |
| `GUEST` | Local-only creator workspace requiring no registration, email, or password. Skips the login screen on restart and includes an optional welcome setup screen. | **Room (`influmanage_guest.db`)** + **DataStore** |
| `AUTHENTICATED` | Full cloud-synced account authenticated via Google Sign-In (`CredentialManager`) or Firebase Email/Password. | **Cloud Firestore** + **DataStore** |

### Guest Mode Highlights
- Full access to all 10 creator modules with persistent local CRUD across app restarts.
- No anonymous Firebase Auth (`signInAnonymously()` is never used).
- Real Gemini AI generation via Firebase AI Logic + App Check, governed by a configurable local quota (`DEFAULT_GUEST_AI_LIMIT = 10`). Failed requests do **not** consume quota.
- Subtle **Guest Account** label and **Create Your Free Account** card inside Profile.
- **Subscription gating** in Settings explains that creating an account is required to unlock and manage subscriptions (no simulated purchases).
- **Exit Guest Mode** returns to sign-in while preserving saved local data; **Clear Guest Data** permanently removes all Room tables and resets guest flags after confirmation.

---

## Design System

INFLUMANAGE uses a minimalist editorial palette centered on charcoal, warm grey, off-white, and muted champagne gold—with zero purple/neon accents or noisy gradients.

| Token | Light Mode | Dark Mode | Usage |
| :--- | :--- | :--- | :--- |
| Background | `#F6F5F2` | `#151513` | App canvas |
| Primary Surface | `#FFFFFF` | `#1E1E1B` | Cards and sheets |
| Secondary Surface | `#EFEEEA` | `#272722` | Subtle containers and chips |
| Primary Text | `#20201E` | `#F3F1EB` | Headlines and body copy |
| Secondary Text | `#77756F` | `#AAA79F` | Subtitles and labels |
| Muted Text | `#9A9891` | `#858279` | Placeholders and hints |
| Border | `#E5E2DB` | `#36352F` | Outlines and dividers |
| Primary Charcoal | `#292925` | `#111110` | Primary buttons & CTAs |
| Champagne Gold | `#B6A078` | `#B6A078` | Active indicators & subtle highlights |
| Muted Gold | `#C7B895` | `#C7B895` | Secondary accents |
| Gold Tint | `#F1EDE3` | `#302B21` | Soft badge/icon backgrounds |
| Success | `#66816C` | `#8BA58C` | Positive states & income |
| Warning | `#B28A4D` | `#C3A16B` | Pending / caution indicators |
| Error | `#B7655C` | `#C77D73` | Errors & destructive actions |

Source tokens live in `app/src/main/java/com/example/core/design/`.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language | Kotlin `2.4.21` |
| UI Framework | Jetpack Compose (BOM `2026.06.01`), Material 3, Material Icons Extended |
| Build System | Gradle Kotlin DSL, AGP `9.1.1`, KSP `2.3.14` |
| Navigation | Jetpack Navigation Compose `2.8.9` |
| State & Async | ViewModel, Lifecycle Compose `2.8.7`, Kotlin Coroutines & Flow `1.10.2` |
| Local Database | Room `2.7.0` (`room-runtime`, `room-ktx`, `room-compiler`) |
| Preferences | Jetpack DataStore Preferences `1.1.7` |
| Background Work | WorkManager `2.10.0` |
| Cloud Backend | Firebase BOM `35.1.0` — Auth, Cloud Firestore, AI Logic (`firebase-ai`), App Check (reCAPTCHA & Debug) |
| Google Sign-In | Jetpack Credential Manager `1.5.0` & Google Identity (`googleid` `1.1.1`) |
| Images | Coil Compose `2.7.0` |
| Testing | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, AndroidX Test Core/JUnit, Node test runner for `firestore.test.js` |
| Config / Secrets | Maps Secrets Gradle Plugin `2.0.1` (`.env` / `.env.example`) |

---

## Architecture & Project Structure

The app swaps between **Room-backed** and **Firestore-backed** repositories transparently through shared `*DataSource` interfaces in `RepositoryContracts.kt`, keeping all ViewModels and Compose screens storage-agnostic.

```text
.
├── app/
│   ├── build.gradle.kts                  # App config, SDK versions, dependencies, signing
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       # INTERNET & POST_NOTIFICATIONS permissions
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt       # App entry, session routing, workspace wiring & migration UI
│       │   │   ├── AppViewModel.kt       # Profile, onboarding, and auth-scoped app state
│       │   │   ├── CreatorStudioViewModel.kt  # Ideas, scripts, Creator Brain, Guest AI quota
│       │   │   ├── ProductivityViewModel.kt   # Planner items, tasks, reminder scheduling
│       │   │   ├── BusinessViewModel.kt       # Growth snapshots, brand deals, finance ledger
│       │   │   ├── ai/
│       │   │   │   ├── AiModels.kt
│       │   │   │   └── InflumanageAiService.kt # Firebase AI Logic + streaming + fallback
│       │   │   ├── core/
│       │   │   │   ├── common/           # ThemePreferences (DataStore), AppCheckConfig, UiState, error handling
│       │   │   │   ├── design/           # Color, Type, Theme, reusable Compose components
│       │   │   │   ├── navigation/       # Routes definitions
│       │   │   │   └── notifications/    # ContentReminderWorker & ReminderScheduler
│       │   │   ├── data/
│       │   │   │   ├── local/            # Room entities, DAOs, JSON codec mappers, InflumanageDatabase
│       │   │   │   ├── migration/        # GuestDataMigrationService & MigrationDeduplicator
│       │   │   │   ├── models/           # Domain models & validation/date utilities
│       │   │   │   └── repositories/     # RepositoryContracts, Firestore repos, GuestLocalRepositories
│       │   │   └── feature/
│       │   │       ├── auth/             # AuthScreen, GoogleAuthHelper, EmailAuthHelper, dialogs
│       │   │       ├── business/         # GrowthTracker, BrandDeals, CreatorFinance, BusinessCharts
│       │   │       ├── creatorbrain/     # CreatorBrainScreen
│       │   │       ├── home/             # HomeScreen
│       │   │       ├── hubs/             # CreateHubScreen
│       │   │       ├── ideas/            # IdeaStudioScreen
│       │   │       ├── onboarding/       # OnboardingScreen & GuestWelcomeScreen
│       │   │       ├── planner/          # ContentPlannerScreen, calendar views, dialogs
│       │   │       ├── profile/          # ProfileScreen, EditProfileScreen, SettingsScreen
│       │   │       ├── scripts/          # ScriptListScreen, ScriptEditorScreen
│       │   │       ├── splash/           # SplashScreen
│       │   │       └── teleprompter/     # TeleprompterScreen
│       │   └── res/                      # Strings, themes, adaptive launcher icons, backup rules
│       └── test/java/com/example/
│           ├── GuestModeRobolectricTest.kt   # Room persistence, restart durability, DataStore, validation
│           ├── InflumanageUnitTest.kt        # Domain logic unit tests
│           ├── ExampleRobolectricTest.kt
│           └── ExampleUnitTest.kt
├── firebase.json                         # Named Firestore DB & emulator config (port 8085)
├── firebase-blueprint.json               # Entity schema blueprint for Firestore collections
├── firestore.rules                       # Owner-scoped zero-trust Firestore security rules
├── firestore.test.js                     # Automated emulator security rules test suite
├── gradle/libs.versions.toml             # Centralized version catalog
└── metadata.json                         # App name & description metadata
```

**Identifiers**
- `applicationId`: `com.aistudio.influmanage.qvkrmp`
- `namespace`: `com.example`
- `minSdk`: `24` · `targetSdk`: `37` · `compileSdk`: `37`
- Named Firestore database: `ai-studio-android-influman-12a68afa-ebbf-4e9d-b0ac-f7f193542ccd`

---

## Data Model & Persistence

### Firestore Schema & Security Rules

All cloud data is strictly owner-scoped under `/users/{userId}` with server timestamps (`FieldValue.serverTimestamp()`), field allow-lists, size/enum checks, and immutable `createdAt` enforcement in `firestore.rules`.

| Collection Path | Entity | Notes |
| :--- | :--- | :--- |
| `/users/{userId}` | `CreatorProfile` | Profile, niche, platforms, goals, currency (`INR`/`USD`/`EUR`/`GBP`) |
| `/users/{userId}/ideas/{ideaId}` | `ContentIdea` | AI/saved ideas, outline beats, favorite & planner queue state |
| `/users/{userId}/scripts/{scriptId}` | `CreatorScript` | Script content, folder, word count, speaking duration, revision count |
| `/users/{userId}/conversations/{conversationId}` | `BrainMessage` | Creator Brain chat turns (`user` / `model`), saved flag |
| `/users/{userId}/plannerItems/{itemId}` | `PlannerItem` | Status, priority, ISO date/time, reminder config, source links |
| `/users/{userId}/tasks/{taskId}` | `CreatorTask` | Checklist items with optional planner linkage |
| `/users/{userId}/growthSnapshots/{snapshotId}` | `GrowthSnapshot` | Manual follower, view, engagement rate, and post counts |
| `/users/{userId}/brandDeals/{dealId}` | `BrandDeal` | 9-stage brand deals with separate `dealAmount` and `amountReceived` |
| `/users/{userId}/financeEntries/{entryId}` | `FinanceEntry` | Income/expense ledger entries with optional `linkedDealId` |

### Local Room Database (Guest Mode)

`InflumanageDatabase` (version `1`, file `influmanage_guest.db`) mirrors the profile and all 8 collections locally with parameterized Room queries, JSON encoding (`GuestJsonCodec`) for string lists, and transactional helpers:
- `clearAllGuestData()` — atomically clears all 9 tables
- `countGuestRecords()` — counts non-profile records across guest tables
- `hasAnyGuestData()` — detects whether any profile or workspace data exists locally

### DataStore Preferences

`AppPreferencesRepository` (`influmanage_preferences`) stores:
- Theme mode (`SYSTEM`, `LIGHT`, `DARK`)
- Default currency (`INR`, `USD`, `EUR`, `GBP`)
- Notification toggles (goal, content, deal, and weekly summary reminders)
- Guest session state (`isGuestSession`, `guestOnboardingCompleted`, `guestAiUsageCount`, `guestAiUsageLimit`, `pendingGuestMigration`)

### Guest-to-Account Cloud Migration

When a guest upgrades via Google Sign-In or Email registration, `GuestDataMigrationService`:
1. Flags `pendingGuestMigration = true` prior to auth completion (for both Google and Email flows).
2. Reads the local guest profile and all 8 tables from Room.
3. Migrates the profile only if the target Firebase account does not already have one.
4. Queries existing server document IDs (`Source.SERVER`), filters missing records via `MigrationDeduplicator`, validates Firestore-safe IDs, and uploads in batches of up to `400` operations.
5. Re-reads `Source.SERVER` to verify every migrated record is present on the server.
6. Clears local Room storage and resets guest flags **only after verification succeeds**. If any step fails, local guest data remains intact for safe retry.

---

## AI Integration (Firebase AI Logic)

`InflumanageAiService` calls Gemini directly through **Firebase AI Logic** (`Firebase.ai`) protected by **Firebase App Check**—no API key is hardcoded in the APK.

- **Primary model**: `gemini-4-hydrogen` (`ThinkingLevel.LOW`, `25s` timeout)
- **Fallback model**: `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`, `35s` timeout) on transient timeouts, quota, or `429`/`503`/`504` server errors (never silently swallows `400`/`401`/`403` or App Check errors)
- **Structured JSON output** for AI Idea Studio (`Schema.obj`)
- **Streaming responses** for Script Studio, AI script edits, and Creator Brain chat
- **Honesty guardrails**: Creator Brain system instructions explicitly prevent inventing live analytics or revenue numbers from unconnected platforms.

---

## Authentication & Permissions

### Sign-In Methods
- **Google Sign-In** via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`)
- **Email / Password** via `EmailAuthHelper` (sign-in, account creation, password reset, local input validation, clear Firebase error mapping)
- **Continue as Guest** (local-only session using Room + DataStore)

### Android Permissions
Declared in `app/src/main/AndroidManifest.xml`:
- `android.permission.INTERNET` — Firebase Auth, Firestore, and Firebase AI Logic
- `android.permission.POST_NOTIFICATIONS` — Optional scheduled Content Planner reminders (requested at runtime where required)

No broad storage, camera, microphone, or location permissions are requested.

---

## Getting Started

### Prerequisites
- **Android Studio** with JDK 11+ (AGP `9.1.1`)
- **Android SDK** supporting API 37 (minimum runtime API 24)
- **Node.js** (optional, to run `firestore.test.js`)
- **Firebase CLI** (optional, to run the local Firestore emulator or deploy rules)

### Local Setup
1. Clone the repository and open it in Android Studio.
2. Copy `.env.example` to `.env` if you need custom local build config variables (`.env` and `local.properties` are gitignored—never commit secrets).
3. Ensure `debug.keystore` is available locally (generated automatically in AI Studio builds; do not commit production keystores).

### Firebase Configuration
1. Provide a valid `app/google-services.json` linked to your Firebase project (the Gradle plugin uses `MissingGoogleServicesStrategy.WARN`, though Firebase features require valid config).
2. Enable **Authentication** providers you plan to use:
   - **Google** (required for Google Sign-In)
   - **Email/Password** (required for email sign-in/registration; if disabled, the app shows an explanatory error)
3. Provision **Cloud Firestore** (or update `firestore_database_id` in Android resources and `firebase.json`) and deploy `firestore.rules`:
   ```bash
   firebase deploy --only firestore:rules
   ```
4. Enable **Firebase AI Logic** and configure **Firebase App Check** (reCAPTCHA / Debug provider for development).

### Build & Run
```bash
# Assemble debug APK
./gradlew :app:assembleDebug

# Run all local unit & Robolectric tests
./gradlew :app:testDebugUnitTest
```

---

## Testing

### JVM & Robolectric Unit Tests
Run with:
```bash
./gradlew :app:testDebugUnitTest
```
Includes:
- **`GuestModeRobolectricTest`** — Verifies all 9 Room guest repositories across database close/reopen (simulating app restart), `clearAllGuestData()`, DataStore session/onboarding/AI-counter transitions, `MigrationDeduplicator` filtering & Firestore ID validation, and `EmailAuthHelper.validateInputs`.
- **`InflumanageUnitTest`** — Domain utility and business logic checks.
- **`ExampleRobolectricTest` / `ExampleUnitTest`** — Baseline context and unit test verification.

> Note: Robolectric tests pin `@Config(sdk = [36])` because Robolectric `4.16.1` does not yet support API 37.

### Firestore Security Rules Tests
With the Firestore emulator running on `127.0.0.1:8085`:
```bash
FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js
```
Validates:
- Unauthenticated read/list/write denial across all collections
- Owner CRUD permissions
- Strict cross-user isolation
- Rejection of invalid roles, shadow fields, immutable field mutations, and future timestamps

---

## Navigation Routes

Defined in `app/src/main/java/com/example/core/navigation/Routes.kt`:

| Route | Screen |
| :--- | :--- |
| `home` | Home Dashboard |
| `create` | Create Hub |
| `idea_studio` | AI Idea Studio |
| `script_studio` | Script List & Generator |
| `script_editor/{scriptId}` | Script Editor with AI Edit Actions |
| `creator_brain` | Creator Brain AI Chat |
| `planner` | Content Planner & Tasks |
| `teleprompter` / `teleprompter/{scriptId}` | Script Teleprompter |
| `growth` | Growth Tracker, Brand Deals & Creator Finance |
| `profile` | Creator Profile |
| `edit_profile` | Edit Profile |
| `settings` | App Settings, Theme, Guest Mode & Account Controls |

---

## Security & Privacy Highlights

- Zero-trust, owner-scoped Firestore rules with strict schema and timestamp validation.
- No `signInAnonymously()` authentication bypass.
- No hardcoded API keys or embedded AI credentials—Gemini calls run through Firebase AI Logic + App Check.
- Parameterized Room queries via DAO annotations; no raw SQL concatenation.
- Verified, idempotent Guest-to-Account cloud migration that retains local data on failure.
- Least-privilege Android permissions (`INTERNET`, `POST_NOTIFICATIONS` only).
- `.gitignore` excludes `.env`, `local.properties`, `debug.keystore`, IDE files, and build artifacts.

---

## Known Limitations & Setup Notes

- **Email/Password Auth**: Must be explicitly enabled in the Firebase Authentication Console for email sign-up/sign-in to succeed.
- **No Live Social Account Integrations**: Growth Tracker metrics and Creator Finance entries are user-authored; INFLUMANAGE does not pull live analytics from YouTube, Instagram, TikTok, Facebook, or LinkedIn APIs.
- **Subscriptions**: Subscription management is gated behind creating an account; in-app billing/purchase flows are not simulated.
- **Device Verification**: Live Credential Manager Google Sign-In, App Check verification, notifications, and end-to-end cloud migration should be verified on a physical device or emulator with Firebase configured.

---

Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, WorkManager, and Firebase.
