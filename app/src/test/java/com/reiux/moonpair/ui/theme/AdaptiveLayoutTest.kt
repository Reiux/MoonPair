package com.reiux.moonpair.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun standardPortraitPhone_usesSinglePaneAndBottomBar() {
        val posture = computeWindowPosture(
            screenWidthDp = 412,
            screenHeightDp = 915,
            density = 3f,
            layoutInfo = null,
        )
        assertFalse(posture.isCompactWidth)
        assertFalse(posture.isCompactHeight)
        assertFalse(posture.isFlipCover)
        assertFalse(posture.isMediumWidth)
        assertFalse(posture.isExpandedWidth)
        assertFalse(posture.isWideWidth)
        assertFalse(posture.showNavigationRail)
    }

    @Test
    fun narrowBookCoverScreen_flagsCompactWidth() {
        val posture = computeWindowPosture(
            screenWidthDp = 320,
            screenHeightDp = 820,
            density = 3f,
            layoutInfo = null,
        )
        assertTrue(posture.isCompactWidth)
        assertFalse(posture.isCompactHeight)
        assertFalse(posture.isFlipCover)
        assertFalse(posture.isWideWidth)
    }

    @Test
    fun flipCoverScreen_flagsFlipCoverAndCompactHeight() {
        val posture = computeWindowPosture(
            screenWidthDp = 340,
            screenHeightDp = 340,
            density = 2.5f,
            layoutInfo = null,
        )
        assertTrue(posture.isCompactWidth)
        assertTrue(posture.isCompactHeight)
        assertTrue(posture.isFlipCover)
        assertFalse(posture.showNavigationRail)
    }

    @Test
    fun phoneLandscape_isWideWidthWithCompactHeightAndUsesRail() {
        val posture = computeWindowPosture(
            screenWidthDp = 840,
            screenHeightDp = 380,
            density = 3f,
            layoutInfo = null,
        )
        assertFalse(posture.isCompactWidth)
        assertTrue(posture.isCompactHeight)
        assertFalse(posture.isFlipCover)
        assertTrue(posture.isMediumWidth)
        assertTrue(posture.isExpandedWidth)
        assertTrue(posture.isWideWidth)
        assertTrue(posture.showNavigationRail)
    }

    @Test
    fun expandedTablet_enablesNavigationRailAndDefaultSplit() {
        val posture = computeWindowPosture(
            screenWidthDp = 1280,
            screenHeightDp = 800,
            density = 2f,
            layoutInfo = null,
        )
        assertTrue(posture.isMediumWidth)
        assertTrue(posture.isExpandedWidth)
        assertTrue(posture.showNavigationRail)
        assertTrue(posture.isTwoPaneContent)
        assertEquals(0.48f, posture.twoPaneStartWeight(0.48f, leadingRailDp = 84.dp), 0.001f)
        assertEquals(16.dp, posture.twoPaneHorizontalGap(16.dp))
    }

    @Test
    fun unfoldedFoldableAndTabletPortrait_usePhoneStyleBottomBarAndEdgeToEdgeSheets() {
        val portraitUnfolded = computeWindowPosture(
            screenWidthDp = 673,
            screenHeightDp = 841,
            density = 2.625f,
            layoutInfo = null,
        )
        assertTrue(portraitUnfolded.isMediumWidth)
        assertFalse(portraitUnfolded.isLandscape)
        assertFalse(portraitUnfolded.showNavigationRail)
        assertFalse(portraitUnfolded.isTwoPaneContent)
        assertEquals(androidx.compose.ui.unit.Dp.Unspecified, portraitUnfolded.adaptiveSheetMaxWidth(620.dp))

        val portraitTablet = computeWindowPosture(
            screenWidthDp = 800,
            screenHeightDp = 1280,
            density = 2f,
            layoutInfo = null,
        )
        assertFalse(portraitTablet.isLandscape)
        assertFalse(portraitTablet.showNavigationRail)
        assertFalse(portraitTablet.isTwoPaneContent)
        assertEquals(androidx.compose.ui.unit.Dp.Unspecified, portraitTablet.adaptiveSheetMaxWidth(620.dp))

        val landscapeUnfolded = computeWindowPosture(
            screenWidthDp = 841,
            screenHeightDp = 673,
            density = 2.625f,
            layoutInfo = null,
        )
        assertTrue(landscapeUnfolded.isLandscape)
        assertTrue(landscapeUnfolded.showNavigationRail)
        assertTrue(landscapeUnfolded.isTwoPaneContent)
        assertEquals(620.dp, landscapeUnfolded.adaptiveSheetMaxWidth(620.dp))
    }

    @Test
    fun verticalFold_alignsTwoPaneSplitAccountingForNavigationRail() {
        val posture = WindowPosture(
            screenWidthDp = 720,
            screenHeightDp = 820,
            isMediumWidth = true,
            isBookPosture = true,
            hasVerticalFold = true,
            hingeWidthDp = 24.dp,
            verticalHingeFraction = 0.5f,
        )
        // Hinge center at 360dp; after 84dp leading rail, available width is 636dp and center is at 276dp (~0.434)
        val weightWithRail = posture.twoPaneStartWeight(defaultWeight = 0.48f, leadingRailDp = 84.dp)
        assertEquals(276f / 636f, weightWithRail, 0.005f)
        assertEquals(32.dp, posture.twoPaneHorizontalGap(16.dp))
    }

    @Test
    fun horizontalFold_widensTabletopGapWhenHingeExceedsDefault() {
        val posture = WindowPosture(
            screenWidthDp = 412,
            screenHeightDp = 860,
            isTabletopPosture = true,
            hasHorizontalFold = true,
            hingeHeightDp = 20.dp,
            hingeTopDp = 420.dp,
            hingeBottomDp = 440.dp,
            horizontalHingeFraction = 0.5f,
        )
        assertEquals(28.dp, posture.tabletopVerticalGap(12.dp))
        assertEquals(336.dp, posture.tabletopTopPaneHeight(consumedTopDp = 84.dp))
        assertEquals(420.dp, posture.tabletopBottomPaneHeight())
    }

    @Test
    fun debugDeskMode_overridesWideLandscapeIntoTabletopAndDisablesSideBySideTwoPane() {
        val posture = computeWindowPosture(
            screenWidthDp = 841,
            screenHeightDp = 673,
            density = 2.625f,
            layoutInfo = null,
            forceDebugDeskMode = true,
        )
        assertTrue(posture.isTabletopPosture)
        assertTrue(posture.hasHorizontalFold)
        assertFalse(posture.isBookPosture)
        assertFalse(posture.isTwoPaneContent)
        assertFalse(posture.showNavigationRail)
        assertEquals(androidx.compose.ui.unit.Dp.Unspecified, posture.adaptiveSheetMaxWidth(620.dp))
        assertTrue(posture.adaptiveSheetMaxHeight() > 160.dp)
        assertEquals(246.5.dp, posture.tabletopTopPaneHeight(consumedTopDp = 84.dp))
    }

    @Test
    fun dialogSafePadding_centersEveryHeightSymmetricallyBetweenStatusAndNavBars() {
        // Real PKG110 portrait metrics: 1220x2712, statusBar=108px, cutout=92px, navBar=49px
        val screenH = 2712
        val pad = computeDialogSafePaddingPx(
            statusBarTopPx = 108,
            cutoutTopPx = 92,
            navBarBottomPx = 49,
            cutoutBottomPx = 0,
            imeBottomPx = 0,
            navBarLeftPx = 0,
            cutoutLeftPx = 0,
            navBarRightPx = 0,
            cutoutRightPx = 0,
        )
        assertEquals(0, pad[0])
        assertEquals(108, pad[1])
        assertEquals(0, pad[2])
        assertEquals(49, pad[3])

        // Simulate Compose DialogLayout.internalOnLayout$ui for short, medium, and tall dialogs
        val padTop = pad[1]
        val padBottom = pad[3]
        for (childH in listOf(420, 1100, 1872)) {
            val top = padTop + (screenH - childH - padTop - padBottom) / 2
            val bottom = top + childH
            val gapAbove = top - padTop
            val gapBelow = (screenH - padBottom) - bottom
            assertTrue("Expected symmetric vertical gaps for height=$childH (above=$gapAbove, below=$gapBelow)", kotlin.math.abs(gapAbove - gapBelow) <= 1)
        }
    }

    @Test
    fun dialogSafePadding_liftsAboveImeAndClearsLandscapeCutout() {
        val pad = computeDialogSafePaddingPx(
            statusBarTopPx = 72,
            cutoutTopPx = 0,
            navBarBottomPx = 49,
            cutoutBottomPx = 0,
            imeBottomPx = 900,
            navBarLeftPx = 0,
            cutoutLeftPx = 108,
            navBarRightPx = 49,
            cutoutRightPx = 0,
        )
        assertEquals(108, pad[0])
        assertEquals(72, pad[1])
        assertEquals(49, pad[2])
        assertEquals(900, pad[3])
    }
}
