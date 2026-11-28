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
    private const val MAX_RESPONSE_BYTES = 512 * 1024
    private const val MAX_REDIRECT_HOPS = 3
    private val ALLOWED_HOSTS = setOf("api.github.com", "github.com")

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

    internal fun parseLatestReleaseJson(
        rawJson: String,
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): AppUpdateCheckResult {
        val obj = JSONObject(rawJson)
        val tag = obj.optString("tag_name").trim()
        if (tag.isEmpty()) return AppUpdateCheckResult.NoReleasePublished
        val latestClean = tag.removePrefix("v").removePrefix("V")
        val rawHtmlUrl = obj.optString("html_url").trim()
        val htmlUrl = if (isAllowedReleaseHtmlUrl(rawHtmlUrl)) {
            rawHtmlUrl
        } else {
            RELEASES_FALLBACK_URL
        }
        val body = obj.optString("body").trim()
        val currentClean = currentVersion.trim().removePrefix("v").removePrefix("V")
        return if (isReleaseNewer(latestClean, currentClean)) {
            AppUpdateCheckResult.UpdateAvailable(
                currentVersion = currentClean,
                latestVersion = latestClean,
                releaseUrl = htmlUrl,
                releaseNotes = body,
            )
        } else {
            AppUpdateCheckResult.UpToDate(currentVersion = currentClean)
        }
    }

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        try {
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
                }
                try {
                    val code = conn.responseCode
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
                            parseLatestReleaseJson(body, currentVersion)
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
