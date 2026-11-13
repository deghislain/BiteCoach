# Contributing to BiteCoach

Thank you for your interest in contributing! Please read these guidelines before opening issues or pull requests.

---

## Getting started

1. **Fork** the repository and clone your fork:
   ```bash
   git clone https://github.com/<your-handle>/BiteCoach.git
   cd BiteCoach
   ```

2. **Set up Firebase** — place your `google-services.json` in `app/` (see [README](README.md#setup)).

3. **Build** to verify your environment:
   ```bash
   ./gradlew :app:assembleDebug
   ```

---

## Branching strategy

| Branch | Purpose |
|--------|---------|
| `main` | Stable, always deployable |
| `develop` | Integration branch — all PRs target this |
| `feature/<name>` | New features |
| `fix/<name>` | Bug fixes |
| `chore/<name>` | Build, CI, dependency updates |

Always branch from `develop` and open PRs back into `develop`.

---

## Pull request checklist

Before submitting a PR, make sure:

- [ ] `./gradlew test` passes with no new failures
- [ ] `./gradlew lint` passes with no new warnings
- [ ] New code is covered by unit tests (at minimum `domain/` use cases)
- [ ] No sensitive data (keys, credentials, PII) is committed
- [ ] Commit messages follow the format below

---

## Commit message format

```
<type>(<scope>): <short summary>

[optional body]

[optional footer — references issues: Closes #42]
```

**Types:** `feat`, `fix`, `chore`, `refactor`, `test`, `docs`, `ci`

**Examples:**
```
feat(ocr): add kJ → kcal conversion in NutritionParser
fix(auth): handle FirebaseNetworkException on login
chore(deps): update Room to 2.7.0
```

---

## Code style

- Follow the [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).
- Max line length: **120 characters**.
- Use `data class` for state holders; prefer immutability (`val` over `var`).
- All `ViewModel` state must flow through `StateFlow` — no `LiveData`.
- Never suppress lint/security warnings without a comment explaining why.

---

## Security guidelines

- **Never commit** `google-services.json`, `*.jks`, or any API keys.
- Input sanitisation is mandatory for all user-facing text fields.
- If you find a security vulnerability, please email **deghislain@gmail.com** privately instead of opening a public issue.

---

## Running tests

```bash
# Unit tests (all modules)
./gradlew test

# Android instrumentation tests (requires emulator or device)
./gradlew connectedAndroidTest

# Lint
./gradlew lint
```
