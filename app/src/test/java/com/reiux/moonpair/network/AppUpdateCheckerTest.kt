package com.reiux.moonpair.network

import org.junit.Assert.assertFalse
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
}
