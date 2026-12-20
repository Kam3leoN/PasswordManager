# PasswordManager — R8 optimization & shrinking rules
#
# Open-source / F-Droid friendly configuration:
# Keeps full R8 bytecode optimization, Compose inlining, dead-code elimination,
# and unused icon/resource shrinking while keeping class/method names readable
# in crash reports and preserving compatibility with encrypted PasswordManager backups.

-dontobfuscate
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Respect @androidx.annotation.Keep everywhere
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Gson encrypted backup DTOs (serialized/deserialized by field name)
-keep class com.kam.kampm.ui.viewmodels.BackupPayload { *; }
-keep class com.kam.kampm.ui.viewmodels.AppSettingsBackup { *; }
-keep class com.kam.kampm.ui.viewmodels.CategoryBackup { *; }
-keep class com.kam.kampm.ui.viewmodels.PasswordBackup { *; }
-keep class com.kam.kampm.ui.viewmodels.ApiKeyBackup { *; }
-keep class com.kam.kampm.ui.viewmodels.PasskeyBackup { *; }

# Persisted enums resolved via valueOf() from SharedPreferences, Room, and backups
-keep enum com.kam.kampm.data.SortOption { *; }
-keep enum com.kam.kampm.data.AppThemeMode { *; }
-keep enum com.kam.kampm.i18n.AppLanguage { *; }
-keep enum com.kam.kampm.data.CategoryType { *; }
-keep enum com.kam.kampm.security.GeneratorMode { *; }
-keep enum com.kam.kampm.security.SeparatorPreset { *; }

# Compile-time-only JSR-305 annotations referenced by Tink (androidx.security:security-crypto)
-dontwarn javax.annotation.Nullable
-dontwarn javax.annotation.concurrent.GuardedBy

-keep class net.zetetic.database.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

