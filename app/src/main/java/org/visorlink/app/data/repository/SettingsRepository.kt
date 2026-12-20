package org.visorlink.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import org.visorlink.app.data.model.AppTheme
import org.visorlink.app.data.model.ColorPreset
import org.visorlink.app.data.model.ThemeMode
import org.visorlink.app.utils.AppLanguage
import org.visorlink.app.utils.LocaleHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(private val context: Context) : SharedPreferences.OnSharedPreferenceChangeListener {
    private val PREFS_NAME = "visorlink_settings"
    private val KEY_THEME = "app_theme"
    private val KEY_THEME_MODE = "theme_mode"
    private val KEY_COLOR_PRESET = "color_preset"
    private val KEY_HAPTIC = "haptic_feedback"
    private val KEY_NOTIF = "notifications_enabled"
    private val KEY_LANGUAGE = "app_language"
    private val KEY_DYNAMIC_INPUT = "dynamic_chat_input"
    private val KEY_DISCOVER_ENABLED = "discover_enabled"
    private val KEY_MUSIC_ENABLED = "music_enabled"
    private val KEY_ONBOARDING_VER = "onboarding_version"
    private val KEY_DEBUG_SHOW_IDS = "debug_show_ids"
    private val KEY_WINTER_THEME_USER = "winter_theme_user_enabled"
    private val KEY_WINTER_POPUP_SEEN = "winter_theme_popup_seen_v3_2027"
    private val KEY_COMPACT_CHAT_LIST = "compact_chat_list"
    private val CURRENT_ONBOARDING_VERSION = 1

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _appTheme = MutableStateFlow(
        try { AppTheme.valueOf(prefs.getString(KEY_THEME, AppTheme.BIOLUME.name)!!).takeIf { it.selectable } ?: AppTheme.BIOLUME }
        catch (e: Exception) { AppTheme.BIOLUME }
    )
    val appTheme: StateFlow<AppTheme> = _appTheme.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _colorPreset = MutableStateFlow(ColorPreset.valueOf(prefs.getString(KEY_COLOR_PRESET, ColorPreset.DEFAULT.name)!!))
    val colorPreset: StateFlow<ColorPreset> = _colorPreset.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTIC, true))
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIF, true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _dynamicChatInput = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC_INPUT, true))
    val dynamicChatInput: StateFlow<Boolean> = _dynamicChatInput.asStateFlow()


    private val _discoverEnabled = MutableStateFlow(prefs.getBoolean(KEY_DISCOVER_ENABLED, true))
    val discoverEnabled: StateFlow<Boolean> = _discoverEnabled.asStateFlow()

    private val _musicEnabled = MutableStateFlow(prefs.getBoolean(KEY_MUSIC_ENABLED, true))
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private val _showOnboarding = MutableStateFlow(prefs.getInt(KEY_ONBOARDING_VER, 0) < CURRENT_ONBOARDING_VERSION)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null) ?: AppLanguage.SYSTEM.code))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _showDebugIds = MutableStateFlow(prefs.getBoolean(KEY_DEBUG_SHOW_IDS, false))
    val showDebugIds: StateFlow<Boolean> = _showDebugIds.asStateFlow()

    private val _winterThemeEnabled = MutableStateFlow(prefs.getBoolean(KEY_WINTER_THEME_USER, true))
    val winterThemeEnabled: StateFlow<Boolean> = _winterThemeEnabled.asStateFlow()

    private val _winterPopupSeen = MutableStateFlow(prefs.getBoolean(KEY_WINTER_POPUP_SEEN, false))
    val winterPopupSeen: StateFlow<Boolean> = _winterPopupSeen.asStateFlow()

    private val _compactChatList = MutableStateFlow(prefs.getBoolean(KEY_COMPACT_CHAT_LIST, false))
    val compactChatList: StateFlow<Boolean> = _compactChatList.asStateFlow()

    init {
        prefs.registerOnSharedPreferenceChangeListener(this)
        LocaleHelper.applyLanguage(_language.value)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null) return
        when (key) {
            KEY_THEME -> {
                val themeStr = sharedPreferences.getString(KEY_THEME, AppTheme.BIOLUME.name)
                _appTheme.value = try { AppTheme.valueOf(themeStr!!).takeIf { it.selectable } ?: AppTheme.BIOLUME } catch (e: Exception) { AppTheme.BIOLUME }
            }
            KEY_THEME_MODE -> _themeMode.value = ThemeMode.valueOf(sharedPreferences.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!)
            KEY_COLOR_PRESET -> _colorPreset.value = ColorPreset.valueOf(sharedPreferences.getString(KEY_COLOR_PRESET, ColorPreset.DEFAULT.name)!!)
            KEY_HAPTIC -> _hapticEnabled.value = sharedPreferences.getBoolean(KEY_HAPTIC, true)
            KEY_NOTIF -> _notificationsEnabled.value = sharedPreferences.getBoolean(KEY_NOTIF, true)
            KEY_DYNAMIC_INPUT -> _dynamicChatInput.value = sharedPreferences.getBoolean(KEY_DYNAMIC_INPUT, true)
            KEY_DISCOVER_ENABLED -> _discoverEnabled.value = sharedPreferences.getBoolean(KEY_DISCOVER_ENABLED, true)
            KEY_MUSIC_ENABLED -> _musicEnabled.value = sharedPreferences.getBoolean(KEY_MUSIC_ENABLED, true)
            KEY_ONBOARDING_VER -> _showOnboarding.value = sharedPreferences.getInt(KEY_ONBOARDING_VER, 0) < CURRENT_ONBOARDING_VERSION
            KEY_DEBUG_SHOW_IDS -> _showDebugIds.value = sharedPreferences.getBoolean(KEY_DEBUG_SHOW_IDS, false)
            KEY_WINTER_THEME_USER -> _winterThemeEnabled.value = sharedPreferences.getBoolean(KEY_WINTER_THEME_USER, true)
            KEY_WINTER_POPUP_SEEN -> _winterPopupSeen.value = sharedPreferences.getBoolean(KEY_WINTER_POPUP_SEEN, false)
            KEY_COMPACT_CHAT_LIST -> _compactChatList.value = sharedPreferences.getBoolean(KEY_COMPACT_CHAT_LIST, false)
            KEY_LANGUAGE -> {
                val langStr = sharedPreferences.getString(KEY_LANGUAGE, null)
                if (langStr != null) _language.value = AppLanguage.fromCode(langStr)
            }
        }
    }

    fun setTheme(theme: AppTheme) = prefs.edit().putString(KEY_THEME, theme.name).apply()
    fun setThemeMode(mode: ThemeMode) = prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    fun setColorPreset(preset: ColorPreset) = prefs.edit().putString(KEY_COLOR_PRESET, preset.name).apply()
    fun setHaptic(enabled: Boolean) = prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    fun setNotifications(enabled: Boolean) = prefs.edit().putBoolean(KEY_NOTIF, enabled).apply()
    fun setDynamicChatInput(enabled: Boolean) = prefs.edit().putBoolean(KEY_DYNAMIC_INPUT, enabled).apply()
    fun setDiscoverEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_DISCOVER_ENABLED, enabled).apply()
    fun setMusicEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_MUSIC_ENABLED, enabled).apply()
    fun setShowDebugIds(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEBUG_SHOW_IDS, enabled).apply()
        _showDebugIds.value = enabled
    }
    fun setWinterThemeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WINTER_THEME_USER, enabled).apply()
        _winterThemeEnabled.value = enabled
    }
    fun markWinterPopupSeen() {
        prefs.edit().putBoolean(KEY_WINTER_POPUP_SEEN, true).apply()
        _winterPopupSeen.value = true
    }
    fun setCompactChatList(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COMPACT_CHAT_LIST, enabled).apply()
        _compactChatList.value = enabled
    }
    fun completeOnboarding() = prefs.edit().putInt(KEY_ONBOARDING_VER, CURRENT_ONBOARDING_VERSION).apply()
    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        LocaleHelper.applyLanguage(language)
    }

    fun release() {
        prefs.unregisterOnSharedPreferenceChangeListener(this)
    }
}
