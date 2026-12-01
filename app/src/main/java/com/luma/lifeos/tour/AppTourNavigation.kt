package com.luma.lifeos.tour

import androidx.compose.runtime.Composable

enum class AppTourEntryOrigin(val routeValue: String) {
    AUTOMATIC("automatic"),
    SETTINGS("settings");

    internal companion object {
        fun fromRouteValue(value: String?): AppTourEntryOrigin? =
            entries.firstOrNull { it.routeValue == value }
    }
}

data class AppTourAutomaticEntry(
    val requestId: Long,
    val stepId: AppTourStepId,
)

data class AppTourCapabilities(
    val tasks: Boolean,
    val habits: Boolean,
    val focus: Boolean,
    val calendar: Boolean,
    val moodCapture: Boolean,
    val memoryCapture: Boolean,
    val quickCapture: Boolean,
    val weeklyReview: Boolean,
)

data class AppTourRouteActions(
    val busy: Boolean = false,
    val onContinue: () -> Unit,
    val onBack: () -> Unit,
    val onSkip: () -> Unit,
    val onClose: () -> Unit,
    val onDone: () -> Unit,
    val onGoToday: () -> Unit,
    val onTryMood: () -> Unit,
)

typealias AppTourDestinationContent = @Composable (
    origin: AppTourEntryOrigin,
    stepId: AppTourStepId,
    capabilities: AppTourCapabilities,
    actions: AppTourRouteActions,
) -> Unit
