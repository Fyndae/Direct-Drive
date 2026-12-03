package com.blackrose.iqoobypass.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(k: String?): ThemeMode =
            entries.firstOrNull { it.key == k } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String, val nativeName: String) {
    EN("en", "English"),
    VI("vi", "Tiếng Việt"),
    RU("ru", "Русский"),
    ZH("zh", "简体中文");

    companion object {
        fun fromCode(c: String?): AppLanguage =
            entries.firstOrNull { it.code == c } ?: EN
    }
}

object AppPrefs {
    private const val PREF_NAME = "direct_drive_prefs"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_LANG = "app_language"

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        _themeMode.value = ThemeMode.fromKey(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.key))
        _language.value = AppLanguage.fromCode(prefs.getString(KEY_LANG, AppLanguage.EN.code))
        initialized = true
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        _themeMode.value = mode
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, mode.key)
            .apply()
    }

    fun setLanguage(context: Context, lang: AppLanguage) {
        _language.value = lang
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, lang.code)
            .apply()
    }
}
