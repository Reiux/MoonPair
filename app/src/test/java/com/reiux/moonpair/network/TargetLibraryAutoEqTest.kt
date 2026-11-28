package com.reiux.moonpair.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetLibraryAutoEqTest {

    @Test
    fun parseAutoEqIndexHandlesParenthesesRigsAndSkipsCrinacle() {
        val sample = """
            # Index
            - [1Custom SA02](./crinacle/711%20in-ear/1Custom%20SA02) by crinacle on 711
            - [1MORE Aero (ANC Off)](./HypetheSonics/GRAS%20RA0045%20in-ear/1MORE%20Aero%20(ANC%20Off)) by HypetheSonics on GRAS RA0045
            - [64 Audio A12t (m15 Apex module)](./oratory1990/in-ear/64%20Audio%20A12t%20(m15%20Apex%20module)) by oratory1990
            - [Apple AirPods Pro 2](./Rtings/Bruel%20%26%20Kjaer%205128%20in-ear/Apple%20AirPods%20Pro%202) by Rtings on Bruel & Kjaer 5128
            - [Sennheiser HD 600](./Rtings/HMS%20II.3%20over-ear/Sennheiser%20HD%20600) by Rtings on HMS II.3
            - [Apple AirPods 3](./Super%20Review/earbud/Apple%20AirPods%203) by Super Review
        """.trimIndent()

        val parsed = TargetLibraryRepository.parseAutoEqIndex(sample)
        assertEquals(5, parsed.size)

        val aero = parsed[0]
        assertEquals("1MORE Aero (ANC Off)", aero.name)
        assertEquals("HypetheSonics", aero.measurer)
        assertEquals(TargetFormFactor.IN_EAR, aero.formFactor)
        assertEquals("GRAS RA0045", aero.rig)
        assertEquals("measurements/HypetheSonics/data/in-ear/GRAS RA0045/1MORE Aero (ANC Off).csv", aero.autoEqCsvPath)

        val a12t = parsed[1]
        assertEquals("64 Audio A12t (m15 Apex module)", a12t.name)
        assertEquals("Oratory1990", a12t.measurer)
        assertEquals("measurements/oratory1990/data/in-ear/64 Audio A12t (m15 Apex module).csv", a12t.autoEqCsvPath)

        val airpods5128 = parsed[2]
        assertEquals("Rtings", airpods5128.measurer)
        assertEquals("B&K 5128", airpods5128.rig)
        assertEquals("measurements/rtings/data/in-ear/Bruel & Kjaer 5128/Apple AirPods Pro 2.csv", airpods5128.autoEqCsvPath)

        val hd600 = parsed[3]
        assertEquals(TargetFormFactor.OVER_EAR, hd600.formFactor)
        assertEquals("HMS II.3", hd600.rig)
        assertEquals("measurements/Rtings/data/over-ear/HMS II.3/Sennheiser HD 600.csv", hd600.autoEqCsvPath)

        val earbud = parsed[4]
        assertEquals("Super Review", earbud.measurer)
        assertEquals(TargetFormFactor.EARBUD, earbud.formFactor)
    }

    @Test
    fun builtInReferenceTargetsNormalizeCleanlyOffline() {
        val builtIns = TargetLibraryRepository.builtInReferenceTargets()
        assertTrue(builtIns.size >= 6)
        builtIns.forEach { entry ->
            val pts = entry.builtInPoints
            assertNotNull("Built-in target ${entry.name} must carry offline points", pts)
            val curve = TargetLibraryRepository.normalizeAt1kHz(entry.name, pts!!)
            assertNotNull(curve)
            assertEquals(110, curve!!.points.size)
            assertEquals(0.0, curve.splAt(1000.0), 0.15)
        }
    }

    @Test
    fun csvFormatParsesFrequencyRawColumns() {
        val csv = """
            frequency,raw
            20.00,5.0
            40.00,4.5
            80.00,3.0
            160.00,1.0
            320.00,-1.0
            640.00,-0.5
            1000.00,0.0
            2000.00,5.0
            4000.00,7.5
            8000.00,3.0
            16000.00,-6.0
        """.trimIndent()
        val curve = TargetLibraryRepository.parseRewTxt("Test CSV", csv)
        assertNotNull(curve)
        assertEquals(0.0, curve!!.splAt(1000.0), 0.1)
        assertEquals(5.0, curve.splAt(2000.0), 0.25)
    }
}
