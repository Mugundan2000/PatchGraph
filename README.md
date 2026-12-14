# PatchGraph

**Offline-first Android AR & On-Device AI inspector for server-room patch panels—zero network permissions.**

## Problem & Solution

- **Problem:** Server rooms, basement wiring closets, and air-gapped data centers frequently have zero cellular/Wi-Fi signal, strict no-cloud security policies, and peeling or missing port labels. Technicians waste time tracing cables manually or walking out to look up spreadsheets.
- **Solution:** **PatchGraph** turns an Android phone into a self-contained field assistant. It anchors port maps directly onto physical patch panels using local OpenCV ORB homography tracking, reads port numbers offline with bundled ML Kit OCR, logs voice updates via offline `SpeechRecognizer` + LiteRT-LM, and indexes everything in local Room + SQLite FTS4.

## Offline & Privacy Guarantee

- **Zero Network Access:** `android.permission.INTERNET` is explicitly stripped from the merged manifest using `tools:node="remove"` in [app/src/main/AndroidManifest.xml](app/src/main/AndroidManifest.xml), preventing transitive dependencies from re-introducing network access.
- **100% On-Device Execution:**
  - **Computer Vision:** OpenCV native `libopencv_java4.so` packaged in the APK (no ARCore, no cloud vision).
  - **OCR:** Google ML Kit Text Recognition v2 bundled Latin model (`assets/mlkit-google-ocr-models/`).
  - **SLM:** Google AI Edge LiteRT-LM (`liblitertlm_jni.so`) loads `.litertlm` weights from `context.filesDir` (`NPU -> GPU -> CPU` fallback) with deterministic `GraphJsonParser` regex fallback when no model is sideloaded.
  - **Storage & Export:** Room + SQLite FTS4 (`patchgraph.db`), binary `.orb` feature files, JPEG reference frames in `filesDir`, and offline JSON/ZIP sharing via Android `FileProvider`.

## Architecture & Data Flow

```mermaid
flowchart LR
    subgraph Onboard["1. Onboarding (OnboardScreen)"]
        C1["CameraX ImageCapture"] --> R1["Rotate & Downscale (<=1024px)"]
        R1 --> OCR["ML Kit Bundled Latin OCR"]
        R1 --> ORB1["OpenCV ORB -> .orb Binary"]
        OCR --> QG["Quick-Grid Port Editor"]
        QG --> DB1["Room + FTS4 + ImageFileStore"]
        ORB1 --> DB1
    end

    subgraph AR["2. Live AR Lookup (WorkspaceScreen)"]
        C2["CameraX Y-Plane ImageAnalysis"] --> ORB2["ORB + BFMatcher + Lowe 0.75 + RANSAC"]
        ORB2 --> EMA["Homography EMA Smoother (alpha=0.35)"]
        EMA --> OV["FIT_CENTER Compose Canvas Overlay"]
    end

    subgraph Voice["3. Voice-to-Graph (LookupScreen)"]
        MIC["Offline SpeechRecognizer (EXTRA_PREFER_OFFLINE)"] --> SLM["PatchSlmEngine (LiteRT-LM: NPU->GPU->CPU)"]
        SLM --> PARSE["GraphJsonParser (JSON + Regex Fallback)"]
        PARSE --> DB2["Room Connection & Maintenance Logs + FTS4"]
    end
```

## Core Features & Screens

| Screen / Component | File | Responsibilities |
| :--- | :--- | :--- |
| **HomeScreen** | [HomeScreen.kt](app/src/main/java/com/patchgraph/ui/home/HomeScreen.kt) | Lists registered racks, runs debounced FTS4 + `LIKE` fallback search across ports/destinations/cable tags/notes, filters by `MAINTENANCE_PENDING`, `FAULTY`, or `OPEN_NOTES`, toggles the Telemetry HUD, and exports JSON or ZIP bundles via `FileProvider`. |
| **OnboardScreen** | [OnboardScreen.kt](app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt) | Captures a reference panel photo via CameraX, rotates by `rotationDegrees` and downscales to max `1024px`, extracts OpenCV ORB descriptors to `.orb`, runs offline ML Kit OCR (`1..96`), and provides an interactive Quick-Grid & tap-to-rename port editor. |
| **WorkspaceScreen** | [WorkspaceScreen.kt](app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt) | Toggles live CameraX `ImageAnalysis` (`STRATEGY_KEEP_ONLY_LATEST`) Y-plane ORB + RANSAC alignment with EMA smoothing (`alpha = 0.35`) over a `FIT_CENTER` preview and matching `PortOverlayCanvas`, falling back to the saved reference photo or rack blueprint when AR Lock is off, plus a full Port Matrix grid. |
| **LookupScreen** | [LookupScreen.kt](app/src/main/java/com/patchgraph/ui/lookup/LookupScreen.kt) | Inspects and edits a port's destination, cable tag, status (`ACTIVE`, `MAINTENANCE_PENDING`, `FAULTY`, `UNMAPPED`), and maintenance logs; includes offline `SpeechRecognizer` dictation and `PatchSlmEngine` / `GraphJsonParser` command parsing. |
| **TelemetryHudCard** | [TelemetryHud.kt](app/src/main/java/com/patchgraph/ui/components/TelemetryHud.kt) | Toggleable Judge Telemetry HUD displaying live CV mode, lock state, EMA alpha, ORB keypoints, inliers/good matches, CV frame latency (ms), active SLM backend (`NPU`/`GPU`/`CPU`/`UNAVAILABLE`), SLM inference latency (ms), and panel count. |

## Tech Stack

| Layer | Library / Technology | Version |
| :--- | :--- | :--- |
| **Language & Build** | Kotlin / AGP / KSP | `2.2.10` / `8.13.2` / `2.3.2` |
| **UI** | Jetpack Compose BOM (Material 3, Dark Field Theme) | `2024.11.00` |
| **Navigation** | AndroidX Navigation Compose | `2.8.4` |
| **Camera** | Jetpack CameraX (`core`, `camera2`, `lifecycle`, `view`) | `1.6.2` |
| **Computer Vision** | OpenCV Android SDK (`org.opencv:opencv`) | `4.10.0` |
| **On-Device OCR** | ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`) | `16.0.1` |
| **On-Device SLM** | Google AI Edge LiteRT-LM (`litertlm-android`) | `0.9.0-alpha02` |
| **Database & Search** | AndroidX Room + SQLite FTS4 | `2.7.1` |
| **Serialization & Async** | `kotlinx-serialization-json` / `kotlinx-coroutines-android` | `1.7.3` / `1.9.0` |
| **Offline Sharing** | AndroidX `FileProvider` (`cacheDir/exports/`) | Core KTX `1.15.0` |

## Project Structure

```text
app/src/main/java/com/patchgraph/
├── AppContainer.kt                  # Manual DI container & telemetry state flows
├── MainActivity.kt                  # Compose NavHost (home, onboard, workspace, lookup)
├── PatchGraphApplication.kt         # Seeds demo rack & pre-initializes SLM off Main
├── ai/
│   ├── GraphJsonParser.kt           # Lenient JSON + deterministic regex command parser
│   ├── OfflineVoiceCapture.kt       # SpeechRecognizer (EXTRA_PREFER_OFFLINE) wrapper
│   ├── PatchSlmEngine.kt            # LiteRT-LM singleton Engine (NPU -> GPU -> CPU)
│   └── SlmModelStore.kt             # Discovers .litertlm bundles in filesDir/models/
├── data/
│   ├── db/                          # Room entities, DAOs, FTS4 table, DebugDatabaseSeeder
│   ├── export/PanelExportManager.kt # JSON & ZIP bundle builder + FileProvider intents
│   ├── repo/                        # PanelRepository & SearchRepository (FTS4 + LIKE)
│   └── storage/                     # ImageFileStore (.jpg) & OrbFeatureStore (.orb)
├── ui/
│   ├── components/TelemetryHud.kt   # Toggleable offline diagnostics HUD
│   ├── home/HomeScreen.kt           # Rack list, FTS4 search, filters, export menu
│   ├── onboard/OnboardScreen.kt     # CameraX capture, OCR, ORB extraction, Quick-Grid
│   ├── workspace/WorkspaceScreen.kt # Live Y-plane AR overlay + fallback + port matrix
│   ├── lookup/LookupScreen.kt       # Voice/SLM command parsing & maintenance log editor
│   └── theme/                       # High-contrast dark-mode Material 3 theme
└── vision/
    ├── HomographyEmaSmoother.kt     # 3x3 homography EMA smoother (alpha = 0.35)
    ├── OpenCvInitializer.kt         # OpenCVLoader.initLocal() guard
    ├── OrbHomographyTracker.kt      # Y-plane ORB + BFMatcher + RANSAC projection
    ├── PortGridGenerator.kt         # Normalized Quick-Grid port box generator
    └── PortLabelOcrEngine.kt        # Bundled ML Kit Latin OCR for port labels (1..96)
```

## Build, Test & Device Setup

### Prerequisites
- **Android SDK:** Platform API `36.1` (`compileSdk 36.1`, `minSdk 26`, `targetSdk 35`)
- **JDK:** JDK 21 (e.g., Android Studio bundled JBR)

### Build & Unit Test Commands

**macOS / Linux:**
```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

**Windows (PowerShell):**
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

### Unit Test Suite (18 Tests)
- `GraphJsonParserTest` (7): Strict/fenced JSON parsing, alias normalization, regex fallback for natural-language voice transcripts, status inference, empty input handling.
- `HomographyEmaSmootherTest` (4): First-frame passthrough, `alpha = 0.35` smoothing, state reset, invalid alpha rejection.
- `SearchRepositoryTest` (3): FTS4 prefix query formatting, blank query behavior, `MaintenanceFilter` filtering.
- `PortGridGeneratorTest` (2): 2×12 normalized grid generation (`01`–`24`) and custom start port numbering.
- `PortLabelOcrEngineTest` (2): Port label normalization (`1`, `Port04`, `P12`, `24`) and invalid token rejection.

### Optional `.litertlm` Model Sideloading
PatchGraph works offline out-of-the-box using `GraphJsonParser` regex fallback. To enable LiteRT-LM inference (`Backend.NPU` → `Backend.GPU` → `Backend.CPU`), push a `.litertlm` bundle into `files/models/` via `adb`—see [docs/DEVICE_SETUP.md](docs/DEVICE_SETUP.md) for full `adb` and offline speech-pack instructions.

## Offline Demo & Evaluation Checklist

- [ ] **Zero-Network Verification:** Enable Airplane Mode on the test device (and verify `INTERNET` is absent from `app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`).
- [ ] **Label-Free Onboarding & AR Alignment:** Capture a patch panel in `OnboardScreen`, adjust Quick-Grid / port labels, then open `WorkspaceScreen` and enable **AR LOCK** to verify `Y_PLANE_HOMOGRAPHY` lock and `FIT_CENTER` overlay alignment.
- [ ] **Voice-to-Graph Logging:** Open any port in `LookupScreen`, dictate or enter a note (e.g., `"Port 12 goes to Projector tag AV-12 note loose cord"`), parse into fields, and save offline.
- [ ] **FTS4 Search & Export:** Search `"Projector"` or `"loose"` from `HomeScreen`, test `MAINT PENDING` / `FAULTY` / `OPEN NOTES` filters, and export a JSON/ZIP bundle via `FileProvider`.
- [ ] **Telemetry HUD & Validation Targets:** Toggle **HUD** in the top bar to inspect live CV latency, inliers, and active SLM backend. *Validation targets (to be benchmarked during field evaluation, not yet measured): ≥50% faster port lookup vs. manual tracing and stable AR lock at interactive frame rates.*
