# Architecture

OpenCode AI Orchestrator is an Android application. Its current implementation is organized into presentation, domain, data, and security responsibilities.

## High-level flow

```text
Jetpack Compose screens
        |
        v
OpenCodeViewModel
        |
        v
OpenCodeRepository
   |          |
   v          v
Domain      Data sources
logic       - Room database
            - DataStore preferences
            - OpenCode HTTP client
            - Provider API client
        |
        v
Android Keystore
(protects stored credentials)
```

## Main packages

| Package | Responsibility |
| --- | --- |
| `com.example.ui` | ViewModel, screen state, and UI navigation |
| `com.example.ui.screens` | Chat, model management, API settings, and project context screens |
| `com.example.ui.components` | Reusable Compose components |
| `com.example.domain` | Prompt/context assembly and model fallback orchestration |
| `com.example.data` | Repository coordinating local and remote data |
| `com.example.data.local` | Room entities, DAOs, database, and DataStore preferences |
| `com.example.data.remote` | OpenCode server and hosted provider HTTP clients |
| `com.example.security` | Android Keystore-backed credential encryption |

## Data and network boundaries

- Projects, conversations, messages, model metadata, and encrypted provider-key records are stored locally.
- Provider completions are sent to the configured provider endpoint.
- Optional OpenCode server operations are sent to the URL configured by the user.
- Project files are selected through Android's Storage Access Framework; the app does not need broad storage access.
- API keys and OpenCode passwords are encrypted with an AES-GCM key managed by Android Keystore.

## Important runtime requirements

AI generation is not performed locally. A model response requires internet connectivity and either a configured direct provider API key or a working OpenCode server with provider credentials configured.

Do not log or commit credentials. Debug builds allow cleartext traffic for local development-server compatibility. Release builds do not enable cleartext traffic by default; use HTTPS for remote server connections.
