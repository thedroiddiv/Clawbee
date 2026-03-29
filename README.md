# Clawbee

A Kotlin Multiplatform app for chatting with Claude about your GitHub repositories. Browse file trees, attach files as context, and ask questions about your codebase - on Android, iOS, or Desktop.

## Features

- **GitHub integration** - Add public or private repos by URL, browse branches, and view file contents
- **Claude-powered chat** - Ask questions about your codebase with full file context
- **File attachments** - Attach files to messages via the composer or `@mention` syntax
- **Tappable file references** - File paths in Claude's responses are clickable and navigate to the file
- **Sync & safety** - Detects force-pushes before syncing, warns before overwriting local state
- **Offline support** - Browse cached file trees and chat history without a network connection
- **Auto-refresh** - Configurable polling interval keeps repos up to date in the background
- **Adaptive layout** - Two-pane file browser + chat on desktop, single-pane on mobile

## Architecture

The project is split into two KMP modules:

- **`shared/`** - Business logic: GitHub and Claude API clients, SQLDelight database, repositories, use cases, and domain models. No UI code.
- **`composeApp/`** - Compose Multiplatform UI: screens, ViewModels, and components shared across all platforms.

Platform-specific code (network engines, database drivers, secure storage, network monitoring) uses Kotlin's `expect`/`actual` pattern.

**Key libraries:** Ktor · SQLDelight · Koin · Compose Multiplatform · Navigation3 · kotlinx.serialization

**Database tables:** `Repo`, `Branch`, `RepoFile`, `ChatSession`, `ChatMessage`, `MessageAttachment`, `ETagCache`

## Setup

### Prerequisites

- Android Studio Hedgehog or later (with Kotlin Multiplatform plugin)
- Xcode 15+ (iOS only)
- JDK 17+
- A [Claude API key](https://console.anthropic.com/) - entered in the app on first launch
- A GitHub Personal Access Token (optional, required for private repos)

### Android

```shell
./gradlew :composeApp:assembleDebug
```

Install the APK from `composeApp/build/outputs/apk/debug/`, or use the **composeApp** run configuration in Android Studio.

### Desktop (JVM)

```shell
./gradlew :composeApp:run
```

### iOS

Open `iosApp/iosApp.xcodeproj` in Xcode and run on a simulator or device. The shared Kotlin framework is built automatically as a Gradle task during the Xcode build.

### Web (experimental)

```shell
# Wasm (modern browsers)
./gradlew :composeApp:wasmJsBrowserDevelopmentRun

# JS (broader compatibility)
./gradlew :composeApp:jsBrowserDevelopmentRun
```
