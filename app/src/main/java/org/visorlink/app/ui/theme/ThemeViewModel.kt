package org.visorlink.app.ui.theme

import androidx.lifecycle.ViewModel
import org.visorlink.app.data.model.AppTheme
import org.visorlink.app.data.model.ColorPreset
import org.visorlink.app.data.model.ThemeMode
import org.visorlink.app.data.repository.SettingsRepository
import org.visorlink.app.utils.AppLanguage
import kotlinx.coroutines.flow.StateFlow

class ThemeViewModel(private val repository: SettingsRepository) : ViewModel() {
    val appTheme: StateFlow<AppTheme> = repository.appTheme
    val themeMode: StateFlow<ThemeMode> = repository.themeMode
    val colorPreset: StateFlow<ColorPreset> = repository.colorPreset
    val hapticEnabled: StateFlow<Boolean> = repository.hapticEnabled
    val notificationsEnabled: StateFlow<Boolean> = repository.notificationsEnabled
    val dynamicChatInput: StateFlow<Boolean> = repository.dynamicChatInput
    val discoverEnabled: StateFlow<Boolean> = repository.discoverEnabled
    val musicEnabled: StateFlow<Boolean> = repository.musicEnabled
    val showOnboarding: StateFlow<Boolean> = repository.showOnboarding
    val language: StateFlow<AppLanguage> = repository.language
    val showDebugIds: StateFlow<Boolean> = repository.showDebugIds
    val winterThemeEnabled: StateFlow<Boolean> = repository.winterThemeEnabled
    val winterPopupSeen: StateFlow<Boolean> = repository.winterPopupSeen
    val compactChatList: StateFlow<Boolean> = repository.compactChatList

    fun setTheme(theme: AppTheme) = repository.setTheme(theme)
    fun setThemeMode(mode: ThemeMode) = repository.setThemeMode(mode)
    fun setColorPreset(preset: ColorPreset) = repository.setColorPreset(preset)
    fun setHaptic(enabled: Boolean) = repository.setHaptic(enabled)
    fun setNotifications(enabled: Boolean) = repository.setNotifications(enabled)
    fun setDynamicChatInput(enabled: Boolean) = repository.setDynamicChatInput(enabled)
    fun setDiscoverEnabled(enabled: Boolean) = repository.setDiscoverEnabled(enabled)
    fun setMusicEnabled(enabled: Boolean) = repository.setMusicEnabled(enabled)
    fun setShowDebugIds(enabled: Boolean) = repository.setShowDebugIds(enabled)
    fun setWinterThemeEnabled(enabled: Boolean) = repository.setWinterThemeEnabled(enabled)
    fun markWinterPopupSeen() = repository.markWinterPopupSeen()
    fun setCompactChatList(enabled: Boolean) = repository.setCompactChatList(enabled)
    fun completeOnboarding() = repository.completeOnboarding()
    fun setLanguage(language: AppLanguage) = repository.setLanguage(language)
}