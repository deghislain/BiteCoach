# iosApp

This directory contains the Xcode project shell for BiteCoach iOS.

## Prerequisites

- macOS 14+ with Xcode 16+
- The root Gradle build must be run at least once to generate the
  `shared.xcframework` and `composeApp.xcframework` Kotlin/Native outputs.

## Setup (one-time)

1. From the repo root, run the Gradle task that assembles the iOS frameworks:
   ```bash
   ./gradlew :shared:assembleXCFramework :composeApp:assembleXCFramework
   ```
   This outputs frameworks to:
   - `shared/build/XCFrameworks/release/shared.xcframework`
   - `composeApp/build/XCFrameworks/release/composeApp.xcframework`

2. **Create the Xcode project** (not checked in; generated once):
   - Open Xcode → New Project → iOS App
   - Set Bundle ID to `com.bitecoach.app`
   - Save into `iosApp/`
   - Add both `.xcframework` outputs under *Frameworks, Libraries, and Embedded Content*

   > Alternatively, use KMM Plugin for Xcode or the KMP Wizard to auto-generate
   > the project with the correct framework linkage.

3. Open `iosApp/iosApp.xcodeproj` and run on a Simulator or device.

## File structure

```
iosApp/
├── iosApp/
│   ├── iOSApp.swift       ← @main SwiftUI entry point
│   ├── ContentView.swift  ← UIViewControllerRepresentable bridge to Compose
│   └── Info.plist         ← All required permissions and background mode keys
└── README.md
```

## Development workflow

- Kotlin/shared code changes: rebuild with `./gradlew :shared:assembleXCFramework`
- Compose UI changes: rebuild with `./gradlew :composeApp:assembleXCFramework`
- Pure Swift changes: rebuild directly in Xcode (no Gradle step needed)

For faster iteration, consider using the
[Kotlin Multiplatform plugin for Xcode](https://plugins.jetbrains.com/plugin/14936-kotlin-multiplatform-mobile)
which can trigger Gradle builds automatically before each Xcode build.
