# App tour implementation handoff

Date: 2026-12-01

## Revision and fixtures

- Source baseline: Git HEAD `89ec1023a2645a6c53778ac6c4c14264921104df` (`feat(tour): add Settings replay entry`). TOUR-I05 source and documentation edits were uncommitted when these checks ran.
- Pre-tour upgrade baseline: `36fad0d` (`perf(timeline): hoist rail sizing from lazy items`). A same-signing APK from that baseline was not verified during I05 and is still needed for TOUR-Q01.
- QA variant: `productionDebug`, application ID `com.luma.lifeos.qa`, minSdk 28, targetSdk 35.
- JVM fixtures use fake storage: fresh timestamps `100/100`, changed timestamps `100/200`, malformed `v9:automatic:plan`, simulated read/write exceptions, and a latch-controlled delayed `capture` write raced with `skip`.
- Compose fixtures use an in-memory Room database and a per-test temporary photo directory. The flows cover Settings replay, automatic Mood handoff with cancel, and a Today widget launch competing with an automatic offer. No emulator data was used.

## Host test results

**Pass** — focused JVM suite:

```sh
./gradlew :app:testProductionDebugUnitTest --tests "com.luma.lifeos.tour.AppTourStateRepositoryTest"
```

Five tests passed with zero failures:

- `freshInstallPersistsOrderedProgressAndCompletionSuppressesAutomaticEntry`
- `changedOrMissingInstallHistoryAndMalformedStateFailClosedToSettingsReplay`
- `storageReadFailureFallsBackAndWriteFailureKeepsTransitionsUsableInMemory`
- `completionIsRejectedUntilTheReviewStep`
- `newerTerminalWriteWinsWhenAnOlderStepWriteIsDelayed`

Result XML: [TEST-com.luma.lifeos.tour.AppTourStateRepositoryTest.xml](../../app/build/test-results/testProductionDebugUnitTest/TEST-com.luma.lifeos.tour.AppTourStateRepositoryTest.xml)

**Compiled, not run on a device** — Compose methods in `SettingsHubFlowTest`:

- `settingsReplayTraversesLessonsAndReturnsToSettingsWithoutAutomaticWrites`
- `automaticTourMoodHandoffOpensOneEditorAndCancelReturnsToToday`
- `explicitWidgetLaunchTakesPriorityOverAutomaticTourOffer`

The productionDebug test APK assembly compiled these methods. Run them during TOUR-Q01 on the disposable connected device with the method filters below; they are not runtime acceptance evidence yet.

```sh
./gradlew :app:connectedProductionDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class='com.luma.lifeos.settings.SettingsHubFlowTest#settingsReplayTraversesLessonsAndReturnsToSettingsWithoutAutomaticWrites'
./gradlew :app:connectedProductionDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class='com.luma.lifeos.settings.SettingsHubFlowTest#automaticTourMoodHandoffOpensOneEditorAndCancelReturnsToToday'
./gradlew :app:connectedProductionDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class='com.luma.lifeos.settings.SettingsHubFlowTest#explicitWidgetLaunchTakesPriorityOverAutomaticTourOffer'
```

## Build and lint

**Pass** — app and test APK assembly:

```sh
./gradlew :app:assembleProductionDebug :app:assembleProductionDebugAndroidTest
```

- App APK: [app-production-debug.apk](../../app/build/outputs/apk/production/debug/app-production-debug.apk)
- Instrumentation APK: [app-production-debug-androidTest.apk](../../app/build/outputs/apk/androidTest/production/debug/app-production-debug-androidTest.apk)

**Pass** — affected lint:

```sh
./gradlew :app:lintProductionDebug
```

Lint completed with **0 errors and 213 warnings**. The report contains no findings mentioning the tour or the edited Settings flow test: [lint-results-productionDebug.html](../../app/build/reports/lint-results-productionDebug.html), [text report](../../app/build/reports/lint-results-productionDebug.txt).

Full command logs from this run:

- [Focused JVM test log](/home/bajelan/.android/studio/agent/conversations/Luma-fc9658513f7c6e6667848c164f3350/2cc385ba-3958-471e-be26-33e6c921bd5c/session/agent/shell-logs/shell-4.log)
- [APK assembly log](/home/bajelan/.android/studio/agent/conversations/Luma-fc9658513f7c6e6667848c164f3350/2cc385ba-3958-471e-be26-33e6c921bd5c/session/agent/shell-logs/shell-5.log)
- [Lint log](/home/bajelan/.android/studio/agent/conversations/Luma-fc9658513f7c6e6667848c164f3350/2cc385ba-3958-471e-be26-33e6c921bd5c/session/agent/shell-logs/shell-6.log)

## Remaining gate

No emulator or connected instrumentation tests were run for I05. TOUR-Q01 remains **Unverified** and must run the compiled Compose methods, prepare a same-signing pre-tour APK from `36fad0d`, and complete the acceptance matrix against the final committed revision. No test compilation blocker is known.
