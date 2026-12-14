# Voice Dictation for Android

System-wide voice dictation with on-device speech recognition. Audio stays on the
phone. Optional AI polishing can process transcript text locally or send it to a
user-configured HTTPS/loopback endpoint.

## Recognition

- **Nemotron 3.5 ASR:** multilingual streaming recognition.
- **Fluid Speech Pro:** offline CPU recognition, with experimental Snapdragon 8 Elite
  (SM8750) NPU variants.
- **ML Kit GenAI Speech Recognition Advanced:** optional device-dependent recognition.

Model availability, accuracy and performance vary by device. NPU model files being
installed does not prove that the NPU can run them. The
[SM8750 model conversion guide](docs/development/fluid-qnn/README.md) documents how
to export and compile Fluid Speech Pro context binaries.

## Features

- Floating dictation button with focused-editor insertion, clipboard fallback,
  optional live previews and local capture controls. Swipe up to choose a microphone,
  or inward while idle to open Settings; microphone locking and automatic routing are
  configured in Settings.
- Transcript history with saved audio, playback and in-place reprocessing.
- Optional transcript cleanup, literal replacements, spelling hints and number
  formatting.
- Optional AI polishing through Android ML Kit GenAI or an OpenAI-compatible endpoint.
  Temperature is configurable; remote polishing sends text, never audio. For floating
  dictation, on-device polishing opens a visible processing screen, then returns to
  the original app; if its editor cannot be revalidated, the text is copied instead.
  Failed or rejected polishing keeps the original transcript and displays a warning.
- Protected Messenger IPC for authenticated integrations; see the
  [protocol specification](docs/external-dictation.md). Completed PCM files are
  capped at five minutes in this provider source; older installed providers retain
  their two-minute cap.

## Install

Download the APK from [GitHub Releases](https://github.com/lnovelli/voice-dictation-android/releases/latest).
Grant microphone, accessibility-service and display-over-other-apps permissions
for floating dictation. Download a speech model from Settings before using it.

Settings exports are unencrypted and may contain private vocabulary, endpoints and
prompts. Android backup may include preferences and transcript history; saved audio
and downloaded models are excluded.

## Build from source

Requirements: JDK 17, Android SDK (API 34 or later build tools), and an ARM64 Android
target. Build the debug APK with:

```sh
./gradlew :app:assembleDebug --console=plain
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Development docs

- [Architecture and IPC](docs/development/architecture-ipc.md)
- [Audio pipeline](docs/development/audio-pipeline.md)
- [Overlay and privacy](docs/development/overlay-privacy.md)
- [Models and ASR validation](docs/development/models-asr-validation.md)
- [Text and History](docs/development/text-history.md)
- [Build and release](docs/development/build-release.md)
- [NPU model conversion](docs/development/fluid-qnn/README.md)

## License

The application is MIT-licensed. Models, Android services and native runtimes may
have separate licenses; review their notices before redistribution.
