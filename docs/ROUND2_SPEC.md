# PatchGraph Round 2 development specification

- **Status** Draft
- **Audited commit** `1b5e5f6254fba893365866ad718bb076277bf923`
- **Deadline** December 20, 2026 at 11:59 PM IST
- **Deliverables** Prototype, demo video, team video, repository, and pitch deck

At the audited commit, the debug APK built and all 18 JVM tests passed. The APK permission dump confirmed that `android.permission.INTERNET` was absent. Physical-device checks are pending. The current search result opens Port Detail, and the existing live Workspace shows panel-wide overlays. Round 2 must connect those screens so the search identifies a specific physical socket. [Search result handler](../app/src/main/java/com/patchgraph/ui/home/HomeScreen.kt#L409) · [Navigation](../app/src/main/java/com/patchgraph/MainActivity.kt#L78) · [Workspace overlay](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L562)

## Demo walkthrough

Use one physical panel and one Android phone. Start with a fresh app data state, turn on airplane mode, and turn off Wi-Fi. Keep those settings throughout the walkthrough.

1. Capture the panel. Check the grid against the physical sockets and correct the layout or labels before saving.
2. Save two unique destinations on different ports of the captured panel. Use names that will not match the built-in sample rack.
3. Force-stop the app and relaunch it. Search by destination, open the resulting Port Detail, and tap **Locate in camera**. Point to the selected physical socket and show that only it has the target highlight.
4. Move the phone away until the panel leaves the frame. Show the highlight clearing, then point the phone back at the same panel and reacquire the same selected port. Repeat the lookup for the other destination during verification.

Manual entry is the baseline demo path. A voice segment is eligible once dictation passes in airplane mode on the chosen handset and locale. Show LiteRT-LM inference only if the phone actually uses it and the verification record identifies the backend and model.

## Requirements

The tap count, alignment trials, expiry, and reacquisition figures below are draft acceptance targets. Record the actual observations and timings during verification.

### R2-01 · Capture and edit the grid

- **Observable behavior.** Capture a reference image with CameraX. Present available OCR labels and an editable grid. Let the user correct the layout and labels so the saved map has one uniquely identified box per physical socket on the demo panel.
- **Failure behavior.** Sparse, unusable, or failed OCR leaves an editable grid. Camera denial or capture failure gives a clear reason and recovery action. A map without usable tracking data presents reference-only behavior or offers a retake.
- **Acceptance evidence.** Record a capture and save on the physical panel. Compare the saved port count, labels, and box positions with the physical socket layout. Record one OCR fallback trial and show that it still produces an editable map. [Capture and grid](../app/src/main/java/com/patchgraph/ui/onboard/OnboardScreen.kt#L391) · [OCR label boxes](../app/src/main/java/com/patchgraph/vision/PortLabelOcrEngine.kt#L34)

### R2-02 · Persist and retrieve saved connections

- **Observable behavior.** Save two unique destination records on different ports. After a force-stop and relaunch, searching each destination returns the same panel, port, and saved fields. The captured panel also opens directly from Home on a cold process before any new camera capture.
- **Failure behavior.** Show a clear no-match state for an unknown destination. If a saved panel's reference assets cannot be opened, keep the saved connection data accessible and show that live locating is unavailable.
- **Acceptance evidence.** Record the two destination-to-port pairs before and after relaunch. Separately record a cold open of the captured panel from Home, including whether the reference renders and any relevant Logcat error. [Room and FTS writes](../app/src/main/java/com/patchgraph/data/repo/PanelRepository.kt#L50) · [Saved reference load](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L160)

### R2-03 · Navigate to the exact port in the live camera

- **Observable behavior.** From the selected search result's Port Detail, one tap on **Locate in camera** opens target camera mode. Carry the original `panelId` and `portId` into that mode and preserve them through alignment. Only the selected port receives the target highlight after valid alignment.
- **Failure behavior.** If the port is missing, belongs to another panel, or has missing or unusable reference assets, show a clear unavailable state. A neighboring socket or another port may never stand in for the target. With camera access denied, keep port details and any available labeled reference readable.
- **Acceptance evidence.** Record the tap count and the expected and observed port for both destination results. Exercise a missing target and a missing reference and verify that neither case produces a live target highlight. [Route arguments](../app/src/main/java/com/patchgraph/MainActivity.kt#L20) · [Port Detail](../app/src/main/java/com/patchgraph/ui/lookup/LookupScreen.kt#L84)

### R2-04 · Align the highlight to the physical socket

- **Observable behavior.** A displayed highlight covers the selected socket's center and leaves adjacent socket centers outside it. Verify using the actual phone orientation, lighting, and working distance chosen for the demo.
- **Failure behavior.** Suppress the live highlight when the projection is invalid or the target is outside the usable frame. Show a searching or reference state that gives the user a way to recover.
- **Acceptance evidence.** Record **10 alternating lookups** across the two saved destinations with **zero wrong sockets**. For each trial record the expected port, observed socket, and whether an adjacent socket center is covered. An absent highlight fails the completed-lookup trial. Keep video or still frames showing the physical socket labels and projected location. [Port projection](../app/src/main/java/com/patchgraph/vision/OrbHomographyTracker.kt#L287) · [Live canvas](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L431)

### R2-05 · Clear tracking loss and reject stale results

- **Observable behavior.** On a reported loss of alignment, clear the target highlight and lock indication. If analysis stalls, expire both within **500 ms of the last valid frame**. After the same panel is steady in frame again, reacquire the same selected port within **2 seconds** under the recorded demo conditions.
- **Failure behavior.** Leaving camera mode, turning AR off, stopping the camera session, or changing the target invalidates pending results. Late results from an earlier session, target, or superseded frame cannot restore a highlight. While waiting for valid alignment, keep the intended port label visible and provide a labeled reference or port details if available.
- **Acceptance evidence.** Record timed trials for panel exit and return, interrupted analysis, background and resume, and a rapid AR off/on or target switch. Record the last valid frame, highlight-cleared time, panel steady-in-frame time, and first valid reacquired highlight as applicable. Retain video or frame/session timestamps showing that a late result cannot bring back an old highlight. [AR toggle](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L237) · [Analysis and lock updates](../app/src/main/java/com/patchgraph/ui/workspace/WorkspaceScreen.kt#L316)

### R2-06 · Use offline input on the demo phone

- **Observable behavior.** Users can manually enter, review, and save a connection in airplane mode with Wi-Fi off, microphone permission denied, and neither a speech pack nor `.litertlm` weights available. A typed command can use the local parser without model weights. Dictation, if shown, uses a verified on-device recognizer and prepared offline language pack on the selected handset and locale.
- **Failure behavior.** Missing permission, unavailable offline recognition, recognition failure, or unavailable model weights leaves manual entry usable. An unavailable offline recognizer must not send audio to a network recognizer. A failed or uncertain parse keeps the record editable and requires the user to review the fields before saving.
- **Acceptance evidence.** Record one manual save with no pack or model and one model-free typed parser trial. If voice is shown, record a spoken command filling the reviewable fields with airplane mode on and Wi-Fi off. If LiteRT-LM inference is claimed, also capture the model identifier, active backend, and observed inference output on that handset. [Speech wrapper](../app/src/main/java/com/patchgraph/ai/OfflineVoiceCapture.kt#L37) · [Parser fallback](../app/src/main/java/com/patchgraph/ai/PatchSlmEngine.kt#L109) · [Device setup](DEVICE_SETUP.md#3-sideloading-a-litertlm-model-optional)

### R2-07 · Protect against wrong-port commands

- **Observable behavior.** A command naming the open port, or one with no explicit port, may populate reviewable fields for that open port. The user sees the port they are editing and explicitly saves the update.
- **Failure behavior.** A command explicitly naming a different port shows a mismatch and leaves the current form and both saved records intact. The user can open the intended port and retry. Apply this rule to typed and dictated commands and to parser output from either backend.
- **Acceptance evidence.** With port 08 open, enter `Port 12 goes to Bench Alpha tag B-12` and verify the mismatch and unchanged fields and records. Repeat with matching and omitted port labels, then verify that an explicit save changes only the open, intended port. Use the equivalent real labels if the selected panel uses different numbering. [Parsed label extraction](../app/src/main/java/com/patchgraph/ai/GraphJsonParser.kt#L91) · [Form population](../app/src/main/java/com/patchgraph/ui/lookup/LookupScreen.kt#L141)

### R2-08 · Verify the exact APK and offline runtime

- **Observable behavior.** The submission APK omits `android.permission.INTERNET`. The full demo runs with airplane mode on and Wi-Fi off. Hosted AI credits are for development only. The APK and runtime workflow contain no hosted AI credentials and require no hosted service or credits.
- **Failure behavior.** An APK that requests `INTERNET`, requires an online setup or credential to complete the demo, or differs from the rehearsed artifact fails submission verification.
- **Acceptance evidence.** Record the submission commit, APK filename, package/version, and SHA-256. Retain a permission dump from that exact APK and a complete phone rehearsal. Review the APK inputs and demo setup for embedded credentials or runtime service dependencies. [Manifest removal rule](../app/src/main/AndroidManifest.xml#L5) · [Offline verification guide](DEVICE_SETUP.md#2-offline-verification)

### R2-09 · Benchmark lookup time

- **Observable behavior.** Treat the submitted **50% reduction in median lookup time** versus manual tracing as a benchmark target. Time at least 10 paired lookups on the same panel, starting when the destination is given and ending when the technician identifies the correct physical socket. Alternate which method goes first. Compute `(manual median - PatchGraph median) / manual median` and record wrong-port attempts for both methods.
- **Failure behavior.** If the benchmark is missing, inconclusive, or below target, the video and deck describe 50% as a target and report any actual result with its trial count and conditions.
- **Acceptance evidence.** Keep the per-trial times, error counts, method order, both medians, and calculated reduction. [Submitted benchmark target](../README.md#offline-demo--evaluation-checklist)

## Open verification record

| Item | Status |
| --- | --- |
| Demo handset, Android version, orientation, and working distance | Open until the phone run |
| Physical panel, grid layout, and two destination-to-port pairs | Open until fixture selection and socket check |
| Demo speech locale, installed offline pack, and whether voice appears in the video | Open until the handset voice check |
| LiteRT-LM model, backend, and whether inference appears in the submission claims | Open. The baseline demo can use manual input or the model-free parser. |
| Exact submission APK, source commit, package/version, and SHA-256 | Open until final build and rehearsal |
| Actual tap count, alignment trials, expiry, reacquisition, and benchmark results | Pending. Record observations and timings during verification against the draft targets above. |

Scope after Round 2 includes multi-panel recognition, arbitrary panel layouts, broader handset and locale support, model provisioning and accelerator tuning, and export or import enhancements. [Round 2 task sequence](ROUND2_TASKS.md)
