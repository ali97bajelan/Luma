# Luma pop-up app tour tasks

Proposed · 2 December 2026  
[Specification](superpowers/specs/2026-12-02-pop-up-app-tour-design.md) · [Implementation plan](superpowers/plans/2026-12-02-pop-up-app-tour.md)

| ID | Priority | Status | Owner | Deliverable and completion evidence | Depends on |
| --- | --- | --- | --- | --- | --- |
| POP-I01 | P0 | Complete | Android | One saved shell session, guarded activation, replay return and interruption handling. Existing repository and targeted replay/interruption tests pass. | Spec review |
| POP-I02 | P0 | Complete | Android, design | Measured anchors, inset-aware spotlight and centered fallback with modal focus and touch blocking. Placement and Compose regression coverage added; `./gradlew check` passes. | POP-I01 |
| POP-I03 | P0 | Complete | Android, localization | Three short EN/FR/FA lessons, capability fallbacks and all exits. Compose coverage added for fallback, Back, replay and exactly-once Mood save; `./gradlew check` passes (connected tests not run per request). | POP-I01, POP-I02 |
| POP-Q01 | P0 | Unverified | QA | Record a result and link evidence for each acceptance criterion on the matching QA build. | POP-I01–I03 |

## POP-Q01 device acceptance

Start with the focused checks in the plan. For exploratory app steps, query only matching accessibility nodes and reuse existing stable test tags. Use UI Automator for the launcher and system dialogs. Keep full runner logs with the result record under `docs/validation/`. Capture the anchored light and centered narrow/dark states as explicit visual checkpoints. Each run records build revision, fixture, device, locale, font scale and appearance.

| Criterion | Fixture and check | Status |
| --- | --- | --- |
| POP-01 | Launch a true clean install from the launcher. Update a same-signing pre-tour installation in place. Include empty and seeded history and installations with terminal decisions. | Unverified |
| POP-02 | Use Continue and Back through all three anchors. Resume with the Today capture controls off-screen and verify centered fallback. Try pointer and keyboard actions outside the card and confirm no underlying action runs. | Unverified |
| POP-03 | Start from independent fresh or seeded states for Skip, Go to Today and Mood. Check one editor on rapid repeated taps, Cancel, Save followed by Timeline lookup, and the unavailable-Mood exit. | Unverified |
| POP-04 | Replay from a scrolled Settings entry, recreate on step 2, then exit to that entry. Exercise Done, Close and Android Back at step 1. Reopen at step 1 and confirm zero automatic writes. | Unverified |
| POP-05 | Resume unfinished progress after rotation and eligible cold launcher start. Send a widget or reminder while open and while a step update is pending. Exercise App Lock and protected Focus priority. | Unverified |
| POP-06 | Check English Light, French at 320 dp and 2.0 font scale, Persian RTL at 320 dp and 2.0 font scale in Dark with TalkBack, and a wide window with keyboard traversal. Resolve System in both appearances and include an offline run. | Unverified |

[Previous tour QA baseline](validation/2026-12-01-app-tour-emulator-qa.md) · [QA runbook](qa/README.md)
