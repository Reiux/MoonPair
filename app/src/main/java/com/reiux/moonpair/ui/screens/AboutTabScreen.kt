package com.reiux.moonpair.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollFactory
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.R
import com.reiux.moonpair.network.AppUpdateCheckResult
import com.reiux.moonpair.network.AppUpdateChecker
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.components.MarkdownChangelogText
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSectionHeader
import com.reiux.moonpair.ui.components.ThemedSpinner
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private object GitHubAvatarCache {
    private const val MAX_AVATAR_BYTES = 1024 * 1024
    private const val MAX_AVATAR_DIM = 256
    private const val MAX_AVATAR_SOURCE_DIM = 4096
    private const val MAX_REDIRECT_HOPS = 3
    private val ALLOWED_AVATAR_HOSTS = setOf(
        "avatars.githubusercontent.com",
        "github.com",
        "objects.githubusercontent.com",
    )
    private val SANITIZE_REGEX = Regex("[^A-Za-z0-9_-]")
    private val memory = ConcurrentHashMap<String, Bitmap>()
    private val keyLocks = ConcurrentHashMap<String, Any>()

    private fun sanitize(raw: String): String =
        raw.replace(SANITIZE_REGEX, "")

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (width > maxDim || height > maxDim) {
            while ((width / inSampleSize) > maxDim || (height / inSampleSize) > maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun decodeSampledAvatar(file: File, maxDim: Int = MAX_AVATAR_DIM): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
            bounds.outWidth > MAX_AVATAR_SOURCE_DIM || bounds.outHeight > MAX_AVATAR_SOURCE_DIM
        ) {
            return null
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun decodeSampledAvatar(bytes: ByteArray, maxDim: Int = MAX_AVATAR_DIM): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
            bounds.outWidth > MAX_AVATAR_SOURCE_DIM || bounds.outHeight > MAX_AVATAR_SOURCE_DIM
        ) {
            return null
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun getCached(context: Context, username: String): Bitmap? {
        val sanitized = sanitize(username)
        if (sanitized.isEmpty()) return null
        val key = sanitized.lowercase()
        memory[key]?.let { return it }
        val file = avatarFile(context, key)
        if (file.exists() && file.length() > 100L) {
            val bmp = try {
                decodeSampledAvatar(file)
            } catch (_: Throwable) {
                null
            }
            if (bmp != null) {
                memory[key] = bmp
                return bmp
            }
        }
        return null
    }

    private fun fetchAvatarBytes(initialUrl: String): ByteArray? {
        var currentUrl = URL(initialUrl)
        var hops = 0
        while (hops <= MAX_REDIRECT_HOPS) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                currentUrl.host.lowercase(Locale.US) !in ALLOWED_AVATAR_HOSTS
            ) {
                return null
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "MoonPair-Android/1.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    if (hops >= MAX_REDIRECT_HOPS) return null
                    val loc = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
                    val nextUrl = URL(currentUrl, loc)
                    if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                        nextUrl.host.lowercase(Locale.US) !in ALLOWED_AVATAR_HOSTS
                    ) {
                        return null
                    }
                    currentUrl = nextUrl
                    hops++
                    continue
                }
                if (code !in 200..299) return null
                return conn.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_AVATAR_BYTES) return null
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    suspend fun load(context: Context, username: String): Bitmap? = withContext(Dispatchers.IO) {
        val sanitizedUsername = sanitize(username)
        if (sanitizedUsername.isEmpty()) return@withContext null
        val key = sanitizedUsername.lowercase()
        getCached(context, sanitizedUsername)?.let { return@withContext it }
        val lock = keyLocks.computeIfAbsent(key) { Any() }
        synchronized(lock) {
            getCached(context, sanitizedUsername)?.let { return@synchronized it }
            try {
                val bytes = fetchAvatarBytes("https://avatars.githubusercontent.com/$sanitizedUsername?s=160")
                    ?: return@synchronized null
                val bmp = decodeSampledAvatar(bytes) ?: return@synchronized null
                try {
                    val target = avatarFile(context, key)
                    val dir = target.parentFile
                    val tmp = File.createTempFile("${target.name}.", ".tmp", dir)
                    try {
                        tmp.writeBytes(bytes)
                        if (!tmp.renameTo(target)) {
                            target.delete()
                            if (!tmp.renameTo(target)) {
                                tmp.delete()
                            }
                        }
                    } catch (_: Throwable) {
                        tmp.delete()
                    }
                } catch (_: Throwable) {
                }
                memory[key] = bmp
                bmp
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun avatarFile(context: Context, key: String): File {
        val safeKey = sanitize(key).ifEmpty { "unknown" }
        val dir = File(context.applicationContext.filesDir, "device_art").apply { mkdirs() }
        return File(dir, "avatar_$safeKey.jpg")
    }
}

@Composable
private fun rememberGitHubAvatar(username: String?): Bitmap? {
    if (username.isNullOrBlank()) return null
    val context = LocalContext.current
    var bmp by remember(username) { mutableStateOf(GitHubAvatarCache.getCached(context, username)) }
    LaunchedEffect(username) {
        if (bmp == null) {
            bmp = GitHubAvatarCache.load(context, username)
        }
    }
    return bmp
}

private data class AboutLinkSpec(
    val icon: ImageVector,
    val avatarUsername: String?,
    val title: String,
    val handle: String?,
    val subtitle: String,
    val url: String,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutTabScreen(
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val appSettings by AppPreferences.settings.collectAsState()
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    val isWideLayout = posture.isTwoPaneContent
    val scope = rememberCoroutineScope()
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<AppUpdateCheckResult.UpdateAvailable?>(null) }

    val defaultUpdateSub = stringResource(R.string.about_check_updates_sub)
    val checkingUpdateSub = stringResource(R.string.about_check_updates_checking)
    val noReleaseSub = stringResource(R.string.about_check_updates_none)
    val context = LocalContext.current

    val previewDemoUpdate: () -> Unit = {
        if (BuildConfig.DEBUG) {
            val currentClean = BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V")
            val demo = AppUpdateCheckResult.UpdateAvailable(
                currentVersion = currentClean,
                latestVersion = "1.1.0",
                releaseUrl = AppUpdateChecker.RELEASES_FALLBACK_URL,
                releaseNotes = """
                    ## What's New
                    - Added **Home-Screen Battery & ANC Widgets** with live updates across all 4 themes
                    - Expanded **AutoEq** & Target Response Library with faster search and filtering
                    - Clean-room multi-rate `AirohaPeqCodec` (`44.1 / 48 / 96 / 192 kHz`) for **MOONDROP The Garden**

                    ### Improvements & Fixes
                    - Fixed 7-band chunked 10-band PEQ writes (`0..6` + `7..9`) on Jieli & Bluetrum firmware
                    - Added BLE GATT `requestMtu(512)` negotiation and serialized write queue
                    - Improved `ANC_V3` (`0x21`) anti-wind handling and `MOONDROPEDGE2` device resolution

                    > Firmware checks remain strictly *read-only*. Full details on [GitHub Releases](https://github.com/Reiux/MoonPair/releases).
                """.trimIndent(),
            )
            availableUpdate = demo
            updateStatusText = context.getString(
                R.string.about_update_available_summary,
                demo.latestVersion,
                demo.currentVersion,
            )
        }
    }

    val runUpdateCheck: () -> Unit = {
        if (!checkingUpdate) {
            checkingUpdate = true
            updateStatusText = checkingUpdateSub
            scope.launch {
                val result = AppUpdateChecker.checkForUpdate()
                checkingUpdate = false
                when (result) {
                    is AppUpdateCheckResult.UpdateAvailable -> {
                        availableUpdate = result
                        updateStatusText = context.getString(
                            R.string.about_update_available_summary,
                            result.latestVersion,
                            result.currentVersion,
                        )
                    }
                    is AppUpdateCheckResult.UpToDate -> {
                        updateStatusText = context.getString(R.string.about_check_updates_uptodate, result.currentVersion)
                    }
                    AppUpdateCheckResult.NoReleasePublished -> {
                        updateStatusText = noReleaseSub
                    }
                    is AppUpdateCheckResult.Error -> {
                        updateStatusText = context.getString(R.string.about_check_updates_error, result.reason)
                    }
                }
            }
        }
    }

    val developerRole = stringResource(R.string.about_developer_role)
    val githubSub = stringResource(R.string.about_github_sub)
    val creditMoonear = stringResource(R.string.about_credit_moonear)
    val creditPuddingpods = stringResource(R.string.about_credit_puddingpods)
    val creditMiuix = stringResource(R.string.about_credit_miuix)
    val creditLiquidGlass = stringResource(R.string.about_credit_liquid_glass)
    val creditAutoEq = stringResource(R.string.about_credit_autoeq)
    val creditMaterialKolor = stringResource(R.string.about_credit_materialkolor)
    var creditsExpanded by rememberSaveable { mutableStateOf(false) }
    var showFaqSheet by rememberSaveable { mutableStateOf(false) }

    val developerLinks = remember(developerRole, githubSub) {
        listOf(
            AboutLinkSpec(
                icon = Icons.Rounded.Person,
                avatarUsername = "Reiux",
                title = "Reiux",
                handle = "@Reiux",
                subtitle = developerRole,
                url = "https://github.com/Reiux",
            ),
            AboutLinkSpec(
                icon = Icons.Rounded.Terminal,
                avatarUsername = null,
                title = "MoonPair",
                handle = "GitHub",
                subtitle = githubSub,
                url = "https://github.com/Reiux/MoonPair",
            ),
        )
    }

    val protocolCreditLinks = remember(creditMoonear, creditPuddingpods) {
        listOf(
            AboutLinkSpec(
                icon = Icons.Rounded.Code,
                avatarUsername = "bqj6666",
                title = "MoonEar",
                handle = "@bqj6666",
                subtitle = creditMoonear,
                url = "https://github.com/bqj6666/FxxkMoondrop",
            ),
            AboutLinkSpec(
                icon = Icons.Rounded.Code,
                avatarUsername = "lingbai-rong",
                title = "PuddingPods",
                handle = "@lingbai-rong",
                subtitle = creditPuddingpods,
                url = "https://github.com/lingbai-rong/PuddingPods",
            ),
        )
    }

    val libraryCreditLinks = remember(creditMiuix, creditLiquidGlass, creditAutoEq, creditMaterialKolor) {
        listOf(
            AboutLinkSpec(
                icon = Icons.Rounded.Code,
                avatarUsername = "compose-miuix-ui",
                title = "Miuix",
                handle = "compose-miuix-ui",
                subtitle = creditMiuix,
                url = "https://github.com/compose-miuix-ui/miuix",
            ),
            AboutLinkSpec(
                icon = Icons.Rounded.Code,
                avatarUsername = "Kyant0",
                title = "AndroidLiquidGlass",
                handle = "@Kyant0",
                subtitle = creditLiquidGlass,
                url = "https://github.com/Kyant0/AndroidLiquidGlass",
            ),
            AboutLinkSpec(
                icon = Icons.Rounded.Code,
                avatarUsername = "jaakkopasanen",
                title = "AutoEq",
                handle = "@jaakkopasanen",
                subtitle = creditAutoEq,
                url = "https://github.com/jaakkopasanen/AutoEq",
            ),
            AboutLinkSpec(
                icon = Icons.Rounded.Code,
                avatarUsername = "jordond",
                title = "MaterialKolor",
                handle = "@jordond",
                subtitle = creditMaterialKolor,
                url = "https://github.com/jordond/MaterialKolor",
            ),
        )
    }

    val allCreditLinks = remember(protocolCreditLinks, libraryCreditLinks) {
        protocolCreditLinks + libraryCreditLinks
    }

    val identityPaneItems: LazyListScope.() -> Unit = {
        item {
            AboutHeroCard(isWideLayout = isWideLayout)
        }
        item {
            AboutDisclaimerCard()
        }
    }

    val linksPaneItems: LazyListScope.() -> Unit = {
        // Developer Section
        item {
            if (isExpressive) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.about_section_developer),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AboutLinkCard(
                            shape = topShape,
                            badgeShape = MaterialShapes.Clover4Leaf.toShape(),
                            icon = developerLinks[0].icon,
                            avatarUsername = developerLinks[0].avatarUsername,
                            badgeTint = MaterialTheme.colorScheme.primaryContainer,
                            badgeFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = developerLinks[0].title,
                            handle = developerLinks[0].handle,
                            subtitle = developerLinks[0].subtitle,
                            onClick = { onOpenUrl(developerLinks[0].url) },
                        )
                        AboutLinkCard(
                            shape = midShape,
                            badgeShape = MaterialShapes.SoftBurst.toShape(),
                            icon = developerLinks[1].icon,
                            avatarUsername = developerLinks[1].avatarUsername,
                            badgeTint = MaterialTheme.colorScheme.secondaryContainer,
                            badgeFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = developerLinks[1].title,
                            handle = developerLinks[1].handle,
                            subtitle = developerLinks[1].subtitle,
                            onClick = { onOpenUrl(developerLinks[1].url) },
                        )
                        AboutUpdateCheckCard(
                            shape = botShape,
                            checking = checkingUpdate,
                            subtitle = updateStatusText ?: defaultUpdateSub,
                            hasUpdate = availableUpdate != null,
                            onPreviewDemoUpdate = if (BuildConfig.DEBUG) previewDemoUpdate else null,
                            onClick = {
                                availableUpdate?.let { onOpenUrl(it.releaseUrl) } ?: runUpdateCheck()
                            },
                        )
                    }
                }
            } else if (isHyperOs) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(title = stringResource(R.string.about_section_developer))
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        developerLinks.forEach { spec ->
                            HyperOsAboutLinkRow(
                                spec = spec,
                                onClick = { onOpenUrl(spec.url) },
                            )
                        }
                        SuperArrow(
                            title = stringResource(R.string.about_check_updates_title),
                            summary = updateStatusText ?: defaultUpdateSub,
                            startAction = {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 14.dp)
                                        .requiredSize(42.dp)
                                        .clip(miuixShape(12.dp))
                                        .background(tokens.accentFill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checkingUpdate) {
                                        ThemedSpinner(size = 18.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdateAlt,
                                            contentDescription = null,
                                            tint = tokens.accent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            },
                            endActions = {
                                if (!checkingUpdate && BuildConfig.DEBUG) {
                                    Surface(
                                        onClick = previewDemoUpdate,
                                        shape = miuixShape(8.dp),
                                        color = tokens.accentFill,
                                        modifier = Modifier.padding(end = 6.dp),
                                    ) {
                                        Text(
                                            text = "Preview",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = tokens.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            },
                            onClick = {
                                availableUpdate?.let { onOpenUrl(it.releaseUrl) } ?: runUpdateCheck()
                            },
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(title = stringResource(R.string.about_section_developer))
                    ThemedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        developerLinks.forEachIndexed { idx, spec ->
                            ThemedAboutLinkRow(
                                spec = spec,
                                onClick = { onOpenUrl(spec.url) },
                            )
                            ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        ThemedUpdateCheckRow(
                            checking = checkingUpdate,
                            subtitle = updateStatusText ?: defaultUpdateSub,
                            hasUpdate = availableUpdate != null,
                            onPreviewDemoUpdate = if (BuildConfig.DEBUG) previewDemoUpdate else null,
                            onClick = {
                                availableUpdate?.let { onOpenUrl(it.releaseUrl) } ?: runUpdateCheck()
                            },
                        )
                    }
                }
            }
        }

        // Help & FAQ Section (4-theme card opening collapsible FAQ sheet)
        item {
            val faqTitle = stringResource(R.string.about_faq_title)
            val faqSub = stringResource(R.string.about_faq_sub)
            if (isExpressive) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.about_section_help),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                    val faqShape = RoundedCornerShape(24.dp)
                    Surface(
                        onClick = { showFaqSheet = true },
                        shape = faqShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(faqShape),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(MaterialShapes.Sunny.toShape())
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = faqTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = faqSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            } else if (isHyperOs) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(title = stringResource(R.string.about_section_help))
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        SuperArrow(
                            title = faqTitle,
                            summary = faqSub,
                            startAction = {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 14.dp)
                                        .requiredSize(42.dp)
                                        .clip(miuixShape(12.dp))
                                        .background(tokens.accentFill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                        contentDescription = null,
                                        tint = tokens.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                            onClick = { showFaqSheet = true },
                        )
                    }
                }
            } else {
                val isMonolith = style == AppThemeStyle.MONOLITH
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(title = stringResource(R.string.about_section_help))
                    ThemedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showFaqSheet = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val iconShape = if (isMonolith) RoundedCornerShape(10.dp) else CircleShape
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(iconShape)
                                    .background(tokens.track)
                                    .border(if (isMonolith) 1.dp else 0.5.dp, tokens.border, iconShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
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
                                    text = if (isMonolith) faqTitle.uppercase() else faqTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                                        fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                                        letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                                    ),
                                    color = tokens.fgPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isMonolith) faqSub.uppercase() else faqSub,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                    ),
                                    color = tokens.fgSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tokens.fgMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Credits & Acknowledgements Section (Collapsible Accordion across all 4 themes)
        item {
            val chevronRotation by animateFloatAsState(
                targetValue = if (creditsExpanded) 180f else 0f,
                animationSpec = if (isExpressive) {
                    MaterialTheme.motionScheme.fastSpatialSpec()
                } else {
                    spring(dampingRatio = 0.85f, stiffness = 450f)
                },
                label = "aboutCreditsChevron",
            )
            val previewUsernames = remember(allCreditLinks) {
                allCreditLinks.mapNotNull { it.avatarUsername }.take(4)
            }
            val extraCount = (allCreditLinks.size - previewUsernames.size).coerceAtLeast(0)
            val accordionTitle = stringResource(R.string.about_credits_accordion_title)
            val accordionSub = stringResource(R.string.about_credits_accordion_sub, allCreditLinks.size)
            val protocolGroupLabel = stringResource(R.string.about_credits_group_protocol)
            val libraryGroupLabel = stringResource(R.string.about_credits_group_libraries)

            if (isExpressive) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.about_section_credits),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val headerBottomCorner by animateDpAsState(
                            targetValue = if (creditsExpanded) 8.dp else 24.dp,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "creditsHeaderCorner",
                        )
                        val creditsHeaderShape = RoundedCornerShape(
                            topStart = 24.dp,
                            topEnd = 24.dp,
                            bottomStart = headerBottomCorner,
                            bottomEnd = headerBottomCorner,
                        )
                        Surface(
                            onClick = { creditsExpanded = !creditsExpanded },
                            shape = creditsHeaderShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(creditsHeaderShape),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(MaterialShapes.Flower.toShape())
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = accordionTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = accordionSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    AnimatedVisibility(
                                        visible = !creditsExpanded,
                                        enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                                            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                                        exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                                            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                                    ) {
                                        CreditAvatarPreviewStrip(
                                            usernames = previewUsernames,
                                            extraCount = extraCount,
                                            ringColor = MaterialTheme.colorScheme.surfaceContainer,
                                            pillBg = MaterialTheme.colorScheme.secondaryContainer,
                                            pillFg = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .rotate(chevronRotation),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = creditsExpanded,
                            enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                            exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = protocolGroupLabel,
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 2.dp),
                                )
                                protocolCreditLinks.forEachIndexed { idx, spec ->
                                    val itemShape = when {
                                        protocolCreditLinks.size == 1 -> RoundedCornerShape(24.dp)
                                        idx == 0 -> topShape
                                        idx == protocolCreditLinks.lastIndex -> botShape
                                        else -> midShape
                                    }
                                    val badgeShape = if (idx == 0) MaterialShapes.Gem.toShape() else MaterialShapes.Clover4Leaf.toShape()
                                    val (tint, fg) = if (idx == 0) {
                                        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                    AboutLinkCard(
                                        shape = itemShape,
                                        badgeShape = badgeShape,
                                        icon = spec.icon,
                                        avatarUsername = spec.avatarUsername,
                                        badgeTint = tint,
                                        badgeFg = fg,
                                        title = spec.title,
                                        handle = spec.handle,
                                        subtitle = spec.subtitle,
                                        onClick = { onOpenUrl(spec.url) },
                                    )
                                }
                                Text(
                                    text = libraryGroupLabel,
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 2.dp),
                                )
                                libraryCreditLinks.forEachIndexed { idx, spec ->
                                    val itemShape = when {
                                        libraryCreditLinks.size == 1 -> RoundedCornerShape(24.dp)
                                        idx == 0 -> topShape
                                        idx == libraryCreditLinks.lastIndex -> botShape
                                        else -> midShape
                                    }
                                    val badgeShape = when (idx % 4) {
                                        0 -> MaterialShapes.Flower.toShape()
                                        1 -> MaterialShapes.SoftBurst.toShape()
                                        2 -> MaterialShapes.Gem.toShape()
                                        else -> MaterialShapes.Clover4Leaf.toShape()
                                    }
                                    val (tint, fg) = when (idx % 3) {
                                        0 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                        1 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                    AboutLinkCard(
                                        shape = itemShape,
                                        badgeShape = badgeShape,
                                        icon = spec.icon,
                                        avatarUsername = spec.avatarUsername,
                                        badgeTint = tint,
                                        badgeFg = fg,
                                        title = spec.title,
                                        handle = spec.handle,
                                        subtitle = spec.subtitle,
                                        onClick = { onOpenUrl(spec.url) },
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isHyperOs) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(title = stringResource(R.string.about_section_credits))
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { creditsExpanded = !creditsExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(miuixShape(10.dp))
                                    .background(tokens.accentFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = accordionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = tokens.fgPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = accordionSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                AnimatedVisibility(
                                    visible = !creditsExpanded,
                                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                        fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                                    exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                                ) {
                                    CreditAvatarPreviewStrip(
                                        usernames = previewUsernames,
                                        extraCount = extraCount,
                                        ringColor = tokens.card,
                                        pillBg = tokens.track,
                                        pillFg = tokens.fgSecondary,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = tokens.fgMuted,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation),
                            )
                        }

                        AnimatedVisibility(
                            visible = creditsExpanded,
                            enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                            exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = protocolGroupLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.fgMuted,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 2.dp),
                                )
                                protocolCreditLinks.forEach { spec ->
                                    HyperOsAboutLinkRow(
                                        spec = spec,
                                        onClick = { onOpenUrl(spec.url) },
                                    )
                                }
                                Text(
                                    text = libraryGroupLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.fgMuted,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
                                )
                                libraryCreditLinks.forEach { spec ->
                                    HyperOsAboutLinkRow(
                                        spec = spec,
                                        onClick = { onOpenUrl(spec.url) },
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val isMonolith = style == AppThemeStyle.MONOLITH
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemedSectionHeader(title = stringResource(R.string.about_section_credits))
                    ThemedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { creditsExpanded = !creditsExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val accordionIconShape = if (isMonolith) RoundedCornerShape(10.dp) else CircleShape
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(accordionIconShape)
                                    .background(tokens.track)
                                    .border(if (isMonolith) 1.dp else 0.5.dp, tokens.border, accordionIconShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (isMonolith) accordionTitle.uppercase() else accordionTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                                        fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                                        letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                                    ),
                                    color = tokens.fgPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isMonolith) accordionSub.uppercase() else accordionSub,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                    ),
                                    color = tokens.fgSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                AnimatedVisibility(
                                    visible = !creditsExpanded,
                                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                        fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                                    exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                                ) {
                                    CreditAvatarPreviewStrip(
                                        usernames = previewUsernames,
                                        extraCount = extraCount,
                                        ringColor = tokens.card,
                                        pillBg = tokens.track,
                                        pillFg = tokens.fgSecondary,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = tokens.fgMuted,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation),
                            )
                        }

                        AnimatedVisibility(
                            visible = creditsExpanded,
                            enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                            exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                Text(
                                    text = if (isMonolith) protocolGroupLabel.uppercase() else protocolGroupLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = if (isMonolith) 0.8.sp else 0.sp,
                                    ),
                                    color = tokens.fgMuted,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
                                )
                                protocolCreditLinks.forEachIndexed { idx, spec ->
                                    ThemedAboutLinkRow(
                                        spec = spec,
                                        onClick = { onOpenUrl(spec.url) },
                                    )
                                    if (idx < protocolCreditLinks.lastIndex) {
                                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    }
                                }
                                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                Text(
                                    text = if (isMonolith) libraryGroupLabel.uppercase() else libraryGroupLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = if (isMonolith) 0.8.sp else 0.sp,
                                    ),
                                    color = tokens.fgMuted,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
                                )
                                libraryCreditLinks.forEachIndexed { idx, spec ->
                                    ThemedAboutLinkRow(
                                        spec = spec,
                                        onClick = { onOpenUrl(spec.url) },
                                    )
                                    if (idx < libraryCreditLinks.lastIndex) {
                                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val hasBottomFloatingBar = isHyperOs && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && appSettings.hyperOsFloatingNavBar
    val showLeadingRail = posture.showNavigationRail && !hasBottomFloatingBar
    val bottomContentPadding = if (hasBottomFloatingBar) {
        136.dp
    } else {
        16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }
    val horizontalPad = if (isHyperOs) 12.dp else 16.dp

    if (posture.isTabletopPosture) {
        val (deskMeasureMod, deskTopHeight) = rememberDeskTopStageSpec(posture)
        CompositionLocalProvider(
            LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
        ) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(deskMeasureMod)
                        .padding(horizontal = horizontalPad),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(deskTopHeight)
                            .hyperOsScrollPhysics(isHyperOs)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center,
                    ) {
                        AboutHeroCard(
                            isWideLayout = true,
                            isHorizontalDesk = posture.isMediumWidth,
                        )
                    }
                    Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .hyperOsScrollPhysics(isHyperOs),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = bottomContentPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 18.dp),
                    ) {
                        linksPaneItems()
                        item {
                            AboutDisclaimerCard()
                        }
                    }
                }
            }
        }
    } else if (isWideLayout) {
        val startWeight = posture.twoPaneStartWeight(
            0.45f,
            leadingRailDp = if (showLeadingRail) 84.dp else 0.dp,
        )
        val endWeight = (1f - startWeight).coerceAtLeast(0.35f)
        CompositionLocalProvider(
            LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
        ) {
            Row(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(posture.twoPaneHorizontalGap(16.dp)),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(startWeight)
                        .fillMaxHeight()
                        .hyperOsScrollPhysics(isHyperOs),
                    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                    content = identityPaneItems,
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(endWeight)
                        .fillMaxHeight()
                        .hyperOsScrollPhysics(isHyperOs),
                    contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 18.dp),
                    content = linksPaneItems,
                )
            }
        }
    } else {
        CompositionLocalProvider(
            LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
        ) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = posture.adaptiveSheetMaxWidth(720.dp))
                        .hyperOsScrollPhysics(isHyperOs),
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = 12.dp,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 18.dp),
                ) {
                    // Portrait keeps Hero -> Developer -> Credits -> Disclaimer order
                    item {
                        AboutHeroCard(isWideLayout = false)
                    }
                    linksPaneItems()
                    item {
                        AboutDisclaimerCard()
                    }
                }
            }
        }
    }

    AppUpdateAvailableDialog(
        update = availableUpdate,
        onOpenRelease = { url ->
            availableUpdate = null
            onOpenUrl(url)
        },
        onDismiss = { availableUpdate = null },
    )

    AboutFaqSheet(
        show = showFaqSheet,
        onDismiss = { showFaqSheet = false },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutHeroCard(
    isWideLayout: Boolean,
    isHorizontalDesk: Boolean = false,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    if (style == AppThemeStyle.EXPRESSIVE) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isHorizontalDesk) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(104.dp),
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                        shadowElevation = 6.dp,
                    ) {
                        AppLogoArtwork()
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = if (isWideLayout) 22.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(if (isWideLayout) 92.dp else 104.dp),
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    shadowElevation = 6.dp,
                ) {
                    AppLogoArtwork()
                }

                Spacer(Modifier.height(2.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            }
        }
    } else if (style == AppThemeStyle.HYPEROS) {
        if (isHorizontalDesk) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Surface(
                    modifier = Modifier.size(92.dp),
                    shape = miuixShape(24.dp),
                    shadowElevation = 6.dp,
                ) {
                    AppLogoArtwork()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.fgPrimary,
                        )
                        Surface(
                            shape = miuixShape(10.dp),
                            color = tokens.accentFill,
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.about_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.fgSecondary,
                    )
                }
            }
        } else {
        // Authentic Xiaomi HyperOS / HyperCeiler About hero: borderless floating icon + title + version on canvas
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (isWideLayout) 18.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(if (isWideLayout) 84.dp else 92.dp),
                shape = miuixShape(24.dp),
                shadowElevation = 6.dp,
            ) {
                AppLogoArtwork()
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.fgPrimary,
                textAlign = TextAlign.Center,
            )

            Surface(
                shape = miuixShape(10.dp),
                color = tokens.accentFill,
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
                textAlign = TextAlign.Center,
            )
        }
        }
    } else if (style == AppThemeStyle.MONOLITH) {
        // Nothing X industrial About hero: dashed concentric ring, crimson status dot, uppercase Doto display title
        ThemedCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = tokens.cardElevated,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = if (isWideLayout) 22.dp else 28.dp),
        ) {
            if (isHorizontalDesk) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Box(
                        modifier = Modifier.size(114.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = tokens.border,
                                radius = size.minDimension * 0.48f,
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 8f), 0f),
                                ),
                            )
                            drawCircle(
                                color = tokens.accent,
                                radius = 3.dp.toPx(),
                                center = Offset(size.width * 0.84f, size.height * 0.16f),
                            )
                        }
                        Surface(
                            modifier = Modifier.size(82.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, tokens.border),
                            color = tokens.card,
                        ) {
                            AppLogoArtwork()
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accent),
                            )
                            Text(
                                text = stringResource(R.string.app_name).uppercase(),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = DotoDisplayFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = tokens.fgPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = tokens.accentFill,
                                border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = "V${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = tokens.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = tokens.fgSecondary,
                        )
                    }
                }
            } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val outerSize = if (isWideLayout) 114.dp else 124.dp
                val innerSize = if (isWideLayout) 82.dp else 90.dp
                Box(
                    modifier = Modifier.size(outerSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = tokens.border,
                            radius = size.minDimension * 0.48f,
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 8f), 0f),
                            ),
                        )
                        drawCircle(
                            color = tokens.accent,
                            radius = 3.dp.toPx(),
                            center = Offset(size.width * 0.84f, size.height * 0.16f),
                        )
                    }
                    Surface(
                        modifier = Modifier.size(innerSize),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, tokens.border),
                        color = tokens.card,
                    ) {
                        AppLogoArtwork()
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(tokens.accent),
                    )
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DotoDisplayFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = tokens.fgPrimary,
                        textAlign = TextAlign.Center,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tokens.accentFill,
                    border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = "V${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.fgSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            }
        }
    } else {
        // Acoustic Studio (Technics) hero: concentric 0.5dp hairline ring + warm Champagne / Studio Cyan radial spotlight
        ThemedCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = tokens.cardElevated,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = if (isWideLayout) 22.dp else 28.dp),
        ) {
            val outerSize = if (isWideLayout) 118.dp else 130.dp
            val innerSize = if (isWideLayout) 84.dp else 92.dp
            val studioEmblem: @Composable () -> Unit = {
                Box(
                    modifier = Modifier.size(outerSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.accent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = size.minDimension * 0.56f,
                            ),
                            radius = size.minDimension * 0.56f,
                            center = center,
                        )
                        drawCircle(
                            color = tokens.accent.copy(alpha = 0.38f),
                            radius = size.minDimension * 0.48f,
                            style = Stroke(width = 0.75.dp.toPx()),
                        )
                        drawCircle(
                            color = tokens.border,
                            radius = size.minDimension * 0.41f,
                            style = Stroke(width = 0.5.dp.toPx()),
                        )
                    }
                    Surface(
                        modifier = Modifier.size(innerSize),
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, tokens.accent.copy(alpha = 0.55f)),
                        shadowElevation = 6.dp,
                    ) {
                        AppLogoArtwork()
                    }
                }
            }
            if (isHorizontalDesk) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    studioEmblem()
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = tokens.fgPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.accentFill,
                                border = BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "V${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = tokens.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.fgSecondary,
                        )
                    }
                }
            } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                studioEmblem()

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = tokens.fgPrimary,
                    textAlign = TextAlign.Center,
                )

                Surface(
                    shape = CircleShape,
                    color = tokens.accentFill,
                    border = BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "V${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.fgSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            }
        }
    }
}

@Composable
private fun AppLogoArtwork() {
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
            contentDescription = stringResource(R.string.cd_app_logo),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutDisclaimerCard() {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val disclaimerText = stringResource(R.string.about_disclaimer)

    if (style == AppThemeStyle.EXPRESSIVE) {
        Surface(
            shape = MaterialTheme.shapes.largeIncreased,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = disclaimerText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    } else if (style == AppThemeStyle.HYPEROS) {
        // Authentic HyperOS About footnote sits cleanly on the canvas with no outer card box
        Text(
            text = disclaimerText,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.fgMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
        )
    } else {
        ThemedCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = tokens.card,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = disclaimerText,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.fgMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HyperOsAboutLinkRow(
    spec: AboutLinkSpec,
    onClick: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val badgeShape = miuixShape(12.dp)
    val avatarBmp = rememberGitHubAvatar(spec.avatarUsername)

    SuperArrow(
        title = spec.title,
        summary = spec.subtitle,
        startAction = {
            if (avatarBmp != null) {
                Image(
                    bitmap = avatarBmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(end = 14.dp)
                        .requiredSize(42.dp)
                        .clip(badgeShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .padding(end = 14.dp)
                        .requiredSize(42.dp)
                        .clip(badgeShape)
                        .background(tokens.accentFill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        endActions = {
            if (!spec.handle.isNullOrBlank()) {
                Surface(
                    shape = miuixShape(8.dp),
                    color = tokens.track,
                    modifier = Modifier.padding(end = 4.dp),
                ) {
                    Text(
                        text = spec.handle,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.fgSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun ThemedAboutLinkRow(
    spec: AboutLinkSpec,
    onClick: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val badgeShape = when (style) {
        AppThemeStyle.HYPEROS -> miuixShape(13.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
        AppThemeStyle.EXPRESSIVE, AppThemeStyle.STUDIO -> CircleShape
    }
    val avatarBmp = rememberGitHubAvatar(spec.avatarUsername)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (avatarBmp != null) {
            Image(
                bitmap = avatarBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .then(
                        if (isHyperOs) {
                            Modifier
                        } else {
                            Modifier.border(
                                width = if (isMonolith) 1.dp else 0.5.dp,
                                color = tokens.border,
                                shape = badgeShape,
                            )
                        },
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(if (isHyperOs) tokens.accentFill else tokens.track)
                    .then(
                        if (isHyperOs) {
                            Modifier
                        } else {
                            Modifier.border(
                                width = if (isMonolith) 1.dp else 0.5.dp,
                                color = tokens.border,
                                shape = badgeShape,
                            )
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = if (isHyperOs) tokens.accent else tokens.fgPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (isMonolith) spec.title.uppercase() else spec.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                        fontSize = if (isMonolith) 13.5.sp else MaterialTheme.typography.titleMedium.fontSize,
                        fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                    ),
                    color = tokens.fgPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!spec.handle.isNullOrBlank()) {
                    Surface(
                        shape = when {
                            isHyperOs -> miuixShape(8.dp)
                            isMonolith -> RoundedCornerShape(5.dp)
                            else -> CircleShape
                        },
                        color = if (isMonolith) Color.Transparent else tokens.track,
                        border = when {
                            isMonolith -> BorderStroke(1.dp, tokens.border)
                            isStudio -> BorderStroke(0.5.dp, tokens.border)
                            else -> null
                        },
                    ) {
                        Text(
                            text = if (isMonolith || isStudio) spec.handle.uppercase() else spec.handle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                fontSize = if (isMonolith || isStudio) 10.sp else MaterialTheme.typography.labelSmall.fontSize,
                            ),
                            color = tokens.fgSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                ),
                color = tokens.fgSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_open_link),
            tint = tokens.fgMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutLinkCard(
    shape: Shape,
    badgeShape: Shape,
    icon: ImageVector,
    avatarUsername: String?,
    badgeTint: Color,
    badgeFg: Color,
    title: String,
    handle: String?,
    subtitle: String,
    onClick: () -> Unit,
) {
    val avatarBmp = rememberGitHubAvatar(avatarUsername)

    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (avatarBmp != null) {
                Image(
                    bitmap = avatarBmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(badgeShape)
                        .background(badgeTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!handle.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = handle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = stringResource(R.string.cd_open_link),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutUpdateCheckCard(
    shape: Shape,
    checking: Boolean,
    subtitle: String,
    hasUpdate: Boolean,
    onPreviewDemoUpdate: (() -> Unit)?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = !checking,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(MaterialShapes.Sunny.toShape())
                    .background(
                        if (hasUpdate) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.tertiaryContainer,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (checking) {
                    LoadingIndicator(
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdateAlt,
                        contentDescription = null,
                        tint = if (hasUpdate) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(R.string.about_check_updates_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onPreviewDemoUpdate != null && !checking) {
                Surface(
                    onClick = onPreviewDemoUpdate,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
            Icon(
                imageVector = if (hasUpdate) Icons.AutoMirrored.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ThemedUpdateCheckRow(
    checking: Boolean,
    subtitle: String,
    hasUpdate: Boolean,
    onPreviewDemoUpdate: (() -> Unit)?,
    onClick: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !checking, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val badgeShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(badgeShape)
                .background(if (hasUpdate) tokens.accentFill else tokens.track)
                .border(
                    width = if (isMonolith) 1.dp else 0.5.dp,
                    color = if (hasUpdate) tokens.accent.copy(alpha = 0.45f) else tokens.border,
                    shape = badgeShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checking) {
                ThemedSpinner(size = 18.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdateAlt,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = if (isMonolith) {
                    stringResource(R.string.about_check_updates_title).uppercase()
                } else {
                    stringResource(R.string.about_check_updates_title)
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                    fontSize = if (isMonolith) 13.5.sp else MaterialTheme.typography.titleMedium.fontSize,
                ),
                color = tokens.fgPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                    fontSize = if (isMonolith) 11.sp else MaterialTheme.typography.bodySmall.fontSize,
                ),
                color = if (hasUpdate) tokens.accent else tokens.fgSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onPreviewDemoUpdate != null && !checking) {
            Surface(
                onClick = onPreviewDemoUpdate,
                shape = if (isMonolith) RoundedCornerShape(6.dp) else CircleShape,
                color = tokens.accentFill,
                border = if (isMonolith || isStudio) BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.accent.copy(alpha = 0.45f)) else null,
            ) {
                Text(
                    text = if (isMonolith) "PREVIEW" else "Preview",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                    ),
                    color = tokens.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Icon(
            imageVector = if (hasUpdate) Icons.AutoMirrored.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = tokens.fgMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppUpdateAvailableDialog(
    update: AppUpdateCheckResult.UpdateAvailable?,
    onOpenRelease: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isStudio = style == AppThemeStyle.STUDIO
    val isMonolith = style == AppThemeStyle.MONOLITH

    val sheetMaxHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(
            isHyperOs = isHyperOs,
            isExpressive = isExpressive,
            hasDragHandle = !isHyperOs,
        )
    } else {
        (posture.screenHeightDp * 0.78f).dp.coerceIn(280.dp, 620.dp)
    }

    if (isHyperOs) {
        WindowBottomSheet(
            show = update != null,
            title = stringResource(R.string.about_update_available_title),
            endAction = {
                MiuixIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            onDismissRequest = onDismiss,
        ) {
            val active = update ?: return@WindowBottomSheet
            val summary = stringResource(
                R.string.about_update_available_summary,
                active.latestVersion,
                active.currentVersion,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (active.releaseNotes.isNotBlank()) {
                    MiuixCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(16.dp),
                        colors = MiuixCardDefaults.defaultColors(
                            color = MiuixTheme.colorScheme.surfaceContainerHigh,
                        ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            MarkdownChangelogText(
                                markdown = active.releaseNotes,
                                onOpenUrl = onOpenRelease,
                            )
                        }
                    }
                }

                MiuixTextButton(
                    text = stringResource(R.string.about_update_open_github),
                    onClick = { onOpenRelease(active.releaseUrl) },
                    colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }

    if (update == null) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val summaryText = stringResource(
        R.string.about_update_available_summary,
        update.latestVersion,
        update.currentVersion,
    )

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
                .heightIn(max = sheetMaxHeight)
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            com.reiux.moonpair.ui.components.ThemedSheetDragHandle()
            // Pinned Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isExpressive) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(MaterialShapes.Sunny.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                } else {
                    val iconShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(iconShape)
                            .background(tokens.accentFill)
                            .border(if (isMonolith) 1.dp else 0.5.dp, tokens.accent.copy(alpha = 0.45f), iconShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.about_update_available_title).uppercase()
                        } else {
                            stringResource(R.string.about_update_available_title)
                        },
                        style = when {
                            isExpressive -> MaterialTheme.typography.titleLargeEmphasized
                            isMonolith -> MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = DotoDisplayFamily,
                                letterSpacing = 0.6.sp,
                            )
                            else -> MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PlusJakartaSansFamily,
                            )
                        },
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = if (isMonolith) summaryText.uppercase() else summaryText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
                    )
                }
            }

            // Scrollable Markdown Changelog Container
            if (update.releaseNotes.isNotBlank()) {
                val notesShape = when {
                    isExpressive -> RoundedCornerShape(20.dp)
                    isMonolith -> RoundedCornerShape(tokens.innerRadius)
                    else -> RoundedCornerShape(14.dp)
                }
                val notesBg = if (isExpressive) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    tokens.card
                }
                Surface(
                    shape = notesShape,
                    color = notesBg,
                    border = if (!isExpressive) {
                        BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border)
                    } else {
                        null
                    },
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                    ) {
                        MarkdownChangelogText(
                            markdown = update.releaseNotes,
                            onOpenUrl = onOpenRelease,
                        )
                    }
                }
            }

            // Pinned Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isExpressive) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = { onOpenRelease(update.releaseUrl) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.about_update_open_github),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedPrimaryButton(
                        text = stringResource(R.string.about_update_open_github),
                        onClick = { onOpenRelease(update.releaseUrl) },
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditAvatarPreviewStrip(
    usernames: List<String>,
    extraCount: Int,
    ringColor: Color,
    pillBg: Color,
    pillFg: Color,
) {
    if (usernames.isEmpty()) return
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val avatarSize = 22.dp
    val step = 15.dp
    val stackWidth = avatarSize + step * (usernames.size - 1)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .width(stackWidth)
                .height(avatarSize),
        ) {
            usernames.forEachIndexed { idx, username ->
                val bmp = rememberGitHubAvatar(username)
                Box(
                    modifier = Modifier
                        .offset(x = step * idx)
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.5.dp, ringColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.5.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Text(
                            text = username.firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = pillFg,
                        )
                    }
                }
            }
        }
        if (extraCount > 0) {
            Surface(
                shape = if (isMonolith) RoundedCornerShape(4.dp) else CircleShape,
                color = pillBg,
                border = if (isMonolith) BorderStroke(1.dp, tokens.border) else null,
            ) {
                Text(
                    text = "+$extraCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                    ),
                    color = pillFg,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutFaqSheet(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isStudio = style == AppThemeStyle.STUDIO
    val isMonolith = style == AppThemeStyle.MONOLITH

    if (!isHyperOs && !show) return

    val faqItems = listOf(
        stringResource(R.string.about_faq_q1) to stringResource(R.string.about_faq_a1),
        stringResource(R.string.about_faq_q2) to stringResource(R.string.about_faq_a2),
        stringResource(R.string.about_faq_q3) to stringResource(R.string.about_faq_a3),
        stringResource(R.string.about_faq_q4) to stringResource(R.string.about_faq_a4),
        stringResource(R.string.about_faq_q5) to stringResource(R.string.about_faq_a5),
        stringResource(R.string.about_faq_q6) to stringResource(R.string.about_faq_a6),
        stringResource(R.string.about_faq_q7) to stringResource(R.string.about_faq_a7),
    )

    var expandedIndex by rememberSaveable(show) { mutableStateOf<Int?>(null) }

    val sheetMaxHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(
            isHyperOs = isHyperOs,
            isExpressive = isExpressive,
            hasDragHandle = !isHyperOs,
        )
    } else {
        (posture.screenHeightDp * 0.80f).dp.coerceIn(300.dp, 680.dp)
    }

    val faqListBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight)
                .hyperOsScrollPhysics(isHyperOs)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (isExpressive) 6.dp else 8.dp),
        ) {
            faqItems.forEachIndexed { idx, (question, answer) ->
                val expanded = expandedIndex == idx
                val chevronRotation by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = if (isExpressive) {
                        MaterialTheme.motionScheme.fastSpatialSpec()
                    } else {
                        spring(dampingRatio = 0.85f, stiffness = 450f)
                    },
                    label = "aboutFaqChevron_$idx",
                )
                val itemShape = when {
                    isExpressive -> RoundedCornerShape(18.dp)
                    isHyperOs -> miuixShape(16.dp)
                    isMonolith -> RoundedCornerShape(8.dp)
                    else -> RoundedCornerShape(14.dp)
                }
                val itemBg = when {
                    isExpressive && expanded -> MaterialTheme.colorScheme.surfaceContainerHighest
                    isExpressive -> MaterialTheme.colorScheme.surfaceContainer
                    isHyperOs -> MiuixTheme.colorScheme.surfaceContainerHigh
                    expanded -> tokens.cardElevated
                    else -> tokens.card
                }
                val itemBorder = when {
                    isExpressive || isHyperOs -> null
                    isMonolith -> BorderStroke(1.dp, if (expanded) tokens.accent else tokens.border)
                    else -> BorderStroke(0.5.dp, if (expanded) tokens.accent.copy(alpha = 0.55f) else tokens.border)
                }
                Surface(
                    onClick = { expandedIndex = if (expanded) null else idx },
                    shape = itemShape,
                    color = itemBg,
                    border = itemBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemShape),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (isMonolith) question.uppercase() else question,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                ),
                                color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (expanded) {
                                    if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent
                                } else {
                                    if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgMuted
                                },
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation),
                            )
                        }
                        AnimatedVisibility(
                            visible = expanded,
                            enter = expandVertically(
                                if (isExpressive) MaterialTheme.motionScheme.defaultSpatialSpec() else spring(dampingRatio = 0.9f, stiffness = 420f),
                            ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                            exit = shrinkVertically(
                                if (isExpressive) MaterialTheme.motionScheme.fastSpatialSpec() else spring(dampingRatio = 0.9f, stiffness = 480f),
                            ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        ) {
                            Text(
                                text = answer,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                ),
                                color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (isHyperOs) {
        WindowBottomSheet(
            show = show,
            title = stringResource(R.string.about_faq_title),
            endAction = {
                MiuixIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            ) {
                faqListBody()
            }
        }
        return
    }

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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.reiux.moonpair.ui.components.ThemedSheetDragHandle()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isMonolith) stringResource(R.string.about_faq_title).uppercase() else stringResource(R.string.about_faq_title),
                    style = when {
                        isMonolith -> MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DotoDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                        isExpressive -> MaterialTheme.typography.headlineSmallEmphasized
                        else -> MaterialTheme.typography.titleLarge
                    },
                    color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                )
                val closeShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                Surface(
                    onClick = onDismiss,
                    shape = closeShape,
                    color = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerHigh else tokens.track,
                    border = if (isExpressive) null else BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(closeShape),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            faqListBody()
        }
    }
}
