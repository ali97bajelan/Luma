package com.luma.lifeos.ui.tour

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.luma.lifeos.R
import com.luma.lifeos.tour.AppTourCapabilities
import com.luma.lifeos.tour.AppTourEntryOrigin
import com.luma.lifeos.tour.AppTourRouteActions
import com.luma.lifeos.tour.AppTourStepId
import com.luma.lifeos.ui.theme.LifeOsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppTourOverlayTest {
    @get:Rule val compose = createComposeRule()

    @Test fun spotlightOverlayBlocksOutsideTouchesAndHidesUnderlyingSemantics() {
        var underlyingClicks by mutableIntStateOf(0)
        var continueClicks by mutableIntStateOf(0)

        compose.setContent {
            LifeOsTheme {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.fillMaxSize()
                            .clickable { underlyingClicks++ }
                            .focusProperties { canFocus = false }
                            .clearAndSetSemantics { }
                            .testTag("tour_underlying_content"),
                    )
                    AppTourOverlay(
                        origin = AppTourEntryOrigin.AUTOMATIC,
                        stepId = AppTourStepId.PLAN,
                        capabilities = testCapabilities(),
                        actions = testActions(onContinue = { continueClicks++ }),
                        anchorBounds = Rect(80f, 120f, 160f, 180f),
                    )
                }
            }
        }

        compose.onNodeWithTag("app_tour_spotlight").assertExists()
        compose.onNodeWithTag("tour_underlying_content").assertDoesNotExist()
        compose.onNodeWithTag("app_tour_overlay_blocker").performTouchInput {
            click(Offset(1f, 1f))
        }
        compose.runOnIdle { assertEquals(0, underlyingClicks) }
        compose.onNodeWithTag("app_tour_continue").performClick()
        compose.runOnIdle { assertEquals(1, continueClicks) }
    }

    @Test fun missingAnchorUsesCenteredFallbackWithoutSpotlight() {
        compose.setContent {
            LifeOsTheme {
                AppTourOverlay(
                    origin = AppTourEntryOrigin.SETTINGS,
                    stepId = AppTourStepId.PLAN,
                    capabilities = testCapabilities(),
                    actions = testActions(),
                    anchorBounds = null,
                )
            }
        }

        compose.onNodeWithTag("app_tour_centered_fallback").assertExists()
        compose.onNodeWithTag("app_tour_spotlight").assertDoesNotExist()
    }

    @Test fun planLessonShowsShortCopyAndOnlyAvailableFeatures() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val today = context.getString(R.string.today)
        val tasks = context.getString(R.string.app_tour_feature_tasks)
        val focus = context.getString(R.string.app_tour_feature_focus)
        val features = context.getString(R.string.app_tour_list_two, tasks, focus)
        compose.setContent {
            LifeOsTheme {
                AppTourOverlay(
                    origin = AppTourEntryOrigin.AUTOMATIC,
                    stepId = AppTourStepId.PLAN,
                    capabilities = testCapabilities().copy(habits = false, focus = true),
                    actions = testActions(),
                    anchorBounds = Rect(80f, 120f, 160f, 180f),
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.app_tour_heading_plan)).assertExists()
        compose.onNodeWithText(context.getString(R.string.app_tour_plan_body_all, today)).assertExists()
        compose.onNodeWithText(
            context.getString(R.string.app_tour_plan_features, today, features),
        ).assertExists()
        compose.onNodeWithText(context.getString(R.string.app_tour_replay_location)).assertExists()
        compose.onNodeWithText(context.getString(R.string.app_tour_feature_habits)).assertDoesNotExist()
    }

    @Test fun captureLessonUsesMoodWhenAvailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val mood = context.getString(R.string.today_capture_mood)
        compose.setContent {
            LifeOsTheme {
                AppTourOverlay(
                    origin = AppTourEntryOrigin.AUTOMATIC,
                    stepId = AppTourStepId.CAPTURE,
                    capabilities = testCapabilities(),
                    actions = testActions(),
                    anchorBounds = Rect(80f, 120f, 160f, 180f),
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.app_tour_capture_mood, mood)).assertExists()
    }

    @Test fun captureLessonUsesMemoryWhenMoodCaptureIsUnavailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val memory = context.getString(R.string.today_capture_memory)
        compose.setContent {
            LifeOsTheme {
                AppTourOverlay(
                    origin = AppTourEntryOrigin.AUTOMATIC,
                    stepId = AppTourStepId.CAPTURE,
                    capabilities = testCapabilities().copy(moodCapture = false),
                    actions = testActions(),
                    anchorBounds = Rect(80f, 120f, 160f, 180f),
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.app_tour_capture_memory, memory)).assertExists()
    }

    @Test fun captureLessonExplainsTimelineWhenCaptureActionsAreUnavailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val timeline = context.getString(R.string.timeline)
        compose.setContent {
            LifeOsTheme {
                AppTourOverlay(
                    origin = AppTourEntryOrigin.AUTOMATIC,
                    stepId = AppTourStepId.CAPTURE,
                    capabilities = testCapabilities().copy(moodCapture = false, memoryCapture = false),
                    actions = testActions(),
                    anchorBounds = null,
                )
            }
        }

        compose.onNodeWithText(
            context.getString(R.string.app_tour_capture_unavailable, timeline),
        ).assertExists()
        compose.onNodeWithTag("app_tour_centered_fallback").assertExists()
        compose.onNodeWithText(context.getString(R.string.quick_capture)).assertDoesNotExist()
    }

    @Test fun reviewLessonShowsTimelineAndGoTodayWhenMoodIsUnavailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val timeline = context.getString(R.string.timeline)
        compose.setContent {
            LifeOsTheme {
                AppTourOverlay(
                    origin = AppTourEntryOrigin.AUTOMATIC,
                    stepId = AppTourStepId.REVIEW,
                    capabilities = testCapabilities().copy(moodCapture = false, calendar = true),
                    actions = testActions(),
                    anchorBounds = Rect(80f, 120f, 160f, 180f),
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.app_tour_heading_review)).assertExists()
        compose.onNodeWithText(
            context.getString(R.string.app_tour_timeline_description, timeline),
        ).assertExists()
        compose.onNodeWithText(context.getString(R.string.calendar_tab)).assertDoesNotExist()
        compose.onNodeWithTag("app_tour_go_today").assertExists()
        compose.onNodeWithTag("app_tour_try_mood").assertDoesNotExist()
    }

    private fun testCapabilities() = AppTourCapabilities(
        tasks = true,
        habits = true,
        focus = false,
        calendar = false,
        moodCapture = true,
        memoryCapture = true,
        quickCapture = true,
        weeklyReview = false,
    )

    private fun testActions(onContinue: () -> Unit = {}) = AppTourRouteActions(
        onContinue = onContinue,
        onBack = {},
        onSkip = {},
        onClose = {},
        onDone = {},
        onGoToday = {},
        onTryMood = {},
    )
}