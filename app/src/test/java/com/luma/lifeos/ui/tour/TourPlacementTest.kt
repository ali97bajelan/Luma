package com.luma.lifeos.ui.tour

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TourPlacementTest {
    @Test fun prefersBelowWhenTheCardFits() {
        val anchor = Rect(200f, 100f, 300f, 140f)

        val placement = resolveTourPlacement(
            anchor = anchor,
            safeBounds = Rect(0f, 0f, 1000f, 1000f),
            cardSize = IntSize(300, 200),
            gapPx = 16,
            layoutDirection = LayoutDirection.Ltr,
        )

        assertEquals(Offset(200f, 156f), placement.cardOffset)
        assertEquals(anchor, placement.spotlightBounds)
    }

    @Test fun usesAboveWhenThereIsNotEnoughRoomBelow() {
        val anchor = Rect(300f, 820f, 400f, 860f)

        val placement = resolveTourPlacement(
            anchor = anchor,
            safeBounds = Rect(0f, 0f, 1000f, 1000f),
            cardSize = IntSize(300, 300),
            gapPx = 16,
            layoutDirection = LayoutDirection.Ltr,
        )

        assertEquals(Offset(300f, 504f), placement.cardOffset)
        assertEquals(anchor, placement.spotlightBounds)
    }

    @Test fun clampsTheCardToTheSafeAreaAtEitherHorizontalEdge() {
        val anchor = Rect(450f, 100f, 490f, 140f)
        val safeBounds = Rect(0f, 0f, 500f, 700f)

        val ltr = resolveTourPlacement(
            anchor,
            safeBounds,
            IntSize(300, 200),
            16,
            LayoutDirection.Ltr,
        )
        val rtl = resolveTourPlacement(
            anchor,
            safeBounds,
            IntSize(300, 200),
            16,
            LayoutDirection.Rtl,
        )

        assertEquals(Offset(200f, 156f), ltr.cardOffset)
        assertEquals(Offset(190f, 156f), rtl.cardOffset)
    }

    @Test fun usesVisibleAnchorOutsideCardGuttersAndKeepsTheCardInsideSafeArea() {
        val anchor = Rect(8f, 600f, 80f, 650f)

        val placement = resolveTourPlacement(
            anchor = anchor,
            safeBounds = Rect(32f, 32f, 468f, 668f),
            anchorVisibleBounds = Rect(0f, 0f, 500f, 700f),
            cardSize = IntSize(300, 200),
            gapPx = 16,
            layoutDirection = LayoutDirection.Ltr,
        )

        assertEquals(Offset(32f, 384f), placement.cardOffset)
        assertEquals(anchor, placement.spotlightBounds)
    }

    @Test fun centersWhenTheAnchorIsMissing() {
        val placement = resolveTourPlacement(
            anchor = null,
            safeBounds = Rect(100f, 50f, 900f, 850f),
            cardSize = IntSize(300, 200),
            gapPx = 16,
            layoutDirection = LayoutDirection.Ltr,
        )

        assertEquals(Offset(350f, 350f), placement.cardOffset)
        assertNull(placement.spotlightBounds)
    }

    @Test fun centersWhenTheAnchorIsClippedByTheSafeArea() {
        val placement = resolveTourPlacement(
            anchor = Rect(-5f, 100f, 80f, 160f),
            safeBounds = Rect(0f, 0f, 500f, 700f),
            cardSize = IntSize(300, 200),
            gapPx = 16,
            layoutDirection = LayoutDirection.Ltr,
        )

        assertEquals(Offset(100f, 250f), placement.cardOffset)
        assertNull(placement.spotlightBounds)
    }

    @Test fun centersWhenTheCardFitsOnNeitherSideOfTheAnchor() {
        val placement = resolveTourPlacement(
            anchor = Rect(200f, 280f, 300f, 320f),
            safeBounds = Rect(0f, 0f, 500f, 600f),
            cardSize = IntSize(300, 280),
            gapPx = 16,
            layoutDirection = LayoutDirection.Ltr,
        )

        assertEquals(Offset(100f, 160f), placement.cardOffset)
        assertNull(placement.spotlightBounds)
    }
}