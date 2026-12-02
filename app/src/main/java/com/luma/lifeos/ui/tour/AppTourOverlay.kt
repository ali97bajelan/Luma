package com.luma.lifeos.ui.tour

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.luma.lifeos.R
import com.luma.lifeos.tour.AppTourCapabilities
import com.luma.lifeos.tour.AppTourEntryOrigin
import com.luma.lifeos.tour.AppTourRouteActions
import com.luma.lifeos.tour.AppTourStepId
import com.luma.lifeos.tour.AppTourStepId.CAPTURE
import com.luma.lifeos.tour.AppTourStepId.PLAN
import com.luma.lifeos.tour.AppTourStepId.REVIEW
import com.luma.lifeos.ui.common.LumaCard
import com.luma.lifeos.ui.common.LumaPrimaryActionButton
import com.luma.lifeos.ui.common.LumaTextButton
import com.luma.lifeos.ui.common.LumaUi

@Composable
internal fun AppTourOverlay(
    origin: AppTourEntryOrigin,
    stepId: AppTourStepId,
    capabilities: AppTourCapabilities,
    actions: AppTourRouteActions,
    anchorBounds: Rect?,
    modifier: Modifier = Modifier,
) {
    val replay = origin == AppTourEntryOrigin.SETTINGS
    val title = stringResource(R.string.app_tour_title)
    val progress = stringResource(
        R.string.app_tour_progress,
        stepId.ordinal + 1,
        AppTourStepId.entries.size,
    )
    val heading = stringResource(stepHeading(stepId))
    val announcement = stringResource(R.string.app_tour_progress_announcement, progress, heading)
    val closeAction = if (replay) actions.onClose else actions.onSkip
    val focusManager = LocalFocusManager.current
    val primaryActionFocusRequester = remember(origin, stepId) { FocusRequester() }
    var enteredSession by remember(origin) { mutableStateOf(false) }
    var cardHasFocus by remember(origin, stepId) { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (stepId == PLAN) closeAction() else actions.onBack()
    }

    LaunchedEffect(origin, stepId) {
        if (!enteredSession) focusManager.clearFocus(force = true)
        androidx.compose.runtime.withFrameNanos { }
        runCatching { primaryActionFocusRequester.requestFocus() }
        enteredSession = true
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                paneTitle = title
                isTraversalGroup = true
            }
            .testTag("app_tour_overlay"),
    ) {
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val safeInsets = WindowInsets.safeDrawing
        val imeInsets = WindowInsets.ime
        val viewportBounds = Rect(
            left = maxOf(
                safeInsets.getLeft(density, layoutDirection),
                imeInsets.getLeft(density, layoutDirection),
            ).toFloat(),
            top = maxOf(safeInsets.getTop(density), imeInsets.getTop(density)).toFloat(),
            right = (
                constraints.maxWidth - maxOf(
                    safeInsets.getRight(density, layoutDirection),
                    imeInsets.getRight(density, layoutDirection),
                )
                ).toFloat(),
            bottom = (
                constraints.maxHeight - maxOf(
                    safeInsets.getBottom(density),
                    imeInsets.getBottom(density),
                )
                ).toFloat(),
        )
        val horizontalGutter = with(density) { LumaUi.PageGutter.toPx() }
        val verticalGutter = with(density) { LumaUi.GroupGap.toPx() }
        val safeBounds = Rect(
            left = viewportBounds.left + horizontalGutter,
            top = viewportBounds.top + verticalGutter,
            right = viewportBounds.right - horizontalGutter,
            bottom = viewportBounds.bottom - verticalGutter,
        )
        val maxCardWidth = minOf(
            with(density) { safeBounds.width.coerceAtLeast(0f).toDp() },
            LumaUi.ReadingWidth,
        )
        val maxCardHeight = with(density) { safeBounds.height.coerceAtLeast(0f).toDp() }
        val gapPx = with(density) { LumaUi.ContentGap.roundToPx() }
        var cardSize by remember(origin, stepId) { mutableStateOf(IntSize.Zero) }
        var cardBounds by remember(origin, stepId) { mutableStateOf(Rect.Zero) }
        val placement = remember(anchorBounds, safeBounds, viewportBounds, cardSize, gapPx, layoutDirection) {
            resolveTourPlacement(anchorBounds, safeBounds, viewportBounds, cardSize, gapPx, layoutDirection)
        }
        val spotlight = placement.spotlightBounds?.let { bounds ->
            val padding = with(density) { LumaUi.ContentGap.toPx() }
            Rect(
                left = (bounds.left - padding).coerceAtLeast(viewportBounds.left),
                top = (bounds.top - padding).coerceAtLeast(viewportBounds.top),
                right = (bounds.right + padding).coerceAtMost(viewportBounds.right),
                bottom = (bounds.bottom + padding).coerceAtMost(viewportBounds.bottom),
            )
        }

        val scrimColor = MaterialTheme.colorScheme.scrim
        val spotlightOutline = MaterialTheme.colorScheme.primary
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .testTag(if (spotlight == null) "app_tour_centered_scrim" else "app_tour_spotlight"),
        ) {
            drawRect(
                color = scrimColor.copy(alpha = 0.64f),
                topLeft = Offset(viewportBounds.left, viewportBounds.top),
                size = androidx.compose.ui.geometry.Size(viewportBounds.width, viewportBounds.height),
            )
            spotlight?.let { bounds ->
                val radius = CornerRadius(LumaUi.SectionRadius.toPx())
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(bounds.left, bounds.top),
                    size = androidx.compose.ui.geometry.Size(bounds.width, bounds.height),
                    cornerRadius = radius,
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = spotlightOutline,
                    topLeft = Offset(bounds.left, bounds.top),
                    size = androidx.compose.ui.geometry.Size(bounds.width, bounds.height),
                    cornerRadius = radius,
                    style = Stroke(width = with(density) { 2.dp.toPx() }),
                )
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(cardBounds) {
                    awaitEachGesture {
                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        if (!cardBounds.contains(down.position)) {
                            down.consume()
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                }
                .testTag("app_tour_overlay_blocker"),
        )

        val cardShape = MaterialTheme.shapes.large
        Box(
            modifier = Modifier
                .widthIn(max = maxCardWidth)
                .fillMaxWidth()
                .heightIn(max = maxCardHeight)
                .offset {
                    IntOffset(
                        placement.cardOffset.x.roundToInt(),
                        placement.cardOffset.y.roundToInt(),
                    )
                }
                .onSizeChanged { cardSize = it }
                .onGloballyPositioned { cardBounds = it.boundsInRoot() }
                .onFocusChanged { cardHasFocus = it.hasFocus || it.isFocused }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || event.key != Key.Tab) {
                        false
                    } else {
                        val direction = if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next
                        if (!focusManager.moveFocus(direction)) {
                            primaryActionFocusRequester.requestFocus()
                        }
                        true
                    }
                }
                .semantics {
                    paneTitle = title
                    isTraversalGroup = true
                }
                .testTag(if (spotlight == null) "app_tour_centered_fallback" else "app_tour_card"),
        ) {
            LumaCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (cardHasFocus) 2.dp else 0.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = cardShape,
                    ),
                shape = cardShape,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(stepTag(stepId))
                        .verticalScroll(rememberScrollState())
                        .padding(LumaUi.SectionPadding),
                    verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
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
                        IconButton(
                            onClick = closeAction,
                            enabled = !actions.busy,
                            modifier = Modifier.size(LumaUi.MinTouchTargetHeight)
                                .testTag("app_tour_header_close"),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    when (stepId) {
                        PLAN -> PlanLesson(capabilities, origin)
                        CAPTURE -> CaptureLesson(capabilities)
                        REVIEW -> ReviewLesson()
                    }
                    TourActions(
                        stepId = stepId,
                        capabilities = capabilities,
                        actions = actions,
                        replay = replay,
                        closeAction = closeAction,
                        primaryActionFocusRequester = primaryActionFocusRequester,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanLesson(
    capabilities: AppTourCapabilities,
    origin: AppTourEntryOrigin,
) {
    val todayLabel = stringResource(R.string.today)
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

    Column(verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap)) {
        Text(
            stringResource(R.string.app_tour_plan_body_all, todayLabel),
            style = MaterialTheme.typography.bodyLarge,
        )
        destinationList?.let { features ->
            Text(
                stringResource(R.string.app_tour_plan_features, todayLabel, features),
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

    Column(verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap)) {
        when {
            capabilities.moodCapture -> Text(
                stringResource(R.string.app_tour_capture_mood, moodLabel),
                style = MaterialTheme.typography.bodyLarge,
            )

            capabilities.memoryCapture -> Text(
                stringResource(R.string.app_tour_capture_memory, memoryLabel),
                style = MaterialTheme.typography.bodyLarge,
            )

            else -> Text(
                stringResource(R.string.app_tour_capture_unavailable, timelineLabel),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun ReviewLesson() {
    val timelineLabel = stringResource(R.string.timeline)
    Text(
        stringResource(R.string.app_tour_timeline_description, timelineLabel),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun TourActions(
    stepId: AppTourStepId,
    capabilities: AppTourCapabilities,
    actions: AppTourRouteActions,
    replay: Boolean,
    closeAction: () -> Unit,
    primaryActionFocusRequester: FocusRequester,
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
                    focusRequester = primaryActionFocusRequester,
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
                    focusRequester = primaryActionFocusRequester,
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
                            focusRequester = primaryActionFocusRequester,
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
                            focusRequester = primaryActionFocusRequester,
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
                            focusRequester = primaryActionFocusRequester,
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
    focusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    LumaPrimaryActionButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag(tag),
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

private fun stepTag(stepId: AppTourStepId): String = when (stepId) {
    PLAN -> "app_tour_step_plan"
    CAPTURE -> "app_tour_step_capture"
    REVIEW -> "app_tour_step_review"
}

private fun stepHeading(stepId: AppTourStepId): Int = when (stepId) {
    PLAN -> R.string.app_tour_heading_plan
    CAPTURE -> R.string.app_tour_heading_capture
    REVIEW -> R.string.app_tour_heading_review
}