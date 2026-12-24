# Contributing

Thank you for considering a contribution to OpenCode AI Orchestrator.

## Before opening an issue

- Search existing issues to avoid duplicates.
- Include the app version, Android version, device/emulator details, and reproducible steps.
- Remove API keys, passwords, personal file paths, and other sensitive information from logs and screenshots.

## Development setup

1. Install JDK 17, Android Studio, Android SDK Platform 36.1, and Build Tools 36.0.0.
2. Clone the repository.
3. Open the project in Android Studio, or use the Gradle wrapper from the repository root.
4. Run the unit tests and debug build before submitting changes.

Windows PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

macOS/Linux:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Pull request expectations

- Keep changes focused and explain the user problem they solve.
- Add or update tests when behavior changes.
- Update the README or docs when setup, configuration, or behavior changes.
- Do not commit API keys, keystores, signing passwords, local.properties, or generated build output.
- Do not add dependencies without explaining why they are needed.
- Never weaken credential storage or silently fall back to insecure cryptography.

## Code style

Follow the existing Kotlin style and use descriptive names. Prefer small, testable functions and explicit error handling. Keep network work off the main thread.

By opening a pull request, you agree that your contribution is submitted under the repository's MIT License.
