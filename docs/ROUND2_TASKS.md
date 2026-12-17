# PatchGraph Round 2 task sequence

- **Status** Draft. Physical-device checks are pending.
- **Deadline** December 20, 2026 at 11:59 PM IST
- **Requirements** [Round 2 specification](ROUND2_SPEC.md)

Start with `app/build/outputs/apk/debug/app-debug.apk` from audited commit `1b5e5f6254fba893365866ad718bb076277bf923`. The audited APK's SHA-256 was `d43b0c62649b427aa8706ae794350068f3dc52b642c218784b0022c2a1fe715e`. The audit recorded a passing build, 18 passing JVM tests, an APK permission list without `INTERNET`, and no execution on a phone. Record an observed result even when a baseline check fails. Save the handset, fixture, artifact identity, and error alongside the result.

## T01 · Run the existing APK on the demo phone

- **Requirements** R2-01, R2-02, R2-03, R2-04, R2-05, R2-08. **Dependencies** Existing audited debug APK, chosen handset, and one physical panel. **Status** Screen-fixture run recorded with failures. Physical-panel verification pending.
- **Scope.** With fresh app data, airplane mode on, and Wi-Fi off, capture the panel and compare grid boxes and live overlays with the actual sockets. Save two unique destinations on different ports. Force-stop and relaunch, then search for both and verify their saved values. In a separate cold process, open the captured panel from Home before any new capture. Use the existing panel-wide AR path for alignment evidence and record the current search-result route.
- **Pass criteria.** Capture, grid alignment, save/search after process restart, and cold reopening of the captured panel each receive a recorded pass, fail, or blocked outcome. A crash or unmet prerequisite has exact reproduction steps and an error or explanation. A reproduced cold-relaunch failure triggers T02 before live locate is relied on.
- **Evidence.** Record the exact APK and hash, phone and Android version, panel and layout, destination pairs, screenshots or video, and relevant Logcat. [Capture flow](../app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt#L391) · [Saved reference load](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L160)

### Verification record for December 17, 2026

- **Checkout.** `main` at `b4a9bf6666b9cb9d617ca65e069a775c04df00ac`, clean before verification, with `origin` at `https://github.com/akashhhh22/PatchGraph`. The source tree matches the audited commit `1b5e5f6254fba893365866ad718bb076277bf923` apart from the two Round 2 docs.
- **APK.** Reused `app/build/outputs/apk/debug/app-debug.apk`, package `com.patchgraph`, version `1.0.0` (code `1`). SHA-256 `d43b0c62649b427aa8706ae794350068f3dc52b642c218784b0022c2a1fe715e` matches the audited build.
- **Packaged permissions.** `aapt dump permissions` listed `android.permission.CAMERA`, `android.permission.RECORD_AUDIO`, `android.permission.ACCESS_NETWORK_STATE`, and `com.patchgraph.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. `android.permission.INTERNET` was absent.
- **Handset.** Samsung SM-A556E, Android 17 (API 37), authorized over USB. Installed the APK for the current Android user after checking that PatchGraph was absent there. The installed `base.apk` matched the audited SHA-256. ADB confirmed `airplane_mode_on=1` and `wifi_on=0`. PatchGraph launched cold to Home and the onboard CameraX frame counter advanced after camera permission was granted. Existing app data was preserved.
- **Fixture.** A real patch panel was unavailable. The phone viewed a panel image displayed on a laptop with 24 drawn sockets in two rows of 12 and visible corner markings. The saved test panel was `T01Panel1736` at `DisposableFixture`. The reference appeared sideways in the portrait editor. Real socket alignment and physical-panel tracking still need a physical panel.

| Baseline check | Observed result | Blocking error or evidence |
| --- | --- | --- |
| Existing APK identity and packaged permissions | Pass | SHA-256 matches the audited APK and `INTERNET` is absent. |
| Handset setup and live camera preview | Pass | Cold launch succeeded offline. Onboard CameraX advanced from 68 to 2,477 frames. |
| Camera capture and editable Quick-Grid | Pass on screen fixture | The editor opened with 1,000 ORB keypoints and 22 OCR port entries. Tapping the box labeled 02 opened the rename dialog. Saved the OCR map to exercise persistence. |
| OCR coverage and box alignment | Fail on screen fixture. Physical sockets pending. | The fixture shows 24 sockets. OCR created 22 boxes, missed the printed 01 and 11 positions, and labeled the box at printed 17 as 01. Boxes highlighted the printed numbers beside the drawn sockets. |
| Save two unique destinations and check their search results | Pass on screen fixture | Each query returned one result on `T01Panel1736`. `T01West1736w` resolved to port 02 and `T01East1736` to port 12. Tapping the port 12 result opened its detail. |
| Open the captured panel directly from Home on a cold process | Fail | After `am force-stop com.patchgraph` and a cold launch, opening `T01Panel1736` before any new capture crashed with `UnsatisfiedLinkError` in `OrbFeatureStore.kt:146`. The saved reference had opened before the process restart. |
| Verify both destinations after force-stop and relaunch | Pass on screen fixture | Relaunched following the cold-open crash and searched from Home. Both destinations again returned exactly one result with the original panel and port. Airplane mode remained on and Wi-Fi off. |
| Existing live AR lock and behavior when the panel leaves frame | Fail on screen fixture. Physical panel pending. | In the warm Workspace, enabled **AR LOCK**. HUD showed `SEARCH` with `0/0` inliers while the fixture was out of view. When the same fixture was aimed with all sockets and markers visible, PatchGraph exited with `IllegalArgumentException` while drawing the live overlay. Sustained lock, socket-center alignment, and clearing after lock could not be observed. |

### Confirmed defects and follow-up tasks

- **T02 triggered · Cold reopen crashes.** Save a captured panel, force-stop, relaunch, and tap that panel directly from Home before any capture. Logcat at 19:45:29.516 IST reports `java.lang.UnsatisfiedLinkError` for `org.opencv.core.Mat.n_Mat(int, int, int)` through `OrbFeatureStore.kt:146`. Run the T02 fix and cold-open regression before relying on live locate. [ORB file loader](../app/src/main/java/com/patchgraph/data/storage/OrbFeatureStore.kt#L146)
- **T01-F1 · Prevent live overlay label-drawing crashes.** Open the captured panel in the warm process, enable **AR LOCK**, and point the phone at the same screen fixture. Logcat at 19:44:47.516 IST reports `java.lang.IllegalArgumentException: maxHeight(-30) must be >= than minHeight(0)` from `PortOverlayCanvas` at `WorkspaceScreen.kt:602`. Verify label drawing for projections at and outside viewport edges and repeat the fixture lock and leave-frame trial without a crash. Complete this before the T04 alignment and T05 tracking acceptance runs. [Overlay label drawing](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L602)
- **T01-F2 · Recover incomplete and offset OCR maps in T04.** Capture the sideways 2×12 fixture and inspect the initial OCR map. The editor screenshot records 22 detections, missing labels, and boxes over text rather than sockets. Verify that the user can produce and save the full 24-socket map with boxes positioned over socket centers, then repeat on the real panel. [OCR boxes](../app/src/main/java/com/patchgraph/vision/PortLabelOcrEngine.kt#L46) · [T04 alignment task](#t04--verify-socket-alignment-and-recover-from-unusable-ocr)

Evidence from the run includes the Quick-Grid screenshot and PatchGraph-only Logcat excerpts for both crashes. T01 remains open for real-panel verification.

### T01-F1 verification record

- **Cause and fix.** `PortOverlayCanvas` sent projected label origins beyond the viewport to Compose's `drawText`. Compose subtracts the origin from the canvas size to measure text, producing negative constraints such as `maxHeight(-37)` on port 12. The shared label renderer now skips origins at or beyond the viewport edges. Projected rectangles and saved port geometry are unchanged. [Label renderer](../app/src/main/java/com/patchgraph/ui/workspace/PortOverlayLabel.kt)
- **Regression and build.** On the Samsung SM-A556E (Android 17), `PortOverlayLabelTest` reproduced `maxHeight(-37)` and `maxWidth(-37)` before the guard. Both bitmap tests passed after the guard, including the in-frame label check. All 18 JVM tests passed, the debug APK built, and its packaged permissions omit `android.permission.INTERNET`. APK SHA-256 `fd5b9ba32a8c90877ee4b43127d683874e17e14a3540ae6978b9e95895c9f253` matched the in-place update used for the live tests. Saved records were preserved.
- **Live rendering.** Passed on the laptop-screen fixture in airplane mode with Wi-Fi off. Both saved-target views reached lock and remained open with one target overlay each. Panel-wide mode showed multiple overlays at lock. When the fixture left the frame, the same process returned to `SEARCHING Y-PLANE ORB FEATURES` and cleared the live overlays. Logcat had no fatal exception or repeat of the original error for the two target and two panel-wide test processes. The phone's prior radio settings were restored. Physical-panel verification remains pending.

## T02 · Fix a reproduced cold-relaunch crash and verify the regression

- **Requirements** R2-02, R2-03. **Dependencies** T01 and a reproduced failure. **Status** Passed on the Samsung with the T01 laptop-screen fixture. Physical-panel verification remains pending under T01.
- **Scope.** Diagnose the observed cold-open failure. The audit found that Workspace can deserialize native OpenCV `Mat` data before the initialization guard runs. If confirmed, fix that ordering and handle unreadable reference assets without losing access to saved records. If the cold open passes, record the passing evidence and mark T02 unnecessary.
- **Pass criteria.** On the same handset, force-stop, launch, and open the captured panel from Home before any new capture or AR interaction. The reference opens without a crash and both saved destinations remain searchable. Verify that unavailable reference assets produce a readable fallback and no live highlight. Close this gate before relying on live locate.
- **Evidence.** Preserve the original error and stack trace, the corrected build ID, and the repeated cold-open recording and log. [ORB deserialization](../app/src/main/java/com/patchgraph/data/storage/OrbFeatureStore.kt#L109) · [OpenCV initializer](../app/src/main/java/com/patchgraph/vision/OpenCvInitializer.kt#L6)

### T02 verification record for December 17, 2026

- **Confirmed cause.** The audited APK reproduced the crash on the Samsung at 19:50:44.491 IST (PID 20587). Opening the saved panel from Home after a force-stop ran Workspace's saved-ORB load before capture or tracking. `OrbFeatureStore.kt:146` reached native `Mat.n_Mat(int, int, int)` and Logcat reported `UnsatisfiedLinkError`. Capture and tracking already called `OpenCvInitializer.ensureInitialized()` before native OpenCV use.
- **Fix.** The ORB loader now calls the existing initializer before deserializing a saved file. Failed initialization or an unavailable ORB file leaves the reference view and Port Matrix usable with **AR UNAVAILABLE**. Workspace also handles an unreadable ORB file and preserves coroutine cancellation. [ORB load guard](../app/src/main/java/com/patchgraph/data/storage/OrbFeatureStore.kt#L110) · [Workspace fallback](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L167)
- **Build and APK.** `:app:testDebugUnitTest` passed all 18 tests, and `:app:assembleDebug` succeeded. `aapt dump permissions` confirmed that `app/build/outputs/apk/debug/app-debug.apk` omits `android.permission.INTERNET`. SHA-256 `55ac7a5e33a5a94537cce75cee680806902199b97f50051bfef51ab5047fe87c` matched the installed `base.apk` after a matching-certificate `adb install -r` update. Existing app data was preserved.
- **Cold-open regression.** On the Samsung SM-A556E (Android 17), force-stopped the updated app, cold-launched Home, and opened `T01Panel1736` before using capture or AR. Workspace showed `Reference Panel Photo` and `PORT MATRIX (22)`. The PID stayed 24661 and its crash log had no fatal exception or `UnsatisfiedLinkError`. The phone had airplane mode off at the user's request and Wi-Fi off during verification.
- **Saved records and fallback.** Each Home search returned one result for `T01Panel1736`: `T01West1736w` on port 02 and `T01East1736` on port 12. The seeded rack with no saved ORB asset showed its blueprint and `PORT MATRIX (24)` with the **AR UNAVAILABLE** control disabled. Native initialization failure was not induced. The overlay drawing crash and OCR alignment remain separate follow-ups.

## T03 · Add Locate in camera to Port Detail

- **Requirements** R2-03. **Dependencies** T01 and the passed T02 fix. **Status** Passed one-tap target selection and single-target rendering on the laptop-screen fixture. Unavailable-state checks passed on the Samsung. Physical-panel verification remains pending.
- **Scope.** Add **Locate in camera** to Port Detail. Pass the exact `panelId` and `portId` into the live Workspace path. Bind target rendering to that port only after valid alignment. Handle a missing or mismatched port, missing or unusable reference assets, and camera denial with a clear unavailable state and readable details or reference when available.
- **Pass criteria.** Each of the two destination results opens its corresponding target camera mode in one tap from Port Detail. Valid alignment highlights only the selected port. Missing or unavailable targets have no live target highlight.
- **Evidence.** Record the taps, expected and observed IDs and sockets for both results, and the unavailable states. [Search callback](../app/src/main/java/com/patchgraph/ui/home/HomeScreen.kt#L409) · [Compose routes](../app/src/main/java/com/patchgraph/MainActivity.kt#L20) · [Current canvas](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L562)

### T03 verification record for December 17, 2026

- **Implementation.** Port Detail offers **Locate in camera**. The Workspace route carries the saved panel and port IDs, opens live mode automatically, and projects only the matching record from the selected panel. An unavailable target, camera permission, or reference keeps the reference view and saved details accessible with an explicit unavailable message. Home still opens the panel-wide Workspace in reference mode.
- **Build and APK.** `:app:testDebugUnitTest` passed all 18 tests and `:app:assembleDebug` succeeded. Packaged permissions omit `android.permission.INTERNET`. SHA-256 `a8bf6a28794deaca7a19183818c491ad3e7dc18df5ab3dfcdb1a5801517506b6` matched the installed APK after a matching-certificate in-place update. The T01 records were preserved.
- **Setup and one-tap navigation.** Samsung SM-A556E, Android 17, airplane mode on and Wi-Fi off, using the same 24-port laptop-screen fixture. One tap from Port Detail opened `Target port 02` for `T01West1736w` and `Target port 12` for `T01East1736`. The saved panel ID is `5b381714-eace-4d29-a19b-894067e5165f`. Its respective saved port IDs end in `-port-02` and `-port-12`. Previous radio settings were restored after testing.
- **Live overlay.** Port 02 locked and displayed one cyan overlay labeled 02 beside the drawn socket, over its printed number. The box missed the socket center, consistent with T01-F2. Port 12 reached target mode, then the existing overlay label-drawing crash prevented the live highlight check. Logcat at 20:12:53.280 IST reports `java.lang.IllegalArgumentException: maxHeight(-37) must be >= than minHeight(0)` from `PortOverlayCanvas` at `WorkspaceScreen.kt:640`. Resolve T01-F1 before repeating live rendering and verify socket alignment under T04. [Overlay drawing](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L640)
- **Fallback and existing entry.** The seeded `Projector` result opened port 12 and reported missing or unusable reference assets with AR disabled and the blueprint and Port Matrix visible. Opening `T01Panel1736` from Home still showed the reference and 22-port matrix in panel-wide mode. A missing port was not staged on the handset. The working-copy implementation checks for the exact port in the selected panel before starting AR.

### T03 retest after the T01-F1 guard

- **Target identity and rendering.** `T01West1736w` opened target 02 and `T01East1736` opened target 12 with one **Locate in camera** tap from each Port Detail. Each live screenshot showed exactly one cyan target box, labeled for the selected port, after lock. The port 12 process stayed alive at lock without the original exception. Home still opened panel-wide mode with multiple overlays.
- **Alignment.** The port 02 and 12 boxes both landed on or beside the printed numbers and missed the centers of the drawn sockets. T04 owns the box alignment and 10 alternating socket-center checks. No real panel was used.

### T03 retest with the T04 grid

- **One-tap route and exact target.** On the Samsung SM-A556E (Android 17), in airplane mode with Wi-Fi off, searched `T04West2129` and `T04East2129`. They resolved to the same saved panel, `T04Panel2129`, and ports 02 and 12 respectively. Each Port Detail opened its own target mode with one **Locate in camera** tap. A locked view showed one live highlight on the requested socket. The Home panel card still opened the panel-wide reference and 24-port matrix. T04 records the socket-center trials.
- **Unavailable states.** Searched the seeded `Projector` destination and tapped **Locate in camera** on port 12. The blueprint and matrix stayed available, and the missing-reference message and disabled AR control appeared without live camera or highlight. Temporarily revoked camera permission for target 02 on the captured panel. Workspace showed the permission message, saved reference, and ports with AR disabled. Restored camera permission after the check.
- **Missing target.** `MissingTargetPortTest` on the handset inserted a disposable panel with port 01, opened Workspace with the missing ID ending in `-port-02`, and verified **Target port unavailable**, a disabled AR control, and no substitution of port 01. It deleted the disposable panel afterward. This case used direct Workspace arguments because the app's normal flow opens an existing record. [Handset regression](../app/src/androidTest/java/com/patchgraph/ui/workspace/MissingTargetPortTest.kt)

## T04 · Verify socket alignment and recover from unusable OCR

- **Requirements** R2-01, R2-04. **Dependencies** T01 and T03. **Status** Screen-fixture grid and alignment checks passed. Frame-edge regression passed on the handset. Physical-panel verification remains pending.
- **Scope.** Verify the saved grid and live projection on the chosen panel and phone. Address any confirmed OCR fallback, box placement, or projection issue that prevents reliable alignment on this fixture.
- **Pass criteria.** Sparse or failed OCR leaves an editable grid. The final map has the expected labels and socket positions. Across 10 consecutive lookups alternating between the two destinations, each trial displays a highlight covering its target socket center and leaving neighboring socket centers outside the highlight, with zero wrong sockets. Invalid or out-of-frame projections stay hidden.
- **Evidence.** Save the port-map comparison, fallback recording, orientation and lighting conditions, and per-trial expected port and observed socket. [OCR detection](../app/src/main/java/com/patchgraph/vision/PortLabelOcrEngine.kt#L34) · [Grid controls](../app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt#L590) · [Projection](../app/src/main/java/com/patchgraph/vision/OrbHomographyTracker.kt#L287)
- **Incoming fixture evidence.** After the label crash fix, ports 02 and 12 still projected their saved OCR boxes over the printed labels rather than the drawn socket centers. The target screenshots are the starting evidence for correcting the saved map and rechecking live projections in T04.

### T04 verification record for December 17, 2026

- **Cause.** Onboarding saved the OCR text rectangles as port geometry when it found at least four labels. The saved T01 reference and the locked live screenshots both placed those rectangles on the printed numbers for ports 02 and 12. The old map had 22 entries for 24 sockets. Workspace passes the persisted rectangles to the homography. The new grid aligned on the same fixture without changing the homography estimate. [OCR coordinates](../app/src/main/java/com/patchgraph/vision/PortLabelOcrEngine.kt#L46) · [Workspace projection input](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L400)
- **Grid correction.** Every capture opens the existing Quick-Grid editor. The user fits the grid to the sockets and can rename boxes. Detected numbers are optional positioned hints. When OCR returns an error, the same editable grid opens without hints. An initial capture with 12 hints and the final capture with 21 hints both opened with 24 editable boxes. An OCR exception was not induced. [Capture and OCR recovery](../app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt#L437) · [Editor](../app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt#L508)
- **Frame-edge regression.** On the Samsung, a controlled OpenCV transform returned a drawable rectangle with its center beyond the right edge `RectF(0.95, 0.25, 1.2, 0.5)` and accepted a collapsed rectangle. The projection now rejects empty boxes and boxes whose centers are outside the live frame, and clips partially visible boxes whose centers are still inside. Three of four projection tests failed before the fix and all four passed after it. A repeatable partial-frame hold was unavailable on the screen fixture. The test exercises that geometry on the phone. Tracking-loss timing and stale results remain under T05 and T06. [Projection guard](../app/src/main/java/com/patchgraph/vision/OrbHomographyTracker.kt#L287) · [Projection regression](../app/src/androidTest/java/com/patchgraph/vision/PortProjectionTest.kt)
- **APK and tests.** `:app:testDebugUnitTest` passed all 18 tests. `:app:assembleDebug` and `:app:assembleDebugAndroidTest` succeeded. All seven handset tests passed across `PortProjectionTest`, `PortOverlayLabelTest`, and `MissingTargetPortTest`. `aapt dump permissions` found no `android.permission.INTERNET`. The installed APK matched SHA-256 `9651da2c1d4dab7b763717dbdd59d58066134a2059539731dfa689edf2129366` after a matching-certificate in-place update.
- **Fixture and saved map.** Samsung SM-A556E, Android 17, in airplane mode with Wi-Fi off. The phone was held upright at hand-held distance facing the backlit laptop image with two rows of 12 drawn sockets and corner markings. Distance and illumination were not measured. Adjusted the existing grid controls to fit the reference and saved a separate panel, `T04Panel2129` at `LaptopFixture`. The reopened reference from Home after a force-stop showed 24 labeled boxes covering all 24 matching socket centers and the 24-port matrix. `T04West2129` is saved on 02 and `T04East2129` on 12. After the final update, `T01West1736w` and `T01East1736` still resolved to ports 02 and 12 on `T01Panel1736`. Physical-panel verification remains pending.

**Live trials.** All ten ran on the grid-correction APK with SHA-256 `b5410dcda9d6225bb3059b9e40e7d97c4a399e334f2cea1fa3f04c6cc7175134`. The updated APK was used for the controlled frame-edge regression and unavailable-state checks. The ten live lookups were not repeated on it. Before each of the ten consecutive lookups, force-stopped and relaunched PatchGraph. Each search returned one result for the expected port on `T04Panel2129`. Compared the single live cyan box in the locked preview with the drawn socket and its neighbors.

| Trial | Expected port | Observed socket center covered | Neighbor center covered |
| --- | --- | --- | --- |
| 01 | 02 | 02 | No |
| 02 | 12 | 12 | No |
| 03 | 02 | 02 | No |
| 04 | 12 | 12 | No |
| 05 | 02 | 02 | No |
| 06 | 12 | 12 | No |
| 07 | 02 | 02 | No |
| 08 | 12 | 12 | No |
| 09 | 02 | 02 | No |
| 10 | 12 | 12 | No |

Ten of ten lookups covered the correct center, with zero wrong sockets. No target process reported a fatal exception in the crash buffer. The local T04 evidence includes the reopened reference, a locked screenshot for each lookup, unavailable-state screenshots, permission dump, and test logs. The prior handset radio settings were restored after verification.

## T05 · Expire a highlight when tracking is lost or analysis stalls

- **Requirements** R2-05. **Dependencies** T03 and a usable alignment on the demo fixture from T04. **Status** Pending physical-device check.
- **Scope.** Clear the highlight and lock indication after an explicit non-match. Expire both from the last valid frame when frames or usable results stop. Provide a searching state, preserve the selected port, and require fresh valid alignment before reacquisition.
- **Pass criteria.** Panel exit and ordinary tracking failure clear the highlight. Simulated or observed analysis stall clears it within 500 ms of the last valid frame. Returning the panel to steady view reacquires the same selected target within 2 seconds under demo conditions.
- **Evidence.** Record measured expiry and reacquisition for each trial with the frame or screen timestamps used to compute them. [Current non-match handling](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L351)

## T06 · Reject stale analyzer results

- **Requirements** R2-03, R2-05. **Dependencies** T03 and T05. **Status** Pending physical-device check.
- **Scope.** Tie rendered results to the active camera session, target, and current frame state. Invalidate previous work when AR is turned off, the camera or screen stops, or the requested port changes. Exercise a deliberately delayed result to cover the race.
- **Pass criteria.** A late result from a stopped session, previous target, or superseded frame cannot redraw an old highlight or restore its lock. During off/on, background/resume, and target switching, the next displayed target comes from a fresh valid alignment for the current selection.
- **Evidence.** Keep a delayed-result regression trace with session, target, and frame identifiers, plus a phone recording of the interruption and recovery cases. [AR toggle](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L237) · [Analyzer result publication](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L340)

## T07 · Reject commands that name a different port

- **Requirements** R2-06, R2-07. **Dependencies** T01. May run independently of T04–T06. **Status** Typed wrong-port protection passed on the Samsung. Voice and live LiteRT-LM qualification remain pending under T08.
- **Scope.** Apply the target check before parsed fields change on screen. Cover typed and dictated commands and both parser paths. Preserve direct manual entry and explicit save.
- **Pass criteria.** With port 08 open, a command naming port 12 shows a mismatch and leaves both stored records and the current form intact. A matching or omitted port label allows review, and saving writes only to the intended open port. Use equivalent valid labels on the chosen fixture.
- **Evidence.** Save before and after field values and destination search results for mismatch, match, and omitted-label cases. Record which parser path each trial exercised. [Parser output application](../app/src/main/java/com/patchgraph/ui/lookup/LookupScreen.kt#L141) · [Connection save](../app/src/main/java/com/patchgraph/ui/lookup/LookupScreen.kt#L391)

### T07 verification record for December 17, 2026

- **Guard.** Port Detail checks explicit numeric labels in the command and the parsed label before changing any form fields. Supported numeric labels such as `8` and `08` compare equally. The mismatch message identifies the named port and the open port. Typed and dictated input share this check and saving remains explicit.
- **Build and tests.** Eight focused JVM tests passed, including equivalent, mismatched, omitted, additional, and out-of-range labels and a representative JSON result. One incremental debug build succeeded. APK SHA-256 `1fa7f75cc9a3d7c2c0211d4bb47fd05543c0b89a715ae10fca284b7721d65e8c`. The APK omits `android.permission.INTERNET`. The installed hash matched after a matching-certificate update. This local verification APK also contained the pending T05 workspace edits.
- **Typed input.** On the Samsung SM-A556E (Android 17), with airplane mode on, Wi-Fi off, microphone access denied, and no model in PatchGraph's model directory, used unused port 08 on the laptop-screen fixture record `T04Panel2129`. `Port 8 goes to T07Review2129 tag T07-08` and the equivalent command with the port omitted populated the review fields through regex fallback. On the open port 08, `Port 12 goes to T07Wrong2129 tag T07-12` showed the mismatch and left the destination and tag unchanged. Room and the search index confirmed that parsing wrote neither record.
- **Explicit save.** Manually edited the reviewed destination to `T07Saved2129` and tapped **Save Connection**. After relaunch, search returned port 08 on `T04Panel2129`. Port 12's existing `T04East2129` record and its last-updated timestamp stayed the same. Restored the phone's prior radio settings.
- **Pending.** No dictation, handset LiteRT-LM inference, or speech-pack inventory was part of this run. Any voice or LiteRT-LM claim still requires T08 evidence.

## T08 · Qualify offline input and decide what to show

- **Requirements** R2-06, R2-07, R2-08. **Dependencies** T01 and T07. **Status** Pending physical-device check.
- **Scope.** Verify manual and typed entry without a speech pack or model. Verify that missing offline recognition leaves direct entry available and cannot route audio to an online recognizer. If the demo will include voice, qualify the chosen handset's on-device recognizer and locale. Verify LiteRT-LM separately only if it will be claimed.
- **Pass criteria.** Manual save and a typed fallback command complete in airplane mode with Wi-Fi off, the microphone denied, and no model or speech pack available. A recorded, successful offline dictation trial is required before including voice. An observed inference with model and backend identified is required before including a LiteRT-LM claim.
- **Evidence.** Record handset and locale, pack and permission state, parser or backend used, saved port and fields, and the resulting voice and LiteRT-LM inclusion decisions. [Speech wrapper](../app/src/main/java/com/patchgraph/ai/OfflineVoiceCapture.kt#L37) · [Local model and parser](../app/src/main/java/com/patchgraph/ai/PatchSlmEngine.kt#L109) · [Device setup](DEVICE_SETUP.md)

## T09 · Measure lookup time against manual tracing

- **Requirements** R2-04, R2-05, R2-09. **Dependencies** T04–T06 passed on the fixture. **Status** Pending physical-device check.
- **Scope.** Run at least 10 paired lookups with counterbalanced method order. Use the destination prompt and correct physical socket as the start and finish for each method.
- **Pass criteria.** Record both medians, trial counts, and wrong-port attempts. Use the measured reduction in submission materials only when supported by the recorded trials. If the benchmark is incomplete, record the blocker and keep 50% as a target in the submission.
- **Evidence.** Save the trial table, test conditions, raw times, error counts, and median reduction calculation. [Benchmark definition](ROUND2_SPEC.md#r2-09--benchmark-lookup-time)

## T10 · Rehearse and verify the exact submission APK

- **Requirements** R2-01–R2-09. **Dependencies** T01 and T03–T08, with T02 passed if triggered and the T09 outcome recorded. Correct socket alignment and safe tracking loss are required before rehearsal. **Status** Pending physical-device check.
- **Scope.** Identify the exact APK and run the full walkthrough on the chosen handset in airplane mode with Wi-Fi off. Inspect that APK with `aapt dump permissions app-debug.apk` or the equivalent command using the actual submission filename. Confirm that video and deck claims match the observed artifact and that all five deliverables are ready.
- **Pass criteria.** The APK omits `android.permission.INTERNET` and completes the demo without hosted credentials, credits, or hosted services at runtime. The capture, save, cold relaunch, search, one-tap locate, alignment, loss, and reacquisition checks pass on the submission artifact. Use voice and LiteRT-LM claims only with the handset evidence from T08. State the benchmark as a target or measured result according to T09.
- **Evidence.** Retain commit, package/version, APK filename and SHA-256, packaged permission dump, the full rehearsal recording, measured task results, and a mapping from claims in the video and deck to their evidence. Record the readiness of the prototype, demo video, team video, repository, and pitch deck. [Offline verification guide](DEVICE_SETUP.md#2-offline-verification) · [Demo walkthrough](ROUND2_SPEC.md#demo-walkthrough)
