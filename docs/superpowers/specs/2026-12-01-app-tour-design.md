# Luma first-run tour specification

Prepared 2026-12-01 · Proposed v1  
[Implementation plan](../plans/2026-12-01-app-tour.md) · [Task board](../../APP_TOUR_TASKS.md)

## Product goal

Help someone opening Luma for the first time understand what they can do today, make their first real entry if they choose, and know where to find it again. Keep the tour to three short screens. A user who already knows what they want can leave from any screen and get straight to Today.

The tour teaches the current product using the labels people see in the app. Today opens by default. Today offers **Mood check-in** and **Save a memory**. **Quick Capture** is available on Timeline and Review. The primary tabs are Today, Timeline, Calendar, Review and More. More links to Tasks, Habits, Focus and Settings. [Luma app reference](../../LUMA_APP_REFERENCE.md) · [Current route definitions](../../../app/src/main/java/com/luma/lifeos/ui/navigation/AppDestinations.kt)

## Entry and exit

| Situation | Expected behavior |
| --- | --- |
| First ordinary launcher open on an eligible fresh install | Open the tour at step 1 after startup resolves and Today is the safe underlying destination. Show **Skip tour** on every step. |
| User advances or goes back | **Continue** moves forward. Android Back and the page Back control go to the previous step on steps 2 and 3. Android Back on step 1 follows **Skip tour** for automatic entry and **Close tour** for replay. |
| User skips | Close to Today, remember the decision locally, and keep **App tour** available in Settings. The first step says where it can be found later. |
| User finishes | **Go to Today** closes the tour. **Try a mood check-in** closes the tour and opens the current Mood editor from Today. Both record completion. Saving or canceling the editor follows its current behavior and returns to Today. |
| User backgrounds, rotates, or returns after process death | Preserve the current step of the automatic tour, including after force-stop and a normal launcher relaunch. An open replay restores with the navigation stack when Android restores the task. A newly opened replay starts at step 1. |
| Existing install updates to this release | Open the app as usual. The tour is discoverable at **More → Settings → App tour**, including for someone with no records. |
| User replays | Use the same three lessons. **Close tour** is available throughout and **Done** returns to Settings on the last step. Replay leaves the first-run decision alone and uses instructional examples only. |
| Widget, notification, or another explicit destination opens Luma | Handle the requested destination first. If a launch arrives during the tour, leave the tour before resolving that destination through existing app-lock and Focus handling. Preserve unfinished automatic progress for a later ordinary launcher start. |
| App lock, capture, recovery, or a protected Focus flow owns the screen | Defer automatic entry. Quit an open tour if a lock or protected Focus surface takes priority. Regular backgrounding alone only pauses the tour. |

## Screens and draft English copy

Use the shared page header titled **App tour**. Show progress as a localized **Step 1 of 3** and so on. Use the feature name as the label when a row describes a destination. Teaching rows are readable content and have no click affordance. Translation should reuse current feature labels wherever grammar permits.

| Step | Heading and content | Actions |
| --- | --- | --- |
| 1 · Plan | **Make today yours.** “Open Today to see your tasks and habits and start a Focus session.” Supporting path: “Open More for Tasks, Habits and Focus.” On automatic entry only: “You can find this tour later in More → Settings.” | **Continue** and **Skip tour** or **Close tour** |
| 2 · Capture | **Record something about your day.** “In Today, tap Mood check-in and choose how you feel. Tap Save a memory to write down a moment you want to keep.” Supporting path: “On Timeline or Review, tap Quick Capture to add an entry.” | **Continue**, **Back**, and **Skip tour** or **Close tour** |
| 3 · Look back | **Find what you’ve saved.** “Browse saved entries by day in Timeline. Open Calendar for scheduled tasks and saved memories. Use Review to look back on your week as you add entries.” Give Timeline, Calendar and Review distinct readable labels. | Automatic entry offers **Try a mood check-in**, **Go to Today**, **Back** and **Skip tour**. Replay offers **Done**, **Back** and **Close tour**. |

If Mood capture is unavailable when rendering step 3, make **Go to Today** the primary action. If a conditional feature is unavailable, omit its instruction and retain the three steps. Describe Review as a place to revisit saved memories when the app is using its memory-only fallback. Keep optional integrations, app lock setup, widgets, backup setup and other advanced features in their existing settings and contextual help.

## Visual and interaction contract

- Build a secondary Compose route with the existing Luma warm-paper and obsidian themes. Use [AppPageScaffold](../../../app/src/main/java/com/luma/lifeos/ui/common/AppPageScaffold.kt), the shared reading pane and buttons, [LumaUi tokens](../../../app/src/main/java/com/luma/lifeos/ui/common/LumaUiTokens.kt), and existing theme typography, colors and shapes. Use a single column, shared gutters and a bounded reading width on larger windows. Use existing feature icons only where they help recognition. [Design guidance](../../luma-redesign/README.md) · [UI consistency checklist](../../luma-redesign/ui-consistency-checklist.md)
- Keep all actions reachable with scrolling and system insets at 320 dp and 2.0 font scale. Allow text and controls to wrap or stack. Maintain 48 dp minimum touch targets, a logical keyboard and TalkBack traversal order, visible focus, and a heading with progress announced on each step change.
- Supply English, French and Persian strings, with bundled fonts and correct RTL layout, reading order, numerals and navigation affordances. Keep System, Light and Dark appearance. Let users advance with labeled controls and Android Back. Progress and actions work independently of gesture navigation, animation and color.
- Keep only the tour interactive while it is open. The primary tab bar and capture FAB resume their usual behavior on exit. The tour renders offline using localized app resources. It creates zero records, requests zero permissions, and introduces no analytics or network calls. The Mood editor saves data only through its existing explicit **Save** flow.

## Acceptance criteria

| ID | Pass condition |
| --- | --- |
| TOUR-AC01 | A clean install on an ordinary launcher start opens step 1 once per automatic session. An in-place upgrade, including an empty one, reaches its normal destination with replay available. |
| TOUR-AC02 | All three lessons describe features available in the tested build and use recognizable labels. The progress readout matches the displayed step. Continue and Back visit the correct adjacent step. |
| TOUR-AC03 | Skip is reachable on each automatic step. Skip and Android Back on step 1 go to Today. Completion via **Go to Today** also goes to Today. Every terminal choice suppresses later automatic starts when storage is available, including after recreation, force-stop and app update. |
| TOUR-AC04 | In-progress automatic steps restore correctly on rotation, backgrounding and cold relaunch after force-stop. Recreating an open replay restores the current step without writing automatic progress. |
| TOUR-AC05 | Finishing with **Try a mood check-in** opens one real Mood editor for today. Canceling creates no entry. A saved check-in appears in Today and Timeline. Back cannot reopen the tour from the editor. A missing capture provider leaves a working **Go to Today** action. |
| TOUR-AC06 | **More → Settings → App tour** works for fresh, skipped, completed and upgraded installs. **Close tour**, Back from step 1, and **Done** return to the same Settings entry. Replay leaves the automatic decision intact. |
| TOUR-AC07 | Existing widget/reminder handoffs, app lock and Focus guards retain priority on cold launch and when a request arrives during the tour. No queued destination is lost or opened twice. Protected content stays behind its existing gate. |
| TOUR-AC08 | Unavailable or invalid eligibility data falls back to normal navigation and Settings replay. Fast taps, delayed reads and failed writes leave the UI usable, with one route or editor and no tour appearing after Today has become interactive. |
| TOUR-AC09 | The tour works offline in English, French and Persian. System, Light and Dark use the existing theme. RTL, large text, keyboard, TalkBack, touch targets, insets, and wider windows preserve reading order and access to every action. |
| TOUR-AC10 | Opening, advancing, skipping, completing or replaying the tour preserves app data and produces no permission prompt. Existing captures, drafts, validation, retry and undo keep their current behavior. Backup export and restore leave onboarding progress local to the installation. |

## Product validation

In moderated first-use sessions with people new to Luma, give each person a disposable fixture and ask them to record how they feel, find that entry again in Timeline, and show where they would replay the tour. Among five people who choose to take the tour, aim for at least four to save and find their check-in within two minutes without hints. Record Skip discoverability and confusing labels across all sessions. Usability validation is pending.
