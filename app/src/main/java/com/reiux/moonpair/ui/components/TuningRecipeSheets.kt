package com.reiux.moonpair.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.CustomFrCurve
import com.reiux.moonpair.bluetooth.CustomFrParser
import com.reiux.moonpair.bluetooth.DspHardwareContract
import com.reiux.moonpair.bluetooth.MeasurementRig
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.RebaseEvaluation
import com.reiux.moonpair.bluetooth.RigCompatibilityGuard
import com.reiux.moonpair.bluetooth.TuningRecipeCodec
import com.reiux.moonpair.bluetooth.TuningRecipeV1
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.extra.WindowBottomSheet

/**
 * Pure-Compose scannable QR Code canvas with mandatory high-contrast white quiet zone
 * (guarantees reliable camera scanning across Light, Dark, AMOLED, Studio, and Monolith themes).
 */
@Composable
fun QrCodeCanvas(
    matrix: QrMatrix,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MoondropDesign.tokens.border),
        modifier = modifier,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(14.dp),
        ) {
            val cell = size.width / matrix.size.toFloat()
            drawRect(color = Color.White, topLeft = Offset.Zero, size = size)
            for (y in 0 until matrix.size) {
                for (x in 0 until matrix.size) {
                    if (matrix[x, y]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(x * cell, y * cell),
                            size = Size(cell + 0.5f, cell + 0.5f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Decodes a QR screenshot / image picked from the Android Gallery on a background thread
 * using MoonPair's pure-Kotlin grayscale QR decoder (zero CAMERA permission, zero external libraries).
 */
fun decodeQrUriFromGallery(context: Context, uri: Uri): String? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        val maxDim = maxOf(opts.outWidth, opts.outHeight)
        val sample = if (maxDim > 960) (maxDim / 640).coerceAtLeast(1) else 1
        val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decOpts) }
            ?: return null
        try {
            val w = bmp.width
            val h = bmp.height
            if (w < 21 || h < 21) return null
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            val luma = ByteArray(w * h) { i ->
                val c = pixels[i]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                ((r * 77 + g * 150 + b * 29) ushr 8).toByte()
            }
            CompactQrCodec.decodeFromGrayscale(luma, w, h)
        } finally {
            bmp.recycle()
        }
    } catch (_: Throwable) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareTuningRecipeSheet(
    show: Boolean,
    recipe: TuningRecipeV1?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    var cachedRecipe by remember { mutableStateOf<TuningRecipeV1?>(null) }
    if (recipe != null) cachedRecipe = recipe
    if (!isHyperOs && (!show || recipe == null)) return
    val activeRecipe = recipe ?: cachedRecipe ?: return

    var selectedRig by remember(activeRecipe) { mutableStateOf(activeRecipe.measurementRig) }
    val encodedUri = remember(activeRecipe, selectedRig) {
        TuningRecipeCodec.encode(activeRecipe.copy(measurementRig = selectedRig))
    }
    val qrMatrix = remember(encodedUri) { CompactQrCodec.encode(encodedUri) }
    val maxSheetHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = true)
    } else {
        (posture.screenHeightDp * 0.88f).dp
    }

    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!isHyperOs) {
                Text(
                    text = if (isMonolith) stringResource(R.string.recipe_share_title).uppercase() else stringResource(R.string.recipe_share_title),
                    style = if (isMonolith) {
                        MaterialTheme.typography.headlineSmall.copy(fontFamily = DotoDisplayFamily, fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    color = tokens.fgPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = "${activeRecipe.name} · ${activeRecipe.profile.bands.size}-Band PEQ",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
                modifier = Modifier.fillMaxWidth(),
            )

            val qrSize = if (posture.isTabletopPosture || posture.isCompactHeight) 168.dp else 212.dp
            if (qrMatrix != null) {
                QrCodeCanvas(
                    matrix = qrMatrix,
                    modifier = Modifier.size(qrSize),
                )
            }

            // Optional coupler/rig tag for honest cross-device rebase guarding
            Text(
                text = stringResource(R.string.custom_fr_rig_label),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.fgPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MeasurementRig.entries.forEach { rig ->
                    ThemedSelectableChip(
                        label = rig.displayLabel,
                        selected = selectedRig == rig,
                        onClick = { selectedRig = rig },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tokens.track,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = encodedUri,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = tokens.fgSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemedSecondaryButton(
                    text = stringResource(R.string.recipe_copy_uri),
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("MoonPair Recipe", encodedUri))
                        Toast.makeText(context, context.getString(R.string.recipe_copied_toast), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    height = 48.dp,
                )
                ThemedPrimaryButton(
                    text = stringResource(R.string.recipe_share_link),
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, activeRecipe.name)
                            putExtra(Intent.EXTRA_TEXT, "${activeRecipe.name}\n$encodedUri")
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(share, activeRecipe.name))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    height = 48.dp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    ThemedRecipeSheetFrame(
        show = show,
        title = stringResource(R.string.recipe_share_title),
        isHyperOs = isHyperOs,
        isExpressive = isExpressive,
        isMonolith = isMonolith,
        isStudio = isStudio,
        onDismiss = onDismiss,
        content = body,
    )
}

/**
 * Explicit Preview & Apply Recipe Sheet (supports deep-link tap, URI paste, and picking a QR screenshot from Gallery).
 * Security invariant: NEVER silently writes to hardware upon tapping a deep link or pasting a URI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportTuningRecipeSheet(
    show: Boolean,
    initialRecipe: TuningRecipeV1?,
    state: MoondropDeviceState,
    activeCustomFr: CustomFrCurve?,
    onPreviewProfile: (PeEqCodec.Profile) -> Unit,
    onSaveAndApply: (String, PeEqCodec.Profile) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    if (!isHyperOs && !show) return

    var uriInput by remember(show, initialRecipe) { mutableStateOf("") }
    var decodedRecipe by remember(show, initialRecipe) { mutableStateOf(initialRecipe) }
    var decodeError by remember(show, initialRecipe) { mutableStateOf<String?>(null) }

    val galleryQrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val appCtx = context.applicationContext
        scope.launch(Dispatchers.IO) {
            val rawQrText = decodeQrUriFromGallery(appCtx, uri)
            val parsed = rawQrText?.let { TuningRecipeCodec.decode(it) }
            withContext(Dispatchers.Main) {
                if (parsed != null) {
                    decodedRecipe = parsed
                    decodeError = null
                } else {
                    decodeError = appCtx.getString(R.string.recipe_qr_decode_failed)
                }
            }
        }
    }

    val maxSheetHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = true)
    } else {
        (posture.screenHeightDp * 0.88f).dp
    }

    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!isHyperOs) {
                Text(
                    text = if (isMonolith) stringResource(R.string.recipe_import_title).uppercase() else stringResource(R.string.recipe_import_title),
                    style = if (isMonolith) {
                        MaterialTheme.typography.headlineSmall.copy(fontFamily = DotoDisplayFamily, fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    color = tokens.fgPrimary,
                )
            }

            val recipe = decodedRecipe
            if (recipe == null) {
                Text(
                    text = stringResource(R.string.recipe_import_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.fgSecondary,
                )
                ThemedTextField(
                    value = uriInput,
                    onValueChange = {
                        uriInput = it
                        decodeError = null
                    },
                    label = stringResource(R.string.recipe_paste_label),
                    placeholder = "moonpair://r1/...",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                decodeError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.recipe_pick_qr_image),
                        onClick = { runCatching { galleryQrLauncher.launch(arrayOf("image/*")) } },
                        modifier = Modifier.weight(1f),
                        height = 48.dp,
                    )
                    ThemedPrimaryButton(
                        text = stringResource(R.string.recipe_decode_btn),
                        enabled = uriInput.trim().isNotEmpty(),
                        onClick = {
                            val parsed = TuningRecipeCodec.decode(uriInput)
                            if (parsed != null) {
                                decodedRecipe = parsed
                                decodeError = null
                            } else {
                                decodeError = context.getString(R.string.recipe_invalid_uri)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        height = 48.dp,
                    )
                }
            } else {
                // Explicit Preview & Apply confirmation view (never silent!)
                ThemedCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = recipe.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.fgPrimary,
                        )
                        val meta = buildList {
                            if (recipe.sourceDevice.isNotBlank()) add(recipe.sourceDevice)
                            add("${recipe.profile.bands.size}-Band PEQ")
                            if (recipe.measurementRig != MeasurementRig.UNKNOWN) add(recipe.measurementRig.displayLabel)
                        }.joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.fgSecondary,
                        )
                        ThemedHomeEqPreview(
                            profile = recipe.profile,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Rig-Guarded Rebase notice when user has a bound Custom FR
                if (activeCustomFr != null) {
                    val eval = RigCompatibilityGuard.evaluate(recipe.measurementRig, activeCustomFr.rig)
                    when (eval) {
                        is RebaseEvaluation.Allowed -> {
                            Text(
                                text = stringResource(R.string.recipe_rig_match_ok, eval.rig.displayLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accent,
                            )
                        }
                        is RebaseEvaluation.BlockedMismatch -> {
                            Text(
                                text = eval.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.recipe_preview_ram),
                        enabled = state.isConnected,
                        onClick = {
                            val contract = DspHardwareContract.fromDeviceState(state)
                            val compiled = com.reiux.moonpair.bluetooth.StudioDspEngine.compileProfileToContract(
                                recipe.profile,
                                contract,
                            )
                            onPreviewProfile(compiled)
                            Toast.makeText(context, context.getString(R.string.recipe_previewing_toast, recipe.name), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        height = 48.dp,
                    )
                    ThemedPrimaryButton(
                        text = stringResource(R.string.recipe_save_apply),
                        onClick = {
                            val contract = DspHardwareContract.fromDeviceState(state)
                            val compiled = com.reiux.moonpair.bluetooth.StudioDspEngine.compileProfileToContract(
                                recipe.profile,
                                contract,
                            )
                            onSaveAndApply(recipe.name, compiled)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        height = 48.dp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    ThemedRecipeSheetFrame(
        show = show,
        title = stringResource(R.string.recipe_import_title),
        isHyperOs = isHyperOs,
        isExpressive = isExpressive,
        isMonolith = isMonolith,
        isStudio = isStudio,
        onDismiss = onDismiss,
        content = body,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportCustomFrSheet(
    show: Boolean,
    targetLabel: String,
    existingCurve: CustomFrCurve?,
    onSaveCurve: (CustomFrCurve) -> Unit,
    onRemoveCurve: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    if (!isHyperOs && !show) return

    var selectedRig by remember(show, existingCurve) { mutableStateOf(existingCurve?.rig ?: MeasurementRig.IEC_711) }
    var statusMsg by remember(show) { mutableStateOf<String?>(null) }

    val frPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val appCtx = context.applicationContext
        val rig = selectedRig
        scope.launch(Dispatchers.IO) {
            val text = try {
                appCtx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val buf = CharArray(CustomFrParser.MAX_FILE_CHARS)
                    val n = reader.read(buf)
                    if (n > 0) String(buf, 0, n) else null
                }
            } catch (_: Throwable) {
                null
            }
            val parsed = text?.let { CustomFrParser.parse(it, targetLabel, rig) }
            withContext(Dispatchers.Main) {
                if (parsed != null) {
                    onSaveCurve(parsed)
                    Toast.makeText(
                        appCtx,
                        appCtx.getString(R.string.custom_fr_imported_toast, parsed.points.size, rig.displayLabel),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onDismiss()
                } else {
                    statusMsg = appCtx.getString(R.string.custom_fr_parse_failed)
                }
            }
        }
    }

    val maxSheetHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = true)
    } else {
        (posture.screenHeightDp * 0.88f).dp
    }

    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!isHyperOs) {
                Text(
                    text = if (isMonolith) stringResource(R.string.custom_fr_title).uppercase() else stringResource(R.string.custom_fr_title),
                    style = if (isMonolith) {
                        MaterialTheme.typography.headlineSmall.copy(fontFamily = DotoDisplayFamily, fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    color = tokens.fgPrimary,
                )
            }
            Text(
                text = stringResource(R.string.custom_fr_sub, targetLabel),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.fgSecondary,
            )
            Text(
                text = stringResource(R.string.custom_fr_rig_label),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.fgPrimary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MeasurementRig.entries.forEach { rig ->
                    ThemedSelectableChip(
                        label = rig.displayLabel,
                        selected = selectedRig == rig,
                        onClick = { selectedRig = rig },
                    )
                }
            }
            statusMsg?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (existingCurve != null) {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.custom_fr_clear),
                        onClick = {
                            onRemoveCurve()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        height = 48.dp,
                    )
                }
                ThemedPrimaryButton(
                    text = stringResource(R.string.custom_fr_pick_file),
                    onClick = { runCatching { frPickerLauncher.launch(arrayOf("text/plain", "text/csv", "text/*", "*/*")) } },
                    modifier = Modifier.weight(1f),
                    height = 48.dp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    ThemedRecipeSheetFrame(
        show = show,
        title = stringResource(R.string.custom_fr_title),
        isHyperOs = isHyperOs,
        isExpressive = isExpressive,
        isMonolith = isMonolith,
        isStudio = isStudio,
        onDismiss = onDismiss,
        content = body,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemedRecipeSheetFrame(
    show: Boolean,
    title: String,
    isHyperOs: Boolean,
    isExpressive: Boolean,
    isMonolith: Boolean,
    isStudio: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    if (isHyperOs) {
        WindowBottomSheet(
            show = show,
            title = title,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            onDismissRequest = onDismiss,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = posture.adaptiveSheetMaxWidth(600.dp))
                    .imePadding(),
            ) {
                content()
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = adaptiveModalSheetModifier(),
            sheetState = sheetState,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            contentWindowInsets = { adaptiveSheetWindowInsets(600) },
            dragHandle = null,
            shape = when {
                isMonolith -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                isStudio -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                else -> MaterialTheme.shapes.extraLarge
            },
            containerColor = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerLow else tokens.canvas,
            contentColor = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            ) {
                ThemedSheetDragHandle()
                content()
            }
        }
    }
}
