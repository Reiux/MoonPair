package com.reiux.moonpair

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.BluetoothMonitorService
import com.reiux.moonpair.bluetooth.ComtureLedMode
import com.reiux.moonpair.bluetooth.DacFilterMode
import com.reiux.moonpair.bluetooth.DeviceProfiles
import com.reiux.moonpair.bluetooth.DualConnectedHost
import com.reiux.moonpair.bluetooth.GainLevel
import com.reiux.moonpair.bluetooth.KnownMoondropDevice
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.SquiglinkEqParser
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.bluetooth.UsbLedStyle
import com.reiux.moonpair.network.FirmwareUpdateChecker
import com.reiux.moonpair.network.FirmwareUpdateInfo
import com.reiux.moonpair.network.MeasuredCurve
import com.reiux.moonpair.network.TargetLibraryRepository
import com.reiux.moonpair.prefs.AppColorSpec
import com.reiux.moonpair.prefs.AppLanguage
import com.reiux.moonpair.prefs.AppPaletteStyle
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppSettings
import com.reiux.moonpair.prefs.AppThemeMode
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.prefs.StudioAccent
import com.reiux.moonpair.service.EqPresetTileService
import com.reiux.moonpair.ui.components.AncButtonSettingsSheet
import com.reiux.moonpair.ui.components.AncModeSelector
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.reiux.moonpair.ui.components.BadgedDevicesIcon
import com.reiux.moonpair.ui.components.DeviceControlsHub
import com.reiux.moonpair.ui.components.UsbDeviceControlsHub
import com.reiux.moonpair.ui.components.DevicePickerBottomSheet
import com.reiux.moonpair.ui.components.SingleEarbudUnavailableDialog
import com.reiux.moonpair.ui.screens.TouchSettingsActivity
import com.reiux.moonpair.ui.components.AppThemeBackdrop
import com.reiux.moonpair.ui.components.BatteryStatCard
import com.reiux.moonpair.ui.components.ColorSwatchGrid
import com.reiux.moonpair.ui.components.ConnectionStatusPill
import com.reiux.moonpair.ui.components.EarbudProductHero
import com.reiux.moonpair.ui.components.ExpressiveFilledShape
import com.reiux.moonpair.ui.components.ExpressiveSwitch
import com.reiux.moonpair.ui.components.FloatingBarTab
import com.reiux.moonpair.ui.components.GainLevelSelector
import com.reiux.moonpair.ui.components.HyperOsBatteryCard
import com.reiux.moonpair.ui.components.LiquidFloatingBottomBar
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedHeroBatteryStrip
import com.reiux.moonpair.ui.components.ThemedHomeEqPreview
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSectionHeader
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.components.ThemedSelectableChip
import com.reiux.moonpair.ui.components.ThemedSlider
import com.reiux.moonpair.ui.components.ThemedSpinner
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
import com.reiux.moonpair.ui.popup.PopupActivity
import com.reiux.moonpair.ui.screens.AboutTabScreen
import com.reiux.moonpair.ui.screens.AdvancedSettingsActivity
import com.reiux.moonpair.ui.screens.EqScreen
import com.reiux.moonpair.ui.screens.OnboardingActivity
import com.reiux.moonpair.ui.screens.PerAppProfilesActivity
import com.reiux.moonpair.ui.screens.SoundStudioActivity
import com.reiux.moonpair.ui.screens.ThemeSettingsActivity
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.reiux.moonpair.ui.components.LocalThemeTransitionController
import com.reiux.moonpair.ui.components.ThemeTransitionHost
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.reiux.moonpair.ui.components.liquid.rememberDeviceCornerRadius
import com.reiux.moonpair.ui.screens.AdvancedSettingsScreen
import com.reiux.moonpair.ui.screens.PerAppProfilesRoute
import com.reiux.moonpair.ui.screens.SoundStudioRoute
import com.reiux.moonpair.ui.screens.ThemeSettingsScreen
import com.reiux.moonpair.ui.screens.TouchSettingsScreen
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalReducedMotion
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.MoonPairTheme
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import com.reiux.moonpair.usb.UsbEchoAClient
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator as MiuixInfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar as MiuixNavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiuixNavigationBarItem
import top.yukonga.miuix.kmp.basic.SmallTopAppBar as MiuixSmallTopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.extra.WindowDropdown
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.miuixShape

private sealed interface HyperOsNavRoute : NavKey {
    data object Main : HyperOsNavRoute
    data class TouchSettings(val initialIsLeft: Boolean) : HyperOsNavRoute
    data object ThemeSettings : HyperOsNavRoute
    data object AdvancedSettings : HyperOsNavRoute
    data object SoundStudio : HyperOsNavRoute
    data object PerAppProfiles : HyperOsNavRoute
}

private val HyperOsBackStackSaver = listSaver<SnapshotStateList<NavKey>, String>(
    save = { stack ->
        stack.mapNotNull { key ->
            when (key) {
                HyperOsNavRoute.Main -> "Main"
                is HyperOsNavRoute.TouchSettings -> "TouchSettings:${key.initialIsLeft}"
                HyperOsNavRoute.ThemeSettings -> "ThemeSettings"
                HyperOsNavRoute.AdvancedSettings -> "AdvancedSettings"
                HyperOsNavRoute.SoundStudio -> "SoundStudio"
                HyperOsNavRoute.PerAppProfiles -> "PerAppProfiles"
                else -> null
            }
        }
    },
    restore = { saved ->
        val restored = saved.mapNotNull { token ->
            when {
                token == "Main" -> HyperOsNavRoute.Main
                token.startsWith("TouchSettings:") -> {
                    val isLeft = token.substringAfter("TouchSettings:").toBooleanStrictOrNull() ?: true
                    HyperOsNavRoute.TouchSettings(initialIsLeft = isLeft)
                }
                token == "ThemeSettings" -> HyperOsNavRoute.ThemeSettings
                token == "AdvancedSettings" -> HyperOsNavRoute.AdvancedSettings
                token == "SoundStudio" -> HyperOsNavRoute.SoundStudio
                token == "PerAppProfiles" -> HyperOsNavRoute.PerAppProfiles
                else -> null
            }
        }.toMutableList()
        if (restored.isEmpty() || restored.first() != HyperOsNavRoute.Main) {
            restored.removeAll { it == HyperOsNavRoute.Main }
            restored.add(0, HyperOsNavRoute.Main)
        }
        mutableStateListOf<NavKey>().apply { addAll(restored) }
    },
)

private enum class HomeTab(@StringRes val labelRes: Int, val monoCode: String) {
    DEVICE(R.string.tab_device, "DEV"),
    EQUALIZER(R.string.tab_equalizer, "EQ"),
    SETTINGS(R.string.tab_settings, "CFG"),
    ABOUT(R.string.tab_about, "INFO"),
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppPreferences.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        if (savedInstanceState == null && !AppPreferences.settings.value.onboardingCompleted) {
            startActivity(Intent(this, OnboardingActivity::class.java))
        }

        handleUsbLaunchIntent(intent)
        handleRecipeLaunchIntent(intent)

        setContent {
            ThemeTransitionHost {
                MoonPairTheme {
                    MoonPairRootHost()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUsbLaunchIntent(intent)
        handleRecipeLaunchIntent(intent)
    }

    private fun handleRecipeLaunchIntent(intent: Intent?) {
        val uriStr = intent?.dataString ?: return
        val decoded = com.reiux.moonpair.bluetooth.TuningRecipeCodec.decode(uriStr) ?: return
        pendingIncomingRecipe.value = decoded
    }

    companion object {
        internal val pendingIncomingRecipe = kotlinx.coroutines.flow.MutableStateFlow<com.reiux.moonpair.bluetooth.TuningRecipeV1?>(null)
    }

    private fun handleUsbLaunchIntent(intent: Intent?) {
        if (intent?.action != UsbManager.ACTION_USB_DEVICE_ATTACHED) return
        val device: UsbDevice? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
        } catch (_: Throwable) {
            null
        }
        if (UsbEchoAClient.isSupportedUsbDevice(device) && device != null) {
            MoondropProtocolClient.refreshKnownDevices(this)
            UsbEchoAClient.connect(this, device, requestPermissionIfNeeded = true)
        }
    }
}

@Composable
private fun MoonPairRootHost() {
    val context = LocalContext.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val layoutDirection = LocalLayoutDirection.current

    // 1:1 BakaSU / MIUIX NavDisplay predictive-back host — used exclusively for the HyperOS theme
    val backStack = rememberSaveable(saver = HyperOsBackStackSaver) {
        mutableStateListOf<NavKey>(HyperOsNavRoute.Main)
    }
    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }
    fun pushHyperOsRoute(route: HyperOsNavRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    val navCornerRadius = rememberDeviceCornerRadius(defaultRadius = 0.dp)
    val backdropColor = tokens.canvas
    val navEffects = remember(navCornerRadius, backdropColor) {
        NavDisplayEffects(
            enableCornerClip = true,
            cornerClipRadius = navCornerRadius,
            cornerClipMode = NavCornerClipMode.Leading,
            dimAmount = 0.5f,
            backdropColor = backdropColor,
            blockInputDuringTransition = false,
        )
    }
    val swipeBackDirection = when (layoutDirection) {
        androidx.compose.ui.unit.LayoutDirection.Rtl -> NavSwipeDirection.RightToLeft
        androidx.compose.ui.unit.LayoutDirection.Ltr -> NavSwipeDirection.LeftToRight
    }

    NavDisplay(
        backStack = backStack,
        onBack = popBack,
        transition = NavTransitions.MiuixDefault,
        effects = navEffects,
    ) {
        entry<HyperOsNavRoute.Main>(swipeDismiss = NavSwipeDirection.None) {
            MoonPairApp(
                onOpenTouchSettings = { isLeft ->
                    if (style == AppThemeStyle.HYPEROS) {
                        pushHyperOsRoute(HyperOsNavRoute.TouchSettings(initialIsLeft = isLeft))
                    } else {
                        context.startActivity(TouchSettingsActivity.createIntent(context, initialLeft = isLeft))
                    }
                },
                onOpenThemeSettings = {
                    if (style == AppThemeStyle.HYPEROS) {
                        pushHyperOsRoute(HyperOsNavRoute.ThemeSettings)
                    } else {
                        context.startActivity(Intent(context, ThemeSettingsActivity::class.java))
                    }
                },
                onOpenAdvancedSettings = {
                    if (style == AppThemeStyle.HYPEROS) {
                        pushHyperOsRoute(HyperOsNavRoute.AdvancedSettings)
                    } else {
                        context.startActivity(Intent(context, AdvancedSettingsActivity::class.java))
                    }
                },
                onOpenSoundStudio = {
                    if (style == AppThemeStyle.HYPEROS) {
                        pushHyperOsRoute(HyperOsNavRoute.SoundStudio)
                    } else {
                        context.startActivity(Intent(context, SoundStudioActivity::class.java))
                    }
                },
                onOpenPerAppProfiles = {
                    if (style == AppThemeStyle.HYPEROS) {
                        pushHyperOsRoute(HyperOsNavRoute.PerAppProfiles)
                    } else {
                        context.startActivity(Intent(context, PerAppProfilesActivity::class.java))
                    }
                },
            )
        }
        entry<HyperOsNavRoute.TouchSettings>(swipeDismiss = swipeBackDirection) { route ->
            TouchSettingsScreen(
                initialIsLeft = route.initialIsLeft,
                onBack = popBack,
            )
        }
        entry<HyperOsNavRoute.ThemeSettings>(swipeDismiss = swipeBackDirection) {
            val settings by AppPreferences.settings.collectAsState()
            ThemeSettingsScreen(
                settings = settings,
                onBack = popBack,
                onSelectThemeStyle = { AppPreferences.setThemeStyle(context, it) },
                onSelectStudioAccent = { AppPreferences.setStudioAccent(context, it) },
                onSelectThemeMode = { AppPreferences.setThemeMode(context, it) },
                onToggleAmoledDark = { AppPreferences.setAmoledDark(context, it) },
                onToggleFloatingNavBar = { AppPreferences.setHyperOsFloatingNavBar(context, it) },
                onToggleLiteVisualEffects = { AppPreferences.setLiteVisualEffects(context, it) },
                onToggleDynamicColor = { AppPreferences.setUseDynamicColor(context, it) },
                onToggleHyperOsMonet = { AppPreferences.setUseHyperOsMonet(context, it) },
                onSelectColorSpec = { AppPreferences.setColorSpec(context, it) },
                onSelectPaletteStyle = { AppPreferences.setPaletteStyle(context, it) },
                onSelectSeedColorArgb = { AppPreferences.setSeedColorArgb(context, it) },
            )
        }
        entry<HyperOsNavRoute.AdvancedSettings>(swipeDismiss = swipeBackDirection) {
            val state by MoondropStateStore.state.collectAsState()
            val settings by AppPreferences.settings.collectAsState()
            AdvancedSettingsScreen(
                state = state,
                settings = settings,
                onUpdateAncMap = { AppPreferences.setCustomAncMap(context, it) },
                onToggleForceShowWind = { AppPreferences.setForceShowWindToggle(context, it) },
                onUpdateGainMap = { AppPreferences.setCustomGainMap(context, it) },
                onUpdateSpatialLabel = { idx, label -> AppPreferences.setSpatialTrackingLabel(context, idx, label) },
                onToggleSimulateOtherEarbuds = { enabled ->
                    if (BuildConfig.DEBUG) {
                        if (enabled) AppPreferences.setSimulateNoDevices(context, false)
                        AppPreferences.setSimulateSecondEarbud(context, false)
                        AppPreferences.setSimulateOtherEarbuds(context, enabled)
                        MoondropProtocolClient.refreshKnownDevices(context)
                        if (enabled) {
                            MoondropProtocolClient.switchToDevice(context, MoondropStateStore.SIM_PUDDING_MAC)
                        }
                    }
                },
                onToggleSimulateOfficialUsbDacs = { enabled ->
                    if (BuildConfig.DEBUG) {
                        if (enabled) AppPreferences.setSimulateNoDevices(context, false)
                        AppPreferences.setSimulateOfficialUsbDacs(context, enabled)
                        MoondropProtocolClient.refreshKnownDevices(context)
                        if (enabled) {
                            MoondropProtocolClient.switchToDevice(context, MoondropStateStore.SIM_DAWN_PRO_2_MAC)
                        }
                    }
                },
                onToggleSimulateNoDevices = { enabled ->
                    if (BuildConfig.DEBUG) {
                        if (enabled) {
                            AppPreferences.setSimulateSecondEarbud(context, false)
                            AppPreferences.setSimulateOtherEarbuds(context, false)
                            AppPreferences.setSimulateOfficialUsbDacs(context, false)
                        }
                        AppPreferences.setSimulateNoDevices(context, enabled)
                        MoondropProtocolClient.refreshKnownDevices(context)
                        if (!enabled) {
                            MoondropProtocolClient.refreshStatusNow(context, userInitiated = false)
                        }
                    }
                },
                onResetAllMappings = { AppPreferences.resetCustomMappings(context) },
                onBack = popBack,
            )
        }
        entry<HyperOsNavRoute.SoundStudio>(swipeDismiss = swipeBackDirection) {
            SoundStudioRoute(onBack = popBack)
        }
        entry<HyperOsNavRoute.PerAppProfiles>(swipeDismiss = swipeBackDirection) {
            PerAppProfilesRoute(onBack = popBack)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MoonPairApp(
    onOpenTouchSettings: (Boolean) -> Unit,
    onOpenThemeSettings: () -> Unit,
    onOpenAdvancedSettings: () -> Unit,
    onOpenSoundStudio: () -> Unit,
    onOpenPerAppProfiles: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by MoondropStateStore.state.collectAsState()
    val settings by AppPreferences.settings.collectAsState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var currentTab by rememberSaveable { mutableStateOf(HomeTab.DEVICE) }
    var originalCurve by remember { mutableStateOf<MeasuredCurve?>(null) }
    var activeTargetCurve by remember {
        mutableStateOf(settings.lastTargetId?.let { TargetLibraryRepository.getCachedCurve(it) })
    }
    var showDevicePickerSheet by rememberSaveable { mutableStateOf(false) }

    // Pre-warm / re-localize the Target Response Library cache whenever app or system language changes
    val configLocaleTag = LocalConfiguration.current.locales.get(0)?.toLanguageTag().orEmpty()
    LaunchedEffect(settings.appLanguage, configLocaleTag) {
        TargetLibraryRepository.fetchCatalog(
            forceRefresh = false,
            activeLocale = LocaleHelper.resolveActiveLocale(context),
        )
    }

    LaunchedEffect(settings.lastTargetId, settings.appLanguage, configLocaleTag) {
        val targetId = settings.lastTargetId
        if (targetId == null) {
            activeTargetCurve = null
        } else {
            val cached = TargetLibraryRepository.getCachedCurve(targetId)
            if (cached != null) {
                activeTargetCurve = cached
            } else {
                activeTargetCurve = TargetLibraryRepository.loadCurveById(
                    id = targetId,
                    activeLocale = LocaleHelper.resolveActiveLocale(context),
                )
            }
        }
    }

    LaunchedEffect(
        state.deviceName,
        state.macAddress,
        state.isUsbDevice,
        state.isConnected,
        settings.customFrCurves,
        settings.activeRigIdByDac,
    ) {
        val activeKey = if (state.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: state.macAddress else state.macAddress
        val activeRigId = if (state.isUsbDevice) settings.activeRigIdByDac[activeKey] else null
        val customFr = AppPreferences.resolveCustomFrFor(activeKey, activeRigId)
        if (customFr != null) {
            originalCurve = customFr.toMeasuredCurve()
        } else {
            val profile = DeviceProfiles.resolve(state.deviceName)
            val path = profile.originalCurvePath
            originalCurve = if (!path.isNullOrBlank()) {
                TargetLibraryRepository.loadOriginalModelCurve(profile.displayModel, path)
            } else {
                null
            }
        }
    }

    val incomingDeepLinkRecipe by MainActivity.pendingIncomingRecipe.collectAsState()
    var lastIncomingRecipe by remember { mutableStateOf<com.reiux.moonpair.bluetooth.TuningRecipeV1?>(null) }
    if (incomingDeepLinkRecipe != null) lastIncomingRecipe = incomingDeepLinkRecipe
    val activeDeepLinkRecipe = incomingDeepLinkRecipe ?: lastIncomingRecipe
    if (activeDeepLinkRecipe != null) {
        val activeKey = if (state.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: state.macAddress else state.macAddress
        val activeRigId = if (state.isUsbDevice) settings.activeRigIdByDac[activeKey] else null
        com.reiux.moonpair.ui.components.ImportTuningRecipeSheet(
            show = incomingDeepLinkRecipe != null,
            initialRecipe = activeDeepLinkRecipe,
            state = state,
            activeCustomFr = AppPreferences.resolveCustomFrFor(activeKey, activeRigId),
            onPreviewProfile = { MoondropProtocolClient.previewEqProfile(it, persistToCache = false) },
            onSaveAndApply = { name, profile ->
                AppPreferences.saveCustomEqPreset(context, name, profile, sourceDevice = state.deviceName)
                if (state.isConnected) MoondropProtocolClient.applyEqProfile(profile)
                EqPresetTileService.requestRefresh(context)
            },
            onDismiss = { MainActivity.pendingIncomingRecipe.value = null },
        )
    }

    val bluetoothPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
            )
        } else {
            emptyArray()
        }
    }
    val requiredPermissions = remember {
        buildList {
            addAll(bluetoothPermissions)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    fun checkBluetoothPermissions(): Boolean = bluetoothPermissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun checkBackgroundRestricted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val am = context.getSystemService(android.app.ActivityManager::class.java)
        return am?.isBackgroundRestricted == true
    }

    var hasBluetoothPermissions by remember { mutableStateOf(checkBluetoothPermissions()) }
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var isBackgroundRestricted by remember { mutableStateOf(checkBackgroundRestricted()) }

    // Auto-sync battery & earbud status every time the app resumes or returns from background!
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = checkBluetoothPermissions()
                hasBluetoothPermissions = granted
                hasOverlayPermission = Settings.canDrawOverlays(context)
                isBackgroundRestricted = checkBackgroundRestricted()
                if (granted) {
                    val curSettings = AppPreferences.settings.value
                    if (curSettings.onboardingCompleted &&
                        curSettings.backgroundMonitorEnabled &&
                        !MoondropStateStore.state.value.isMonitoring
                    ) {
                        BluetoothMonitorService.start(context)
                    }
                    MoondropProtocolClient.refreshStatusNow(
                        context = context,
                        userInitiated = false,
                        autoRequestUsbPermissionOnce = true,
                    )
                } else {
                    MoondropProtocolClient.refreshKnownDevices(context)
                    if (UsbEchoAClient.findAttachedSupportedDevices(context).isNotEmpty()) {
                        UsbEchoAClient.refreshStatus(
                            context = context,
                            userInitiated = false,
                            autoRequestPermissionOnce = true,
                        )
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        hasBluetoothPermissions = checkBluetoothPermissions()
        if (hasBluetoothPermissions) {
            if (AppPreferences.settings.value.backgroundMonitorEnabled) {
                BluetoothMonitorService.start(context)
            }
            scanPairedMoondrop(context)
        }
    }

    val motionScheme = MaterialTheme.motionScheme
    val snackbarHostState = remember { SnackbarHostState() }
    val posture = LocalWindowPosture.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val miuixScrollBehavior = if (style == AppThemeStyle.HYPEROS) MiuixScrollBehavior() else null
    val canvasColor = tokens.canvas
    val pageBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !settings.liteVisualEffects) {
        rememberLayerBackdrop {
            drawRect(canvasColor)
            drawContent()
        }
    } else {
        null
    }
    // Keep HyperOS Liquid Glass Floating Navigation Bar centered at the bottom on phones, foldables,
    // and tablets alike whenever enabled on Android 13+; use the side rail when disabled or in other themes.
    val useHyperOsFloatingBottomBar = style == AppThemeStyle.HYPEROS &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        settings.hyperOsFloatingNavBar
    val isWideLayout = posture.showNavigationRail && !useHyperOsFloatingBottomBar

    val navTabMeta = listOf(
        Triple(HomeTab.DEVICE, Icons.Rounded.Headphones, stringResource(HomeTab.DEVICE.labelRes)),
        Triple(HomeTab.EQUALIZER, Icons.Rounded.Equalizer, stringResource(HomeTab.EQUALIZER.labelRes)),
        Triple(HomeTab.SETTINGS, Icons.Rounded.Settings, stringResource(HomeTab.SETTINGS.labelRes)),
        Triple(HomeTab.ABOUT, Icons.Rounded.Info, stringResource(HomeTab.ABOUT.labelRes)),
    )

    val refreshDeviceAction: () -> Unit = {
        if (state.isUsbDevice) {
            UsbEchoAClient.refreshStatus(context, userInitiated = true)
        } else if (!hasBluetoothPermissions) {
            permissionLauncher.launch(requiredPermissions)
        } else {
            MoondropProtocolClient.refreshStatusNow(context, userInitiated = true)
        }
    }

    val previewPopupAction: () -> Unit = {
        var canOpen = true
        if (!state.isConnected) {
            if (BuildConfig.DEBUG) {
                MoondropStateStore.loadDemoSpaceTravel2()
            } else {
                canOpen = false
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_connect_preview_popup))
                }
            }
        }
        if (canOpen) {
            context.startActivity(
                Intent(context, PopupActivity::class.java).apply {
                    putExtra(PopupActivity.EXTRA_IS_PREVIEW, true)
                },
            )
        }
    }

    val reconnectDeviceAction: () -> Unit = {
        val targetLabel = state.deviceName
            .replace("MOONDROP ", "", ignoreCase = true)
            .trim()
            .ifBlank { state.deviceName.ifBlank { context.getString(R.string.app_name) } }
        val showImmediateToast: () -> Unit = {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.fb_reconnecting, targetLabel),
                    duration = SnackbarDuration.Short,
                )
            }
        }
        val showOutcomeToast: (String, Boolean) -> Unit = { message, showOpenBt ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val res = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = if (showOpenBt) context.getString(R.string.action_bluetooth) else null,
                    duration = if (showOpenBt) SnackbarDuration.Long else SnackbarDuration.Short,
                )
                if (res == SnackbarResult.ActionPerformed) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    } catch (_: Throwable) {
                    }
                }
            }
        }
        if (state.isUsbDevice || UsbEchoAClient.findAttachedSupportedDevices(context).isNotEmpty()) {
            showImmediateToast()
            MoondropProtocolClient.reconnectActiveDevice(context, showOutcomeToast)
        } else if (!hasBluetoothPermissions) {
            permissionLauncher.launch(requiredPermissions)
        } else {
            showImmediateToast()
            MoondropProtocolClient.reconnectActiveDevice(context, showOutcomeToast)
        }
    }

    // Adaptive Root Shell wrapped in AppThemeBackdrop so atmospheric wash / true black / Monet surface flow edge-to-edge
    AppThemeBackdrop(
        showAura = currentTab == HomeTab.DEVICE || currentTab == HomeTab.EQUALIZER,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
        ) {
            if (isWideLayout) {
                when (style) {
                    AppThemeStyle.EXPRESSIVE -> {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(
                                    if (posture.isCompactHeight) 2.dp else 8.dp,
                                    Alignment.CenterVertically,
                                ),
                            ) {
                                navTabMeta.forEach { (tab, icon, label) ->
                                    val isSelected = currentTab == tab
                                    NavigationRailItem(
                                        selected = isSelected,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(icon, contentDescription = null) },
                                        label = {
                                            Text(
                                                text = label,
                                                style = if (isSelected) {
                                                    MaterialTheme.typography.labelMediumEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelMedium
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }

                    AppThemeStyle.HYPEROS -> {
                        val indicatorShape = miuixShape(14.dp)
                        val railSpacing = if (posture.isCompactHeight) 6.dp else 14.dp
                        val pillHeight = if (posture.isCompactHeight) 28.dp else 32.dp
                        Row(modifier = Modifier.fillMaxHeight()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(tokens.canvas)
                                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(76.dp)
                                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(railSpacing, Alignment.CenterVertically),
                                ) {
                                    navTabMeta.forEach { (tab, icon, label) ->
                                        val selected = currentTab == tab
                                        val pillBg by animateColorAsState(
                                            targetValue = if (selected) tokens.accentFill else Color.Transparent,
                                            label = "hyperRailBg_${tab.name}",
                                        )
                                        val fgTint by animateColorAsState(
                                            targetValue = if (selected) tokens.accent else tokens.fgMuted,
                                            label = "hyperRailFg_${tab.name}",
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .semantics(mergeDescendants = true) {
                                                    role = Role.Tab
                                                    this.selected = selected
                                                }
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { currentTab = tab },
                                                )
                                                .padding(vertical = if (posture.isCompactHeight) 2.dp else 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(if (posture.isCompactHeight) 2.dp else 4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 48.dp, height = pillHeight)
                                                    .clip(indicatorShape)
                                                    .background(pillBg),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = fgTint,
                                                    modifier = Modifier.size(21.dp),
                                                )
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = fgTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(0.75.dp)
                                    .background(tokens.divider),
                            )
                        }
                    }

                    AppThemeStyle.STUDIO -> {
                        val railSpacing = if (posture.isCompactHeight) 6.dp else 14.dp
                        Row(modifier = Modifier.fillMaxHeight()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(tokens.canvas)
                                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(74.dp)
                                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(railSpacing, Alignment.CenterVertically),
                                ) {
                                    navTabMeta.forEach { (tab, icon, label) ->
                                        val selected = currentTab == tab
                                        val bg by animateColorAsState(
                                            targetValue = if (selected) tokens.glass else Color.Transparent,
                                            label = "studioRailBg_${tab.name}",
                                        )
                                        val fg by animateColorAsState(
                                            targetValue = if (selected) tokens.accent else tokens.fgMuted,
                                            label = "studioRailFg_${tab.name}",
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .semantics(mergeDescendants = true) {
                                                    role = Role.Tab
                                                    this.selected = selected
                                                }
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { currentTab = tab },
                                                )
                                                .padding(vertical = if (posture.isCompactHeight) 2.dp else 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(if (posture.isCompactHeight) 2.dp else 4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 46.dp, height = if (posture.isCompactHeight) 28.dp else 30.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(bg)
                                                    .then(
                                                        if (selected) Modifier.border(0.5.dp, tokens.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                                        else Modifier,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = fg,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            Text(
                                                text = label,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) tokens.fgPrimary else tokens.fgMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(0.5.dp)
                                    .background(tokens.border),
                            )
                        }
                    }

                    AppThemeStyle.MONOLITH -> {
                        val railSpacing = if (posture.isCompactHeight) 8.dp else 18.dp
                        Row(modifier = Modifier.fillMaxHeight()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(tokens.canvas)
                                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(72.dp)
                                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(railSpacing, Alignment.CenterVertically),
                                ) {
                                    navTabMeta.forEach { (tab, icon, label) ->
                                        val selected = currentTab == tab
                                        val iconTint by animateColorAsState(
                                            targetValue = if (selected) tokens.accent else tokens.fgMuted,
                                            label = "monoRailIcon_${tab.name}",
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { currentTab = tab },
                                                )
                                                .padding(vertical = if (posture.isCompactHeight) 2.dp else 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(if (posture.isCompactHeight) 2.dp else 4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) tokens.accent else Color.Transparent),
                                            )
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = iconTint,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = tab.monoCode,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                letterSpacing = 0.6.sp,
                                                color = if (selected) tokens.fgPrimary else tokens.fgMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(tokens.divider),
                            )
                        }
                    }
                }
            }

            // No BackHandler on MainActivity: Android SystemUI handles native Back-to-Home Predictive Back
            // on every root tab, and native Cross-Activity Predictive Back on SoundStudio / Advanced / Onboarding!
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        when {
                            !isWideLayout && !posture.isCompactHeight && !posture.isTabletopPosture && style == AppThemeStyle.EXPRESSIVE ->
                                Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                            !isWideLayout && !posture.isCompactHeight && !posture.isTabletopPosture && style == AppThemeStyle.HYPEROS && miuixScrollBehavior != null ->
                                Modifier.nestedScroll(miuixScrollBehavior.nestedScrollConnection)
                            else -> Modifier
                        },
                    ),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .then(if (isWideLayout) Modifier.navigationBarsPadding() else Modifier)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    if (isWideLayout) WindowInsetsSides.End else WindowInsetsSides.Horizontal,
                                ),
                            ),
                    ) { data ->
                        val isReconnectingToast = data.visuals.message.endsWith("…") || data.visuals.message.endsWith("...")
                        val isBluetoothActionToast = data.visuals.actionLabel != null
                        val reducedMotion = LocalReducedMotion.current
                        val spinAngle = if (style == AppThemeStyle.EXPRESSIVE || reducedMotion) {
                            0f
                        } else {
                            rememberInfiniteTransition(label = "toastSpin").animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 900, easing = LinearEasing),
                                ),
                                label = "toastSpinAngle",
                            ).value
                        }
                        val toastSurfaceColor = if (style == AppThemeStyle.EXPRESSIVE) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            tokens.cardElevated
                        }
                        val toastContentColor = if (style == AppThemeStyle.EXPRESSIVE) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            tokens.fgPrimary
                        }
                        val toastBorderColor = if (style == AppThemeStyle.EXPRESSIVE) {
                            MaterialTheme.colorScheme.outlineVariant
                        } else {
                            tokens.border
                        }
                        Surface(
                            shape = when (style) {
                                AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.cardRadius)
                                AppThemeStyle.HYPEROS -> miuixShape(18.dp)
                                AppThemeStyle.STUDIO -> RoundedCornerShape(14.dp)
                                AppThemeStyle.EXPRESSIVE -> CircleShape
                            },
                            color = toastSurfaceColor,
                            contentColor = toastContentColor,
                            border = if (style == AppThemeStyle.EXPRESSIVE) {
                                null
                            } else {
                                BorderStroke(if (style == AppThemeStyle.STUDIO) 0.75.dp else 1.dp, toastBorderColor)
                            },
                            shadowElevation = if (style == AppThemeStyle.EXPRESSIVE) 3.dp else 10.dp,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .widthIn(max = 520.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 10.dp,
                                    end = if (data.visuals.actionLabel != null) 8.dp else 18.dp,
                                    top = 8.dp,
                                    bottom = 8.dp,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val toastIconShape = when (style) {
                                    AppThemeStyle.EXPRESSIVE -> when {
                                        isReconnectingToast -> MaterialShapes.Sunny.toShape()
                                        isBluetoothActionToast -> MaterialShapes.Gem.toShape()
                                        else -> MaterialShapes.Clover4Leaf.toShape()
                                    }
                                    AppThemeStyle.HYPEROS -> miuixShape(10.dp)
                                    AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
                                    AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(toastIconShape)
                                        .background(
                                            when (style) {
                                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.primaryContainer
                                                AppThemeStyle.MONOLITH -> Color.Transparent
                                                AppThemeStyle.STUDIO -> tokens.glass
                                                AppThemeStyle.HYPEROS -> tokens.accentFill
                                            },
                                        )
                                        .then(
                                            when (style) {
                                                AppThemeStyle.MONOLITH -> Modifier.border(1.dp, tokens.border, toastIconShape)
                                                AppThemeStyle.STUDIO -> Modifier.border(0.5.dp, tokens.border, toastIconShape)
                                                else -> Modifier
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (style == AppThemeStyle.EXPRESSIVE && isReconnectingToast) {
                                        LoadingIndicator(
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else if (style == AppThemeStyle.HYPEROS && isReconnectingToast) {
                                        ThemedSpinner(size = 16.dp)
                                    } else {
                                        Icon(
                                            imageVector = when {
                                                isBluetoothActionToast -> Icons.Rounded.Bluetooth
                                                isReconnectingToast -> Icons.Rounded.Refresh
                                                else -> Icons.Rounded.Check
                                            },
                                            contentDescription = null,
                                            tint = if (style == AppThemeStyle.EXPRESSIVE) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                tokens.accent
                                            },
                                            modifier = Modifier
                                                .size(16.dp)
                                                .then(
                                                    if (isReconnectingToast) {
                                                        Modifier.graphicsLayer { rotationZ = spinAngle }
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                        )
                                    }
                                }
                                Text(
                                    text = data.visuals.message,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = toastContentColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                data.visuals.actionLabel?.let { actionLabel ->
                                    if (style == AppThemeStyle.EXPRESSIVE) {
                                        Button(
                                            onClick = { data.performAction() },
                                            shapes = ButtonDefaults.shapes(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Text(
                                                text = actionLabel,
                                                style = MaterialTheme.typography.labelMediumEmphasized,
                                            )
                                        }
                                    } else {
                                        val snackActionShape = when (style) {
                                            AppThemeStyle.HYPEROS -> miuixShape(12.dp)
                                            AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
                                            AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                                            AppThemeStyle.EXPRESSIVE -> CircleShape
                                        }
                                        Surface(
                                            onClick = { data.performAction() },
                                            shape = snackActionShape,
                                            color = tokens.accent,
                                            modifier = Modifier.clip(snackActionShape),
                                        ) {
                                            Text(
                                                text = if (style == AppThemeStyle.MONOLITH) actionLabel.uppercase() else actionLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                                ),
                                                color = tokens.accentOn,
                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                topBar = {
                    when (style) {
                        AppThemeStyle.EXPRESSIVE -> {
                            val titleText = when (currentTab) {
                                HomeTab.DEVICE -> stringResource(R.string.app_name)
                                HomeTab.EQUALIZER -> stringResource(R.string.tab_equalizer)
                                HomeTab.SETTINGS -> stringResource(R.string.tab_settings)
                                HomeTab.ABOUT -> stringResource(R.string.tab_about)
                            }
                            val tabIcon = when (currentTab) {
                                HomeTab.DEVICE -> Icons.Rounded.Headphones
                                HomeTab.EQUALIZER -> Icons.Rounded.Equalizer
                                HomeTab.SETTINGS -> Icons.Rounded.Settings
                                HomeTab.ABOUT -> Icons.Rounded.Info
                            }

                            val headerBadge: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { badgeSize ->
                                if (currentTab == HomeTab.DEVICE) {
                                    Surface(
                                        modifier = Modifier.size(badgeSize),
                                        shape = MaterialShapes.Cookie9Sided.toShape(),
                                        shadowElevation = 2.dp,
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_launcher_background),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                                contentDescription = stringResource(R.string.app_name),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(badgeSize)
                                            .clip(MaterialShapes.Cookie9Sided.toShape())
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = tabIcon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(badgeSize * 0.54f),
                                        )
                                    }
                                }
                            }

                            val topBarHorizontalSides = if (isWideLayout) WindowInsetsSides.End else WindowInsetsSides.Horizontal
                            val topBarWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + topBarHorizontalSides)

                            if (isWideLayout || posture.isCompactHeight || posture.isTabletopPosture) {
                                TopAppBar(
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(if (posture.isCompactWidth) 8.dp else 12.dp),
                                        ) {
                                            headerBadge(if (posture.isCompactWidth) 30.dp else 36.dp)
                                            Text(
                                                text = titleText,
                                                style = if (posture.isCompactWidth) {
                                                    MaterialTheme.typography.titleLargeEmphasized
                                                } else {
                                                    MaterialTheme.typography.headlineSmallEmphasized
                                                },
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    },
                                    actions = {
                                        if (BuildConfig.DEBUG && currentTab == HomeTab.DEVICE && state.hasActiveDevice) {
                                            FilledTonalIconButton(
                                                onClick = previewPopupAction,
                                                shapes = IconButtonDefaults.shapes(),
                                                modifier = Modifier.padding(end = 4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = stringResource(R.string.device_preview_popup),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        if (currentTab == HomeTab.DEVICE && state.knownDevices.size > 1) {
                                            FilledTonalIconButton(
                                                onClick = { showDevicePickerSheet = true },
                                                shapes = IconButtonDefaults.shapes(),
                                                modifier = Modifier.padding(end = 8.dp),
                                            ) {
                                                BadgedDevicesIcon(
                                                    deviceCount = state.knownDevices.size,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    iconSize = 20.dp,
                                                )
                                            }
                                        }
                                    },
                                    windowInsets = topBarWindowInsets,
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                    ),
                                )
                            } else {
                                val isCollapsed = scrollBehavior.state.collapsedFraction > 0.55f
                                LargeFlexibleTopAppBar(
                                    navigationIcon = {
                                        AnimatedVisibility(
                                            visible = isCollapsed,
                                            enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec()) +
                                                fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec()) +
                                                fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            Box(modifier = Modifier.padding(start = 12.dp, end = 4.dp)) {
                                                headerBadge(34.dp)
                                            }
                                        }
                                    },
                                    title = {
                                        Text(
                                            text = titleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    actions = {
                                        if (BuildConfig.DEBUG && currentTab == HomeTab.DEVICE && state.hasActiveDevice) {
                                            FilledTonalIconButton(
                                                onClick = previewPopupAction,
                                                shapes = IconButtonDefaults.shapes(),
                                                modifier = Modifier.padding(end = 4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = stringResource(R.string.device_preview_popup),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        if (currentTab == HomeTab.DEVICE && state.knownDevices.size > 1) {
                                            FilledTonalIconButton(
                                                onClick = { showDevicePickerSheet = true },
                                                shapes = IconButtonDefaults.shapes(),
                                                modifier = Modifier.padding(end = 8.dp),
                                            ) {
                                                BadgedDevicesIcon(
                                                    deviceCount = state.knownDevices.size,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    iconSize = 20.dp,
                                                )
                                            }
                                        }
                                    },
                                    windowInsets = topBarWindowInsets,
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                    scrollBehavior = scrollBehavior,
                                )
                            }
                        }

                        AppThemeStyle.HYPEROS -> {
                            val hyperTitle = when (currentTab) {
                                HomeTab.DEVICE -> stringResource(R.string.app_name)
                                HomeTab.EQUALIZER -> stringResource(R.string.tab_equalizer)
                                HomeTab.SETTINGS -> stringResource(R.string.tab_settings)
                                HomeTab.ABOUT -> stringResource(R.string.tab_about)
                            }
                            val hyperActions: @Composable RowScope.() -> Unit = {
                                if (currentTab == HomeTab.DEVICE) {
                                    if (state.knownDevices.size > 1) {
                                        MiuixIconButton(
                                            onClick = { showDevicePickerSheet = true },
                                            modifier = Modifier.padding(end = 4.dp),
                                        ) {
                                            BadgedDevicesIcon(
                                                deviceCount = state.knownDevices.size,
                                                tint = tokens.fgPrimary,
                                                iconSize = 21.dp,
                                            )
                                        }
                                    }
                                    if (BuildConfig.DEBUG && state.hasActiveDevice) {
                                        MiuixIconButton(
                                            onClick = previewPopupAction,
                                            modifier = Modifier.padding(end = 4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = stringResource(R.string.device_preview_popup),
                                                tint = tokens.fgPrimary,
                                                modifier = Modifier.size(21.dp),
                                            )
                                        }
                                    }
                                    val isBusy = state.isConnecting || state.isRefreshing
                                    MiuixIconButton(
                                        onClick = {
                                            if (state.isConnected) {
                                                refreshDeviceAction()
                                            } else {
                                                reconnectDeviceAction()
                                            }
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.padding(end = 12.dp),
                                    ) {
                                        if (isBusy) {
                                            ThemedSpinner(size = 18.dp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = if (state.isConnected) {
                                                    stringResource(R.string.cd_refresh_status)
                                                } else {
                                                    stringResource(R.string.device_reconnect)
                                                },
                                                tint = tokens.fgPrimary,
                                                modifier = Modifier.size(21.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (isWideLayout || posture.isCompactHeight || posture.isTabletopPosture) {
                                MiuixSmallTopAppBar(
                                    title = hyperTitle,
                                    color = tokens.canvas,
                                    defaultWindowInsetsPadding = false,
                                    modifier = Modifier
                                        .background(tokens.canvas)
                                        .windowInsetsPadding(
                                            WindowInsets.safeDrawing.only(
                                                WindowInsetsSides.Top + if (isWideLayout) WindowInsetsSides.End else WindowInsetsSides.Horizontal,
                                            ),
                                        ),
                                    actions = hyperActions,
                                )
                            } else {
                                MiuixTopAppBar(
                                    title = hyperTitle,
                                    largeTitle = hyperTitle,
                                    color = tokens.canvas,
                                    scrollBehavior = miuixScrollBehavior,
                                    actions = hyperActions,
                                )
                            }
                        }

                        AppThemeStyle.STUDIO -> {
                            val studioTitle = when (currentTab) {
                                HomeTab.DEVICE -> stringResource(R.string.app_name)
                                HomeTab.EQUALIZER -> stringResource(R.string.top_sound_effects)
                                HomeTab.SETTINGS -> stringResource(R.string.tab_settings)
                                HomeTab.ABOUT -> stringResource(R.string.tab_about)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(
                                            WindowInsetsSides.Top + if (isWideLayout) WindowInsetsSides.End else WindowInsetsSides.Horizontal,
                                        ),
                                    )
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .height(40.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = studioTitle,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.fgPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(end = 8.dp),
                                )
                                if (currentTab == HomeTab.DEVICE) {
                                    val studioActionShape = RoundedCornerShape(10.dp)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (state.knownDevices.size > 1) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(studioActionShape)
                                                    .clickable { showDevicePickerSheet = true },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(studioActionShape)
                                                        .background(tokens.glass)
                                                        .border(0.5.dp, tokens.border, studioActionShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    BadgedDevicesIcon(
                                                        deviceCount = state.knownDevices.size,
                                                        tint = tokens.fgPrimary,
                                                        iconSize = 18.dp,
                                                    )
                                                }
                                            }
                                        }
                                        if (BuildConfig.DEBUG && state.hasActiveDevice) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(studioActionShape)
                                                    .clickable(onClick = previewPopupAction),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(studioActionShape)
                                                        .background(tokens.glass)
                                                        .border(0.5.dp, tokens.border, studioActionShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                        contentDescription = stringResource(R.string.device_preview_popup),
                                                        tint = tokens.fgPrimary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(studioActionShape)
                                                .clickable(enabled = !state.isRefreshing, onClick = refreshDeviceAction),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(studioActionShape)
                                                    .background(tokens.glass)
                                                    .border(0.5.dp, tokens.border, studioActionShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (state.isRefreshing) {
                                                    ThemedSpinner(size = 16.dp)
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = stringResource(R.string.cd_refresh_status),
                                                        tint = tokens.fgPrimary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AppThemeStyle.MONOLITH -> {
                            val monoTitle = when (currentTab) {
                                HomeTab.DEVICE -> stringResource(R.string.app_name_monolith)
                                HomeTab.EQUALIZER -> stringResource(R.string.top_monolith_sound)
                                HomeTab.SETTINGS -> stringResource(R.string.top_monolith_settings)
                                HomeTab.ABOUT -> stringResource(R.string.top_monolith_about)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(tokens.canvas)
                                    .windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(
                                            WindowInsetsSides.Top + if (isWideLayout) WindowInsetsSides.End else WindowInsetsSides.Horizontal,
                                        ),
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .height(40.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (currentTab != HomeTab.DEVICE || state.isConnected) tokens.accent
                                                    else tokens.fgMuted,
                                                ),
                                        )
                                        Text(
                                            text = monoTitle,
                                            fontFamily = DotoDisplayFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.0.sp,
                                            color = tokens.fgPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (currentTab == HomeTab.DEVICE) {
                                        val monoActionShape = RoundedCornerShape(8.dp)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (state.knownDevices.size > 1) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(monoActionShape)
                                                        .clickable { showDevicePickerSheet = true },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(monoActionShape)
                                                            .background(tokens.card)
                                                            .border(1.dp, tokens.border, monoActionShape),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        BadgedDevicesIcon(
                                                            deviceCount = state.knownDevices.size,
                                                            tint = tokens.fgPrimary,
                                                            iconSize = 17.dp,
                                                        )
                                                    }
                                                }
                                            }
                                            if (BuildConfig.DEBUG && state.hasActiveDevice) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(monoActionShape)
                                                        .clickable(onClick = previewPopupAction),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(monoActionShape)
                                                            .background(tokens.card)
                                                            .border(1.dp, tokens.border, monoActionShape),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                            contentDescription = stringResource(R.string.device_preview_popup),
                                                            tint = tokens.fgPrimary,
                                                            modifier = Modifier.size(17.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(monoActionShape)
                                                    .clickable(enabled = !state.isRefreshing, onClick = refreshDeviceAction),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(monoActionShape)
                                                        .background(tokens.card)
                                                        .border(1.dp, tokens.border, monoActionShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (state.isRefreshing) {
                                                        ThemedSpinner(size = 16.dp)
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Refresh,
                                                            contentDescription = stringResource(R.string.cd_refresh_status),
                                                            tint = tokens.fgPrimary,
                                                            modifier = Modifier.size(17.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                ThemedDivider()
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isWideLayout) {
                        when (style) {
                            AppThemeStyle.EXPRESSIVE -> {
                                ShortNavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                                ) {
                                    navTabMeta.forEach { (tab, icon, label) ->
                                        val isSelected = currentTab == tab
                                        ShortNavigationBarItem(
                                            selected = isSelected,
                                            onClick = { currentTab = tab },
                                            icon = { Icon(icon, contentDescription = if (posture.isFlipCover) label else null) },
                                            label = if (posture.isFlipCover) {
                                                null
                                            } else {
                                                {
                                                    Text(
                                                        text = label,
                                                        style = if (isSelected) {
                                                            MaterialTheme.typography.labelMediumEmphasized
                                                        } else {
                                                            MaterialTheme.typography.labelMedium
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            AppThemeStyle.HYPEROS -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && settings.hyperOsFloatingNavBar) {
                                    val floatingTabs = navTabMeta.map { (tab, icon, label) ->
                                        FloatingBarTab(id = tab, icon = icon, label = label)
                                    }
                                    LiquidFloatingBottomBar(
                                        items = floatingTabs,
                                        selectedIndex = HomeTab.entries.indexOf(currentTab).coerceAtLeast(0),
                                        onSelectIndex = { idx ->
                                            HomeTab.entries.getOrNull(idx)?.let { currentTab = it }
                                        },
                                        pageBackdrop = pageBackdrop,
                                    )
                                } else {
                                    MiuixNavigationBar(
                                        color = tokens.canvas,
                                        showDivider = true,
                                        mode = if (posture.isFlipCover) {
                                            NavigationBarDisplayMode.IconOnly
                                        } else {
                                            NavigationBarDisplayMode.IconAndText
                                        },
                                    ) {
                                        navTabMeta.forEach { (tab, icon, label) ->
                                            MiuixNavigationBarItem(
                                                selected = currentTab == tab,
                                                onClick = { currentTab = tab },
                                                icon = icon,
                                                label = label,
                                            )
                                        }
                                    }
                                }
                            }

                            AppThemeStyle.STUDIO -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(tokens.canvas),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(0.5.dp)
                                            .background(tokens.border),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                                            .height(if (posture.isFlipCover) 44.dp else 58.dp)
                                            .padding(horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        navTabMeta.forEach { (tab, icon, label) ->
                                            val selected = currentTab == tab
                                            val pillBg by animateColorAsState(
                                                targetValue = if (selected) tokens.glass else Color.Transparent,
                                                label = "studioNavBg_${tab.name}",
                                            )
                                            val iconTint by animateColorAsState(
                                                targetValue = if (selected) tokens.accent else tokens.fgMuted,
                                                label = "studioNavFg_${tab.name}",
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .semantics(mergeDescendants = true) {
                                                        role = Role.Tab
                                                        this.selected = selected
                                                    }
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = { currentTab = tab },
                                                    ),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 44.dp, height = 28.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(pillBg)
                                                        .then(
                                                            if (selected) Modifier.border(0.5.dp, tokens.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                                            else Modifier,
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = if (posture.isFlipCover) label else null,
                                                        tint = iconTint,
                                                        modifier = Modifier.size(19.dp),
                                                    )
                                                }
                                                if (!posture.isFlipCover) {
                                                    Text(
                                                        text = label,
                                                        fontFamily = PlusJakartaSansFamily,
                                                        fontSize = 10.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (selected) tokens.fgPrimary else tokens.fgMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            AppThemeStyle.MONOLITH -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(tokens.canvas),
                                ) {
                                    ThemedDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                                            .height(if (posture.isFlipCover) 44.dp else 56.dp)
                                            .padding(horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        navTabMeta.forEach { (tab, icon, label) ->
                                            val selected = currentTab == tab
                                            val iconTint by animateColorAsState(
                                                targetValue = if (selected) tokens.accent else tokens.fgMuted,
                                                label = "monoNavIcon_${tab.name}",
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .semantics(mergeDescendants = true) {
                                                        role = Role.Tab
                                                        this.selected = selected
                                                    }
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = { currentTab = tab },
                                                    ),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(if (selected) tokens.accent else Color.Transparent),
                                                )
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = if (posture.isFlipCover) label else null,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                                if (!posture.isFlipCover) {
                                                    Text(
                                                        text = tab.monoCode,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 10.sp,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        letterSpacing = 0.6.sp,
                                                        color = if (selected) tokens.fgPrimary else tokens.fgMuted,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                val layoutDirection = LocalLayoutDirection.current
                val useFloatingNavOverlay = !isWideLayout &&
                    style == AppThemeStyle.HYPEROS &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    settings.hyperOsFloatingNavBar
                val captureBackdrop = useFloatingNavOverlay && pageBackdrop != null
                val contentCutoutInsets = WindowInsets.safeDrawing.only(
                    if (isWideLayout) WindowInsetsSides.End else WindowInsetsSides.Horizontal,
                )
                val contentPaddingModifier = if (useFloatingNavOverlay) {
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(contentCutoutInsets)
                        .padding(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            top = innerPadding.calculateTopPadding(),
                            end = innerPadding.calculateEndPadding(layoutDirection),
                            bottom = 0.dp,
                        )
                        .then(if (captureBackdrop && pageBackdrop != null) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                } else {
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(contentCutoutInsets)
                        .padding(innerPadding)
                }
                val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val listBottomPadding = when {
                    useFloatingNavOverlay -> navBarBottomPadding + 94.dp
                    isWideLayout -> navBarBottomPadding + 12.dp
                    else -> 12.dp
                }
                val useLiteTabTransition = settings.liteVisualEffects || LocalReducedMotion.current
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        if (useLiteTabTransition) {
                            fadeIn(animationSpec = tween(durationMillis = 120)) togetherWith
                                fadeOut(animationSpec = tween(durationMillis = 90))
                        } else {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val slideIn = slideInHorizontally(
                                animationSpec = motionScheme.defaultSpatialSpec(),
                                initialOffsetX = { fullWidth -> if (forward) fullWidth / 5 else -fullWidth / 5 },
                            )
                            val slideOut = slideOutHorizontally(
                                animationSpec = motionScheme.fastSpatialSpec(),
                                targetOffsetX = { fullWidth -> if (forward) -fullWidth / 6 else fullWidth / 6 },
                            )
                            (slideIn + scaleIn(
                                initialScale = 0.96f,
                                animationSpec = motionScheme.defaultSpatialSpec(),
                            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec())) togetherWith
                                (slideOut + fadeOut(animationSpec = motionScheme.fastEffectsSpec()))
                        }
                    },
                    modifier = contentPaddingModifier,
                    label = "mainTabs",
                ) { tab ->
                    when (tab) {
                        HomeTab.DEVICE -> DeviceTabScreen(
                            state = state,
                            settings = settings,
                            originalCurve = originalCurve,
                            onSelectDevice = { dev ->
                                MoondropProtocolClient.switchToDevice(context, dev.macAddress)
                            },
                            onRefresh = refreshDeviceAction,
                            onOpenEqualizer = { currentTab = HomeTab.EQUALIZER },
                            onSelectAnc = { MoondropProtocolClient.setAncMode(it) },
                            onToggleWind = { MoondropProtocolClient.setWindNoiseReduction(it) },
                            onSelectGain = { MoondropProtocolClient.setGainLevel(it) },
                            onToggleLed = { MoondropProtocolClient.setLedEnabled(it) },
                            onToggleSpatial = { MoondropProtocolClient.setSpatialAudioEnabled(it) },
                            onSelectTrackingMode = { MoondropProtocolClient.setHeadTrackingMode(it) },
                            onUpdatePromptSound = { enabled, volume, voiceIndex ->
                                MoondropProtocolClient.setPromptSound(enabled, volume, voiceIndex)
                            },
                            onToggleLhdc = { MoondropProtocolClient.setLhdcEnabled(it) },
                            onToggleDualDevice = { MoondropProtocolClient.setDualDeviceEnabled(it) },
                            onSelectDualTimeout = { MoondropProtocolClient.setDualDeviceTimeout(it) },
                            onDisconnectDualHost = { mac -> MoondropProtocolClient.disconnectDualDeviceHost(mac) },
                            onRefreshDualHosts = { MoondropProtocolClient.refreshDualConnectedHosts() },
                            onSelectDacWorkMode = { UsbEchoAClient.setDacWorkMode(it) },
                            onSelectUsbOutputMode = { UsbEchoAClient.setOutputMode(it) },
                            onSelectSpvPresetGain = { UsbEchoAClient.setSpvPresetGain(it) },
                            onSelectDacFilter = { UsbEchoAClient.setFilterMode(it) },
                            onChangeUsbVolume = { UsbEchoAClient.setUsbVolume(it) },
                            onSelectUsbLedMode = { UsbEchoAClient.setUsbLedMode(it) },
                            onChangeMicGainDb = { UsbEchoAClient.setMicGainDb(it) },
                            onToggleMicEnc = { UsbEchoAClient.setMicEncEnabled(it) },
                            onToggleMicMonitor = { UsbEchoAClient.setMicMonitorEnabled(it) },
                            onToggleEqPostGain = { UsbEchoAClient.setEqPostGainEnabled(it) },
                            onChangeEqPostGainDb = { UsbEchoAClient.setEqPostGainDb(it) },
                            onChangeChannelBalance = { UsbEchoAClient.setChannelBalance(it) },
                            onFactoryResetUsb = {
                                UsbEchoAClient.factoryResetUsbDevice { _, msg ->
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                            },
                            onDisconnectDevice = {
                                MoondropProtocolClient.disconnectBluetoothDevice(context) { label ->
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.snackbar_disconnected_device, label),
                                        )
                                    }
                                }
                            },
                            onOpenBluetoothSettings = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                } catch (_: Throwable) {
                                }
                            },
                            onReconnect = reconnectDeviceAction,
                            onOpenTouchSettings = onOpenTouchSettings,
                            bottomContentPadding = listBottomPadding,
                        )

                        HomeTab.EQUALIZER -> EqScreen(
                            state = state,
                            originalCurve = originalCurve,
                            targetCurve = activeTargetCurve,
                            lastSavedPresetId = settings.lastSavedPresetId,
                            savedPresets = settings.savedEqPresets,
                            onRefreshEq = { MoondropProtocolClient.fetchEq() },
                            onSelectHardwarePreset = { presetId ->
                                AppPreferences.clearEqSelection(context)
                                MoondropProtocolClient.setEqPreset(presetId)
                            },
                            onResetUsbEq = {
                                AppPreferences.clearEqSelection(context)
                                UsbEchoAClient.resetEqToHardwareDefault()
                            },
                            onOpenAdvancedDsp = onOpenSoundStudio,
                            onApplySavedPreset = { saved ->
                                val targetBands = if (state.isUsbDevice) {
                                    state.usbCapabilities.bandCount.coerceAtLeast(5)
                                } else {
                                    state.eqProfile.bands.size.coerceAtLeast(state.maxBandCount.coerceAtLeast(5))
                                }
                                val adapted = SquiglinkEqParser.adaptProfileToBandCount(
                                    PeEqCodec.Profile(saved.preampDb, saved.bands),
                                    targetBands,
                                )
                                AppPreferences.setLastSavedPresetId(context, saved.id)
                                MoondropProtocolClient.applyEqProfile(adapted)
                                EqPresetTileService.requestRefresh(context)
                            },
                            onPreviewProfile = { MoondropProtocolClient.previewEqProfile(it) },
                            onApplyProfile = { MoondropProtocolClient.applyEqProfile(it) },
                            onSaveCustomPreset = { name, profile ->
                                AppPreferences.saveCustomEqPreset(
                                    context = context,
                                    name = name,
                                    profile = profile,
                                    sourceDevice = state.deviceName,
                                )
                                EqPresetTileService.requestRefresh(context)
                            },
                            onDeleteCustomPreset = { id ->
                                AppPreferences.deleteCustomEqPreset(context, id)
                                EqPresetTileService.requestRefresh(context)
                            },
                            onImportPresets = { incoming ->
                                val count = AppPreferences.importCustomEqPresets(context, incoming)
                                EqPresetTileService.requestRefresh(context)
                                count
                            },
                        )

                        HomeTab.SETTINGS -> SettingsTabScreen(
                            state = state,
                            settings = settings,
                            hasRuntimePermissions = hasBluetoothPermissions,
                            hasOverlayPermission = hasOverlayPermission,
                            isBackgroundRestricted = isBackgroundRestricted,
                            onOpenThemeSettings = onOpenThemeSettings,
                            onToggleMonitor = { enabled ->
                                AppPreferences.setBackgroundMonitorEnabled(context, enabled)
                                if (enabled) {
                                    if (!hasBluetoothPermissions) {
                                        permissionLauncher.launch(requiredPermissions)
                                    } else {
                                        BluetoothMonitorService.start(context)
                                    }
                                } else {
                                    BluetoothMonitorService.stop(context)
                                }
                            },
                            onToggleAutoPopup = {
                                AppPreferences.setAutoPopup(context, it)
                                com.reiux.moonpair.bluetooth.NearbyPairingManager.refreshScanningState(context)
                            },
                            onToggleNearbyPairingPopup = {
                                AppPreferences.setNearbyPairingPopup(context, it)
                                com.reiux.moonpair.bluetooth.NearbyPairingManager.refreshScanningState(context)
                            },
                            onToggleHideLockscreen = {
                                AppPreferences.setHideOnLockScreen(context, it)
                                com.reiux.moonpair.bluetooth.NearbyPairingManager.refreshScanningState(context)
                            },
                            onToggleHideLandscape = { AppPreferences.setHideInLandscape(context, it) },
                            onToggleOngoingNotif = {
                                AppPreferences.setOngoingNotification(context, it)
                                BluetoothMonitorService.refreshNotification(context)
                            },
                            onOpenPerAppProfiles = onOpenPerAppProfiles,
                            onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                            onRequestOverlay = {
                                val packageUri = Uri.parse("package:${context.packageName}")
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri),
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
                                        )
                                    } catch (_: ActivityNotFoundException) {
                                    }
                                }
                            },
                            onOpenBackgroundSettings = {
                                val packageUri = Uri.parse("package:${context.packageName}")
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
                                    )
                                } catch (_: ActivityNotFoundException) {
                                }
                            },
                            onReplayOnboarding = {
                                context.startActivity(
                                    Intent(context, OnboardingActivity::class.java).apply {
                                        putExtra(OnboardingActivity.EXTRA_ALLOW_SKIP, true)
                                    },
                                )
                            },
                            onOpenAdvanced = onOpenAdvancedSettings,
                            bottomContentPadding = listBottomPadding,
                        )

                        HomeTab.ABOUT -> AboutTabScreen(
                            onOpenUrl = { url ->
                                val uri = runCatching { Uri.parse(url) }.getOrNull()
                                if (uri != null && uri.scheme.equals("https", ignoreCase = true)) {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    } catch (_: ActivityNotFoundException) {
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    DevicePickerBottomSheet(
        show = showDevicePickerSheet,
        devices = state.knownDevices,
        activeMacAddress = state.macAddress,
        activeEarbudColorCode = state.earbudColorCode,
        onSelectDevice = { dev -> MoondropProtocolClient.switchToDevice(context, dev.macAddress) },
        onDismiss = { showDevicePickerSheet = false },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeviceTabScreen(
    state: MoondropDeviceState,
    settings: AppSettings,
    originalCurve: MeasuredCurve?,
    onSelectDevice: (KnownMoondropDevice) -> Unit,
    onRefresh: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onSelectAnc: (AncMode) -> Unit,
    onToggleWind: (Boolean) -> Unit,
    onSelectGain: (GainLevel) -> Unit,
    onToggleLed: (Boolean) -> Unit,
    onToggleSpatial: (Boolean) -> Unit,
    onSelectTrackingMode: (Int) -> Unit,
    onUpdatePromptSound: (Boolean, Int, Int) -> Unit,
    onToggleLhdc: (Boolean) -> Unit,
    onToggleDualDevice: (Boolean) -> Unit,
    onSelectDualTimeout: (Int) -> Unit,
    onDisconnectDualHost: (String) -> Unit,
    onRefreshDualHosts: () -> Unit,
    onSelectDacWorkMode: (Int) -> Unit,
    onSelectUsbOutputMode: (Int) -> Unit,
    onSelectSpvPresetGain: (Int) -> Unit,
    onSelectDacFilter: (Int) -> Unit,
    onChangeUsbVolume: (Int) -> Unit,
    onSelectUsbLedMode: (Int) -> Unit,
    onChangeMicGainDb: (Float) -> Unit,
    onToggleMicEnc: (Boolean) -> Unit,
    onToggleMicMonitor: (Boolean) -> Unit,
    onToggleEqPostGain: (Boolean) -> Unit,
    onChangeEqPostGainDb: (Float) -> Unit,
    onChangeChannelBalance: (Int) -> Unit,
    onFactoryResetUsb: () -> Unit,
    onDisconnectDevice: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onReconnect: () -> Unit,
    onOpenTouchSettings: (Boolean) -> Unit,
    bottomContentPadding: Dp = 12.dp,
) {
    val context = LocalContext.current
    val posture = LocalWindowPosture.current
    val debugShowSimulatorPills by AppPreferences.debugShowSimulatorPills.collectAsState()
    val isWideLayout = posture.showNavigationRail
    val isExpandedTwoPane = posture.isTwoPaneContent
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    if (!state.hasActiveDevice) {
        EmptyDeviceConnectContent(
            isScanning = state.isConnecting || state.isRefreshing,
            isWideLayout = isWideLayout,
            bottomContentPadding = bottomContentPadding,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onScanAgain = onReconnect,
        )
        return
    }

    val visibleGainLevels = remember(settings.customGainMap) {
        val custom = settings.customGainMap
        if (custom != null && custom.size >= 3) {
            GainLevel.entries.filterIndexed { idx, _ -> custom[idx] >= 0 }
        } else {
            GainLevel.entries
        }
    }
    val motion = MaterialTheme.motionScheme

    var showAncButtonSheet by rememberSaveable { mutableStateOf(false) }
    var showSingleEarbudDialog by rememberSaveable { mutableStateOf(false) }
    var firmwareUpdateInfo by remember(state.macAddress, state.firmwareVersion) {
        mutableStateOf<FirmwareUpdateInfo?>(null)
    }
    var showFirmwareUpdateDialog by rememberSaveable(state.macAddress) { mutableStateOf(false) }

    LaunchedEffect(state.deviceName, state.firmwareVersion, state.isUsbDevice, state.isConnected) {
        if (state.isConnected && !state.firmwareVersion.isNullOrBlank()) {
            firmwareUpdateInfo = FirmwareUpdateChecker.checkForUpdate(
                context = context,
                deviceName = state.deviceName,
                currentVersion = state.firmwareVersion,
                isUsbDevice = state.isUsbDevice,
            )
        } else {
            firmwareUpdateInfo = null
        }
    }

    val hasAnyEarbudBat = state.leftBattery != null || state.rightBattery != null
    val leftEarbudOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyEarbudBat || state.leftBattery != null
    val rightEarbudOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyEarbudBat || state.rightBattery != null
    var showGearRackSheet by remember { mutableStateOf(false) }

    val handleEarbudTap: (Boolean) -> Unit = { isLeft ->
        if (state.isConnected && state.effectiveTouchSupported && !state.isUsbDevice && !state.isSpeaker) {
            val isSingleEarbud = !state.isSingleBattery && (state.leftBattery == null || state.rightBattery == null)
            if (isSingleEarbud) {
                showSingleEarbudDialog = true
            } else {
                onOpenTouchSettings(isLeft)
            }
        }
    }

    // Track directional motion when switching devices so transitions slide playfully in tap direction
    val currentDevIndex = state.knownDevices.indexOfFirst { it.macAddress == state.macAddress }.coerceAtLeast(0)
    var prevDevIndex by remember { mutableStateOf(currentDevIndex) }
    var slideDirection by remember { mutableStateOf(1) }
    if (currentDevIndex != prevDevIndex) {
        slideDirection = if (currentDevIndex >= prevDevIndex) 1 else -1
        prevDevIndex = currentDevIndex
    }

    val heroSubtitle = when {
        state.isSimulatedDevice && state.isUsbDevice -> stringResource(R.string.status_live_demo, state.protocolType.label)
        state.isSimulatedDevice -> stringResource(R.string.status_simulated_preview)
        state.isConnected && !state.firmwareVersion.isNullOrBlank() -> stringResource(R.string.status_connected_fw, state.firmwareVersion)
        state.isConnected -> stringResource(R.string.status_connected_protocol, state.protocolType.label)
        else -> null
    }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val swipeThresholdPx = with(density) { 42.dp.toPx() }
    val heroSwipeModifier = if (state.knownDevices.size > 1) {
        Modifier.pointerInput(state.knownDevices, currentDevIndex) {
            var accumX = 0f
            var fired = false
            detectHorizontalDragGestures(
                onDragStart = {
                    accumX = 0f
                    fired = false
                },
                onDragCancel = {
                    accumX = 0f
                    fired = false
                },
                onDragEnd = {
                    accumX = 0f
                    fired = false
                },
                onHorizontalDrag = { _, dragAmount ->
                    if (fired) return@detectHorizontalDragGestures
                    accumX += dragAmount
                    val list = state.knownDevices
                    if (list.size > 1 && kotlin.math.abs(accumX) >= swipeThresholdPx) {
                        fired = true
                        val nextIdx = if (accumX < 0f) {
                            (currentDevIndex + 1) % list.size
                        } else {
                            (currentDevIndex - 1 + list.size) % list.size
                        }
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onSelectDevice(list[nextIdx])
                    }
                },
            )
        }
    } else {
        Modifier
    }

    val (deskMeasureMod, topStageHeight) = rememberDeskTopStageSpec(posture)
    val isWideDeskHero = posture.isTabletopPosture && posture.isMediumWidth
    val deskArtHeight = (topStageHeight - 76.dp).coerceIn(112.dp, 168.dp)

    val singleColWidthMod = when {
        posture.isTabletopPosture -> Modifier
        !isExpandedTwoPane && posture.isLandscape && posture.isMediumWidth -> Modifier.widthIn(max = 640.dp)
        else -> Modifier
    }

    val heroCardContent: @Composable () -> Unit = {
        if (style == AppThemeStyle.EXPRESSIVE) {
            // Tightened Material 3 Expressive Device Hero so Noise Control sits above the fold
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(singleColWidthMod)
                    .then(heroSwipeModifier)
                                        .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
            ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        FilledTonalIconButton(
                            onClick = onRefresh,
                            enabled = !state.isRefreshing,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(48.dp),
                        ) {
                            if (state.isRefreshing) {
                                LoadingIndicator(modifier = Modifier.size(20.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_status),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }

                        if (isWideDeskHero) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.weight(0.50f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EarbudProductHero(
                                            deviceName = state.deviceName,
                                            isConnecting = state.isConnecting,
                                            isConnected = state.isConnected,
                                            fallbackRes = state.deviceImageRes,
                                            imageHeight = deskArtHeight,
                                            slideDirection = slideDirection,
                                            showCaseArtwork = !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null),
                                            earbudColorCode = state.earbudColorCode,
                                            leftOnline = leftEarbudOnline,
                                            rightOnline = rightEarbudOnline,
                                            onEarbudTap = if (state.isConnected && state.effectiveTouchSupported && !state.isUsbDevice && !state.isSpeaker) handleEarbudTap else null,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(0.50f),
                                        horizontalAlignment = Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        AnimatedContent(
                                            targetState = Triple(
                                                state.deviceName,
                                                state.isConnecting to state.isConnected,
                                                heroSubtitle,
                                            ),
                                            contentKey = { it.first },
                                            transitionSpec = {
                                                val dir = if (slideDirection >= 0) 1 else -1
                                                (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 5) } +
                                                    fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                                    (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 6) } +
                                                        fadeOut(animationSpec = motion.fastEffectsSpec()))
                                            },
                                            label = "heroDeskHeaderTransition",
                                        ) { (title, connPair, pillSub) ->
                                            Column(
                                                horizontalAlignment = Alignment.Start,
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(end = 44.dp),
                                            ) {
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.headlineMediumEmphasized,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                ConnectionStatusPill(
                                                    isConnecting = connPair.first,
                                                    isConnected = connPair.second,
                                                    subtitle = pillSub,
                                                )
                                            }
                                        }
                                        if (state.isUsbDevice) {
                                            UsbDacStatRow(state = state)
                                        } else if (state.isSpeaker) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                UsbSpecTile(label = stringResource(R.string.device_stat_type), value = stringResource(R.string.device_stat_monitor), modifier = Modifier.weight(1f))
                                                UsbSpecTile(label = stringResource(R.string.device_stat_eq), value = stringResource(R.string.status_band_short, state.maxBandCount), modifier = Modifier.weight(1f))
                                                UsbSpecTile(label = stringResource(R.string.device_stat_power), value = stringResource(R.string.device_stat_ac), modifier = Modifier.weight(1f))
                                            }
                                        } else if (state.isSingleBattery) {
                                            BatteryStatCard(
                                                badgeLetter = "B",
                                                label = stringResource(R.string.device_battery),
                                                percent = state.overallBattery ?: state.leftBattery ?: state.rightBattery,
                                                useTertiaryAccent = false,
                                                compact = false,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else {
                                            val hasCase = state.supportsCaseBattery || state.caseBattery != null
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                BatteryStatCard(
                                                    badgeLetter = "L",
                                                    label = stringResource(R.string.device_left),
                                                    percent = state.displayLeftBattery,
                                                    useTertiaryAccent = false,
                                                    compact = hasCase,
                                                    isCharging = state.leftCharging == true,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                BatteryStatCard(
                                                    badgeLetter = "R",
                                                    label = stringResource(R.string.device_right),
                                                    percent = state.displayRightBattery,
                                                    useTertiaryAccent = true,
                                                    compact = hasCase,
                                                    isCharging = state.rightCharging == true,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (hasCase) {
                                                    BatteryStatCard(
                                                        badgeLetter = "C",
                                                        label = stringResource(R.string.device_case),
                                                        percent = state.caseBattery,
                                                        useTertiaryAccent = false,
                                                        compact = true,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (BuildConfig.DEBUG && debugShowSimulatorPills && state.isSimulatedDevice && !state.isSpeaker) {
                                    DemoSimulatorControlStrip(state = state)
                                }
                            }
                        } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AnimatedContent(
                                targetState = Triple(
                                    state.deviceName,
                                    state.isConnecting to state.isConnected,
                                    heroSubtitle,
                                ),
                                contentKey = { it.first },
                                transitionSpec = {
                                    val dir = if (slideDirection >= 0) 1 else -1
                                    (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 5) } +
                                        fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                        (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 6) } +
                                            fadeOut(animationSpec = motion.fastEffectsSpec()))
                                },
                                label = "heroHeaderTransition",
                            ) { (title, connPair, pillSub) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 56.dp),
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.headlineMediumEmphasized,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    ConnectionStatusPill(
                                        isConnecting = connPair.first,
                                        isConnected = connPair.second,
                                        subtitle = pillSub,
                                    )
                                }
                            }

                            EarbudProductHero(
                                deviceName = state.deviceName,
                                isConnecting = state.isConnecting,
                                isConnected = state.isConnected,
                                fallbackRes = state.deviceImageRes,
                                imageHeight = when {
                                    posture.isTabletopPosture -> when {
                                        topStageHeight >= 280.dp -> 124.dp
                                        topStageHeight >= 220.dp -> 104.dp
                                        else -> 88.dp
                                    }
                                    posture.isCompactHeight -> 84.dp
                                    else -> 104.dp
                                },
                                slideDirection = slideDirection,
                                showCaseArtwork = !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null),
                                earbudColorCode = state.earbudColorCode,
                                leftOnline = leftEarbudOnline,
                                rightOnline = rightEarbudOnline,
                                onEarbudTap = if (state.isConnected && state.effectiveTouchSupported && !state.isUsbDevice && !state.isSpeaker) handleEarbudTap else null,
                            )
                            if (BuildConfig.DEBUG && debugShowSimulatorPills && state.isSimulatedDevice && !state.isSpeaker) {
                                DemoSimulatorControlStrip(state = state)
                            }

                            AnimatedContent(
                                targetState = state.macAddress,
                                transitionSpec = {
                                    val dir = if (slideDirection >= 0) 1 else -1
                                    (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 6) } +
                                        scaleIn(initialScale = 0.94f, animationSpec = motion.defaultSpatialSpec()) +
                                        fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                        (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 7) } +
                                            scaleOut(targetScale = 0.96f, animationSpec = motion.fastSpatialSpec()) +
                                            fadeOut(animationSpec = motion.fastEffectsSpec()))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = "heroStatsTransition",
                            ) { _ ->
                                if (state.isUsbDevice) {
                                    UsbDacStatRow(state = state)
                                } else if (state.isSpeaker) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        UsbSpecTile(label = stringResource(R.string.device_stat_type), value = stringResource(R.string.device_stat_monitor), modifier = Modifier.weight(1f))
                                        UsbSpecTile(label = stringResource(R.string.device_stat_eq), value = stringResource(R.string.status_band_short, state.maxBandCount), modifier = Modifier.weight(1f))
                                        UsbSpecTile(label = stringResource(R.string.device_stat_power), value = stringResource(R.string.device_stat_ac), modifier = Modifier.weight(1f))
                                    }
                                } else if (state.isSingleBattery) {
                                    BatteryStatCard(
                                        badgeLetter = "B",
                                        label = stringResource(R.string.device_battery),
                                        percent = state.overallBattery ?: state.leftBattery ?: state.rightBattery,
                                        useTertiaryAccent = false,
                                        compact = false,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    val hasCase = state.supportsCaseBattery || state.caseBattery != null
                                    val useCompact = hasCase || isExpandedTwoPane
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(if (useCompact) 8.dp else 10.dp),
                                    ) {
                                        BatteryStatCard(
                                            badgeLetter = "L",
                                            label = stringResource(R.string.device_left),
                                            percent = state.displayLeftBattery,
                                            useTertiaryAccent = false,
                                            compact = useCompact,
                                            isCharging = state.leftCharging == true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        BatteryStatCard(
                                            badgeLetter = "R",
                                            label = stringResource(R.string.device_right),
                                            percent = state.displayRightBattery,
                                            useTertiaryAccent = true,
                                            compact = useCompact,
                                            isCharging = state.rightCharging == true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (hasCase) {
                                            BatteryStatCard(
                                                badgeLetter = "C",
                                                label = stringResource(R.string.device_case),
                                                percent = state.caseBattery,
                                                useTertiaryAccent = false,
                                                compact = true,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }
        } else if (style == AppThemeStyle.HYPEROS) {
            if (isWideDeskHero) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .then(heroSwipeModifier)
                                                .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(0.50f),
                            contentAlignment = Alignment.Center,
                        ) {
                            EarbudProductHero(
                                deviceName = state.deviceName,
                                isConnecting = state.isConnecting,
                                isConnected = state.isConnected,
                                fallbackRes = state.deviceImageRes,
                                imageHeight = deskArtHeight,
                                slideDirection = slideDirection,
                                showCaseArtwork = !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null),
                                earbudColorCode = state.earbudColorCode,
                                leftOnline = leftEarbudOnline,
                                rightOnline = rightEarbudOnline,
                                onEarbudTap = if (state.isConnected && state.effectiveTouchSupported && !state.isUsbDevice && !state.isSpeaker) handleEarbudTap else null,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.50f),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = state.deviceName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = tokens.fgPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                ConnectionStatusPill(
                                    isConnecting = state.isConnecting,
                                    isConnected = state.isConnected,
                                    subtitle = heroSubtitle,
                                )
                            }
                            if (state.isUsbDevice) {
                                UsbDacStatRow(state = state)
                            } else if (state.isSpeaker) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    UsbSpecTile(label = stringResource(R.string.device_stat_type), value = stringResource(R.string.device_stat_monitor), modifier = Modifier.weight(1f))
                                    UsbSpecTile(label = stringResource(R.string.device_stat_eq), value = stringResource(R.string.status_band_short, state.maxBandCount), modifier = Modifier.weight(1f))
                                    UsbSpecTile(label = stringResource(R.string.device_stat_power), value = stringResource(R.string.device_stat_ac), modifier = Modifier.weight(1f))
                                }
                            } else {
                                HyperOsBatteryCard(
                                    leftBattery = state.leftBattery,
                                    rightBattery = state.rightBattery,
                                    caseBattery = state.caseBattery,
                                    overallBattery = state.overallBattery,
                                    isSingleBattery = state.isSingleBattery,
                                    showCase = state.supportsCaseBattery || state.caseBattery != null,
                                    leftCharging = state.leftCharging == true,
                                    rightCharging = state.rightCharging == true,
                                )
                            }
                        }
                    }
                    if (BuildConfig.DEBUG && debugShowSimulatorPills && state.isSimulatedDevice && !state.isSpeaker) {
                        DemoSimulatorControlStrip(state = state)
                    }
                }
            } else {
            // Native HyperOS floating hero (clean artwork + name + status pill, no bulky hero buttons)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(singleColWidthMod)
                    .padding(top = 4.dp, bottom = 4.dp)
                    .then(heroSwipeModifier)
                                        .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EarbudProductHero(
                    deviceName = state.deviceName,
                    isConnecting = state.isConnecting,
                    isConnected = state.isConnected,
                    fallbackRes = state.deviceImageRes,
                    imageHeight = when {
                        posture.isTabletopPosture -> when {
                            topStageHeight >= 280.dp -> 132.dp
                            topStageHeight >= 220.dp -> 112.dp
                            else -> 88.dp
                        }
                        posture.isCompactHeight -> 84.dp
                        else -> 138.dp
                    },
                    slideDirection = slideDirection,
                        showCaseArtwork = !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null),
                        earbudColorCode = state.earbudColorCode,
                        leftOnline = leftEarbudOnline,
                        rightOnline = rightEarbudOnline,
                        onEarbudTap = if (state.isConnected && state.effectiveTouchSupported && !state.isUsbDevice && !state.isSpeaker) handleEarbudTap else null,
                    )
                    if (BuildConfig.DEBUG && debugShowSimulatorPills && state.isSimulatedDevice && !state.isSpeaker) {
                        DemoSimulatorControlStrip(state = state)
                    }

                    AnimatedContent(
                        targetState = Triple(
                            state.deviceName,
                            state.isConnecting to state.isConnected,
                            heroSubtitle,
                        ),
                        contentKey = { it.first },
                        transitionSpec = {
                            val dir = if (slideDirection >= 0) 1 else -1
                            (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 5) } +
                                fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 6) } +
                                    fadeOut(animationSpec = motion.fastEffectsSpec()))
                        },
                        label = "hyperHeroTitleTransition",
                    ) { (title, connPair, pillSub) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.fgPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ConnectionStatusPill(
                                isConnecting = connPair.first,
                                isConnected = connPair.second,
                                subtitle = pillSub,
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = state.macAddress,
                        transitionSpec = {
                            val dir = if (slideDirection >= 0) 1 else -1
                            (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 6) } +
                                fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 7) } +
                                    fadeOut(animationSpec = motion.fastEffectsSpec()))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        label = "hyperHeroStatsTransition",
                    ) { _ ->
                        if (state.isUsbDevice) {
                            UsbDacStatRow(state = state)
                        } else if (state.isSpeaker) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                UsbSpecTile(label = stringResource(R.string.device_stat_type), value = stringResource(R.string.device_stat_monitor), modifier = Modifier.weight(1f))
                                UsbSpecTile(label = stringResource(R.string.device_stat_eq), value = stringResource(R.string.status_band_short, state.maxBandCount), modifier = Modifier.weight(1f))
                                UsbSpecTile(label = stringResource(R.string.device_stat_power), value = stringResource(R.string.device_stat_ac), modifier = Modifier.weight(1f))
                            }
                        } else {
                            HyperOsBatteryCard(
                                leftBattery = state.leftBattery,
                                rightBattery = state.rightBattery,
                                caseBattery = state.caseBattery,
                                overallBattery = state.overallBattery,
                                isSingleBattery = state.isSingleBattery,
                                showCase = state.supportsCaseBattery || state.caseBattery != null,
                                leftCharging = state.leftCharging == true,
                                rightCharging = state.rightCharging == true,
                            )
                        }
                    }
                }
            }
        } else if (isWideDeskHero) {
            // Wide Desk Showcase for Acoustic Studio & Monolith: artwork left, title + status + battery right
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .then(heroSwipeModifier)
                                        .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.weight(0.50f),
                        contentAlignment = Alignment.Center,
                    ) {
                        EarbudProductHero(
                            deviceName = state.deviceName,
                            isConnecting = state.isConnecting,
                            isConnected = state.isConnected,
                            fallbackRes = state.deviceImageRes,
                            imageHeight = deskArtHeight,
                            slideDirection = slideDirection,
                            showCaseArtwork = !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null),
                            earbudColorCode = state.earbudColorCode,
                            leftOnline = leftEarbudOnline,
                            rightOnline = rightEarbudOnline,
                            onEarbudTap = if (state.isConnected && state.effectiveTouchSupported && !state.isUsbDevice && !state.isSpeaker) handleEarbudTap else null,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.50f),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (style == AppThemeStyle.MONOLITH) state.deviceName.uppercase() else state.deviceName,
                                style = if (style == AppThemeStyle.MONOLITH) {
                                    MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = DotoDisplayFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.headlineMedium
                                },
                                color = tokens.fgPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ConnectionStatusPill(
                                isConnecting = state.isConnecting,
                                isConnected = state.isConnected,
                                subtitle = heroSubtitle,
                            )
                        }
                        if (state.isUsbDevice) {
                            UsbDacStatRow(state = state)
                        } else if (state.isSpeaker) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                UsbSpecTile(label = stringResource(R.string.device_stat_type), value = stringResource(R.string.device_stat_monitor), modifier = Modifier.weight(1f))
                                UsbSpecTile(label = stringResource(R.string.device_stat_eq), value = stringResource(R.string.status_band_short, state.maxBandCount), modifier = Modifier.weight(1f))
                                UsbSpecTile(label = stringResource(R.string.device_stat_power), value = stringResource(R.string.device_stat_ac), modifier = Modifier.weight(1f))
                            }
                        } else if (state.isSingleBattery) {
                            ThemedHeroBatteryStrip(
                                items = listOf(
                                    Triple("B", stringResource(R.string.device_battery), state.overallBattery ?: state.leftBattery ?: state.rightBattery),
                                ),
                                horizontalAlignment = Alignment.Start,
                            )
                        } else {
                            val leftLabel = stringResource(R.string.device_left)
                            val rightLabel = stringResource(R.string.device_right)
                            val caseLabel = stringResource(R.string.device_case)
                            val batteryItems = buildList {
                                add(Triple("L", leftLabel, state.displayLeftBattery))
                                add(Triple("R", rightLabel, state.displayRightBattery))
                                if (state.supportsCaseBattery || state.caseBattery != null) {
                                    add(Triple("C", caseLabel, state.caseBattery))
                                }
                            }
                            val chargingSet = buildSet {
                                if (state.leftCharging == true) add("L")
                                if (state.rightCharging == true) add("R")
                            }
                            ThemedHeroBatteryStrip(
                                items = batteryItems,
                                horizontalAlignment = Alignment.Start,
                                chargingBadges = chargingSet,
                            )
                        }
                    }
                }
                if (BuildConfig.DEBUG && debugShowSimulatorPills && state.isSimulatedDevice && !state.isSpeaker) {
                    DemoSimulatorControlStrip(state = state)
                }
            }
        } else {
            // Open floating hero for Acoustic Studio & Monolith (no heavy outer card!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(singleColWidthMod)
                    .padding(top = 2.dp, bottom = 4.dp)
                    .then(heroSwipeModifier)
                                        .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EarbudProductHero(
                    deviceName = state.deviceName,
                    isConnecting = state.isConnecting,
                    isConnected = state.isConnected,
                    fallbackRes = state.deviceImageRes,
                    imageHeight = when {
                        posture.isTabletopPosture -> when {
                            topStageHeight >= 280.dp -> 128.dp
                            topStageHeight >= 220.dp -> 108.dp
                            else -> 88.dp
                        }
                        posture.isCompactHeight -> 84.dp
                        else -> 132.dp
                    },
                    slideDirection = slideDirection,
                        showCaseArtwork = !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null),
                        earbudColorCode = state.earbudColorCode,
                        leftOnline = leftEarbudOnline,
                        rightOnline = rightEarbudOnline,
                        onEarbudTap = if (state.isConnected && state.effectiveTouchSupported && !state.isUsbDevice && !state.isSpeaker) handleEarbudTap else null,
                    )
                    if (BuildConfig.DEBUG && debugShowSimulatorPills && state.isSimulatedDevice && !state.isSpeaker) {
                        DemoSimulatorControlStrip(state = state)
                    }

                    AnimatedContent(
                        targetState = Triple(
                            state.deviceName,
                            state.isConnecting to state.isConnected,
                            heroSubtitle,
                        ),
                        contentKey = { it.first },
                        transitionSpec = {
                            val dir = if (slideDirection >= 0) 1 else -1
                            (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 5) } +
                                fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 6) } +
                                    fadeOut(animationSpec = motion.fastEffectsSpec()))
                        },
                        label = "floatingHeroTitleTransition",
                    ) { (title, connPair, pillSub) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = if (style == AppThemeStyle.MONOLITH) title.uppercase() else title,
                                style = if (style == AppThemeStyle.MONOLITH) {
                                    MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = DotoDisplayFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.headlineMedium
                                },
                                color = tokens.fgPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ConnectionStatusPill(
                                isConnecting = connPair.first,
                                isConnected = connPair.second,
                                subtitle = pillSub,
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = state.macAddress,
                        transitionSpec = {
                            val dir = if (slideDirection >= 0) 1 else -1
                            (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 6) } +
                                fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 7) } +
                                    fadeOut(animationSpec = motion.fastEffectsSpec()))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "floatingHeroStatsTransition",
                    ) { _ ->
                        if (state.isUsbDevice) {
                            UsbDacStatRow(state = state)
                        } else if (state.isSpeaker) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                UsbSpecTile(label = stringResource(R.string.device_stat_type), value = stringResource(R.string.device_stat_monitor), modifier = Modifier.weight(1f))
                                UsbSpecTile(label = stringResource(R.string.device_stat_eq), value = stringResource(R.string.status_band_short, state.maxBandCount), modifier = Modifier.weight(1f))
                                UsbSpecTile(label = stringResource(R.string.device_stat_power), value = stringResource(R.string.device_stat_ac), modifier = Modifier.weight(1f))
                            }
                        } else if (state.isSingleBattery) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                ThemedHeroBatteryStrip(
                                    items = listOf(
                                        Triple("B", stringResource(R.string.device_battery), state.overallBattery ?: state.leftBattery ?: state.rightBattery),
                                    ),
                                )
                            }
                        } else {
                            val leftLabel = stringResource(R.string.device_left)
                            val rightLabel = stringResource(R.string.device_right)
                            val caseLabel = stringResource(R.string.device_case)
                            val batteryItems = buildList {
                                add(Triple("L", leftLabel, state.displayLeftBattery))
                                add(Triple("R", rightLabel, state.displayRightBattery))
                                if (state.supportsCaseBattery || state.caseBattery != null) {
                                    add(Triple("C", caseLabel, state.caseBattery))
                                }
                            }
                            val chargingSet = buildSet {
                                if (state.leftCharging == true) add("L")
                                if (state.rightCharging == true) add("R")
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                ThemedHeroBatteryStrip(items = batteryItems, chargingBadges = chargingSet)
                            }
                        }
                    }
                }
        }
    }

    val heroPaneItems: LazyListScope.() -> Unit = {
        item(key = "device_hero_card") {
            heroCardContent()
        }
    }

    val wrapControlsPane: @Composable (Boolean, @Composable ColumnScope.() -> Unit) -> Unit = { includeDisconnectedBanner, content ->
        AnimatedContent(
            targetState = state.macAddress,
            transitionSpec = {
                val dir = if (slideDirection >= 0) 1 else -1
                (slideInHorizontally(animationSpec = motion.defaultSpatialSpec()) { w -> dir * (w / 5) } +
                    scaleIn(initialScale = 0.96f, animationSpec = motion.defaultSpatialSpec()) +
                    fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                    (slideOutHorizontally(animationSpec = motion.fastSpatialSpec()) { w -> -dir * (w / 6) } +
                        fadeOut(animationSpec = motion.fastEffectsSpec()))
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(singleColWidthMod),
            label = if (includeDisconnectedBanner) "devicePrimaryControlsTransition" else "deviceSecondaryControlsTransition",
        ) { _ ->
            val controlsEnabled = state.isConnected
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (includeDisconnectedBanner && !controlsEnabled) {
                    DisconnectedControlsBanner(
                        deviceName = state.deviceName,
                        macAddress = state.macAddress,
                        isUsbDevice = state.isUsbDevice,
                        isConnecting = state.isConnecting,
                        onReconnect = onReconnect,
                        onOpenBluetoothSettings = onOpenBluetoothSettings,
                    )
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (controlsEnabled) 1f else 0.44f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content,
                    )
                    if (!controlsEnabled) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                        )
                    }
                }
            }
        }
    }

    val primaryControlsPaneItems: LazyListScope.() -> Unit = {
        item(key = "device_primary_controls_animated") {
            wrapControlsPane(true) {
                val fwUpdate = firmwareUpdateInfo
                if (fwUpdate != null) {
                    FirmwareUpdateBannerCard(
                        info = fwUpdate,
                        onClick = { showFirmwareUpdateDialog = true },
                    )
                }
                if (!state.isUsbDevice) {
                    val baseAncModes = state.effectiveSupportedAncModes
                    if (baseAncModes.isNotEmpty()) {
                        val effectiveAncModes = remember(
                            baseAncModes,
                            state.effectiveSupportsWind,
                            settings.forceShowWindToggle,
                        ) {
                            if ((state.effectiveSupportsWind || settings.forceShowWindToggle) &&
                                AncMode.WIND !in baseAncModes
                            ) {
                                baseAncModes + AncMode.WIND
                            } else {
                                baseAncModes
                            }
                        }
                        val ancCycleLabels = state.ancSwitchOrder.modes
                            .filter { it in state.ancSwitchEnabledModes }
                            .map { mode ->
                                when (mode) {
                                    AncMode.ANC -> stringResource(R.string.anc_anc)
                                    AncMode.NORMAL -> stringResource(R.string.anc_normal)
                                    AncMode.TRANSPARENCY -> stringResource(R.string.anc_transparency)
                                    AncMode.WIND -> stringResource(R.string.anc_wind)
                                    AncMode.ADAPTIVE -> stringResource(R.string.anc_adaptive)
                                }
                            }
                        val ancCycleSummary = ancCycleLabels
                            .joinToString(" · ")
                            .ifEmpty { stringResource(R.string.anc_button_settings_sub) }

                        if (style == AppThemeStyle.HYPEROS) {
                            MiuixCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = tokens.cardRadius,
                                insideMargin = PaddingValues(0.dp),
                                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = if (state.ancSwitchConfSupported) 12.dp else 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.device_noise_control),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.fgPrimary,
                                    )
                                    AncModeSelector(
                                        modes = effectiveAncModes,
                                        selected = state.ancMode,
                                        onSelect = onSelectAnc,
                                    )
                                }
                                if (state.ancSwitchConfSupported) {
                                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    SuperArrow(
                                        title = stringResource(R.string.anc_button_settings_title),
                                        summary = ancCycleSummary,
                                        onClick = { showAncButtonSheet = true },
                                    )
                                }
                            }
                        } else {
                            ThemedCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                top = 16.dp,
                                                bottom = if (state.ancSwitchConfSupported) 14.dp else 16.dp,
                                            ),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = when (style) {
                                                AppThemeStyle.EXPRESSIVE -> stringResource(R.string.device_noise_control)
                                                AppThemeStyle.MONOLITH -> stringResource(R.string.device_ambient_sound).uppercase()
                                                else -> stringResource(R.string.device_ambient_sound)
                                            },
                                            style = if (style == AppThemeStyle.MONOLITH) {
                                                MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = DotoDisplayFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.6.sp,
                                                )
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            },
                                            color = tokens.fgPrimary,
                                        )
                                        AncModeSelector(
                                            modes = effectiveAncModes,
                                            selected = state.ancMode,
                                            onSelect = onSelectAnc,
                                        )
                                    }
                                    if (state.ancSwitchConfSupported) {
                                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showAncButtonSheet = true }
                                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                tint = tokens.accent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (style == AppThemeStyle.MONOLITH) {
                                                        stringResource(R.string.anc_button_settings_title).uppercase()
                                                    } else {
                                                        stringResource(R.string.anc_button_settings_title)
                                                    },
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                                        fontSize = if (style == AppThemeStyle.MONOLITH) 12.5.sp else MaterialTheme.typography.titleSmall.fontSize,
                                                    ),
                                                    color = tokens.fgPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (ancCycleLabels.isNotEmpty()) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        ancCycleLabels.forEachIndexed { idx, label ->
                                                            if (idx > 0) {
                                                                Icon(
                                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                                    contentDescription = null,
                                                                    tint = tokens.fgMuted,
                                                                    modifier = Modifier.size(12.dp),
                                                                )
                                                            }
                                                            Text(
                                                                text = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) label.uppercase() else label,
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontFamily = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                                                    fontSize = if (style == AppThemeStyle.MONOLITH) 11.sp else MaterialTheme.typography.bodySmall.fontSize,
                                                                ),
                                                                color = tokens.fgSecondary,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Text(
                                                        text = stringResource(R.string.anc_button_settings_sub),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                                        ),
                                                        color = tokens.fgSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = tokens.fgMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Clickable Parametric EQ preview card directly below Noise Control / Ambient Sound across all themes
                    if (style == AppThemeStyle.HYPEROS) {
                        MiuixCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = tokens.cardRadius,
                            insideMargin = PaddingValues(0.dp),
                            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                        ) {
                            SuperArrow(
                                title = stringResource(R.string.tab_equalizer),
                                summary = stringResource(R.string.status_band_peq, state.eqProfile.bands.size),
                                onClick = onOpenEqualizer,
                            )
                            ThemedHomeEqPreview(
                                profile = state.eqProfile,
                                originalCurve = originalCurve,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            )
                        }
                    } else {
                        ThemedCard(
                            onClick = onOpenEqualizer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when (style) {
                                                AppThemeStyle.EXPRESSIVE -> stringResource(R.string.tab_equalizer)
                                                AppThemeStyle.MONOLITH -> stringResource(R.string.top_monolith_sound)
                                                else -> stringResource(R.string.top_sound_effects)
                                            },
                                            style = if (style == AppThemeStyle.MONOLITH) {
                                                MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = DotoDisplayFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.6.sp,
                                                )
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            },
                                            color = tokens.fgPrimary,
                                        )
                                        val btEqPreviewSub = stringResource(R.string.status_band_peq, state.eqProfile.bands.size)
                                        Text(
                                            text = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) btEqPreviewSub.uppercase() else btEqPreviewSub,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                            ),
                                            color = tokens.fgSecondary,
                                        )
                                    }
                                    if (style == AppThemeStyle.EXPRESSIVE) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = stringResource(R.string.cd_open_equalizer),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier
                                                    .padding(6.dp)
                                                    .size(16.dp),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = stringResource(R.string.cd_open_equalizer),
                                            tint = tokens.fgSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                ThemedHomeEqPreview(
                                    profile = state.eqProfile,
                                    originalCurve = originalCurve,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                } else {
                    val caps = state.usbCapabilities
                    if (caps.supportsHardwareEq) {
                        if (style == AppThemeStyle.HYPEROS) {
                            MiuixCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = tokens.cardRadius,
                                insideMargin = PaddingValues(0.dp),
                                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                            ) {
                                SuperArrow(
                                    title = stringResource(R.string.tab_equalizer),
                                    summary = stringResource(R.string.status_band_hw_peq, state.eqProfile.bands.size.coerceAtLeast(caps.bandCount)),
                                    onClick = onOpenEqualizer,
                                )
                                ThemedHomeEqPreview(
                                    profile = state.eqProfile,
                                    originalCurve = originalCurve,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                )
                            }
                        } else {
                            ThemedCard(
                                onClick = onOpenEqualizer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when (style) {
                                                    AppThemeStyle.EXPRESSIVE -> stringResource(R.string.tab_equalizer)
                                                    AppThemeStyle.MONOLITH -> stringResource(R.string.top_monolith_sound)
                                                    else -> stringResource(R.string.top_sound_effects)
                                                },
                                                style = if (style == AppThemeStyle.MONOLITH) {
                                                    MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = DotoDisplayFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.6.sp,
                                                    )
                                                } else {
                                                    MaterialTheme.typography.titleMedium
                                                },
                                                color = tokens.fgPrimary,
                                            )
                                            val usbEqPreviewSub = stringResource(R.string.status_band_hw_peq, state.eqProfile.bands.size.coerceAtLeast(caps.bandCount))
                                            Text(
                                                text = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) usbEqPreviewSub.uppercase() else usbEqPreviewSub,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                                ),
                                                color = tokens.fgSecondary,
                                            )
                                        }
                                        if (style == AppThemeStyle.EXPRESSIVE) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = stringResource(R.string.cd_open_equalizer),
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier
                                                        .padding(6.dp)
                                                        .size(16.dp),
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = stringResource(R.string.cd_open_equalizer),
                                                tint = tokens.fgSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    ThemedHomeEqPreview(
                                        profile = state.eqProfile,
                                        originalCurve = originalCurve,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                    if (caps.supportsVolume) {
                        UsbVolumeCard(
                            volume = state.usbVolume ?: 50,
                            onChangeVolume = onChangeUsbVolume,
                        )
                    }
                }
            }
        }
    }

    val secondaryControlsPaneItems: LazyListScope.() -> Unit = {
        item(key = "device_secondary_controls_animated") {
            wrapControlsPane(false) {
                if (!state.isUsbDevice) {
                    // Option C — Theme-Native Device Controls Hub:
                    // HyperOS -> single grouped MiuixCard; Expressive / Studio / Monolith -> 2-column Bento grid
                    DeviceControlsHub(
                        state = state,
                        settings = settings,
                        visibleGainLevels = visibleGainLevels,
                        onSelectGain = onSelectGain,
                        onToggleSpatial = onToggleSpatial,
                        onSelectTrackingMode = onSelectTrackingMode,
                        onToggleLed = onToggleLed,
                        onUpdatePromptSound = onUpdatePromptSound,
                        onToggleLhdc = onToggleLhdc,
                        onToggleLdac = { MoondropProtocolClient.setLdacEnabled(it) },
                        onToggleLc3 = { MoondropProtocolClient.setLc3Enabled(it) },
                        onToggleWearDetection = { MoondropProtocolClient.setWearDetectionEnabled(it) },
                        onToggleDynamicBass = { MoondropProtocolClient.setDynamicBassEnabled(it) },
                        onToggleSt2BlackColorway = { AppPreferences.setSpaceTravel2Black(context, it) },
                        onToggleSt1WhiteColorway = { AppPreferences.setSpaceTravel1White(context, it) },
                        onSelectDotsColorway = { AppPreferences.setDotsColorway(context, it) },
                        onToggleMocaGreyColorway = { AppPreferences.setMocaGrey(context, it) },
                        onToggleEdgeGreyColorway = { AppPreferences.setEdgeGrey(context, it) },
                        onSelectEdge2Colorway = { AppPreferences.setEdge2Colorway(context, it) },
                        onToggleSingerWhiteColorway = { AppPreferences.setSingerWhite(context, it) },
                        onSelectPillColorway = { AppPreferences.setPillColorway(context, it) },
                        onToggleNekocakeBlackColorway = { AppPreferences.setNekocakeBlack(context, it) },
                        onToggleDualDevice = onToggleDualDevice,
                        onSelectDualTimeout = onSelectDualTimeout,
                        onDisconnectDualHost = onDisconnectDualHost,
                        onRefreshDualHosts = onRefreshDualHosts,
                    )
                    if (state.isConnected && !state.isUsbDevice) {
                        val disconnectShape = when (style) {
                            AppThemeStyle.HYPEROS -> miuixShape(tokens.cardRadius)
                            AppThemeStyle.EXPRESSIVE -> CircleShape
                            AppThemeStyle.STUDIO -> RoundedCornerShape(tokens.cardRadius)
                            AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
                        }
                        val disconnectBg = when (style) {
                            AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.errorContainer
                            AppThemeStyle.HYPEROS -> tokens.card
                            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.card
                        }
                        val disconnectFg = when (style) {
                            AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onErrorContainer
                            else -> tokens.batteryLow
                        }
                        if (style == AppThemeStyle.EXPRESSIVE) {
                            Button(
                                onClick = onDisconnectDevice,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = disconnectBg,
                                    contentColor = disconnectFg,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BluetoothDisabled,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_disconnect),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        } else {
                            Surface(
                                onClick = onDisconnectDevice,
                                shape = disconnectShape,
                                color = disconnectBg,
                                border = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) {
                                    BorderStroke(tokens.cardBorderWidth, tokens.batteryLow.copy(alpha = 0.35f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(disconnectShape),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BluetoothDisabled,
                                        contentDescription = null,
                                        tint = disconnectFg,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Text(
                                        text = if (style == AppThemeStyle.MONOLITH) {
                                            stringResource(R.string.action_disconnect).uppercase()
                                        } else {
                                            stringResource(R.string.action_disconnect)
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                        ),
                                        color = disconnectFg,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val activeDacKey = remember(state.macAddress, state.deviceName) {
                        UsbEchoAClient.currentStableDacKey() ?: state.macAddress
                    }
                    val activeRigName = remember(settings.iemRigs, settings.activeRigIdByDac, activeDacKey) {
                        val avail = com.reiux.moonpair.usb.RigSwitchPlanner.availableRigsForDac(settings.iemRigs, activeDacKey)
                        avail.firstOrNull { it.id == settings.activeRigIdByDac[activeDacKey] }?.name
                    }
                    // Theme-Native USB Controls Hub — 1:1 parity with TWS DeviceControlsHub:
                    // HyperOS -> single grouped MiuixCard; Expressive / Studio / Monolith -> 2-column Bento grid
                    UsbDeviceControlsHub(
                        state = state,
                        onSelectDacWorkMode = onSelectDacWorkMode,
                        onSelectUsbOutputMode = onSelectUsbOutputMode,
                        onSelectSpvPresetGain = onSelectSpvPresetGain,
                        onSelectDacFilter = onSelectDacFilter,
                        onSelectUsbLedMode = onSelectUsbLedMode,
                        onChangeMicGainDb = onChangeMicGainDb,
                        onToggleMicEnc = onToggleMicEnc,
                        onToggleMicMonitor = onToggleMicMonitor,
                        onChangeChannelBalance = onChangeChannelBalance,
                        onToggleEqPostGain = onToggleEqPostGain,
                        onChangeEqPostGainDb = onChangeEqPostGainDb,
                        onFactoryResetUsb = onFactoryResetUsb,
                        activeGearRackRigName = activeRigName,
                        onOpenGearRack = { showGearRackSheet = true },
                    )
                }
            }
        }
    }

    val controlsPaneItems: LazyListScope.() -> Unit = {
        primaryControlsPaneItems()
        secondaryControlsPaneItems()
    }

    CompositionLocalProvider(
        LocalOverscrollFactory provides if (style == AppThemeStyle.HYPEROS) null else LocalOverscrollFactory.current,
    ) {
        if (posture.isTabletopPosture) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(deskMeasureMod)
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topStageHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (posture.isMediumWidth) Modifier.widthIn(max = 680.dp) else Modifier,
                            )
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                    ) {
                        heroCardContent()
                    }
                }
                Spacer(modifier = Modifier.height(posture.tabletopVerticalGap(12.dp)))
                if (posture.isMediumWidth) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.48f)
                                .fillMaxHeight()
                                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                            contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = primaryControlsPaneItems,
                        )
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxHeight()
                                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                            contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = secondaryControlsPaneItems,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                        contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = controlsPaneItems,
                    )
                }
            }
        } else if (isExpandedTwoPane) {
            val hasFloatingBottomBar = style == AppThemeStyle.HYPEROS &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                settings.hyperOsFloatingNavBar
            val leadingRail = if (posture.showNavigationRail && !hasFloatingBottomBar) 84.dp else 0.dp
            val startWeight = posture.twoPaneStartWeight(defaultWeight = 0.46f, leadingRailDp = leadingRail)
            val endWeight = (1f - startWeight).coerceAtLeast(0.35f)
            val paneGap = posture.twoPaneHorizontalGap(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(paneGap),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(startWeight)
                        .fillMaxHeight()
                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                    contentPadding = PaddingValues(top = 10.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = heroPaneItems,
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(endWeight)
                        .fillMaxHeight()
                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                    contentPadding = PaddingValues(top = 10.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = controlsPaneItems,
                )
            }
        } else {
            val horizontalPad = if (style == AppThemeStyle.HYPEROS) 12.dp else 16.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 10.dp,
                    bottom = bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                heroPaneItems()
                controlsPaneItems()
            }
        }
    }

    SingleEarbudUnavailableDialog(
        show = showSingleEarbudDialog,
        onDismiss = { showSingleEarbudDialog = false },
    )

    if (state.isUsbDevice) {
        val activeDacKey = remember(state.macAddress, state.deviceName) {
            UsbEchoAClient.currentStableDacKey() ?: state.macAddress
        }
        com.reiux.moonpair.ui.components.IemGearRackSheet(
            show = showGearRackSheet,
            state = state,
            dacKey = activeDacKey,
            rigs = settings.iemRigs,
            activeRigId = settings.activeRigIdByDac[activeDacKey],
            savedPresets = settings.savedEqPresets,
            onSelectRig = { rig -> UsbEchoAClient.applyIemRig(context, rig) },
            onSaveRig = { rig -> AppPreferences.upsertIemRig(context, rig) },
            onDeleteRig = { rigId -> AppPreferences.deleteIemRig(context, rigId) },
            onDismiss = { showGearRackSheet = false },
        )
    }

    AncButtonSettingsSheet(
        show = showAncButtonSheet,
        supportedModes = state.supportedAncModes,
        initialOrder = state.ancSwitchOrder,
        initialEnabledModes = state.ancSwitchEnabledModes,
        initialMasterEnabled = state.ancSwitchMasterEnabled,
        onDismiss = { showAncButtonSheet = false },
        onApply = { order, enabledModes, masterEnabled ->
            MoondropProtocolClient.setAncSwitchConf(order, enabledModes, masterEnabled = masterEnabled)
        },
    )

    val activeFwUpdate = firmwareUpdateInfo
    if (activeFwUpdate != null) {
        val officialLaunchIntent = remember(context) {
            context.packageManager.getLaunchIntentForPackage("com.moondroplab.moondrop.moondrop_app")
        }
        val isMonolith = style == AppThemeStyle.MONOLITH
        val isStudio = style == AppThemeStyle.STUDIO
        val versionPill: @Composable () -> Unit = {
            Surface(
                shape = when (style) {
                    AppThemeStyle.HYPEROS -> miuixShape(12.dp)
                    AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                    else -> RoundedCornerShape(10.dp)
                },
                color = when {
                    isMonolith -> Color.Transparent
                    isStudio -> tokens.glass
                    else -> tokens.accentFill
                },
                border = when {
                    isMonolith -> BorderStroke(1.dp, tokens.accent)
                    isStudio -> BorderStroke(0.75.dp, tokens.accent.copy(alpha = 0.45f))
                    else -> null
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.fw_update_current_ver, activeFwUpdate.currentVersion).uppercase()
                        } else {
                            stringResource(R.string.fw_update_current_ver, activeFwUpdate.currentVersion)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
                        ),
                        color = tokens.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.fw_update_latest_ver, activeFwUpdate.latestVersion).uppercase()
                        } else {
                            stringResource(R.string.fw_update_latest_ver, activeFwUpdate.latestVersion)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
                        ),
                        color = tokens.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (style == AppThemeStyle.HYPEROS) {
            DeskAwareWindowDialog(
                show = showFirmwareUpdateDialog,
                title = stringResource(R.string.fw_update_dialog_title),
                onDismissRequest = { showFirmwareUpdateDialog = false },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = posture.adaptiveDialogMaxHeight())
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    versionPill()
                    if (activeFwUpdate.releaseNotes.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.fw_update_dialog_notes_header),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.fgPrimary,
                        )
                        Text(
                            text = activeFwUpdate.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.fgSecondary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.fw_update_dialog_safety_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.fgMuted,
                    )
                    if (officialLaunchIntent != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MiuixTextButton(
                                text = stringResource(R.string.fw_update_open_official),
                                onClick = {
                                    showFirmwareUpdateDialog = false
                                    try {
                                        context.startActivity(officialLaunchIntent)
                                    } catch (_: Throwable) {
                                    }
                                },
                                colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            MiuixTextButton(
                                text = stringResource(R.string.action_cancel),
                                onClick = { showFirmwareUpdateDialog = false },
                                colors = MiuixButtonDefaults.textButtonColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        MiuixTextButton(
                            text = stringResource(android.R.string.ok),
                            onClick = { showFirmwareUpdateDialog = false },
                            colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else if (showFirmwareUpdateDialog && style == AppThemeStyle.EXPRESSIVE) {
            AlertDialog(
                onDismissRequest = { showFirmwareUpdateDialog = false },
                properties = EdgeToEdgeDialogProperties,
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 480.dp),
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                icon = if (posture.isTabletopPosture) null else {
                    {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.fw_update_dialog_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = {
                    ApplyDeskModeDialogGravity()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        versionPill()
                        if (activeFwUpdate.releaseNotes.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.fw_update_dialog_notes_header),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = activeFwUpdate.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(R.string.fw_update_dialog_safety_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    if (officialLaunchIntent != null) {
                        Button(
                            onClick = {
                                showFirmwareUpdateDialog = false
                                try {
                                    context.startActivity(officialLaunchIntent)
                                } catch (_: Throwable) {
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(R.string.fw_update_open_official))
                        }
                    } else {
                        TextButton(
                            onClick = { showFirmwareUpdateDialog = false },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(android.R.string.ok))
                        }
                    }
                },
                dismissButton = if (officialLaunchIntent != null) {
                    {
                        TextButton(
                            onClick = { showFirmwareUpdateDialog = false },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                } else {
                    null
                },
            )
        } else if (showFirmwareUpdateDialog) {
            Dialog(
                onDismissRequest = { showFirmwareUpdateDialog = false },
                properties = EdgeToEdgeDialogProperties,
            ) {
                ApplyDeskModeDialogGravity()
                Surface(
                    shape = RoundedCornerShape(if (isMonolith) 14.dp else 18.dp),
                    color = tokens.cardElevated,
                    tonalElevation = 0.dp,
                    border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                    modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val iconBoxShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(iconBoxShape)
                                    .background(if (isMonolith) Color.Transparent else tokens.glass)
                                    .border(
                                        width = if (isMonolith) 1.dp else 0.5.dp,
                                        color = if (isMonolith) tokens.accent else tokens.border,
                                        shape = iconBoxShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdateAlt,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = if (isMonolith) {
                                    stringResource(R.string.fw_update_dialog_title).uppercase()
                                } else {
                                    stringResource(R.string.fw_update_dialog_title)
                                },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                                ),
                                color = tokens.fgPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        ThemedDivider()
                        versionPill()
                        if (activeFwUpdate.releaseNotes.isNotBlank()) {
                            Text(
                                text = if (isMonolith) {
                                    stringResource(R.string.fw_update_dialog_notes_header).uppercase()
                                } else {
                                    stringResource(R.string.fw_update_dialog_notes_header)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                ),
                                color = tokens.fgPrimary,
                            )
                            Text(
                                text = activeFwUpdate.releaseNotes,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                ),
                                color = tokens.fgSecondary,
                            )
                        }
                        Text(
                            text = stringResource(R.string.fw_update_dialog_safety_note),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                            ),
                            color = tokens.fgMuted,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        if (officialLaunchIntent != null) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ThemedPrimaryButton(
                                    text = stringResource(R.string.fw_update_open_official),
                                    onClick = {
                                        showFirmwareUpdateDialog = false
                                        try {
                                            context.startActivity(officialLaunchIntent)
                                        } catch (_: Throwable) {
                                        }
                                    },
                                    height = 42.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                ThemedSecondaryButton(
                                    text = stringResource(R.string.action_cancel),
                                    onClick = { showFirmwareUpdateDialog = false },
                                    height = 42.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        } else {
                            ThemedPrimaryButton(
                                text = stringResource(android.R.string.ok),
                                onClick = { showFirmwareUpdateDialog = false },
                                height = 42.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FirmwareUpdateBannerCard(
    info: FirmwareUpdateInfo,
    onClick: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val title = stringResource(R.string.fw_update_available_title, info.latestVersion)
    val sub = stringResource(R.string.fw_update_available_sub, info.currentVersion)

    if (style == AppThemeStyle.HYPEROS) {
        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = tokens.cardRadius,
            insideMargin = PaddingValues(0.dp),
            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
        ) {
            SuperArrow(
                title = title,
                summary = sub,
                endActions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(miuixShape(8.dp))
                            .background(tokens.accentFill)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "v${info.latestVersion}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.accent,
                        )
                    }
                },
                onClick = onClick,
            )
        }
    } else {
        ThemedCard(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val fwBadgeShape = when (style) {
                    AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                    AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
                    else -> CircleShape
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(fwBadgeShape)
                        .background(
                            when (style) {
                                AppThemeStyle.MONOLITH -> Color.Transparent
                                AppThemeStyle.STUDIO -> tokens.glass
                                else -> tokens.accentFill
                            },
                        )
                        .then(
                            when (style) {
                                AppThemeStyle.MONOLITH -> Modifier.border(1.dp, tokens.accent, fwBadgeShape)
                                AppThemeStyle.STUDIO -> Modifier.border(0.5.dp, tokens.accent.copy(alpha = 0.45f), fwBadgeShape)
                                else -> Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdateAlt,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMonolith) title.uppercase() else title,
                        style = when {
                            style == AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.titleSmallEmphasized
                            isMonolith -> MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.5.sp,
                            )
                            else -> MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                            )
                        },
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isMonolith) sub.uppercase() else sub,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                            fontSize = if (isMonolith) 11.sp else MaterialTheme.typography.bodySmall.fontSize,
                        ),
                        color = tokens.fgSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = tokens.fgMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DemoSimulatorControlStrip(state: MoondropDeviceState) {
    val context = LocalContext.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val chipShape = when (style) {
        AppThemeStyle.HYPEROS -> miuixShape(10.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
        AppThemeStyle.EXPRESSIVE -> CircleShape
    }
    val chipBorder = when (style) {
        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
        else -> BorderStroke(0.75.dp, tokens.border)
    }
    val isPudding = !state.isUsbDevice && state.deviceName.contains("pudding", ignoreCase = true)
    val budsLabel = when {
        state.leftBattery == null && state.rightBattery != null -> "L: Offline"
        state.rightBattery == null && state.leftBattery != null -> "R: Offline"
        else -> "Buds: Both"
    }
    val touchLabel = when (state.touchProtocol) {
        com.reiux.moonpair.bluetooth.TouchProtocol.LEGACY_EARBUD_V1 -> "Touch: V1"
        com.reiux.moonpair.bluetooth.TouchProtocol.MODERN_V2 -> "Touch: V2"
        com.reiux.moonpair.bluetooth.TouchProtocol.MODERN_V3 -> "Touch: V3"
        com.reiux.moonpair.bluetooth.TouchProtocol.MODERN_V4 -> "Touch: V4"
    }

    val usbSupportsFwRead = !state.isUsbDevice ||
        state.protocolType == com.reiux.moonpair.bluetooth.ProtocolType.USB_SPV ||
        state.protocolType == com.reiux.moonpair.bluetooth.ProtocolType.USB_SYNOPSYS
    var hasLiveOta by remember(state.deviceName, state.isUsbDevice, usbSupportsFwRead) {
        mutableStateOf(false)
    }
    LaunchedEffect(state.deviceName, state.isUsbDevice, usbSupportsFwRead) {
        hasLiveOta = if (usbSupportsFwRead) {
            FirmwareUpdateChecker.hasLiveOtaEntry(context, state.deviceName, state.isUsbDevice)
        } else {
            false
        }
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        if (isPudding) {
            item(key = "demo_colorway") {
                DemoColorwayChip(colorCode = state.earbudColorCode)
            }
        }
        if (!state.isUsbDevice && !state.isSingleBattery) {
            item(key = "demo_single_bud") {
                Surface(
                    onClick = {
                        MoondropStateStore.update { cur ->
                            when {
                                cur.leftBattery != null && cur.rightBattery != null ->
                                    cur.copy(leftBattery = null, rightBattery = cur.rightBattery ?: 92)
                                cur.leftBattery == null && cur.rightBattery != null ->
                                    cur.copy(leftBattery = 94, rightBattery = null)
                                else ->
                                    cur.copy(leftBattery = 94, rightBattery = 92)
                            }
                        }
                    },
                    shape = chipShape,
                    color = if (isMonolith) Color.Transparent else tokens.track,
                    border = chipBorder,
                ) {
                    Text(
                        text = if (isMonolith || isStudio) budsLabel.uppercase() else budsLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                        ),
                        color = tokens.fgPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (!state.isUsbDevice && state.effectiveTouchSupported) {
            item(key = "demo_touch_ver") {
                Surface(
                    onClick = {
                        val all = com.reiux.moonpair.bluetooth.TouchProtocol.entries
                        val next = all[(all.indexOf(state.touchProtocol) + 1) % all.size]
                        MoondropStateStore.update { it.copy(touchProtocol = next) }
                    },
                    shape = chipShape,
                    color = if (isMonolith) Color.Transparent else tokens.track,
                    border = chipBorder,
                ) {
                    Text(
                        text = if (isMonolith || isStudio) touchLabel.uppercase() else touchLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                        ),
                        color = tokens.fgPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (hasLiveOta) {
            item(key = "demo_fw_ver") {
                val milestones = remember(state.deviceName, state.isUsbDevice) {
                    if (state.isUsbDevice) {
                        listOf<String?>(null, "0.9.0", "1.0.0", "1.5.0")
                    } else {
                        val prof = DeviceProfiles.resolve(state.deviceName)
                        val list = prof.firmwareGates.milestoneVersions.ifEmpty { listOf("1.0.0") }
                        listOf<String?>(null) + list
                    }
                }
                val currentIdx = milestones.indexOf(state.firmwareVersion).coerceAtLeast(0)
                val currentFwLabel = state.firmwareVersion?.let { "FW: v$it" } ?: "FW: Latest"
                val fwActive = state.firmwareVersion != null
                Surface(
                    onClick = {
                        val nextFw = milestones[(currentIdx + 1) % milestones.size]
                        MoondropStateStore.update { it.copy(firmwareVersion = nextFw) }
                    },
                    shape = chipShape,
                    color = when {
                        isMonolith && fwActive -> Color(0xFFD71921)
                        isMonolith -> Color.Transparent
                        isStudio && fwActive -> tokens.glass
                        fwActive -> tokens.accentFill
                        else -> tokens.track
                    },
                    border = when {
                        isMonolith && fwActive -> BorderStroke(1.5.dp, tokens.accent)
                        isMonolith -> BorderStroke(1.dp, tokens.border)
                        isStudio && fwActive -> BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.5f))
                        isStudio -> BorderStroke(0.5.dp, tokens.border)
                        else -> BorderStroke(0.75.dp, if (fwActive) tokens.accent.copy(alpha = 0.45f) else tokens.border)
                    },
                ) {
                    Text(
                        text = if (isMonolith || isStudio) currentFwLabel.uppercase() else currentFwLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                        ),
                        color = when {
                            isMonolith && fwActive -> Color.White
                            fwActive -> tokens.accent
                            else -> tokens.fgPrimary
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            item(key = "demo_fw_notif") {
                val notifLabel = "Demo FW Notif"
                Surface(
                    onClick = {
                        FirmwareUpdateChecker.postDemoNotificationAsync(
                            context = context,
                            deviceName = state.deviceName,
                            currentVersion = state.firmwareVersion,
                            isUsbDevice = state.isUsbDevice,
                        )
                    },
                    shape = chipShape,
                    color = if (isMonolith) Color.Transparent else tokens.track,
                    border = chipBorder,
                ) {
                    Text(
                        text = if (isMonolith || isStudio) notifLabel.uppercase() else notifLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                        ),
                        color = tokens.fgPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DisconnectedControlsBanner(
    deviceName: String,
    macAddress: String,
    isUsbDevice: Boolean,
    isConnecting: Boolean,
    onReconnect: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val usbTopologyVersion by UsbEchoAClient.usbTopologyVersion.collectAsState()
    val usbAwaitingPermission = remember(isUsbDevice, deviceName, macAddress, usbTopologyVersion) {
        if (!isUsbDevice) {
            false
        } else {
            UsbEchoAClient.findAttachedSupportedDevices(context).any { (dev, prod) ->
                (UsbEchoAClient.usbAddressFor(dev) == macAddress ||
                    prod.displayModel.equals(deviceName, ignoreCase = true)) &&
                    !UsbEchoAClient.hasPermission(context, dev)
            }
        }
    }
    val shortName = remember(deviceName) {
        deviceName.replace("MOONDROP ", "", ignoreCase = true).trim()
    }
    val titleText = when {
        usbAwaitingPermission && shortName.isNotEmpty() ->
            stringResource(R.string.usb_permission_needed_title, shortName)
        shortName.isNotEmpty() ->
            stringResource(R.string.eq_locked_device_disconnected, shortName)
        else ->
            stringResource(R.string.eq_locked_no_device)
    }
    val subtitleText = if (usbAwaitingPermission) {
        stringResource(R.string.usb_permission_needed_sub)
    } else {
        stringResource(R.string.device_controls_disconnected_hint)
    }
    val actionLabel = when {
        isConnecting -> stringResource(R.string.status_connecting)
        usbAwaitingPermission -> stringResource(R.string.usb_grant_access)
        else -> stringResource(R.string.device_reconnect)
    }
    val bluetoothLabel = stringResource(R.string.action_bluetooth)
    val statusIcon = if (isUsbDevice) Icons.Rounded.Usb else Icons.Rounded.BluetoothDisabled

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialShapes.Gem.toShape())
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (posture.isCompactWidth && !isUsbDevice) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onReconnect,
                                enabled = !isConnecting,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.buttonColors(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                if (isConnecting) {
                                    LoadingIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenBluetoothSettings,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = bluetoothLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!isUsbDevice) {
                                FilledTonalButton(
                                    onClick = onOpenBluetoothSettings,
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = bluetoothLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Button(
                                onClick = onReconnect,
                                enabled = !isConnecting,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.buttonColors(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                if (isConnecting) {
                                    LoadingIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            MiuixCard(
                modifier = modifier.fillMaxWidth(),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(miuixShape(12.dp))
                                .background(tokens.accentFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.fgPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (posture.isCompactWidth && !isUsbDevice) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MiuixButton(
                                onClick = onReconnect,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                enabled = !isConnecting,
                                cornerRadius = 16.dp,
                                minHeight = 48.dp,
                                colors = MiuixButtonDefaults.buttonColorsPrimary(),
                                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                if (isConnecting) {
                                    ThemedSpinner(size = 16.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = tokens.accentOn,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isConnecting) tokens.fgSecondary else tokens.accentOn,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            ThemedSecondaryButton(
                                text = bluetoothLabel,
                                onClick = onOpenBluetoothSettings,
                                icon = Icons.Rounded.Bluetooth,
                                height = 48.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!isUsbDevice) {
                                ThemedSecondaryButton(
                                    text = bluetoothLabel,
                                    onClick = onOpenBluetoothSettings,
                                    icon = Icons.Rounded.Bluetooth,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            MiuixButton(
                                onClick = onReconnect,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                enabled = !isConnecting,
                                cornerRadius = 16.dp,
                                minHeight = 48.dp,
                                colors = MiuixButtonDefaults.buttonColorsPrimary(),
                                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                if (isConnecting) {
                                    ThemedSpinner(size = 16.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = tokens.accentOn,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isConnecting) tokens.fgSecondary else tokens.accentOn,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
            val isMonolith = style == AppThemeStyle.MONOLITH
            val cardShape = RoundedCornerShape(tokens.cardRadius)
            val badgeShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
            val btnShape = RoundedCornerShape(if (isMonolith) 10.dp else 12.dp)
            Surface(
                shape = cardShape,
                color = tokens.cardElevated,
                border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                modifier = modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(badgeShape)
                                .background(if (isMonolith) Color.Transparent else tokens.glass)
                                .border(
                                    width = if (isMonolith) 1.dp else 0.5.dp,
                                    color = tokens.border,
                                    shape = badgeShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (isMonolith) titleText.uppercase() else titleText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                    fontSize = if (isMonolith) 12.5.sp else MaterialTheme.typography.titleSmall.fontSize,
                                ),
                                color = tokens.fgPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val reconnectBg = when {
                        isConnecting && isMonolith -> Color.Transparent
                        isConnecting -> tokens.glass
                        isMonolith -> Color(0xFFD71921)
                        else -> tokens.accent
                    }
                    val reconnectBorder = when {
                        isConnecting && isMonolith -> BorderStroke(1.dp, tokens.accent)
                        isConnecting -> BorderStroke(0.75.dp, tokens.accent.copy(alpha = 0.45f))
                        isMonolith -> null
                        else -> BorderStroke(0.75.dp, tokens.accentBright.copy(alpha = 0.45f))
                    }
                    val reconnectFg = when {
                        isConnecting -> tokens.fgPrimary
                        isMonolith -> Color.White
                        else -> tokens.accentOn
                    }
                    val bluetoothBannerBtn: @Composable (Modifier) -> Unit = { btnMod ->
                        Surface(
                            onClick = onOpenBluetoothSettings,
                            shape = btnShape,
                            color = if (isMonolith) Color.Transparent else tokens.glass,
                            border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .clip(btnShape),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = tokens.fgPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isMonolith) bluetoothLabel.uppercase() else bluetoothLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = tokens.fgPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    val reconnectBannerBtn: @Composable (Modifier) -> Unit = { btnMod ->
                        Surface(
                            onClick = onReconnect,
                            enabled = !isConnecting,
                            shape = btnShape,
                            color = reconnectBg,
                            border = reconnectBorder,
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .clip(btnShape),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (isConnecting) {
                                    ThemedSpinner(size = 14.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = reconnectFg,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isMonolith) actionLabel.uppercase() else actionLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = reconnectFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (posture.isCompactWidth && !isUsbDevice) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            reconnectBannerBtn(Modifier.fillMaxWidth())
                            bluetoothBannerBtn(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!isUsbDevice) {
                                bluetoothBannerBtn(Modifier.weight(1f))
                            }
                            reconnectBannerBtn(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DemoColorwayChip(colorCode: Int?) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val options = remember {
        listOf(
            0xF2 to ("Yellow" to Color(0xFFE2B45A)),
            0xF3 to ("Coffee" to Color(0xFFAB9382)),
            0xF4 to ("Grey" to Color(0xFFB4AFA2)),
            0xF5 to ("Black" to Color(0xFF282D34)),
        )
    }
    val normalized = when (colorCode) {
        in 0xF0..0xF5 -> colorCode
        in 0..5 -> 0xF0 + colorCode!!
        else -> 0xF2
    }
    val currentIdx = options.indexOfFirst { it.first == normalized }.coerceAtLeast(0)
    val (_, meta) = options[currentIdx]
    val (label, dotColor) = meta

    Surface(
        onClick = {
            val nextCode = options[(currentIdx + 1) % options.size].first
            MoondropStateStore.update { it.copy(earbudColorCode = nextCode) }
        },
        shape = when (style) {
            AppThemeStyle.HYPEROS -> miuixShape(10.dp)
            AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
            AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
            AppThemeStyle.EXPRESSIVE -> CircleShape
        },
        color = if (isMonolith) Color.Transparent else tokens.track,
        border = BorderStroke(
            width = when {
                isMonolith -> 1.dp
                isStudio -> 0.5.dp
                else -> 0.75.dp
            },
            color = tokens.border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(0.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            )
            val text = "Colorway: $label"
            Text(
                text = if (isMonolith || isStudio) text.uppercase() else text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                ),
                color = tokens.fgPrimary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyDeviceConnectContent(
    isScanning: Boolean,
    isWideLayout: Boolean,
    onOpenBluetoothSettings: () -> Unit,
    onScanAgain: () -> Unit,
    bottomContentPadding: Dp = 14.dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val useSideBySide = posture.isTwoPaneContent
    val reducedMotion = LocalReducedMotion.current
    val spin: Float
    val pulse: Float
    if (reducedMotion) {
        spin = 0f
        pulse = 1f
    } else {
        val badgeTransition = rememberInfiniteTransition(label = "emptyDeviceBadgeSpin")
        spin = badgeTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "emptyDeviceBadgeAngle",
        ).value
        pulse = badgeTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "emptyDeviceBadgePulse",
        ).value
    }

    val heroConnectCard: @Composable (Modifier) -> Unit = { cardModifier ->
        ThemedCard(
            containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                tokens.card
            },
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            modifier = cardModifier,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (style) {
                        AppThemeStyle.EXPRESSIVE -> {
                            ExpressiveFilledShape(
                                shape = MaterialShapes.Cookie9Sided.toShape(),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                rotationDegrees = spin,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        AppThemeStyle.HYPEROS -> {
                            val squircleShape = miuixShape(28.dp)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension / 2f
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            tokens.accent.copy(alpha = 0.22f * pulse),
                                            tokens.accent.copy(alpha = 0.05f * pulse),
                                            Color.Transparent,
                                        ),
                                    ),
                                    radius = r * (0.88f + 0.12f * pulse),
                                )
                                rotate(degrees = spin) {
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            colors = listOf(
                                                tokens.accent.copy(alpha = 0.0f),
                                                tokens.accent.copy(alpha = 0.55f),
                                                tokens.accentBright.copy(alpha = 0.85f),
                                                tokens.accent.copy(alpha = 0.15f),
                                                tokens.accent.copy(alpha = 0.0f),
                                            ),
                                        ),
                                        radius = r - 3.dp.toPx(),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(squircleShape)
                                    .background(tokens.accentFill)
                                    .border(1.dp, tokens.accent.copy(alpha = 0.35f), squircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        AppThemeStyle.STUDIO -> {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension / 2f
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            tokens.accent.copy(alpha = 0.24f),
                                            tokens.accent.copy(alpha = 0.04f),
                                            Color.Transparent,
                                        ),
                                    ),
                                    radius = r,
                                )
                                rotate(degrees = spin) {
                                    drawCircle(
                                        color = tokens.accent.copy(alpha = 0.45f),
                                        radius = r - 4.dp.toPx(),
                                        style = Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f),
                                        ),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentFill)
                                    .border(1.dp, tokens.accent.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        AppThemeStyle.MONOLITH -> {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension / 2f
                                rotate(degrees = spin) {
                                    drawCircle(
                                        color = tokens.accent.copy(alpha = 0.6f),
                                        radius = r - 3.dp.toPx(),
                                        style = Stroke(
                                            width = 1.6.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f),
                                        ),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(tokens.track)
                                    .border(1.dp, tokens.border, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = tokens.fgPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (style == AppThemeStyle.MONOLITH) {
                            stringResource(R.string.empty_device_title_mono).uppercase()
                        } else {
                            stringResource(R.string.empty_device_title)
                        },
                        style = if (style == AppThemeStyle.MONOLITH) {
                            MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DotoDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            )
                        } else {
                            MaterialTheme.typography.headlineSmall
                        },
                        color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.empty_device_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                        textAlign = TextAlign.Center,
                    )
                }

                val btActionBtn: @Composable (Modifier) -> Unit = { btnMod ->
                    if (style == AppThemeStyle.EXPRESSIVE) {
                        Button(
                            onClick = onOpenBluetoothSettings,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = btnMod.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_bluetooth),
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        ThemedPrimaryButton(
                            text = stringResource(R.string.action_bluetooth),
                            onClick = onOpenBluetoothSettings,
                            icon = Icons.Rounded.Bluetooth,
                            height = 44.dp,
                            modifier = btnMod,
                        )
                    }
                }
                val scanActionBtn: @Composable (Modifier) -> Unit = { btnMod ->
                    if (style == AppThemeStyle.EXPRESSIVE) {
                        FilledTonalButton(
                            onClick = onScanAgain,
                            enabled = !isScanning,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = btnMod.defaultMinSize(minHeight = 48.dp),
                        ) {
                            if (isScanning) {
                                LoadingIndicator(modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isScanning) stringResource(R.string.empty_device_scanning) else stringResource(R.string.empty_device_scan_again),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        ThemedSecondaryButton(
                            text = if (isScanning) stringResource(R.string.empty_device_scanning) else stringResource(R.string.empty_device_scan_again),
                            onClick = onScanAgain,
                            enabled = !isScanning,
                            loading = isScanning,
                            icon = Icons.Rounded.Refresh,
                            height = 44.dp,
                            modifier = btnMod,
                        )
                    }
                }

                if (posture.isCompactWidth) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        btActionBtn(Modifier.fillMaxWidth())
                        scanActionBtn(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        btActionBtn(Modifier.weight(1f))
                        scanActionBtn(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    val howToConnectCard: @Composable (Modifier) -> Unit = { cardModifier ->
        ThemedCard(
            contentPadding = PaddingValues(16.dp),
            modifier = cardModifier,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = if (style == AppThemeStyle.MONOLITH) stringResource(R.string.empty_device_how_to_mono).uppercase() else stringResource(R.string.empty_device_how_to),
                    style = if (style == AppThemeStyle.MONOLITH) {
                        MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DotoDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                )
                val howToIconShape = when (style) {
                    AppThemeStyle.HYPEROS -> miuixShape(tokens.innerRadius)
                    AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                    AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
                    AppThemeStyle.EXPRESSIVE -> RoundedCornerShape(tokens.innerRadius)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(howToIconShape)
                            .background(
                                when (style) {
                                    AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
                                    AppThemeStyle.MONOLITH -> Color.Transparent
                                    AppThemeStyle.STUDIO -> tokens.glass
                                    AppThemeStyle.HYPEROS -> tokens.accentFill
                                },
                            )
                            .then(
                                when (style) {
                                    AppThemeStyle.MONOLITH -> Modifier.border(1.dp, tokens.border, howToIconShape)
                                    AppThemeStyle.STUDIO -> Modifier.border(0.5.dp, tokens.border, howToIconShape)
                                    else -> Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = if (style == AppThemeStyle.EXPRESSIVE) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                tokens.accent
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (style == AppThemeStyle.MONOLITH) stringResource(R.string.empty_device_bt_title).uppercase() else stringResource(R.string.empty_device_bt_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                            ),
                            color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                        )
                        Text(
                            text = stringResource(R.string.empty_device_bt_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                        )
                    }
                }

                ThemedDivider()

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(howToIconShape)
                            .background(
                                when (style) {
                                    AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.tertiaryContainer
                                    AppThemeStyle.MONOLITH -> Color.Transparent
                                    AppThemeStyle.STUDIO -> tokens.glass
                                    AppThemeStyle.HYPEROS -> tokens.accentFill
                                },
                            )
                            .then(
                                when (style) {
                                    AppThemeStyle.MONOLITH -> Modifier.border(1.dp, tokens.border, howToIconShape)
                                    AppThemeStyle.STUDIO -> Modifier.border(0.5.dp, tokens.border, howToIconShape)
                                    else -> Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Usb,
                            contentDescription = null,
                            tint = if (style == AppThemeStyle.EXPRESSIVE) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                tokens.accent
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (style == AppThemeStyle.MONOLITH) stringResource(R.string.empty_device_usb_title).uppercase() else stringResource(R.string.empty_device_usb_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                            ),
                            color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                        )
                        Text(
                            text = stringResource(R.string.empty_device_usb_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                        )
                    }
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalOverscrollFactory provides if (style == AppThemeStyle.HYPEROS) null else LocalOverscrollFactory.current,
    ) {
        val horizontalPad = if (!isWideLayout && style == AppThemeStyle.HYPEROS) 12.dp else 16.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 14.dp,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(if (!isWideLayout && style == AppThemeStyle.HYPEROS) 12.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (useSideBySide) {
                item {
                    val leadingRail = if (isWideLayout) 84.dp else 0.dp
                    val startWeight = posture.twoPaneStartWeight(defaultWeight = 0.52f, leadingRailDp = leadingRail)
                    val endWeight = (1f - startWeight).coerceAtLeast(0.35f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp),
                        horizontalArrangement = Arrangement.spacedBy(posture.twoPaneHorizontalGap(16.dp)),
                        verticalAlignment = Alignment.Top,
                    ) {
                        heroConnectCard(Modifier.weight(startWeight))
                        howToConnectCard(Modifier.weight(endWeight))
                    }
                }
            } else {
                val singleWidthModifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (posture.isLandscape && posture.isMediumWidth) 640.dp else Dp.Infinity)
                item {
                    heroConnectCard(singleWidthModifier)
                }
                item {
                    howToConnectCard(singleWidthModifier)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsTabScreen(
    state: MoondropDeviceState,
    settings: AppSettings,
    hasRuntimePermissions: Boolean,
    hasOverlayPermission: Boolean,
    isBackgroundRestricted: Boolean,
    onOpenThemeSettings: () -> Unit,
    onToggleMonitor: (Boolean) -> Unit,
    onToggleAutoPopup: (Boolean) -> Unit,
    onToggleNearbyPairingPopup: (Boolean) -> Unit,
    onToggleHideLockscreen: (Boolean) -> Unit,
    onToggleHideLandscape: (Boolean) -> Unit,
    onToggleOngoingNotif: (Boolean) -> Unit,
    onOpenPerAppProfiles: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestOverlay: () -> Unit,
    onOpenBackgroundSettings: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenAdvanced: () -> Unit,
    bottomContentPadding: Dp = 12.dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    val posture = LocalWindowPosture.current
    val isExpandedTwoPane = posture.isTwoPaneContent
    val singleColWidthMod = if (!isExpandedTwoPane && posture.isLandscape && posture.isMediumWidth) {
        Modifier.widthIn(max = 640.dp)
    } else {
        Modifier
    }

    val perAppSubtitle = if (settings.perAppProfilesEnabled) {
        val n = settings.perAppRules.size
        when (n) {
            0 -> stringResource(R.string.settings_per_app_sub_empty)
            1 -> stringResource(R.string.settings_per_app_sub_count_one, n)
            else -> stringResource(R.string.settings_per_app_sub_count_other, n)
        }
    } else {
        stringResource(R.string.settings_per_app_sub_off)
    }

    val setupBannerItems: LazyListScope.() -> Unit = {
        // Conditional Setup Banner — vanishes automatically once all permissions & background access are granted
        val showBgRestrictedWarning = isBackgroundRestricted && settings.backgroundMonitorEnabled
        val missingCount = (if (!hasRuntimePermissions) 1 else 0) +
            (if (!hasOverlayPermission) 1 else 0) +
            (if (showBgRestrictedWarning) 1 else 0)
        if (missingCount > 0) {
            val onlyBgRestricted = showBgRestrictedWarning && hasRuntimePermissions && hasOverlayPermission
            val btnHeight = if (style == AppThemeStyle.EXPRESSIVE) 48.dp else 40.dp
            item {
                ThemedCard(
                    containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        tokens.cardElevated
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(singleColWidthMod),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(
                                if (onlyBgRestricted) R.string.settings_bg_restricted_title else R.string.settings_finish_setup,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (style == AppThemeStyle.EXPRESSIVE) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                tokens.fgPrimary
                            },
                        )
                        Text(
                            text = stringResource(
                                if (onlyBgRestricted) R.string.settings_bg_restricted_desc else R.string.settings_finish_setup_desc,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (style == AppThemeStyle.EXPRESSIVE) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                tokens.fgSecondary
                            },
                        )
                        if (posture.isCompactWidth && missingCount >= 2) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!hasRuntimePermissions) {
                                    ThemedPrimaryButton(
                                        text = stringResource(R.string.settings_allow_bluetooth),
                                        onClick = onRequestPermissions,
                                        height = btnHeight,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (!hasOverlayPermission) {
                                    ThemedSecondaryButton(
                                        text = stringResource(R.string.settings_allow_overlay),
                                        onClick = onRequestOverlay,
                                        height = btnHeight,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (showBgRestrictedWarning) {
                                    ThemedSecondaryButton(
                                        text = stringResource(R.string.settings_allow_background),
                                        onClick = onOpenBackgroundSettings,
                                        height = btnHeight,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!hasRuntimePermissions) {
                                    ThemedPrimaryButton(
                                        text = stringResource(R.string.settings_allow_bluetooth),
                                        onClick = onRequestPermissions,
                                        height = btnHeight,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (!hasOverlayPermission) {
                                    ThemedSecondaryButton(
                                        text = stringResource(R.string.settings_allow_overlay),
                                        onClick = onRequestOverlay,
                                        height = btnHeight,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (showBgRestrictedWarning) {
                                    if (onlyBgRestricted) {
                                        ThemedPrimaryButton(
                                            text = stringResource(R.string.settings_allow_background),
                                            onClick = onOpenBackgroundSettings,
                                            height = btnHeight,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        ThemedSecondaryButton(
                                            text = stringResource(R.string.settings_allow_background),
                                            onClick = onOpenBackgroundSettings,
                                            height = btnHeight,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val appearancePaneItems: LazyListScope.() -> Unit = {
        // Group 0: Appearance (Theme & Appearance sub-screen + Language)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(singleColWidthMod),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemedSectionHeader(stringResource(R.string.settings_section_appearance))
                if (style == AppThemeStyle.HYPEROS) {
                    val context = LocalContext.current
                    val config = LocalConfiguration.current
                    val useSystemAppLocale = remember(context) { LocaleHelper.supportsNativeAppInfoLocale(context) }

                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        SuperArrow(
                            title = stringResource(R.string.settings_theme_appearance_title),
                            summary = stringResource(R.string.settings_theme_appearance_sub),
                            endActions = {
                                Text(
                                    text = stringResource(settings.themeStyle.labelRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                            },
                            onClick = onOpenThemeSettings,
                        )
                        if (useSystemAppLocale) {
                            val curLang = remember(context, config) { LocaleHelper.getCurrentSystemPerAppLanguage(context) }
                            SuperArrow(
                                title = stringResource(R.string.settings_language),
                                summary = stringResource(R.string.settings_language_app_info_sub),
                                endActions = {
                                    Text(
                                        text = stringResource(curLang.labelRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.fgSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 6.dp),
                                    )
                                },
                                onClick = { LocaleHelper.openSystemAppLocaleSettings(context) },
                            )
                        } else {
                            val langItems = AppLanguage.entries.map { stringResource(it.labelRes) }
                            val selectedLangIdx = AppLanguage.entries.indexOf(settings.appLanguage).coerceAtLeast(0)
                            WindowDropdown(
                                items = langItems,
                                selectedIndex = selectedLangIdx,
                                title = stringResource(R.string.settings_language),
                                summary = stringResource(R.string.settings_language_in_app_sub),
                                showValue = true,
                                onSelectedIndexChange = { idx ->
                                    val nextLang = AppLanguage.entries.getOrNull(idx) ?: return@WindowDropdown
                                    if (nextLang != settings.appLanguage) {
                                        LocaleHelper.applyInAppLanguage(context, nextLang)
                                        context.findActivity()?.recreate()
                                    }
                                },
                            )
                        }
                    }
                } else {
                    if (style == AppThemeStyle.EXPRESSIVE) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SegmentedActionRow(
                                shape = topShape,
                                badgeShape = MaterialShapes.Sunny.toShape(),
                                icon = Icons.Rounded.Palette,
                                title = stringResource(R.string.settings_theme_appearance_title),
                                subtitle = stringResource(R.string.settings_theme_appearance_sub),
                                trailingText = stringResource(settings.themeStyle.labelRes),
                                highlighted = true,
                                onClick = onOpenThemeSettings,
                            )
                            LanguageSettingCard(
                                selectedLanguage = settings.appLanguage,
                                shape = botShape,
                            )
                        }
                    } else {
                        ThemedCard(
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            UnifiedActionRow(
                                icon = Icons.Rounded.Palette,
                                title = stringResource(R.string.settings_theme_appearance_title),
                                subtitle = stringResource(R.string.settings_theme_appearance_sub),
                                trailingText = stringResource(settings.themeStyle.labelRes),
                                highlighted = true,
                                onClick = onOpenThemeSettings,
                            )
                            ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            LanguageSettingCard(
                                selectedLanguage = settings.appLanguage,
                                inCard = false,
                            )
                        }
                    }
                }
            }
        }
    }

    val generalToggleItems: LazyListScope.() -> Unit = {
        // Group 1: General
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(singleColWidthMod),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemedSectionHeader(stringResource(R.string.settings_section_general))
                if (style == AppThemeStyle.EXPRESSIVE) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = topShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(topShape),
                        ) {
                            ConnectionPopupSettingBlock(
                                settings = settings,
                                onToggleAutoPopup = onToggleAutoPopup,
                                onToggleNearbyPairingPopup = onToggleNearbyPairingPopup,
                                onToggleHideLockscreen = onToggleHideLockscreen,
                                onToggleHideLandscape = onToggleHideLandscape,
                            )
                        }
                        SegmentedSettingCard(
                            shape = midShape,
                            title = stringResource(R.string.settings_bg_monitor),
                            subtitle = stringResource(R.string.settings_bg_monitor_sub),
                            checked = state.isMonitoring,
                            onCheckedChange = onToggleMonitor,
                        )
                        SegmentedSettingCard(
                            shape = midShape,
                            title = stringResource(R.string.settings_notif_controls),
                            subtitle = stringResource(R.string.settings_notif_controls_sub),
                            checked = settings.ongoingNotificationEnabled,
                            onCheckedChange = onToggleOngoingNotif,
                        )
                        SegmentedActionRow(
                            shape = botShape,
                            badgeShape = MaterialShapes.SoftBurst.toShape(),
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.settings_per_app_title),
                            subtitle = perAppSubtitle,
                            trailingText = if (settings.perAppProfilesEnabled) stringResource(R.string.action_on) else stringResource(R.string.action_off),
                            highlighted = settings.perAppProfilesEnabled,
                            onClick = onOpenPerAppProfiles,
                        )
                    }
                } else if (style == AppThemeStyle.HYPEROS) {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        SuperSwitch(
                            checked = settings.autoPopupEnabled,
                            onCheckedChange = onToggleAutoPopup,
                            title = stringResource(R.string.settings_popup_title),
                            summary = stringResource(R.string.settings_popup_sub),
                        )
                        AnimatedVisibility(
                            visible = settings.autoPopupEnabled,
                            enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                            exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                                fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (com.reiux.moonpair.bluetooth.NearbyPairingManager.isSupportedOnDevice()) {
                                    SuperSwitch(
                                        checked = settings.nearbyPairingPopupEnabled,
                                        onCheckedChange = onToggleNearbyPairingPopup,
                                        title = stringResource(R.string.settings_popup_nearby_title),
                                        summary = stringResource(R.string.settings_popup_nearby_sub),
                                        insideMargin = PaddingValues(start = 28.dp, top = 14.dp, end = 16.dp, bottom = 14.dp),
                                    )
                                }
                                SuperSwitch(
                                    checked = settings.hideOnLockScreen,
                                    onCheckedChange = onToggleHideLockscreen,
                                    title = stringResource(R.string.settings_popup_hide_lock),
                                    insideMargin = PaddingValues(start = 28.dp, top = 14.dp, end = 16.dp, bottom = 14.dp),
                                )
                                SuperSwitch(
                                    checked = settings.hideInLandscape,
                                    onCheckedChange = onToggleHideLandscape,
                                    title = stringResource(R.string.settings_popup_hide_land),
                                    insideMargin = PaddingValues(start = 28.dp, top = 14.dp, end = 16.dp, bottom = 14.dp),
                                )
                            }
                        }
                        SuperSwitch(
                            checked = state.isMonitoring,
                            onCheckedChange = onToggleMonitor,
                            title = stringResource(R.string.settings_bg_monitor),
                            summary = stringResource(R.string.settings_bg_monitor_sub),
                        )
                        SuperSwitch(
                            checked = settings.ongoingNotificationEnabled,
                            onCheckedChange = onToggleOngoingNotif,
                            title = stringResource(R.string.settings_notif_controls),
                            summary = stringResource(R.string.settings_notif_controls_sub),
                        )
                        SuperArrow(
                            title = stringResource(R.string.settings_per_app_title),
                            summary = perAppSubtitle,
                            endActions = {
                                Text(
                                    text = if (settings.perAppProfilesEnabled) stringResource(R.string.action_on) else stringResource(R.string.action_off),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (settings.perAppProfilesEnabled) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (settings.perAppProfilesEnabled) tokens.accent else tokens.fgSecondary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                            },
                            onClick = onOpenPerAppProfiles,
                        )
                    }
                } else {
                    ThemedCard(
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ConnectionPopupSettingBlock(
                            settings = settings,
                            onToggleAutoPopup = onToggleAutoPopup,
                            onToggleNearbyPairingPopup = onToggleNearbyPairingPopup,
                            onToggleHideLockscreen = onToggleHideLockscreen,
                            onToggleHideLandscape = onToggleHideLandscape,
                        )
                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_bg_monitor),
                            subtitle = stringResource(R.string.settings_bg_monitor_sub),
                            checked = state.isMonitoring,
                            onCheckedChange = onToggleMonitor,
                        )
                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_notif_controls),
                            subtitle = stringResource(R.string.settings_notif_controls_sub),
                            checked = settings.ongoingNotificationEnabled,
                            onCheckedChange = onToggleOngoingNotif,
                        )
                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        UnifiedActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.settings_per_app_title),
                            subtitle = perAppSubtitle,
                            trailingText = if (settings.perAppProfilesEnabled) stringResource(R.string.action_on) else stringResource(R.string.action_off),
                            highlighted = settings.perAppProfilesEnabled,
                            onClick = onOpenPerAppProfiles,
                        )
                    }
                }
            }
        }
    }

    val generalPaneItems: LazyListScope.() -> Unit = {
        setupBannerItems()
        appearancePaneItems()
        generalToggleItems()
    }

    val systemPaneItems: LazyListScope.() -> Unit = {
        // Group 2: System
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(singleColWidthMod),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemedSectionHeader(stringResource(R.string.settings_section_system))
                if (style == AppThemeStyle.EXPRESSIVE) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SegmentedActionRow(
                            shape = topShape,
                            badgeShape = MaterialShapes.Gem.toShape(),
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.settings_advanced_title),
                            subtitle = if (BuildConfig.DEBUG) {
                                stringResource(R.string.settings_advanced_sub_debug)
                            } else {
                                stringResource(R.string.settings_advanced_sub_release)
                            },
                            trailingText = stringResource(R.string.action_open),
                            highlighted = false,
                            onClick = onOpenAdvanced,
                        )
                        SegmentedActionRow(
                            shape = botShape,
                            badgeShape = MaterialShapes.Flower.toShape(),
                            icon = Icons.Rounded.Layers,
                            title = stringResource(R.string.settings_welcome_title),
                            subtitle = stringResource(R.string.settings_welcome_sub),
                            trailingText = stringResource(R.string.action_open),
                            highlighted = false,
                            onClick = onReplayOnboarding,
                        )
                    }
                } else if (style == AppThemeStyle.HYPEROS) {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        SuperArrow(
                            title = stringResource(R.string.settings_advanced_title),
                            summary = if (BuildConfig.DEBUG) {
                                stringResource(R.string.settings_advanced_sub_debug)
                            } else {
                                stringResource(R.string.settings_advanced_sub_release)
                            },
                            onClick = onOpenAdvanced,
                        )
                        SuperArrow(
                            title = stringResource(R.string.settings_welcome_title),
                            summary = stringResource(R.string.settings_welcome_sub),
                            onClick = onReplayOnboarding,
                        )
                    }
                } else {
                    ThemedCard(
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        UnifiedActionRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.settings_advanced_title),
                            subtitle = if (BuildConfig.DEBUG) {
                                stringResource(R.string.settings_advanced_sub_debug)
                            } else {
                                stringResource(R.string.settings_advanced_sub_release)
                            },
                            trailingText = stringResource(R.string.action_open),
                            highlighted = false,
                            onClick = onOpenAdvanced,
                        )
                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        UnifiedActionRow(
                            icon = Icons.Rounded.Layers,
                            title = stringResource(R.string.settings_welcome_title),
                            subtitle = stringResource(R.string.settings_welcome_sub),
                            trailingText = stringResource(R.string.action_open),
                            highlighted = false,
                            onClick = onReplayOnboarding,
                        )
                    }
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalOverscrollFactory provides if (style == AppThemeStyle.HYPEROS) null else LocalOverscrollFactory.current,
    ) {
        if (posture.isTabletopPosture) {
            val (deskMeasureMod, topStageHeight) = rememberDeskTopStageSpec(posture)
            val horizontalPad = if (style == AppThemeStyle.HYPEROS) 12.dp else 16.dp
            val itemSpacing = if (style == AppThemeStyle.HYPEROS) 12.dp else 18.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(deskMeasureMod)
                    .padding(horizontal = horizontalPad),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topStageHeight)
                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(itemSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    setupBannerItems()
                    appearancePaneItems()
                }
                Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                    contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(itemSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    generalToggleItems()
                    systemPaneItems()
                }
            }
        } else if (isExpandedTwoPane) {
            val hasFloatingBottomBar = style == AppThemeStyle.HYPEROS &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                settings.hyperOsFloatingNavBar
            val leadingRail = if (posture.showNavigationRail && !hasFloatingBottomBar) 84.dp else 0.dp
            val startWeight = posture.twoPaneStartWeight(defaultWeight = 0.56f, leadingRailDp = leadingRail)
            val endWeight = (1f - startWeight).coerceAtLeast(0.35f)
            val paneGap = posture.twoPaneHorizontalGap(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(paneGap),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(startWeight)
                        .fillMaxHeight()
                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = generalPaneItems,
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(endWeight)
                        .fillMaxHeight()
                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = systemPaneItems,
                )
            }
        } else {
            val horizontalPad = if (style == AppThemeStyle.HYPEROS) 12.dp else 16.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 12.dp,
                    bottom = bottomContentPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(if (style == AppThemeStyle.HYPEROS) 12.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                generalPaneItems()
                systemPaneItems()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LanguageSettingCard(
    selectedLanguage: AppLanguage,
    shape: Shape? = null,
    inCard: Boolean = true,
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val useSystemAppLocale = remember(context) { LocaleHelper.supportsNativeAppInfoLocale(context) }

    val iconBadgeShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialShapes.Clover4Leaf.toShape()
        AppThemeStyle.HYPEROS -> miuixShape(12.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
    }
    val iconBadgeBg = when {
        isExpressive -> MaterialTheme.colorScheme.secondaryContainer
        isMonolith -> Color.Transparent
        isStudio -> tokens.glass
        else -> tokens.accentFill
    }
    val iconBadgeFg = if (isExpressive) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        tokens.accent
    }
    val iconBadgeBorderModifier = when {
        isMonolith -> Modifier.border(1.dp, tokens.border, iconBadgeShape)
        isStudio -> Modifier.border(0.5.dp, tokens.border, iconBadgeShape)
        else -> Modifier
    }

    if (useSystemAppLocale) {
        val curLang = remember(context, config) { LocaleHelper.getCurrentSystemPerAppLanguage(context) }
        val cardContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isExpressive) 14.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(iconBadgeShape)
                        .background(iconBadgeBg)
                        .then(iconBadgeBorderModifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = iconBadgeFg,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (isMonolith) stringResource(R.string.settings_language).uppercase() else stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(R.string.settings_language_app_info_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = when (style) {
                            AppThemeStyle.EXPRESSIVE -> CircleShape
                            AppThemeStyle.HYPEROS -> miuixShape(8.dp)
                            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                        },
                        color = when {
                            isExpressive -> MaterialTheme.colorScheme.primaryContainer
                            isMonolith -> Color.Transparent
                            isStudio -> tokens.glass
                            else -> tokens.accentFill
                        },
                        border = when {
                            isMonolith -> BorderStroke(1.dp, tokens.accent)
                            isStudio -> BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.45f))
                            else -> null
                        },
                    ) {
                        val langText = stringResource(curLang.labelRes)
                        Text(
                            text = if (isMonolith || isStudio) langText.uppercase() else langText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                            ),
                            color = if (isExpressive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                tokens.accent
                            },
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        val btnText = stringResource(R.string.settings_language_app_info_btn)
                        Text(
                            text = if (isMonolith) btnText.uppercase() else btnText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                            ),
                            color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
        if (isExpressive) {
            val langShape = shape ?: RoundedCornerShape(tokens.cardRadius)
            Surface(
                onClick = { LocaleHelper.openSystemAppLocaleSettings(context) },
                shape = langShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(langShape),
            ) {
                cardContent()
            }
        } else if (inCard) {
            ThemedCard(
                onClick = { LocaleHelper.openSystemAppLocaleSettings(context) },
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                cardContent()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { LocaleHelper.openSystemAppLocaleSettings(context) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                cardContent()
            }
        }
    } else {
        val preAndroid13Content: @Composable () -> Unit = {
            Column(
                modifier = if (isExpressive) Modifier.padding(14.dp) else Modifier,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(iconBadgeShape)
                            .background(iconBadgeBg)
                            .then(iconBadgeBorderModifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = iconBadgeFg,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (isMonolith) stringResource(R.string.settings_language).uppercase() else stringResource(R.string.settings_language),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                            ),
                            color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                        )
                        Text(
                            text = stringResource(R.string.settings_language_in_app_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.chunked(2).forEach { rowLanguages ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowLanguages.forEach { lang ->
                                val isSelected = lang == selectedLanguage
                                if (isExpressive) {
                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            if (!isSelected) {
                                                LocaleHelper.applyInAppLanguage(context, lang)
                                                context.findActivity()?.recreate()
                                            }
                                        },
                                        shapes = ToggleButtonDefaults.shapes(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp),
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = stringResource(R.string.action_selected),
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = stringResource(lang.labelRes),
                                            style = if (isSelected) {
                                                MaterialTheme.typography.labelLargeEmphasized
                                            } else {
                                                MaterialTheme.typography.labelLarge
                                            },
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    val chipBg = when {
                                        isMonolith && isSelected -> tokens.accent
                                        isMonolith -> Color.Transparent
                                        isStudio && isSelected -> tokens.glass
                                        isSelected -> tokens.accentFill
                                        else -> tokens.track
                                    }
                                    val chipFg = when {
                                        isMonolith && isSelected -> tokens.accentOn
                                        isSelected -> tokens.fgPrimary
                                        else -> tokens.fgSecondary
                                    }
                                    val chipBorder = BorderStroke(
                                        width = when {
                                            isMonolith && isSelected -> 1.5.dp
                                            isMonolith -> 1.dp
                                            isStudio -> 0.5.dp
                                            isSelected -> 1.25.dp
                                            else -> tokens.cardBorderWidth.coerceAtLeast(0.6.dp)
                                        },
                                        color = when {
                                            isStudio && isSelected -> tokens.accent.copy(alpha = 0.65f)
                                            isSelected -> tokens.accent
                                            else -> tokens.border
                                        },
                                    )
                                    val langChipShape = when (style) {
                                        AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                                        AppThemeStyle.HYPEROS -> miuixShape(tokens.innerRadius)
                                        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
                                        AppThemeStyle.EXPRESSIVE -> CircleShape
                                    }
                                    Surface(
                                        onClick = {
                                            if (!isSelected) {
                                                LocaleHelper.applyInAppLanguage(context, lang)
                                                context.findActivity()?.recreate()
                                            }
                                        },
                                        shape = langChipShape,
                                        color = chipBg,
                                        border = chipBorder,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(langChipShape),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = stringResource(R.string.action_selected),
                                                    tint = if (isMonolith) Color.White else tokens.accent,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                            val labelStr = stringResource(lang.labelRes)
                                            Text(
                                                text = if (isMonolith) labelStr.uppercase() else labelStr,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
                                                ),
                                                color = chipFg,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (isExpressive) {
            Surface(
                shape = shape ?: RoundedCornerShape(tokens.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                preAndroid13Content()
            }
        } else if (inCard) {
            ThemedCard(
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                preAndroid13Content()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                preAndroid13Content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectionPopupSettingBlock(
    settings: AppSettings,
    onToggleAutoPopup: (Boolean) -> Unit,
    onToggleNearbyPairingPopup: (Boolean) -> Unit,
    onToggleHideLockscreen: (Boolean) -> Unit,
    onToggleHideLandscape: (Boolean) -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch) { onToggleAutoPopup(!settings.autoPopupEnabled) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_popup_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.fgPrimary,
                )
                Text(
                    text = stringResource(R.string.settings_popup_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.fgSecondary,
                )
            }
            ExpressiveSwitch(
                checked = settings.autoPopupEnabled,
                onCheckedChange = onToggleAutoPopup,
            )
        }

        AnimatedVisibility(
            visible = settings.autoPopupEnabled,
            enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (com.reiux.moonpair.bluetooth.NearbyPairingManager.isSupportedOnDevice()) {
                    ThemedSelectableChip(
                        label = stringResource(R.string.settings_popup_nearby_chip),
                        selected = settings.nearbyPairingPopupEnabled,
                        leadingIcon = if (settings.nearbyPairingPopupEnabled) Icons.Rounded.Check else null,
                        onClick = { onToggleNearbyPairingPopup(!settings.nearbyPairingPopupEnabled) },
                    )
                }
                ThemedSelectableChip(
                    label = stringResource(R.string.settings_popup_hide_lock),
                    selected = settings.hideOnLockScreen,
                    leadingIcon = if (settings.hideOnLockScreen) Icons.Rounded.Check else null,
                    onClick = { onToggleHideLockscreen(!settings.hideOnLockScreen) },
                )
                ThemedSelectableChip(
                    label = stringResource(R.string.settings_popup_hide_land),
                    selected = settings.hideInLandscape,
                    leadingIcon = if (settings.hideInLandscape) Icons.Rounded.Check else null,
                    onClick = { onToggleHideLandscape(!settings.hideInLandscape) },
                )
            }
        }
    }
}

@Composable
private fun SegmentedSettingCard(
    shape: Shape,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        SettingsSwitchRow(
            title = title,
            subtitle = subtitle,
            checked = checked,
            onCheckedChange = onCheckedChange,
            rowClickable = false,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SegmentedActionRow(
    shape: Shape,
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    badgeShape: Shape = MaterialShapes.Cookie4Sided.toShape(),
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(badgeShape)
                    .background(
                        if (highlighted) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun UnifiedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val badgeShape = when (style) {
        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
        AppThemeStyle.HYPEROS -> miuixShape(tokens.innerRadius)
        AppThemeStyle.EXPRESSIVE -> RoundedCornerShape(tokens.innerRadius)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(badgeShape)
                .background(
                    when {
                        isMonolith && highlighted -> Color(0xFFD71921)
                        isMonolith -> Color.Transparent
                        isStudio && highlighted -> tokens.glass
                        highlighted -> tokens.accentFill
                        else -> tokens.track
                    },
                )
                .then(
                    when {
                        isMonolith -> Modifier.border(
                            width = 1.dp,
                            color = if (highlighted) tokens.accent else tokens.border,
                            shape = badgeShape,
                        )
                        isStudio -> Modifier.border(
                            width = 0.5.dp,
                            color = if (highlighted) tokens.accent.copy(alpha = 0.45f) else tokens.border,
                            shape = badgeShape,
                        )
                        else -> Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (highlighted) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = when {
                    isMonolith && highlighted -> Color.White
                    highlighted -> tokens.accent
                    else -> tokens.fgSecondary
                },
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isMonolith) title.uppercase() else title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                ),
                color = tokens.fgPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.fgSecondary,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (isMonolith || isStudio) trailingText.uppercase() else trailingText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                ),
                color = if (highlighted) tokens.accent else tokens.fgSecondary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = tokens.fgMuted,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    rowClickable: Boolean = true,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (rowClickable) {
                    Modifier.clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
                } else {
                    Modifier
                },
            )
            .padding(contentPadding)
            .alpha(if (enabled) 1f else 0.48f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
            )
        }
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UsbDacStatRow(state: MoondropDeviceState) {
    val caps = state.usbCapabilities
    val liveRateLabel = state.usbLiveSampleRateHz?.let { hz ->
        if (hz % 1000 == 0) "${hz / 1000} kHz" else "${"%.1f".format(hz / 1000f)} kHz"
    } ?: if (caps.supportsHardwareEq && caps.sampleRateLabel.endsWith("kHz")) {
        "${caps.sampleRateLabel} DSP"
    } else {
        caps.sampleRateLabel
    }
    val dspBandLabel = if (caps.supportsHardwareEq && caps.bandCount > 0) {
        stringResource(R.string.status_band_short, caps.bandCount)
    } else {
        caps.sampleRateLabel
    }
    val activeFilter = state.dacFilterIndex?.let { DacFilterMode.fromWire(it)?.shortName } ?: "--"
    val ampLabel = when (state.dacWorkMode) {
        0 -> "Class-H"
        1 -> "Class-AB"
        else -> "--"
    }
    val gainLabel = when (caps.gainStyle) {
        UsbGainStyle.TWO_STEP_LOW_HIGH -> when (state.usbOutputMode) {
            0 -> stringResource(R.string.gain_low)
            1 -> stringResource(R.string.gain_high)
            else -> "--"
        }
        UsbGainStyle.THREE_STEP_PRESET -> when (state.usbPresetGain) {
            0 -> stringResource(R.string.gain_low)
            1 -> stringResource(R.string.gain_medium)
            2 -> stringResource(R.string.gain_high)
            else -> "--"
        }
        UsbGainStyle.NONE -> "--"
    }

    val tiles: List<Pair<String, String>> = when {
        caps.supportsVolume -> listOf(
            stringResource(R.string.device_stat_volume) to (state.usbVolume?.let { "$it%" } ?: "--"),
            if (caps.gainStyle != UsbGainStyle.NONE) {
                stringResource(R.string.device_stat_gain) to gainLabel
            } else {
                stringResource(R.string.device_stat_dsp) to dspBandLabel
            },
            if (caps.supportsDacFilter) {
                stringResource(R.string.device_stat_filter) to activeFilter
            } else {
                stringResource(R.string.device_stat_rate) to liveRateLabel
            },
        )
        caps.supportsAmpMode || caps.supportsDacFilter -> listOf(
            if (caps.supportsAmpMode) {
                stringResource(R.string.device_stat_amp) to ampLabel
            } else {
                stringResource(R.string.device_stat_dsp) to dspBandLabel
            },
            if (caps.gainStyle != UsbGainStyle.NONE) {
                stringResource(R.string.device_stat_gain) to gainLabel
            } else {
                stringResource(R.string.device_stat_dsp) to dspBandLabel
            },
            if (caps.supportsDacFilter) {
                stringResource(R.string.device_stat_filter) to activeFilter
            } else {
                stringResource(R.string.device_stat_rate) to liveRateLabel
            },
        )
        caps.supportsMicEnc || caps.supportsMicMonitor -> listOf(
            stringResource(R.string.device_stat_dsp) to dspBandLabel,
            stringResource(R.string.device_stat_rate) to liveRateLabel,
            stringResource(R.string.device_stat_mic) to when {
                state.usbMicEncEnabled -> stringResource(R.string.device_stat_enc_on)
                state.usbMicGainDb != null -> "${if (state.usbMicGainDb > 0f) "+" else ""}${"%.1f".format(state.usbMicGainDb)} dB"
                else -> stringResource(R.string.status_ready)
            },
        )
        else -> listOf(
            stringResource(R.string.device_stat_dsp) to dspBandLabel,
            stringResource(R.string.device_stat_rate) to liveRateLabel,
            stringResource(R.string.device_stat_preset) to when {
                !caps.supportsHardwareEq -> "--"
                state.currentEqPreset >= 0 -> "#${state.currentEqPreset + 1}"
                else -> stringResource(R.string.device_stat_custom)
            },
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tiles.forEach { (label, value) ->
            UsbSpecTile(
                label = label,
                value = value,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun UsbSpecTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    Surface(
        modifier = modifier,
        shape = when (style) {
            AppThemeStyle.HYPEROS -> miuixShape(10.dp)
            AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
            AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
            AppThemeStyle.EXPRESSIVE -> RoundedCornerShape(tokens.innerRadius)
        },
        color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.surfaceContainer else tokens.card,
        border = when (style) {
            AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
            AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
            else -> if (tokens.cardBorderWidth > 0.dp) BorderStroke(tokens.cardBorderWidth, tokens.border) else null
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = if (isMonolith || isStudio) label.uppercase() else label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                ),
                color = tokens.fgMuted,
                maxLines = 1,
            )
            Text(
                text = if (isMonolith) value.uppercase() else value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                ),
                color = tokens.fgPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UsbVolumeCard(
    volume: Int,
    onChangeVolume: (Int) -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    var draftVol by remember(volume) { mutableFloatStateOf(volume.toFloat()) }
    var preMuteVol by remember { mutableStateOf<Int?>(null) }
    val rounded = kotlin.math.round(draftVol).toInt().coerceIn(0, 100)
    val isMuted = rounded == 0

    val cardContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMonolith) stringResource(R.string.usb_hw_volume).uppercase() else stringResource(R.string.usb_hw_volume),
                        style = if (isMonolith) {
                            MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DotoDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            )
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = tokens.fgPrimary,
                    )
                    val sub = stringResource(R.string.usb_hw_volume_sub)
                    Text(
                        text = if (isMonolith || isStudio) sub.uppercase() else sub,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = tokens.fgSecondary,
                    )
                }
                Text(
                    text = "$rounded%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                    ),
                    color = tokens.accent,
                )
            }
            val volBtnShape = when (style) {
                AppThemeStyle.EXPRESSIVE -> CircleShape
                AppThemeStyle.HYPEROS -> miuixShape(10.dp)
                AppThemeStyle.STUDIO -> RoundedCornerShape(8.dp)
                AppThemeStyle.MONOLITH -> RoundedCornerShape(4.dp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val volDownCd = stringResource(R.string.cd_lower_hw_vol)
                val volUpCd = stringResource(R.string.cd_raise_hw_vol)
                Surface(
                    onClick = {
                        val (nextVol, nextSaved) = com.reiux.moonpair.usb.UsbNvramVault.toggleMute(rounded, preMuteVol)
                        preMuteVol = nextSaved
                        draftVol = nextVol.toFloat()
                        onChangeVolume(nextVol)
                    },
                    shape = volBtnShape,
                    color = if (isMuted) tokens.accentFill else tokens.track,
                    border = if (tokens.cardBorderWidth > 0.dp) BorderStroke(tokens.cardBorderWidth, tokens.border) else null,
                    modifier = Modifier.size(44.dp).clip(volBtnShape),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeMute,
                            contentDescription = stringResource(R.string.cd_toggle_mute),
                            tint = if (isMuted) tokens.accent else tokens.fgSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Surface(
                    onClick = {
                        val nextVol = com.reiux.moonpair.usb.UsbNvramVault.stepVolume(rounded, -1)
                        draftVol = nextVol.toFloat()
                        onChangeVolume(nextVol)
                    },
                    shape = volBtnShape,
                    color = tokens.track,
                    border = if (tokens.cardBorderWidth > 0.dp) BorderStroke(tokens.cardBorderWidth, tokens.border) else null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(volBtnShape)
                        .semantics { contentDescription = volDownCd },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "−",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.fgPrimary,
                        )
                    }
                }
                ThemedSlider(
                    value = draftVol,
                    onValueChange = { draftVol = kotlin.math.round(it) },
                    onValueChangeFinished = {
                        onChangeVolume(kotlin.math.round(draftVol).toInt().coerceIn(0, 100))
                    },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = {
                        val nextVol = com.reiux.moonpair.usb.UsbNvramVault.stepVolume(rounded, +1)
                        draftVol = nextVol.toFloat()
                        onChangeVolume(nextVol)
                    },
                    shape = volBtnShape,
                    color = tokens.track,
                    border = if (tokens.cardBorderWidth > 0.dp) BorderStroke(tokens.cardBorderWidth, tokens.border) else null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(volBtnShape)
                        .semantics { contentDescription = volUpCd },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accent,
                        )
                    }
                }
            }
        }
    }

    if (style == AppThemeStyle.HYPEROS) {
        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = tokens.cardRadius,
            insideMargin = PaddingValues(16.dp),
            colors = MiuixCardDefaults.defaultColors(color = tokens.card),
        ) {
            cardContent()
        }
    } else {
        ThemedCard(modifier = Modifier.fillMaxWidth()) {
            cardContent()
        }
    }
}

@SuppressLint("MissingPermission")
private fun scanPairedMoondrop(
    context: android.content.Context,
    forceReconnect: Boolean = false,
) {
    MoondropProtocolClient.refreshKnownDevices(context)
    if (BuildConfig.DEBUG &&
        (AppPreferences.settings.value.simulateNoDevices || MoondropStateStore.state.value.isSimulatedDevice)
    ) {
        return
    }
    val btManager = context.getSystemService(BluetoothManager::class.java) ?: return
    val adapter = btManager.adapter ?: return
    val bonded = try {
        adapter.bondedDevices
    } catch (e: SecurityException) {
        MoondropStateStore.log("Permission error: ${e.message}")
        return
    }

    val moondrops = bonded?.filter { MoondropProtocolClient.isMoondropDevice(it.name) }.orEmpty()
    val match = moondrops.firstOrNull { MoondropProtocolClient.isDeviceConnectedAtOs(it) }
        ?: moondrops.firstOrNull()
    if (match != null) {
        if (forceReconnect || MoondropProtocolClient.isDeviceConnectedAtOs(match)) {
            MoondropProtocolClient.inspectDevice(context, match, forceReconnect = forceReconnect, delayMs = 0L)
        } else {
            MoondropStateStore.log("${match.name} is paired but currently disconnected")
        }
    } else {
        MoondropStateStore.log("No paired Moondrop device found (${bonded?.size ?: 0} bonded devices checked)")
    }
}
