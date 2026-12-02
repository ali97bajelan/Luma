# Luma pop-up app tour specification

Draft for review · 2 December 2026  
[Implementation plan](../plans/2026-12-02-pop-up-app-tour.md) · [Task board](../../POP_UP_APP_TOUR_TASKS.md)

## Goal

Help a first-time user locate three things on the real Today screen: where to start, where to capture something, and where to find it again. Give them a direct, optional path to their first Mood check-in. The current full-screen tour owns eligibility, saved progress, replay and dismissal. This proposal replaces its presentation and shortens its lessons. [First-run tour baseline](2026-12-01-app-tour-design.md)

## Presentation choice

Use a **guided pop-up with a spotlight** on one real control at a time. Seeing each control in context helps users recognize it after the tour. A centered dialog provides a reliable fallback when the target is clipped or the copy needs more room. A cross-screen walkthrough could teach by taking users to more destinations, but would add navigation and restoration work and make it harder to leave from a predictable place. The first release keeps all three steps on Today.

## Walkthrough

| Step | Spotlight | Draft English copy | Actions |
| --- | --- | --- | --- |
| 1 · PLAN | Today tab | **Start with Today.** “Open Today to see what’s planned for the day.” Mention tasks, habits or Focus only when available. On first run, add “Find this tour again in More → Settings.” | Continue |
| 2 · CAPTURE | Today’s Mood check-in button, or Save a memory if Mood is unavailable | **Capture a moment.** “Use Mood check-in to record how you feel.” For the memory target, use “Use Save a memory to write down a moment you want to keep.” If neither action is available, use an unanchored card explaining that saved entries appear in Timeline. | Continue · Back |
| 3 · REVIEW | Timeline tab | **Find what you saved.** “Open Timeline to browse your entries by day.” | First run: Try a mood check-in · Go to Today · Back. Replay: Done · Back. |

Show localized **Step 1 of 3** progress and a visible **Skip tour** (first run) or **Close tour** (replay) at every step. Use existing feature-name resources in whole localized sentences. If Mood capture is unavailable or currently blocked, **Go to Today** is the primary finish action. The spotlight is visual guidance. While it is visible, the card is the interaction surface and taps on the spotlight or scrim neither activate the app behind it nor dismiss the tour.

## Entry, exit and interruption

- Offer the tour on an eligible ordinary first launch once Today is safe to display. Resume unfinished automatic progress at its saved step on a later eligible launch. Existing installations can open the tour from **More → Settings → App tour**. Keep the current install eligibility and storage format, including valid skipped and completed decisions.
- For replay, open a temporary Today entry and start at step 1. Done, Close and Android Back on step 1 return to the exact Settings entry. Restore an in-progress replay when Android restores its task. Replay leaves automatic progress untouched. Reopening replay after closing starts at step 1.
- Continue and Back traverse steps inside one tour session. Android Back works like the card’s Back on steps 2 and 3, and like Skip or Close on step 1. First-run Skip and Go to Today reveal the existing Today entry. Try a mood check-in records completion, removes the overlay and opens the real guarded editor once. Normal save and cancel behavior applies. A late lock or protected Focus change wins over the handoff.
- Widget, reminder and other explicit destination requests, app lock, recovery, capture and protected Focus retain priority. Cancel an active tour before handling a competing request. If replay is displaced, remove its temporary entry before dispatching the request. Preserve the latest accepted automatic progress. Normal backgrounding and rotation preserve the active session.

## Visual and accessibility contract

- Show a warm-paper or obsidian card over the live screen. Use the shared high container surface, large shape, typography, buttons and spacing. Use theme scrim and a padded, rounded spotlight with a visible outline around the target. No extra art or icon is needed. [Luma design checklist](../../luma-redesign/ui-consistency-checklist.md)
- Place the card on the first side that fits above or below the target, preferring below. Cap its width at the shared 600 dp reading width and honor safe insets and page gutters. If the current target is missing, clipped, or overlaps every valid placement, immediately show the same card centered without a spotlight. Keep the card scrollable within the safe area, allow actions to stack and wrap, and avoid moving the underlying Today list or repeatedly shifting the card on the same step.
- Expose a modal pane to accessibility and keep TalkBack and keyboard traversal within it. Announce the localized progress and heading once per step change. Put primary, secondary and exit actions in visual reading order after the lesson. Return focus to the replay row when leaving to Settings. Maintain 48 dp touch targets and usable layouts in English, French and Persian RTL at 320 dp and 2.0 font scale, and on wider windows. Use offline resources, respect disabled motion and support Light, Dark and both System appearances.

## Acceptance criteria

| ID | Observable result |
| --- | --- |
| POP-01 | Eligible launch shows the overlay above the live Today screen. Updated installs with no saved tour state reach Today normally. Existing terminal decisions suppress automatic display. |
| POP-02 | Continue and Back show the correct control, copy and progress. Missing and clipped anchors produce a readable centered card. Outside taps and background keyboard/accessibility actions cannot change the underlying screen. |
| POP-03 | Skip and Go to Today reveal Today and suppress future automatic entry. The Mood action opens exactly one real editor. Cancel returns to Today and Save creates one entry discoverable in Timeline. Unavailable Mood capture has a working Today exit. |
| POP-04 | Settings replay restores at the active step when the task is recreated, returns to the same Settings entry on exit, starts at step 1 when reopened, and makes zero first-run progress writes. |
| POP-05 | Automatic resume restores the accepted step. An explicit launch, lock or protected Focus flow supersedes the tour, including during a transition. Its handler runs once. |
| POP-06 | At 320 dp and 2.0 font scale and on a wide window, content and actions stay reachable. TalkBack, keyboard, RTL, localized copy, offline mode and Light/Dark/System pass the device matrix. |
