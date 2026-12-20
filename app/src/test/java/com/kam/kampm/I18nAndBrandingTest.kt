package com.kam.kampm

import com.kam.kampm.i18n.AppLanguage
import com.kam.kampm.i18n.FrenchCatalog
import com.kam.kampm.i18n.I18n
import com.kam.kampm.security.MasterPasswordManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nAndBrandingTest {

    @Test
    fun defaultLanguageIsEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.DEFAULT)
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStorage(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStorage("de"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromStorage("fr"))
    }

    @Test
    fun englishLeavesSourceStringsUnchanged() {
        assertEquals("Settings", I18n.translate(AppLanguage.ENGLISH, "Settings"))
        assertEquals("PasswordManager", AppBranding.APP_NAME)
        assertEquals("Kam3leoN · Cédric MALZAT", AppBranding.AUTHOR_DISPLAY)
    }

    @Test
    fun frenchCatalogTranslatesCoreChrome() {
        assertEquals("Réglages", I18n.translate(AppLanguage.FRENCH, "Settings"))
        assertEquals("Annuler", I18n.translate(AppLanguage.FRENCH, "Cancel"))
        assertEquals("Langue", I18n.translate(AppLanguage.FRENCH, "Language"))
        assertEquals("Développé par", I18n.translate(AppLanguage.FRENCH, "Developed by"))
        assertEquals(
            "Choisir ou rechercher les mots de passe enregistrés",
            I18n.translate(AppLanguage.FRENCH, "Choose or search saved passwords")
        )
        assertTrue(FrenchCatalog.size() > 400)
    }

    @Test
    fun unknownFrenchKeyFallsBackToEnglish() {
        assertEquals("Totally unknown UI token", I18n.translate(AppLanguage.FRENCH, "Totally unknown UI token"))
    }

    @Test
    fun recoveryCandidatesAcceptPmAndLegacyAipos() {
        val raw = "CDEFHJKLMNPRTUVW"
        val kampm = MasterPasswordManager.recoveryKeyCandidates("KAMPM$raw")
        val pm = MasterPasswordManager.recoveryKeyCandidates("PM$raw")
        val legacy = MasterPasswordManager.recoveryKeyCandidates("AIPOS$raw")
        val bare = MasterPasswordManager.recoveryKeyCandidates(raw)
        assertTrue(kampm.contains(raw))
        assertTrue(pm.contains(raw))
        assertTrue(legacy.contains(raw))
        assertTrue(bare.contains("KAMPM$raw"))
        assertTrue(bare.contains("PM$raw"))
        assertTrue(bare.contains("AIPOS$raw"))
        assertEquals("KAMPM", AppBranding.RECOVERY_KEY_PREFIX)
        assertEquals("com.kam.kampm", AppBranding.APPLICATION_ID)
        assertFalse(pm.contains("PasswordManager$raw"))
    }
}
