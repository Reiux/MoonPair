package com.reiux.moonpair.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.zip.GZIPInputStream
import kotlin.math.ln

enum class TargetCategory(val label: String) {
    BRAND("Models"),
    STANDARD("Reference"),
    MINE("Saved"),
}

enum class TargetSource(val badge: String) {
    BUILTIN("Built-in"),
    MOONDROP("Moondrop"),
    AUTOEQ("AutoEq"),
    HUIHIFI("HuiHiFi.com"),
    LOCAL("Saved"),
}

enum class TargetFormFactor(val label: String) {
    ALL("All"),
    IN_EAR("In-Ear"),
    OVER_EAR("Over-Ear"),
    EARBUD("Earbud"),
}

data class TargetLibraryEntry(
    val id: String,
    val name: String,
    val category: TargetCategory,
    val source: TargetSource,
    val filePath: String? = null,
    val evaluationUuid: String? = null,
    val brandTitle: String? = null,
    val originalName: String = name,
    val measurer: String = source.badge,
    val formFactor: TargetFormFactor = TargetFormFactor.ALL,
    val rig: String? = null,
    val autoEqCsvPath: String? = null,
    val autoEqFallbackCsvPath: String? = null,
    val builtInPoints: List<Pair<Double, Double>>? = null,
)

data class CatalogResult(
    val entries: List<TargetLibraryEntry>,
    val error: String? = null,
)

data class MeasuredCurve(
    val name: String,
    val points: List<Pair<Double, Double>>, // sorted (Hz, relative dB normalized at 1kHz)
) {
    fun splAt(hz: Double): Double {
        if (points.isEmpty()) return 0.0
        val clamped = hz.coerceIn(points.first().first, points.last().first)
        var lo = 0
        var hi = points.lastIndex
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (points[mid].first <= clamped) lo = mid else hi = mid
        }
        val (f0, y0) = points[lo]
        val (f1, y1) = points[hi]
        if (f1 <= f0) return y0
        val t = (ln(clamped) - ln(f0)) / (ln(f1) - ln(f0))
        return y0 + (y1 - y0) * t
    }
}

object TargetLibraryRepository {
    private const val TAG = "TargetLibrary"
    private const val MOONDROP_API = "https://cdn-service.moondroplab.tech"
    private const val MOONDROP_CDN = "https://cdn.moondroplab.tech"
    private const val AUTOEQ_RAW_BASE = "https://raw.githubusercontent.com/jaakkopasanen/AutoEq/master"
    private const val AUTOEQ_INDEX_URL = "$AUTOEQ_RAW_BASE/results/INDEX.md"
    private const val MAX_HTTP_BYTES = 10 * 1024 * 1024
    private const val MAX_REDIRECT_HOPS = 3
    private val ALLOWED_MOONDROP_HOSTS = setOf(
        "cdn-service.moondroplab.tech",
        "cdn.moondroplab.tech",
        "file.moondroplab.tech",
    )
    private val ALLOWED_GITHUB_HOSTS = setOf(
        "raw.githubusercontent.com",
    )
    private fun allowedHostFamilyFor(host: String): Set<String>? = when (host.lowercase(Locale.US)) {
        in ALLOWED_MOONDROP_HOSTS -> ALLOWED_MOONDROP_HOSTS
        in ALLOWED_GITHUB_HOSTS -> ALLOWED_GITHUB_HOSTS
        else -> null
    }
    private val VALID_UUID_REGEX = Regex("^[A-Za-z0-9_-]{4,80}$")
    private val catalogMutex = Mutex()

    /** Priority ordering for Creator / Measurer filter chips so top sources always appear first. */
    val MEASURER_PRIORITY: List<String> = listOf(
        "Built-in",
        "Moondrop",
        "AutoEq",
        "Oratory1990",
        "Super Review",
        "Rtings",
        "HuiHiFi",
        "Innerfidelity",
        "ToneDeafMonk",
        "Jaytiss",
        "Headphone.com",
        "Hi End Portable",
        "Kuulokenurkka",
        "HypetheSonics",
        "RikudouGoku",
    )

    @Volatile
    private var cachedRawCatalog: List<TargetLibraryEntry>? = null

    @Volatile
    private var cachedLocalizedKey: String? = null

    @Volatile
    private var cachedLocalizedCatalog: List<TargetLibraryEntry>? = null

    private val curveCache = mutableMapOf<String, MeasuredCurve>()

    /**
     * Built-in offline reference targets derived from MIT-licensed AutoEq target CSVs
     * (https://github.com/jaakkopasanen/AutoEq, MIT License).
     * Always available instantly even without internet connectivity.
     */
    internal fun builtInReferenceTargets(): List<TargetLibraryEntry> = listOf(
        TargetLibraryEntry(
            id = "builtin:harman_ie_2019",
            name = "Harman In-Ear 2019",
            category = TargetCategory.STANDARD,
            source = TargetSource.BUILTIN,
            brandTitle = "Harman",
            measurer = "Built-in",
            formFactor = TargetFormFactor.IN_EAR,
            rig = "IEC 711",
            builtInPoints = listOf(
                20.0 to 7.61, 25.0 to 7.72, 31.5 to 7.70, 40.0 to 7.42, 50.0 to 6.66, 63.0 to 5.54,
                80.0 to 4.19, 100.0 to 2.81, 125.0 to 1.44, 160.0 to 0.11, 200.0 to -0.96, 250.0 to -1.57,
                315.0 to -1.71, 400.0 to -1.60, 500.0 to -1.40, 630.0 to -1.10, 800.0 to -0.63, 1000.0 to 0.0,
                1250.0 to 1.14, 1600.0 to 3.13, 2000.0 to 5.81, 2500.0 to 8.31, 3150.0 to 9.42, 4000.0 to 8.89,
                5000.0 to 7.72, 6300.0 to 6.38, 8000.0 to 3.59, 10000.0 to -0.77, 12500.0 to -5.36, 16000.0 to -10.17, 20000.0 to -20.61,
            ),
        ),
        TargetLibraryEntry(
            id = "builtin:harman_oe_2018",
            name = "Harman Over-Ear 2018",
            category = TargetCategory.STANDARD,
            source = TargetSource.BUILTIN,
            brandTitle = "Harman",
            measurer = "Built-in",
            formFactor = TargetFormFactor.OVER_EAR,
            rig = "GRAS",
            builtInPoints = listOf(
                20.0 to 3.86, 25.0 to 4.02, 31.5 to 3.93, 40.0 to 3.70, 50.0 to 3.32, 63.0 to 2.74,
                80.0 to 1.98, 100.0 to 1.05, 125.0 to -0.09, 160.0 to -1.16, 200.0 to -1.95, 250.0 to -2.02,
                315.0 to -1.54, 400.0 to -1.13, 500.0 to -0.84, 630.0 to -0.46, 800.0 to -0.19, 1000.0 to 0.0,
                1250.0 to 0.82, 1600.0 to 2.67, 2000.0 to 5.26, 2500.0 to 7.40, 3150.0 to 8.48, 4000.0 to 8.18,
                5000.0 to 6.45, 6300.0 to 4.69, 8000.0 to 2.42, 10000.0 to -0.70, 12500.0 to -5.02, 16000.0 to -9.16, 20000.0 to -22.92,
            ),
        ),
        TargetLibraryEntry(
            id = "builtin:jm1_harman",
            name = "JM-1 (Harman Filters)",
            category = TargetCategory.STANDARD,
            source = TargetSource.BUILTIN,
            brandTitle = "B&K 5128",
            measurer = "Built-in",
            formFactor = TargetFormFactor.IN_EAR,
            rig = "B&K 5128",
            builtInPoints = listOf(
                20.0 to 2.92, 25.0 to 2.94, 31.5 to 2.95, 40.0 to 2.91, 50.0 to 2.78, 63.0 to 2.39,
                80.0 to 1.53, 100.0 to 0.29, 125.0 to -1.03, 160.0 to -2.07, 200.0 to -2.48, 250.0 to -2.53,
                315.0 to -2.35, 400.0 to -2.02, 500.0 to -1.53, 630.0 to -0.95, 800.0 to -0.48, 1000.0 to 0.0,
                1250.0 to 1.04, 1600.0 to 2.61, 2000.0 to 4.72, 2500.0 to 7.15, 3150.0 to 8.30, 4000.0 to 6.91,
                5000.0 to 4.88, 6300.0 to 3.95, 8000.0 to 3.85, 10000.0 to 1.05, 12500.0 to -2.16, 16000.0 to -4.49, 20000.0 to -8.78,
            ),
        ),
        TargetLibraryEntry(
            id = "builtin:df_5128_tilt",
            name = "B&K 5128 Diffuse Field (-1 dB/oct)",
            category = TargetCategory.STANDARD,
            source = TargetSource.BUILTIN,
            brandTitle = "B&K 5128",
            measurer = "Built-in",
            formFactor = TargetFormFactor.ALL,
            rig = "B&K 5128",
            builtInPoints = listOf(
                20.0 to 1.38, 25.0 to 1.09, 31.5 to 0.80, 40.0 to 0.50, 50.0 to 0.23, 63.0 to -0.05,
                80.0 to -0.33, 100.0 to -0.57, 125.0 to -0.79, 160.0 to -1.02, 200.0 to -1.14, 250.0 to -1.21,
                315.0 to -1.21, 400.0 to -1.13, 500.0 to -0.84, 630.0 to -0.23, 800.0 to 0.30, 1000.0 to 0.0,
                1250.0 to 1.26, 1600.0 to 2.72, 2000.0 to 4.86, 2500.0 to 8.67, 3150.0 to 10.36, 4000.0 to 8.11,
                5000.0 to 6.74, 6300.0 to 4.91, 8000.0 to 5.44, 10000.0 to 1.07, 12500.0 to -2.50, 16000.0 to -4.11, 20000.0 to -9.64,
            ),
        ),
        TargetLibraryEntry(
            id = "builtin:oratory1990_ie",
            name = "Oratory1990 In-Ear Target",
            category = TargetCategory.STANDARD,
            source = TargetSource.BUILTIN,
            brandTitle = "Oratory1990",
            measurer = "Oratory1990",
            formFactor = TargetFormFactor.IN_EAR,
            rig = "IEC 711",
            builtInPoints = listOf(
                20.0 to 8.35, 25.0 to 8.30, 31.5 to 8.24, 40.0 to 8.12, 50.0 to 7.96, 63.0 to 7.62,
                80.0 to 7.02, 100.0 to 6.18, 125.0 to 5.03, 160.0 to 3.44, 200.0 to 2.07, 250.0 to 0.91,
                315.0 to 0.10, 400.0 to -0.28, 500.0 to -0.33, 630.0 to -0.31, 800.0 to -0.22, 1000.0 to 0.0,
                1250.0 to 0.32, 1600.0 to 1.80, 2000.0 to 4.15, 2500.0 to 6.55, 3150.0 to 7.68, 4000.0 to 7.39,
                5000.0 to 6.65, 6300.0 to 5.88, 8000.0 to 3.50, 10000.0 to -0.36, 12500.0 to -4.61, 16000.0 to -9.09, 20000.0 to -15.50,
            ),
        ),
        TargetLibraryEntry(
            id = "builtin:oratory1990_optimum_hifi",
            name = "Oratory1990 Optimum HiFi",
            category = TargetCategory.STANDARD,
            source = TargetSource.BUILTIN,
            brandTitle = "Oratory1990",
            measurer = "Oratory1990",
            formFactor = TargetFormFactor.OVER_EAR,
            rig = "GRAS",
            builtInPoints = listOf(
                20.0 to -1.65, 25.0 to -1.42, 31.5 to -1.29, 40.0 to -1.38, 50.0 to -1.57, 63.0 to -1.74,
                80.0 to -1.67, 100.0 to -1.50, 125.0 to -1.43, 160.0 to -1.44, 200.0 to -1.70, 250.0 to -1.69,
                315.0 to -1.35, 400.0 to -1.01, 500.0 to -0.73, 630.0 to -0.37, 800.0 to -0.09, 1000.0 to 0.0,
                1250.0 to 0.84, 1600.0 to 2.71, 2000.0 to 5.25, 2500.0 to 7.40, 3150.0 to 8.40, 4000.0 to 7.89,
                5000.0 to 5.96, 6300.0 to 3.98, 8000.0 to 1.43, 10000.0 to -1.75, 12500.0 to -5.10, 16000.0 to -8.80, 20000.0 to -12.12,
            ),
        ),
        TargetLibraryEntry(
            id = "builtin:flat_zero",
            name = "Flat (0 dB Reference)",
            category = TargetCategory.STANDARD,
            source = TargetSource.BUILTIN,
            brandTitle = "Reference",
            measurer = "Built-in",
            formFactor = TargetFormFactor.ALL,
            builtInPoints = listOf(
                20.0 to 0.0, 50.0 to 0.0, 100.0 to 0.0, 250.0 to 0.0, 500.0 to 0.0,
                1000.0 to 0.0, 2000.0 to 0.0, 4000.0 to 0.0, 8000.0 to 0.0, 16000.0 to 0.0, 20000.0 to 0.0,
            ),
        ),
    )

    /** Additional full-resolution AutoEq reference targets loaded on-demand from GitHub raw CDN. */
    private fun autoEqOnlineReferenceTargets(): List<TargetLibraryEntry> = listOf(
        TargetLibraryEntry(
            id = "autoeq:target:autoeq_ie",
            name = "AutoEq In-Ear Target",
            category = TargetCategory.STANDARD,
            source = TargetSource.AUTOEQ,
            brandTitle = "AutoEq",
            measurer = "AutoEq",
            formFactor = TargetFormFactor.IN_EAR,
            rig = "IEC 711",
            autoEqCsvPath = "targets/AutoEq in-ear.csv",
        ),
        TargetLibraryEntry(
            id = "autoeq:target:harman_ie_2017_2",
            name = "Harman In-Ear 2017-2",
            category = TargetCategory.STANDARD,
            source = TargetSource.AUTOEQ,
            brandTitle = "Harman",
            measurer = "AutoEq",
            formFactor = TargetFormFactor.IN_EAR,
            rig = "IEC 711",
            autoEqCsvPath = "targets/Harman in-ear 2017-2.csv",
        ),
        TargetLibraryEntry(
            id = "autoeq:target:harman_oe_2015",
            name = "Harman Over-Ear 2015",
            category = TargetCategory.STANDARD,
            source = TargetSource.AUTOEQ,
            brandTitle = "Harman",
            measurer = "AutoEq",
            formFactor = TargetFormFactor.OVER_EAR,
            rig = "GRAS",
            autoEqCsvPath = "targets/Harman over-ear 2015.csv",
        ),
        TargetLibraryEntry(
            id = "autoeq:target:harman_oe_2013",
            name = "Harman Over-Ear 2013",
            category = TargetCategory.STANDARD,
            source = TargetSource.AUTOEQ,
            brandTitle = "Harman",
            measurer = "AutoEq",
            formFactor = TargetFormFactor.OVER_EAR,
            rig = "GRAS",
            autoEqCsvPath = "targets/Harman over-ear 2013.csv",
        ),
        TargetLibraryEntry(
            id = "autoeq:target:jm1_treble",
            name = "JM-1 (Harman Treble Filter)",
            category = TargetCategory.STANDARD,
            source = TargetSource.AUTOEQ,
            brandTitle = "B&K 5128",
            measurer = "AutoEq",
            formFactor = TargetFormFactor.IN_EAR,
            rig = "B&K 5128",
            autoEqCsvPath = "targets/JM-1 with Harman treble filter.csv",
        ),
        TargetLibraryEntry(
            id = "autoeq:target:df_5128_flat",
            name = "B&K 5128 Diffuse Field (No Tilt)",
            category = TargetCategory.STANDARD,
            source = TargetSource.AUTOEQ,
            brandTitle = "B&K 5128",
            measurer = "AutoEq",
            formFactor = TargetFormFactor.ALL,
            rig = "B&K 5128",
            autoEqCsvPath = "targets/Diffuse field 5128.csv",
        ),
    )

    fun invalidateLocalizationCache() {
        cachedLocalizedKey = null
        cachedLocalizedCatalog = null
    }

    suspend fun fetchCatalog(
        forceRefresh: Boolean = false,
        activeLocale: Locale? = null,
    ): CatalogResult = withContext(Dispatchers.IO) {
        catalogMutex.withLock {
            val appLanguage = com.reiux.moonpair.prefs.AppPreferences.settings.value.appLanguage
            val effectiveLocale = activeLocale ?: Locale.getDefault()
            val langKey = TargetNameLocalizer.activeTargetLang(appLanguage, effectiveLocale) ?: "zh-Hans"
            if (!forceRefresh) {
                if (cachedLocalizedKey == langKey) {
                    cachedLocalizedCatalog?.takeIf { it.isNotEmpty() }?.let {
                        return@withLock CatalogResult(it, null)
                    }
                }
                cachedRawCatalog?.takeIf { it.isNotEmpty() }?.let { rawList ->
                    val localized = localizeOnlineSubset(rawList, appLanguage, effectiveLocale)
                    cachedLocalizedKey = langKey
                    cachedLocalizedCatalog = localized
                    return@withLock CatalogResult(localized, null)
                }
            }

            val errors = mutableListOf<String>()
            val builtIns = builtInReferenceTargets()
            val (moondropEntries, huihifiEntries, autoEqEntries) = coroutineScope {
                val moondropDeferred = async {
                    try {
                        fetchMoondropOfficial()
                    } catch (t: Throwable) {
                        Log.e(TAG, "Moondrop catalog error", t)
                        synchronized(errors) { errors.add("Moondrop: ${t.javaClass.simpleName}: ${t.message}") }
                        emptyList()
                    }
                }
                val huihifiDeferred = async {
                    try {
                        fetchHuiHiFi()
                    } catch (t: Throwable) {
                        Log.e(TAG, "HuiHiFi catalog error", t)
                        synchronized(errors) { errors.add("HuiHiFi: ${t.javaClass.simpleName}: ${t.message}") }
                        emptyList()
                    }
                }
                val autoEqDeferred = async {
                    try {
                        fetchAutoEqCatalog()
                    } catch (t: Throwable) {
                        Log.e(TAG, "AutoEq catalog error", t)
                        synchronized(errors) { errors.add("AutoEq: ${t.javaClass.simpleName}: ${t.message}") }
                        emptyList()
                    }
                }
                Triple(moondropDeferred.await(), huihifiDeferred.await(), autoEqDeferred.await())
            }
            val onlineCount = moondropEntries.size + huihifiEntries.size + autoEqEntries.size
            val combined = builtIns + moondropEntries + huihifiEntries + autoEqEntries

            Log.i(TAG, "Catalog loaded: ${combined.size} entries (online=$onlineCount, errors=${errors.size})")
            val localized = localizeOnlineSubset(combined, appLanguage, effectiveLocale)
            if (onlineCount > 0) {
                cachedRawCatalog = combined
                cachedLocalizedKey = langKey
                cachedLocalizedCatalog = localized
            }

            CatalogResult(
                entries = localized,
                error = if (onlineCount == 0 && errors.isNotEmpty()) errors.joinToString("\n") else null,
            )
        }
    }

    /**
     * Only runs Chinese-to-English/ZH-Hant normalization on Moondrop + HuiHiFi entries,
     * leaving Built-in & AutoEq English entries untouched (zero unnecessary regex/CPU over 6,800 entries).
     */
    private fun localizeOnlineSubset(
        entries: List<TargetLibraryEntry>,
        appLanguage: com.reiux.moonpair.prefs.AppLanguage,
        effectiveLocale: Locale,
    ): List<TargetLibraryEntry> {
        val needsLocalize = entries.filter { it.source == TargetSource.MOONDROP || it.source == TargetSource.HUIHIFI }
        if (needsLocalize.isEmpty()) return entries
        val localizedById = TargetNameLocalizer.localizeCatalog(needsLocalize, appLanguage, effectiveLocale).associateBy { it.id }
        return entries.map { localizedById[it.id] ?: it }
    }

    private fun fetchMoondropOfficial(): List<TargetLibraryEntry> {
        val raw = httpGet("$MOONDROP_API/api/v1/responselib/allwithtag")
        val arr = JSONObject(raw).optJSONArray("data") ?: return emptyList()
        val out = ArrayList<TargetLibraryEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val uuid = item.optString("uuid")
            val name = item.optString("name").trim()
            val file = item.optString("file").trim()
            if (name.isEmpty() || file.isEmpty()) continue
            val tagsArr = item.optJSONArray("tags")
            val tags = buildSet {
                if (tagsArr != null) {
                    for (t in 0 until tagsArr.length()) {
                        add(tagsArr.optString(t).lowercase())
                    }
                }
            }
            val category = if ("standard" in tags) TargetCategory.STANDARD else TargetCategory.BRAND
            out.add(
                TargetLibraryEntry(
                    id = "md:$uuid",
                    name = name,
                    category = category,
                    source = TargetSource.MOONDROP,
                    filePath = file,
                    brandTitle = if (category == TargetCategory.BRAND) "MOONDROP" else "Standard",
                    measurer = "Moondrop",
                    formFactor = inferFormFactor(name, category),
                    rig = inferRigFromName(name),
                ),
            )
        }
        return out
    }

    private fun fetchHuiHiFi(): List<TargetLibraryEntry> {
        val raw = httpGet("$MOONDROP_API/api/v1/huihifi/freq-response/all")
        val list = JSONObject(raw).optJSONObject("data")?.optJSONArray("list") ?: return emptyList()
        val out = ArrayList<TargetLibraryEntry>(list.length())
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            val uuid = item.optString("uuid")
            val title = item.optString("title").trim()
            val evalUuid = item.optString("evaluationUuid").trim()
            val brandObj = item.optJSONObject("brand")
            val brandTitle = brandObj?.optString("title")?.trim().orEmpty()
            if (title.isEmpty() || evalUuid.isEmpty()) continue
            val isStandard = title.contains("哈曼") ||
                title.contains("Harman", ignoreCase = true) ||
                title.contains("DF", ignoreCase = true) ||
                title.contains("Target", ignoreCase = true) ||
                title.contains("曲线")
            val category = if (isStandard) TargetCategory.STANDARD else TargetCategory.BRAND
            out.add(
                TargetLibraryEntry(
                    id = uuid,
                    name = title,
                    category = category,
                    source = TargetSource.HUIHIFI,
                    evaluationUuid = evalUuid,
                    brandTitle = brandTitle.ifEmpty { "HuiHiFi.com" },
                    measurer = "HuiHiFi",
                    formFactor = inferFormFactor(title, category),
                    rig = inferRigFromName(title),
                ),
            )
        }
        return out
    }

    private fun fetchAutoEqCatalog(): List<TargetLibraryEntry> {
        val indexText = httpGet(AUTOEQ_INDEX_URL)
        return autoEqOnlineReferenceTargets() + parseAutoEqIndex(indexText)
    }

    internal fun parseAutoEqIndex(indexMarkdown: String): List<TargetLibraryEntry> {
        val out = ArrayList<TargetLibraryEntry>(7000)
        for (line in indexMarkdown.lineSequence()) {
            if (!line.startsWith("- [")) continue
            val linkStart = line.indexOf("](./")
            if (linkStart < 0) continue
            val displayName = line.substring(3, linkStart).trim()
            val afterLink = line.substring(linkStart + 4)
            var endIdx = afterLink.indexOf(") by ")
            if (endIdx < 0) endIdx = afterLink.lastIndexOf(')')
            if (endIdx <= 0) continue

            val relPath = afterLink.substring(0, endIdx)
            val rawParts = relPath.split("/")
            if (rawParts.size < 3) continue

            val rawMeasurer = decodeUrlPart(rawParts[0])
            val rawRigForm = decodeUrlPart(rawParts[1])
            val rawModel = decodeUrlPart(rawParts[2])

            // Crinacle raw measurement CSVs are not distributed under AutoEq/measurements/
            if (rawMeasurer.equals("crinacle", ignoreCase = true)) continue

            val (formEnum, formFolder, rigName) = parseRigAndForm(rawRigForm) ?: continue
            val displayMeasurer = normalizeAutoEqMeasurerName(rawMeasurer)

            val primaryMeasurerDir = if (rawMeasurer.equals("Rtings", ignoreCase = true) && rigName.contains("5128")) {
                "rtings"
            } else {
                rawMeasurer
            }
            val primaryCsv = if (rigName.isNotEmpty()) {
                "measurements/$primaryMeasurerDir/data/$formFolder/$rigName/$rawModel.csv"
            } else {
                "measurements/$primaryMeasurerDir/data/$formFolder/$rawModel.csv"
            }
            val fallbackCsv = if (rigName.isNotEmpty()) {
                val altDir = if (primaryMeasurerDir == rawMeasurer) rawMeasurer.lowercase(Locale.ROOT) else rawMeasurer
                "measurements/$altDir/data/$formFolder/$rigName/$rawModel.csv"
            } else {
                null
            }

            val cleanRig = rigName
                .replace("Bruel & Kjaer", "B&K")
                .takeIf { it.isNotEmpty() }

            out.add(
                TargetLibraryEntry(
                    id = "autoeq:$relPath",
                    name = displayName.ifEmpty { rawModel },
                    category = TargetCategory.BRAND,
                    source = TargetSource.AUTOEQ,
                    brandTitle = displayMeasurer,
                    originalName = displayName.ifEmpty { rawModel },
                    measurer = displayMeasurer,
                    formFactor = formEnum,
                    rig = cleanRig,
                    autoEqCsvPath = primaryCsv,
                    autoEqFallbackCsvPath = fallbackCsv,
                ),
            )
        }
        return out
    }

    private fun parseRigAndForm(rawRigForm: String): Triple<TargetFormFactor, String, String>? {
        val trimmed = rawRigForm.trim()
        val pairs = listOf(
            "in-ear" to TargetFormFactor.IN_EAR,
            "over-ear" to TargetFormFactor.OVER_EAR,
            "earbud" to TargetFormFactor.EARBUD,
        )
        for ((suffix, form) in pairs) {
            if (trimmed.equals(suffix, ignoreCase = true)) {
                return Triple(form, suffix, "")
            }
            if (trimmed.endsWith(" $suffix", ignoreCase = true)) {
                val rig = trimmed.dropLast(suffix.length + 1).trim()
                return Triple(form, suffix, rig)
            }
        }
        return null
    }

    private fun normalizeAutoEqMeasurerName(raw: String): String = when (raw.lowercase(Locale.ROOT)) {
        "oratory1990" -> "Oratory1990"
        "rtings" -> "Rtings"
        "headphone.com legacy" -> "Headphone.com"
        else -> raw
    }

    private fun inferFormFactor(name: String, category: TargetCategory): TargetFormFactor {
        val lower = name.lowercase(Locale.ROOT)
        return when {
            lower.contains("over-ear") || lower.contains("on-ear") ||
                lower.contains("cosmo") || lower.contains("para") || lower.contains("skyland") ||
                lower.contains("joker") || lower.contains("horizon") || lower.contains("he6") ||
                lower.contains("edge") || lower.contains("singer") || lower.contains("6.35mm") -> TargetFormFactor.OVER_EAR
            lower.contains("earbud") || lower.contains("u2 ") || lower.startsWith("u2 ") ||
                lower.contains("pill") -> TargetFormFactor.EARBUD
            lower.contains("in-ear") || category == TargetCategory.BRAND -> TargetFormFactor.IN_EAR
            else -> TargetFormFactor.ALL
        }
    }

    private fun inferRigFromName(name: String): String? {
        val lower = name.lowercase(Locale.ROOT)
        return when {
            lower.contains("5128") -> "B&K 5128"
            lower.contains("4128") -> "B&K 4128"
            lower.contains("4195") -> "B&K 4195"
            lower.contains("45ca") -> "GRAS 45CA"
            else -> null
        }
    }

    private fun decodeUrlPart(raw: String): String = try {
        URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
    } catch (_: Throwable) {
        raw.replace("%20", " ")
    }

    private fun encodeUrlPath(path: String): String =
        path.split("/").joinToString("/") { seg ->
            if (seg == ".." || seg == ".") {
                throw IllegalArgumentException("Invalid path segment: $seg")
            }
            URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }

    fun getCachedCurve(id: String): MeasuredCurve? = synchronized(curveCache) {
        curveCache[id]
    }

    suspend fun loadCurveById(
        id: String,
        entries: List<TargetLibraryEntry> = emptyList(),
        activeLocale: Locale? = null,
    ): MeasuredCurve? {
        getCachedCurve(id)?.let { return it }
        val entry = entries.firstOrNull { it.id == id }
            ?: builtInReferenceTargets().firstOrNull { it.id == id }
            ?: fetchCatalog(forceRefresh = false, activeLocale = activeLocale).entries.firstOrNull { it.id == id }
            ?: return null
        return loadCurve(entry)
    }

    suspend fun loadCurve(entry: TargetLibraryEntry): MeasuredCurve? = withContext(Dispatchers.IO) {
        synchronized(curveCache) {
            curveCache[entry.id]?.let { return@withContext it }
        }
        val curve = when (entry.source) {
            TargetSource.BUILTIN -> {
                entry.builtInPoints?.let { normalizeAt1kHz(entry.name, it) }
            }
            TargetSource.MOONDROP -> {
                val path = entry.filePath ?: return@withContext null
                loadCdnTxtCurve(entry.name, path)
            }
            TargetSource.AUTOEQ -> {
                val primary = entry.autoEqCsvPath ?: return@withContext null
                loadAutoEqCsvCurve(entry.name, primary, entry.autoEqFallbackCsvPath)
            }
            TargetSource.HUIHIFI -> {
                val evalUuid = entry.evaluationUuid ?: return@withContext null
                loadHuiHiFiCurve(entry.name, evalUuid)
            }
            TargetSource.LOCAL -> null
        }
        if (curve != null) {
            synchronized(curveCache) {
                curveCache[entry.id] = curve
            }
        }
        curve
    }

    suspend fun loadOriginalModelCurve(modelName: String, cdnPath: String): MeasuredCurve? =
        withContext(Dispatchers.IO) {
            val cacheKey = "orig:$cdnPath"
            synchronized(curveCache) {
                curveCache[cacheKey]?.let { return@withContext it }
            }
            val curve = loadCdnTxtCurve(modelName, cdnPath)
            if (curve != null) {
                synchronized(curveCache) {
                    curveCache[cacheKey] = curve
                }
            }
            curve
        }

    private fun loadCdnTxtCurve(name: String, filePath: String): MeasuredCurve? {
        return try {
            val text = httpGet("$MOONDROP_CDN/${encodeUrlPath(filePath)}")
            parseRewTxt(name, text)
        } catch (t: Throwable) {
            Log.e(TAG, "loadCdnTxtCurve($filePath) failed", t)
            null
        }
    }

    private fun loadAutoEqCsvCurve(name: String, primaryPath: String, fallbackPath: String?): MeasuredCurve? {
        val candidates = listOfNotNull(primaryPath, fallbackPath).distinct()
        for (path in candidates) {
            try {
                val text = httpGet("$AUTOEQ_RAW_BASE/${encodeUrlPath(path)}")
                val parsed = parseRewTxt(name, text)
                if (parsed != null) return parsed
            } catch (t: Throwable) {
                Log.w(TAG, "loadAutoEqCsvCurve($path) skipped: ${t.message}")
            }
        }
        return null
    }

    private fun loadHuiHiFiCurve(name: String, evaluationUuid: String): MeasuredCurve? {
        if (!VALID_UUID_REGEX.matches(evaluationUuid)) {
            Log.w(TAG, "Rejected invalid evaluationUuid: $evaluationUuid")
            return null
        }
        return try {
            val raw = httpGet("$MOONDROP_API/api/v1/huihifi/evaluations/$evaluationUuid/raw-fr")
            val dataList = JSONObject(raw)
                .optJSONObject("data")
                ?.optJSONArray("rawFrDataList")
                ?: return null
            if (dataList.length() == 0) return null
            val dataSet = dataList.optJSONObject(0)?.optJSONArray("dataSet") ?: return null
            val pts = mutableListOf<Pair<Double, Double>>()
            for (i in 0 until dataSet.length()) {
                val pair = dataSet.optJSONArray(i) ?: continue
                if (pair.length() < 2) continue
                val hz = pair.optString(0).toDoubleOrNull() ?: continue
                val spl = pair.optString(1).toDoubleOrNull() ?: continue
                if (hz.isFinite() && spl.isFinite() && hz in 18.0..20500.0 && spl in -200.0..200.0) {
                    pts.add(hz to spl)
                }
            }
            normalizeAt1kHz(name, pts)
        } catch (t: Throwable) {
            Log.e(TAG, "loadHuiHiFiCurve($evaluationUuid) failed", t)
            null
        }
    }

    internal fun parseRewTxt(name: String, text: String): MeasuredCurve? {
        val pts = mutableListOf<Pair<Double, Double>>()
        for (line in text.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("*") || trimmed.startsWith("#")) continue
            val parts = trimmed.split(Regex("[,\\s]+"))
            if (parts.size < 2) continue
            val hz = parts[0].toDoubleOrNull() ?: continue
            val spl = parts[1].toDoubleOrNull() ?: continue
            if (hz.isFinite() && spl.isFinite() && hz in 18.0..20500.0 && spl in -200.0..200.0) {
                pts.add(hz to spl)
            }
        }
        return normalizeAt1kHz(name, pts)
    }

    internal fun normalizeAt1kHz(name: String, rawPoints: List<Pair<Double, Double>>): MeasuredCurve? {
        if (rawPoints.size < 8) return null
        val sorted = rawPoints.sortedBy { it.first }
        val ref1k = sorted.minByOrNull { kotlin.math.abs(it.first - 1000.0) }?.second ?: 0.0
        val normalized = sorted.map { (f, y) -> f to (y - ref1k) }
        val temp = MeasuredCurve(name, normalized)
        val sampled = List(110) { idx ->
            val hz = 20.0 * Math.pow(1000.0, idx / 109.0)
            hz to temp.splAt(hz)
        }
        return MeasuredCurve(name, sampled)
    }

    private fun httpGet(urlStr: String): String {
        var currentUrl = URL(urlStr)
        val allowedHosts = allowedHostFamilyFor(currentUrl.host)
            ?: throw IllegalStateException("Blocked disallowed URL host: ${currentUrl.host}")
        var hops = 0
        while (hops <= MAX_REDIRECT_HOPS) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                currentUrl.host.lowercase(Locale.US) !in allowedHosts
            ) {
                throw IllegalStateException("Blocked disallowed URL host: ${currentUrl.host}")
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json, text/plain, */*")
                setRequestProperty("Accept-Encoding", "gzip")
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android 15; Mobile) MoonPair/1.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    if (hops >= MAX_REDIRECT_HOPS) {
                        throw IllegalStateException("Too many redirects from $urlStr")
                    }
                    val location = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotEmpty() }
                        ?: throw IllegalStateException("Missing Location header for HTTP $code")
                    val nextUrl = URL(currentUrl, location)
                    if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                        nextUrl.host.lowercase(Locale.US) !in allowedHosts
                    ) {
                        throw IllegalStateException("Blocked redirect host: ${nextUrl.host}")
                    }
                    currentUrl = nextUrl
                    hops++
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code from $urlStr")
                }
                val rawStream: InputStream = conn.inputStream
                val stream = if ("gzip".equals(conn.contentEncoding, ignoreCase = true)) {
                    GZIPInputStream(rawStream)
                } else {
                    rawStream
                }
                return stream.use { readStreamBounded(it, MAX_HTTP_BYTES) }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects from $urlStr")
    }

    private fun readStreamBounded(stream: InputStream, maxBytes: Int): String {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Response exceeds $maxBytes bytes")
            }
            baos.write(buf, 0, read)
        }
        return String(baos.toByteArray(), Charsets.UTF_8)
    }
}
