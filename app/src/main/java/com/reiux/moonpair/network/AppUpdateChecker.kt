package com.reiux.moonpair.network

import android.util.Log
import com.reiux.moonpair.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

sealed class AppUpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseUrl: String,
        val releaseNotes: String,
    ) : AppUpdateCheckResult()

    data class UpToDate(val currentVersion: String) : AppUpdateCheckResult()
    data object NoReleasePublished : AppUpdateCheckResult()
    data class Error(val reason: String) : AppUpdateCheckResult()
}

/**
 * Lightweight, strictly read-only GitHub Releases update checker for sideloaded installs.
 * Queries GitHub's public `releases/latest` endpoint and opens the official release page
 * in the user's browser when a newer stable version is published.
 */
object AppUpdateChecker {
    private const val TAG = "AppUpdateChecker"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/Reiux/MoonPair/releases/latest"
    const val RELEASES_FALLBACK_URL = "https://github.com/Reiux/MoonPair/releases/latest"
    private const val ALLOWED_RELEASE_URL_PREFIX = "https://github.com/Reiux/MoonPair/"
    private const val ALLOWED_RELEASE_URL_ROOT = "https://github.com/Reiux/MoonPair"
    private const val RELEASE_TAG_PATH_PREFIX = "/Reiux/MoonPair/releases/tag/"
    private const val RAW_RELEASE_NOTES_BASE = "https://raw.githubusercontent.com/Reiux/MoonPair/main/.github/release-notes/"
    private const val MAX_RESPONSE_BYTES = 512 * 1024
    private const val MAX_NOTES_BYTES = 64 * 1024
    private const val MAX_REDIRECT_HOPS = 3
    private val ALLOWED_HOSTS = setOf("api.github.com", "github.com")
    private val SAFE_TAG_REGEX = Regex("^[A-Za-z0-9._+-]{1,64}$")

    private val cacheLock = Any()
    private var cachedEtag: String? = null
    private var cachedApiJson: String? = null

    internal fun clearCacheForTesting() {
        synchronized(cacheLock) {
            cachedEtag = null
            cachedApiJson = null
        }
    }

    internal fun isReleaseNewer(latestTag: String, currentVersion: String): Boolean {
        val cleanLatest = latestTag.trim().removePrefix("v").removePrefix("V")
        val cleanCurrent = currentVersion.trim().removePrefix("v").removePrefix("V")
        if (cleanLatest.isEmpty() || cleanCurrent.isEmpty()) return false
        if (FirmwareUpdateChecker.isNewerVersion(cleanLatest, cleanCurrent)) return true
        // If semver core is equal, a stable release (e.g. 1.0.0) is newer than a pre-release (e.g. 1.0.0-dev.20261125)
        val latestIsPre = cleanLatest.contains('-')
        val currentIsPre = cleanCurrent.contains('-')
        if (!latestIsPre && currentIsPre) {
            val lParts = FirmwareUpdateChecker.parseVersionParts(cleanLatest)
            val cParts = FirmwareUpdateChecker.parseVersionParts(cleanCurrent)
            if (lParts != null && cParts != null && lParts == cParts) return true
        }
        return false
    }

    internal fun isAllowedReleaseHtmlUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank() || rawUrl.any { it.isWhitespace() || it.isISOControl() }) return false
        return try {
            val uri = URI(rawUrl).normalize()
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            val path = uri.path ?: return false
            scheme == "https" &&
                host == "github.com" &&
                uri.userInfo == null &&
                (path == "/Reiux/MoonPair" || path.startsWith("/Reiux/MoonPair/")) &&
                !path.split('/').any { it == ".." }
        } catch (_: Throwable) {
            false
        }
    }

    internal fun extractTagFromReleaseRedirectUrl(rawUrl: String): Pair<String, String>? {
        if (!isAllowedReleaseHtmlUrl(rawUrl)) return null
        return try {
            val uri = URI(rawUrl).normalize()
            val path = uri.path ?: return null
            if (!path.startsWith(RELEASE_TAG_PATH_PREFIX)) return null
            val rawTag = path.removePrefix(RELEASE_TAG_PATH_PREFIX).trim('/')
            if (rawTag.isEmpty() || rawTag.contains('/') || !SAFE_TAG_REGEX.matches(rawTag)) return null
            val canonicalUrl = "https://github.com$RELEASE_TAG_PATH_PREFIX$rawTag"
            rawTag to canonicalUrl
        } catch (_: Throwable) {
            null
        }
    }

    internal fun evaluateTagOnlyRelease(
        tag: String,
        releaseUrl: String,
        currentVersion: String = BuildConfig.VERSION_NAME,
        releaseNotes: String = "",
    ): AppUpdateCheckResult {
        val trimmedTag = tag.trim()
        if (trimmedTag.isEmpty()) return AppUpdateCheckResult.NoReleasePublished
        val latestClean = trimmedTag.removePrefix("v").removePrefix("V")
        val currentClean = currentVersion.trim().removePrefix("v").removePrefix("V")
        val safeUrl = if (isAllowedReleaseHtmlUrl(releaseUrl)) releaseUrl else RELEASES_FALLBACK_URL
        return if (isReleaseNewer(latestClean, currentClean)) {
            AppUpdateCheckResult.UpdateAvailable(
                currentVersion = currentClean,
                latestVersion = latestClean,
                releaseUrl = safeUrl,
                releaseNotes = releaseNotes.trim(),
            )
        } else {
            AppUpdateCheckResult.UpToDate(currentVersion = currentClean)
        }
    }

    internal fun parseLatestReleaseJson(
        rawJson: String,
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): AppUpdateCheckResult {
        val obj = JSONObject(rawJson)
        val tag = obj.optString("tag_name").trim()
        if (tag.isEmpty()) return AppUpdateCheckResult.NoReleasePublished
        val rawHtmlUrl = obj.optString("html_url").trim()
        val body = obj.optString("body").trim()
        return evaluateTagOnlyRelease(
            tag = tag,
            releaseUrl = rawHtmlUrl,
            currentVersion = currentVersion,
            releaseNotes = body,
        )
    }

    private fun fetchOptionalReleaseNotes(tag: String, currentVersion: String): String {
        if (!SAFE_TAG_REGEX.matches(tag)) return ""
        val notesUrl = URL("$RAW_RELEASE_NOTES_BASE$tag.md")
        if (!notesUrl.protocol.equals("https", ignoreCase = true) ||
            !notesUrl.host.equals("raw.githubusercontent.com", ignoreCase = true)
        ) {
            return ""
        }
        val conn = (notesUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("User-Agent", "MoonPair/$currentVersion")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { readStreamBounded(it, MAX_NOTES_BYTES) }.trim()
            } else {
                ""
            }
        } catch (_: Throwable) {
            ""
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Rate-limit fallback when `api.github.com` returns HTTP 403/429 (e.g. shared Wi-Fi or CGNAT).
     * `HEAD https://github.com/Reiux/MoonPair/releases/latest` returns a 302 redirect whose
     * `Location` header carries `/releases/tag/<tag>` without consuming REST API quota.
     */
    private fun checkViaWebRedirectFallback(currentVersion: String): AppUpdateCheckResult? {
        return try {
            var currentUrl = URL(RELEASES_FALLBACK_URL)
            var hops = 0
            while (hops <= MAX_REDIRECT_HOPS) {
                if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                    !currentUrl.host.equals("github.com", ignoreCase = true)
                ) {
                    return null
                }
                val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "HEAD"
                    instanceFollowRedirects = false
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "MoonPair/$currentVersion")
                }
                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotEmpty() }
                            ?: return null
                        val resolved = URL(currentUrl, location).toString()
                        val tagPair = extractTagFromReleaseRedirectUrl(resolved)
                        if (tagPair != null) {
                            val (tag, canonicalUrl) = tagPair
                            val currentClean = currentVersion.trim().removePrefix("v").removePrefix("V")
                            val latestClean = tag.removePrefix("v").removePrefix("V")
                            val notes = if (isReleaseNewer(latestClean, currentClean)) {
                                fetchOptionalReleaseNotes(tag, currentVersion)
                            } else {
                                ""
                            }
                            return evaluateTagOnlyRelease(
                                tag = tag,
                                releaseUrl = canonicalUrl,
                                currentVersion = currentVersion,
                                releaseNotes = notes,
                            )
                        }
                        if (resolved.removeSuffix("/") == "https://github.com/Reiux/MoonPair/releases") {
                            return AppUpdateCheckResult.NoReleasePublished
                        }
                        if (hops >= MAX_REDIRECT_HOPS) return null
                        currentUrl = URL(resolved)
                        hops++
                        continue
                    }
                    return when (code) {
                        404 -> AppUpdateCheckResult.NoReleasePublished
                        else -> null
                    }
                } finally {
                    conn.disconnect()
                }
            }
            null
        } catch (t: Throwable) {
            Log.w(TAG, "GitHub web redirect fallback failed: ${t.message}")
            null
        }
    }

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val existingEtag = synchronized(cacheLock) { cachedEtag }
            var currentUrl = URL(LATEST_RELEASE_API)
            var hops = 0
            while (hops <= MAX_REDIRECT_HOPS) {
                if (!currentUrl.protocol.equals("https", ignoreCase = true) ||
                    currentUrl.host.lowercase(Locale.US) !in ALLOWED_HOSTS
                ) {
                    return@withContext AppUpdateCheckResult.Error("Blocked disallowed host")
                }
                val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "MoonPair/$currentVersion")
                    if (!existingEtag.isNullOrBlank()) {
                        setRequestProperty("If-None-Match", existingEtag)
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                        val cachedBody = synchronized(cacheLock) { cachedApiJson }
                        if (!cachedBody.isNullOrBlank()) {
                            return@withContext parseLatestReleaseJson(cachedBody, currentVersion)
                        }
                        synchronized(cacheLock) {
                            cachedEtag = null
                            cachedApiJson = null
                        }
                        return@withContext checkViaWebRedirectFallback(currentVersion)
                            ?: AppUpdateCheckResult.Error("HTTP 304")
                    }
                    if (code in 300..399) {
                        if (hops >= MAX_REDIRECT_HOPS) {
                            return@withContext AppUpdateCheckResult.Error("Too many redirects")
                        }
                        val location = conn.getHeaderField("Location")?.trim()?.takeIf { it.isNotEmpty() }
                            ?: return@withContext AppUpdateCheckResult.Error("HTTP $code")
                        val nextUrl = URL(currentUrl, location)
                        if (!nextUrl.protocol.equals("https", ignoreCase = true) ||
                            nextUrl.host.lowercase(Locale.US) !in ALLOWED_HOSTS
                        ) {
                            return@withContext AppUpdateCheckResult.Error("Blocked redirect host")
                        }
                        currentUrl = nextUrl
                        hops++
                        continue
                    }
                    return@withContext when (code) {
                        in 200..299 -> {
                            val body = conn.inputStream.use { readStreamBounded(it, MAX_RESPONSE_BYTES) }
                            val etag = conn.getHeaderField("ETag")?.trim()?.takeIf { it.isNotEmpty() && it.length <= 256 }
                            synchronized(cacheLock) {
                                cachedEtag = etag
                                cachedApiJson = body
                            }
                            parseLatestReleaseJson(body, currentVersion)
                        }
                        403, 429 -> {
                            Log.i(TAG, "GitHub API returned HTTP $code; falling back to web releases/latest redirect")
                            checkViaWebRedirectFallback(currentVersion)
                                ?: AppUpdateCheckResult.Error("HTTP $code")
                        }
                        404 -> AppUpdateCheckResult.NoReleasePublished
                        else -> AppUpdateCheckResult.Error("HTTP $code")
                    }
                } finally {
                    conn.disconnect()
                }
            }
            AppUpdateCheckResult.Error("Too many redirects")
        } catch (t: Throwable) {
            Log.w(TAG, "GitHub update check failed: ${t.message}")
            val friendly = when (t) {
                is java.net.UnknownHostException,
                is java.net.NoRouteToHostException,
                is java.net.ConnectException -> "Offline"
                is java.net.SocketTimeoutException -> "Timed out"
                else -> "Network unavailable"
            }
            AppUpdateCheckResult.Error(friendly)
        }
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
