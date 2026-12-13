# 🥦 BiteCoach

![CI](https://github.com/deghislain/BiteCoach/actions/workflows/ci.yml/badge.svg)
![License](https://img.shields.io/badge/license-MIT-green)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-purple?logo=kotlin)
![Android](https://img.shields.io/badge/Android-API%2026%2B-brightgreen?logo=android)
![iOS](https://img.shields.io/badge/iOS-16%2B-lightgrey?logo=apple)
![KMP](https://img.shields.io/badge/Kotlin%20Multiplatform-KMP-blue?logo=kotlin)

> An agentic iOS & Android app that helps users improve their diet and save money on groceries — built with Kotlin Multiplatform.

---

## Features

| | Feature | Detail |
|---|---------|--------|
| 🔐 | **Secure authentication** | Firebase Auth (email + password). Tokens stored in Android Keystore-backed EncryptedSharedPreferences on Android, and iOS Keychain (`kSecAttrAccessibleWhenUnlockedThisDeviceOnly`) on iOS |
| 👤 | **User profile** | Name, age, weight, known illnesses, family members, diet goal |
| 🛒 | **Grocery lists** | Create named lists, add products with FTS-powered autocomplete from your personal catalog |
| 📸 | **Nutrition label capture** | Photograph any product label — ML Kit OCR (Android) or Vision framework (iOS) extracts calories, fat, sugar, protein entirely on-device |
| 🤖 | **AI Nutrition Coach** | Chat powered by Groq `llama-3.3-70b-versatile` — context-aware answers using your profile, diet goal, and scanned grocery lists |
| 💡 | **Smart recommendations** | Diet suggestions and cheapest-store picks generated automatically on each new list |
| 💰 | **Weekly price scraping** | Background WorkManager job (Android) / BGTaskScheduler (iOS) pulls deals from Firebase Cloud Functions |
| 🛡️ | **Production-grade security** | Full OWASP Mobile Top 10 mitigations — certificate pinning, SQLCipher encryption, Play Integrity API, input sanitization, prompt-injection guards |

---

## Platforms

| Platform | Min version | Entry point |
|----------|-------------|-------------|
| Android | API 26 (Android 8.0) | `app/` → `MainActivity` |
| iOS | iOS 16+ | `iosApp/` → `iOSApp.swift` → `MainViewController` |

Both platforms share ~65 % of code through the `shared/` KMP module and `composeApp/` Compose Multiplatform UI.

---

## Module Structure

```
BiteCoach/
├── app/                   Android application shell (DI wiring, Hilt, entry point)
├── composeApp/            Compose Multiplatform UI (commonMain + androidMain + iosMain)
├── shared/                KMP shared module — expect/actual platform boundaries
│   ├── commonMain/        Shared Kotlin (domain + data logic)
│   ├── androidMain/       Android: Keystore, WorkManager, ML Kit, CameraX
│   └── iosMain/           iOS: Keychain, BGTaskScheduler, Vision, AVFoundation
├── domain/                Pure Kotlin models, repository interfaces, use cases
├── data/                  Room DB, Firebase, Retrofit/OkHttp, ML Kit OCR, WorkManager
├── core/common/           Result<T> wrapper, InputSanitizer utility
└── core/ui/               Compose theme, AdaptiveNavScaffold, shared UI components
```

| Gradle module | Description |
|---------------|-------------|
| `:app` | Android application, Hilt DI wiring, navigation host, service registration |
| `:composeApp` | Compose Multiplatform screens — shared with iOS via `commonMain` |
| `:shared` | KMP expect/actual surface: `SecureStorage`, `OcrProcessor`, `BackgroundScheduler`, `DatabaseDriverFactory` |
| `:domain` | Pure Kotlin models, repository interfaces, all use cases |
| `:data` | Room 2.x, SQLCipher, Retrofit + OkHttp, Firebase Auth, ML Kit, WorkManager |
| `:core:common` | `Result<T>`, `InputSanitizer` (HTML/SQL stripping, URL validation, length caps) |
| `:core:ui` | Material 3 theme, `AdaptiveNavScaffold`, `WithCameraPermission`, `WindowSize` |

---

## Tech Stack

### Shared / Common
| Concern | Library |
|---------|---------|
| Language | Kotlin 2.1 |
| Coroutines | `kotlinx.coroutines` 1.10 |
| JSON | `kotlinx.serialization` 1.8 |
| DI (Android) | Hilt 2.56 |
| DI (shared/iOS) | Koin 4.0 |

### Android
| Concern | Library |
|---------|---------|
| UI | Jetpack Compose + Material 3 (via Compose BOM 2025.05) |
| Navigation | Navigation Compose 2.9 |
| Local DB | Room 2.7 + SQLCipher 4.9 (AES-256, release only) |
| Secure storage | Jetpack Security `EncryptedSharedPreferences` + Android Keystore |
| Network | Retrofit 2.11 + OkHttp 4.12 (TLS pinning) |
| OCR | ML Kit Text Recognition v2 (on-device) |
| Camera | CameraX 1.3 |
| Background | WorkManager 2.10 |
| Auth | Firebase Auth 33 |
| LLM | Groq API (`llama-3.3-70b-versatile`) via OpenAI-compatible REST |
| Tamper detection | Google Play Integrity API 1.4 |

### iOS
| Concern | Library / Framework |
|---------|---------------------|
| UI | Compose Multiplatform 1.8 |
| Secure storage | Keychain Services (`kSecClassGenericPassword`, `kSecAttrAccessibleWhenUnlockedThisDeviceOnly`) |
| OCR | Vision framework (`VNRecognizeTextRequest`) |
| Camera | AVFoundation / `PHPickerViewController` |
| Background | BGTaskScheduler |
| Networking | Ktor + Darwin engine (TLS pinning via `pinnedCertificates`) |
| Tamper detection | Apple AppAttest / DeviceCheck (Phase M7.7) |

---

## Setup

### Prerequisites

- Android Studio Ladybug (2024.2) or later
- JDK 17
- Android SDK with API 35
- **For iOS:** macOS, Xcode 16+, `iosSimulatorArm64` / `iosArm64` toolchain

### 1. Clone

```bash
git clone https://github.com/deghislain/BiteCoach.git
cd BiteCoach
```

### 2. Create `local.properties`

Create `local.properties` in the project root (this file is gitignored) and add:

```properties
# Android SDK path (Android Studio sets this automatically)
sdk.dir=/path/to/your/Android/sdk

# Groq API key — https://console.groq.com/keys
GROQ_API_KEY=gsk_...

# Google Cloud project number for Play Integrity API
# Found at: Google Play Console → Setup → App integrity → Cloud project
PLAY_CLOUD_PROJECT_NUMBER=123456789012

# Release keystore (required for assembleRelease)
RELEASE_STORE_FILE=/path/to/release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

### 3. Firebase

1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com).
2. Enable **Email/Password** authentication.
3. Add an **Android app** — download `google-services.json` → place in `app/`.
4. Add an **iOS app** — download `GoogleService-Info.plist` → place in `iosApp/iosApp/`.
5. Deploy the Cloud Function in `functions/` (see `functions/README.md`).

### 4. Certificate Pinning

Replace the SPKI SHA-256 pins in [`NetworkModule.kt`](data/src/main/java/com/bitecoach/data/di/NetworkModule.kt) and [`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml) with hashes for your own deployment:

```bash
openssl s_client -connect us-central1-<project>.cloudfunctions.net:443 2>/dev/null \
  | openssl x509 -pubkey -noout \
  | openssl pkey -pubin -outform DER \
  | openssl dgst -sha256 -binary \
  | base64
```

Always keep two pins (leaf + intermediate backup). See the rotation procedure comment in `network_security_config.xml`.

### 5. Build

```bash
# Android debug
./gradlew :app:assembleDebug

# Android release (requires keystore in local.properties)
./gradlew :app:assembleRelease

# iOS framework (requires macOS + Xcode)
./gradlew :shared:linkReleaseFrameworkIosArm64

# Unit tests (all modules)
./gradlew test

# Android Lint
./gradlew lint
```

---

## Architecture

```
UI (Compose Multiplatform)
        │
        ▼
   ViewModel  ←─ Hilt (Android) / Koin (shared)
        │
        ▼
   Use Cases  ─── domain / shared/commonMain
        │
        ▼
  Repositories  ─── domain interfaces
        │
        ├── Room + SQLCipher (Android)
        ├── SQLDelight (shared/KMP path)
        ├── Firebase Auth
        ├── Retrofit + OkHttp → Cloud Functions
        └── Groq REST API
```

**Clean Architecture + MVVM.** Each layer depends only inward; `:domain` has zero Android dependencies. Platform-specific code lives exclusively behind `expect/actual` boundaries in `:shared`.

- Full diagram: [`docs/BiteCoach_Architecture_Plan.md`](docs/BiteCoach_Architecture_Plan.md)
- KMP migration plan: [`docs/BiteCoach_KMP_Architecture_Plan.md`](docs/BiteCoach_KMP_Architecture_Plan.md)

---

## CI / CD

| Trigger | Workflow | What it does |
|---------|----------|-------------|
| Push / PR → `main`, `develop` | `ci.yml` | Unit tests, Lint, debug APK |
| Push tag `v*.*.*` | `release.yml` | Release APK, GitHub Release |
| Push tag `v*.*.*` | Codemagic `ios-testflight` | iOS IPA → TestFlight |

### Secrets required

| Secret | Description |
|--------|-------------|
| `GOOGLE_SERVICES_JSON` | Base64-encoded `google-services.json` |
| `GOOGLE_SERVICE_INFO_PLIST` | Base64-encoded iOS `GoogleService-Info.plist` |
| `GROQ_API_KEY` | Groq API key (`gsk_…`) |
| `PLAY_CLOUD_PROJECT_NUMBER` | 12-digit Google Cloud project number for Play Integrity |
| `KEYSTORE_BASE64` | Base64-encoded release keystore |
| `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` | Keystore credentials |
| `APP_STORE_CONNECT_API_KEY_ID` | App Store Connect API key ID |
| `APP_STORE_CONNECT_ISSUER_ID` | App Store Connect issuer UUID |
| `APP_STORE_CONNECT_PRIVATE_KEY` | App Store Connect `.p8` private key |

See [`.env.codemagic.example`](.env.codemagic.example) for the full reference with instructions.

---

## Security

BiteCoach targets full **OWASP Mobile Top 10** compliance on both platforms.

| OWASP | Risk | Android | iOS |
|-------|------|---------|-----|
| M1 | Credential usage | Keystore-backed `EncryptedSharedPreferences`; Groq key in `local.properties` only | Keychain `kSecAttrAccessibleWhenUnlockedThisDeviceOnly` |
| M2 | Supply chain | Gradle version catalog; Dependabot alerts | Same via CocoaPods / SPM audit |
| M3 | Auth / authorization | Firebase JWT validated server-side; `AuthInterceptor` auto-refreshes on HTTP 401 | Same Firebase Cloud Functions JWT check |
| M4 | Input validation | `InputSanitizer` strips HTML tags + null bytes, caps field lengths; LLM messages capped at 2 000 chars; store URLs validated HTTPS-only with private-range SSRF guard | Same (shared `commonMain` code) |
| M5 | Communication | TLS 1.2+ via `network_security_config.xml`; OkHttp `CertificatePinner` for Groq + Cloud Functions; cleartext blocked | ATS enforced; `NSRequiresCertificateTransparency` per domain; Ktor Darwin engine pinning |
| M6 | Privacy | Runtime camera rationale dialogs; `HttpLoggingInterceptor` set to `NONE` in release | `NSCameraUsageDescription`, `NSPhotoLibraryUsageDescription`, `NSFaceIDUsageDescription` |
| M7 | Binary protections | R8 full-mode; `debuggable=false`; Play Integrity API warm-up at startup | Xcode release signing + symbol stripping; Apple AppAttest (Phase M7.7) |
| M8 | Misconfiguration | `allowBackup=false`; `data_extraction_rules.xml` excludes DB + prefs; all components `exported=false` except launcher | ATS `NSAllowsArbitraryLoads=false`; no debug entitlements in release |
| M9 | Data storage | SQLCipher AES-256 (release); HMAC-Keystore DB passphrase; `Log.w/e/wtf` stripped in release | SQLCipher; passphrase stored as raw `NSData` in Keychain (binary-safe, no charset corruption) |
| M10 | Cryptography | AES-256-GCM via Android Keystore; HMAC-SHA256 passphrase derivation (key never leaves Keystore) | iOS Keychain `kSecAttrAccessibleWhenUnlockedThisDeviceOnly` correctly applied; Secure Enclave path planned (Phase M7.2) |

### Security hardening applied in this release

The following fixes and additions were made when preparing the app for production:

| Fix | File(s) | Detail |
|-----|---------|--------|
| `HttpLoggingInterceptor` silenced | [`NetworkModule.kt`](data/src/main/java/com/bitecoach/data/di/NetworkModule.kt), [`GroqModule.kt`](data/src/main/java/com/bitecoach/data/di/GroqModule.kt) | Level `NONE` in release — was `BASIC`, which logged token-bearing request URLs |
| `InputSanitizer` utility | [`core/common/InputSanitizer.kt`](core/common/src/main/java/com/bitecoach/core/common/InputSanitizer.kt) | HTML/XML tag stripping, null-byte removal, field length caps, HTTPS-only URL validator with RFC 1918 SSRF guard |
| Store URL SSRF guard | [`SettingsViewModel.kt`](app/src/main/java/com/bitecoach/app/ui/settings/SettingsViewModel.kt) | Rejects `localhost`, RFC 1918 ranges, `user@host` patterns before persisting |
| LLM prompt injection mitigation | [`NutritionCoachViewModel.kt`](app/src/main/java/com/bitecoach/app/ui/coach/NutritionCoachViewModel.kt) | Input capped at 2 000 chars; HTML stripped before reaching Groq |
| Token auto-refresh on 401 | [`AuthInterceptor.kt`](data/src/main/java/com/bitecoach/data/network/AuthInterceptor.kt) | Firebase `getIdToken(forceRefresh=true)` on HTTP 401; request retried once |
| Expired pin-set fixed | [`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml) | `cloudfunctions.net` expiration corrected from `2025-12-31` → `2027-12-31` |
| Play Integrity API | [`BiteCoachApplication.kt`](app/src/main/java/com/bitecoach/app/BiteCoachApplication.kt), [`IntegrityChecker.kt`](app/src/main/java/com/bitecoach/app/security/IntegrityChecker.kt) | `StandardIntegrityManager` pre-warmed at startup; project number via `BuildConfig` |
| ProGuard hardened | [`proguard-rules.pro`](app/proguard-rules.pro) | Added `Log.w/e/wtf` stripping; Play Integrity + `javax.crypto` keep rules |
| iOS Keychain key bug | [`SecureStorage.ios.kt`](shared/src/iosMain/kotlin/com/bitecoach/shared/platform/SecureStorage.ios.kt) | String `"accessible"` replaced with correct `kSecAttrAccessible` constant — was silently ignoring the access policy |
| iOS passphrase binary-safety | [`SecureStorage.ios.kt`](shared/src/iosMain/kotlin/com/bitecoach/shared/platform/SecureStorage.ios.kt) | Passphrase stored as raw `NSData`; removed `ByteArray → String → ByteArray` round-trip that corrupted bytes ≥ 128 |
| iOS Face ID description | [`Info.plist`](iosApp/iosApp/Info.plist) | Added `NSFaceIDUsageDescription` (App Store requirement) |
| iOS ATS domain pinning | [`Info.plist`](iosApp/iosApp/Info.plist) | `NSExceptionDomains` with `NSRequiresCertificateTransparency=true` for Groq, Cloud Functions, Firebase |
| Android release signing | [`app/build.gradle.kts`](app/build.gradle.kts) | `signingConfigs.release` reads keystore from gitignored `local.properties` |

### Security testing checklist

- [ ] MobSF static scan: `./gradlew :app:assembleRelease && mobsf-cli app-release.apk`
- [ ] OWASP ZAP dynamic scan against Cloud Functions API
- [ ] `./gradlew lint`
- [ ] LeakCanary — run debug build and exercise all flows
- [ ] Manual OWASP Mobile Top 10 checklist review
- [ ] Rotate certificate pins before each major release (see pin rotation procedure in `network_security_config.xml`)

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

---

## License

MIT © deghislain@gmail.com
