package com.reiux.moonpair.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.BlindPhoropterEngine
import com.reiux.moonpair.bluetooth.DspHardwareContract
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.components.ExpressiveFilledShape
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedTextField
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalReducedMotion
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import com.reiux.moonpair.ui.theme.MoondropDesign
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults as MiuixProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AudioPreferenceTestSheet(
    bandCount: Int,
    contract: DspHardwareContract = DspHardwareContract.defaultBt(bandCount = bandCount.coerceAtLeast(5)),
    onPreviewProfile: (PeEqCodec.Profile) -> Unit,
    onSaveFinalProfile: (String, PeEqCodec.Profile) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val haptics = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val posture = LocalWindowPosture.current
    val isWide = posture.isTwoPaneContent
    val isCompactH = posture.isCompactHeight
    val deskContentHeight = adaptiveSheetContentMaxHeight(
        isHyperOs = style == AppThemeStyle.HYPEROS,
        isExpressive = style == AppThemeStyle.EXPRESSIVE,
        hasDragHandle = !(isWide || isCompactH),
    )
    val useCompactSheet = isCompactH || (posture.isTabletopPosture && deskContentHeight < 300.dp)
    val useGridOptions = useCompactSheet || posture.isTabletopPosture || isWide

    // Adaptive 6-round loudness-matched binary A/B phoropter:
    // step 1 = intro, steps 2..7 = 6 blind A/B rounds, step 8 = summary & custom name save
    val totalSteps = BlindPhoropterEngine.TOTAL_ROUNDS + 2
    var step by remember { mutableIntStateOf(1) }
    var session by remember { mutableStateOf(BlindPhoropterEngine.newSession(contract)) }
    var activeAuditionOption by remember { mutableIntStateOf(0) } // 0 = Option 1, 1 = Option 2
    val defaultPresetName = stringResource(R.string.eq_pref_default_name)
    var customPresetName by remember { mutableStateOf(defaultPresetName) }

    val sheetHeader: @Composable () -> Unit = {
        if (style != AppThemeStyle.HYPEROS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (style == AppThemeStyle.MONOLITH) {
                        stringResource(R.string.eq_pref_test_title).uppercase()
                    } else {
                        stringResource(R.string.eq_pref_test_title)
                    },
                    style = when (style) {
                        AppThemeStyle.MONOLITH -> MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DotoDisplayFamily,
                            letterSpacing = 0.4.sp,
                        )
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.headlineSmallEmphasized
                        else -> MaterialTheme.typography.titleLarge
                    },
                    color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                )
                if (style == AppThemeStyle.EXPRESSIVE) {
                    IconButton(
                        onClick = onDismiss,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val isMonolith = style == AppThemeStyle.MONOLITH
                    val closeShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                    Surface(
                        onClick = onDismiss,
                        shape = closeShape,
                        color = tokens.track,
                        border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                        modifier = Modifier.size(36.dp).clip(closeShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = tokens.fgSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    val stepSpacing = when {
        useCompactSheet -> 8.dp
        posture.isTabletopPosture -> 14.dp
        else -> 18.dp
    }

    val step1Body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(stepSpacing),
        ) {
            Text(
                text = stringResource(R.string.pref_phoropter_intro),
                style = if (style == AppThemeStyle.MONOLITH) {
                    MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                textAlign = TextAlign.Center,
            )

            PreferenceTestHeroEmblem(
                icon = Icons.Rounded.GraphicEq,
                contentDescription = null,
                size = when {
                    useCompactSheet -> 68.dp
                    posture.isTabletopPosture -> 112.dp
                    else -> 132.dp
                },
                iconSize = when {
                    useCompactSheet -> 30.dp
                    posture.isTabletopPosture -> 48.dp
                    else -> 58.dp
                },
            )
        }
    }

    val step1Actions: @Composable () -> Unit = {
        val startFirstRound = {
            val fresh = BlindPhoropterEngine.newSession(contract)
            session = fresh
            activeAuditionOption = 0
            step = 2
            onPreviewProfile(fresh.activeRoundPair().option1Profile)
        }
        if (style == AppThemeStyle.EXPRESSIVE) {
            Button(
                onClick = startFirstRound,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .heightIn(min = if (useCompactSheet) 46.dp else 52.dp),
            ) {
                Text(
                    text = stringResource(R.string.pref_test_next_step),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        } else {
            ThemedPrimaryButton(
                text = stringResource(R.string.pref_test_next_step),
                onClick = startFirstRound,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
            )
        }
    }

    val stepCompareBody: @Composable (Int) -> Unit = { _ ->
        val pair = remember(session) { session.activeRoundPair() }
        val axisLabel = when (pair.axisKey) {
            "sub_bass" -> stringResource(R.string.pref_phoropter_axis_sub_bass)
            "warmth" -> stringResource(R.string.pref_phoropter_axis_warmth)
            "vocals" -> stringResource(R.string.pref_phoropter_axis_vocals)
            else -> stringResource(R.string.pref_phoropter_axis_treble)
        }
        val optLabels = listOf(
            stringResource(R.string.pref_phoropter_opt_1),
            stringResource(R.string.pref_phoropter_opt_2),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (useCompactSheet) 8.dp else 12.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.pref_phoropter_round_sub,
                    pair.roundIndex + 1,
                    BlindPhoropterEngine.TOTAL_ROUNDS,
                    axisLabel,
                ),
                style = if (style == AppThemeStyle.MONOLITH) {
                    MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                },
                color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.primary else tokens.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.pref_phoropter_pick_hint),
                style = if (style == AppThemeStyle.MONOLITH) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (useCompactSheet) 8.dp else 12.dp),
            ) {
                optLabels.forEachIndexed { idx, label ->
                    PreferenceOptionCard(
                        idx = idx,
                        label = label,
                        isSelected = activeAuditionOption == idx,
                        isWide = true,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeAuditionOption = idx
                            onPreviewProfile(if (idx == 0) pair.option1Profile else pair.option2Profile)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    val stepCompareActions: @Composable () -> Unit = {
        val onPrev = {
            if (session.currentRound == 0) {
                step = 1
            } else {
                val prev = session.stepBack()
                session = prev
                activeAuditionOption = 0
                step = prev.currentRound + 2
                onPreviewProfile(prev.activeRoundPair().option1Profile)
            }
        }
        val onNext = {
            val nextSession = session.pickOption(activeAuditionOption)
            session = nextSession
            activeAuditionOption = 0
            if (nextSession.isComplete) {
                step = totalSteps
                onPreviewProfile(nextSession.buildFinalProfile())
            } else {
                step = nextSession.currentRound + 2
                onPreviewProfile(nextSession.activeRoundPair().option1Profile)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (style == AppThemeStyle.EXPRESSIVE) {
                FilledTonalButton(
                    onClick = onPrev,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.pref_test_prev_step))
                }
                Button(
                    onClick = onNext,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.pref_test_next_step),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            } else {
                ThemedSecondaryButton(
                    text = stringResource(R.string.pref_test_prev_step),
                    onClick = onPrev,
                    modifier = Modifier.weight(1f),
                )
                ThemedPrimaryButton(
                    text = stringResource(R.string.pref_test_next_step),
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    val step5Body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(stepSpacing),
        ) {
            val v = session.vector
            val summaryText = listOf(
                when {
                    v.subBassDb >= 2.5f -> stringResource(R.string.pref_summary_bass_full)
                    v.subBassDb <= -1.0f -> stringResource(R.string.pref_summary_bass_lean)
                    else -> stringResource(R.string.pref_summary_bass_balanced)
                },
                when {
                    v.vocalDb >= 1.0f -> stringResource(R.string.pref_summary_mids_forward)
                    v.vocalDb <= -0.8f -> stringResource(R.string.pref_summary_mids_relaxed)
                    else -> stringResource(R.string.pref_summary_mids_neutral)
                },
                when {
                    v.trebleDb >= 1.5f -> stringResource(R.string.pref_summary_treble_airy)
                    v.trebleDb <= -1.0f -> stringResource(R.string.pref_summary_treble_smooth)
                    else -> stringResource(R.string.pref_summary_treble_balanced)
                },
            ).joinToString(" · ")
            Text(
                text = summaryText,
                style = if (style == AppThemeStyle.MONOLITH) {
                    MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                },
                color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.primary else tokens.accent,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.pref_test_done_body),
                style = if (style == AppThemeStyle.MONOLITH) {
                    MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                textAlign = TextAlign.Center,
            )

            ThemedTextField(
                value = customPresetName,
                onValueChange = { customPresetName = it.take(48) },
                label = stringResource(R.string.pref_phoropter_name_label),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
            )
        }
    }

    val step5Actions: @Composable () -> Unit = {
        val finalProfile = session.buildFinalProfile()
        val onRetry = {
            session = BlindPhoropterEngine.newSession(contract)
            activeAuditionOption = 0
            step = 1
        }
        val onSave = {
            onSaveFinalProfile(customPresetName, finalProfile)
            onDismiss()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (style == AppThemeStyle.EXPRESSIVE) {
                FilledTonalButton(
                    onClick = onRetry,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_retry))
                }
                Button(
                    onClick = onSave,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            } else {
                ThemedSecondaryButton(
                    text = stringResource(R.string.action_retry),
                    onClick = onRetry,
                    modifier = Modifier.weight(1f),
                )
                ThemedPrimaryButton(
                    text = stringResource(R.string.action_save),
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    val stepTransitionSpec: AnimatedContentTransitionScope<Int>.() -> ContentTransform = {
        val forward = targetState >= initialState
        (slideInHorizontally(motionScheme.defaultSpatialSpec()) { if (forward) it / 4 else -it / 4 } +
            scaleIn(animationSpec = motionScheme.defaultSpatialSpec(), initialScale = 0.95f) +
            fadeIn(motionScheme.fastEffectsSpec())) togetherWith
            (slideOutHorizontally(motionScheme.fastSpatialSpec()) { if (forward) -it / 5 else it / 5 } +
                fadeOut(motionScheme.fastEffectsSpec()))
    }

    val sheetContent: @Composable () -> Unit = {
        if (posture.isTabletopPosture) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(deskContentHeight),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = posture.adaptiveSheetMaxWidth(600.dp))
                        .padding(horizontal = if (style == AppThemeStyle.HYPEROS) 0.dp else if (posture.isCompactWidth) 14.dp else 20.dp)
                        .padding(
                            top = if (isCompactH && style != AppThemeStyle.HYPEROS) 10.dp else 0.dp,
                            bottom = if (useCompactSheet) 12.dp else 16.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (useCompactSheet) 8.dp else 14.dp),
                ) {
                    sheetHeader()
                    StepProgressBar(currentStep = step, totalSteps = totalSteps)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = stepTransitionSpec,
                            label = "prefTestStepDesk",
                        ) { activeStep ->
                            when (activeStep) {
                                1 -> step1Body()
                                in 2 until totalSteps -> stepCompareBody(activeStep)
                                else -> step5Body()
                            }
                        }
                    }
                    when (step) {
                        1 -> step1Actions()
                        in 2 until totalSteps -> stepCompareActions()
                        else -> step5Actions()
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = deskContentHeight)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = posture.adaptiveSheetMaxWidth(600.dp))
                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (style == AppThemeStyle.HYPEROS) 0.dp else if (posture.isCompactWidth) 14.dp else 20.dp)
                        .padding(
                            top = if ((isWide || useCompactSheet) && style != AppThemeStyle.HYPEROS) 10.dp else 0.dp,
                            bottom = if (isWide || useCompactSheet) 16.dp else 28.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (useCompactSheet) 8.dp else if (isWide) 10.dp else 18.dp),
                ) {
                    sheetHeader()
                    StepProgressBar(currentStep = step, totalSteps = totalSteps)
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = stepTransitionSpec,
                        label = "prefTestStep",
                    ) { activeStep ->
                        when (activeStep) {
                            1 -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(stepSpacing),
                                ) {
                                    step1Body()
                                    step1Actions()
                                }
                            }
                            in 2 until totalSteps -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(if (useCompactSheet) 8.dp else 12.dp),
                                ) {
                                    stepCompareBody(activeStep)
                                    if (!useCompactSheet) {
                                        Spacer(Modifier.height(4.dp))
                                    }
                                    stepCompareActions()
                                }
                            }
                            else -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(stepSpacing),
                                ) {
                                    step5Body()
                                    step5Actions()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (style == AppThemeStyle.HYPEROS) {
        WindowBottomSheet(
            show = true,
            title = stringResource(R.string.eq_pref_test_title),
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            endAction = {
                MiuixIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = tokens.fgSecondary,
                    )
                }
            },
            onDismissRequest = onDismiss,
        ) {
            sheetContent()
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetShape = when (style) {
            AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.extraLarge
            AppThemeStyle.HYPEROS -> miuixShape(24.dp)
            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(
                topStart = tokens.cardRadius,
                topEnd = tokens.cardRadius,
            )
        }
        val sheetContainer = when (style) {
            AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerHigh
            AppThemeStyle.HYPEROS, AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.cardElevated
        }

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = adaptiveModalSheetModifier(),
            sheetState = sheetState,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            shape = sheetShape,
            containerColor = sheetContainer,
            contentWindowInsets = { adaptiveSheetWindowInsets(600) },
            dragHandle = null,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (!(isWide || isCompactH)) {
                    com.reiux.moonpair.ui.components.ThemedSheetDragHandle()
                }
                sheetContent()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreferenceTestHeroEmblem(
    icon: ImageVector,
    contentDescription: String?,
    size: Dp,
    iconSize: Dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val reducedMotion = LocalReducedMotion.current
            val heroSpin = if (!reducedMotion) {
                val spin by rememberInfiniteTransition(label = "prefHeroSpin").animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 12000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "prefHeroSpinAngle",
                )
                spin
            } else {
                0f
            }
            Box(
                modifier = Modifier.size(size),
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveFilledShape(
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    rotationDegrees = heroSpin,
                    modifier = Modifier.fillMaxSize(),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(iconSize),
                )
            }
        }

        AppThemeStyle.HYPEROS -> {
            Box(
                modifier = Modifier.size(size),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(miuixShape(32.dp))
                        .background(tokens.accentFill),
                )
                Box(
                    modifier = Modifier
                        .size(size * 0.78f)
                        .clip(miuixShape(26.dp))
                        .background(tokens.accent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)),
                )
                Box(
                    modifier = Modifier
                        .size(size * 0.56f)
                        .clip(miuixShape(20.dp))
                        .background(Brush.linearGradient(listOf(tokens.bannerPrimaryStart, tokens.bannerPrimaryEnd))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(iconSize * 0.74f),
                    )
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            val reducedMotion = LocalReducedMotion.current
            val pulse = if (reducedMotion) {
                0.35f
            } else {
                val animated by rememberInfiniteTransition(label = "studioSonar").animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2800, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "studioSonarPhase",
                )
                animated
            }
            val accent = tokens.accent
            val eqStart = tokens.eqCurveStart
            val eqEnd = tokens.eqCurveEnd
            Box(
                modifier = Modifier.size(size),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val maxR = this.size.minDimension / 2f
                    val coreR = maxR * 0.56f
                    // 3 staggered pulsing sonar rings
                    for (ringIdx in 0 until 3) {
                        val phase = (pulse + ringIdx / 3f) % 1f
                        val radius = coreR + (maxR - coreR) * phase
                        val alpha = (1f - phase) * 0.45f
                        drawCircle(
                            color = accent.copy(alpha = alpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                    }
                    // Subtle static outer acoustic guide ring
                    drawCircle(
                        color = accent.copy(alpha = 0.16f),
                        radius = maxR * 0.88f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(size * 0.58f)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(eqStart, eqEnd))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = tokens.accentOn,
                        modifier = Modifier.size(iconSize * 0.72f),
                    )
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            val reducedMotion = LocalReducedMotion.current
            val spin = if (reducedMotion) {
                0f
            } else {
                val animated by rememberInfiniteTransition(label = "monolithRings").animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 24000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "monolithRingsAngle",
                )
                animated
            }
            val ringBorder = tokens.border
            val ringMuted = tokens.fgMuted
            val crimson = tokens.accent
            Box(
                modifier = Modifier.size(size),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val maxR = this.size.minDimension / 2f
                    val outerDash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()))
                    val innerDash = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 4.5.dp.toPx()))

                    rotate(degrees = spin, pivot = center) {
                        drawCircle(
                            color = ringMuted.copy(alpha = 0.65f),
                            radius = maxR - 2.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.2.dp.toPx(), pathEffect = outerDash),
                        )
                        drawCircle(
                            color = ringBorder,
                            radius = maxR * 0.76f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx(), pathEffect = innerDash),
                        )
                        // 4 crisp cardinal reference ticks
                        val tickOuter = maxR - 1.dp.toPx()
                        val tickInner = maxR * 0.85f
                        drawLine(crimson.copy(alpha = 0.8f), Offset(center.x, center.y - tickOuter), Offset(center.x, center.y - tickInner), strokeWidth = 1.5.dp.toPx())
                        drawLine(crimson.copy(alpha = 0.8f), Offset(center.x, center.y + tickInner), Offset(center.x, center.y + tickOuter), strokeWidth = 1.5.dp.toPx())
                        drawLine(ringMuted, Offset(center.x - tickOuter, center.y), Offset(center.x - tickInner, center.y), strokeWidth = 1.2.dp.toPx())
                        drawLine(ringMuted, Offset(center.x + tickInner, center.y), Offset(center.x + tickOuter, center.y), strokeWidth = 1.2.dp.toPx())
                    }
                }
                Box(
                    modifier = Modifier
                        .size(size * 0.56f)
                        .clip(CircleShape)
                        .background(crimson),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(iconSize * 0.7f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreferenceOptionCard(
    idx: Int,
    label: String,
    isSelected: Boolean,
    isWide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val motionScheme = MaterialTheme.motionScheme

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val reducedMotion = LocalReducedMotion.current
            val selectedContainer = when (idx % 3) {
                0 -> MaterialTheme.colorScheme.primaryContainer
                1 -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.tertiaryContainer
            }
            val selectedContent = when (idx % 3) {
                0 -> MaterialTheme.colorScheme.onPrimaryContainer
                1 -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onTertiaryContainer
            }
            val selectedBadgeBg = when (idx % 3) {
                0 -> MaterialTheme.colorScheme.primary
                1 -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.tertiary
            }
            val selectedBadgeFg = when (idx % 3) {
                0 -> MaterialTheme.colorScheme.onPrimary
                1 -> MaterialTheme.colorScheme.onSecondary
                else -> MaterialTheme.colorScheme.onTertiary
            }
            val cardBg by animateColorAsState(
                targetValue = if (isSelected) selectedContainer else MaterialTheme.colorScheme.surfaceContainer,
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "eqOptBg_$idx",
            )
            val cardFg by animateColorAsState(
                targetValue = if (isSelected) selectedContent else MaterialTheme.colorScheme.onSurface,
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "eqOptFg_$idx",
            )
            val badgeColor by animateColorAsState(
                targetValue = if (isSelected) selectedBadgeBg else selectedContainer,
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "eqOptBadgeBg_$idx",
            )
            val badgeFg by animateColorAsState(
                targetValue = if (isSelected) selectedBadgeFg else selectedContent,
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "eqOptBadgeFg_$idx",
            )
            val badgeScale by animateFloatAsState(
                targetValue = if (isSelected) 1.12f else 1.0f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "eqOptScale_$idx",
            )
            val selectedSpin = if (isSelected && !reducedMotion) {
                val spin by rememberInfiniteTransition(label = "eqSpin_$idx").animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 7000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "eqSpinAngle_$idx",
                )
                spin
            } else {
                0f
            }
            val optShape = MaterialTheme.shapes.large
            Surface(
                shape = optShape,
                color = cardBg,
                modifier = modifier.clip(optShape).clickable(onClick = onClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = if (isWide) 10.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isWide) 36.dp else 40.dp)
                            .scale(badgeScale),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpressiveFilledShape(
                            shape = MaterialShapes.Cookie4Sided.toShape(),
                            color = badgeColor,
                            rotationDegrees = selectedSpin,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = if (isSelected) {
                            MaterialTheme.typography.titleMediumEmphasized
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = cardFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.action_selected),
                            tint = cardFg,
                        )
                    }
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            val badgeScale by animateFloatAsState(
                targetValue = if (isSelected) 1.06f else 1.0f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "hyperOsOptScale_$idx",
            )
            MiuixCard(
                modifier = modifier.then(
                    if (isSelected) Modifier.border(1.5.dp, tokens.accent, miuixShape(16.dp))
                    else Modifier,
                ),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = if (isWide) 10.dp else 12.dp),
                colors = MiuixCardDefaults.defaultColors(
                    color = if (isSelected) tokens.accentFill else tokens.card,
                ),
                pressFeedbackType = PressFeedbackType.Tilt,
                showIndication = true,
                onClick = onClick,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isWide) 36.dp else 40.dp)
                            .scale(badgeScale)
                            .clip(miuixShape(12.dp))
                            .background(if (isSelected) tokens.accent else tokens.track),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else tokens.fgSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(miuixShape(8.dp))
                                .background(tokens.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.action_selected),
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        AppThemeStyle.STUDIO -> {
            val badgeScale by animateFloatAsState(
                targetValue = if (isSelected) 1.06f else 1.0f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "studioOptScale_$idx",
            )
            val studioOptShape = RoundedCornerShape(tokens.cardRadius)
            Surface(
                shape = studioOptShape,
                color = if (isSelected) tokens.accentFill else tokens.card,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.5.dp,
                    color = if (isSelected) tokens.accent else tokens.border,
                ),
                modifier = modifier.clip(studioOptShape).clickable(onClick = onClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = if (isWide) 10.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val badgeShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .size(if (isWide) 36.dp else 40.dp)
                            .scale(badgeScale)
                            .clip(badgeShape)
                            .then(
                                if (isSelected) {
                                    Modifier.background(
                                        Brush.linearGradient(listOf(tokens.eqCurveStart, tokens.eqCurveEnd)),
                                    )
                                } else {
                                    Modifier
                                        .background(tokens.track)
                                        .border(0.75.dp, tokens.border, badgeShape)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (isSelected) tokens.accentOn else tokens.fgSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.action_selected),
                            tint = tokens.accent,
                        )
                    }
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            val monoOptShape = RoundedCornerShape(tokens.innerRadius)
            Surface(
                shape = monoOptShape,
                color = if (isSelected) tokens.cardElevated else tokens.card,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) tokens.accent else tokens.border,
                ),
                modifier = modifier.clip(monoOptShape).clickable(onClick = onClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = if (isWide) 10.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isWide) 34.dp else 38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) tokens.accent else tokens.track)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) tokens.accent else tokens.border,
                                shape = RoundedCornerShape(8.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else tokens.fgPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.action_selected),
                            tint = tokens.accent,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepProgressBar(
    currentStep: Int,
    totalSteps: Int,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val motion = MaterialTheme.motionScheme
    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val reducedMotion = LocalReducedMotion.current
            val targetProgress = (currentStep.toFloat() / totalSteps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = motion.defaultSpatialSpec(),
                label = "prefStepWavyProgress",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "$currentStep / $totalSteps",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                )
                LinearWavyProgressIndicator(
                    progress = { animatedProgress },
                    amplitude = if (reducedMotion) {
                        { 0f }
                    } else {
                        WavyProgressIndicatorDefaults.indicatorAmplitude
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp),
                )
            }
        }

        AppThemeStyle.HYPEROS -> {
            val targetProgress = (currentStep.toFloat() / totalSteps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = motion.defaultSpatialSpec(),
                label = "hyperOsStepProgress",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.pref_step_short, currentStep, totalSteps),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.accent,
                )
                MiuixLinearProgressIndicator(
                    progress = animatedProgress,
                    colors = MiuixProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = tokens.accent,
                        backgroundColor = tokens.track,
                    ),
                    height = 6.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        AppThemeStyle.STUDIO -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.pref_stage_mono, currentStep, totalSteps),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = tokens.accent,
                    )
                    Text(
                        text = "${((currentStep * 100) / totalSteps.coerceAtLeast(1))}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                        color = tokens.fgSecondary,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    for (i in 1..totalSteps) {
                        val reached = i <= currentStep
                        val isCurrent = i == currentStep
                        val stageShape = RoundedCornerShape(3.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(stageShape)
                                .then(
                                    if (reached) {
                                        Modifier.background(
                                            Brush.horizontalGradient(listOf(tokens.eqCurveStart, tokens.eqCurveEnd)),
                                        )
                                    } else {
                                        Modifier
                                            .background(tokens.track)
                                            .border(0.5.dp, tokens.border, stageShape)
                                    },
                                )
                                .then(
                                    if (isCurrent) {
                                        Modifier.border(0.75.dp, tokens.accentBright.copy(alpha = 0.7f), stageShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 1..totalSteps) {
                    val reached = i <= currentStep
                    val isCurrent = i == currentStep
                    val cellShape = RoundedCornerShape(3.dp)
                    val cellBg by animateColorAsState(
                        targetValue = when {
                            isCurrent -> tokens.accent
                            reached -> tokens.fgPrimary
                            else -> tokens.track
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "monoCellBg_$i",
                    )
                    val cellBorderColor = when {
                        isCurrent -> tokens.accent
                        reached -> tokens.fgPrimary
                        else -> tokens.border
                    }
                    val cellTextColor = when {
                        isCurrent -> Color.White
                        reached -> tokens.canvas
                        else -> tokens.fgMuted
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(cellShape)
                            .background(cellBg)
                            .border(1.dp, cellBorderColor, cellShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "0$i",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = cellTextColor,
                        )
                    }
                }
            }
        }
    }
}
