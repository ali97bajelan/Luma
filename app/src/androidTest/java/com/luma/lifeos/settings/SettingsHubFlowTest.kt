package com.luma.lifeos.settings

import android.view.KeyEvent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.luma.lifeos.data.db.LumaDatabase
import com.luma.lifeos.data.media.ManagedPhotoFiles
import com.luma.lifeos.data.repository.*
import com.luma.lifeos.domain.backup.*
import com.luma.lifeos.domain.health.*
import com.luma.lifeos.domain.usage.*
import com.luma.lifeos.ui.LifeOsApp
import com.luma.lifeos.ui.privacy.AppDataReset
import com.luma.lifeos.ui.settings.SettingsRoute
import com.luma.lifeos.ui.theme.LifeOsTheme
import com.luma.lifeos.ui.tour.AppTourOverlay
import com.luma.lifeos.tour.AppTourAutomaticEntry
import com.luma.lifeos.tour.AppTourStepId
import com.luma.lifeos.widget.WidgetDestination
import com.luma.lifeos.widget.WidgetLaunchRequest
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import org.junit.*
import org.junit.Assert.*

class SettingsHubFlowTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var db: LumaDatabase
    private lateinit var photoDirectory: File
    private var resets = 0
    private var backupActions = 0

    @Before fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, LumaDatabase::class.java).build()
        photoDirectory = File(context.cacheDir, "settings-hub-${UUID.randomUUID()}").apply { mkdirs() }
    }
    @After fun close() { db.close(); photoDirectory.deleteRecursively() }

    @Test fun focusSettingsRowAppearsWhenFocusIsAvailable() {
        var focusAvailable by mutableStateOf(false)
        var opened = false
        compose.setContent { LifeOsTheme {
            SettingsRoute(
                backupAvailable = false,
                privacyAvailable = false,
                integrationsAvailable = false,
                onLanguage = {},
                onBackup = {},
                onPrivacy = {},
                onIntegrations = {},
                focusAvailable = focusAvailable,
                onFocus = { opened = true },
            )
        } }

        compose.onNodeWithTag("settings_focus").assertDoesNotExist()
        compose.runOnIdle { focusAvailable = true }
        compose.onNodeWithTag("settings_focus").performScrollTo().assertHasClickAction().performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test fun hubShowsOnlyAvailableSections() {
        var flags by mutableStateOf(Triple(false, false, false))
        var clicked: String? = null
        compose.setContent { LifeOsTheme {
            SettingsRoute(flags.first, flags.second, flags.third,
                { clicked = "language" }, { clicked = "backup" }, { clicked = "privacy" }, { clicked = "integrations" })
        } }
        for (backup in listOf(false, true)) for (privacy in listOf(false, true)) for (integrations in listOf(false, true)) {
            compose.runOnIdle { flags = Triple(backup, privacy, integrations) }
            compose.onNodeWithTag("settings_language").performScrollTo().assertHasClickAction().performClick()
            compose.runOnIdle { assertEquals("language", clicked) }
            listOf("backup" to backup, "privacy" to privacy, "integrations" to integrations).forEach { (section, available) ->
                if (available) {
                    compose.onNodeWithTag("settings_$section").performScrollTo().assertHasClickAction().performClick()
                    compose.runOnIdle { assertEquals(section, clicked) }
                } else compose.onNodeWithTag("settings_$section").assertDoesNotExist()
            }
            assertNoSavedUsageBrowser()
        }
    }

    @Test fun focusedPageBackReturnsToHub() {
        val restoration = StateRestorationTester(compose)
        show(restoration, available = true)
        compose.onNodeWithTag("day_previous").performClick()
        openSettings()
        listOf("language", "backup", "privacy", "integrations").forEachIndexed { index, section ->
            compose.onNodeWithTag("settings_$section").performScrollTo().performClick()
            awaitTag(if (section == "privacy") "screen_privacy" else "screen_settings_$section")
            listOf("today", "timeline", "habits", "review", "more").forEach {
                compose.onNodeWithTag("nav_$it").assertDoesNotExist()
            }
            compose.onNodeWithTag("quick_capture").assertDoesNotExist()
            if (section == "language") {
                restoration.emulateSavedInstanceStateRestore()
                awaitTag("screen_settings_language")
                compose.onNodeWithTag("nav_more").assertDoesNotExist()
            }
            if (section == "integrations") assertNoSavedUsageBrowser()
            compose.onNodeWithTag(if (section == "privacy") "privacy_back" else "settings_back").performClick()
            awaitTag("screen_settings")
            compose.onNodeWithTag("settings_hub_back").assertIsDisplayed()
            if (index < 3) {
                compose.onNodeWithTag("settings_hub_back").performClick()
                awaitTag("screen_more")
                compose.onNodeWithTag("nav_more").assertIsSelected()
                compose.onNodeWithTag("more_settings").performClick()
            }
        }
        compose.onNodeWithTag("settings_hub_back").performClick()
        compose.onNodeWithTag("nav_today").performClick()
        compose.onNodeWithTag("day_selected", useUnmergedTree = true)
            .assertTextEquals(LocalDate.now().minusDays(1).format(com.luma.lifeos.language.localizedDate(java.time.format.FormatStyle.MEDIUM)))
        assertEquals(0, resets)
        assertEquals(0, backupActions)
    }

    @Test fun healthWithoutUsageStillHasAnIntegrationPage() {
        show(StateRestorationTester(compose), available = false, withHealth = true)
        openSettings()
        compose.onNodeWithTag("settings_backup").assertDoesNotExist()
        compose.onNodeWithTag("settings_privacy").assertDoesNotExist()
        compose.onNodeWithTag("settings_integrations").performClick()
        awaitTag("screen_settings_integrations")
        compose.onNodeWithTag("health_card").assertExists()
        compose.onNodeWithTag("usage_enabled").assertDoesNotExist()
        assertNoSavedUsageBrowser()
    }

    @Test fun appWithoutOptionalServicesKeepsLanguageAvailable() {
        show(StateRestorationTester(compose), available = false)
        openSettings()
        listOf("backup", "privacy", "integrations").forEach { compose.onNodeWithTag("settings_$it").assertDoesNotExist() }
        compose.onNodeWithTag("settings_language").performClick()
        awaitTag("screen_settings_language")
        compose.onNodeWithTag("language_en").assertExists()
        compose.onNodeWithTag("settings_back").performClick()
        awaitTag("screen_settings")
        compose.onNodeWithTag("settings_hub_back").performClick()
        awaitTag("screen_more")
    }

    @Test fun settingsReplayTraversesLessonsRestoresStepAndReturnsToSettingsWithoutAutomaticWrites() {
        val automaticCallbacks = AtomicInteger()
        val restoration = StateRestorationTester(compose)
        show(
            restoration,
            available = false,
            onAdvanceAutomaticTour = { automaticCallbacks.incrementAndGet(); AppTourStepId.CAPTURE },
            onSkipAutomaticTour = { automaticCallbacks.incrementAndGet(); true },
            onCompleteAutomaticTour = { automaticCallbacks.incrementAndGet(); true },
        )

        openSettings()
        compose.onNodeWithTag("settings_app_tour").performScrollTo().performClick()
        awaitTag("app_tour_step_plan")
        compose.onNodeWithTag("app_tour_underlay_today").assertExists()
        compose.onNodeWithTag("screen_today").assertDoesNotExist()
        compose.onNodeWithTag("app_tour_spotlight").assertExists()
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_capture")

        restoration.emulateSavedInstanceStateRestore()
        awaitTag("app_tour_step_capture")
        compose.onNodeWithTag("app_tour_underlay_today").assertExists()
        compose.onNodeWithTag("screen_today").assertDoesNotExist()
        compose.onNodeWithTag("app_tour_spotlight").assertExists()
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_review")
        compose.onNodeWithTag("app_tour_back").performClick()
        awaitTag("app_tour_step_capture")
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_review")
        compose.onNodeWithTag("app_tour_done").performClick()
        awaitTag("screen_settings")
        compose.onNodeWithTag("settings_app_tour").assertHasClickAction().assertIsFocused()

        compose.runOnIdle { assertEquals(0, automaticCallbacks.get()) }

        compose.onNodeWithTag("settings_app_tour").performScrollTo().performClick()
        awaitTag("app_tour_step_plan")
        compose.onNodeWithTag("app_tour_header_close").performClick()
        awaitTag("screen_settings")
        compose.onNodeWithTag("settings_app_tour").performScrollTo().performClick()
        awaitTag("app_tour_step_plan")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitTag("screen_settings")
        compose.runOnIdle { assertEquals(0, automaticCallbacks.get()) }
    }

    @Test fun automaticBackAndSkipReturnToTodayWithoutOpeningMood() {
        val skippedTours = AtomicInteger()
        val completedTours = AtomicInteger()
        show(
            StateRestorationTester(compose),
            available = false,
            automaticTourEntry = AppTourAutomaticEntry(47L, AppTourStepId.PLAN),
            onPrepareAutomaticTourEntry = { requestId, stepId ->
                assertEquals(47L, requestId)
                stepId
            },
            onAdvanceAutomaticTour = { backwards ->
                if (backwards) AppTourStepId.PLAN else AppTourStepId.CAPTURE
            },
            onSkipAutomaticTour = { skippedTours.incrementAndGet(); true },
            onCompleteAutomaticTour = { completedTours.incrementAndGet(); true },
        )

        awaitTag("app_tour_step_plan")
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_capture")
        compose.onNodeWithTag("app_tour_back").performClick()
        awaitTag("app_tour_step_plan")
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_capture")
        compose.onNodeWithTag("app_tour_skip").performClick()
        awaitTag("screen_today")
        compose.onNodeWithTag("screen_app_tour").assertDoesNotExist()
        compose.onNodeWithTag("screen_mood").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, skippedTours.get())
            assertEquals(0, completedTours.get())
        }
    }

    @Test fun androidBackAtFirstAutomaticStepSkipsToToday() {
        val skippedTours = AtomicInteger()
        val completedTours = AtomicInteger()
        show(
            StateRestorationTester(compose),
            available = false,
            automaticTourEntry = AppTourAutomaticEntry(48L, AppTourStepId.PLAN),
            onPrepareAutomaticTourEntry = { requestId, stepId ->
                assertEquals(48L, requestId)
                stepId
            },
            onSkipAutomaticTour = { skippedTours.incrementAndGet(); true },
            onCompleteAutomaticTour = { completedTours.incrementAndGet(); true },
        )

        awaitTag("app_tour_step_plan")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitTag("screen_today")
        compose.onNodeWithTag("screen_app_tour").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, skippedTours.get())
            assertEquals(0, completedTours.get())
        }
    }

    @Test fun automaticRestoredTourWaitsForRepositoryValidationBeforeShowing() {
        val offer = mutableStateOf<AppTourAutomaticEntry?>(
            AppTourAutomaticEntry(
                46L,
                AppTourStepId.PLAN,
                restoreValidationPending = true,
                holdRestoredSessionUntilConsumed = true,
            ),
        )
        show(
            StateRestorationTester(compose),
            available = false,
            automaticTourEntryState = offer,
            onAutomaticTourEntryConsumed = { offer.value = null },
            onPrepareAutomaticTourEntry = { _, stepId -> stepId },
        )

        awaitTag("screen_today")
        compose.onNodeWithTag("app_tour_step_plan").assertDoesNotExist()
        compose.runOnIdle {
            offer.value = AppTourAutomaticEntry(
                46L,
                AppTourStepId.PLAN,
                holdRestoredSessionUntilConsumed = true,
            )
        }
        awaitTag("app_tour_step_plan")
    }

    @Test fun automaticTourMoodHandoffOpensOneEditorAndCancelReturnsToToday() {
        val consumedOffer = AtomicReference<Long?>()
        val preparedOffers = AtomicInteger()
        val completedTours = AtomicInteger()
        var persistedStep = AppTourStepId.PLAN
        show(
            StateRestorationTester(compose),
            available = false,
            automaticTourEntry = AppTourAutomaticEntry(41L, AppTourStepId.PLAN),
            onAutomaticTourEntryConsumed = consumedOffer::set,
            onPrepareAutomaticTourEntry = { requestId, stepId ->
                assertEquals(41L, requestId)
                preparedOffers.incrementAndGet()
                stepId
            },
            onAdvanceAutomaticTour = { backwards ->
                persistedStep = when (persistedStep) {
                    AppTourStepId.PLAN -> if (backwards) AppTourStepId.PLAN else AppTourStepId.CAPTURE
                    AppTourStepId.CAPTURE -> if (backwards) AppTourStepId.PLAN else AppTourStepId.REVIEW
                    AppTourStepId.REVIEW -> if (backwards) AppTourStepId.CAPTURE else AppTourStepId.REVIEW
                }
                persistedStep
            },
            onCompleteAutomaticTour = { completedTours.incrementAndGet(); true },
        )

        awaitTag("app_tour_step_plan")
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_capture")
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_review")
        compose.onNodeWithTag("app_tour_try_mood").performClick()
        awaitTag("screen_mood")
        compose.onNodeWithTag("mood_cancel").performClick()
        awaitTag("screen_today")
        compose.onNodeWithTag("screen_app_tour").assertDoesNotExist()

        compose.runOnIdle {
            assertEquals(41L, consumedOffer.get())
            assertEquals(1, preparedOffers.get())
            assertEquals(1, completedTours.get())
        }
    }

    @Test fun automaticMoodHandoffSavesOneEntryVisibleInTimeline() {
        val note = "Tour mood ${System.nanoTime()}"
        val completedTours = AtomicInteger()
        var persistedStep = AppTourStepId.PLAN
        show(
            StateRestorationTester(compose),
            available = false,
            automaticTourEntry = AppTourAutomaticEntry(49L, AppTourStepId.PLAN),
            onPrepareAutomaticTourEntry = { requestId, stepId ->
                assertEquals(49L, requestId)
                stepId
            },
            onAdvanceAutomaticTour = { backwards ->
                persistedStep = when (persistedStep) {
                    AppTourStepId.PLAN -> if (backwards) AppTourStepId.PLAN else AppTourStepId.CAPTURE
                    AppTourStepId.CAPTURE -> if (backwards) AppTourStepId.PLAN else AppTourStepId.REVIEW
                    AppTourStepId.REVIEW -> if (backwards) AppTourStepId.CAPTURE else AppTourStepId.REVIEW
                }
                persistedStep
            },
            onCompleteAutomaticTour = { completedTours.incrementAndGet(); true },
        )

        awaitTag("app_tour_step_plan")
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_capture")
        compose.onNodeWithTag("app_tour_continue").performClick()
        awaitTag("app_tour_step_review")
        compose.onNodeWithTag("app_tour_try_mood").performClick()
        awaitTag("screen_mood")
        compose.onNodeWithTag("mood_score_4").performClick()
        compose.onNodeWithTag("mood_emotion_Happy").performScrollTo().performClick()
        compose.onNodeWithTag("mood_more").performScrollTo().performClick()
        compose.onNodeWithTag("mood_note").performScrollTo().performTextInput(note)
        compose.onNodeWithTag("mood_save").performClick()
        awaitTag("screen_today")
        compose.onNodeWithTag("nav_timeline").performClick()
        awaitTag("screen_timeline")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText(note).fetchSemanticsNodes().size == 1
        }
        compose.onAllNodesWithText(note).assertCountEquals(1)
        compose.runOnIdle { assertEquals(1, completedTours.get()) }
    }

    @Test fun doubleTapOnAutomaticMoodActionOpensOnlyOneEditor() {
        val completedTours = AtomicInteger()
        show(
            StateRestorationTester(compose),
            available = false,
            automaticTourEntry = AppTourAutomaticEntry(43L, AppTourStepId.REVIEW),
            onPrepareAutomaticTourEntry = { requestId, stepId ->
                assertEquals(43L, requestId)
                stepId
            },
            onCompleteAutomaticTour = { completedTours.incrementAndGet(); true },
        )

        awaitTag("app_tour_step_review")
        compose.onNodeWithTag("app_tour_try_mood").performTouchInput { doubleClick(center) }
        awaitTag("screen_mood")
        compose.onNodeWithTag("screen_app_tour").assertDoesNotExist()
        compose.onAllNodesWithTag("screen_mood").assertCountEquals(1)
        compose.runOnIdle { assertEquals(1, completedTours.get()) }
    }

    @Test fun automaticTourFallsBackToTodayWhenMoodCaptureIsUnavailable() {
        val completedTours = AtomicInteger()
        show(
            StateRestorationTester(compose),
            available = false,
            automaticTourEntry = AppTourAutomaticEntry(44L, AppTourStepId.REVIEW),
            onPrepareAutomaticTourEntry = { requestId, stepId ->
                assertEquals(44L, requestId)
                stepId
            },
            onCompleteAutomaticTour = { completedTours.incrementAndGet(); true },
            moodCaptureAvailable = false,
        )

        awaitTag("app_tour_step_review")
        compose.onNodeWithTag("app_tour_try_mood").assertDoesNotExist()
        compose.onNodeWithTag("app_tour_go_today").performScrollTo().assertIsDisplayed().performClick()
        awaitTag("screen_today")
        compose.onNodeWithTag("screen_app_tour").assertDoesNotExist()
        compose.onNodeWithTag("screen_mood").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, completedTours.get()) }
    }

    @Test fun explicitWidgetLaunchTakesPriorityOverAutomaticTourOffer() {
        val widgetRequest = WidgetLaunchRequest(UUID.randomUUID(), WidgetDestination.Today)
        val consumedWidget = AtomicReference<UUID?>()
        val consumedTour = AtomicInteger()
        val preparedOffers = AtomicInteger()
        show(
            StateRestorationTester(compose),
            available = false,
            widgetLaunch = widgetRequest,
            onWidgetLaunchConsumed = consumedWidget::set,
            automaticTourEntry = AppTourAutomaticEntry(42L, AppTourStepId.PLAN),
            onAutomaticTourEntryConsumed = { consumedTour.incrementAndGet() },
            onPrepareAutomaticTourEntry = { _, stepId ->
                preparedOffers.incrementAndGet()
                stepId
            },
        )

        awaitTag("screen_today")
        compose.waitUntil(5000) {
            consumedWidget.get() == widgetRequest.id && consumedTour.get() == 1
        }
        compose.onNodeWithTag("screen_app_tour").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, preparedOffers.get()) }
    }

    @Test fun widgetLaunchInterruptsPendingAutomaticStepWithoutStaleTourOrMoodEditor() {
        val request = WidgetLaunchRequest(UUID.randomUUID(), WidgetDestination.Today)
        val incomingWidget = mutableStateOf<WidgetLaunchRequest?>(null)
        val consumedWidget = AtomicInteger()
        val transitionStarted = AtomicInteger()
        val releaseTransition = CompletableDeferred<AppTourStepId>()
        show(
            StateRestorationTester(compose),
            available = false,
            widgetLaunchState = incomingWidget,
            onWidgetLaunchConsumed = { consumedWidget.incrementAndGet() },
            automaticTourEntry = AppTourAutomaticEntry(45L, AppTourStepId.PLAN),
            onPrepareAutomaticTourEntry = { _, stepId -> stepId },
            onAdvanceAutomaticTour = {
                transitionStarted.incrementAndGet()
                releaseTransition.await()
            },
        )

        awaitTag("app_tour_step_plan")
        compose.onNodeWithTag("app_tour_continue").performClick()
        compose.waitUntil(5_000) { transitionStarted.get() == 1 }
        compose.runOnIdle { incomingWidget.value = request }
        compose.waitUntil(5_000) { consumedWidget.get() == 1 }
        compose.onNodeWithTag("screen_app_tour").assertDoesNotExist()

        releaseTransition.complete(AppTourStepId.CAPTURE)
        compose.waitForIdle()
        compose.onNodeWithTag("app_tour_step_capture").assertDoesNotExist()
        compose.onNodeWithTag("screen_mood").assertDoesNotExist()
        compose.onNodeWithTag("screen_today").assertExists()
        compose.runOnIdle {
            assertEquals(1, transitionStarted.get())
            assertEquals(1, consumedWidget.get())
        }
    }

    private fun show(
        restoration: StateRestorationTester,
        available: Boolean,
        withHealth: Boolean = false,
        widgetLaunch: WidgetLaunchRequest? = null,
        widgetLaunchState: State<WidgetLaunchRequest?>? = null,
        onWidgetLaunchConsumed: (UUID) -> Unit = {},
        automaticTourEntry: AppTourAutomaticEntry? = null,
        automaticTourEntryState: State<AppTourAutomaticEntry?>? = null,
        onAutomaticTourEntryConsumed: (Long) -> Unit = {},
        onPrepareAutomaticTourEntry: suspend (Long, AppTourStepId) -> AppTourStepId? = { _, _ -> null },
        onAdvanceAutomaticTour: suspend (Boolean) -> AppTourStepId? = { null },
        onSkipAutomaticTour: suspend () -> Boolean = { false },
        onCompleteAutomaticTour: suspend () -> Boolean = { false },
        moodCaptureAvailable: Boolean = true,
    ) {
        val backup = object : BackupService {
            override suspend fun export(output: OutputStream) { backupActions++ }
            override suspend fun prepare(input: InputStream): PreparedBackup { backupActions++; error("No picker in this test") }
        }
        val health = object : HealthIntegration {
            override fun observeState() = flowOf(HealthState())
            override suspend fun access() = HealthAccess.REQUIRED
            override suspend fun setEnabled(enabled: Boolean) {}
            override suspend fun refreshAccess() {}
            override suspend fun importNow() = HealthStatus.DISABLED
        }
        val usage = object : UsageIntegration {
            override fun observeState() = flowOf(UsageImportState())
            override fun observeDaily(date: LocalDate, zone: ZoneId) = flowOf<DailyUsageReport?>(null)
            override suspend fun access() = UsageAccess.REQUIRED
            override suspend fun refreshAccess() {}
            override suspend fun setEnabled(enabled: Boolean) {}
            override suspend fun importNow() = UsageSyncOutcome.DISABLED
        }
        val photos = RoomPhotoRepository(db, ManagedPhotoFiles(photoDirectory)) { error("No photo capture in this test") }
        restoration.setContent { LifeOsTheme {
            LifeOsApp(
                RoomLifeEventRepository(db), RoomMoodRepository(db), RoomJournalRepository(db),
                RoomMemoryRepository(db), RoomPersonRepository(db), RoomPlaceRepository(db), photos,
                RoomTimelineRepository(db), usage = usage.takeIf { available }, backup = backup.takeIf { available },
                reset = if (available) AppDataReset { resets++; true } else null, health = health.takeIf { withHealth },
                habits = RoomHabitRepository(db), widgetLaunch = widgetLaunchState?.value ?: widgetLaunch,
                onWidgetLaunchConsumed = onWidgetLaunchConsumed,
                automaticTourEntry = if (automaticTourEntryState != null) automaticTourEntryState.value else automaticTourEntry,
                onAutomaticTourEntryConsumed = onAutomaticTourEntryConsumed,
                onPrepareAutomaticTourEntry = onPrepareAutomaticTourEntry,
                onAdvanceAutomaticTour = onAdvanceAutomaticTour, onSkipAutomaticTour = onSkipAutomaticTour,
                onCompleteAutomaticTour = onCompleteAutomaticTour,
                appTourOverlayContent = { origin, stepId, capabilities, actions, anchorBounds ->
                    AppTourOverlay(
                        origin,
                        stepId,
                        capabilities.copy(moodCapture = moodCaptureAvailable),
                        actions,
                        anchorBounds,
                    )
                },
            )
        } }
    }
    private fun assertNoSavedUsageBrowser() {
        listOf("day_previous", "usage_view_timeline", "usage_view_totals", "usage_daily_total", "settings_places")
            .forEach { compose.onNodeWithTag(it).assertDoesNotExist() }
    }
    private fun openSettings() {
        compose.onNodeWithTag("nav_more").performClick()
        compose.onNodeWithTag("more_settings").performClick()
    }
    private fun awaitTag(tag: String) {
        compose.waitUntil(5000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }
}
