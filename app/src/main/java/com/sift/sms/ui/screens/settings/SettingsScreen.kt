package com.sift.sms.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.BuildConfig
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.AppPreferences
import com.sift.sms.domain.model.NotificationPrivacy
import com.sift.sms.domain.model.SimInfo
import com.sift.sms.domain.model.ThemeMode
import com.sift.sms.sms.SimHelper
import com.sift.sms.sms.SmsRoleHelper
import com.sift.sms.ui.components.SettingsRow
import com.sift.sms.ui.components.SettingsSectionHeader
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefsDataSource: PreferencesDataSource,
    private val repository: SmsRepository,
    val roleHelper: SmsRoleHelper,
    simHelper: SimHelper
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = prefsDataSource.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    val activeSims: List<SimInfo> = simHelper.getActiveSims()

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        prefsDataSource.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch {
        prefsDataSource.setUseDynamicColor(enabled)
    }

    fun setNotificationPrivacy(privacy: NotificationPrivacy) = viewModelScope.launch {
        prefsDataSource.setNotificationPrivacy(privacy)
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsDataSource.setNotificationsEnabled(enabled)
    }

    fun setPromoNotifications(enabled: Boolean) = viewModelScope.launch {
        prefsDataSource.setPromoNotificationsEnabled(enabled)
    }

    fun setDefaultSim(simId: Int) = viewModelScope.launch {
        prefsDataSource.setDefaultSimId(simId)
    }

    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch {
        prefsDataSource.setBiometricLockEnabled(enabled)
    }

    fun setLinkCopyWarning(enabled: Boolean) = viewModelScope.launch {
        prefsDataSource.setLinkCopyWarningEnabled(enabled)
    }

    fun syncNow(onDone: (Int) -> Unit) = viewModelScope.launch {
        val count = repository.syncMessages(incremental = false)
        onDone(count)
    }
}

@Composable
fun SettingsScreen(
    onOpenBlockedSenders: () -> Unit,
    onRequestDefaultSms: () -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val isDefault = viewModel.roleHelper.isDefaultSmsApp()

    var showThemeSheet by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showSimSheet by remember { mutableStateOf(false) }
    var showPrivacyDashboard by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.md)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Appearance
        item {
            SettingsSectionHeader(title = "Appearance")
            SettingsRow(
                icon = Icons.Rounded.DarkMode,
                title = "Theme",
                subtitle = prefs.themeMode.label,
                onClick = { showThemeSheet = true }
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "Dynamic color",
                    subtitle = "Match wallpaper colors (Material You)",
                    trailing = {
                        Switch(
                            checked = prefs.useDynamicColor,
                            onCheckedChange = viewModel::setDynamicColor
                        )
                    }
                )
            }
        }

        // Notifications
        item {
            SettingsSectionHeader(title = "Notifications")
            SettingsRow(
                icon = Icons.Rounded.Notifications,
                title = "Incoming notifications",
                subtitle = "Alerts for personal, OTP, and finance messages",
                trailing = {
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = viewModel::setNotificationsEnabled
                    )
                }
            )
            SettingsRow(
                icon = Icons.Rounded.LocalOffer,
                title = "Promotional alerts",
                subtitle = "Keep offers quiet by default",
                trailing = {
                    Switch(
                        checked = prefs.promoNotificationsEnabled,
                        onCheckedChange = viewModel::setPromoNotifications
                    )
                }
            )
            SettingsRow(
                icon = Icons.Rounded.PrivacyTip,
                title = "Preview privacy",
                subtitle = prefs.notificationPrivacy.label,
                onClick = { showPrivacySheet = true }
            )
        }

        // Messaging
        item {
            SettingsSectionHeader(title = "Messaging")
            SettingsRow(
                icon = Icons.Rounded.Sms,
                title = "Default SMS app",
                subtitle = if (isDefault) "Sift is your default SMS app" else "Tap to set Sift as default",
                iconTint = if (isDefault) SiftTheme.colors.success else MaterialTheme.colorScheme.primary,
                onClick = { if (!isDefault) onRequestDefaultSms() }
            )
            if (viewModel.activeSims.size > 1) {
                val activeLabel = viewModel.activeSims
                    .firstOrNull { it.subscriptionId == prefs.defaultSimId }
                    ?.displayName ?: "Ask every time"
                SettingsRow(
                    icon = Icons.Rounded.SimCard,
                    title = "Default SIM",
                    subtitle = activeLabel,
                    onClick = { showSimSheet = true }
                )
            }
            SettingsRow(
                icon = Icons.Rounded.Block,
                title = "Blocked senders",
                subtitle = "Manage silenced numbers",
                onClick = onOpenBlockedSenders
            )
            SettingsRow(
                icon = Icons.Rounded.Sync,
                title = "Full inbox resync",
                subtitle = "Re-import messages from Android SMS provider",
                onClick = {
                    viewModel.syncNow { threads ->
                        scope.launch {
                            snackbarHostState.showSnackbar("Synced $threads conversations")
                        }
                    }
                }
            )
        }

        // Privacy & Security
        item {
            SettingsSectionHeader(title = "Privacy & Security")
            val context = androidx.compose.ui.platform.LocalContext.current
            SettingsRow(
                icon = Icons.Rounded.Fingerprint,
                title = "Biometric app lock",
                subtitle = "Require fingerprint, face, or device PIN to open Sift",
                trailing = {
                    Switch(
                        checked = prefs.biometricLockEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                val bm = androidx.biometric.BiometricManager.from(context)
                                val auth = androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                    androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                                if (bm.canAuthenticate(auth) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
                                    viewModel.setBiometricLock(true)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Biometric lock enabled. Sift will lock when you leave the app.")
                                    }
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Set up a fingerprint, face unlock, or screen lock in Android Settings first.")
                                    }
                                }
                            } else {
                                viewModel.setBiometricLock(false)
                            }
                        }
                    )
                }
            )
            SettingsRow(
                icon = Icons.Rounded.PrivacyTip,
                title = "Warn before copying links",
                subtitle = "Show a safety prompt when copying URLs from SMS",
                trailing = {
                    Switch(
                        checked = prefs.linkCopyWarningEnabled,
                        onCheckedChange = viewModel::setLinkCopyWarning
                    )
                }
            )
            SettingsRow(
                icon = Icons.Rounded.Shield,
                title = "Privacy promise",
                subtitle = "Offline-first • Zero internet permission",
                iconTint = SiftTheme.colors.success,
                onClick = { showPrivacyDashboard = true }
            )
        }

        // About
        item {
            SettingsSectionHeader(title = "About")
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "Sift SMS Organizer",
                subtitle = "Version ${BuildConfig.VERSION_NAME} • Built offline-first"
            )
        }
    }

    if (showThemeSheet) {
        ModalBottomSheet(onDismissRequest = { showThemeSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm)
                )
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setThemeMode(mode)
                                showThemeSheet = false
                            }
                            .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (prefs.themeMode == mode) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (prefs.themeMode == mode) {
                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showPrivacySheet) {
        ModalBottomSheet(onDismissRequest = { showPrivacySheet = false }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = "Notification preview",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm)
                )
                NotificationPrivacy.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setNotificationPrivacy(option)
                                showPrivacySheet = false
                            }
                            .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (prefs.notificationPrivacy == option) FontWeight.SemiBold else FontWeight.Normal
                                )
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SiftTheme.colors.mutedText
                            )
                        }
                        if (prefs.notificationPrivacy == option) {
                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showSimSheet) {
        ModalBottomSheet(onDismissRequest = { showSimSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = "Default SIM",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm)
                )
                viewModel.activeSims.forEach { sim ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setDefaultSim(sim.subscriptionId)
                                showSimSheet = false
                            }
                            .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sim.displayName, style = MaterialTheme.typography.bodyLarge)
                            if (sim.carrierName.isNotBlank()) {
                                Text(
                                    sim.carrierName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SiftTheme.colors.mutedText
                                )
                            }
                        }
                        if (prefs.defaultSimId == sim.subscriptionId) {
                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyDashboard) {
        ModalBottomSheet(onDismissRequest = { showPrivacyDashboard = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SiftSpacing.md, end = SiftSpacing.md, bottom = 32.dp)
            ) {
                Text("Privacy dashboard", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(SiftSpacing.md)) {
                        PrivacyCheckLine("Network access", "Disabled (no INTERNET permission)")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = SiftTheme.colors.hairline)
                        PrivacyCheckLine("Categorization", "100% local rule engine")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = SiftTheme.colors.hairline)
                        PrivacyCheckLine("Cloud backup", "Disabled (allowBackup = false)")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = SiftTheme.colors.hairline)
                        PrivacyCheckLine("Ads & trackers", "None included")
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyCheckLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = SiftTheme.colors.success
        )
    }
}
