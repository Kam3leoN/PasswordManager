package com.kam.kampm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LogoAssetTest {

    @Test
    fun svgLogoUsesCurrentColorAndNoEmbeddedRaster() {
        val svg = locate(
            "assets/logo.svg",
            "../assets/logo.svg"
        ).readText()
        assertTrue(svg.contains("fill=\"currentColor\""))
        assertTrue(svg.contains("<path"))
        assertFalse(svg.contains("<image"))
        assertFalse(svg.contains(".png"))
    }

    @Test
    fun svgAppAndDarkMarksStayVector() {
        val appLogo = locate(
            "assets/app-logo.svg",
            "../assets/app-logo.svg"
        ).readText()
        val dark = locate(
            "assets/logo-dark.svg",
            "../assets/logo-dark.svg"
        ).readText()
        assertTrue(appLogo.contains("<path"))
        assertTrue(dark.contains("<path"))
        assertFalse(appLogo.contains("<image"))
        assertFalse(dark.contains("<image"))
        assertFalse(appLogo.contains(".png"))
        assertFalse(dark.contains(".png"))
    }

    @Test
    fun androidLogoDrawablesStayVectorAndThemeAware() {
        val logo = locate(
            "src/main/res/drawable/ic_passwordmanager_logo.xml",
            "app/src/main/res/drawable/ic_passwordmanager_logo.xml"
        ).readText()
        val splash = locate(
            "src/main/res/drawable/ic_splash_logo.xml",
            "app/src/main/res/drawable/ic_splash_logo.xml"
        ).readText()
        val mono = locate(
            "src/main/res/drawable/ic_launcher_monochrome.xml",
            "app/src/main/res/drawable/ic_launcher_monochrome.xml"
        ).readText()
        val foreground = locate(
            "src/main/res/drawable/ic_launcher_foreground.xml",
            "app/src/main/res/drawable/ic_launcher_foreground.xml"
        ).readText()
        val svg = locate(
            "assets/logo.svg",
            "../assets/logo.svg"
        ).readText()
        val firstPath = Regex("""<path d="([^"]+)"""").find(svg)?.groupValues?.get(1)
            ?: error("logo.svg path missing")
        assertTrue(logo.contains("android:fillColor=\"#FF000000\""))
        assertFalse(logo.contains("?attr/colorControlNormal"))
        assertTrue(logo.contains(firstPath.take(48)))
        assertTrue(splash.contains("?android:attr/textColorPrimary"))
        assertTrue(splash.contains(firstPath.take(48)))
        assertTrue(mono.contains("<vector"))
        assertTrue(foreground.contains("<vector"))
        assertFalse(logo.contains(".png"))
        assertFalse(logo.contains("evenOdd"))
    }

    private fun locate(vararg candidates: String): File {
        return candidates.map(::File).firstOrNull { it.isFile }
            ?: error("Missing logo asset from ${File(".").absolutePath}")
    }
}
