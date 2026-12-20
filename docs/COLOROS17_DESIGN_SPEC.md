# PatchGraph — ColorOS 17 / Android 17 "Living Flow" Design Spec

> **Scope:** Authoritative visual and component specification for Phases 1–5 of the PatchGraph Jetpack Compose (Material 3) UI redesign.
> **Target Environment:** Dark-mode OLED field tool for dim server rooms (live test device: OnePlus 12R via USB debugging; offline only — zero `INTERNET` permission).
> **Baseline:** Complements [design.md](../design.md) (Targeted Live Locate R2-03 through R2-05). Where live AR accuracy and visual polish conflict, **`design.md` and Do-Not-Break contracts win.**

---

## 1. Design Language Summary

PatchGraph adapts **ColorOS 17 / OxygenOS 17 "Living Flow Design"** (powered by the Luminous Rendering Engine's unified layering model) alongside **Android 17 / Material 3 Expressive** patterns into a calm, high-glare-free OLED field interface:

1. **Surfaces & Depth (OLED-Safe Luminous Layering)**
   - Deep obsidian-charcoal base (`#0B0E11`) keeps OLED pixels near-off in dim server rooms while preventing harsh `#000000` halation/smearing on white text.
   - Four subtle tonal elevation steps replace heavy neon borders.
   - Soft **luminous top/edge hairlines** (`1.dp` low-opacity white/slate stroke) convey glass depth without real-time `RenderEffect` blur over live CameraX `PreviewView` streams (avoiding frame-rate drops and GPU contention with ORB tracking).
   - Over-camera overlays use crisp **translucent charcoal scrims** (`82%–90%` alpha) rather than live blur, satisfying Android 17's graceful-fallback and contrast rules by default.
   - Never apply backdrop blur or glow shadows to the live AR lock brackets or port label.

2. **Geometry & Layout (Continuous Curves & Pill Ergonomics)**
   - Generous rounded corners echo ColorOS 17 squircle/continuous-curvature aesthetics: `24.dp` sheets/dialogs, `20.dp` primary cards, `16.dp` inputs/sub-cards/port tiles, `12.dp` compact badges, and `999.dp` (`CircleShape`) pills/chips/floating action buttons.
   - Consistent `16.dp` compact margins (`24.dp` expanded) and comfortable `48.dp+` minimum touch targets for one-handed or gloved rack work.
   - Compose BOM note: current project uses `2024.11.00` (standard `material3`). Achieve continuous/expressive feel with standard `RoundedCornerShape` + `spring(...)` animations without introducing alpha `MaterialExpressiveTheme` dependencies unless explicitly upgraded later.

3. **Typography & Hierarchy (Editorial Calm + Tabular Readouts)**
   - Sentence-case headers and labels across **all four screens** (retiring mixed ALL-CAPS chrome on `HomeScreen`, `OnboardScreen`, and panel-wide `WorkspaceScreen`).
   - Clear weight contrast between display/headline titles and quiet metadata.
   - Tabular/monospace numerals (`fontFeatureSettings = "tnum"` on numeric headers, `FontFamily.Monospace` for telemetry, latency, cable tags, and badge codes) prevent jitter during live updates.
   - All text scales cleanly at `1.3x` system font size with wrapping instead of silent clipping.

4. **Color Discipline**
   - Neutral dark canvas dominates 90%+ of screen area.
   - **`LockCyan` (`#00E5FF`) is reserved strictly for:** active AR lock indicator, primary CTA buttons (`Onboard panel`, `Locate in camera`, capture trigger), active focus rings, and selected HUD/filter states.
   - Remove decorative cyan borders/tints from secondary chrome (app bar titles, inactive icons, section headers, list card icons).
   - Semantic colors (`StatusActiveGreen`, `StatusPendingAmber`, `StatusFaultyRed`, `StatusUnmappedGray`) convey connection/log status *always paired with readable text* (never color alone).

5. **Motion & Physics (Safe Boundaries)**
   - **Permitted (Spring / Living Flow):**
     - Tactile press compression (`scale = 0.97f`) on primary cards, CTAs, and chips via `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)`.
     - Disclosure expansion (`LookupScreen` sections), HUD slide/expand, and filter chip selection color/border transitions via `spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)`.
     - Subtle spatial transitions on non-camera sheets and dialogs.
   - **Strictly Forbidden (AR / `design.md` Rule):**
     - **NO fade-out, spring lag, alpha ramp, or shape morphing** on `drawTargetPortIndicator`, `PortOverlayCanvas` lock state, or tracking status clearing. Live AR lock appears and clears instantaneously with `LiveAlignmentSession`.

---

## 2. Color Token Table (`ui/theme/Color.kt` + `Theme.kt`)

All **existing symbol names in `Color.kt` are retained verbatim** so existing imports and `TargetPortIndicatorTest` stay green. Hardcoded hex values in `Theme.kt` move into `Color.kt`.

| Token (`Color.kt`) | Hex / Alpha | Material 3 Role (`Theme.kt`) | Usage |
| --- | --- | --- | --- |
| `CharcoalBackground` | `#FF0B0E11` | `background` | Root OLED scaffold canvas (matches `colors.xml` / `themes.xml`) |
| `CharcoalSurface` | `#FF11161C` | `surface`, `surfaceContainerLowest` | Top app bars, bottom chrome, reference canvas backing |
| `CharcoalSurfaceElevated` | `#FF181F27` | `surfaceVariant`, `surfaceContainer` | Primary cards (`PanelCard`, `SearchHitCard`), text field fills |
| `CharcoalSurfaceHigh` | `#FF202934` | `surfaceContainerHigh` | Elevated sub-cards, disclosures, secondary buttons, tiles |
| `CharcoalSurfaceHighest` | `#FF293442` | `surfaceContainerHighest` *(new)* | Pressed/selected neutral containers, dialog controls |
| `CharcoalOutline` | `#FF303B4A` | `outline` | Interactive input borders, button outlines |
| `CharcoalOutlineSubtle` | `#1FFFFFFF` *(12% white)* | `outlineVariant` *(new)* | Luminous 1dp glass hairline on cards, HUD, and overlay pills |
| `GlassScrimDark` | `#D10B0E11` *(82% bg)* | Custom scrim *(new)* | Translucent pills/chips floating over live CameraX preview |
| `GlassScrimHeavy` | `#E60B0E11` *(90% bg)* | Custom scrim *(new)* | `TelemetryHudCard`, processing scrim, port-label backing |
| `TextPrimary` | `#FFF1F5F9` | `onBackground`, `onSurface` | Primary titles, destinations, active values (>15:1 on bg) |
| `TextSecondary` | `#FF9AA8B8` | `onSurfaceVariant` | Supporting metadata, labels, inactive icons (~7.2:1 on bg) |
| `TextTertiary` | `#FF6E7D8E` | Custom muted *(new)* | Placeholder hints, timestamps, disabled metadata (~4.5:1 on bg) |
| `LockCyan` | `#FF00E5FF` | `primary` | AR lock brackets, primary CTAs, focus rings, selected states |
| `OnLockCyan` | `#FF002026` *(moved from Theme.kt)* | `onPrimary` | Text/icons on solid `LockCyan` buttons/FAB |
| `LockCyanContainer` | `#FF063B43` *(refined from `004F58`)* | `primaryContainer` | Selected filter chip/toggle pill fill |
| `OnLockCyanContainer` | `#FF7AF0FF` *(new)* | `onPrimaryContainer` | Crisp high-contrast text on `primaryContainer` |
| `StatusActiveGreen` | `#FF00E676` | `secondary` | Active port status, resolved logs, healthy lock indicator |
| `OnStatusActiveGreen` | `#FF00210E` *(moved from Theme.kt)* | `onSecondary` | Text/icons on solid green fills |
| `StatusActiveContainer` | `#FF092E1C` *(new)* | `secondaryContainer` | Active status badge background |
| `StatusPendingAmber` | `#FFFFB300` | `tertiary` | Maintenance pending, open notes, OCR hints, degraded warning |
| `OnStatusPendingAmber` | `#FF261900` *(moved from Theme.kt)* | `onTertiary` | Text/icons on solid amber fills |
| `StatusPendingContainer` | `#FF332606` *(new)* | `tertiaryContainer` | Pending status badge background |
| `StatusFaultyRed` | `#FFFF5252` | `error` | Faulty port status, recording stop, permission/capture error |
| `OnStatusFaultyRed` | `#FF2E0000` *(moved from Theme.kt)* | `onError` | Text/icons on solid red fills |
| `StatusFaultyContainer` | `#FF361214` *(new)* | `errorContainer` | Faulty badge / error alert background |
| `StatusUnmappedGray` | `#FF6E7B8B` | Custom semantic | Unmapped / unassigned port status |
| `StatusUnmappedContainer` | `#FF1F2730` *(new)* | Custom semantic | Unmapped badge background |

### Status Helpers (keep existing + add sentence-case helper)
- Keep `statusColor(status: String?): Color` unchanged.
- Keep `statusLabel(status: String?): String` unchanged for any caller expecting uppercase codes.
- Add `statusDisplayLabel(status: String?): String` returning `"Active"`, `"Maintenance pending"`, `"Faulty"`, `"Unmapped"`.
- Add `statusContainerColor(status: String?): Color` returning the matching tonal container token above (avoiding scattered `copy(alpha = 0.16f/0.22f)` calls).

---

## 3. Typography Scale (`ui/theme/Type.kt`)

Fills all missing Material 3 roles currently falling back to framework defaults. System font scaling remains enabled.

| Role | Family | Weight | Size | Line Height | Letter Spacing | Primary Use |
| --- | --- | --- | --- | --- | --- | --- |
| `headlineLarge` *(new)* | SansSerif (`tnum`) | SemiBold | `36.sp` | `42.sp` | `-0.5.sp` | `LookupScreen` hero port number (replaces inline `40.sp`) |
| `headlineSmall` *(aligned)* | SansSerif (`tnum`) | SemiBold | `22.sp` | `28.sp` | `-0.2.sp` | Live Locate port number (matches `design.md`), screen hero |
| `titleLarge` *(new)* | SansSerif | SemiBold | `19.sp` | `26.sp` | `0.sp` | `LookupScreen` destination, compact short-window port title |
| `titleMedium` | SansSerif | SemiBold | `16.sp` | `22.sp` | `0.1.sp` | Card titles, destinations, disclosure headers, app bar titles |
| `titleSmall` *(new)* | SansSerif | Medium | `14.sp` | `20.sp` | `0.1.sp` | Subsection headers, button labels, tile port labels |
| `bodyLarge` | SansSerif | Normal | `15.sp` | `22.sp` | `0.15.sp` | Input text, primary descriptions |
| `bodyMedium` | SansSerif | Normal | `13.sp` | `18.sp` | `0.15.sp` | Metadata, tracking status, panel/location, notes |
| `bodySmall` *(new)* | SansSerif | Normal | `12.sp` | `16.sp` | `0.2.sp` | Secondary captions, legend text |
| `labelLarge` *(new)* | SansSerif | Medium | `14.sp` | `20.sp` | `0.1.sp` | Filled/outlined button text, FAB label |
| `labelMedium` | Monospace (`tnum`) | Medium | `12.sp` | `16.sp` | `0.4.sp` | Telemetry headers, cable tags, socket-side labels |
| `labelSmall` | Monospace (`tnum`) | Medium | `11.sp` | `14.sp` | `0.3.sp` | HUD key-value data, compact status badges |

> **Accessibility Floor:** Never render UI text below `11.sp` outside legacy camera canvas draw tests. In `OnboardScreen` Quick-Grid canvas, raise port labels to `11.sp`+ with a dark backing pill.

---

## 4. Shape, Spacing & Touch Tokens (`ui/theme/Shape.kt` & `Spacing.kt`)

### Shapes (`PatchGraphShapes`)
| Role | Radius | Usage |
| --- | --- | --- |
| `extraSmall` | `6.dp` | Tiny indicator tags |
| `small` | `12.dp` | Status badges, overlay port labels, snackbar |
| `medium` | `16.dp` | Inputs (`OutlinedTextField`), `PortTile`, `MaintenanceLogCard`, HUD card |
| `large` | `20.dp` | `PanelCard`, `SearchHitCard`, camera preview container, grouped surface panels |
| `extraLarge` | `24.dp` | `AlertDialog`, modal sheets, expanded side panes |
| `Pill` (`CircleShape`) | `999.dp` | Buttons, FAB, `FilterChip`, `HudToggleChip`, `OverlayStatusPill` |

### Spacing (`PatchGraphSpacing`)
- `xs = 4.dp` (internal title/subtitle stack, tight badge icon gap)
- `sm = 8.dp` (chip gaps, compact vertical spacing, preview-to-button gap)
- `md = 12.dp` (card list gap, inner card spacing)
- `lg = 16.dp` (compact horizontal screen margin, standard card padding)
- `xl = 24.dp` (expanded-window margin, empty state padding, dialog padding)
- **Touch targets:** All clickable buttons, chips, icon buttons, disclosures, and card rows enforce **`48.dp` minimum height** (`52.dp` for primary CTAs).

### Hairline Border Standard
- Inactive cards / grouped surfaces: `BorderStroke(1.dp, CharcoalOutlineSubtle)`
- Selected / locked / active element: `BorderStroke(1.dp, LockCyan)` (or `1.5.dp` on highlighted `PortTile`)
- Live camera pills / HUD: `BorderStroke(1.dp, CharcoalOutlineSubtle)` on `GlassScrimDark` / `GlassScrimHeavy` (cyan border only when locked/active)

---

## 5. Shared Component Blueprints (`ui/components/`)

1. **`TelemetryHudCard`** ([TelemetryHud.kt](file:///C:/Users/tarun/Documents/My%20Projects/PatchGraph/app/src/main/java/com/patchgraph/ui/components/TelemetryHud.kt))
   - **Contract:** Keep `data class VisionTelemetryState` in this exact file/package (`AppContainer.kt` imports it).
   - **Visual:** `Surface` with `GlassScrimHeavy`, `RoundedCornerShape(16.dp)`, `1.dp` `CharcoalOutlineSubtle` hairline (cyan only when `visionState.isLocked`).
   - **Layout:** Replace cramped single-line left/right rows with a clean header row (`"Diagnostics · Offline"` + subtle mode pill) + 2-column wrapping metric grid (`FlowRow` or paired `Column`s with `Modifier.weight(1f)`) so long SLM model names never collide at `1.3x` font scale.
   - **Color Fix:** Telemetry values use `TextPrimary` (or `StatusActiveGreen` when locked); reserve `StatusPendingAmber` strictly for fallback/uninitialized states. Drop `"INTERNET: REMOVED"` marketing banner in favor of `"Offline"` badge.
   - **Scroll Support:** Accept optional `maxHeight: Dp = Dp.Unspecified` modifier cleanly so `WorkspaceScreen` doesn't duplicate `.heightIn(max = ...).verticalScroll(...)`.

2. **`StatusBadge`** *(new: `ui/components/StatusBadge.kt`)*
   - Pill-shaped `Surface` (`CircleShape`), tonal container color from `statusContainerColor(status)`, `1.dp` hairline matching `statusColor.copy(alpha = 0.45f)`, small `6.dp` colored dot or icon + `statusDisplayLabel(status)` in `labelSmall`. Always pairs shape/icon + text for color-blind safety.

3. **`OverlayStatusPill`** *(new: `ui/components/OverlayStatusPill.kt`)*
   - Floating pill (`GlassScrimDark`, `CircleShape`, `1.dp` `CharcoalOutlineSubtle` or `LockCyan` when active) used over CameraX previews in `OnboardScreen` and non-targeted `WorkspaceScreen` (and `"Reference photo"` / `"Panel blueprint"` badge).

4. **`HudToggleChip`** *(new: `ui/components/HudToggleChip.kt`)*
   - Single reusable `FilterChip` (pill shape, `Speed` icon, `HUD` label, `48.dp` min tap target) shared by `HomeScreen` and `WorkspaceScreen`.

5. **`SectionHeader`** *(new: `ui/components/SectionHeader.kt`)*
   - Quiet sentence-case header (`titleSmall`, `TextSecondary`) with optional trailing count badge (`tnum`) and action slot — replaces ALL-CAPS `REGISTERED PATCH PANELS (N)` / `PORT MATRIX (N)` headers.

6. **`PatchGraphDefaults`** *(new: `ui/components/PatchGraphDefaults.kt`)*
   - Centralized `textFieldColors(accent = LockCyan)`, `filterChipColors(accent = LockCyan)`, `primaryButtonColors()`, `secondaryButtonColors()`, and `pressScaleModifier(...)` (subtle Living Flow `0.97f` spring press feedback for non-AR buttons/cards).

7. **`EmptyStateView`** *(new: `ui/components/EmptyStateView.kt`)*
   - Centered icon container (soft tonal circle/squircle), concise title (`titleMedium`), helpful caption (`bodyMedium`, `TextSecondary`), and optional CTA pill button (used for 0 registered panels, 0 search hits, missing assets).

---

## 6. Screen-by-Screen Redesign Notes

### A. `HomeScreen.kt`
- **Visual Direction:** Quiet editorial top bar (`PatchGraph` in `TextPrimary`, subtle `"Offline index · <backend>"` pill/subtitle in `TextSecondary`), `HudToggleChip`, and rounded export `IconButton` (no neon cyan title/search icons).
- **Search & Filters:** Rounded pill search bar (`CircleShape` or `16.dp`, `CharcoalSurfaceElevated`, subtle hairline, cyan focus ring only while focused); horizontally scrolling pill `FilterChip`s with sentence-case labels (`"All racks"`, `"Pending"`, `"Faulty"`, `"Open notes"`).
- **Cards:** `PanelCard` uses `20.dp` rounded container, `1.dp` `CharcoalOutlineSubtle`, neutral icon container with subtle cyan tint only on icon, chevron instead of ALL-CAPS `"OPEN"`. `SearchHitCard` uses neutral container + `StatusBadge` (removing loud amber/red full-card borders).
- **FAB & Empty State:** Pill-shaped `ExtendedFloatingActionButton` (`"Onboard panel"`, `LockCyan` fill, `OnLockCyan` content). Show `EmptyStateView` when `panels.isEmpty()`.
- **Do-Not-Break:** Keep `observePanels()`, 100 ms debounced `searchRepository.search()`, `panelExportManager` JSON/ZIP `FileProvider` intents, and all 3 navigation callbacks.

### B. `LookupScreen.kt`
- **Visual Direction:** Preserves the already-clean Dewline-inspired hierarchy, upgraded with `PatchGraphShapes`, `headlineLarge` (`36.sp` tabular) port hero, tonal `StatusBadge` beside cable tag in `Connection details`, and quiet pill-shaped `Locate in camera` primary CTA (`LockCyan`).
- **Offline Command Card:** Single grouped `CharcoalSurfaceElevated` card (`20.dp` radius, hairline border). Clean dictating/stop pill button, subtle `LinearProgressIndicator` or inline status during `parsePortCommand`, and reduced border noise inside the card.
- **Disclosures & Logs:** Tonal `20.dp` disclosure headers with smooth `AnimatedVisibility` + non-bouncy spring expansion; `MaintenanceLogCard` with `16.dp` radius, hairline border, and `48.dp` checkbox target.
- **Do-Not-Break:** Keep `OfflineVoiceCapture` Main-thread creation and `DisposableEffect` cleanup, `RECORD_AUDIO` permission launcher, `patchSlmEngine.parsePortCommand` + `GraphJsonParser.mismatchedPort(...)` guard, `LaunchedEffect(portDetail?.port?.portId, portDetail?.connection?.updatedAt)` form sync, `LaunchedEffect(voiceState.partialTranscript)` sync, and `notesExpanded = true` when a maintenance note is parsed.

### C. `OnboardScreen.kt`
- **Capture Phase:** Add `imePadding()` and collapsible/compact metadata fields (or scrollable capture sheet) so opening the keyboard never crushes the CameraX preview. Replace debug `"LIVE CAMERAX • FRAMES $n"` text with a calm `OverlayStatusPill` (`"Ready to capture"` — frame count only when `hudEnabled` or subtle diagnostic). Keep `20.dp` rounded camera container and `52.dp` pill CTA (`"Capture & open grid"`).
- **Quick-Grid Editor Phase:** Clean pill header summary, `OverlayStatusPill` for OCR hint toggle, and **dark backing pills (`GlassScrimHeavy`) behind canvas port labels and amber OCR hints** raised to readable contrast. Group rows/cols chips + sliders inside a single elevated `20.dp` settings card with `48.dp` touch targets and spring-smoothed slider labels.
- **Do-Not-Break:** Keep `ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY`, `rotateAndDownscale(maxEdgePx = 1024)`, `orbFeatures.release()` in `finally`, OCR `CancellationException` rethrow, `ContentScale.FillBounds` paired with normalized `detectTapGestures` hit-testing (do **not** change `ContentScale` without updating tap math in lockstep), and tap-to-rename `AlertDialog`.
- *Decision:* Confirmed: changing grid sliders/chips preserves custom renamed port labels by index.

### D. `WorkspaceScreen.kt`
- **Targeted Live Locate Mode (`targetPortId != null`):**
  - Strictly follows [design.md](../design.md): calm `TopAppBar` (`"Live locate"`, Back, `HudToggleChip`), start-aligned compact header (`Port XX`, wrapping destination, muted panel/location, polite-live-region tracking status), `BoxWithConstraints` preview container occupying `>= 60%` usable viewport with HUD off, `20.dp` rounded preview corners, `TelemetryHudCard` below preview bounded to `128.dp`, and `48.dp` pill `OutlinedButton` (`"Show reference"` / `"Resume camera"`).
  - Add expanded-window (`screenWidthDp >= 840`) two-pane layout beside the aspect-fit preview with `24.dp` margins and ~`420.dp` supporting pane, per `design.md`.
- **Panel-Wide Mode (`targetPortId == null`):**
  - Replace hardcoded `210.dp` preview height with responsive height (e.g., `heightIn(min = 240.dp, max = 320.dp)` or aspect-guided), use `OverlayStatusPill` for tracking state, align `StatusLegendRow` labels with `statusDisplayLabel` + shape/icon markers, and upgrade `PortTile` to `16.dp` radius with `12.dp` padding, luminous hairline, tabular `"P01"` title, `StatusBadge`/dot+icon, and clean hierarchy.
- **Do-Not-Break (Critical):**
  - Keep `PreviewView.ScaleType.FIT_CENTER` and `PortOverlayCanvas` aspect-fit `Box` (`frameAspectRatio > containerAspect`) in the exact same coordinate space.
  - Keep `LiveAlignmentSession` (475 ms frame-time expiry), `analyzerBusy` `AtomicBoolean`, `NonCancellable` native descriptor ref-counting, `match.release()`, `smoothedMat.release()`, and `provider.unbind(...)`.
  - **No fade-out / spring lag** on `drawTargetPortIndicator` or live tracking clear.
  - Keep `testTag("live-locate-preview")`, `LiveRegionMode.Polite`, and exact strings asserted by `MissingTargetPortTest`: `"Target port unavailable"`, `"Camera unavailable"` (disabled), and non-substitution of `"Port 01"`.
  - Keep `internal` signatures tested by `PortOverlayLabelTest`, `TargetPortIndicatorTest`, and `LiveAlignmentSessionTest`.
  - Preserve zero `INTERNET` permission and full offline operation.

---

## 7. Reference Sources

- OPPO ColorOS 17 — *Living Flow Design & Luminous Rendering Engine (Unified Rendering Architecture)*: https://www.oppo.com (search ref: `ColorOS 17 Living Flow Design`)
- OnePlus Community / OxygenOS 17 — *Living Flow Design philosophy & Flexible Feedback*: https://www.oneplus.com
- Cashify — *ColorOS 17 Living Flow, Luminous Effects, Fluid Motion, Flexible Feedback*: https://www.cashify.in
- 91mobiles — *ColorOS 17 tactile interactions & translucent UI highlights*: https://www.91mobiles.com
- Smartprix — *ColorOS 16/17 frosted glass & rounded card aesthetics*: https://www.smartprix.com
- 9to5Google — *Android 17 translucent blur & dynamic tinted glass surfaces*: https://9to5google.com
- GadgetHacks — *Android 17 live blur in sheets, menus, and transitions*: https://www.gadgethacks.com
- Material Design 3 — *Material 3 Expressive (physics/springs, emphasized typography, expanded shapes)*: https://m3.material.io
- Android Developers — *Jetpack Compose Material 3 Adaptive & Expressive guidance*: https://developer.android.com
