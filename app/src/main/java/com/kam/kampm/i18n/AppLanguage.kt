package com.kam.kampm.i18n

/**
 * In-app languages. English is the default regardless of the device locale.
 */
enum class AppLanguage(val storageKey: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    FRENCH("fr", "Français");

    companion object {
        val DEFAULT: AppLanguage = ENGLISH

        fun fromStorage(raw: String?): AppLanguage {
            if (raw.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: DEFAULT
        }
    }
}
