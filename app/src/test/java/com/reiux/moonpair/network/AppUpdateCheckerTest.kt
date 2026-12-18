package com.reiux.moonpair.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun semverAndDevPreReleaseComparison() {
        assertTrue(AppUpdateChecker.isReleaseNewer("v1.0.1", "1.0.0"))
        assertTrue(AppUpdateChecker.isReleaseNewer("v1.1.0", "1.0.9"))
        assertTrue(AppUpdateChecker.isReleaseNewer("v2.0.0", "1.9.9"))
        assertFalse(AppUpdateChecker.isReleaseNewer("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateChecker.isReleaseNewer("v0.9.9", "1.0.0"))
        // Stable v1.0.0 is newer than dev pre-release 1.0.0-dev.20261125
        assertTrue(AppUpdateChecker.isReleaseNewer("v1.0.0", "1.0.0-dev.20261125"))
        assertFalse(AppUpdateChecker.isReleaseNewer("v1.0.0-rc.1", "1.0.0"))
    }

    @Test
    fun isAllowedReleaseHtmlUrl_blocksTraversalAndDisallowedHosts() {
        assertTrue(AppUpdateChecker.isAllowedReleaseHtmlUrl("https://github.com/Reiux/MoonPair/releases/tag/v1.0.0"))
        assertFalse(AppUpdateChecker.isAllowedReleaseHtmlUrl("https://github.com/Reiux/MoonPair/../../other/repo"))
        assertFalse(AppUpdateChecker.isAllowedReleaseHtmlUrl("http://github.com/Reiux/MoonPair/releases/latest"))
        assertFalse(AppUpdateChecker.isAllowedReleaseHtmlUrl("https://evil.example/Reiux/MoonPair"))
    }

    @Test
    fun extractTagFromReleaseRedirectUrl_parsesValidAndRejectsInvalid() {
        val valid = AppUpdateChecker.extractTagFromReleaseRedirectUrl(
            "https://github.com/Reiux/MoonPair/releases/tag/v1.1.0",
        )
        assertEquals("v1.1.0" to "https://github.com/Reiux/MoonPair/releases/tag/v1.1.0", valid)

        // Strips query parameters cleanly via canonical URL
        val withQuery = AppUpdateChecker.extractTagFromReleaseRedirectUrl(
            "https://github.com/Reiux/MoonPair/releases/tag/v1.0.1?ref=test",
        )
        assertEquals("v1.0.1" to "https://github.com/Reiux/MoonPair/releases/tag/v1.0.1", withQuery)

        // Non-tag redirects (no published releases), traversal, or wrong repo/host return null
        assertNull(AppUpdateChecker.extractTagFromReleaseRedirectUrl("https://github.com/Reiux/MoonPair/releases"))
        assertNull(AppUpdateChecker.extractTagFromReleaseRedirectUrl("https://github.com/Reiux/MoonPair/releases/tag/v1.0.0/extra"))
        assertNull(AppUpdateChecker.extractTagFromReleaseRedirectUrl("https://github.com/Other/Repo/releases/tag/v1.0.0"))
        assertNull(AppUpdateChecker.extractTagFromReleaseRedirectUrl("https://evil.example/Reiux/MoonPair/releases/tag/v1.0.0"))
        assertNull(AppUpdateChecker.extractTagFromReleaseRedirectUrl("https://github.com/Reiux/MoonPair/releases/tag/.."))
    }

    @Test
    fun evaluateTagOnlyRelease_handlesUpdateUpToDateAndEmpty() {
        val avail = AppUpdateChecker.evaluateTagOnlyRelease(
            tag = "v1.1.0",
            releaseUrl = "https://github.com/Reiux/MoonPair/releases/tag/v1.1.0",
            currentVersion = "1.0.0",
            releaseNotes = "## What's New\n- Nearby pairing popup",
        )
        assertTrue(avail is AppUpdateCheckResult.UpdateAvailable)
        avail as AppUpdateCheckResult.UpdateAvailable
        assertEquals("1.0.0", avail.currentVersion)
        assertEquals("1.1.0", avail.latestVersion)
        assertEquals("https://github.com/Reiux/MoonPair/releases/tag/v1.1.0", avail.releaseUrl)
        assertTrue(avail.releaseNotes.contains("Nearby pairing popup"))

        val upToDate = AppUpdateChecker.evaluateTagOnlyRelease(
            tag = "v1.0.0",
            releaseUrl = "https://github.com/Reiux/MoonPair/releases/tag/v1.0.0",
            currentVersion = "1.0.0",
        )
        assertTrue(upToDate is AppUpdateCheckResult.UpToDate)

        val fallbackUrl = AppUpdateChecker.evaluateTagOnlyRelease(
            tag = "v1.2.0",
            releaseUrl = "https://evil.example/phish",
            currentVersion = "1.0.0",
        )
        assertTrue(fallbackUrl is AppUpdateCheckResult.UpdateAvailable)
        assertEquals(AppUpdateChecker.RELEASES_FALLBACK_URL, (fallbackUrl as AppUpdateCheckResult.UpdateAvailable).releaseUrl)

        val empty = AppUpdateChecker.evaluateTagOnlyRelease(
            tag = "   ",
            releaseUrl = AppUpdateChecker.RELEASES_FALLBACK_URL,
            currentVersion = "1.0.0",
        )
        assertTrue(empty is AppUpdateCheckResult.NoReleasePublished)
    }
}
