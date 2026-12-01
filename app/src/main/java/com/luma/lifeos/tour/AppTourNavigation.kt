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

typealias AppTourDestinationContent = @Composable (
    origin: AppTourEntryOrigin,
    stepId: AppTourStepId,
    onClose: () -> Unit,
) -> Unit
