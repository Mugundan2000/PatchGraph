# PatchGraph

**PatchGraph** is an offline-first Android field assistant for server-room and network-rack technicians. It turns a smartphone camera into an augmented patch-panel inspector backed by local computer vision, on-device OCR, on-device SLM command parsing, and full-text SQLite indexing—with **zero network permissions** (`INTERNET` is explicitly removed in `AndroidManifest.xml`).

## Core Capabilities

- **Onboard & Quick-Grid Editor (`OnboardScreen`)**: Captures a reference patch-panel photo via CameraX `1.6.2`, extracts OpenCV ORB descriptors into binary `.orb` storage, detects numbered port labels offline with ML Kit Text Recognition v2 (bundled Latin model), and provides an interactive Quick-Grid port layout & label editor.
- **Live Y-Plane AR Alignment & Fallback (`WorkspaceScreen`)**: Processes CameraX `ImageAnalysis` (`STRATEGY_KEEP_ONLY_LATEST`) Y-plane grayscale frames with OpenCV ORB + BFMatcher + RANSAC homography smoothed by an Exponential Moving Average (`alpha = 0.35`), falling back seamlessly to the saved reference photo or rack schematic.
- **Offline Voice + SLM Port Logging (`LookupScreen`)**: Captures field notes via offline `SpeechRecognizer` (`EXTRA_PREFER_OFFLINE`) and parses port updates using Google AI Edge LiteRT-LM (`.litertlm` from `filesDir`, `NPU -> GPU -> CPU` fallback) with deterministic `GraphJsonParser` regex fallback.
- **FTS4 Search, Maintenance Filters & Export (`HomeScreen`)**: Searches across port labels, destinations, cable tags, status, and maintenance logs in Room + SQLite FTS4, filters pending/faulty ports, and exports rack bundles as JSON or ZIP via Android `FileProvider`.
- **Judge Telemetry HUD & High-Contrast Field UI**: Strictly dark-mode Material 3 interface tailored for dim server rooms with a toggleable real-time Telemetry HUD.

## Build & Documentation

- Setup & sideloading guide: [docs/DEVICE_SETUP.md](docs/DEVICE_SETUP.md)
- Build & unit tests:
  ```powershell
  .\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
  ```
