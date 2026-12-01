package com.luma.lifeos.ui.tour

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.luma.lifeos.R
import com.luma.lifeos.tour.AppTourCapabilities
import com.luma.lifeos.tour.AppTourEntryOrigin
import com.luma.lifeos.tour.AppTourRouteActions
import com.luma.lifeos.tour.AppTourStepId
import com.luma.lifeos.tour.AppTourStepId.CAPTURE
import com.luma.lifeos.tour.AppTourStepId.PLAN
import com.luma.lifeos.tour.AppTourStepId.REVIEW
import com.luma.lifeos.ui.common.AppPageScaffold
import com.luma.lifeos.ui.common.LumaPrimaryActionButton
import com.luma.lifeos.ui.common.LumaReadingPane
import com.luma.lifeos.ui.common.LumaSectionSurface
import com.luma.lifeos.ui.common.LumaTextButton
import com.luma.lifeos.ui.common.LumaUi
import com.luma.lifeos.ui.common.PageNavigation

@Composable
fun AppTourRoute(
    origin: AppTourEntryOrigin,
    stepId: AppTourStepId,
    capabilities: AppTourCapabilities,
    actions: AppTourRouteActions,
    modifier: Modifier = Modifier,
) {
    val replay = origin == AppTourEntryOrigin.SETTINGS
    val progress = stringResource(
        R.string.app_tour_progress,
        stepId.ordinal + 1,
        AppTourStepId.entries.size,
    )
    val heading = stringResource(stepHeading(stepId))
    val announcement = stringResource(R.string.app_tour_progress_announcement, progress, heading)
    val closeAction = if (replay) actions.onClose else actions.onSkip

    BackHandler(enabled = true) {
        if (stepId == PLAN) closeAction() else actions.onBack()
    }

    AppPageScaffold(
        title = stringResource(R.string.app_tour_title),
        navigation = PageNavigation.CLOSE,
        onNavigate = closeAction,
        navigationEnabled = !actions.busy,
        navigationTag = "app_tour_header_close",
        modifier = modifier.testTag("screen_app_tour"),
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(insets)
                .padding(horizontal = LumaUi.PageGutter, vertical = LumaUi.GroupGap),
            verticalArrangement = Arrangement.spacedBy(LumaUi.GroupGap),
        ) {
            LumaReadingPane {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(stepTag(stepId)),
                    verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap),
                ) {
                    Text(
                        text = progress,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                                contentDescription = announcement
                            }
                            .testTag("app_tour_progress"),
                    )
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    when (stepId) {
                        PLAN -> PlanLesson(capabilities, origin)
                        CAPTURE -> CaptureLesson(capabilities)
                        REVIEW -> ReviewLesson(capabilities)
                    }
                }
            }

            LumaReadingPane {
                TourActions(
                    stepId = stepId,
                    capabilities = capabilities,
                    actions = actions,
                    replay = replay,
                    closeAction = closeAction,
                )
            }
        }
    }
}

@Composable
private fun PlanLesson(
    capabilities: AppTourCapabilities,
    origin: AppTourEntryOrigin,
) {
    val tasksLabel = stringResource(R.string.app_tour_feature_tasks)
    val habitsLabel = stringResource(R.string.app_tour_feature_habits)
    val focusLabel = stringResource(R.string.app_tour_feature_focus)
    val destinations = buildList {
        if (capabilities.tasks) add(tasksLabel)
        if (capabilities.habits) add(habitsLabel)
        if (capabilities.focus) add(focusLabel)
    }
    val destinationList = when (destinations.size) {
        0 -> null
        1 -> destinations.first()
        2 -> stringResource(R.string.app_tour_list_two, destinations[0], destinations[1])
        else -> stringResource(
            R.string.app_tour_list_three,
            destinations[0],
            destinations[1],
            destinations[2],
        )
    }
    val todayBody = when {
        capabilities.tasks && capabilities.focus -> R.string.app_tour_plan_body_all
        capabilities.tasks -> R.string.app_tour_plan_body_no_focus
        capabilities.focus -> R.string.app_tour_plan_body_no_tasks
        else -> R.string.app_tour_plan_body_habits
    }

    LumaSectionSurface {
        Text(stringResource(todayBody), style = MaterialTheme.typography.bodyLarge)
        destinationList?.let { destinations ->
            Text(
                stringResource(R.string.app_tour_more_path, destinations),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (origin == AppTourEntryOrigin.AUTOMATIC) {
            Text(
                stringResource(R.string.app_tour_replay_location),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CaptureLesson(capabilities: AppTourCapabilities) {
    val moodLabel = stringResource(R.string.today_capture_mood)
    val memoryLabel = stringResource(R.string.today_capture_memory)
    val timelineLabel = stringResource(R.string.timeline)
    val reviewLabel = stringResource(R.string.review)
    val quickCaptureLabel = stringResource(R.string.quick_capture)

    LumaSectionSurface {
        if (capabilities.moodCapture && capabilities.memoryCapture) {
            Text(
                stringResource(R.string.app_tour_capture_body, moodLabel, memoryLabel),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else if (capabilities.moodCapture) {
            Text(
                stringResource(R.string.app_tour_capture_mood_only, moodLabel),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else if (capabilities.memoryCapture) {
            Text(
                stringResource(R.string.app_tour_capture_memory_only, memoryLabel),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        if (capabilities.quickCapture) {
            Text(
                stringResource(
                    R.string.app_tour_capture_path,
                    timelineLabel,
                    reviewLabel,
                    quickCaptureLabel,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReviewLesson(capabilities: AppTourCapabilities) {
    Column(verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap)) {
        LessonDestination(
            label = stringResource(R.string.timeline),
            description = stringResource(R.string.app_tour_timeline_description),
            tag = "app_tour_lesson_timeline",
        )
        if (capabilities.calendar) {
            LessonDestination(
                label = stringResource(R.string.calendar_tab),
                description = stringResource(R.string.app_tour_calendar_description),
                tag = "app_tour_lesson_calendar",
            )
        }
        LessonDestination(
            label = stringResource(R.string.review),
            description = stringResource(
                if (capabilities.weeklyReview) {
                    R.string.app_tour_review_weekly_description
                } else {
                    R.string.app_tour_review_memory_description
                },
            ),
            tag = "app_tour_lesson_review",
        )
    }
}

@Composable
private fun LessonDestination(
    label: String,
    description: String,
    tag: String,
) {
    LumaSectionSurface(modifier = Modifier.testTag(tag)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = description, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun TourActions(
    stepId: AppTourStepId,
    capabilities: AppTourCapabilities,
    actions: AppTourRouteActions,
    replay: Boolean,
    closeAction: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap),
    ) {
        when (stepId) {
            PLAN -> {
                PrimaryTourButton(
                    label = R.string.app_tour_continue,
                    tag = "app_tour_continue",
                    enabled = !actions.busy,
                    onClick = actions.onContinue,
                )
                SecondaryTourButton(
                    label = if (replay) R.string.app_tour_close else R.string.app_tour_skip,
                    tag = if (replay) "app_tour_close" else "app_tour_skip",
                    enabled = !actions.busy,
                    onClick = closeAction,
                )
            }

            CAPTURE -> {
                PrimaryTourButton(
                    label = R.string.app_tour_continue,
                    tag = "app_tour_continue",
                    enabled = !actions.busy,
                    onClick = actions.onContinue,
                )
                SecondaryTourButton(
                    label = R.string.app_tour_back,
                    tag = "app_tour_back",
                    enabled = !actions.busy,
                    onClick = actions.onBack,
                )
                SecondaryTourButton(
                    label = if (replay) R.string.app_tour_close else R.string.app_tour_skip,
                    tag = if (replay) "app_tour_close" else "app_tour_skip",
                    enabled = !actions.busy,
                    onClick = closeAction,
                )
            }

            REVIEW -> {
                when {
                    replay -> {
                        PrimaryTourButton(
                            label = R.string.app_tour_done,
                            tag = "app_tour_done",
                            enabled = !actions.busy,
                            onClick = actions.onDone,
                        )
                        SecondaryTourButton(
                            label = R.string.app_tour_back,
                            tag = "app_tour_back",
                            enabled = !actions.busy,
                            onClick = actions.onBack,
                        )
                        SecondaryTourButton(
                            label = R.string.app_tour_close,
                            tag = "app_tour_close",
                            enabled = !actions.busy,
                            onClick = actions.onClose,
                        )
                    }

                    capabilities.moodCapture -> {
                        PrimaryTourButton(
                            label = R.string.app_tour_try_mood,
                            tag = "app_tour_try_mood",
                            enabled = !actions.busy,
                            onClick = actions.onTryMood,
                        )
                        SecondaryTourButton(
                            label = R.string.app_tour_go_today,
                            tag = "app_tour_go_today",
                            enabled = !actions.busy,
                            onClick = actions.onGoToday,
                        )
                        SecondaryTourButton(
                            label = R.string.app_tour_back,
                            tag = "app_tour_back",
                            enabled = !actions.busy,
                            onClick = actions.onBack,
                        )
                        SecondaryTourButton(
                            label = R.string.app_tour_skip,
                            tag = "app_tour_skip",
                            enabled = !actions.busy,
                            onClick = actions.onSkip,
                        )
                    }

                    else -> {
                        PrimaryTourButton(
                            label = R.string.app_tour_go_today,
                            tag = "app_tour_go_today",
                            enabled = !actions.busy,
                            onClick = actions.onGoToday,
                        )
                        SecondaryTourButton(
                            label = R.string.app_tour_back,
                            tag = "app_tour_back",
                            enabled = !actions.busy,
                            onClick = actions.onBack,
                        )
                        SecondaryTourButton(
                            label = R.string.app_tour_skip,
                            tag = "app_tour_skip",
                            enabled = !actions.busy,
                            onClick = actions.onSkip,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryTourButton(
    label: Int,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    LumaPrimaryActionButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun SecondaryTourButton(
    label: Int,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    LumaTextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Text(stringResource(label))
    }
}

private fun stepHeading(stepId: AppTourStepId): Int = when (stepId) {
    PLAN -> R.string.app_tour_heading_plan
    CAPTURE -> R.string.app_tour_heading_capture
    REVIEW -> R.string.app_tour_heading_review
}

private fun stepTag(stepId: AppTourStepId): String = when (stepId) {
    PLAN -> "app_tour_step_plan"
    CAPTURE -> "app_tour_step_capture"
    REVIEW -> "app_tour_step_review"
}
