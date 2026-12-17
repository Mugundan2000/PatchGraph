# PatchGraph Round 2 task sequence

- **Status** Draft. Physical-device checks are pending.
- **Deadline** December 20, 2026 at 11:59 PM IST
- **Requirements** [Round 2 specification](ROUND2_SPEC.md)

Start with `app/build/outputs/apk/debug/app-debug.apk` from audited commit `1b5e5f6254fba893365866ad718bb076277bf923`. The audited APK's SHA-256 was `d43b0c62649b427aa8706ae794350068f3dc52b642c218784b0022c2a1fe715e`. The audit recorded a passing build, 18 passing JVM tests, an APK permission list without `INTERNET`, and no execution on a phone. Record an observed result even when a baseline check fails. Save the handset, fixture, artifact identity, and error alongside the result.

## T01 · Run the existing APK on the demo phone

- **Requirements** R2-01, R2-02, R2-03, R2-04, R2-05, R2-08. **Dependencies** Existing audited debug APK, chosen handset, and one physical panel. **Status** Pending physical-device check.
- **Scope.** With fresh app data, airplane mode on, and Wi-Fi off, capture the panel and compare grid boxes and live overlays with the actual sockets. Save two unique destinations on different ports. Force-stop and relaunch, then search for both and verify their saved values. In a separate cold process, open the captured panel from Home before any new capture. Use the existing panel-wide AR path for alignment evidence and record the current search-result route.
- **Pass criteria.** Capture, grid alignment, save/search after process restart, and cold reopening of the captured panel each receive a recorded pass, fail, or blocked outcome. A crash or unmet prerequisite has exact reproduction steps and an error or explanation. A reproduced cold-relaunch failure triggers T02 before live locate is relied on.
- **Evidence.** Record the exact APK and hash, phone and Android version, panel and layout, destination pairs, screenshots or video, and relevant Logcat. [Capture flow](../app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt#L391) · [Saved reference load](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L160)

| Baseline check | Observed result | Blocking error or evidence |
| --- | --- | --- |
| Camera capture and editable grid | Pending | Pending |
| Grid and live overlay against physical sockets | Pending | Pending |
| Both destinations after force-stop and relaunch | Pending | Pending |
| Captured panel opened directly from Home on a cold process | Pending | Pending |
| Destination result taps and existing live camera behavior | Pending | Pending |

## T02 · Fix a reproduced cold-relaunch crash and verify the regression

- **Requirements** R2-02, R2-03. **Dependencies** T01 and a reproduced failure. **Status** Conditional, pending T01.
- **Scope.** Diagnose the observed cold-open failure. The audit found that Workspace can deserialize native OpenCV `Mat` data before the initialization guard runs. If confirmed, fix that ordering and handle unreadable reference assets without losing access to saved records. If the cold open passes, record the passing evidence and mark T02 unnecessary.
- **Pass criteria.** On the same handset, force-stop, launch, and open the captured panel from Home before any new capture or AR interaction. The reference opens without a crash and both saved destinations remain searchable. Verify that unavailable reference assets produce a readable fallback and no live highlight. Close this gate before relying on live locate.
- **Evidence.** Preserve the original error and stack trace, the corrected build ID, and the repeated cold-open recording and log. [ORB deserialization](../app/src/main/java/com/patchgraph/data/storage/OrbFeatureStore.kt#L109) · [OpenCV initializer](../app/src/main/java/com/patchgraph/vision/OpenCvInitializer.kt#L6)

## T03 · Add Locate in camera to Port Detail

- **Requirements** R2-03. **Dependencies** T01. T02 must pass if it was triggered. **Status** Pending. First feature task.
- **Scope.** Add **Locate in camera** to Port Detail. Pass the exact `panelId` and `portId` into the live Workspace path. Bind target rendering to that port only after valid alignment. Handle a missing or mismatched port, missing or unusable reference assets, and camera denial with a clear unavailable state and readable details or reference when available.
- **Pass criteria.** Each of the two destination results opens its corresponding target camera mode in one tap from Port Detail. Valid alignment highlights only the selected port. Missing or unavailable targets have no live target highlight.
- **Evidence.** Record the taps, expected and observed IDs and sockets for both results, and the unavailable states. [Search callback](../app/src/main/java/com/patchgraph/ui/home/HomeScreen.kt#L409) · [Compose routes](../app/src/main/java/com/patchgraph/MainActivity.kt#L20) · [Current canvas](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L562)

## T04 · Verify socket alignment and recover from unusable OCR

- **Requirements** R2-01, R2-04. **Dependencies** T01 and T03. **Status** Pending physical-device check.
- **Scope.** Verify the saved grid and live projection on the chosen panel and phone. Address any confirmed OCR fallback, box placement, or projection issue that prevents reliable alignment on this fixture.
- **Pass criteria.** Sparse or failed OCR leaves an editable grid. The final map has the expected labels and socket positions. Across 10 consecutive lookups alternating between the two destinations, each trial displays a highlight covering its target socket center and leaving neighboring socket centers outside the highlight, with zero wrong sockets. Invalid or out-of-frame projections stay hidden.
- **Evidence.** Save the port-map comparison, fallback recording, orientation and lighting conditions, and per-trial expected port and observed socket. [OCR detection](../app/src/main/java/com/patchgraph/vision/PortLabelOcrEngine.kt#L34) · [Grid controls](../app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt#L590) · [Projection](../app/src/main/java/com/patchgraph/vision/OrbHomographyTracker.kt#L287)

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

- **Requirements** R2-06, R2-07. **Dependencies** T01. May run independently of T04–T06. **Status** Pending physical-device check.
- **Scope.** Apply the target check before parsed fields change on screen. Cover typed and dictated commands and both parser paths. Preserve direct manual entry and explicit save.
- **Pass criteria.** With port 08 open, a command naming port 12 shows a mismatch and leaves both stored records and the current form intact. A matching or omitted port label allows review, and saving writes only to the intended open port. Use equivalent valid labels on the chosen fixture.
- **Evidence.** Save before and after field values and destination search results for mismatch, match, and omitted-label cases. Record which parser path each trial exercised. [Parser output application](../app/src/main/java/com/patchgraph/ui/lookup/LookupScreen.kt#L141) · [Connection save](../app/src/main/java/com/patchgraph/ui/lookup/LookupScreen.kt#L391)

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
