package com.sift.sms.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sift.sms.domain.model.AppIcon
import com.sift.sms.domain.model.AppPreferences
import com.sift.sms.domain.model.NotificationPrivacy
import com.sift.sms.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.siftDataStore: DataStore<Preferences> by preferencesDataStore(name = "sift_preferences")

@Singleton
class PreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val APP_ICON = stringPreferencesKey("app_icon")
        val NOTIFICATION_PRIVACY = stringPreferencesKey("notification_privacy")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val PROMO_NOTIFICATIONS = booleanPreferencesKey("promo_notifications")
        val DEFAULT_SIM_ID = intPreferencesKey("default_sim_id")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val LINK_COPY_WARNING = booleanPreferencesKey("link_copy_warning")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
    }

    val preferences: Flow<AppPreferences> = context.siftDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            colorPalette = com.sift.sms.domain.model.ColorPaletteTheme.fromId(prefs[Keys.COLOR_PALETTE]),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            appIcon = AppIcon.fromId(prefs[Keys.APP_ICON]),
            notificationPrivacy = NotificationPrivacy.fromId(prefs[Keys.NOTIFICATION_PRIVACY]),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            promoNotificationsEnabled = prefs[Keys.PROMO_NOTIFICATIONS] ?: false,
            defaultSimId = prefs[Keys.DEFAULT_SIM_ID] ?: -1,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            linkCopyWarningEnabled = prefs[Keys.LINK_COPY_WARNING] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.siftDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setColorPalette(palette: com.sift.sms.domain.model.ColorPaletteTheme) {
        context.siftDataStore.edit { it[Keys.COLOR_PALETTE] = palette.id }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.siftDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAppIcon(icon: AppIcon) {
        context.siftDataStore.edit { it[Keys.APP_ICON] = icon.id }
    }

    suspend fun setNotificationPrivacy(privacy: NotificationPrivacy) {
        context.siftDataStore.edit { it[Keys.NOTIFICATION_PRIVACY] = privacy.id }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.siftDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPromoNotificationsEnabled(enabled: Boolean) {
        context.siftDataStore.edit { it[Keys.PROMO_NOTIFICATIONS] = enabled }
    }

    suspend fun setDefaultSimId(simId: Int) {
        context.siftDataStore.edit { it[Keys.DEFAULT_SIM_ID] = simId }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.siftDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setLinkCopyWarningEnabled(enabled: Boolean) {
        context.siftDataStore.edit { it[Keys.LINK_COPY_WARNING] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.siftDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.siftDataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP] = timestamp }
    }
}
