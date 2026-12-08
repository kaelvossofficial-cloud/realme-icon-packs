package com.tahirlabs.liquidglass.ios.pack

import com.tahirlabs.liquidglass.ios.pack.data.PackRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterExportTest {

    @Test
    fun toDrawableName_avoidsDoublePrefix() {
        assertEquals("ic_android_generic", PackRepository.toDrawableName("ic_android_generic"))
        assertEquals("ic_flutter_generic", PackRepository.toDrawableName("ic_flutter_generic"))
        assertEquals("ic_fallback_generic", PackRepository.toDrawableName("ic_fallback_generic"))
        assertEquals("ic_liquid_glass_app", PackRepository.toDrawableName("liquid_glass_app"))
        assertEquals("ic_gemini", PackRepository.toDrawableName("gemini"))
    }

    @Test
    fun sanitizeSlug_producesValidAndroidResourceNames() {
        assertEquals("glass_notes", PackRepository.sanitizeSlug("Glass Notes!"))
        assertEquals("app_1password", PackRepository.sanitizeSlug("1Password"))
        assertEquals("custom_app", PackRepository.sanitizeSlug("   "))
    }

    @Test
    fun formatSingleAppFilterLine_generatesExpectedXml() {
        val xml = PackRepository.formatSingleAppFilterLine(
            label = "Sample -- Glass App",
            packageName = "com.example.glass",
            activityName = "com.example.glass.MainActivity",
        )
        assertTrue(xml.contains("<!-- Sample - Glass App -->"))
        assertTrue(
            xml.contains(
                "<item component=\"ComponentInfo{com.example.glass/com.example.glass.MainActivity}\" drawable=\"ic_sample_glass_app\" />",
            ),
        )
    }
}
