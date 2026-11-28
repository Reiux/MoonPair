package com.reiux.moonpair.network

import com.reiux.moonpair.prefs.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class TargetNameLocalizerTest {

    @Test
    fun moondropBilingualNamesStripRedundantAliases() {
        assertEquals("CHU 3 5128", TargetNameLocalizer.localizeNameOfflineEn("CHU 3   竹3   5128 "))
        assertEquals("METEOR 5128", TargetNameLocalizer.localizeNameOfflineEn("METEOR 流星 5128"))
        assertEquals("SKYLAND 5128", TargetNameLocalizer.localizeNameOfflineEn("SKYLAND 天空之城 5128"))
        assertEquals("LAN II (REF) 5128", TargetNameLocalizer.localizeNameOfflineEn("LAN Ⅱ_ref 兰2 （REF版） 5128"))
        assertEquals("HORIZON with DLC Pads", TargetNameLocalizer.localizeNameOfflineEn("HORIZON&DLC 水平线增设DLC耳罩"))
        assertEquals("Blessing3L Luo Tianyi Ed. 5128", TargetNameLocalizer.localizeNameOfflineEn("Blessing3L 洛天依联名 5128"))
        assertEquals("dusk 4195 DSP Default", TargetNameLocalizer.localizeNameOfflineEn("dusk 4195 dsp默认"))
        assertEquals("dusk 4195 Original FR", TargetNameLocalizer.localizeNameOfflineEn("dusk 4195 原始频响"))
        assertEquals("TAGO x Harmon", TargetNameLocalizer.localizeNameOfflineEn("TAGO x 和鸣"))
    }

    @Test
    fun huihifiNamesDeduplicateBrandsAndTranslateAudioTerms() {
        val harman = TargetNameLocalizer.localizeNameOfflineEn(
            rawName = "哈曼 哈曼曲线in-ear 2019v2（BK4128复现版本） - 默认调音模式",
            rawBrand = "哈曼",
        )
        assertEquals("Harman Target In-Ear 2019v2 (B&K 4128) - Default", harman)
        assertEquals("Harman", TargetNameLocalizer.localizeBrandOfflineEn("哈曼"))

        val garden = TargetNameLocalizer.localizeNameOfflineEn(
            rawName = "水月雨 MoonDrop 水月雨MoonDrop 万华镜 the garden - 自适应降噪 透明白柱套",
            rawBrand = "水月雨 MoonDrop",
        )
        assertEquals("MOONDROP The Garden - Adaptive ANC Clear Silicone Tips", garden)
        assertEquals("MOONDROP", TargetNameLocalizer.localizeBrandOfflineEn("水月雨 MoonDrop"))

        val sony = TargetNameLocalizer.localizeNameOfflineEn(
            rawName = "索尼 SONY 索尼  IER-M500 （复测版） - 默认调音模式",
            rawBrand = "索尼 SONY",
        )
        assertEquals("SONY IER-M500 (Retest) - Default", sony)
        assertEquals("SONY", TargetNameLocalizer.localizeBrandOfflineEn("索尼 SONY"))

        val hifiman = TargetNameLocalizer.localizeNameOfflineEn(
            rawName = "海菲曼 HIFIMAN Hifiman HE6 Remastered复刻版 - 6.35mm接口",
            rawBrand = "海菲曼 HIFIMAN",
        )
        assertEquals("HIFIMAN HE6 Remastered - 6.35mm", hifiman)
        assertEquals("HIFIMAN", TargetNameLocalizer.localizeBrandOfflineEn("海菲曼 HIFIMAN"))
    }

    @Test
    fun simplifiedChinesePreservesOriginalNames() {
        val sample = listOf(
            TargetLibraryEntry(
                id = "md:1",
                name = "METEOR 流星 5128",
                category = TargetCategory.BRAND,
                source = TargetSource.MOONDROP,
                brandTitle = "MOONDROP",
            ),
        )
        val zh = TargetNameLocalizer.localizeCatalog(sample, AppLanguage.CHINESE_SIMPLIFIED, Locale.US)
        assertEquals("METEOR 流星 5128", zh.first().name)
        assertTrue(TargetNameLocalizer.activeTargetLang(AppLanguage.CHINESE_SIMPLIFIED, Locale.US) == null)
        assertEquals("en", TargetNameLocalizer.activeTargetLang(AppLanguage.ENGLISH, Locale.SIMPLIFIED_CHINESE))
        assertFalse(TargetNameLocalizer.localizeNameOfflineEn("CHU II 竹II 4195").contains("竹"))
    }
}
