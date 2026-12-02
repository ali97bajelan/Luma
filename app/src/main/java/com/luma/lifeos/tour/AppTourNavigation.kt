package com.luma.lifeos.tour

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect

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
    val shouldPresent: Boolean = true,
    val restoreValidationPending: Boolean = false,
    val holdRestoredSessionUntilConsumed: Boolean = false,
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

internal const val APP_TOUR_SESSION_KEY = "app_tour_session"

internal data class AppTourSession(
    val sessionId: String,
    val origin: AppTourEntryOrigin,
    val stepId: AppTourStepId,
) {
    fun encode(): String = "$sessionId:${origin.routeValue}:${stepId.storageId}"

    companion object {
        fun decode(value: String?): AppTourSession? {
            val parts = value?.split(':') ?: return null
            if (parts.size != 3 || parts[0].isBlank()) return null
            val origin = AppTourEntryOrigin.fromRouteValue(parts[1]) ?: return null
            val stepId = AppTourStepId.fromStorageId(parts[2]) ?: return null
            return AppTourSession(parts[0], origin, stepId)
        }
    }
}

typealias AppTourOverlayContent = @Composable (
    origin: AppTourEntryOrigin,
    stepId: AppTourStepId,
    capabilities: AppTourCapabilities,
    actions: AppTourRouteActions,
    anchorBounds: Rect?,
) -> Unit
