# CLAUDE.md - GeminiApp Project Guidelines

## Build & Development
- Build Project: `./gradlew assembleDebug`
- Run Tests: `./gradlew test` (Unit), `./gradlew connectedAndroidTest` (Instrumented)
- Clean Build: `./gradlew clean`
- Lint Check: `./gradlew lint`

## Coding Guidelines
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM
- **Dependency Management**: Gradle Version Catalog (`libs.versions.toml`)
- **Naming**: Follow standard Kotlin/Android naming conventions.
- **Style**: Prefer concise, functional-style Kotlin where appropriate.

## Project Structure
- `/app`: Application entry point, navigation and dependency wiring.
- `/feature/*`: One module per feature (`ondevice`, `cloud`, `appfunctions`). Features must not depend on each other or on `:app`.
- `/core/data`: Repositories and `AiException`. AI SDKs are used only here.
- `/core/ui`: Theme and strings shared by features.
- `/core/testing`: Shared test helpers and test libraries.
- `/build-logic`: Convention plugins (`geminiapp.android.*`) with shared Gradle settings.
- `/gradle`: Gradle wrapper and version catalog.
