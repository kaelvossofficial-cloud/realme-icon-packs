package com.tahirlabs.starrycaveat.pack

import com.tahirlabs.starrycaveat.pack.data.PackRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterExportTest {

    @Test
    fun toDrawableName_avoidsDoublePrefix() {
        assertEquals("ic_android_generic", PackRepository.toDrawableName("ic_android_generic"))
        assertEquals("ic_flutter_generic", PackRepository.toDrawableName("ic_flutter_generic"))
        assertEquals("ic_fallback_generic", PackRepository.toDrawableName("ic_fallback_generic"))
        assertEquals("ic_easypaisa", PackRepository.toDrawableName("easypaisa"))
        assertEquals("ic_clock", PackRepository.toDrawableName("clock"))
    }

    @Test
    fun sanitizeSlug_producesValidAndroidResourceNames() {
        assertEquals("my_new_app", PackRepository.sanitizeSlug("My New App!"))
        assertEquals("app_1password", PackRepository.sanitizeSlug("1Password"))
        assertEquals("custom_app", PackRepository.sanitizeSlug("   "))
    }

    @Test
    fun formatSingleAppFilterLine_generatesExpectedXml() {
        val xml = PackRepository.formatSingleAppFilterLine(
            label = "Sample -- App",
            packageName = "com.example.pkg",
            activityName = "com.example.pkg.MainActivity",
        )
        assertTrue(xml.contains("<!-- Sample - App -->"))
        assertTrue(
            xml.contains(
                "<item component=\"ComponentInfo{com.example.pkg/com.example.pkg.MainActivity}\" drawable=\"ic_sample_app\" />",
            ),
        )
    }
}
