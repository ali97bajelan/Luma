package com.luma.lifeos.ui.tour

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

enum class AppTourAnchor {
    TODAY_TAB,
    MOOD_CAPTURE,
    MEMORY_CAPTURE,
    TIMELINE_TAB,
}

internal data class TourAnchorMeasurement(
    val ownerEntryId: String,
    val bounds: Rect,
    val coordinates: LayoutCoordinates,
)

typealias TourAnchorModifier = (AppTourAnchor) -> Modifier

internal data class TourPlacement(
    val cardOffset: Offset,
    val spotlightBounds: Rect?,
)

internal fun resolveTourPlacement(
    anchor: Rect?,
    safeBounds: Rect,
    cardSize: IntSize,
    gapPx: Int,
    layoutDirection: LayoutDirection,
): TourPlacement = resolveTourPlacement(
    anchor = anchor,
    safeBounds = safeBounds,
    anchorVisibleBounds = safeBounds,
    cardSize = cardSize,
    gapPx = gapPx,
    layoutDirection = layoutDirection,
)

internal fun resolveTourPlacement(
    anchor: Rect?,
    safeBounds: Rect,
    anchorVisibleBounds: Rect,
    cardSize: IntSize,
    gapPx: Int,
    layoutDirection: LayoutDirection,
): TourPlacement {
    val width = cardSize.width.toFloat()
    val height = cardSize.height.toFloat()
    val centered = TourPlacement(
        cardOffset = Offset(
            x = centeredCoordinate(safeBounds.left, safeBounds.right, width),
            y = centeredCoordinate(safeBounds.top, safeBounds.bottom, height),
        ),
        spotlightBounds = null,
    )

    if (anchor == null || anchor.isEmpty || !anchor.isContainedIn(anchorVisibleBounds) ||
        width > safeBounds.width || height > safeBounds.height
    ) {
        return centered
    }

    val gap = gapPx.coerceAtLeast(0).toFloat()
    val below = anchor.bottom + gap
    val above = anchor.top - gap - height
    val top = when {
        below + height <= safeBounds.bottom -> below
        above >= safeBounds.top -> above
        else -> return centered
    }
    val requestedLeft = when (layoutDirection) {
        LayoutDirection.Ltr -> anchor.left
        LayoutDirection.Rtl -> anchor.right - width
    }
    val left = requestedLeft.coerceIn(safeBounds.left, safeBounds.right - width)

    return TourPlacement(
        cardOffset = Offset(left, top),
        spotlightBounds = anchor,
    )
}

private fun Rect.isContainedIn(bounds: Rect): Boolean =
    left >= bounds.left && top >= bounds.top && right <= bounds.right && bottom <= bounds.bottom

private fun centeredCoordinate(start: Float, end: Float, size: Float): Float =
    (start + (end - start - size) / 2f).coerceAtLeast(start)

/**
 * Reports a target only when it is attached and fully visible through its clipping ancestors.
 * The owner key prevents measurements from one Today entry being reused by another.
 */
internal fun Modifier.reportTourAnchor(
    ownerEntryId: String,
    anchor: AppTourAnchor,
    rootCoordinates: () -> LayoutCoordinates?,
    currentOwnerEntryId: () -> String?,
    onMeasurement: (AppTourAnchor, TourAnchorMeasurement?) -> Unit,
): Modifier = onGloballyPositioned { target ->
    val root = rootCoordinates()
    if (root == null || !root.isAttached || !target.isAttached ||
        currentOwnerEntryId() != ownerEntryId
    ) {
        onMeasurement(anchor, null)
        return@onGloballyPositioned
    }

    val bounds = root.localBoundingBoxOf(target, clipBounds = false)
    val visibleBounds = root.localBoundingBoxOf(target, clipBounds = true)
    if (bounds.isEmpty || bounds != visibleBounds) {
        onMeasurement(anchor, null)
    } else {
        onMeasurement(anchor, TourAnchorMeasurement(ownerEntryId, visibleBounds, target))
    }
}