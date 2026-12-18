# PatchGraph design spec

## Overview

Targeted Live Locate is a field tool for finding one saved socket by destination. Its character is calm, exact and practical. The live camera is the primary visual, the target identity is secondary, and diagnostics are available on demand. The design adapts the camera-first hierarchy and restrained controls of the supplied Dewline reference by Made Good Designs.

This is a proposed visual specification for the existing Compose screen. The implementation baseline is `bfe20ff` and the Round 2 requirements R2-03 through R2-05. The existing navigation, stored records, camera session, tracking thresholds, projection coordinates and touch geometry are authoritative.

## Colors and typography

Use `PatchGraphTheme` and its existing Material 3 roles. Charcoal background and surface roles support the camera with quiet chrome. `onSurface` and `onSurfaceVariant` serve primary and supporting text. Existing `LockCyan` / `primary` identifies the selected socket and confirmed lock. Connection status colors belong to the reference view and port matrix.

| Role | Compose size |
| --- | --- |
| Port number | `headlineSmall`, 22sp, medium or semibold |
| Destination | `titleMedium`, 16sp, wrap |
| Panel/location and tracking message | `bodyMedium`, 13sp, 18sp line height |
| Socket-side label | 12sp, medium, using the stored port label |
| HUD data | Existing monospace label styles |

Keep the system font scalable. Text and controls use at least 4.5:1 text contrast and 3:1 graphical contrast where applicable. All status meanings have readable text.

## Layout

Use the existing `Scaffold` with system insets and a compact `TopAppBar` containing Back, Live locate and the HUD toggle.

- Start-align the compact header. Stack port number, destination, optional muted panel/location and one tracking status with 4dp internal gaps, 8dp vertical padding and 16dp side margins.
- Give `BoxWithConstraints` the remaining height using `Modifier.weight(1f)`. With HUD off in normal portrait, its container occupies at least 60% of the usable viewport between system bars. Preserve `PreviewView.ScaleType.FIT_CENTER` and the existing aspect-fit overlay canvas in the same coordinate space.
- Keep `Show reference` below the preview as an existing Material 3 outlined button with a minimum 48dp touch target and 8dp separation. In reference mode, place `Resume camera` above the labeled reference where it remains reachable.
- Keep the existing HUD below the live preview when enabled. Bound its visible height to 128dp and allow internal scrolling. Hide telemetry and the panel-wide legend and matrix in normal targeted live mode. Retain the reference and panel-wide views.
- Wrap long destinations. Keep the port number and status visible while the bounded destination/context area scrolls if necessary. Compact and medium windows remain single-pane. Expanded and large windows may use extra width beside the aspect-fit preview for supporting information, with 24dp margins and readable text widths around 420dp. Keep the existing Back navigation and action reachability.

## Locked indicator

Render the existing selected-port projection with four cyan corner brackets using Compose `Canvas`. The corners trace the inside of the existing projected rectangle. Use a 2dp stroke and arms up to 8dp long, limited to one quarter of the shorter projected side. A 1dp dark keyline behind the cyan may improve visibility against bright camera content.

Keep the socket interior transparent and its center unobscured. Place the actual port label in a small charcoal-backed label 4dp beside the rectangle, preferring above it and selecting a safe adjacent position when near an edge. Keep the label within the visible camera canvas and clear of neighboring socket centers. If no safe label position exists, the persistent header supplies the port number.

Draw the live brackets and local label only for the selected port while its current-session lock and existing projection are valid. Clear both on rejection, loss, expiry or exit in accordance with R2-04 and R2-05. Preserve the original projection and tap bounds. Motion follows the live projection, without cosmetic fade-out that could prolong a stale indicator.

## States

| State | Header feedback | Preview and action |
| --- | --- | --- |
| Searching | Searching - Aim at the panel | Live image with no indicator. Show reference is available. |
| Locked | Locked | One bracketed socket and its label. Show reference remains available. |
| Tracking lost | Tracking lost - Point back at the panel | Live image with the brackets and label cleared. Keep the selected port visible. |
| Reference | Reference view | Labeled saved photo or panel blueprint. Resume camera when available. |
| Unavailable | Target port unavailable, Camera permission required, or Reference assets missing or unusable | Retain known port details and available reference. Camera unavailable is disabled until recovery is possible. |

Keep the existing loading message while the target loads. Use a polite accessibility live region for tracking-state changes and preserve meaningful names and focus for interactive controls.

## Screenshot acceptance

Run on the Samsung SM-A556E using the final candidate APK in airplane mode with Wi-Fi off. Record APK hash, display settings and fixture conditions.

- Capture normal portrait HUD-off and HUD-on Live Locate. Measure preview-container height against the usable viewport. Verify the 60% minimum with HUD off and diagnostics outside the camera image.
- Capture a long destination at default and 1.3x system font size. Verify that the port, tracking status and actions stay visible, all destination text is reachable, and text and controls do not overlap.
- Capture locked ports 02 and 12 on the calibrated fixture. Brackets enclose the intended socket and exclude adjacent centers. The actual socket center remains visible and the side label is readable.
- Record Searching, Locked, Tracking lost during cover/uncover, Reference, missing-target, missing-reference and camera-denied states. The same selected port remains visible where known. Measure expiry within 500 ms of the last valid frame during a stall and same-port reacquisition within 2 seconds of the panel returning steadily to view, per R2-05. Retain the ten alternating lookup results required by R2-04.
- Acceptance remains pending on the Samsung and physical panel. The prior UI verification in [ROUND2_TASKS.md](docs/ROUND2_TASKS.md) used an emulator and synthetic fixture, measuring 68.0% preview height normally and 64.8% at 1.3x text with a long destination. Those results describe the existing filled-rectangle UI. The proposed corner brackets require their own screenshots.
