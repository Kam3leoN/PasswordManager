package com.kam.kampm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the cold-start crash where the first Compose frame inflated
 * [ic_passwordmanager_logo] with AppCompat `?attr/colorControlNormal`
 * while MainActivity still uses a platform Material theme.
 */
class StartupCrashGuardTest {

    @Test
    fun platformMaterialThemeDoesNotInflateAppCompatLogoAttributes() {
        val themes = listOf(
            "src/main/res/values/themes.xml",
            "src/main/res/values-night/themes.xml",
            "src/main/res/values-v31/themes.xml",
            "src/main/res/values-night-v31/themes.xml"
        ).map { locate(it, "app/$it") }

        themes.forEach { file ->
            val xml = file.readText()
            assertTrue(
                "${file.name} must keep a platform Material parent",
                xml.contains("parent=\"android:Theme.Material")
            )
            assertFalse(
                "${file.name} must not silently switch to AppCompat",
                xml.contains("Theme.AppCompat")
            )
        }

        val logo = locate(
            "src/main/res/drawable/ic_passwordmanager_logo.xml",
            "app/src/main/res/drawable/ic_passwordmanager_logo.xml"
        ).readText()
        assertFalse(logo.contains("?attr/colorControlNormal"))
        assertTrue(logo.contains("#FF000000"))
    }

    @Test
    fun sqlCipherReleaseIsCompatibleWithRoomSupportSqlite() {
        val toml = locate(
            "../gradle/libs.versions.toml",
            "gradle/libs.versions.toml"
        ).readText()
        val sqlcipher = Regex("""sqlcipher\s*=\s*"(\d+)\.(\d+)\.(\d+)"""")
            .find(toml)
            ?: error("sqlcipher version missing")
        val major = sqlcipher.groupValues[1].toInt()
        val minor = sqlcipher.groupValues[2].toInt()
        assertTrue(
            "sqlcipher-android must be >= 4.18.0 so Room can open the vault at launch",
            major > 4 || (major == 4 && minor >= 18)
        )
    }

    private fun locate(vararg candidates: String): File {
        return candidates.map(::File).firstOrNull { it.isFile }
            ?: error("Missing file from ${File(".").absolutePath}: ${candidates.joinToString()}")
    }
}
