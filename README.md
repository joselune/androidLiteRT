# Local Agents - Android

On-device AI chat app built with [Google AI Edge LiteRT-LM](https://ai.google.dev/edge/litert-lm/android) and Jetpack Compose. Runs a Gemma model locally on the device with no cloud dependency.

## Features

- Model download from HuggingFace with progress indicator
- GPU/CPU backend selection with automatic fallback
- Streaming token-by-token responses
- Lifecycle-aware engine management (offloads model when app is backgrounded)
- New chat / conversation reset

## Setup

1. Clone the repo
2. Create a `secrets.properties` file in the project root:

```properties
HF_BEARER_TOKEN=your_huggingface_token_here
```

3. Open in Android Studio and sync Gradle
4. Run on a device or emulator (minSdk 32)

## Architecture

```
SetupPage          → Downloads the model to internal storage
MainActivity       → Chat UI with Compose
├── ChatViewModel  → Manages conversation state and message flow
├── AIEngine       → Wraps LiteRT-LM Engine with backend fallback
└── ModelManager   → Handles model file download and storage
```

## Tech Stack

- Kotlin + Jetpack Compose + Material 3
- Google AI Edge LiteRT-LM
- Gemma 4 E2B IT (.litertlm format)
