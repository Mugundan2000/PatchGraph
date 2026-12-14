# PatchGraph Workspace Rules

- **Package root**: `com.patchgraph` under `app/src/main/java/com/patchgraph/`.
- **UI**: Kotlin + Jetpack Compose (Material 3), strictly high-contrast dark-mode field theme for dim server rooms.
- **Camera**: Jetpack CameraX `1.6.2` (`Preview`, `ImageCapture`, `ImageAnalysis` with `STRATEGY_KEEP_ONLY_LATEST`).
- **CV**: OpenCV Android SDK (`org.opencv:opencv:4.10.0` or `4.12.0`). Never use ARCore.
- **OCR**: Google ML Kit Text Recognition v2 bundled Latin model (100% offline, no Play Services download dependency).
- **SLM**: Google AI Edge LiteRT-LM Kotlin API running `.litertlm` models from `context.filesDir` with `context.cacheDir` passed to `EngineConfig` and NPU -> GPU -> CPU fallback.
- **Database**: Android Room (SQLite) + FTS4/FTS5. Zero network permissions (`INTERNET` must not be declared in `AndroidManifest.xml`).
- **Concurrency & DI**: Kotlin Coroutines + Flow + manual `AppContainer`. Keep all CV, OCR, DB, and SLM work off `Dispatchers.Main`.
- **Autonomy**: Create/edit files directly, run `./gradlew assembleDebug` (and unit tests when added) after each phase, and fix any compiler or dependency errors before finishing. Never leave `TODO` stubs in core logic.
