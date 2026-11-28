package com.reiux.moonpair.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class FirmwareUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String,
)

/**
 * Read-only firmware version checker against Moondrop's public OTA metadata catalog.
 *
 * Intentionally read-only: never downloads or flashes firmware images. Alerts the user
 * when a newer official version exists so they can safely install it via Moondrop Link,
 * and translates Chinese release notes on-demand to match the active app language
 * (English or Traditional Chinese; Simplified Chinese is preserved verbatim).
 */
object FirmwareUpdateChecker {
    private const val TAG = "FirmwareUpdateChecker"
    private const val PRODUCTS_API = "https://cdn-service.moondroplab.tech/api/v1/products/all"
    private const val OTA_SEARCH_API = "https://cdn-service.moondroplab.tech/api/v1/related-product-ota/search?productUuid="
    private const val TRANSLATE_API = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=zh-CN&dt=t&tl="
    private const val CATALOG_CACHE_FILE = "products_catalog.json"
    private const val CATALOG_TTL_MS = 24L * 60L * 60L * 1000L
    private const val FAILURE_CACHE_TTL_MS = 60_000L
    private const val MAX_HTTP_BYTES = 1024 * 1024
    private const val MAX_CATALOG_BYTES = 4 * 1024 * 1024
    private const val MAX_REDIRECT_HOPS = 3
    private const val MAX_TRANSLATE_QUERY_CHARS = 1500
    private val VALID_UUID_REGEX = Regex("^[A-Za-z0-9_-]{4,80}$")
    private val ALLOWED_MOONDROP_HOSTS = setOf(
        "cdn-service.moondroplab.tech",
        "cdn.moondroplab.tech",
        "file.moondroplab.tech",
    )
    private val ALLOWED_TRANSLATE_HOSTS = setOf(
        "translate.googleapis.com",
    )

    private data class RemoteOtaEntry(
        val version: String,
        val desc: String,
    )

    /** Non-null wrapper because ConcurrentHashMap rejects null values. */
    private data class CachedOtaResult(
        val entry: RemoteOtaEntry?,
        val cachedAtMs: Long = System.currentTimeMillis(),
    )

    private val otaCache = ConcurrentHashMap<String, CachedOtaResult>()
    private val otaFetchLocks = ConcurrentHashMap<String, Any>()
    private val notifyLock = Any()
    private val translationCache = ConcurrentHashMap<String, String>()
    private val cjkRegex = Regex("[\u4E00-\u9FFF]")
    private val uuidMapLock = Any()
    private val notifyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class CatalogUuidMaps(
        val bt: Map<String, String>,
        val usb: Map<String, String>,
    )

    @Volatile
    private var uuidMaps: CatalogUuidMaps? = null

    fun normalizeModelKey(raw: String): String =
        raw.lowercase()
            .replace("moondrop", "")
            .replace("水月雨", "")
            .replace("Ⅱ", "2")
            .replace("ⅱ", "2")
            .replace("'s", "")
            .replace("earphones", "")
            .replace(Regex("[^a-z0-9.]+"), " ")
            .trim()

    internal fun compactModelKey(raw: String): String =
        normalizeModelKey(raw)
            .replace(Regex("\\bii\\b"), "2")
            .replace(Regex("[^a-z0-9]+"), "")

    /**
     * Parses a version string such as "1.6.0", "v3.5.6", or "V1.35.41-beta" into numeric parts.
     */
    internal fun parseVersionParts(raw: String): List<Int>? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val core = cleaned.takeWhile { it.isDigit() || it == '.' }.trim('.')
        if (core.isEmpty()) return null
        val parts = core.split('.').mapNotNull { it.toIntOrNull() }
        return parts.takeIf { it.isNotEmpty() }
    }

    /**
     * Returns true iff [latest] is strictly newer than [current] using numeric semver comparison.
     */
    fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = parseVersionParts(latest) ?: return false
        val cParts = parseVersionParts(current) ?: return false
        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val lv = lParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (lv != cv) return lv > cv
        }
        return false
    }

    /**
     * Returns true iff [current] is greater than or equal to [minimum] using numeric semver comparison.
     * If either version string cannot be parsed, returns true so unknown firmware strings never falsely hide features.
     */
    fun isVersionAtLeast(current: String, minimum: String): Boolean {
        val cParts = parseVersionParts(current) ?: return true
        val mParts = parseVersionParts(minimum) ?: return true
        val maxLen = maxOf(cParts.size, mParts.size)
        for (i in 0 until maxLen) {
            val cv = cParts.getOrElse(i) { 0 }
            val mv = mParts.getOrElse(i) { 0 }
            if (cv != mv) return cv > mv
        }
        return true
    }

    /**
     * Determines the target translation language for Chinese release notes:
     * - Simplified Chinese (`zh-Hans`, `zh-CN`, `zh-SG`) -> `null` (keep verbatim)
     * - Traditional Chinese (`zh-Hant`, `zh-TW`, `zh-HK`, `zh-MO`) -> `"zh-TW"`
     * - English or other locales -> `"en"`
     */
    internal fun targetLangForLocale(locale: Locale): String? {
        val lang = locale.language.lowercase(Locale.ROOT)
        if (lang == "zh") {
            val script = locale.script.lowercase(Locale.ROOT)
            val country = locale.country.uppercase(Locale.ROOT)
            val isTraditional = script == "hant" || country == "TW" || country == "HK" || country == "MO"
            return if (isTraditional) "zh-TW" else null
        }
        return "en"
    }

    internal fun parseTranslateResponse(rawJson: String): String? {
        // First try Android's org.json.JSONArray (fast native path on device)
        try {
            val root = JSONArray(rawJson)
            val sentences = root.optJSONArray(0)
            if (sentences != null && sentences.length() > 0) {
                val sb = StringBuilder()
                for (i in 0 until sentences.length()) {
                    val seg = sentences.optJSONArray(i) ?: continue
                    val chunk = seg.optString(0)
                    if (!chunk.isNullOrEmpty() && chunk != "null") {
                        sb.append(chunk)
                    }
                }
                val joined = sb.toString().trim()
                if (joined.isNotEmpty()) return joined
            }
        } catch (_: Throwable) {
            // Fall through to pure-Kotlin parser (also runs cleanly in host JVM unit tests)
        }

        // Pure-Kotlin parser for `[[["translated","source",...], ...], ...]`
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[[")) return null
        val sb = StringBuilder()
        var i = 2
        val n = trimmed.length
        while (i < n) {
            while (i < n && (trimmed[i].isWhitespace() || trimmed[i] == ',')) i++
            if (i >= n || trimmed[i] == ']') break
            if (trimmed[i] != '[') break
            i++ // enter sentence array
            while (i < n && trimmed[i].isWhitespace()) i++
            if (i < n && trimmed[i] == '"') {
                i++ // opening quote of translated chunk
                while (i < n && trimmed[i] != '"') {
                    if (trimmed[i] == '\\' && i + 1 < n) {
                        i++
                        when (trimmed[i]) {
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            'u' -> if (i + 4 < n) {
                                val code = trimmed.substring(i + 1, i + 5).toIntOrNull(16)
                                if (code != null) {
                                    sb.append(code.toChar())
                                    i += 4
                                }
                            }
                            else -> sb.append(trimmed[i])
                        }
                    } else {
                        sb.append(trimmed[i])
                    }
                    i++
                }
                if (i < n && trimmed[i] == '"') i++
            }
            // Skip remaining fields of this sentence array until matching ']'
            var depth = 1
            var inStr = false
            while (i < n && depth > 0) {
                val c = trimmed[i]
                if (inStr) {
                    if (c == '\\') i++ else if (c == '"') inStr = false
                } else {
                    when (c) {
                        '"' -> inStr = true
                        '[' -> depth++
                        ']' -> depth--
                    }
                }
                i++
            }
        }
        return sb.toString().trim().takeIf { it.isNotEmpty() }
    }

    private fun translateReleaseNotesIfNeeded(context: Context, notes: String): String {
        val trimmed = notes.trim()
        if (trimmed.isEmpty() || !cjkRegex.containsMatchIn(trimmed)) return trimmed
        val targetLang = when (com.reiux.moonpair.prefs.AppPreferences.settings.value.appLanguage) {
            com.reiux.moonpair.prefs.AppLanguage.CHINESE_SIMPLIFIED -> null
            com.reiux.moonpair.prefs.AppLanguage.CHINESE_TRADITIONAL -> "zh-TW"
            com.reiux.moonpair.prefs.AppLanguage.ENGLISH -> "en"
            com.reiux.moonpair.prefs.AppLanguage.SYSTEM -> {
                val activeLocale = com.reiux.moonpair.prefs.LocaleHelper.resolveActiveLocale(context)
                targetLangForLocale(activeLocale)
            }
        } ?: return trimmed

        val cacheKey = "$targetLang::$trimmed"
        translationCache[cacheKey]?.let { return it }

        return try {
            val queryText = if (trimmed.length > MAX_TRANSLATE_QUERY_CHARS) {
                trimmed.take(MAX_TRANSLATE_QUERY_CHARS)
            } else {
                trimmed
            }
            val encoded = URLEncoder.encode(queryText, "UTF-8")
            val raw = httpGet(
                urlStr = "$TRANSLATE_API$targetLang&q=$encoded",
                allowedHosts = ALLOWED_TRANSLATE_HOSTS,
                timeoutMs = 5000,
            )
            val translated = raw?.let { parseTranslateResponse(it) }
            if (!translated.isNullOrBlank()) {
                translationCache[cacheKey] = translated
                translated
            } else {
                trimmed
            }
        } catch (t: Throwable) {
            Log.w(TAG, "On-demand release-notes translation skipped: ${t.message}")
            trimmed
        }
    }

    fun postDemoNotificationAsync(
        context: Context,
        deviceName: String,
        currentVersion: String?,
        isUsbDevice: Boolean,
    ) {
        if (!com.reiux.moonpair.BuildConfig.DEBUG) return
        val appCtx = context.applicationContext
        val safeName = deviceName.ifBlank { "Space Travel 2" }
        notifyScope.launch {
            try {
                val displayedCurrent = currentVersion?.takeIf { it.isNotBlank() }
                val liveInfo = checkForUpdate(
                    context = appCtx,
                    deviceName = safeName,
                    currentVersion = displayedCurrent ?: "0.0.1",
                    isUsbDevice = isUsbDevice,
                ) ?: checkForUpdate(
                    context = appCtx,
                    deviceName = safeName,
                    currentVersion = "0.0.1",
                    isUsbDevice = isUsbDevice,
                )
                val finalInfo = if (liveInfo != null) {
                    liveInfo.copy(currentVersion = displayedCurrent ?: "1.0.0")
                } else {
                    FirmwareUpdateInfo(
                        currentVersion = displayedCurrent ?: "1.0.0",
                        latestVersion = if (isUsbDevice) "1.5.0" else "1.6.0",
                        releaseNotes = "",
                    )
                }
                com.reiux.moonpair.bluetooth.BluetoothMonitorService.postFirmwareUpdateNotification(
                    context = appCtx,
                    deviceName = safeName,
                    info = finalInfo,
                    deviceKey = "demo_${safeName}_${System.currentTimeMillis()}",
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Demo firmware notification skipped: ${t.message}")
            }
        }
    }

    fun checkAndNotifyAsync(
        context: Context,
        deviceName: String,
        currentVersion: String?,
        isUsbDevice: Boolean,
    ) {
        if (deviceName.isBlank() || currentVersion.isNullOrBlank()) return
        val appCtx = context.applicationContext
        notifyScope.launch {
            try {
                val info = checkForUpdate(
                    context = appCtx,
                    deviceName = deviceName,
                    currentVersion = currentVersion,
                    isUsbDevice = isUsbDevice,
                ) ?: return@launch
                val normalized = normalizeModelKey(deviceName)
                if (normalized.isEmpty()) return@launch
                val bucket = if (isUsbDevice) "usb" else "bt"
                val prefKey = "fw_notified_${bucket}_$normalized"
                val shouldPost = synchronized(notifyLock) {
                    val sp = appCtx.getSharedPreferences("moondrop_device_cache", Context.MODE_PRIVATE)
                    val alreadyNotified = sp.getString(prefKey, null)
                    if (alreadyNotified == info.latestVersion) {
                        false
                    } else {
                        sp.edit().putString(prefKey, info.latestVersion).apply()
                        true
                    }
                }
                if (!shouldPost) return@launch
                com.reiux.moonpair.bluetooth.BluetoothMonitorService.postFirmwareUpdateNotification(
                    context = appCtx,
                    deviceName = deviceName,
                    info = info,
                    deviceKey = "${bucket}_$normalized",
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Background firmware notification skipped: ${t.message}")
            }
        }
    }

    suspend fun hasLiveOtaEntry(
        context: Context,
        deviceName: String,
        isUsbDevice: Boolean = false,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            if (deviceName.isBlank()) return@withContext false
            val key = normalizeModelKey(deviceName)
            if (key.isEmpty()) return@withContext false
            getOrFetchCachedOta(context.applicationContext, key, isUsbDevice) != null
        } catch (_: Throwable) {
            false
        }
    }

    private fun getOrFetchCachedOta(
        appContext: Context,
        normalizedKey: String,
        isUsbDevice: Boolean,
    ): RemoteOtaEntry? {
        val cacheKey = "${if (isUsbDevice) "usb" else "bt"}::$normalizedKey"
        val now = System.currentTimeMillis()
        otaCache[cacheKey]?.let { existing ->
            if (existing.entry != null || now - existing.cachedAtMs < FAILURE_CACHE_TTL_MS) {
                return existing.entry
            }
        }
        val lock = otaFetchLocks.computeIfAbsent(cacheKey) { Any() }
        return synchronized(lock) {
            val nowLocked = System.currentTimeMillis()
            otaCache[cacheKey]?.let { existing ->
                if (existing.entry != null || nowLocked - existing.cachedAtMs < FAILURE_CACHE_TTL_MS) {
                    return@synchronized existing.entry
                }
            }
            val fetched = CachedOtaResult(
                entry = fetchLatestRemoteOta(appContext, normalizedKey, isUsbDevice),
                cachedAtMs = nowLocked,
            )
            otaCache[cacheKey] = fetched
            fetched.entry
        }
    }

    suspend fun checkForUpdate(
        context: Context,
        deviceName: String,
        currentVersion: String?,
        isUsbDevice: Boolean = false,
    ): FirmwareUpdateInfo? = withContext(Dispatchers.IO) {
        try {
            if (deviceName.isBlank() || currentVersion.isNullOrBlank()) return@withContext null
            val key = normalizeModelKey(deviceName)
            if (key.isEmpty()) return@withContext null
            val entry = getOrFetchCachedOta(context.applicationContext, key, isUsbDevice)
                ?: return@withContext null

            if (isNewerVersion(entry.version, currentVersion)) {
                val localizedNotes = translateReleaseNotesIfNeeded(context, entry.desc)
                FirmwareUpdateInfo(
                    currentVersion = currentVersion.trim().removePrefix("v").removePrefix("V"),
                    latestVersion = entry.version.trim().removePrefix("v").removePrefix("V"),
                    releaseNotes = localizedNotes,
                )
            } else {
                null
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Firmware update check failed safely: ${t.message}")
            null
        }
    }

    private val GENERATION_MODIFIER_TOKENS = setOf(
        "2", "3", "4", "ii", "iii", "pro", "ultra", "mini", "plus", "se", "anc", "dsp", "ti", "bp", "sp",
    )

    internal fun resolveUuidFromMap(
        uuids: Map<String, String>,
        normalizedKey: String,
    ): String? {
        if (normalizedKey.isEmpty()) return null
        val compactKey = compactModelKey(normalizedKey)
        uuids[normalizedKey]?.let { return it }
        if (compactKey.isNotEmpty()) {
            uuids[compactKey]?.let { return it }
        }
        val queryTokens = normalizedKey.split(' ').filter { it.isNotEmpty() }.toSet()
        if (queryTokens.isEmpty()) return null
        val queryMods = queryTokens.intersect(GENERATION_MODIFIER_TOKENS)
        return uuids.entries
            .asSequence()
            .filter { (candidate, _) ->
                if (candidate.length < 3) return@filter false
                val candTokens = candidate.split(' ').filter { it.isNotEmpty() }.toSet()
                if (candTokens.isEmpty()) return@filter false
                val candMods = candTokens.intersect(GENERATION_MODIFIER_TOKENS)
                if (candMods != queryMods) return@filter false
                queryTokens.containsAll(candTokens) || candTokens.containsAll(queryTokens)
            }
            .minByOrNull { (candidate, _) -> kotlin.math.abs(candidate.length - normalizedKey.length) }
            ?.value
    }

    private fun fetchLatestRemoteOta(
        context: Context,
        normalizedKey: String,
        isUsbDevice: Boolean,
    ): RemoteOtaEntry? {
        return try {
            val maps = getOrLoadUuidMaps(context)
            val uuids = if (isUsbDevice) maps.usb else maps.bt
            val uuid = resolveUuidFromMap(uuids, normalizedKey) ?: return null

            if (!VALID_UUID_REGEX.matches(uuid)) {
                Log.w(TAG, "Rejected invalid productUuid: $uuid")
                return null
            }
            val encodedUuid = URLEncoder.encode(uuid, "UTF-8")
            val raw = httpGet(
                urlStr = "$OTA_SEARCH_API$encodedUuid",
                allowedHosts = ALLOWED_MOONDROP_HOSTS,
            ) ?: return null
            val arr = JSONObject(raw).optJSONArray("data") ?: return null
            var best: RemoteOtaEntry? = null
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ver = obj.optString("version").trim()
                if (ver.isEmpty() || parseVersionParts(ver) == null) continue
                val desc = obj.optString("desc").trim()
                if (best == null || isNewerVersion(ver, best.version)) {
                    best = RemoteOtaEntry(version = ver, desc = desc)
                }
            }
            best
        } catch (t: Throwable) {
            Log.w(TAG, "Read-only firmware check skipped for '$normalizedKey': ${t.message}")
            null
        }
    }

    private fun getOrLoadUuidMaps(context: Context): CatalogUuidMaps {
        uuidMaps?.let { return it }
        synchronized(uuidMapLock) {
            uuidMaps?.let { return it }
            val localFile = File(context.filesDir, "device_art/$CATALOG_CACHE_FILE")
            val now = System.currentTimeMillis()
            val isFreshLocal = localFile.exists() &&
                localFile.length() in 201L..MAX_CATALOG_BYTES.toLong() &&
                (now - localFile.lastModified()) in 0L..CATALOG_TTL_MS

            var parsedMaps = if (isFreshLocal) {
                try {
                    parseUuidMaps(localFile.readText(Charsets.UTF_8))
                } catch (_: Throwable) {
                    CatalogUuidMaps(emptyMap(), emptyMap())
                }
            } else {
                CatalogUuidMaps(emptyMap(), emptyMap())
            }

            if (parsedMaps.bt.isEmpty() && parsedMaps.usb.isEmpty()) {
                val remoteRaw = try {
                    httpGet(
                        urlStr = PRODUCTS_API,
                        allowedHosts = ALLOWED_MOONDROP_HOSTS,
                        maxBytes = MAX_CATALOG_BYTES,
                    )
                } catch (_: Throwable) {
                    null
                }
                if (!remoteRaw.isNullOrBlank()) {
                    parsedMaps = parseUuidMaps(remoteRaw)
                    if (parsedMaps.bt.isNotEmpty() || parsedMaps.usb.isNotEmpty()) {
                        try {
                            writeFileAtomic(localFile, remoteRaw)
                        } catch (_: Throwable) {
                        }
                    }
                }
            }

            if (parsedMaps.bt.isNotEmpty() || parsedMaps.usb.isNotEmpty()) {
                uuidMaps = parsedMaps
            }
            return parsedMaps
        }
    }

    private fun parseUuidMaps(raw: String): CatalogUuidMaps {
        val btMap = LinkedHashMap<String, String>()
        val usbMap = LinkedHashMap<String, String>()
        return try {
            val arr: JSONArray = JSONObject(raw).optJSONArray("data")
                ?: return CatalogUuidMaps(emptyMap(), emptyMap())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val targetMap = when (obj.optString("type")) {
                    "BT" -> btMap
                    "USB" -> usbMap
                    else -> continue
                }
                val rawModel = obj.optString("model").trim()
                val rawName = obj.optString("name").trim()
                if (rawName.endsWith(" IOS", ignoreCase = true) || rawModel.endsWith(" IOS", ignoreCase = true)) {
                    continue
                }
                val uuid = obj.optString("uuid").trim()
                if (uuid.isEmpty()) continue
                val normModel = normalizeModelKey(rawModel)
                val normName = normalizeModelKey(rawName)
                val compModel = compactModelKey(rawModel)
                val compName = compactModelKey(rawName)
                if (normModel.isNotEmpty()) targetMap.putIfAbsent(normModel, uuid)
                if (normName.isNotEmpty()) targetMap.putIfAbsent(normName, uuid)
                if (compModel.isNotEmpty()) targetMap.putIfAbsent(compModel, uuid)
                if (compName.isNotEmpty()) targetMap.putIfAbsent(compName, uuid)
            }
            CatalogUuidMaps(bt = btMap, usb = usbMap)
        } catch (_: Throwable) {
            CatalogUuidMaps(emptyMap(), emptyMap())
        }
    }

    private fun writeFileAtomic(target: File, content: String) {
        val dir = target.parentFile ?: return
        dir.mkdirs()
        val tmp = File.createTempFile("${target.name}.", ".tmp", dir)
        try {
            tmp.writeText(content, Charsets.UTF_8)
            try {
                Files.move(
                    tmp.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(
                    tmp.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    private fun httpGet(
        urlStr: String,
        allowedHosts: Set<String> = ALLOWED_MOONDROP_HOSTS,
        timeoutMs: Int = 7000,
        maxBytes: Int = MAX_HTTP_BYTES,
    ): String? {
        var currentUrl = URL(urlStr)
        var hops = 0
        while (hops <= MAX_REDIRECT_HOPS) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                currentUrl.host.lowercase(Locale.US) !in allowedHosts
            ) {
                return null
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "Mozilla/5.0")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    if (hops >= MAX_REDIRECT_HOPS) return null
                    val location = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
                    val nextUrl = URL(currentUrl, location)
                    if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                        nextUrl.host.lowercase(Locale.US) !in allowedHosts
                    ) {
                        return null
                    }
                    currentUrl = nextUrl
                    hops++
                    continue
                }
                return if (code in 200..299) {
                    conn.inputStream.use { readStreamBounded(it, maxBytes) }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }
        return null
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
