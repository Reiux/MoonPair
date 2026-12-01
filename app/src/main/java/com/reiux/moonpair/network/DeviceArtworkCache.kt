package com.reiux.moonpair.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.Log
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.bluetooth.BluetoothMonitorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.zip.GZIPInputStream

/**
 * On-device runtime fetcher & persistent disk cache for earbud product artwork.
 *
 * Keeps the repository and APK free of third-party product photos:
 * - First time a model connects while online, resolves its transparent PNG (`bannerImgT`)
 *   from Moondrop's public products catalog and caches it permanently in `files/device_art/`.
 * - Every launch thereafter loads instantly from local disk, even completely offline.
 */
object DeviceArtworkCache {
    private const val TAG = "DeviceArtworkCache"
    private const val PRODUCTS_API = "https://cdn-service.moondroplab.tech/api/v1/products/all"
    private const val CDN_BASE = "https://cdn.moondroplab.tech"
    private const val ART_DIR = "device_art"
    private const val ART_VERSION_FILE = ".art_version"
    private const val CURRENT_ART_VERSION = 17
    private const val CATALOG_CACHE_FILE = "products_catalog.json"
    private const val CATALOG_TTL_MS = 24L * 60L * 60L * 1000L
    private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024
    private const val MAX_CATALOG_BYTES = 4 * 1024 * 1024
    private const val MAX_ARTWORK_DIM = 1500
    private val ALLOWED_ARTWORK_HOSTS = setOf(
        "cdn.moondroplab.tech",
        "cdn-service.moondroplab.tech",
    )

    @Volatile
    private var artDirInitialized = false

    private data class ProductArtEntry(
        val rawName: String,
        val normalizedName: String,
        val bannerImgT: String,
        val bannerImgLT: String,
        val bannerImgRT: String,
        val squareBannerImg: String,
        val dayFallback: String,
        val nightPath: String,
        val caseNightPath: String,
    )

    private val memoryCache = ConcurrentHashMap<String, Bitmap>()
    private val caseMemoryCache = ConcurrentHashMap<String, Bitmap>()
    private val leftMemoryCache = ConcurrentHashMap<String, Bitmap>()
    private val rightMemoryCache = ConcurrentHashMap<String, Bitmap>()
    private val st2BlackCache = ConcurrentHashMap<Int, Bitmap>()
    private val st1WhiteCache = ConcurrentHashMap<Int, Bitmap>()
    private val mocaGreyCache = ConcurrentHashMap<Int, Bitmap>()
    private val edgeGreyCache = ConcurrentHashMap<Int, Bitmap>()
    private val edge2ColorCache = ConcurrentHashMap<Int, Bitmap>()
    private val singerWhiteCache = ConcurrentHashMap<Int, Bitmap>()
    private val pillColorCache = ConcurrentHashMap<Int, Bitmap>()
    private val nekocakeBlackCache = ConcurrentHashMap<Int, Bitmap>()

    fun isStandardSpaceTravel2(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return n.contains("space travel 2") && !n.contains("ultra") && !n.contains("pandaer")
    }

    fun isStandardSpaceTravel1(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return n.contains("space travel") && !n.contains("2") && !n.contains("ultra") && !n.contains("pandaer")
    }

    /**
     * Clean-room procedural White + Orange + Black-Eartip Space Travel (1st gen) render generated
     * dynamically from the cached Black Space Travel studio PNG (works on both dual-earbud and
     * individual Left/Right bitmaps): maps the matte black stem & bulb to satin ivory-white while
     * preserving the authentic matte-black silicone eartips, vibrant orange stem typography,
     * slate-grey micro-digits/dots, and dark acoustic vents.
     */
    fun getSpaceTravel1WhiteBitmap(src: Bitmap): Bitmap {
        val cacheKey = System.identityHashCode(src)
        st1WhiteCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 32 || h < 32) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        var minY = h
        var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (((pixels[row + x] ushr 24) and 0xFF) > 20) {
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    break
                }
            }
        }
        if (maxY <= minY + 16) return src
        val spanY = (maxY - minY).toFloat()

        // Locate contiguous earbud horizontal spans (1 for single bud, 2 for dual buds)
        val spans = mutableListOf<Pair<Int, Int>>()
        var inSpan = false
        var spanStart = 0
        for (x in 0 until w) {
            var hasOpaque = false
            for (y in minY..maxY) {
                if (((pixels[y * w + x] ushr 24) and 0xFF) > 20) {
                    hasOpaque = true
                    break
                }
            }
            if (hasOpaque && !inSpan) {
                spanStart = x
                inSpan = true
            } else if (!hasOpaque && inSpan) {
                if (x - spanStart > 20) spans.add(spanStart to (x - 1))
                inSpan = false
            }
        }
        if (inSpan && w - spanStart > 20) spans.add(spanStart to (w - 1))

        data class BudGeom(val bx0: Int, val bx1: Int, val sx0: Int, val sx1: Int, val tipOnLeft: Boolean)
        val yStemLo = (minY + spanY * 0.70f).toInt().coerceIn(minY, maxY)
        val yStemHi = (minY + spanY * 0.92f).toInt().coerceIn(yStemLo, maxY)
        val budGeoms = spans.map { (bx0, bx1) ->
            var sx0 = bx1
            var sx1 = bx0
            for (y in yStemLo..yStemHi) {
                val row = y * w
                for (x in bx0..bx1) {
                    if (((pixels[row + x] ushr 24) and 0xFF) > 180) {
                        if (x < sx0) sx0 = x
                        if (x > sx1) sx1 = x
                    }
                }
            }
            val tipOnLeft = (sx0 - bx0) > (bx1 - sx1)
            BudGeom(bx0, bx1, sx0, sx1, tipOnLeft)
        }

        for (y in 0 until h) {
            val row = y * w
            val v = ((y - minY) / spanY).coerceIn(0f, 1f)
            // Sample clean unprinted stem-margin luminance on this scanline so erasing Black ST1
            // stem graphics blends seamlessly across the white stem face
            val stemMargins = budGeoms.map { g0 ->
                val sw = (g0.sx1 - g0.sx0).coerceAtLeast(1)
                val pad = maxOf(5, (sw * 0.14f).toInt())
                val pL = pixels[row + (g0.sx0 + pad).coerceIn(0, w - 1)]
                val pR = pixels[row + (g0.sx1 - pad).coerceIn(0, w - 1)]
                val lumL = 0.299f * ((pL ushr 16) and 0xFF) + 0.587f * ((pL ushr 8) and 0xFF) + 0.114f * (pL and 0xFF)
                val lumR = 0.299f * ((pR ushr 16) and 0xFF) + 0.587f * ((pR ushr 8) and 0xFF) + 0.114f * (pR and 0xFF)
                lumL to lumR
            }

            for (x in 0 until w) {
                val i = row + x
                val p = pixels[i]
                val a = (p ushr 24) and 0xFF
                if (a == 0) continue
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF

                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                var inStem = false
                var tTip = 0f
                var eraseLum = lum
                var tPinhole = 0f

                for (idx in budGeoms.indices) {
                    val g0 = budGeoms[idx]
                    if (x in g0.bx0..g0.bx1) {
                        if (x in (g0.sx0 - 1)..(g0.sx1 + 1)) {
                            inStem = true
                            val stemFx = (x - g0.sx0) / (g0.sx1 - g0.sx0).coerceAtLeast(1).toFloat()
                            if (v in 0.05f..0.77f && stemFx in 0.15f..0.85f) {
                                val (lumL, lumR) = stemMargins[idx]
                                val tInterp = ((stemFx - 0.15f) / 0.70f).coerceIn(0f, 1f)
                                eraseLum = lumL * (1f - tInterp) + lumR * tInterp
                            }
                            if (v > 0.78f && stemFx in 0.38f..0.62f && lum < 32f) {
                                tPinhole = ((32f - lum) / 14f).coerceIn(0f, 1f)
                            }
                        } else if (v > 0.16f) {
                            val fOut = when {
                                g0.tipOnLeft && x < g0.sx0 -> (x - g0.bx0) / (g0.sx0 - g0.bx0).coerceAtLeast(1).toFloat()
                                !g0.tipOnLeft && x > g0.sx1 -> (g0.bx1 - x) / (g0.bx1 - g0.sx1).coerceAtLeast(1).toFloat()
                                else -> -1f
                            }
                            if (fOut >= 0f) {
                                val dx = fOut - 0.96f
                                val dy = (v - 0.27f) / 0.255f
                                val rx = dx * 0.92f + dy * 0.26f
                                val ry = -dx * 0.26f + dy * 0.92f
                                val dist = (rx / 0.61f) * (rx / 0.61f) + (ry / 0.90f) * (ry / 0.90f)
                                tTip = ((dist - 0.96f) / 0.12f).coerceIn(0f, 1f)
                            }
                        }
                        break
                    }
                }

                val tVent = if (!inStem && v < 0.25f) ((13f - lum) / 7f).coerceIn(0f, 1f) else 0f
                val useLum = if (inStem) eraseLum else lum
                val norm = ((useLum - 10f) / 105f).coerceIn(0f, 1f)
                val whiteL = if (inStem) {
                    188f + Math.pow(norm.toDouble(), 0.75).toFloat() * 56f
                } else {
                    160f + Math.pow(norm.toDouble(), 0.72).toFloat() * 86f
                }
                var wR = whiteL.coerceAtMost(255f)
                var wG = (whiteL * 0.996f).coerceAtMost(255f)
                var wB = (whiteL * 0.986f).coerceAtMost(255f)

                if (tPinhole > 0f) {
                    val d = tPinhole * 0.82f
                    wR = wR * (1f - d) + 28f * d
                    wG = wG * (1f - d) + 28f * d
                    wB = wB * (1f - d) + 30f * d
                }

                val tKeepDark = maxOf(tTip, tVent)
                val outR = (wR * (1f - tKeepDark) + r * tKeepDark).toInt().coerceIn(0, 255)
                val outG = (wG * (1f - tKeepDark) + g * tKeepDark).toInt().coerceIn(0, 255)
                val outB = (wB * (1f - tKeepDark) + b * tKeepDark).toInt().coerceIn(0, 255)
                pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)

        // Draw authentic White Space Travel (1st gen) stem artwork:
        // - Left stem: vertical "SPACE TRAVEL" (orange 'S', slate-grey "PACE TRAVEL") + 2 orange slashes + grey triangle
        // - Right stem: 11 diagonal orange slashes + 1 grey slash + grey triangle
        val canvas = Canvas(out)
        val orangeColor = 0xF2E8762C.toInt()
        val greyColor = 0xEB82858A.toInt()
        val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val slashPath = Path()

        fun drawSlash(cx: Float, cy: Float, halfW: Float, thickness: Float, slant: Float, color: Int) {
            shapePaint.color = color
            slashPath.reset()
            slashPath.moveTo(cx - halfW, cy + slant - thickness * 0.5f)
            slashPath.lineTo(cx + halfW, cy - slant - thickness * 0.5f)
            slashPath.lineTo(cx + halfW, cy - slant + thickness * 0.5f)
            slashPath.lineTo(cx - halfW, cy + slant + thickness * 0.5f)
            slashPath.close()
            canvas.drawPath(slashPath, shapePaint)
        }

        fun drawTriangle(cx: Float, cy: Float, halfW: Float, slant: Float, triH: Float) {
            // Exact right-angled diagonal wedge (◢) whose top hypotenuse matches the '/' stripe angle
            shapePaint.color = greyColor
            slashPath.reset()
            val hDrop = maxOf(slant * 2f, triH * 0.95f)
            slashPath.moveTo(cx - halfW, cy + hDrop * 0.5f)
            slashPath.lineTo(cx + halfW, cy - hDrop * 0.5f)
            slashPath.lineTo(cx + halfW, cy + hDrop * 0.5f)
            slashPath.close()
            canvas.drawPath(slashPath, shapePaint)
        }

        for (g0 in budGeoms) {
            val cx = (g0.sx0 + g0.sx1) * 0.5f
            val sw = (g0.sx1 - g0.sx0).coerceAtLeast(1).toFloat()
            val halfW = sw * 0.27f
            val slant = sw * 0.11f
            val thick = maxOf(2.4f, spanY * 0.0175f)

            if (!g0.tipOnLeft) {
                // Right stem: 11 bold orange diagonal slashes + 1 grey slash + matching grey diagonal wedge
                val yStart = minY + spanY * 0.115f
                val yEnd = minY + spanY * 0.565f
                val step = (yEnd - yStart) / 11f
                for (k in 0 until 11) {
                    drawSlash(cx, yStart + k * step, halfW, thick, slant, orangeColor)
                }
                val cyGrey = yStart + 11f * step
                drawSlash(cx, cyGrey, halfW, thick, slant, greyColor)
                drawTriangle(cx, cyGrey + step * 0.95f, halfW, slant, step)
            } else {
                // Left stem: rotated vertical "SPACE TRAVEL" (crisp orange 'S', grey "PACE TRAVEL") + 2 bold orange slashes + matching grey diagonal wedge
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textSize = (sw * 0.30f).coerceIn(8f, 36f)
                    letterSpacing = 0.08f
                }
                val fullText = "SPACE TRAVEL"
                val availLen = spanY * 0.42f
                val rawWidth = textPaint.measureText(fullText).coerceAtLeast(1f)
                if (rawWidth > availLen) {
                    textPaint.textSize *= (availLen / rawWidth)
                }
                val sWidth = textPaint.measureText("S")
                val totalWidth = textPaint.measureText(fullText)
                val yTextStart = minY + spanY * 0.11f + (availLen - totalWidth).coerceAtLeast(0f) * 0.5f
                val fm = textPaint.fontMetrics
                val baselineShift = -(fm.ascent + fm.descent) * 0.5f

                canvas.save()
                canvas.translate(cx, yTextStart)
                canvas.rotate(90f)
                textPaint.color = orangeColor
                canvas.drawText("S", 0f, baselineShift, textPaint)
                textPaint.color = greyColor
                canvas.drawText("PACE TRAVEL", sWidth, baselineShift, textPaint)
                canvas.restore()

                val sStep = spanY * 0.040f
                val sy0 = minY + spanY * 0.565f
                drawSlash(cx, sy0, halfW, thick, slant, orangeColor)
                drawSlash(cx, sy0 + sStep, halfW, thick, slant, orangeColor)
                drawTriangle(cx, sy0 + sStep * 1.95f, halfW, slant, sStep)
            }
        }

        st1WhiteCache[cacheKey] = out
        return out
    }

    fun isStandardMoca(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return n.contains("moca") && !n.contains("komet") && !n.contains("163")
    }

    fun isEdge2(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return n.contains("edge 2") || n.contains("edge2")
    }

    fun isStandardEdge(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return (n == "edge" || n.contains("moondrop edge")) && !isEdge2(deviceName)
    }

    fun isStandardSinger(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return n.contains("singer")
    }

    fun isStandardPill(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return n.contains("pill") &&
            !n.contains("pandaer") &&
            !n.contains("hitori") &&
            !n.contains("ryo") &&
            !n.contains("kita") &&
            !n.contains("nijika")
    }

    fun isStandardNekocake(deviceName: String): Boolean {
        val n = normalizeName(deviceName)
        return n.contains("nekocake") && !n.contains("acht") && !n.contains("qbz") && !n.contains("191")
    }

    /**
     * Clean-room procedural Matte Carbon-Black Kuroneko MOONDROP NEKOCAKE render generated
     * dynamically from the cached White Nekocake studio PNG (works on both dual-earbud and
     * single Left/Right bitmaps): transforms the white housing & eartips to matte carbon-black,
     * preserves the cursive 'Moondrop' script in antique metallic gold, cleanly erases the
     * orange cat face via stem-margin sampling, and draws the authentic Kuroneko triple gold
     * cat-claw scratches.
     */
    fun getNekocakeBlackBitmap(src: Bitmap): Bitmap {
        val cacheKey = System.identityHashCode(src)
        nekocakeBlackCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 32 || h < 32) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        var minY = h
        var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (((pixels[row + x] ushr 24) and 0xFF) > 20) {
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    break
                }
            }
        }
        if (maxY <= minY + 16) return src
        val spanY = (maxY - minY).toFloat()

        val spans = mutableListOf<Pair<Int, Int>>()
        var inSpan = false
        var spanStart = 0
        for (x in 0 until w) {
            var hasOpaque = false
            for (y in minY..maxY) {
                if (((pixels[y * w + x] ushr 24) and 0xFF) > 20) {
                    hasOpaque = true
                    break
                }
            }
            if (hasOpaque && !inSpan) {
                spanStart = x
                inSpan = true
            } else if (!hasOpaque && inSpan) {
                if (x - spanStart > 20) spans.add(spanStart to (x - 1))
                inSpan = false
            }
        }
        if (inSpan && w - spanStart > 20) spans.add(spanStart to (w - 1))

        data class NekoGeom(val bx0: Int, val bx1: Int, val sx0: Int, val sx1: Int)
        val yStemLo = (minY + spanY * 0.72f).toInt().coerceIn(minY, maxY)
        val yStemHi = (minY + spanY * 0.94f).toInt().coerceIn(yStemLo, maxY)
        val budGeoms = spans.map { (bx0, bx1) ->
            var sx0 = bx1
            var sx1 = bx0
            for (y in yStemLo..yStemHi) {
                val row = y * w
                for (x in bx0..bx1) {
                    if (((pixels[row + x] ushr 24) and 0xFF) > 180) {
                        if (x < sx0) sx0 = x
                        if (x > sx1) sx1 = x
                    }
                }
            }
            NekoGeom(bx0, bx1, sx0, sx1)
        }

        for (y in 0 until h) {
            val row = y * w
            val v = ((y - minY) / spanY).coerceIn(0f, 1f)
            val stemMargins = budGeoms.map { g0 ->
                val sw = (g0.sx1 - g0.sx0).coerceAtLeast(1)
                val pad = maxOf(4, (sw * 0.12f).toInt())
                val pL = pixels[row + (g0.sx0 + pad).coerceIn(0, w - 1)]
                val pR = pixels[row + (g0.sx1 - pad).coerceIn(0, w - 1)]
                val lumL = 0.299f * ((pL ushr 16) and 0xFF) + 0.587f * ((pL ushr 8) and 0xFF) + 0.114f * (pL and 0xFF)
                val lumR = 0.299f * ((pR ushr 16) and 0xFF) + 0.587f * ((pR ushr 8) and 0xFF) + 0.114f * (pR and 0xFF)
                lumL to lumR
            }

            for (x in 0 until w) {
                val i = row + x
                val p = pixels[i]
                val a = (p ushr 24) and 0xFF
                if (a == 0) continue
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF

                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                val chroma = (r - b).toFloat()

                var inStem = false
                var inCatZone = false
                var eraseLum = lum
                var tCursive = 0f
                var tDot = 0f

                for (idx in budGeoms.indices) {
                    val g0 = budGeoms[idx]
                    if (x in g0.bx0..g0.bx1) {
                        if (x in (g0.sx0 - 1)..(g0.sx1 + 1)) {
                            inStem = true
                            val fx = (x - g0.sx0) / (g0.sx1 - g0.sx0).coerceAtLeast(1).toFloat()
                            if (v in 0.67f..0.825f && fx in 0.12f..0.88f) {
                                inCatZone = true
                                val (lumL, lumR) = stemMargins[idx]
                                val tI = ((fx - 0.12f) / 0.76f).coerceIn(0f, 1f)
                                eraseLum = lumL * (1f - tI) + lumR * tI
                            } else if (v in 0.28f..0.67f && fx in 0.10f..0.90f) {
                                tCursive = ((chroma - 16f) / 38f).coerceIn(0f, 1f)
                            }
                            if (v > 0.83f && fx in 0.35f..0.65f && lum < 75f) {
                                tDot = ((75f - lum) / 45f).coerceIn(0f, 1f)
                            }
                        }
                        break
                    }
                }

                val useLum = if (inCatZone) eraseLum else lum
                val norm = (useLum / 255f).coerceIn(0f, 1f)
                var darkL = if (inStem) {
                    16f + Math.pow(norm.toDouble(), 2.2).toFloat() * 52f
                } else {
                    14f + Math.pow(norm.toDouble(), 2.05).toFloat() * 66f
                }
                if (useLum > 235f) {
                    darkL += (useLum - 235f) * 0.45f
                }

                val bR = darkL * 0.985f
                val bG = darkL * 0.990f
                val bB = darkL * 1.005f

                var cR = bR * (1f - tCursive) + 198f * tCursive
                var cG = bG * (1f - tCursive) + 166f * tCursive
                var cB = bB * (1f - tCursive) + 96f * tCursive

                if (tDot > 0f) {
                    cR = cR * (1f - tDot) + 10f * tDot
                    cG = cG * (1f - tDot) + 10f * tDot
                    cB = cB * (1f - tDot) + 12f * tDot
                }

                val outR = cR.toInt().coerceIn(0, 255)
                val outG = cG.toInt().coerceIn(0, 255)
                val outB = cB.toInt().coerceIn(0, 255)
                pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)

        val canvas = Canvas(out)
        val clawPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xF0C4A45E.toInt()
        }
        val clawPath = Path()
        for (g0 in budGeoms) {
            val cx = (g0.sx0 + g0.sx1) * 0.5f
            val sw = (g0.sx1 - g0.sx0).coerceAtLeast(1).toFloat()
            val cy = minY + spanY * 0.748f
            val slant = sw * 0.08f
            val claws = arrayOf(
                Triple(-spanY * 0.026f, sw * 0.25f, spanY * 0.0052f),
                Triple(0f, sw * 0.28f, spanY * 0.0062f),
                Triple(spanY * 0.026f, sw * 0.23f, spanY * 0.0048f),
            )
            for ((dyOff, halfLen, thickMid) in claws) {
                val yMid = cy + dyOff
                clawPath.reset()
                clawPath.moveTo(cx - halfLen, yMid + slant)
                clawPath.lineTo(cx - halfLen * 0.25f, yMid + slant * 0.25f - thickMid)
                clawPath.lineTo(cx + halfLen * 0.25f, yMid - slant * 0.25f - thickMid)
                clawPath.lineTo(cx + halfLen, yMid - slant)
                clawPath.lineTo(cx + halfLen * 0.25f, yMid - slant * 0.25f + thickMid)
                clawPath.lineTo(cx - halfLen * 0.25f, yMid + slant * 0.25f + thickMid)
                clawPath.close()
                canvas.drawPath(clawPath, clawPaint)
            }
        }

        nekocakeBlackCache[cacheKey] = out
        return out
    }

    /**
     * Clean-room procedural colorway renderer for standard MOONDROP PILL generated dynamically
     * from the cached Mint-Green/White studio PNG (works on both dual-earbud and single L/R art):
     * - 0: Green (default CDN artwork — White shell + Mint-Green C-bridge, returned untouched)
     * - 1: Red (White shell + Cool Medium-Grey C-bridge + slate logo + crimson red accent)
     * - 2: Black (Matte Charcoal-Black shell + Medium-Grey C-bridge + silver-white logo)
     */
    fun getPillColorwayBitmap(src: Bitmap, colorwayIndex: Int): Bitmap {
        val mode = colorwayIndex.coerceIn(0, 2)
        if (mode == 0) return src
        val cacheKey = System.identityHashCode(src) xor (mode shl 20)
        pillColorCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 16 || h < 16) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        var minY = h
        var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (((pixels[row + x] ushr 24) and 0xFF) > 16) {
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    break
                }
            }
        }
        val spanY = (maxY - minY).coerceAtLeast(1).toFloat()

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) continue
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF

            val y = i / w
            val v = ((y - minY) / spanY).coerceIn(0f, 1f)
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            val gExcess = (g - r).toFloat()
            val rExcess = (r - b).toFloat()
            val sat = (maxOf(r, g, b) - minOf(r, g, b)).toFloat()

            // Silky C-bridge arch mask (preserves smooth top specular highlight with zero dark blotches)
            val tArchY = ((0.48f - v) / 0.06f).coerceIn(0f, 1f)
            val tGreenSmooth = ((gExcess - 6f) / 14f).coerceIn(0f, 1f)
            val tBridge = maxOf(tArchY, tGreenSmooth * ((0.54f - v) / 0.06f).coerceIn(0f, 1f))

            // Noise-gated smooth lettering mask (ignores 8-bit PNG compression noise sat < 26)
            val tLogo = ((sat - 26f) / 74f).coerceIn(0f, 1f) * (1f - tBridge)
            val tOrange = ((rExcess - 26f) / 28f).coerceIn(0f, 1f) *
                ((sat - 30f) / 25f).coerceIn(0f, 1f) *
                (1f - tBridge)

            val outR: Int
            val outG: Int
            val outB: Int
            if (mode == 1) {
                // Red edition: clean neutral desaturation + cool medium-grey C-bridge + crimson accent
                val bridgeL = lum * 0.88f
                val desatL = lum * (1f - 0.14f * tLogo)
                val tDesat = maxOf(tBridge, tGreenSmooth)

                val baseR = r * (1f - tDesat) + (desatL * 0.992f) * tDesat
                val baseG = g * (1f - tDesat) + (desatL * 0.996f) * tDesat
                val baseB = b * (1f - tDesat) + (desatL * 1.010f) * tDesat

                val cR = baseR * (1f - tBridge) + (bridgeL * 0.99f) * tBridge
                val cG = baseG * (1f - tBridge) + (bridgeL * 0.995f) * tBridge
                val cB = baseB * (1f - tBridge) + (bridgeL * 1.01f) * tBridge

                val redR = (r * 1.05f + 16f).coerceAtMost(255f)
                val redG = g * 0.34f
                val redB = b * 0.36f
                outR = (cR * (1f - tOrange) + redR * tOrange).toInt().coerceIn(0, 255)
                outG = (cG * (1f - tOrange) + redG * tOrange).toInt().coerceIn(0, 255)
                outB = (cB * (1f - tOrange) + redB * tOrange).toInt().coerceIn(0, 255)
            } else {
                // Black edition: silky matte charcoal shell + smooth medium-grey bridge + razor-clean silver logo
                val norm = (lum / 255f).coerceIn(0f, 1f)
                var shellL = 18f + Math.pow(norm.toDouble(), 2.0).toFloat() * 74f
                if (lum > 224f) {
                    shellL += (lum - 224f) * 0.55f
                }
                val bridgeL = 52f + Math.pow(norm.toDouble(), 1.15).toFloat() * 126f
                val logoL = 228f

                val shellWithLogo = shellL * (1f - tLogo) + logoL * tLogo
                val finalL = shellWithLogo * (1f - tBridge) + bridgeL * tBridge

                outR = (finalL * 0.985f).toInt().coerceIn(0, 255)
                outG = (finalL * 0.995f).toInt().coerceIn(0, 255)
                outB = (finalL * 1.015f).toInt().coerceIn(0, 255)
            }
            pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        pillColorCache[cacheKey] = out
        return out
    }

    /**
     * Clean-room procedural Pearl Silver-White + Champagne-Gold MOONDROP SINGER render
     * generated dynamically from the cached Black/Gold SINGER studio PNG: transforms the matte
     * black earcups, leather earpads, and fabric headband to pearl silver-white while preserving
     * the warm champagne-gold hinges, yokes, diagonal earcup bar, and etched faceplate waves.
     */
    fun getSingerWhiteBitmap(src: Bitmap): Bitmap {
        val cacheKey = System.identityHashCode(src)
        singerWhiteCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 16 || h < 16) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val wf = w.toFloat()
        val hf = h.toFloat()
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) continue
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF

            val u = (i % w) / wf
            val v = (i / w) / hf
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            val chroma = (r - b).toFloat()

            val inHingeBox = (u in 0.72f..0.96f && v in 0.26f..0.44f) ||
                (u in 0.04f..0.20f && v in 0.48f..0.60f)
            val inCupBar = u in 0.68f..1.00f && v in 0.42f..0.68f

            val tSpecGold = if (inHingeBox || inCupBar || chroma > 10f) {
                ((lum - 116f) / 36f).coerceIn(0f, 1f) * ((chroma - 2f) / 6f).coerceIn(0f, 1f)
            } else {
                0f
            }
            val tSatGold = ((chroma - 18f) / 14f).coerceIn(0f, 1f) * ((lum - 42f) / 30f).coerceIn(0f, 1f)
            val tHingeBronze = if (inHingeBox) {
                ((chroma - 5f) / 8f).coerceIn(0f, 1f) * ((230f - lum) / 25f).coerceIn(0f, 1f)
            } else {
                0f
            }
            val tGold = maxOf(tSpecGold, tSatGold, tHingeBronze)
            val tWave = ((chroma - 7f) / 11f).coerceIn(0f, 1f) * (1f - tGold)

            val tBody = ((lum - 8f) / 76f).coerceIn(0f, 1f)
            val whiteL = if (lum > 84f) {
                (238f + (lum - 84f) * 0.06f).coerceAtMost(246f)
            } else {
                122f + Math.pow(tBody.toDouble(), 0.72).toFloat() * 116f
            }
            val wR = whiteL * 0.992f
            val wG = whiteL * 0.996f
            val wB = (whiteL * 1.012f).coerceAtMost(255f)

            val eL = 152f + (lum / 255f) * 32f
            val eR = eL
            val eG = eL * 0.985f
            val eB = eL * 0.97f

            val gR = maxOf(r * 1.03f, lum * 1.04f).coerceAtMost(255f)
            val gG = (g * 0.955f).coerceAtMost(255f)
            val gB = (b * 0.87f).coerceAtMost(255f)

            val baseR = wR * (1f - tWave) + eR * tWave
            val baseG = wG * (1f - tWave) + eG * tWave
            val baseB = wB * (1f - tWave) + eB * tWave

            val outR = (baseR * (1f - tGold) + gR * tGold).toInt().coerceIn(0, 255)
            val outG = (baseG * (1f - tGold) + gG * tGold).toInt().coerceIn(0, 255)
            val outB = (baseB * (1f - tGold) + gB * tGold).toInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        singerWhiteCache[cacheKey] = out
        return out
    }

    /**
     * Clean-room procedural Matte Graphite-Grey MOONDROP EDGE (1st gen) render generated
     * dynamically from the cached Cream/Gold EDGE studio PNG: maps the warm ivory cups,
     * leather earpads, and woven headband to cool matte slate-grey while converting the
     * champagne-gold hinges and forks to brushed gunmetal-titanium.
     */
    fun getEdgeGreyBitmap(src: Bitmap): Bitmap {
        val cacheKey = System.identityHashCode(src)
        edgeGreyCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 16 || h < 16) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) continue
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF

            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            val chroma = (r - b).toFloat()
            val tMetal = ((chroma - 26f) / 18f).coerceIn(0f, 1f)

            val norm = (lum / 255f).coerceIn(0f, 1f)
            val bodyL = 18f + Math.pow(norm.toDouble(), 1.35).toFloat() * 96f
            val metalL = 52f + Math.pow(norm.toDouble(), 1.15).toFloat() * 138f
            val outL = bodyL * (1f - tMetal) + metalL * tMetal

            val outR = (outL * 0.965f).toInt().coerceIn(0, 255)
            val outG = (outL * 0.985f).toInt().coerceIn(0, 255)
            val outB = (outL * 1.02f).toInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        edgeGreyCache[cacheKey] = out
        return out
    }

    /**
     * Clean-room procedural colorway renderer for MOONDROP EDGE 2 generated dynamically from the
     * cached Grey EDGE 2 studio PNG:
     * - 0: Grey (default CDN artwork, returned untouched)
     * - 1: Silver (pearl silver-white cups & woven outer headband; black leather earpads & hinges preserved)
     * - 2: Cream (warm champagne-ivory cups & woven headband; soft warm taupe-beige earpads)
     * - 3: Burgundy (deep wine-burgundy cups, earpads & headband with warm champagne-silver specular trim)
     */
    fun getEdge2ColorwayBitmap(src: Bitmap, colorwayIndex: Int): Bitmap {
        val mode = colorwayIndex.coerceIn(0, 3)
        if (mode == 0) return src
        val cacheKey = System.identityHashCode(src) xor (mode shl 20)
        edge2ColorCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 16 || h < 16) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) continue
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val lum = 0.299f * r + 0.587f * g + 0.114f * b

            val outR: Int
            val outG: Int
            val outB: Int
            when (mode) {
                1 -> { // Silver
                    val tCup = ((lum - 70f) / 22f).coerceIn(0f, 1f)
                    val padL = lum * 0.96f
                    val cupL = (182f + (lum - 72f) * 0.62f).coerceIn(165f, 248f)
                    val outL = padL * (1f - tCup) + cupL * tCup
                    outR = (outL * 0.99f).toInt().coerceIn(0, 255)
                    outG = outL.toInt().coerceIn(0, 255)
                    outB = (outL * 1.02f).toInt().coerceIn(0, 255)
                }
                2 -> { // Cream
                    val tCup = ((lum - 68f) / 24f).coerceIn(0f, 1f)
                    val padL = (138f + lum * 0.96f).coerceIn(130f, 212f)
                    val cupL = (198f + (lum - 70f) * 0.50f).coerceIn(195f, 248f)
                    val outL = padL * (1f - tCup) + cupL * tCup
                    outR = (outL * 1.02f).toInt().coerceIn(0, 255)
                    outG = (outL * 0.975f).toInt().coerceIn(0, 255)
                    outB = (outL * 0.895f).toInt().coerceIn(0, 255)
                }
                else -> { // Burgundy (3) with brushed champagne-gold hinges, yokes & earcup accent bars
                    val u = (i % w) / w.toFloat()
                    val v = (i / w) / h.toFloat()
                    val tMetalDark = ((94f - lum) / 14f).coerceIn(0f, 1f)
                    val tMetalSpec = ((lum - 142f) / 16f).coerceIn(0f, 1f)

                    val inLeftSolidHinge =
                        (u in 0.015f..0.078f && v in 0.425f..0.515f) ||
                            (u <= 0.088f && v in 0.505f..0.588f)
                    val inRightSolidHinge =
                        (u in 0.922f..0.985f && v in 0.435f..0.530f) ||
                            (u >= 0.912f && v in 0.520f..0.602f)
                    val inLowerYoke =
                        (u in 0.032f..0.105f && v in 0.575f..0.695f) ||
                            (u in 0.895f..0.968f && v in 0.588f..0.705f)
                    val dLeftBar = kotlin.math.abs((v - 0.765f) - 0.85f * (u - 0.095f))
                    val inLeftBar = u in 0.082f..0.174f && v in 0.748f..0.838f && dLeftBar < 0.025f
                    val dRightBar = kotlin.math.abs((v - 0.772f) + 0.78f * (u - 0.902f))
                    val inRightBar = u in 0.808f..0.914f && v in 0.752f..0.848f && dRightBar < 0.025f

                    val tGold = when {
                        inLeftSolidHinge || inRightSolidHinge -> 1f
                        inLowerYoke -> tMetalDark
                        inLeftBar || inRightBar -> maxOf(tMetalDark, tMetalSpec)
                        else -> 0f
                    }

                    val tHi = ((lum - 160f) / 55f).coerceIn(0f, 1f)
                    val bR = (38f + lum * 0.70f).coerceIn(24f, 162f)
                    val bG = (14f + lum * 0.29f).coerceIn(10f, 82f)
                    val bB = (18f + lum * 0.34f).coerceIn(12f, 92f)
                    val hR = (lum * 1.02f).coerceIn(0f, 255f)
                    val hG = (lum * 0.95f).coerceIn(0f, 255f)
                    val hB = (lum * 0.88f).coerceIn(0f, 255f)
                    val burgR = bR * (1f - tHi) + hR * tHi
                    val burgG = bG * (1f - tHi) + hG * tHi
                    val burgB = bB * (1f - tHi) + hB * tHi

                    val gLum = (102f + lum * 1.15f).coerceIn(92f, 244f)
                    val goldR = (gLum * 1.04f).coerceIn(0f, 255f)
                    val goldG = (gLum * 0.94f).coerceIn(0f, 255f)
                    val goldB = (gLum * 0.77f).coerceIn(0f, 255f)

                    outR = (burgR * (1f - tGold) + goldR * tGold).toInt().coerceIn(0, 255)
                    outG = (burgG * (1f - tGold) + goldG * tGold).toInt().coerceIn(0, 255)
                    outB = (burgB * (1f - tGold) + goldB * tGold).toInt().coerceIn(0, 255)
                }
            }
            pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        edge2ColorCache[cacheKey] = out
        return out
    }

    /**
     * Clean-room procedural Cool Slate-Grey MOONDROP MOCA render generated dynamically from the
     * cached Cream/Mocha MOCA PNG: maps the cream shell & mocha stem to authentic two-tone cool
     * silver-grey / slate-grey, keeps the left cat logo crisp silver-white, and preserves the
     * right earbud's vibrant coral-orange 'R' mark.
     */
    fun getMocaGreyBitmap(src: Bitmap): Bitmap {
        val cacheKey = System.identityHashCode(src)
        mocaGreyCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 16 || h < 16) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) continue
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF

            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            val chroma = (r - b).toFloat()
            val tOrange = ((chroma - 44f) / 28f).coerceIn(0f, 1f)

            val norm = (lum / 255f).coerceIn(0f, 1f)
            var gLum = Math.pow(norm.toDouble(), 1.65).toFloat() * 208f + 10f
            val isLogo = (((14f - chroma) / 8f).coerceIn(0f, 1f)) * (((lum - 185f) / 30f).coerceIn(0f, 1f))
            gLum = gLum * (1f - isLogo) + (lum * 0.90f) * isLogo

            val greyR = (gLum * 0.96f).coerceIn(0f, 255f)
            val greyG = (gLum * 0.99f).coerceIn(0f, 255f)
            val greyB = (gLum * 1.03f).coerceIn(0f, 255f)

            val orgR = (r * 1.02f).coerceIn(0f, 255f)
            val orgG = (g * 0.68f).coerceIn(0f, 255f)
            val orgB = (b * 0.58f).coerceIn(0f, 255f)

            val outR = (greyR * (1f - tOrange) + orgR * tOrange).toInt().coerceIn(0, 255)
            val outG = (greyG * (1f - tOrange) + orgG * tOrange).toInt().coerceIn(0, 255)
            val outB = (greyB * (1f - tOrange) + orgB * tOrange).toInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        mocaGreyCache[cacheKey] = out
        return out
    }

    /**
     * Clean-room procedural Black + Neon-Yellow Space Travel 2 render generated dynamically from
     * the cached White/Orange Space Travel 2 PNG: converts the neutral white housing to matte
     * carbon-black, smoothly blends out the orange chevron stripes on the stem face, and draws
     * the authentic Black Space Travel 2 neon-lime top/center bars, 7+7 micro ruler ticks, and
     * lower square pip above the preserved speaker grille.
     */
    fun getSpaceTravel2BlackBitmap(src: Bitmap, isSingleEarbud: Boolean = false): Bitmap {
        val cacheKey = System.identityHashCode(src) xor (if (isSingleEarbud) 1 else 0)
        st2BlackCache[cacheKey]?.let { if (!it.isRecycled) return it }

        val w = src.width
        val h = src.height
        if (w < 32 || h < 32) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        fun findStemBounds(xFrom: Int, xTo: Int): Pair<Int, Int>? {
            var minX = Int.MAX_VALUE
            var maxX = -1
            val yLo = (h * 0.72f).toInt().coerceIn(0, h - 1)
            val yHi = (h * 0.92f).toInt().coerceIn(yLo, h)
            for (y in yLo until yHi) {
                val row = y * w
                for (x in xFrom until xTo) {
                    if (((pixels[row + x] ushr 24) and 0xFF) > 200) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                    }
                }
            }
            return if (maxX > minX + 12) (minX to maxX) else null
        }

        val stems = if (isSingleEarbud) {
            listOfNotNull(findStemBounds(0, w))
        } else {
            listOfNotNull(findStemBounds(0, w / 2), findStemBounds(w / 2, w))
        }

        val faceY0 = (h * 0.04f).toInt()
        val faceY1 = (h * 0.79f).toInt()

        fun mapDark(r: Int, g: Int, b: Int): Int {
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            return if (lum > 95f) {
                (19f + (lum - 95f) * 0.27f).toInt().coerceIn(18, 66)
            } else {
                (lum * 0.80f).toInt().coerceIn(10, 76)
            }
        }

        for (y in 0 until h) {
            val row = y * w
            // Sample real darkened unprinted stem-margin luminance on this exact scanline so
            // erasing the orange chevron + bracket blends 100% seamlessly with zero dark box!
            val stemMargins = stems.map { (sx0, sx1) ->
                val il = (sx0 + 6).coerceIn(0, w - 1)
                val ir = (sx1 - 6).coerceIn(il, w - 1)
                val pL = pixels[row + (sx0 + 5).coerceIn(0, w - 1)]
                val pR = pixels[row + (sx1 - 5).coerceIn(0, w - 1)]
                val dL = mapDark((pL ushr 16) and 0xFF, (pL ushr 8) and 0xFF, pL and 0xFF)
                val dR = mapDark((pR ushr 16) and 0xFF, (pR ushr 8) and 0xFF, pR and 0xFF)
                val cleanL = maxOf(dL, dR - 3)
                val cleanR = maxOf(dR, dL - 3)
                intArrayOf(il, ir, cleanL, cleanR)
            }

            for (x in 0 until w) {
                val p = pixels[row + x]
                val a = (p ushr 24) and 0xFF
                if (a == 0) continue
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF

                var nl = mapDark(r, g, b)
                if (y in faceY0..faceY1) {
                    for (m in stemMargins) {
                        val il = m[0]
                        val ir = m[1]
                        if (x in il..ir) {
                            val chroma = maxOf(0, r - b)
                            val origLum = 0.299f * r + 0.587f * g + 0.114f * b
                            if (chroma > 8 || origLum < 232f) {
                                val t = (x - il) / (ir - il).coerceAtLeast(1).toFloat()
                                nl = (m[2] * (1f - t) + m[3] * t).toInt().coerceIn(18, 66)
                            }
                            break
                        }
                    }
                }
                pixels[row + x] = (a shl 24) or (nl shl 16) or ((nl + 1) shl 8) or (nl + 3)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)

        val canvas = android.graphics.Canvas(out)
        val neonPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCEE830.toInt() // Authentic Space Travel 2 Black neon yellow-green
            style = android.graphics.Paint.Style.FILL
        }
        val tickPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xEB84888E.toInt() // Subtle silver-grey ruler micro ticks
            style = android.graphics.Paint.Style.FILL
        }

        for ((sx0, sx1) in stems) {
            val cx = (sx0 + sx1) * 0.5f
            val sw = (sx1 - sx0).toFloat()
            val barHw = (sw * 0.13f).coerceAtLeast(2f)
            val barHh = (h * 0.0045f).coerceAtLeast(1f)
            val tickHw = (sw * 0.075f).coerceAtLeast(1.2f)
            val tickHh = (h * 0.0028f).coerceAtLeast(0.8f)

            val yTop = h * 0.105f
            val yMid = h * 0.425f
            val yPip = h * 0.755f
            val pipR = (sw * 0.12f).coerceAtLeast(2.5f)

            // Top neon-lime bar
            canvas.drawRect(cx - barHw, yTop - barHh, cx + barHw, yTop + barHh, neonPaint)
            // Center neon-lime bar
            canvas.drawRect(cx - barHw, yMid - barHh, cx + barHw, yMid + barHh, neonPaint)
            // 7 micro ticks (top -> mid)
            for (i in 1..7) {
                val yt = yTop + (yMid - yTop) * (i / 8f)
                canvas.drawRect(cx - tickHw, yt - tickHh, cx + tickHw, yt + tickHh, tickPaint)
            }
            // Bottom neon-lime square pip
            canvas.drawRect(cx - pipR, yPip - pipR, cx + pipR, yPip + pipR, neonPaint)
            // 7 micro ticks (mid -> pip)
            for (i in 1..7) {
                val yt = yMid + (yPip - pipR - 3f - yMid) * (i / 8f)
                canvas.drawRect(cx - tickHw, yt - tickHh, cx + tickHw, yt + tickHh, tickPaint)
            }
        }

        st2BlackCache[cacheKey] = out
        return out
    }
    private val keyLocks = ConcurrentHashMap<String, Any>()
    private val catalogLock = Any()
    private val bgExecutor = Executors.newSingleThreadExecutor()

    private fun lockForKey(key: String): Any = keyLocks.computeIfAbsent(key) { Any() }

    @Volatile
    private var catalogEntries: List<ProductArtEntry>? = null

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun cacheKeyFor(deviceName: String): String {
        val cleaned = normalizeName(deviceName)
        return cleaned.ifEmpty { "moondrop_default" }
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "moondrop_default" }
            .take(96)
    }

    private fun normalizeName(raw: String): String {
        return raw.lowercase()
            .replace("moondrop", "")
            .replace("水月雨", "")
            .replace("Ⅱ", "2")
            .replace("ⅱ", "2")
            .replace("'s", "")
            .replace("earphones", "")
            .replace(Regex("[^a-z0-9.]+"), " ")
            .trim()
    }

    private fun ensureArtDir(context: Context): File {
        val filesRoot = context.applicationContext.filesDir
        val dir = File(filesRoot, ART_DIR)
        if (!artDirInitialized) {
            synchronized(this) {
                if (!artDirInitialized) {
                    if (!dir.exists()) dir.mkdirs()
                    // Remove any old versioned duplicate folders (`device_art_v2..v7`, etc.)
                    try {
                        filesRoot.listFiles()?.forEach { f ->
                            if (f.isDirectory && f.name.startsWith("device_art_v")) {
                                f.deleteRecursively()
                            }
                        }
                    } catch (_: Throwable) {
                    }
                    // In-place cache invalidation using a single `.art_version` marker inside `device_art/`
                    val verFile = File(dir, ART_VERSION_FILE)
                    val savedVer = try {
                        if (verFile.exists()) verFile.readText().trim().toIntOrNull() ?: 0 else 0
                    } catch (_: Throwable) {
                        0
                    }
                    if (savedVer != CURRENT_ART_VERSION) {
                        try {
                            dir.listFiles()?.forEach { f ->
                                if (f.isFile && (f.name.endsWith(".png") || f.name.endsWith(".tmp"))) {
                                    f.delete()
                                }
                            }
                            verFile.writeText(CURRENT_ART_VERSION.toString())
                        } catch (_: Throwable) {
                        }
                        memoryCache.clear()
                        caseMemoryCache.clear()
                        leftMemoryCache.clear()
                        rightMemoryCache.clear()
                    }
                    artDirInitialized = true
                }
            }
        }
        return dir
    }

    private fun artFile(context: Context, key: String): File {
        return File(ensureArtDir(context), "$key.png")
    }

    /**
     * Synchronously returns the cached Bitmap from memory or local disk (zero network I/O).
     */
    fun getCachedBitmap(context: Context, deviceName: String): Bitmap? {
        if (deviceName.isBlank()) return null
        val key = cacheKeyFor(deviceName)
        memoryCache[key]?.let { return it }

        val file = artFile(context, key)
        if (file.exists() && file.length() > 100L) {
            val decoded = try {
                decodeSampledBitmap(file)
            } catch (_: Throwable) {
                null
            }
            if (decoded != null) {
                memoryCache[key] = decoded
                return decoded
            }
        }
        return null
    }

    /**
     * Fire-and-forget background prefetch safe to call from BroadcastReceivers / Services.
     */
    fun prefetchAsync(context: Context, deviceName: String) {
        if (deviceName.isBlank()) return
        val appCtx = context.applicationContext
        val key = cacheKeyFor(deviceName)
        val caseKey = "${key}_case"
        val wantsCase = com.reiux.moonpair.bluetooth.DeviceProfiles.resolve(deviceName).supportsCaseBattery ||
            prefersCaseHeroArtwork(normalizeName(deviceName))
        if (memoryCache.containsKey(key) && (!wantsCase || caseMemoryCache.containsKey(caseKey))) return
        bgExecutor.execute {
            ensureArtworkLoadedBlocking(appCtx, deviceName)
            if (wantsCase) {
                ensureCaseArtworkLoadedBlocking(appCtx, deviceName)
            }
        }
    }

    /**
     * Suspend-friendly loader for Compose LaunchedEffect.
     */
    suspend fun ensureArtworkLoaded(context: Context, deviceName: String): Bitmap? =
        withContext(Dispatchers.IO) {
            ensureArtworkLoadedBlocking(context.applicationContext, deviceName)
        }

    /**
     * Synchronously returns the cached charging-case artwork (for side-by-side display on
     * case-battery models such as Pudding, Sparxie, Mirage, and Dots).
     */
    fun getCachedCaseBitmap(context: Context, deviceName: String): Bitmap? {
        if (deviceName.isBlank()) return null
        val key = "${cacheKeyFor(deviceName)}_case"
        caseMemoryCache[key]?.let { return it }

        val file = artFile(context, key)
        if (file.exists() && file.length() > 100L) {
            val decoded = try {
                decodeSampledBitmap(file)
            } catch (_: Throwable) {
                null
            }
            if (decoded != null) {
                caseMemoryCache[key] = decoded
                return decoded
            }
        }
        return null
    }

    fun getCachedLeftEarbudBitmap(context: Context, deviceName: String): Bitmap? =
        getCachedSideBitmap(context, deviceName, isLeft = true)

    fun getCachedRightEarbudBitmap(context: Context, deviceName: String): Bitmap? =
        getCachedSideBitmap(context, deviceName, isLeft = false)

    private fun getCachedSideBitmap(context: Context, deviceName: String, isLeft: Boolean): Bitmap? {
        if (deviceName.isBlank()) return null
        val cache = if (isLeft) leftMemoryCache else rightMemoryCache
        val key = "${cacheKeyFor(deviceName)}_${if (isLeft) "left" else "right"}"
        cache[key]?.let { return it }
        val file = artFile(context, key)
        if (file.exists() && file.length() > 100L) {
            val decoded = try {
                decodeSampledBitmap(file)
            } catch (_: Throwable) {
                null
            }
            if (decoded != null) {
                cache[key] = decoded
                return decoded
            }
        }
        return null
    }

    suspend fun ensureSideEarbudArtworksLoaded(context: Context, deviceName: String) =
        withContext(Dispatchers.IO) {
            ensureSideEarbudBitmapBlocking(context.applicationContext, deviceName, isLeft = true)
            ensureSideEarbudBitmapBlocking(context.applicationContext, deviceName, isLeft = false)
        }

    private fun ensureSideEarbudBitmapBlocking(context: Context, deviceName: String, isLeft: Boolean): Bitmap? {
        if (deviceName.isBlank()) return null
        val appCtx = context.applicationContext
        val cache = if (isLeft) leftMemoryCache else rightMemoryCache
        val key = "${cacheKeyFor(deviceName)}_${if (isLeft) "left" else "right"}"
        getCachedSideBitmap(appCtx, deviceName, isLeft)?.let { return it }
        synchronized(lockForKey(key)) {
            getCachedSideBitmap(appCtx, deviceName, isLeft)?.let { return it }
            return try {
                // Split the trimmed transparent dual-earbud render (`bannerImgT`) along the widest
                // transparent column gap near the center so EVERY TWS model gets crisp, tightly
                // cropped standalone Left and Right earbud bitmaps (never Moondrop's full-width
                // dual-earbud `bannerImgLT`/`bannerImgRT` composites).
                val pair = getCachedBitmap(appCtx, deviceName) ?: ensureArtworkLoadedBlocking(appCtx, deviceName)
                var bmp: Bitmap? = null
                if (pair != null && pair.width >= 16 && pair.height >= 8) {
                    val splitX = findTransparentSplitX(pair)
                    val startX = if (isLeft) 0 else splitX
                    val cropW = (if (isLeft) splitX else pair.width - splitX).coerceAtLeast(1)
                    val cropped = Bitmap.createBitmap(pair, startX, 0, cropW, pair.height)
                    bmp = trimTransparentMargins(cropped)
                }
                if (bmp != null) {
                    val targetFile = artFile(appCtx, key)
                    val tmpFile = File(targetFile.parentFile, "$key.tmp")
                    tmpFile.outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
                    if (!tmpFile.renameTo(targetFile)) {
                        targetFile.delete()
                        tmpFile.renameTo(targetFile)
                    }
                    cache[key] = bmp
                    _version.update { it + 1 }
                }
                bmp
            } catch (t: Throwable) {
                if (BuildConfig.DEBUG) {
                    Log.w(
                        TAG,
                        "Side artwork fetch failed for '${if (com.reiux.moonpair.BuildConfig.DEBUG) deviceName else "device"}' (left=$isLeft): ${t.message}",
                    )
                }
                null
            }
        }
    }

    private fun findTransparentSplitX(bmp: Bitmap): Int {
        val w = bmp.width
        val h = bmp.height
        val lo = (w * 0.30f).toInt().coerceIn(1, w - 2)
        val hi = (w * 0.70f).toInt().coerceIn(lo + 1, w - 1)
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        var minCount = Int.MAX_VALUE
        val bestXs = ArrayList<Int>(hi - lo)
        for (x in lo until hi) {
            var count = 0
            var y = 0
            while (y < h) {
                if (((pixels[y * w + x] ushr 24) and 0xFF) > 20) {
                    count++
                }
                y++
            }
            if (count < minCount) {
                minCount = count
                bestXs.clear()
                bestXs.add(x)
            } else if (count == minCount) {
                bestXs.add(x)
            }
        }
        return if (bestXs.isNotEmpty()) bestXs[bestXs.size / 2] else w / 2
    }

    /**
     * Loads and caches Moondrop's `bannerImgV2` charging-case render for case-battery models
     * (Pudding, Sparxie, Mirage, Dots, or any device reporting GAIA battery id 3), stripping
     * the flat white studio canvas and trimming margins.
     */
    suspend fun ensureCaseArtworkLoaded(context: Context, deviceName: String): Bitmap? =
        withContext(Dispatchers.IO) {
            ensureCaseArtworkLoadedBlocking(context.applicationContext, deviceName)
        }

    private fun ensureCaseArtworkLoadedBlocking(context: Context, deviceName: String): Bitmap? {
        if (deviceName.isBlank()) return null
        val appCtx = context.applicationContext
        val key = "${cacheKeyFor(deviceName)}_case"
        getCachedCaseBitmap(appCtx, deviceName)?.let { return it }

        synchronized(lockForKey(key)) {
            getCachedCaseBitmap(appCtx, deviceName)?.let { return it }
            return try {
                val catalog = getOrFetchCatalog(appCtx)
                if (catalog.isEmpty()) return null

                val match = findBestProductMatch(deviceName, catalog) ?: return null
                var cutout: Bitmap? = null
                // Prefer flat `#1A1A1A` dark-studio charging-case render (`bannerImgNight`, NEVER
                // `bannerImgNightT` which is the earbuds pair!) for white/bright opaque cases
                // (e.g., MOONDROP MIRAGE, Dots) so pure-white highlights never bleed, while
                // translucent-lid cases (MOONDROP Pudding) and dark cases (Sparxie) use `bannerImgV2`
                // so the clear acrylic lid stays crystal-clear instead of smoked dark grey.
                val skipDarkCaseCanvas = match.normalizedName.contains("pudding")
                if (!skipDarkCaseCanvas && match.caseNightPath.isNotEmpty()) {
                    val nightBytes = downloadImageBytes(match.caseNightPath)
                    val nightBmp = nightBytes?.let { decodeSampledBitmap(it) }
                    if (nightBmp != null) {
                        if (hasTransparentCorners(nightBmp)) {
                            cutout = nightBmp
                        } else {
                            val flatDarkBg = detectFlatStudioDarkBackground(nightBmp)
                            if (flatDarkBg != null) {
                                val (darkCut, avgFgLum) = stripUniformDarkBackground(nightBmp, flatDarkBg)
                                if (avgFgLum >= 105f) {
                                    cutout = darkCut
                                } else {
                                    darkCut.recycle()
                                }
                            } else {
                                nightBmp.recycle()
                            }
                        }
                    }
                }
                if (cutout == null && match.dayFallback.isNotEmpty()) {
                    val bytes = downloadImageBytes(match.dayFallback) ?: return null
                    val rawBmp = decodeSampledBitmap(bytes) ?: return null
                    cutout = if (hasTransparentCorners(rawBmp)) {
                        rawBmp
                    } else {
                        stripUniformLightBackground(rawBmp, match.normalizedName)
                    }
                }
                if (cutout == null) return null
                val rawTrimmed = trimTransparentMargins(cutout)
                val trimmed = if (match.normalizedName.contains("pudding")) {
                    makePuddingAcrylicLidTranslucent(rawTrimmed)
                } else {
                    rawTrimmed
                }

                val targetFile = artFile(appCtx, key)
                val tmpFile = File(targetFile.parentFile, "$key.tmp")
                tmpFile.outputStream().use { out ->
                    trimmed.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (!tmpFile.renameTo(targetFile)) {
                    targetFile.delete()
                    tmpFile.renameTo(targetFile)
                }

                caseMemoryCache[key] = trimmed
                _version.update { it + 1 }
                if (BuildConfig.DEBUG) {
                    Log.i(TAG, "Cached trimmed case artwork for '$deviceName' (${trimmed.width}x${trimmed.height})")
                }
                trimmed
            } catch (t: Throwable) {
                if (BuildConfig.DEBUG) {
                    Log.w(
                        TAG,
                        "Case artwork fetch failed for '${if (com.reiux.moonpair.BuildConfig.DEBUG) deviceName else "device"}': ${t.message}",
                    )
                }
                null
            }
        }
    }

    /**
     * Converts the enclosed white studio paper visible inside MOONDROP Pudding's clear acrylic
     * lid (`bannerImgV2`, y in 30%..56%, x in 0..76% of the trimmed case render) into genuine
     * translucent glass so the lid looks clear on both Light and Dark themes instead of an opaque
     * white block.
     */
    private fun makePuddingAcrylicLidTranslucent(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 32 || h < 32) return src
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val yStart = (h * 0.30f).toInt().coerceIn(0, h)
        val yEnd = (h * 0.56f).toInt().coerceIn(yStart, h)
        val xEnd = (w * 0.76f).toInt().coerceIn(0, w)
        for (y in yStart until yEnd) {
            val row = y * w
            for (x in 0 until xEnd) {
                val p = pixels[row + x]
                val a = (p ushr 24) and 0xFF
                if (a < 20) continue
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                if (maxC - minC <= 22 && minC >= 165) {
                    val lum = (r + g + b) / 3f
                    val glassAlpha = ((256f - lum) * 2.4f + 18f).toInt().coerceIn(24, 220)
                    pixels[row + x] = (glassAlpha shl 24) or (238 shl 16) or (240 shl 8) or 244
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (out !== src) src.recycle()
        return out
    }

    private fun ensureArtworkLoadedBlocking(context: Context, deviceName: String): Bitmap? {
        if (deviceName.isBlank()) return null
        val key = cacheKeyFor(deviceName)
        getCachedBitmap(context, deviceName)?.let { return it }

        synchronized(lockForKey(key)) {
            getCachedBitmap(context, deviceName)?.let { return it }
            return try {
                val catalog = getOrFetchCatalog(context)
                if (catalog.isEmpty()) return null

                val match = findBestProductMatch(deviceName, catalog) ?: return null
                val processedBmp = loadAndCutoutBestArtwork(match) ?: return null
                val trimmedBmp = trimTransparentMargins(processedBmp)

                val targetFile = artFile(context, key)
                val tmpFile = File(targetFile.parentFile, "$key.tmp")
                tmpFile.outputStream().use { out ->
                    trimmedBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (!tmpFile.renameTo(targetFile)) {
                    targetFile.delete()
                    tmpFile.renameTo(targetFile)
                }

                memoryCache[key] = trimmedBmp
                _version.update { it + 1 }
                if (BuildConfig.DEBUG) {
                    Log.i(
                        TAG,
                        "Cached trimmed artwork for '$deviceName' -> ${match.rawName} (${trimmedBmp.width}x${trimmedBmp.height}, ${targetFile.length() / 1024} KB)",
                    )
                }
                try {
                    BluetoothMonitorService.refreshNotification(context)
                } catch (_: Throwable) {
                }
                trimmedBmp
            } catch (t: Throwable) {
                if (BuildConfig.DEBUG) {
                    Log.w(
                        TAG,
                        "Artwork fetch failed for '${if (com.reiux.moonpair.BuildConfig.DEBUG) deviceName else "device"}': ${t.message}",
                    )
                }
                null
            }
        }
    }

    /**
     * Resolves the cleanest floating cutout for a catalog product:
     * 1. If `bannerImgT` or `squareBannerImg` is already a true transparent PNG (transparent corners,
     *    e.g. TWS models and `MOONDROP Rays`), use it directly.
     * 2. Otherwise, if `bannerImgNight` sits on Moondrop's flat `#1A1A1A` dark studio canvas AND
     *    the hardware itself is bright/metallic/white (`avgFgLum >= 105`), strip the flat dark canvas.
     * 3. Otherwise, strip the white `bannerImgV2`/`bannerImg` background — clipping mirror-floor
     *    reflections on `Starlight`, `DUSK-SP`, `MAY`, and `Moonriver2 Ti`, and sweeping coiled-cable
     *    drop shadows + tiny enclosed cable pockets on dark-cable renders like `X AG Rays`.
     */
    private fun prefersCaseHeroArtwork(normalizedName: String): Boolean {
        return normalizedName.contains("pudding") ||
            normalizedName.contains("sparxie") ||
            normalizedName.contains("mirage") ||
            normalizedName.contains("dots")
    }

    private fun loadAndCutoutBestArtwork(match: ProductArtEntry): Bitmap? {
        var dayBmp: Bitmap? = null
        if (match.bannerImgT.isNotEmpty()) {
            val bytes = downloadImageBytes(match.bannerImgT)
            val bmp = bytes?.let { decodeSampledBitmap(it) }
            if (bmp != null) {
                if (hasTransparentCorners(bmp)) {
                    return bmp
                }
                dayBmp = bmp
            }
        }

        // Some products (e.g. MOONDROP Rays, 420x420) ship a full-size native transparent PNG in
        // `squareBannerImg` even when `bannerImgT` is empty. Ignore tiny icon thumbnails (<300px,
        // such as Echo-BP's 140x140 icon or Joker's 96x96 icon).
        if (match.squareBannerImg.isNotEmpty()) {
            val sqBytes = downloadImageBytes(match.squareBannerImg)
            val sqBmp = sqBytes?.let { decodeSampledBitmap(it) }
            if (sqBmp != null) {
                if (sqBmp.width >= 300 && sqBmp.height >= 300 && hasTransparentCorners(sqBmp)) {
                    dayBmp?.recycle()
                    return sqBmp
                }
                sqBmp.recycle()
            }
        }

        if (match.nightPath.isNotEmpty() && !match.normalizedName.contains("ag rays")) {
            val nightBytes = downloadImageBytes(match.nightPath)
            val nightBmp = nightBytes?.let { decodeSampledBitmap(it) }
            if (nightBmp != null) {
                val flatDarkBg = detectFlatStudioDarkBackground(nightBmp)
                if (flatDarkBg != null) {
                    val (darkCut, avgFgLum) = stripUniformDarkBackground(nightBmp, flatDarkBg)
                    // Only keep the dark-canvas cutout when the hardware itself is bright/metallic/white
                    // (avg luminance >= 105, e.g. DAWN 4.4/3.5, Click, Echo-BP, MOONRIVER 3, DHA15, CDSP).
                    // Matte-black hardware (like SINGER HEADPHONE, avgLum ~54) is much cleaner on DAY white!
                    if (avgFgLum >= 105f) {
                        dayBmp?.recycle()
                        return darkCut
                    } else {
                        darkCut.recycle()
                    }
                } else {
                    nightBmp.recycle()
                }
            }
        }

        if (dayBmp == null && match.dayFallback.isNotEmpty()) {
            val bytes = downloadImageBytes(match.dayFallback)
            dayBmp = bytes?.let { decodeSampledBitmap(it) }
        }
        return dayBmp?.let { bmp ->
            val clipped = clipStudioFloorReflection(bmp, match.normalizedName)
            stripUniformLightBackground(clipped, match.normalizedName)
        }
    }

    /**
     * Removes the glass-table mirror reflections baked into Moondrop's 1388x640 studio renders for
     * `Starlight`, `DUSK-SP`, `MAY`, and `Moonriver2 Ti`.
     */
    private fun clipStudioFloorReflection(src: Bitmap, normalizedName: String): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 8 || h <= 8) return src
        val isStarlight = normalizedName.contains("starlight")
        val isDusk = normalizedName.contains("dusk")
        val isMay = normalizedName == "may" || normalizedName == "moondrop may"
        val isMoonriver2Ti = normalizedName.contains("moonriver2 ti") || normalizedName.contains("moonriver 2 ti")
        if (!isStarlight && !isDusk && !isMay && !isMoonriver2Ti) return src

        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        when {
            isStarlight -> {
                val cutY = (h * (427f / 640f)).toInt().coerceIn(0, h)
                val cutLeftX = (w * (585f / 1388f)).toInt().coerceIn(0, w)
                for (y in 0 until h) {
                    val row = y * w
                    if (y >= cutY) {
                        for (x in 0 until w) pixels[row + x] = 0x00000000
                    } else {
                        for (x in 0 until cutLeftX) pixels[row + x] = 0x00000000
                    }
                }
            }
            isDusk -> {
                val cutY = (h * (430f / 640f)).toInt().coerceIn(0, h)
                for (y in cutY until h) {
                    val row = y * w
                    for (x in 0 until w) pixels[row + x] = 0x00000000
                }
            }
            isMay -> {
                val cutY = (h * (476f / 640f)).toInt().coerceIn(0, h)
                for (y in cutY until h) {
                    val row = y * w
                    for (x in 0 until w) pixels[row + x] = 0x00000000
                }
            }
            isMoonriver2Ti -> {
                val xPivot = w * (725f / 1388f)
                val yPivot = h * (483f / 640f)
                val xRight = w * (1208f / 1388f)
                val yRight = h * (369f / 640f)
                val dx = (xRight - xPivot).coerceAtLeast(1f)
                for (y in 0 until h) {
                    val row = y * w
                    for (x in 0 until w) {
                        val limitY = if (x <= xPivot) {
                            yPivot + 1f
                        } else {
                            yPivot + ((x - xPivot) / dx) * (yRight - yPivot)
                        }
                        if (y > limitY) pixels[row + x] = 0x00000000
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (out !== src) src.recycle()
        return out
    }

    private fun hasTransparentCorners(bmp: Bitmap): Boolean {
        val w = bmp.width
        val h = bmp.height
        if (w <= 4 || h <= 4) return false
        val corners = intArrayOf(
            bmp.getPixel(0, 0),
            bmp.getPixel(w - 1, 0),
            bmp.getPixel(0, h - 1),
            bmp.getPixel(w - 1, h - 1),
        )
        return corners.count { ((it ushr 24) and 0xFF) < 25 } >= 3
    }

    /**
     * Detects Moondrop's flat `#1A1A1A` (26,26,26) dark studio canvas while excluding
     * pure-black `(0,0,0)` / near-black `(11,11,11)` chiaroscuro photos where dark
     * hardware edges blend into black.
     */
    private fun detectFlatStudioDarkBackground(src: Bitmap): IntArray? {
        val w = src.width
        val h = src.height
        if (w <= 8 || h <= 8) return null
        val corners = intArrayOf(
            src.getPixel(0, 0),
            src.getPixel(w - 1, 0),
            src.getPixel(0, h - 1),
            src.getPixel(w - 1, h - 1),
        )
        val rs = IntArray(4)
        val gs = IntArray(4)
        val bs = IntArray(4)
        for (i in 0..3) {
            val c = corners[i]
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            if (a < 240 || minC < 20 || maxC > 32 || (maxC - minC) > 5) return null
            rs[i] = r
            gs[i] = g
            bs[i] = b
        }
        for (i in 0..3) {
            for (j in i + 1..3) {
                if (kotlin.math.abs(rs[i] - rs[j]) > 4 ||
                    kotlin.math.abs(gs[i] - gs[j]) > 4 ||
                    kotlin.math.abs(bs[i] - bs[j]) > 4
                ) {
                    return null
                }
            }
        }
        return intArrayOf(rs.sum() / 4, gs.sum() / 4, bs.sum() / 4)
    }

    private fun stripUniformDarkBackground(src: Bitmap, bg: IntArray): Pair<Bitmap, Float> {
        val w = src.width
        val h = src.height
        val bgR = bg[0]
        val bgG = bg[1]
        val bgB = bg[2]
        val total = w * h
        val pixels = IntArray(total)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun isBgPixel(argb: Int): Boolean {
            val a = (argb ushr 24) and 0xFF
            if (a < 20) return true
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            if (maxC - minC > 10) return false
            return kotlin.math.abs(r - bgR) <= 10 &&
                kotlin.math.abs(g - bgG) <= 10 &&
                kotlin.math.abs(b - bgB) <= 10
        }

        fun tryEnqueue(idx: Int) {
            if (!visited[idx] && isBgPixel(pixels[idx])) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            tryEnqueue(x)
            tryEnqueue((h - 1) * w + x)
        }
        for (y in 1 until h - 1) {
            tryEnqueue(y * w)
            tryEnqueue(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            pixels[idx] = 0x00000000
            val x = idx % w
            val y = idx / w
            if (x > 0) tryEnqueue(idx - 1)
            if (x < w - 1) tryEnqueue(idx + 1)
            if (y > 0) tryEnqueue(idx - w)
            if (y < h - 1) tryEnqueue(idx + w)
        }

        // Clear enclosed flat-dark holes inside coiled cables on dark canvases
        val holeChecked = BooleanArray(total)
        val compBuf = IntArray(total)
        for (startIdx in 0 until total) {
            if (visited[startIdx] || holeChecked[startIdx]) continue
            val p0 = pixels[startIdx]
            if (((p0 ushr 24) and 0xFF) <= 200) continue
            val r0 = (p0 ushr 16) and 0xFF
            val g0 = (p0 ushr 8) and 0xFF
            val b0 = p0 and 0xFF
            if (maxOf(r0, g0, b0) - minOf(r0, g0, b0) > 6 ||
                kotlin.math.abs(r0 - bgR) > 5 ||
                kotlin.math.abs(g0 - bgG) > 5 ||
                kotlin.math.abs(b0 - bgB) > 5
            ) continue

            var cHead = 0
            var cTail = 0
            holeChecked[startIdx] = true
            compBuf[cTail++] = startIdx
            while (cHead < cTail) {
                val u = compBuf[cHead++]
                val ux = u % w
                val uy = u / w
                fun tryHole(nu: Int) {
                    if (visited[nu] || holeChecked[nu]) return
                    val pn = pixels[nu]
                    if (((pn ushr 24) and 0xFF) <= 200) return
                    val nr = (pn ushr 16) and 0xFF
                    val ng = (pn ushr 8) and 0xFF
                    val nb = pn and 0xFF
                    if (maxOf(nr, ng, nb) - minOf(nr, ng, nb) <= 6 &&
                        kotlin.math.abs(nr - bgR) <= 5 &&
                        kotlin.math.abs(ng - bgG) <= 5 &&
                        kotlin.math.abs(nb - bgB) <= 5
                    ) {
                        holeChecked[nu] = true
                        compBuf[cTail++] = nu
                    }
                }
                if (ux > 0) tryHole(u - 1)
                if (ux < w - 1) tryHole(u + 1)
                if (uy > 0) tryHole(u - w)
                if (uy < h - 1) tryHole(u + w)
            }
            if (cTail >= 120) {
                head = 0
                tail = 0
                for (k in 0 until cTail) {
                    val idx = compBuf[k]
                    if (!visited[idx]) {
                        visited[idx] = true
                        queue[tail++] = idx
                    }
                }
                while (head < tail) {
                    val idx = queue[head++]
                    pixels[idx] = 0x00000000
                    val x = idx % w
                    val y = idx / w
                    if (x > 0) tryEnqueue(idx - 1)
                    if (x < w - 1) tryEnqueue(idx + 1)
                    if (y > 0) tryEnqueue(idx - w)
                    if (y < h - 1) tryEnqueue(idx + w)
                }
            }
        }

        // Soft 1px fringe feathering on dark neutral pixels touching cleared background
        val bgLum = (bgR + bgG + bgB) / 3
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (visited[idx]) continue
                if (visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]) {
                    val p = pixels[idx]
                    val a = (p ushr 24) and 0xFF
                    if (a < 30) continue
                    val r = (p ushr 16) and 0xFF
                    val g = (p ushr 8) and 0xFF
                    val b = p and 0xFF
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    if (maxC <= 56 && (maxC - minC) <= 14) {
                        val lum = (r + g + b) / 3
                        val newAlpha = (((lum - bgLum).coerceIn(0, 32)) * 255 / 32).coerceIn(0, a)
                        pixels[idx] = (newAlpha shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }
        }

        var fgLumSum = 0L
        var fgLumCount = 0
        for (i in 0 until total) {
            if (visited[i]) continue
            val p = pixels[i]
            if (((p ushr 24) and 0xFF) < 30) continue
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            fgLumSum += (r + g + b) / 3
            fgLumCount++
        }
        val avgFgLum = if (fgLumCount > 0) fgLumSum.toFloat() / fgLumCount else 0f

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (out !== src) src.recycle()
        return out to avgFgLum
    }

    /**
     * Deep shadow + coiled-cable pocket remover for dark-cable studio photos on pure white
     * (e.g. `MOONDROP X AG Rays`), eliminating both the soft grey drop-shadow halo around the
     * cable and every tiny white pocket trapped inside the braided coil & earhooks.
     */
    private fun stripDarkCoilOnWhite(src: Bitmap, bgThresh: Int = 160): Bitmap {
        val w = src.width
        val h = src.height
        val total = w * h
        val pixels = IntArray(total)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun isBg(argb: Int): Boolean {
            val a = (argb ushr 24) and 0xFF
            if (a < 20) return true
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            if (maxC - minC > 16) return false
            return minC >= bgThresh
        }

        fun tryEnqueue(idx: Int) {
            if (!visited[idx] && isBg(pixels[idx])) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            tryEnqueue(x)
            tryEnqueue((h - 1) * w + x)
        }
        for (y in 1 until h - 1) {
            tryEnqueue(y * w)
            tryEnqueue(y * w + (w - 1))
        }
        while (head < tail) {
            val idx = queue[head++]
            pixels[idx] = 0x00000000
            val x = idx % w
            val y = idx / w
            if (x > 0) tryEnqueue(idx - 1)
            if (x < w - 1) tryEnqueue(idx + 1)
            if (y > 0) tryEnqueue(idx - w)
            if (y < h - 1) tryEnqueue(idx + w)
        }

        // Clear all enclosed light pockets >= 8px inside cable coils & earhooks
        val seen = BooleanArray(total)
        val compBuf = IntArray(total)
        for (start in 0 until total) {
            if (visited[start] || seen[start] || !isBg(pixels[start])) continue
            var cHead = 0
            var cTail = 0
            var hiCount = 0
            seen[start] = true
            compBuf[cTail++] = start
            while (cHead < cTail) {
                val u = compBuf[cHead++]
                val pu = pixels[u]
                val ur = (pu ushr 16) and 0xFF
                val ug = (pu ushr 8) and 0xFF
                val ub = pu and 0xFF
                if (minOf(ur, ug, ub) >= 195) hiCount++
                val ux = u % w
                val uy = u / w
                fun tryN(nu: Int) {
                    if (!visited[nu] && !seen[nu] && isBg(pixels[nu])) {
                        seen[nu] = true
                        compBuf[cTail++] = nu
                    }
                }
                if (ux > 0) tryN(u - 1)
                if (ux < w - 1) tryN(u + 1)
                if (uy > 0) tryN(u - w)
                if (uy < h - 1) tryN(u + w)
            }
            if (cTail >= 8 && hiCount >= 3) {
                for (k in 0 until cTail) {
                    val idx = compBuf[k]
                    visited[idx] = true
                    pixels[idx] = 0x00000000
                }
            }
        }

        // Soft 1px dark-defringed edge feathering
        val span = (bgThresh - 100).coerceAtLeast(1)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (visited[idx]) continue
                if (visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]) {
                    val p = pixels[idx]
                    val a = (p ushr 24) and 0xFF
                    if (a < 30) continue
                    val r = (p ushr 16) and 0xFF
                    val g = (p ushr 8) and 0xFF
                    val b = p and 0xFF
                    val minC = minOf(r, g, b)
                    val maxC = maxOf(r, g, b)
                    if (minC >= 110 && (maxC - minC) <= 18) {
                        val lum = (r + g + b) / 3
                        val na = (((bgThresh - lum).coerceIn(0, span)) * 255 / span).coerceIn(0, a)
                        val nr = (r - 40).coerceAtLeast(0)
                        val ng = (g - 40).coerceAtLeast(0)
                        val nb = (b - 40).coerceAtLeast(0)
                        pixels[idx] = (na shl 24) or (nr shl 16) or (ng shl 8) or nb
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (out !== src) src.recycle()
        return out
    }

    /**
     * Converts Moondrop's opaque white-background (`bannerImgV2` / `bannerImg`) product photos
     * into floating transparent cutouts with a tight tolerance so brushed-silver & clear
     * housings stay 100% solid, plus enclosed cable-loop hole removal and shadow cleanup.
     */
    private fun stripUniformLightBackground(src: Bitmap, normalizedName: String = ""): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 8 || h <= 8) return src

        val corners = intArrayOf(
            src.getPixel(0, 0),
            src.getPixel(w - 1, 0),
            src.getPixel(0, h - 1),
            src.getPixel(w - 1, h - 1),
        )
        var lightOpaqueCorners = 0
        var sumR = 0
        var sumG = 0
        var sumB = 0
        for (c in corners) {
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            if (a > 240 && minC >= 225 && (maxC - minC) <= 20) {
                lightOpaqueCorners++
                sumR += r
                sumG += g
                sumB += b
            }
        }
        val isReflectionClipped = normalizedName.contains("starlight") ||
            normalizedName.contains("dusk") ||
            normalizedName == "may" ||
            normalizedName == "moondrop may" ||
            normalizedName.contains("moonriver2 ti") ||
            normalizedName.contains("moonriver 2 ti")
        // Already transparent or non-white-box artwork -> leave untouched
        // (reflection-clipped banners may have bottom/left corners already cleared, so 1 top-right white corner suffices)
        val requiredCorners = if (isReflectionClipped) 1 else 3
        if (lightOpaqueCorners < requiredCorners) return src

        // Dark coiled cable with soft studio drop-shadow halo (e.g. MOONDROP X AG Rays)
        if (normalizedName.contains("ag rays")) {
            return stripDarkCoilOnWhite(src, bgThresh = 160)
        }

        val bgR = sumR / lightOpaqueCorners
        val bgG = sumG / lightOpaqueCorners
        val bgB = sumB / lightOpaqueCorners
        val bgMin = minOf(bgR, bgG, bgB)

        val outerTol = when {
            normalizedName.contains("starlight") -> if (bgMin >= 254) 5 else 2
            normalizedName.contains("dusk") -> 5
            normalizedName.contains("moonriver2 ti") || normalizedName.contains("moonriver 2 ti") -> 8
            normalizedName == "may" || normalizedName == "moondrop may" -> 11
            else -> 13
        }
        val clearEnclosedHoles = !isReflectionClipped

        val total = w * h
        val pixels = IntArray(total)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun isBgPixel(argb: Int): Boolean {
            val a = (argb ushr 24) and 0xFF
            if (a < 20) return true
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            if (maxC - minC > 12) return false
            return minC >= bgMin - outerTol
        }

        fun tryEnqueue(idx: Int) {
            if (!visited[idx] && isBgPixel(pixels[idx])) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        // Seed all 4 edges
        for (x in 0 until w) {
            tryEnqueue(x)
            tryEnqueue((h - 1) * w + x)
        }
        for (y in 1 until h - 1) {
            tryEnqueue(y * w)
            tryEnqueue(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            pixels[idx] = 0x00000000
            val x = idx % w
            val y = idx / w
            if (x > 0) tryEnqueue(idx - 1)
            if (x < w - 1) tryEnqueue(idx + 1)
            if (y > 0) tryEnqueue(idx - w)
            if (y < h - 1) tryEnqueue(idx + w)
        }

        // Second pass: clear enclosed bright background holes (including shaded cable loops like CHU2 & FreeDSP),
        // skipped on solid reflection-clipped shells (e.g. clear acrylic DUSK-SP) so glossy highlights stay solid.
        if (clearEnclosedHoles) {
        val holeChecked = BooleanArray(total)
        val compBuf = IntArray(total)
        for (startIdx in 0 until total) {
            if (visited[startIdx] || holeChecked[startIdx]) continue
            val p0 = pixels[startIdx]
            val a0 = (p0 ushr 24) and 0xFF
            if (a0 <= 200) continue
            val r0 = (p0 ushr 16) and 0xFF
            val g0 = (p0 ushr 8) and 0xFF
            val b0 = p0 and 0xFF
            val max0 = maxOf(r0, g0, b0)
            val min0 = minOf(r0, g0, b0)
            if (min0 < bgMin - 21 || max0 - min0 > 10) continue

            var cHead = 0
            var cTail = 0
            var pureCount = 0
            holeChecked[startIdx] = true
            compBuf[cTail++] = startIdx
            while (cHead < cTail) {
                val u = compBuf[cHead++]
                val pu = pixels[u]
                val ur = (pu ushr 16) and 0xFF
                val ug = (pu ushr 8) and 0xFF
                val ub = pu and 0xFF
                if (minOf(ur, ug, ub) >= bgMin - 11) pureCount++

                val ux = u % w
                val uy = u / w
                fun tryHoleNeighbor(nu: Int) {
                    if (visited[nu] || holeChecked[nu]) return
                    val pn = pixels[nu]
                    val na = (pn ushr 24) and 0xFF
                    if (na <= 200) return
                    val nr = (pn ushr 16) and 0xFF
                    val ng = (pn ushr 8) and 0xFF
                    val nb = pn and 0xFF
                    val nMax = maxOf(nr, ng, nb)
                    val nMin = minOf(nr, ng, nb)
                    if (nMin >= bgMin - 21 && nMax - nMin <= 10) {
                        holeChecked[nu] = true
                        compBuf[cTail++] = nu
                    }
                }
                if (ux > 0) tryHoleNeighbor(u - 1)
                if (ux < w - 1) tryHoleNeighbor(u + 1)
                if (uy > 0) tryHoleNeighbor(u - w)
                if (uy < h - 1) tryHoleNeighbor(u + w)
            }

            if (cTail >= 120 && pureCount * 100 >= cTail * 45) {
                head = 0
                tail = 0
                for (k in 0 until cTail) {
                    val idx = compBuf[k]
                    if (!visited[idx]) {
                        visited[idx] = true
                        queue[tail++] = idx
                    }
                }
                while (head < tail) {
                    val idx = queue[head++]
                    pixels[idx] = 0x00000000
                    val x = idx % w
                    val y = idx / w
                    if (x > 0) tryEnqueue(idx - 1)
                    if (x < w - 1) tryEnqueue(idx + 1)
                    if (y > 0) tryEnqueue(idx - w)
                    if (y < h - 1) tryEnqueue(idx + w)
                }
            }
        }
        }

        // Third pass: sweep soft light-grey studio floor shadows ONLY in the bottom 30% of
        // dark/colored IEMs (when not already reflection-clipped), while protecting bright silver DACs.
        if (!isReflectionClipped) {
        var fgMinY = h
        var fgMaxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val i = row + x
                if (!visited[i] && ((pixels[i] ushr 24) and 0xFF) > 30) {
                    if (y < fgMinY) fgMinY = y
                    if (y > fgMaxY) fgMaxY = y
                    break
                }
            }
        }
        if (fgMaxY > fgMinY + 20) {
            val seedY = fgMinY + ((fgMaxY - fgMinY) * 70) / 100
            val climbY = fgMinY + ((fgMaxY - fgMinY) * 62) / 100
            var topTot = 0
            var topBright = 0
            var botTot = 0
            var botDark = 0
            for (y in fgMinY..fgMaxY) {
                val row = y * w
                for (x in 0 until w) {
                    val i = row + x
                    if (visited[i]) continue
                    val p = pixels[i]
                    if (((p ushr 24) and 0xFF) <= 30) continue
                    val r = (p ushr 16) and 0xFF
                    val g = (p ushr 8) and 0xFF
                    val b = p and 0xFF
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    if (y < seedY) {
                        topTot++
                        if (minC >= 175 && (maxC - minC) <= 18) topBright++
                    } else {
                        botTot++
                        if (maxC < 130) botDark++
                    }
                }
            }
            if (topTot > 0 && botTot > 0 && topBright * 100 < topTot * 30 && botDark * 100 < botTot * 25) {
                head = 0
                tail = 0
                fun isShadowPixel(argb: Int): Boolean {
                    val r = (argb ushr 16) and 0xFF
                    val g = (argb ushr 8) and 0xFF
                    val b = argb and 0xFF
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    return minC >= 196 && (maxC - minC) <= 16
                }
                for (y in seedY until h - 1) {
                    val row = y * w
                    for (x in 1 until w - 1) {
                        val idx = row + x
                        if (visited[idx]) continue
                        if ((visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]) &&
                            isShadowPixel(pixels[idx])
                        ) {
                            visited[idx] = true
                            queue[tail++] = idx
                        }
                    }
                }
                while (head < tail) {
                    val idx = queue[head++]
                    pixels[idx] = 0x00000000
                    val x = idx % w
                    val y = idx / w
                    fun tryShadow(n: Int) {
                        if (!visited[n] && isShadowPixel(pixels[n])) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                    if (x > 0) tryShadow(idx - 1)
                    if (x < w - 1) tryShadow(idx + 1)
                    if (y > climbY) tryShadow(idx - w)
                    if (y < h - 1) tryShadow(idx + w)
                }
            }
        }
        }

        // Clean thin neutral contact-shadow strip right above Starlight's floor-clip plane
        // without touching the glossy top highlight or saturated gold nozzles/blue shells.
        if (normalizedName.contains("starlight")) {
            val cutY = (h * (427f / 640f)).toInt().coerceIn(24, h)
            val floorTop = (cutY - (h * (22f / 640f)).toInt()).coerceAtLeast(1)
            head = 0
            tail = 0
            fun isFloorSliver(argb: Int): Boolean {
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                return minC >= 185 && (maxC - minC) <= 22
            }
            for (y in floorTop until cutY) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    if (visited[idx]) continue
                    if ((visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]) &&
                        isFloorSliver(pixels[idx])
                    ) {
                        visited[idx] = true
                        queue[tail++] = idx
                    }
                }
            }
            while (head < tail) {
                val idx = queue[head++]
                pixels[idx] = 0x00000000
                val x = idx % w
                val y = idx / w
                fun tryFloor(n: Int) {
                    if (!visited[n] && isFloorSliver(pixels[n])) {
                        visited[n] = true
                        queue[tail++] = n
                    }
                }
                if (x > 0) tryFloor(idx - 1)
                if (x < w - 1) tryFloor(idx + 1)
                if (y > floorTop) tryFloor(idx - w)
                if (y < cutY - 1) tryFloor(idx + w)
            }
        }

        // Soft 1px fringe feathering on bright neutral pixels touching the cleared background
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (visited[idx]) continue
                if (visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]) {
                    val p = pixels[idx]
                    val a = (p ushr 24) and 0xFF
                    if (a < 30) continue
                    val r = (p ushr 16) and 0xFF
                    val g = (p ushr 8) and 0xFF
                    val b = p and 0xFF
                    val minC = minOf(r, g, b)
                    val maxC = maxOf(r, g, b)
                    if (minC >= 200 && (maxC - minC) <= 22) {
                        val lum = (r + g + b) / 3
                        val newAlpha = ((255 - lum).coerceIn(0, 55) * 255 / 55).coerceIn(0, a)
                        pixels[idx] = (newAlpha shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (out !== src) src.recycle()
        return out
    }

    /**
     * Trims empty transparent whitespace around Moondrop's raw CDN `bannerImgT` canvases
     * while preserving a clean ~3% breathing margin so earbuds fill the hero area properly.
     */
    private fun trimTransparentMargins(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 4 || h <= 4) return src
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val colCounts = IntArray(w)
        val rowCounts = IntArray(h)
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > 20) {
                    colCounts[x]++
                    rowCounts[y]++
                }
            }
        }
        // Require >= 6 opaque pixels per row/column so isolated 1-4px dust specks never skew centering (e.g. CDSP)
        val minX = (0 until w).firstOrNull { colCounts[it] >= 6 }
            ?: (0 until w).firstOrNull { colCounts[it] > 0 } ?: return src
        val maxX = (w - 1 downTo 0).firstOrNull { colCounts[it] >= 6 }
            ?: (w - 1 downTo 0).firstOrNull { colCounts[it] > 0 } ?: return src
        val minY = (0 until h).firstOrNull { rowCounts[it] >= 6 }
            ?: (0 until h).firstOrNull { rowCounts[it] > 0 } ?: return src
        val maxY = (h - 1 downTo 0).firstOrNull { rowCounts[it] >= 6 }
            ?: (h - 1 downTo 0).firstOrNull { rowCounts[it] > 0 } ?: return src
        if (maxX < minX || maxY < minY) return src

        val contentW = maxX - minX + 1
        val contentH = maxY - minY + 1
        val pad = (maxOf(contentW, contentH) * 0.03f).toInt().coerceAtLeast(2)

        val left = (minX - pad).coerceAtLeast(0)
        val top = (minY - pad).coerceAtLeast(0)
        val right = (maxX + pad).coerceAtMost(w - 1)
        val bottom = (maxY + pad).coerceAtMost(h - 1)

        val cropW = right - left + 1
        val cropH = bottom - top + 1
        if (cropW >= w - 4 && cropH >= h - 4) return src

        val cropped = Bitmap.createBitmap(src, left, top, cropW, cropH)
        if (cropped !== src) {
            src.recycle()
        }
        return cropped
    }

    private fun findBestProductMatch(
        deviceName: String,
        catalog: List<ProductArtEntry>,
    ): ProductArtEntry? {
        val targetNorm = normalizeName(deviceName)
        val targetCompact = targetNorm.replace(" ", "")
        val rawLower = deviceName.lowercase().trim()
        if (targetNorm.isEmpty() && rawLower.isEmpty()) return null

        // 1. Exact raw name match (case-insensitive)
        catalog.firstOrNull { it.rawName.equals(rawLower, ignoreCase = true) }?.let { return it }

        // 2. Exact normalized match
        catalog.firstOrNull { it.normalizedName == targetNorm }?.let { return it }

        // 2b. Space-insensitive exact match (e.g. "dawn pro 2" == "dawn pro2", "chu ii dsp" == "chu2 dsp")
        val targetRomanNorm = targetCompact.replace("ii", "2")
        catalog.firstOrNull { entry ->
            val compact = entry.normalizedName.replace(" ", "")
            compact == targetCompact || compact.replace("ii", "2") == targetRomanNorm
        }?.let { return it }

        // 3. Substring containment — score by longest matching token length so
        //    "space travel 2 ultra" beats "space travel 2" and "space travel".
        val candidates = catalog.mapNotNull { entry ->
            val n = entry.normalizedName
            if (n.isEmpty()) return@mapNotNull null
            val nc = n.replace(" ", "").replace("ii", "2")
            val score = when {
                targetNorm.contains(n) && n.length >= 3 -> n.length * 10 - (targetNorm.length - n.length)
                n.contains(targetNorm) && targetNorm.length >= 3 -> targetNorm.length * 8 - (n.length - targetNorm.length)
                targetRomanNorm.contains(nc) && nc.length >= 3 -> nc.length * 9 - (targetRomanNorm.length - nc.length)
                nc.contains(targetRomanNorm) && targetRomanNorm.length >= 3 -> targetRomanNorm.length * 7 - (nc.length - targetRomanNorm.length)
                else -> -1
            }
            if (score > 0) entry to score else null
        }
        return candidates.maxByOrNull { it.second }?.first
    }

    private fun getOrFetchCatalog(context: Context): List<ProductArtEntry> {
        catalogEntries?.takeIf { it.isNotEmpty() }?.let { return it }

        synchronized(catalogLock) {
            catalogEntries?.takeIf { it.isNotEmpty() }?.let { return it }

            val cacheFile = File(ensureArtDir(context), CATALOG_CACHE_FILE)
            val now = System.currentTimeMillis()
            if (cacheFile.exists() &&
                cacheFile.length() in 1L..MAX_CATALOG_BYTES.toLong() &&
                now - cacheFile.lastModified() < CATALOG_TTL_MS
            ) {
                val parsed = try {
                    parseCatalogJson(cacheFile.readText(Charsets.UTF_8))
                } catch (_: Throwable) {
                    emptyList()
                }
                if (parsed.isNotEmpty()) {
                    catalogEntries = parsed
                    return parsed
                }
            }

            return try {
                val raw = httpGetString(PRODUCTS_API)
                val parsed = parseCatalogJson(raw)
                if (parsed.isNotEmpty()) {
                    catalogEntries = parsed
                    try {
                        writeFileAtomic(cacheFile, raw)
                    } catch (_: Throwable) {
                    }
                }
                parsed
            } catch (t: Throwable) {
                // Fall back to stale disk catalog if offline
                if (cacheFile.exists() && cacheFile.length() in 1L..MAX_CATALOG_BYTES.toLong()) {
                    val stale = try {
                        parseCatalogJson(cacheFile.readText(Charsets.UTF_8))
                    } catch (_: Throwable) {
                        emptyList()
                    }
                    if (stale.isNotEmpty()) {
                        catalogEntries = stale
                        return stale
                    }
                }
                Log.w(TAG, "Products catalog fetch failed: ${t.message}")
                emptyList()
            }
        }
    }

    private fun parseCatalogJson(raw: String): List<ProductArtEntry> {
        return try {
            val arr: JSONArray = JSONObject(raw).optJSONArray("data") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val imgT = obj.optString("bannerImgT").trim()
                    val imgLT = obj.optString("bannerImgLT").trim()
                    val imgRT = obj.optString("bannerImgRT").trim()
                    val squareImg = obj.optString("squareBannerImg").trim()
                    val dayFallback = obj.optString("bannerImgV2").trim()
                        .ifEmpty { obj.optString("bannerImg").trim() }
                    val night = obj.optString("bannerImgNightT").trim()
                        .ifEmpty { obj.optString("bannerImgNight").trim() }
                    val caseNight = obj.optString("bannerImgNight").trim()
                    if (imgT.isEmpty() && squareImg.isEmpty() && dayFallback.isEmpty() && night.isEmpty()) continue
                    val name = obj.optString("name").trim()
                        .ifEmpty { obj.optString("model").trim() }
                    if (name.isEmpty()) continue
                    add(
                        ProductArtEntry(
                            rawName = name,
                            normalizedName = normalizeName(name),
                            bannerImgT = imgT,
                            bannerImgLT = imgLT,
                            bannerImgRT = imgRT,
                            squareBannerImg = squareImg,
                            dayFallback = dayFallback,
                            nightPath = night,
                            caseNightPath = caseNight,
                        ),
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (width > maxDim || height > maxDim) {
            while ((width / inSampleSize) > maxDim || (height / inSampleSize) > maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private const val MAX_SOURCE_DIM = 8192

    private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int = MAX_ARTWORK_DIM): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
            bounds.outWidth > MAX_SOURCE_DIM || bounds.outHeight > MAX_SOURCE_DIM
        ) {
            return null
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun decodeSampledBitmap(file: File, maxDim: Int = MAX_ARTWORK_DIM): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
            bounds.outWidth > MAX_SOURCE_DIM || bounds.outHeight > MAX_SOURCE_DIM
        ) {
            return null
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun readStreamBounded(stream: InputStream, maxBytes: Int): ByteArray {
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
        return baos.toByteArray()
    }

    private fun downloadImageBytes(path: String): ByteArray? {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) return null

        val urlStr = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            val upgraded = if (trimmed.startsWith("http://", ignoreCase = true)) {
                "https://" + trimmed.substring(7)
            } else {
                trimmed
            }
            val parsed = try {
                URL(upgraded)
            } catch (_: Throwable) {
                return null
            }
            if (!parsed.protocol.equals("https", ignoreCase = true) ||
                parsed.host.lowercase(Locale.ROOT) !in ALLOWED_ARTWORK_HOSTS
            ) {
                Log.w(TAG, "Rejected disallowed artwork URL host: ${parsed.host}")
                return null
            }
            if (parsed.path.split("/").any { seg ->
                    val dec = try { URLDecoder.decode(seg, "UTF-8") } catch (_: Throwable) { seg }
                    seg == ".." || dec == ".."
                }
            ) {
                Log.w(TAG, "Rejected artwork URL with parent traversal segment")
                return null
            }
            upgraded
        } else {
            val rawSegments = trimmed.trimStart('/').split('/').filter { it.isNotEmpty() }
            if (rawSegments.isEmpty()) return null
            for (seg in rawSegments) {
                val decoded = try {
                    URLDecoder.decode(seg, "UTF-8")
                } catch (_: Throwable) {
                    seg
                }
                if (seg == ".." || seg == "." || decoded == ".." || decoded == ".") {
                    Log.w(TAG, "Rejected relative artwork path with invalid segment: $trimmed")
                    return null
                }
            }
            val encodedPath = rawSegments.joinToString("/") { seg ->
                URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
            }
            "$CDN_BASE/$encodedPath"
        }

        var currentUrl = try {
            URL(urlStr)
        } catch (_: Throwable) {
            return null
        }
        var hops = 0
        while (hops <= 3) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                currentUrl.host.lowercase(Locale.ROOT) !in ALLOWED_ARTWORK_HOSTS
            ) {
                Log.w(TAG, "Rejected artwork redirect/host: $currentUrl")
                return null
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android 15; Mobile) MoonPair/1.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")?.trim() ?: return null
                    val nextUrl = try {
                        URL(currentUrl, loc)
                    } catch (_: Throwable) {
                        return null
                    }
                    if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                        nextUrl.host.lowercase(Locale.ROOT) !in ALLOWED_ARTWORK_HOSTS
                    ) {
                        Log.w(TAG, "Blocked cross-host/non-HTTPS artwork redirect: $nextUrl")
                        return null
                    }
                    currentUrl = nextUrl
                    hops++
                    continue
                }
                return if (code in 200..299) {
                    conn.inputStream.use { readStreamBounded(it, MAX_IMAGE_BYTES) }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }
        return null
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

    private fun httpGetString(urlStr: String): String {
        var currentUrl = URL(urlStr)
        var hops = 0
        while (hops <= 3) {
            if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                currentUrl.host.lowercase(Locale.US) !in ALLOWED_ARTWORK_HOSTS
            ) {
                throw IllegalStateException("Blocked disallowed host: ${currentUrl.host}")
            }
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json, */*")
                setRequestProperty("Accept-Encoding", "gzip")
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android 15; Mobile) MoonPair/1.0")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    if (hops >= 3) throw IllegalStateException("Too many redirects")
                    val location = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotEmpty() }
                        ?: throw IllegalStateException("Missing Location header for HTTP $code")
                    val nextUrl = URL(currentUrl, location)
                    if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                        nextUrl.host.lowercase(Locale.US) !in ALLOWED_ARTWORK_HOSTS
                    ) {
                        throw IllegalStateException("Blocked redirect host: ${nextUrl.host}")
                    }
                    currentUrl = nextUrl
                    hops++
                    continue
                }
                if (code !in 200..299) throw IllegalStateException("HTTP $code")
                val rawStream: InputStream = conn.inputStream
                val stream = if ("gzip".equals(conn.contentEncoding, ignoreCase = true)) {
                    GZIPInputStream(rawStream)
                } else {
                    rawStream
                }
                val bytes = stream.use { readStreamBounded(it, MAX_CATALOG_BYTES) }
                return String(bytes, Charsets.UTF_8)
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects")
    }
}
