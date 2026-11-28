package com.reiux.moonpair.network

import android.util.Log
import com.reiux.moonpair.prefs.AppLanguage
import com.reiux.moonpair.prefs.AppPreferences
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Localizes Target Response Library curve & brand names from Moondrop / HuiHiFi catalogs:
 * - In Simplified Chinese: preserves original names (cleaning excess whitespace).
 * - In Traditional Chinese: converts CJK names cleanly to zh-TW via batched on-demand lookup.
 * - In English / other locales: applies an instant offline audiophile normalizer (deduplicating
 *   bilingual aliases & brand prefixes + mapping standard acoustic/ANC/eartip terms), then
 *   batch-translates any remaining CJK fragments on-demand with in-memory caching.
 */
object TargetNameLocalizer {
    private const val TAG = "TargetNameLocalizer"
    private const val TRANSLATE_API = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=zh-CN&dt=t&tl="
    private const val MAX_QUERY_CHARS = 1200
    private const val MAX_HTTP_BYTES = 512 * 1024
    private const val MAX_REDIRECT_HOPS = 3
    private val ALLOWED_HOSTS = setOf("translate.googleapis.com")

    private data class PendingItem(
        val orig: String,
        val sanitized: String,
        val encodedLen: Int,
    )

    private val cjkRegex = Regex("[\u4E00-\u9FFF]")
    private val multiSpaceRegex = Regex("\\s+")
    private val emptyParensRegex = Regex("\\(\\s*\\)")
    private val translateCache = ConcurrentHashMap<String, String>()

    /**
     * Exact bilingual brand replacements (ordered longest-first).
     */
    private val BRAND_MAP_EN: List<Pair<String, String>> = listOf(
        "水月雨 MoonDrop" to "MOONDROP",
        "水月雨MoonDrop" to "MOONDROP",
        "水月雨" to "MOONDROP",
        "UM（UNIQUE MELODY）" to "Unique Melody",
        "UM(UNIQUE MELODY)" to "Unique Melody",
        "宁梵声学 NF Audio" to "NF Audio",
        "软耳声学 Softears" to "Softears",
        "软耳Softears" to "Softears",
        "王者时代 Kinera" to "Kinera",
        "海菲曼 HIFIMAN" to "HIFIMAN",
        "海菲曼 Hifiman" to "HIFIMAN",
        "索尼 SONY" to "SONY",
        "弗西 fosi" to "Fosi Audio",
        "毁HiFi (huihifi.com)" to "HuiHiFi.com",
        "哈曼" to "Harman",
        "宁梵" to "NF Audio",
        "软耳" to "Softears",
        "王者时代" to "Kinera",
        "海菲曼" to "HIFIMAN",
        "索尼" to "SONY",
        "弗西" to "Fosi Audio",
    )

    /**
     * Redundant Chinese model aliases that sit right next to their English name in Moondrop / HuiHiFi catalogs.
     * Pair = (Chinese alias, required English token already present in the string).
     */
    private val REDUNDANT_BILINGUAL_ALIASES: List<Pair<String, String>> = listOf(
        "天空之城" to "skyland",
        "诺特夜行者" to "nott",
        "咏叹调SE" to "aria",
        "咏叹调2" to "aria",
        "金盏菊" to "marigold",
        "大都会" to "cosmo",
        "协奏曲" to "concerto",
        "星野II" to "starfield",
        "日轮II" to "solis",
        "夸克2" to "quark",
        "乐园2" to "para",
        "万华镜" to "garden",
        "竹II" to "chu",
        "竹3" to "chu",
        "原点" to "authentic",
        "兰2" to "lan",
        "小丑" to "joker",
        "和鸣" to "harmon",
        "光束" to "rays",
        "黑剑" to "darksaber",
        "光辉" to "illustrious",
        "终章" to "kadenz",
        "流星" to "meteor",
        "灵魂" to "psyche",
        "行星" to "plant",
        "蝶鱼" to "chrys",
        "兰" to "lan",
        "梅" to "may",
        "菊" to "jiu",
    )

    /**
     * Standard audiophile / measurement / ANC / eartip Chinese terms -> crisp English (ordered longest-first).
     */
    private val AUDIO_TERMS_EN: List<Pair<String, String>> = listOf(
        "少女乐团派对! X 水月雨联名" to "Girls Band Party! Collab",
        "少女乐团派对! x 水月雨联名" to "Girls Band Party! Collab",
        "扩散场人头补偿曲线" to "Diffuse Field Compensation",
        "水平线增设DLC耳罩" to "with DLC Pads",
        "随机附赠小尾巴" to "Bundled Dongle",
        "哈曼听音室曲线" to "Harman Listening Room",
        "水月雨目标曲线" to "MOONDROP Target",
        "灰色记忆海绵套" to "Grey Foam Tips",
        "BK4128复现版本" to "B&K 4128",
        "默认调音模式" to "Default",
        "自适应降噪" to "Adaptive ANC",
        "抗风噪模式" to "Wind Reduction",
        "透明白柱套" to "Clear Silicone Tips",
        "灰色黑柱套" to "Grey Silicone Tips",
        "记忆海绵套" to "Foam Tips",
        "高增益模式" to "High Gain",
        "低增益模式" to "Low Gain",
        "洛天依联名" to "Luo Tianyi Ed.",
        "6.35mm接口" to "6.35mm",
        "（REF版）" to "(REF)",
        "(REF版)" to "(REF)",
        "（POP版）" to "(POP)",
        "(POP版)" to "(POP)",
        "哈曼曲线" to "Harman Target",
        "基础降噪" to "ANC",
        "通透模式" to "Transparency",
        "关闭模式" to "Normal",
        "蓝牙模式" to "Bluetooth Mode",
        "USB模式" to "USB Mode",
        "原始频响" to "Original FR",
        "dsp默认" to "DSP Default",
        "DSP默认" to "DSP Default",
        "半透明套" to "Translucent Tips",
        "复现版本" to "Reproduced",
        "一致性R" to "Right Ch.",
        "一致性L" to "Left Ch.",
        "海绵套" to "Foam Tips",
        "清泉套" to "Spring Tips",
        "均衡套" to "Balanced Tips",
        "低频套" to "Bass Tips",
        "高频套" to "Treble Tips",
        "复测版" to "Retest",
        "复刻版" to "Remastered",
        "联名" to "Collab",
        "左耳" to "Left Ch.",
        "右耳" to "Right Ch.",
        "和鸣" to "Harmon",
        "哈曼" to "Harman",
    )

    internal fun activeTargetLang(
        appLanguage: AppLanguage = AppPreferences.settings.value.appLanguage,
        systemLocale: Locale = Locale.getDefault(),
    ): String? = when (appLanguage) {
        AppLanguage.CHINESE_SIMPLIFIED -> null
        AppLanguage.CHINESE_TRADITIONAL -> "zh-TW"
        AppLanguage.ENGLISH -> "en"
        AppLanguage.SYSTEM -> FirmwareUpdateChecker.targetLangForLocale(systemLocale)
    }

    internal fun localizeBrandOfflineEn(rawBrand: String?): String? {
        val trimmed = rawBrand?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        var s = trimmed
        for ((zh, en) in BRAND_MAP_EN) {
            if (s.equals(zh, ignoreCase = true)) return en
            s = s.replace(zh, en)
        }
        s = s.replace("（", "(").replace("）", ")")
        s = multiSpaceRegex.replace(s, " ").trim()
        return when (s.lowercase(Locale.ROOT)) {
            "epz" -> "EPZ"
            "cvj" -> "CVJ"
            "moondrop" -> "MOONDROP"
            else -> s
        }
    }

    internal fun localizeNameOfflineEn(rawName: String, rawBrand: String? = null): String {
        var s = rawName
            .replace('\t', ' ')
            .replace("Ⅱ", "II")
            .replace("ⅱ", "II")
            .replace("（", "(")
            .replace("）", ")")
            .trim()

        // 1. Strip HuiHiFi duplicated leading brand prefix when brand is prepended verbatim
        if (!rawBrand.isNullOrBlank()) {
            val normBrand = rawBrand.replace("（", "(").replace("）", ")").trim()
            if (s.startsWith("$normBrand ", ignoreCase = true)) {
                s = s.removePrefix(s.substring(0, normBrand.length)).trim()
            }
        }

        // 2. Replace standard audiophile / ANC / eartip terms first (longest-first, e.g. "哈曼曲线" before "哈曼")
        for ((zh, en) in AUDIO_TERMS_EN) {
            if (s.contains(zh)) {
                s = s.replace(zh, " $en ")
            }
        }

        // 3. Remove redundant Chinese model aliases when the English model name is already present
        val lowerForAlias = s.lowercase(Locale.ROOT)
        for ((zhAlias, enMarker) in REDUNDANT_BILINGUAL_ALIASES) {
            if (lowerForAlias.contains(enMarker) && s.contains(zhAlias)) {
                s = s.replace(zhAlias, " ")
            }
        }

        // 4. Replace remaining bilingual brands inside the title
        for ((zh, en) in BRAND_MAP_EN) {
            s = s.replace(zh, " $en ")
        }

        // 5. Collapse whitespace, clean punctuation, and deduplicate repeated leading words (e.g. "Harman Harman", "B&K B&K")
        s = multiSpaceRegex.replace(s, " ").trim()
        s = s.replace("( ", "(").replace(" )", ")")
        s = emptyParensRegex.replace(s, "")
        s = multiSpaceRegex.replace(s, " ").trim()
        s = deduplicateLeadingTokens(s)

        // Avoid "VDSF Target Response (MOONDROP Target)" redundancy or "Harman Harman Listening Room"
        s = s.replace("Harman Harman", "Harman", ignoreCase = true)
        s = s.replace("MOONDROP MOONDROP", "MOONDROP", ignoreCase = true)
        s = s.replace("HIFIMAN Hifiman", "HIFIMAN")
        s = s.replace("HIFIMAN HIFIMAN", "HIFIMAN")
        s = s.replace("Hifiman", "HIFIMAN")
        s = s.replace("Softears Softears", "Softears", ignoreCase = true)
        s = s.replace("SONY SONY", "SONY", ignoreCase = true)
        s = s.replace("Fosi Audio FOSI", "Fosi Audio")
        s = s.replace("Fosi Audio Fosi Audio", "Fosi Audio", ignoreCase = true)
        s = s.replace("NF Audio NF Audio", "NF Audio", ignoreCase = true)
        s = s.replace("Kinera Kinera", "Kinera", ignoreCase = true)
        s = s.replace("Unique Melody UM", "Unique Melody")
        s = s.replace("LAN II_ref", "LAN II")
        s = s.replace("LAN II_pop", "LAN II")
        s = s.replace("HORIZON&DLC", "HORIZON")
        s = s.replace("(REF) (REF)", "(REF)")
        s = s.replace("(POP) (POP)", "(POP)")
        s = s.replace("Remastered Remastered", "Remastered", ignoreCase = true)
        s = s.replace("in-ear", "In-Ear")
        s = s.replace("over-ear", "Over-Ear")
        s = s.replace("the garden", "The Garden")
        s = s.replace(Regex("([A-Za-z0-9])\\("), "$1 (")
        s = multiSpaceRegex.replace(s, " ").trim()

        return s.ifEmpty { rawName.trim() }
    }

    private fun deduplicateLeadingTokens(input: String): String {
        val tokens = input.split(" ").filter { it.isNotEmpty() }
        if (tokens.size < 2) return input
        var start = 0
        while (start + 1 < tokens.size && tokens[start].equals(tokens[start + 1], ignoreCase = true)) {
            start++
        }
        return tokens.subList(start, tokens.size).joinToString(" ")
    }

    fun localizeCatalog(
        entries: List<TargetLibraryEntry>,
        appLanguage: AppLanguage = AppPreferences.settings.value.appLanguage,
        systemLocale: Locale = Locale.getDefault(),
    ): List<TargetLibraryEntry> {
        val targetLang = activeTargetLang(appLanguage, systemLocale)
            ?: return entries.map { entry ->
                entry.copy(name = multiSpaceRegex.replace(entry.name.replace('\t', ' '), " ").trim())
            }

        if (targetLang == "en") {
            val offlinePass = entries.map { entry ->
                val cleanBrand = localizeBrandOfflineEn(entry.brandTitle)
                val cleanName = localizeNameOfflineEn(entry.name, entry.brandTitle)
                entry.copy(
                    name = cleanName,
                    brandTitle = cleanBrand,
                    originalName = entry.originalName,
                )
            }
            return batchTranslateRemainingCjk(offlinePass, "en")
        }

        // Traditional Chinese (zh-TW): batch-convert any Simplified Chinese names
        return batchTranslateRemainingCjk(entries, targetLang)
    }

    private fun batchTranslateRemainingCjk(
        entries: List<TargetLibraryEntry>,
        targetLang: String,
    ): List<TargetLibraryEntry> {
        val uniquePending = LinkedHashSet<String>()
        for (e in entries) {
            if (cjkRegex.containsMatchIn(e.name)) {
                val key = "$targetLang::${e.name}"
                if (!translateCache.containsKey(key)) uniquePending.add(e.name)
            }
            val b = e.brandTitle
            if (!b.isNullOrBlank() && cjkRegex.containsMatchIn(b)) {
                val key = "$targetLang::$b"
                if (!translateCache.containsKey(key)) uniquePending.add(b)
            }
        }

        if (uniquePending.isNotEmpty()) {
            val pendingItems = uniquePending.map { orig ->
                val sanitized = sanitizeForTranslate(orig)
                val encodedLen = URLEncoder.encode(sanitized, "UTF-8").length
                PendingItem(orig = orig, sanitized = sanitized, encodedLen = encodedLen)
            }
            val batches = mutableListOf<List<PendingItem>>()
            var currentBatch = mutableListOf<PendingItem>()
            var currentEncodedLen = 0
            for (item in pendingItems) {
                val sepLen = if (currentBatch.isEmpty()) 0 else 3
                if (currentBatch.isNotEmpty() &&
                    (currentBatch.size >= 15 || currentEncodedLen + sepLen + item.encodedLen > MAX_QUERY_CHARS)
                ) {
                    batches.add(currentBatch)
                    currentBatch = mutableListOf()
                    currentEncodedLen = 0
                }
                currentBatch.add(item)
                currentEncodedLen += (if (currentBatch.size == 1) 0 else 3) + item.encodedLen
            }
            if (currentBatch.isNotEmpty()) {
                batches.add(currentBatch)
            }

            // Translate in compact batches so we only make 1-2 lightweight HTTP requests total
            batches.forEach { chunk ->
                try {
                    val joined = chunk.joinToString("\n") { it.sanitized }
                    val encoded = URLEncoder.encode(joined, "UTF-8")
                    val raw = httpGet("$TRANSLATE_API$targetLang&q=$encoded", timeoutMs = 5000)
                    val translated = raw?.let { FirmwareUpdateChecker.parseTranslateResponse(it) }
                    if (!translated.isNullOrBlank()) {
                        val lines = translated.split("\n").map { it.trim() }
                        if (lines.size == chunk.size) {
                            chunk.indices.forEach { idx ->
                                val outLine = lines[idx]
                                if (outLine.isNotEmpty()) {
                                    translateCache["$targetLang::${chunk[idx].orig}"] = outLine
                                }
                            }
                        } else {
                            // Line-count mismatch fallback: translate individually for this small chunk
                            chunk.forEach { single ->
                                translateSingle(single.sanitized, targetLang)?.let {
                                    translateCache["$targetLang::${single.orig}"] = it
                                }
                            }
                        }
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Batch translation skipped cleanly: ${t.message}")
                }
            }
        }

        return entries.map { e ->
            val localizedName = if (cjkRegex.containsMatchIn(e.name)) {
                translateCache["$targetLang::${e.name}"] ?: e.name
            } else {
                e.name
            }
            val localizedBrand = e.brandTitle?.let { b ->
                if (cjkRegex.containsMatchIn(b)) translateCache["$targetLang::$b"] ?: b else b
            }
            e.copy(name = localizedName, brandTitle = localizedBrand)
        }
    }

    private fun sanitizeForTranslate(text: String): String {
        var clean = text.replace('\r', ' ').replace('\n', ' ')
        while (clean.isNotEmpty() && URLEncoder.encode(clean, "UTF-8").length > MAX_QUERY_CHARS) {
            clean = clean.dropLast((clean.length / 4).coerceAtLeast(1))
        }
        return clean
    }

    private fun translateSingle(text: String, targetLang: String): String? {
        return try {
            val sanitized = sanitizeForTranslate(text)
            if (sanitized.isBlank()) return null
            val encoded = URLEncoder.encode(sanitized, "UTF-8")
            val raw = httpGet("$TRANSLATE_API$targetLang&q=$encoded", timeoutMs = 4000)
            raw?.let { FirmwareUpdateChecker.parseTranslateResponse(it) }?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun httpGet(urlStr: String, timeoutMs: Int): String? {
        var currentUrl = URL(urlStr)
        var hops = 0
        while (hops <= MAX_REDIRECT_HOPS) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                currentUrl.host.lowercase(Locale.US) !in ALLOWED_HOSTS
            ) {
                return null
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    if (hops >= MAX_REDIRECT_HOPS) return null
                    val location = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
                    val nextUrl = URL(currentUrl, location)
                    if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                        nextUrl.host.lowercase(Locale.US) !in ALLOWED_HOSTS
                    ) {
                        return null
                    }
                    currentUrl = nextUrl
                    hops++
                    continue
                }
                return if (code in 200..299) {
                    conn.inputStream.use { readStreamBounded(it, MAX_HTTP_BYTES) }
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
