# 🥦 BiteCoach

![CI](https://github.com/deghislain/BiteCoach/actions/workflows/ci.yml/badge.svg)
![License](https://img.shields.io/badge/license-MIT-green)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-purple?logo=kotlin)
![Android](https://img.shields.io/badge/Android-API%2026%2B-brightgreen?logo=android)

> An agentic Android app that helps users improve their diet and save money on groceries.

---

## Features

- 🔐 **Secure authentication** — Firebase Auth (email + password), credentials stored in Android Keystore
- 👤 **User profile** — name, age, weight, known illnesses, family members, diet goal
- 🛒 **Grocery lists** — create named lists, add products with autocomplete from your personal catalog
- 📸 **Nutrition label capture** — take a photo of any product's label; ML Kit extracts calories, fat, sugar, protein on-device
- 🤖 **Smart recommendations** — diet suggestions and cheapest-store recommendations generated automatically on each new list
- 💰 **Weekly price scraping** — background job finds deals at your favourite stores via Firebase Cloud Functions
- 🔒 **OWASP Mobile Top 10** compliant security posture

---

## Modules

| Module | Description |
|--------|-------------|
| `:app` | Android application, navigation, DI wiring, UI screens |
| `:domain` | Pure Kotlin models, repository interfaces, use cases |
| `:data` | Room DB, Firebase, Retrofit, ML Kit OCR, WorkManager |
| `:core:ui` | Compose theme, shared UI components |
| `:core:common` | `Result<T>` wrapper and other pure utilities |

---

## Setup

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android SDK with API 35

### 1. Clone the repository

```bash
git clone https://github.com/deghislain/BiteCoach.git
cd BiteCoach
```

### 2. Firebase

1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com).
2. Enable **Email/Password** authentication.
3. Download `google-services.json` and place it in `app/`.
4. Deploy the Cloud Function in `functions/` (see `functions/README.md`).

### 3. Certificate Pinning

After your first deployment, replace the placeholder SHA-256 pin in
[`NetworkModule.kt`](app/src/main/java/com/bitecoach/app/di/NetworkModule.kt):

```kotlin
.add(CLOUD_FUNCTION_HOST, "sha256/<your-real-pin>")
```

Obtain the pin:
```bash
openssl s_client -connect us-central1-<project>.cloudfunctions.net:443 2>/dev/null \
  | openssl x509 -pubkey -noout \
  | openssl pkey -pubin -outform der \
  | openssl dgst -sha256 -binary \
  | base64
```

### 4. Build

```bash
# Debug
./gradlew :app:assembleDebug

# Release (needs keystore configured in app/build.gradle.kts)
./gradlew :app:assembleRelease

# Run unit tests
./gradlew test

# Android Lint
./gradlew lint
```

---

## Architecture

```
UI (Compose) → ViewModel → Use Case → Repository ← Room / Firebase / Retrofit
```

Clean Architecture with MVVM. Each layer only depends inward — `domain` has zero Android dependencies.

See [`docs/BiteCoach_Architecture_Plan.md`](docs/BiteCoach_Architecture_Plan.md) for the full architecture diagram and implementation plan.

---

## CI / CD

| Trigger | Workflow | What it does |
|---------|----------|-------------|
| Push / PR to `main` or `develop` | `ci.yml` | Unit tests, Lint, debug APK |
| Push tag `v*.*.*` | `release.yml` | Release APK, GitHub Release |

### GitHub Secrets required for release

| Secret | Description |
|--------|-------------|
| `GOOGLE_SERVICES_JSON` | Full contents of `google-services.json` |
| `KEYSTORE_BASE64` | Base64-encoded release keystore (`.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias inside the keystore |
| `KEY_PASSWORD` | Key password |

---

## Security

- All network traffic over TLS 1.2+ (`network_security_config.xml`)
- OkHttp certificate pinning for Cloud Functions endpoint
- Room database encrypted with SQLCipher (AES-256)
- Credentials in Android Keystore + EncryptedSharedPreferences
- `allowBackup=false`, `debuggable=false`, R8 full-mode minification in release
- OWASP Mobile Top 10 mitigations — see architecture plan

### Security testing checklist

- [ ] MobSF static scan: `./gradlew :app:assembleRelease && mobsf-cli app-release.apk`
- [ ] OWASP ZAP against Cloud Functions API
- [ ] `./gradlew lint`
- [ ] LeakCanary — run debug build and exercise all flows
- [ ] Manual OWASP Mobile Top 10 checklist review

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

---

## License

MIT © deghislain@gmail.com
