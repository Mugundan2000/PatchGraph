# PatchGraph Device Setup Guide

## 1. Requirements
- **Android Studio**: Ladybug / Narwhal or newer with JDK 21 (bundled JBR)
- **Android SDK**: Platform API 36.1 (`compileSdk 36.1`), `minSdk 26`, `targetSdk 35`
- **Physical Device** (recommended for CameraX, OpenCV ORB tracking, and LiteRT-LM NPU/GPU): Android 8.0+ (API 26+) with rear camera and microphone.

## 2. Offline Verification
PatchGraph declares `CAMERA` and `RECORD_AUDIO` in `AndroidManifest.xml` and removes `INTERNET` via `tools:node="remove"`.
Verify the merged manifest after building:
```powershell
Select-String -Path "app\build\intermediates\merged_manifests\debug\processDebugManifest\AndroidManifest.xml" -Pattern "INTERNET"
```
No `android.permission.INTERNET` entry should appear.

## 3. Sideloading a `.litertlm` Model (Optional)
PatchGraph runs fully offline even without a model file (via `GraphJsonParser` deterministic regex fallback). To enable on-device LiteRT-LM inference (`Backend.NPU` -> `Backend.GPU` -> `Backend.CPU`):

1. Obtain a `.litertlm` model (e.g. Gemma / Qwen `.litertlm` bundle).
2. Push it into the app's private `files/models/` directory via `adb`:
   ```powershell
   adb push path\to\model.litertlm /data/local/tmp/model.litertlm
   adb shell run-as com.patchgraph mkdir -p files/models
   adb shell run-as com.patchgraph cp /data/local/tmp/model.litertlm files/models/model.litertlm
   adb shell rm /data/local/tmp/model.litertlm
   ```
3. Launch PatchGraph and enable the **HUD** toggle in the top bar to confirm the active backend (`NPU`, `GPU`, or `CPU`).

## 4. Offline Speech Recognition
On Android 12+ (API 31+), install an offline language pack under **Settings -> System -> Languages -> On-device recognition** (or Google Speech Services offline pack) so `SpeechRecognizer` works in zero-connectivity server rooms.

## 5. Build & Test Commands
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```
The debug APK is generated at `app\build\outputs\apk\debug\app-debug.apk`.
