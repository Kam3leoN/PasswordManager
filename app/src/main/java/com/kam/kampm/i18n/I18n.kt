package com.kam.kampm.i18n

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import com.kam.kampm.data.VaultPreferencesManager

/** Current in-app language. Defaults to English until [VaultPreferencesManager] is read. */
val LocalAppLanguage = compositionLocalOf { AppLanguage.DEFAULT }

/**
 * Translates a canonical English UI string for the active language.
 * Unknown strings fall back to the English source so a missing entry never blanks the UI.
 */
object I18n {
    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.DEFAULT

    fun translate(language: AppLanguage, english: String): String {
        if (english.isEmpty() || language == AppLanguage.ENGLISH) return english
        return when (language) {
            AppLanguage.ENGLISH -> english
            AppLanguage.FRENCH -> FrenchCatalog.lookup(english) ?: english
        }
    }

    fun t(context: Context, english: String): String {
        val language = VaultPreferencesManager.getInstance(context).getAppLanguage()
        currentLanguage = language
        return translate(language, english)
    }
}

/**
 * Translates using the last language applied by [I18n] / Settings.
 * Safe to call from ViewModels, snackbars, and Compose.
 */
fun tr(english: String): String = I18n.translate(I18n.currentLanguage, english)

/**
 * Translates a template that uses `%s` / `%d` placeholders, then formats it.
 * Templates stay stable for the French catalog even when values change.
 */
fun trf(template: String, vararg args: Any?): String {
    val translated = tr(template)
    return try {
        String.format(translated, *args)
    } catch (_: Exception) {
        translated
    }
}
