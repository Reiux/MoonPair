package com.reiux.moonpair.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PerAppProfileMonitorTest {

    @Test
    fun foregroundPackageFilter_ignoresLaunchersUnlessExplicitlyConfigured() {
        val ownPkg = "com.reiux.moonpair"
        val launchers = setOf("com.miui.home", "com.google.android.apps.nexuslauncher")

        // Own app, SystemUI, and installed Home launchers are ignored to prevent revert flicker
        assertTrue(PerAppProfileMonitor.shouldIgnoreForegroundPackage(ownPkg, ownPkg, launchers, emptySet()))
        assertTrue(PerAppProfileMonitor.shouldIgnoreForegroundPackage("com.android.systemui", ownPkg, launchers, emptySet()))
        assertTrue(PerAppProfileMonitor.shouldIgnoreForegroundPackage("com.miui.home", ownPkg, launchers, emptySet()))

        // Normal user apps trigger evaluation
        assertFalse(PerAppProfileMonitor.shouldIgnoreForegroundPackage("com.spotify.music", ownPkg, launchers, emptySet()))

        // Explicit user rule targeting a launcher is still honored
        assertFalse(
            PerAppProfileMonitor.shouldIgnoreForegroundPackage(
                fgPkg = "com.miui.home",
                ownPkg = ownPkg,
                launcherPackages = launchers,
                configuredRulePackages = setOf("com.miui.home"),
            ),
        )
    }
}
