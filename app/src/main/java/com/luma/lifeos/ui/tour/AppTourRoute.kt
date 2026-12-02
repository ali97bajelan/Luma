package com.luma.lifeos.ui.tour

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import com.luma.lifeos.tour.AppTourCapabilities
import com.luma.lifeos.tour.AppTourEntryOrigin
import com.luma.lifeos.tour.AppTourRouteActions
import com.luma.lifeos.tour.AppTourStepId

/**
 * Compatibility entry point for callers that still render tour content directly.
 * The app shell uses [AppTourOverlay] so anchors and the scrim share one root.
 */
@Composable
fun AppTourRoute(
    origin: AppTourEntryOrigin,
    stepId: AppTourStepId,
    capabilities: AppTourCapabilities,
    actions: AppTourRouteActions,
    modifier: Modifier = Modifier,
    anchorBounds: Rect? = null,
) {
    AppTourOverlay(
        origin = origin,
        stepId = stepId,
        capabilities = capabilities,
        actions = actions,
        anchorBounds = anchorBounds,
        modifier = modifier,
    )
}
