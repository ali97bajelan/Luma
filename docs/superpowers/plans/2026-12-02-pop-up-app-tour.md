# Pop-up App Tour Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans to implement the approved plan task by task. Steps use checkboxes for tracking.

**Goal**  
Guide users through Today with three contextual pop-ups and a direct path to their first optional Mood check-in.

**Architecture**  
Render one modal overlay in the app shell above a live Today entry. Keep the current tour repository and launch arbitration, and save an active presentation session on the Today navigation entry. Measure real control bounds in the same Compose root as the overlay.

**Tech stack**  
Kotlin, Jetpack Compose, Material 3, existing Navigation Compose, existing Luma test stack.

**Spec**  
[Pop-up app tour specification](../specs/2026-12-02-pop-up-app-tour-design.md) · [Task board](../../POP_UP_APP_TOUR_TASKS.md)

## Global constraints

- Keep PLAN, CAPTURE and REVIEW storage IDs and eligibility, durability and backup behavior. Use the current launch readiness and protected-flow callbacks.
- Reuse Luma theme roles, components and layout tokens. Use a 600 dp maximum card width and 48 dp minimum touch targets. Support 320 dp at 2.0 font scale, EN/FR/FA, RTL and offline use.
- Preserve existing tour action and step test tags where the same actions and states exist. Keep current editor state, dates, drafts, insets, validation, undo and retry behavior.

## POP-I01 · Move tour session into the shell

**Files:** `ui/LifeOsApp.kt`, `ui/navigation/AppDestinations.kt`, `tour/AppTourNavigation.kt`, `MainActivity.kt`, and `SettingsHubFlowTest.kt`. UI paths are relative to `app/src/main/java/com/luma/lifeos/`. The test lives under `app/src/androidTest/java/com/luma/lifeos/settings/`.

- [x] Run `./gradlew :app:testProductionDebugUnitTest --tests 'com.luma.lifeos.tour.AppTourStateRepositoryTest'` as a compatibility baseline. Start connected checks with the existing replay and explicit-widget precedence methods in `SettingsHubFlowTest`.
- [x] Store active origin and step with the owning Today entry’s saved state and expose a single current session to the overlay renderer. Automatic entry attaches to the current Today entry after the existing readiness and preparation checks. For replay, navigate to a fresh temporary Today entry from Settings using a normal push without primary-tab save/restore options. Mark it as replay-owned, preserve its originating Settings entry on the stack and pop only the owned entry on exit. A restored replay uses its saved step. The repository is authoritative for automatic progress when restoring a task.
- [x] Keep one transition in flight. Apply an accepted automatic step only if its session and entry still own the overlay. Before processing explicit requests or showing protected UI, invalidate the session and unwind a replay-owned entry. Recheck ownership and current gates after a suspended write before routing a Mood handoff. Keep a just-accepted repository result even if the presentation was interrupted. Retire the full-screen tour route once the overlay is wired. Handle stale restored tour routes by returning to a safe existing destination.
- [x] Extend the Settings replay test to assert an active Today underlay, exact Settings return and zero automatic writes. Cover restoration at step 2, and inject a competing explicit request while an automatic transition callback is suspended. Assert the request runs once and the stale transition produces no overlay or editor. Re-run the relevant test methods after wiring.

## POP-I02 · Add spotlight placement and modal card

**Files:** `ui/LifeOsApp.kt`, `MainActivity.kt`, `tour/AppTourNavigation.kt`, `ui/tour/AppTourRoute.kt` (compatibility wrapper for `AppTourOverlay.kt`), `ui/tour/TourPlacement.kt` (new), `ui/navigation/PrimaryNavigationBar.kt`, `ui/today/TodayRoute.kt`, `ui/today/TodayScreen.kt`, `ui/today/TodayCaptureActions.kt`, `ui/settings/SettingsRoute.kt`, `app/src/test/java/com/luma/lifeos/ui/tour/TourPlacementTest.kt`, and `app/src/androidTest/java/com/luma/lifeos/ui/tour/AppTourOverlayTest.kt`.

- [x] Pass optional anchor reporting modifiers to the Today and Timeline tab items and to the two real Today capture buttons. Resolve PLAN to Today, CAPTURE to Mood or Memory by capability, and REVIEW to Timeline. Keep anchor measurements scoped to the owning Today entry. Intersect bounds with the visible viewport and discard bounds from detached, clipped or previous entries.
- [x] Implement `resolveTourPlacement(anchor: Rect?, safeBounds: Rect, cardSize: IntSize, gapPx: Int, layoutDirection: LayoutDirection): TourPlacement` in the new placement file. Return an anchored card offset and spotlight bounds when the card fits below or above. Otherwise return a centered offset with no spotlight. Measure within the safe area before placement, clamp horizontally and round only at layout time. Keep placement stable while the window and target geometry are stable. Reevaluate after window or inset changes. Add focused JVM cases for below, above, edge clamping, missing/clipped anchors and insufficient vertical space.
- [x] Render one in-shell modal with theme scrim, an input-blocking layer and the shared-styled card. Mark the app content outside the modal unavailable to accessibility, clear prior keyboard focus on entry, keep traversal inside the pane, and restore focus on exit. Disable actions during an in-flight transition. Provide a polite step announcement, visible focus and scrollable content. Add a Compose regression for a valid spotlight, a missing-anchor fallback, outside taps and blocked background semantics.

## POP-I03 · Localize lessons and wire the real editor handoff

**Files:** `ui/tour/AppTourOverlay.kt`, `ui/LifeOsApp.kt`, `app/src/main/res/{values,values-fr,values-fa}/strings.xml`, and `SettingsHubFlowTest.kt`.

- [x] Add the approved short copy and progress resources in all three locales. Keep existing feature names, step IDs and action tags. Render optional services and the Mood/Memory fallback using current capabilities.
- [x] Use the existing session transitions for Continue, Back, Skip, Close, Done and Go to Today. The guarded Mood entry point runs after automatic completion and overlay removal; replay stays instructional and releases its session before returning.
- [x] Add Compose coverage for automatic Mood handoff, double-tap, unavailable Mood, replay, Android Back, Skip, cancel-to-Today, and one saved Mood entry in Timeline. Run only `./gradlew check` as requested; connected Compose tests remain unrun and belong to POP-Q01 verification.

## POP-Q01 · Verify on the matching productionDebug QA build

- [ ] Run only the impacted JVM classes and targeted Compose methods first. Use `./gradlew :app:connectedProductionDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class='com.luma.lifeos.settings.SettingsHubFlowTest#METHOD'` with the relevant method in place of `METHOD`. Expand to existing Today, primary navigation and Mood capture tests when their entry points change.
- [ ] Reuse the running emulator and installed `com.luma.lifeos.qa` when revision and device settings match. Use known synthetic fixtures, a true fresh install and a same-signing pre-tour upgrade. Drive app screens through semantics and tags. Use UI Automator for launcher and system surfaces and wait for expected states.
- [ ] Record Pass, Fail or Unverified against POP-01 through POP-06. Keep full logs as artifacts and link the relevant reports. Capture images only at the explicit visual checkpoints or when a failing visual check needs evidence. Include observed differences from the prior tour QA. [Acceptance matrix](../../POP_UP_APP_TOUR_TASKS.md)
