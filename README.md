<div align="center">

# OpenCode AI Orchestrator

**An Android companion for working with OpenCode and hosted AI model providers.**

[![Android CI](https://github.com/samrat-smju/OpenCode-AI-Orchestrator/actions/workflows/android-ci.yml/badge.svg)](https://github.com/samrat-smju/OpenCode-AI-Orchestrator/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-purple.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)

</div>

---

## What it is

OpenCode AI Orchestrator is an Android application built with Kotlin and Jetpack Compose. It provides a mobile workspace for conversations, project context, model selection, provider API credentials, and an optional connection to an OpenCode server.

The app can use supported provider APIs directly or communicate with a configured OpenCode server. Model responses require an internet connection and a working provider credential or a configured OpenCode server. **This project does not run an AI model locally and is not an offline AI application.**

## Current capabilities

- Compose-based chat workspace with conversation history.
- Local project records, project notes, attached-file context, and task progress.
- Provider configuration for Google Gemini, Groq, Cerebras, OpenRouter, NVIDIA NIM, Hugging Face, and custom OpenAI-compatible endpoints.
- Provider connection checks and model discovery.
- Model selection, priority ordering, rate-limit cooldowns, and fallback handling.
- Optional OpenCode server health checks, project/model synchronization, and session messaging.
- Local persistence with Room and DataStore.
- API-key and server-password encryption using Android Keystore AES-GCM.

Provider capabilities and pricing can change. The app only labels a model as free when the provider response explicitly reports zero input pricing or an explicit `:free` model identifier; actual access still depends on the provider account and its current terms.

## Requirements

- Android Studio with support for Android Gradle Plugin 9.1.1.
- JDK 17 for Gradle.
- Android SDK Platform 36.1 and Android Build Tools 36.0.0.
- Android device or emulator running Android 7.0 (API 24) or newer.

The repository includes Gradle wrapper scripts for Windows and macOS/Linux.

## Build on Windows

Open PowerShell in the repository root:

```powershell
java -version
.\gradlew.bat --version
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

The debug APK is created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Build on macOS or Linux

```bash
java -version
chmod +x ./gradlew
./gradlew --version
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Run the app

1. Build and install the debug APK, or open the project in Android Studio and run the `app` configuration.
2. Open **API & Server Settings** in the app.
3. Add an API key for a provider you have permission to use, then test the connection and discover available models.
4. Select an available model.
5. Create a project and start a conversation.
6. Optionally configure an OpenCode server if you want to sync OpenCode projects, providers, and sessions.

Provider API keys are entered in the application. **Do not place real keys in source files, `.env.example`, GitHub commits, screenshots, or issue reports.** No build-time API key is required.

### OpenCode server address

The app starts with `http://127.0.0.1:4096` as a local development default. On an Android emulator, the host computer is commonly reachable at `http://10.0.2.2:4096`. On a physical device, use the server's reachable LAN address or a properly configured HTTPS endpoint.

Debug builds permit cleartext traffic to support local OpenCode development servers. Release builds do not enable cleartext traffic by default. Use HTTPS for any server reachable outside a trusted development environment, and never send credentials over public plain HTTP.

## Architecture

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the app layers and data flow.

- **UI:** Jetpack Compose screens and reusable components.
- **State:** ViewModel and Kotlin coroutines/Flow.
- **Domain:** project-context assembly and model orchestration.
- **Data:** Room, DataStore, and OkHttp-based provider/server clients.
- **Credential protection:** Android Keystore AES-GCM.

## Tests and continuous integration

Run local unit tests with:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

GitHub Actions runs unit tests and assembles the debug APK for pushes and pull requests targeting `main`.

Live provider requests are not part of CI because they require real API credentials. Verify provider connections on your own device with your own keys.

## Project status and limitations

This repository is an actively developed Android project. The build and unit tests provide a reproducible baseline, but a successful CI build does not by itself verify every provider, OpenCode server version, device, or release-signing configuration.

- Internet access is required for AI responses.
- No local model inference or offline generation is included.
- External provider accounts, quotas, model availability, and charges are controlled by each provider.
- Release APK signing requires your own keystore and signing values; never commit a keystore or its passwords.

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request. Please report security vulnerabilities privately as described in [SECURITY.md](SECURITY.md).

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for the complete terms.
