package com.reiux.moonpair.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import androidx.window.layout.WindowMetricsCalculator
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.extra.WindowDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape

/**
 * Window form-factor & foldable hinge posture shared across every screen via [LocalWindowPosture].
 * Covers standard phones, phone landscape, narrow foldable/flip cover screens, Desk Mode
 * (half-opened horizontal fold on book-style foldables & flip phones), unfolded book-style
 * foldables, and medium/expanded tablets.
 */
@Immutable
data class WindowPosture(
    val screenWidthDp: Int = 412,
    val screenHeightDp: Int = 915,
    val isCompactWidth: Boolean = false,
    val isCompactHeight: Boolean = false,
    val isFlipCover: Boolean = false,
    val isMediumWidth: Boolean = false,
    val isExpandedWidth: Boolean = false,
    val isBookPosture: Boolean = false,
    val isTabletopPosture: Boolean = false,
    val hasVerticalFold: Boolean = false,
    val hasHorizontalFold: Boolean = false,
    val hingeWidthDp: Dp = 0.dp,
    val hingeHeightDp: Dp = 0.dp,
    val hingeTopDp: Dp = 0.dp,
    val hingeBottomDp: Dp = 0.dp,
    val verticalHingeFraction: Float = 0.5f,
    val horizontalHingeFraction: Float = 0.5f,
) {
    /** True when the window is in landscape orientation (width >= height). */
    val isLandscape: Boolean get() = screenWidthDp >= screenHeightDp

    /** True on unfolded book-style foldables, tablets, and wide landscape windows (`>= 600dp`). */
    val isWideWidth: Boolean get() = isMediumWidth || isBookPosture

    /**
     * True when side-by-side two-pane content layout should be used (wide landscape >= 600dp,
     * or active half-opened book posture). Desk Mode ([isTabletopPosture]) always takes priority
     * over left/right two-pane so horizontal hinges split cleanly top-vs-bottom.
     */
    val isTwoPaneContent: Boolean
        get() = !isTabletopPosture && (isBookPosture || (isMediumWidth && isLandscape))

    /**
     * True when a side navigation rail should replace the bottom bar.
     * Portrait mode (phones, foldables, tablets) AND Desk Mode ([isTabletopPosture]) always keep
     * navigation at the bottom so no tabs straddle a horizontal hinge and the upper Desk Display
     * stays 100% full-width; flat wide landscape screens (`>= 600dp`) place navigation on the left rail.
     */
    val showNavigationRail: Boolean get() = isMediumWidth && isLandscape && !isTabletopPosture

    /**
     * Full edge-to-edge bottom sheet width in portrait (phones, foldables, tablets) AND Desk Mode;
     * centered capped width in flat wide landscape.
     */
    fun adaptiveSheetMaxWidth(landscapeMaxWidth: Dp = 620.dp): Dp {
        return if (isLandscape && isMediumWidth && !isTabletopPosture) landscapeMaxWidth else Dp.Unspecified
    }

    /**
     * Clamps bottom sheets strictly inside the flat lower half below the hinge in Desk Mode,
     * and leaves height unconstrained in normal modes.
     */
    fun adaptiveSheetMaxHeight(marginDp: Dp = 12.dp): Dp {
        return if (isTabletopPosture) {
            (tabletopBottomPaneHeight(defaultMinDp = 180.dp) - marginDp).coerceAtLeast(160.dp)
        } else {
            Dp.Unspecified
        }
    }

    /**
     * Clamps dialogs strictly inside the flat lower half below the hinge in Desk Mode,
     * leaving normal modes unconstrained.
     */
    fun adaptiveDialogMaxHeight(marginDp: Dp = 24.dp): Dp {
        return if (isTabletopPosture) {
            (tabletopBottomPaneHeight(defaultMinDp = 180.dp) - marginDp).coerceAtLeast(160.dp)
        } else {
            Dp.Unspecified
        }
    }

    /**
     * Preferred start-pane weight for two-pane Row layouts.
     * Aligns with a vertical hinge when present (compensating for optional side rail width).
     */
    fun twoPaneStartWeight(
        defaultWeight: Float = 0.48f,
        leadingRailDp: Dp = 0.dp,
    ): Float {
        if (!hasVerticalFold || screenWidthDp <= 0) return defaultWeight
        val availableWidth = (screenWidthDp - leadingRailDp.value).coerceAtLeast(1f)
        val hingeCenter = (verticalHingeFraction * screenWidthDp) - leadingRailDp.value
        val fraction = hingeCenter / availableWidth
        return fraction.coerceIn(0.35f, 0.65f)
    }

    /** Spacing between two side-by-side panes, widened when a physical vertical hinge sits between them. */
    fun twoPaneHorizontalGap(defaultGap: Dp = 16.dp): Dp {
        return if (hasVerticalFold && hingeWidthDp > defaultGap) hingeWidthDp + 8.dp else defaultGap
    }

    /** Spacing between top & bottom panes in Desk Mode (tabletop / flip flex). */
    fun tabletopVerticalGap(defaultGap: Dp = 12.dp): Dp {
        return if (hasHorizontalFold && hingeHeightDp > defaultGap) hingeHeightDp + 8.dp else defaultGap
    }

    /**
     * Exact height for the angled upper Desk Mode stage inside a container that starts
     * [consumedTopDp] below the top of the window (prefer measuring via [rememberDeskTopStageSpec]).
     * Aligns the visual divider with the physical horizontal hinge instead of drifting below it.
     */
    fun tabletopTopPaneHeight(consumedTopDp: Dp = 0.dp): Dp {
        val rawTop = if (hingeTopDp > 0.dp) hingeTopDp else (screenHeightDp * horizontalHingeFraction).dp
        val maxAllowed = (screenHeightDp * 0.56f).dp.coerceAtLeast(120.dp)
        return (rawTop - consumedTopDp).coerceIn(96.dp, maxAllowed)
    }

    /**
     * Exact remaining height below the physical horizontal hinge (useful for clamping Desk Mode
     * bottom sheets and Connection Popup strictly to the flat bottom half).
     */
    fun tabletopBottomPaneHeight(defaultMinDp: Dp = 180.dp): Dp {
        val rawBottom = if (hingeBottomDp > 0.dp) {
            (screenHeightDp.dp - hingeBottomDp)
        } else {
            ((1f - horizontalHingeFraction) * screenHeightDp).dp - tabletopVerticalGap(8.dp)
        }
        return rawBottom.coerceAtLeast(defaultMinDp)
    }
}

val LocalWindowPosture = staticCompositionLocalOf { WindowPosture() }

/**
 * Tracks a Desk Mode container's exact Y coordinate in window space (`coords.positionInWindow().y`,
 * which shares the exact coordinate space of `FoldingFeature.bounds.top`) and returns a
 * `(measureModifier, exactTopPaneHeight)` pair so the top stage always ends cleanly right above
 * the physical hinge regardless of display cutout, status bar, or TopAppBar height.
 */
@Composable
fun rememberDeskTopStageSpec(
    posture: WindowPosture,
    fallbackConsumedTopDp: Dp = 112.dp,
    hingeClearanceDp: Dp = 6.dp,
): Pair<Modifier, Dp> {
    val density = LocalDensity.current
    var measuredTopDp by remember(posture.screenWidthDp, posture.screenHeightDp) {
        mutableStateOf<Dp?>(null)
    }
    val measureModifier = Modifier.onGloballyPositioned { coords ->
        val topDp = with(density) { coords.positionInWindow().y.toDp() }
        if (topDp >= 0.dp && measuredTopDp != topDp) {
            measuredTopDp = topDp
        }
    }
    val consumedTop = measuredTopDp ?: fallbackConsumedTopDp
    val topHeight = (posture.tabletopTopPaneHeight(consumedTopDp = consumedTop) - hingeClearanceDp)
        .coerceAtLeast(96.dp)
    return measureModifier to topHeight
}

/**
 * Outer modifier for `ModalBottomSheet`: keeps the sheet host full-screen (anchored at the bottom
 * of the dialog window) and clear of the status bar. Desk Mode height clamping is applied inside
 * the sheet content slot via [adaptiveSheetContentMaxHeight] so the host box never shrinks upward.
 */
@Composable
fun adaptiveModalSheetModifier(): Modifier = Modifier.statusBarsPadding()

/**
 * Exact maximum height for the *inner* content slot of a bottom sheet in Desk Mode, subtracting
 * the live navigation-bar bottom inset plus the sheet wrapper's own header/drag-handle chrome so
 * the total rendered sheet stops flush right below `hingeBottomDp` with zero hinge overshoot.
 * Returns [Dp.Unspecified] outside Desk Mode.
 */
@Composable
fun adaptiveSheetContentMaxHeight(
    isHyperOs: Boolean,
    isExpressive: Boolean = false,
    hasDragHandle: Boolean = true,
): Dp {
    val posture = LocalWindowPosture.current
    if (!posture.isTabletopPosture) return Dp.Unspecified
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val chromeDp = when {
        isHyperOs -> 66.dp
        !hasDragHandle -> 10.dp
        isExpressive -> 48.dp
        else -> 24.dp
    }
    val available = posture.tabletopBottomPaneHeight(defaultMinDp = 180.dp) - navBottom - chromeDp - 8.dp
    return available.coerceAtLeast(140.dp)
}

/**
 * Exact maximum height for the scrollable body (`text = { ... }`) of a Material 3 `AlertDialog`
 * in Desk Mode, subtracting live navigation-bar inset plus `AlertDialog`'s own header, button row,
 * and vertical padding so the dialog never overshoots the horizontal hinge or clips its bottom row.
 */
@Composable
fun adaptiveAlertDialogBodyMaxHeight(hasIcon: Boolean = false): Dp {
    val posture = LocalWindowPosture.current
    if (!posture.isTabletopPosture) return Dp.Unspecified
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val chromeDp = if (hasIcon) 216.dp else 168.dp
    return (posture.tabletopBottomPaneHeight(defaultMinDp = 180.dp) - navBottom - chromeDp).coerceAtLeast(100.dp)
}

/**
 * Desk-Mode-aware HyperOS dialog wrapper.
 * - Outside Desk Mode, delegates 100% directly to Miuix [WindowDialog].
 * - In Desk Mode (`posture.isTabletopPosture`), Miuix's built-in `WindowDialog` opens a full-screen
 *   window that centers its card on screens `>= 600dp` regardless of window gravity; this wrapper
 *   renders a pixel-identical Miuix card anchored cleanly at [Alignment.BottomCenter] strictly
 *   below `hingeBottomDp`.
 */
@Composable
fun DeskAwareWindowDialog(
    show: Boolean,
    title: String? = null,
    summary: String? = null,
    onDismissRequest: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val posture = LocalWindowPosture.current
    if (!posture.isTabletopPosture) {
        WindowDialog(
            show = show,
            title = title,
            summary = summary,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            content = content,
        )
        return
    }
    var notifiedDismiss by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) notifiedDismiss = false
    }
    if (!show) return
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val maxCardHeight = (posture.tabletopBottomPaneHeight(defaultMinDp = 180.dp) - navBottom - 20.dp).coerceAtLeast(160.dp)
    val finishOnce: () -> Unit = {
        if (!notifiedDismiss) {
            notifiedDismiss = true
            onDismissFinished?.invoke()
        }
    }
    DisposableEffect(Unit) {
        onDispose { finishOnce() }
    }
    val dismissAll: () -> Unit = {
        onDismissRequest?.invoke()
        finishOnce()
    }
    Dialog(
        onDismissRequest = dismissAll,
        properties = EdgeToEdgeDialogProperties,
    ) {
        ApplyDeskModeDialogGravity()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissAll,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = miuixShape(28.dp),
                color = MiuixTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .then(dialogMotionEntranceModifier())
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!title.isNullOrBlank()) {
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.SemiBold),
                            color = MiuixTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (!summary.isNullOrBlank()) {
                        Text(
                            text = summary,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    content()
                }
            }
        }
    }
}

/**
 * Shared edge-to-edge [DialogProperties] so every Compose `AlertDialog` / `Dialog` draws its
 * dim scrim seamlessly behind both the status bar and gesture navigation bar and spans clean
 * horizontal margins instead of Android's narrow ~312 dp platform default width.
 */
val EdgeToEdgeDialogProperties = DialogProperties(
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
)

/**
 * GPU-composited theme-native dialog entrance motion:
 * - Material 3 Expressive: authentic `MaterialTheme.motionScheme.defaultSpatialSpec()` spring
 *   scale (0.90 -> 1.0) + gentle vertical rise + `fastEffectsSpec()` alpha fade.
 * - HyperOS: crisp damped Miuix spring slide-up + scale.
 * - Acoustic Studio / Monolith: taut, non-bouncy precision entrance.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun dialogMotionEntranceModifier(): Modifier {
    val style = MoondropDesign.style
    val posture = LocalWindowPosture.current
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return Modifier

    val initialScale = when (style) {
        AppThemeStyle.EXPRESSIVE -> 0.88f
        AppThemeStyle.HYPEROS -> 0.94f
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> 0.95f
    }
    val initialOffsetPx = with(density) {
        when {
            posture.isTabletopPosture -> 28.dp.toPx()
            style == AppThemeStyle.EXPRESSIVE -> 18.dp.toPx()
            style == AppThemeStyle.HYPEROS -> 20.dp.toPx()
            else -> 12.dp.toPx()
        }
    }

    val scaleAnim = remember { Animatable(initialScale) }
    val offsetYAnim = remember { Animatable(initialOffsetPx) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val spatialSpec = when (style) {
            AppThemeStyle.EXPRESSIVE -> motion.defaultSpatialSpec<Float>()
            AppThemeStyle.HYPEROS -> spring(dampingRatio = 0.88f, stiffness = 420f)
            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> spring(dampingRatio = 0.96f, stiffness = 520f)
        }
        val effectsSpec = motion.fastEffectsSpec<Float>()
        launch { scaleAnim.animateTo(1f, animationSpec = spatialSpec) }
        launch { offsetYAnim.animateTo(0f, animationSpec = spatialSpec) }
        launch { alphaAnim.animateTo(1f, animationSpec = effectsSpec) }
    }

    return Modifier.graphicsLayer {
        scaleX = scaleAnim.value
        scaleY = scaleAnim.value
        translationY = offsetYAnim.value
        alpha = alphaAnim.value
        transformOrigin = if (posture.isTabletopPosture) {
            TransformOrigin(0.5f, 0.85f)
        } else {
            TransformOrigin.Center
        }
    }
}

/**
 * Standard modifier for edge-to-edge Compose dialogs (`AlertDialog` and custom `Dialog` cards):
 * respects system bar & IME insets, spans cleanly across phone widths with 16 dp margins, caps
 * comfortably on tablets/foldables, clamps strictly below the hinge in Desk Mode, and applies
 * smooth GPU-composited M3E / theme-native entrance motion.
 */
@Composable
fun adaptiveEdgeToEdgeDialogModifier(maxWidth: Dp = 520.dp): Modifier {
    val posture = LocalWindowPosture.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val maxDialogHeight = if (posture.isTabletopPosture) {
        (posture.tabletopBottomPaneHeight(defaultMinDp = 180.dp) - navBottom - 20.dp).coerceAtLeast(160.dp)
    } else {
        posture.adaptiveDialogMaxHeight()
    }
    return Modifier
        .then(
            if (posture.isTabletopPosture) {
                Modifier
                    .navigationBarsPadding()
                    .imePadding()
            } else {
                // Outside Desk Mode, ApplyDeskModeDialogGravity() sizes the dialog window to
                // MATCH_PARENT x MATCH_PARENT and applies live system-bar/cutout/IME padding
                // directly on DialogLayout so DialogLayout.internalOnLayout centers the card
                // symmetrically inside the exact safe visual area with zero inset feedback jumps.
                Modifier
            },
        )
        .padding(horizontal = 16.dp, vertical = if (posture.isTabletopPosture) 8.dp else 16.dp)
        .widthIn(max = maxWidth)
        .fillMaxWidth()
        .heightIn(max = maxDialogHeight)
        .then(dialogMotionEntranceModifier())
}

/**
 * Pure safe-area inset math for centered full-screen Compose dialog windows:
 * returns `[left, top, right, bottom]` pixel paddings for `DialogLayout` so its built-in
 * centering (`y = padTop + (H - childH - padTop - padBottom) / 2`) places every dialog card
 * at the exact visual midpoint between the status bar/cutout and the navigation bar (or IME).
 */
internal fun computeDialogSafePaddingPx(
    statusBarTopPx: Int,
    cutoutTopPx: Int,
    navBarBottomPx: Int,
    cutoutBottomPx: Int,
    imeBottomPx: Int,
    navBarLeftPx: Int,
    cutoutLeftPx: Int,
    navBarRightPx: Int,
    cutoutRightPx: Int,
): IntArray = intArrayOf(
    maxOf(navBarLeftPx, cutoutLeftPx).coerceAtLeast(0),
    maxOf(statusBarTopPx, cutoutTopPx).coerceAtLeast(0),
    maxOf(navBarRightPx, cutoutRightPx).coerceAtLeast(0),
    maxOf(navBarBottomPx, cutoutBottomPx, imeBottomPx).coerceAtLeast(0),
)

private fun extractDialogSafePaddingPx(insets: WindowInsetsCompat): IntArray {
    val status = insets.getInsets(WindowInsetsCompat.Type.statusBars())
    val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
    val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
    val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
    return computeDialogSafePaddingPx(
        statusBarTopPx = status.top,
        cutoutTopPx = cutout.top,
        navBarBottomPx = nav.bottom,
        cutoutBottomPx = cutout.bottom,
        imeBottomPx = ime.bottom,
        navBarLeftPx = nav.left,
        cutoutLeftPx = cutout.left,
        navBarRightPx = nav.right,
        cutoutRightPx = cutout.right,
    )
}

/**
 * Configures the enclosing Compose Dialog (`AlertDialog`, `Dialog`, or `DeskAwareWindowDialog`)
 * once on attach for true edge-to-edge system bars (transparent status & navigation bars, cutout
 * coverage, zero legacy XML window animation conflict) on Android 8–17:
 * - Outside Desk Mode: sizes the window to `MATCH_PARENT x MATCH_PARENT` (`lp.y = 0`) and applies
 *   live `[statusBars | displayCutout]` top padding and `[navigationBars | displayCutout | ime]`
 *   bottom padding directly onto Compose's `DialogLayout` via a non-destructive insets listener on
 *   its parent container (`android.R.id.content`). Because `DialogLayout.internalOnLayout` centers
 *   its Compose child inside `(height - padTop - padBottom)`, every short, tall, scrolling, and
 *   IME-lifted dialog sits at the exact visual midpoint with zero `WRAP_CONTENT` inset flicker.
 * - In Desk Mode (`isTabletopPosture`): anchors the dialog cleanly at the bottom below the hinge.
 */
@Composable
fun ApplyDeskModeDialogGravity() {
    val posture = LocalWindowPosture.current
    val view = LocalView.current
    DisposableEffect(view, posture.isTabletopPosture, posture.screenWidthDp, posture.screenHeightDp) {
        val dialogLayout = view.parent as? View
        val window = (dialogLayout as? DialogWindowProvider)?.window
        val contentHost = dialogLayout?.parent as? View
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.setWindowAnimations(0)
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION")
            window.statusBarColor = AndroidColor.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = AndroidColor.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }

            val lp = window.attributes
            var changed = false
            val targetCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                0
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                lp.layoutInDisplayCutoutMode != targetCutoutMode
            ) {
                lp.layoutInDisplayCutoutMode = targetCutoutMode
                changed = true
            }

            val targetWidth = WindowManager.LayoutParams.MATCH_PARENT
            val targetHeight = if (posture.isTabletopPosture) {
                WindowManager.LayoutParams.WRAP_CONTENT
            } else {
                WindowManager.LayoutParams.MATCH_PARENT
            }
            val targetGravity = if (posture.isTabletopPosture) {
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            } else {
                Gravity.CENTER
            }
            if (lp.width != targetWidth ||
                lp.height != targetHeight ||
                lp.gravity != targetGravity ||
                lp.y != 0
            ) {
                lp.width = targetWidth
                lp.height = targetHeight
                lp.gravity = targetGravity
                lp.y = 0
                changed = true
            }
            if (changed) {
                window.attributes = lp
            }

            if (posture.isTabletopPosture) {
                if (dialogLayout.paddingLeft != 0 ||
                    dialogLayout.paddingTop != 0 ||
                    dialogLayout.paddingRight != 0 ||
                    dialogLayout.paddingBottom != 0
                ) {
                    dialogLayout.setPadding(0, 0, 0, 0)
                }
            } else {
                val applySafePadding: (WindowInsetsCompat?) -> Unit = { rawInsets ->
                    if (rawInsets != null) {
                        val pad = extractDialogSafePaddingPx(rawInsets)
                        if (dialogLayout.paddingLeft != pad[0] ||
                            dialogLayout.paddingTop != pad[1] ||
                            dialogLayout.paddingRight != pad[2] ||
                            dialogLayout.paddingBottom != pad[3]
                        ) {
                            dialogLayout.setPadding(pad[0], pad[1], pad[2], pad[3])
                        }
                    }
                }
                // Seed immediately on frame 1 before initial measure/draw using dialog or host insets
                val initialInsets = ViewCompat.getRootWindowInsets(window.decorView)
                    ?: view.context.findHostActivity()?.window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
                applySafePadding(initialInsets)

                if (contentHost != null) {
                    ViewCompat.setOnApplyWindowInsetsListener(contentHost) { v, insets ->
                        applySafePadding(insets)
                        ViewCompat.onApplyWindowInsets(v, insets)
                    }
                    ViewCompat.requestApplyInsets(contentHost)
                }
            }
        }
        onDispose {
            if (contentHost != null) {
                ViewCompat.setOnApplyWindowInsetsListener(contentHost, null)
            }
        }
    }
}

/**
 * Window insets for Material 3 [androidx.compose.material3.ModalBottomSheet] content:
 * - Never includes top status-bar padding inside the sheet surface (avoids an empty band above the
 *   drag handle; place `Modifier.statusBarsPadding()` on the sheet itself instead).
 * - Only adds horizontal display-cutout padding when the screen is narrow enough for the sheet to
 *   reach the screen edges (avoids lopsided left/right margins inside centered wide landscape sheets).
 */
@Composable
fun adaptiveSheetWindowInsets(sheetMaxWidthDp: Int = 620): WindowInsets {
    val posture = LocalWindowPosture.current
    val bottomNav = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
    return if (posture.screenWidthDp < sheetMaxWidthDp + 48) {
        bottomNav.union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
    } else {
        bottomNav
    }
}

internal fun computeWindowPosture(
    screenWidthDp: Int,
    screenHeightDp: Int,
    density: Float,
    layoutInfo: WindowLayoutInfo?,
    forceDebugDeskMode: Boolean = false,
): WindowPosture {
    val safeDensity = density.coerceAtLeast(0.5f)
    val safeWidthDp = screenWidthDp.coerceAtLeast(1)
    val safeHeightDp = screenHeightDp.coerceAtLeast(1)

    if (forceDebugDeskMode) {
        val simulatedHingeHeight = 12.dp
        val half = safeHeightDp / 2f
        return WindowPosture(
            screenWidthDp = safeWidthDp,
            screenHeightDp = safeHeightDp,
            isCompactWidth = safeWidthDp < 360,
            isCompactHeight = safeHeightDp < 480,
            isFlipCover = safeWidthDp < 440 && safeHeightDp < 480,
            isMediumWidth = safeWidthDp >= 600,
            isExpandedWidth = safeWidthDp >= 840,
            isBookPosture = false,
            isTabletopPosture = true,
            hasVerticalFold = false,
            hasHorizontalFold = true,
            hingeWidthDp = 0.dp,
            hingeHeightDp = simulatedHingeHeight,
            hingeTopDp = (half - 6f).dp,
            hingeBottomDp = (half + 6f).dp,
            verticalHingeFraction = 0.5f,
            horizontalHingeFraction = 0.5f,
        )
    }

    val foldingFeature = layoutInfo?.displayFeatures
        ?.filterIsInstance<FoldingFeature>()
        ?.firstOrNull()

    val isVerticalFold = foldingFeature?.orientation == FoldingFeature.Orientation.VERTICAL
    val isHorizontalFold = foldingFeature?.orientation == FoldingFeature.Orientation.HORIZONTAL
    val isHalfOpened = foldingFeature?.state == FoldingFeature.State.HALF_OPENED

    val hingeWidthDp = if (foldingFeature != null && isVerticalFold) {
        (foldingFeature.bounds.width() / safeDensity).dp
    } else {
        0.dp
    }
    val hingeHeightDp = if (foldingFeature != null && isHorizontalFold) {
        (foldingFeature.bounds.height() / safeDensity).dp
    } else {
        0.dp
    }
    val hingeTopDp = if (foldingFeature != null && isHorizontalFold) {
        (foldingFeature.bounds.top / safeDensity).dp
    } else {
        0.dp
    }
    val hingeBottomDp = if (foldingFeature != null && isHorizontalFold) {
        (foldingFeature.bounds.bottom / safeDensity).dp
    } else {
        0.dp
    }

    val verticalHingeFraction = if (foldingFeature != null && isVerticalFold) {
        val centerDp = foldingFeature.bounds.exactCenterX() / safeDensity
        (centerDp / safeWidthDp.toFloat()).coerceIn(0.30f, 0.70f)
    } else {
        0.5f
    }

    val horizontalHingeFraction = if (foldingFeature != null && isHorizontalFold) {
        val centerDp = foldingFeature.bounds.exactCenterY() / safeDensity
        (centerDp / safeHeightDp.toFloat()).coerceIn(0.30f, 0.70f)
    } else {
        0.5f
    }

    return WindowPosture(
        screenWidthDp = safeWidthDp,
        screenHeightDp = safeHeightDp,
        isCompactWidth = safeWidthDp < 360,
        isCompactHeight = safeHeightDp < 480,
        isFlipCover = safeWidthDp < 440 && safeHeightDp < 480,
        isMediumWidth = safeWidthDp >= 600,
        isExpandedWidth = safeWidthDp >= 840,
        isBookPosture = isVerticalFold && isHalfOpened,
        isTabletopPosture = isHorizontalFold && isHalfOpened,
        hasVerticalFold = isVerticalFold,
        hasHorizontalFold = isHorizontalFold,
        hingeWidthDp = hingeWidthDp,
        hingeHeightDp = hingeHeightDp,
        hingeTopDp = hingeTopDp,
        hingeBottomDp = hingeBottomDp,
        verticalHingeFraction = verticalHingeFraction,
        horizontalHingeFraction = horizontalHingeFraction,
    )
}

@Volatile
private var lastObservedWindowLayoutInfo: WindowLayoutInfo? = null

@Composable
fun rememberWindowPosture(): WindowPosture {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current.density
    val activity = context.findHostActivity()
    val debugDeskMode by AppPreferences.debugPreviewDeskMode.collectAsState()

    val layoutInfo by produceState<WindowLayoutInfo?>(
        initialValue = lastObservedWindowLayoutInfo,
        key1 = activity,
    ) {
        if (activity == null) {
            value = null
            return@produceState
        }
        try {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { info ->
                    lastObservedWindowLayoutInfo = info
                    value = info
                }
        } catch (_: Throwable) {
            value = lastObservedWindowLayoutInfo
        }
    }

    val windowBounds = remember(activity, configuration.screenWidthDp, configuration.screenHeightDp, configuration.orientation) {
        if (activity != null) {
            runCatching { WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(activity).bounds }.getOrNull()
        } else {
            null
        }
    }
    val effectiveWidthDp = if (windowBounds != null && density > 0f) {
        (windowBounds.width() / density).toInt().coerceAtLeast(1)
    } else {
        configuration.screenWidthDp
    }
    val effectiveHeightDp = if (windowBounds != null && density > 0f) {
        (windowBounds.height() / density).toInt().coerceAtLeast(1)
    } else {
        configuration.screenHeightDp
    }

    return computeWindowPosture(
        screenWidthDp = effectiveWidthDp,
        screenHeightDp = effectiveHeightDp,
        density = density,
        layoutInfo = layoutInfo,
        forceDebugDeskMode = BuildConfig.DEBUG && debugDeskMode,
    )
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
