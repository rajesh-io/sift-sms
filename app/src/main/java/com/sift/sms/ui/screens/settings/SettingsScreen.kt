package com.sift.sms.ui.screens.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.BuildConfig
import com.sift.sms.R
import com.sift.sms.data.backup.BackupCrypto
import com.sift.sms.data.backup.BackupStats
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.AppPreferences
import com.sift.sms.domain.model.ColorPaletteTheme
import com.sift.sms.domain.model.NotificationPrivacy
import com.sift.sms.domain.model.SimInfo
import com.sift.sms.domain.model.ThemeMode
import com.sift.sms.sms.SimHelper
import com.sift.sms.sms.SmsRoleHelper
import com.sift.sms.ui.components.SettingsRow
import com.sift.sms.ui.components.SettingsSectionHeader
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import com.sift.sms.ui.theme.paletteSwatchColor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

    fun setColorPalette(palette: ColorPaletteTheme) = viewModelScope.launch {
        prefsDataSource.setColorPalette(palette)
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

    fun exportEncryptedBackup(
        passphrase: String,
        onResult: (Result<Pair<String, BackupStats>>) -> Unit
    ) = viewModelScope.launch {
        onResult(runCatching { repository.exportEncryptedBackup(BuildConfig.VERSION_NAME, passphrase) })
    }

    fun importEncryptedBackup(
        encryptedContent: String,
        passphrase: String,
        onResult: (Result<BackupStats>) -> Unit
    ) = viewModelScope.launch {
        onResult(runCatching { repository.importEncryptedBackup(encryptedContent, passphrase) })
    }
}

@Composable
fun SettingsScreen(
    onOpenBlockedSenders: () -> Unit,
    onOpenAppIcon: () -> Unit,
    onRequestDefaultSms: () -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isDefault = viewModel.roleHelper.isDefaultSmsApp()

    var showThemeSheet by remember { mutableStateOf(false) }
    var showPaletteSheet by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showSimSheet by remember { mutableStateOf(false) }
    var showPrivacyDashboard by remember { mutableStateOf(false) }
    var showExportPassphraseDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingImportEncryptedContent by remember { mutableStateOf<String?>(null) }
    var exportPassphrase by remember { mutableStateOf("") }
    var exportConfirmPassphrase by remember { mutableStateOf("") }
    var exportPassphraseError by remember { mutableStateOf<String?>(null) }
    var importPassphrase by remember { mutableStateOf("") }
    var importPassphraseError by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val passphrase = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri == null || passphrase.isNullOrEmpty()) return@rememberLauncherForActivityResult
        viewModel.exportEncryptedBackup(passphrase) { result ->
            result.fold(
                onSuccess = { (encryptedJson, stats) ->
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(encryptedJson.toByteArray(Charsets.UTF_8))
                        }
                    }.fold(
                        onSuccess = {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(
                                        R.string.settings_export_success_snackbar,
                                        stats.conversationsCount,
                                        stats.messagesCount
                                    )
                                )
                            }
                        },
                        onFailure = { err ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(
                                        R.string.settings_export_failed_snackbar,
                                        err.localizedMessage.orEmpty()
                                    )
                                )
                            }
                        }
                    )
                },
                onFailure = { err ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(
                                R.string.settings_export_failed_snackbar,
                                err.localizedMessage.orEmpty()
                            )
                        )
                    }
                }
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }
        }.getOrNull()
        if (raw.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.settings_import_read_error)
                )
            }
            return@rememberLauncherForActivityResult
        }
        if (BackupCrypto.isEncryptedBackup(raw)) {
            importPassphrase = ""
            importPassphraseError = null
            pendingImportEncryptedContent = raw
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.settings_import_unencrypted_error)
                )
            }
        }
    }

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
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Appearance
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_appearance))
            SettingsRow(
                icon = Icons.Rounded.DarkMode,
                title = stringResource(R.string.settings_theme_mode_title),
                subtitle = prefs.themeMode.label,
                onClick = { showThemeSheet = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = stringResource(R.string.settings_color_palette_title),
                subtitle = prefs.colorPalette.label,
                onClick = { showPaletteSheet = true }
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_dynamic_color_title),
                    subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
                    trailing = {
                        Switch(
                            checked = prefs.useDynamicColor,
                            onCheckedChange = viewModel::setDynamicColor
                        )
                    }
                )
            }
            SettingsRow(
                icon = Icons.Rounded.GridView,
                title = stringResource(R.string.settings_app_icon_title),
                subtitle = stringResource(prefs.appIcon.nameRes()),
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconPreview(icon = prefs.appIcon, size = 28.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = SiftTheme.colors.mutedText,
                            modifier = Modifier.height(20.dp).width(20.dp)
                        )
                    }
                },
                onClick = onOpenAppIcon
            )
        }

        // Notifications
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_notifications))
            SettingsRow(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.settings_notifications_title),
                subtitle = stringResource(R.string.settings_notifications_subtitle),
                trailing = {
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = viewModel::setNotificationsEnabled
                    )
                }
            )
            SettingsRow(
                icon = Icons.Rounded.LocalOffer,
                title = stringResource(R.string.settings_promo_notifications_title),
                subtitle = stringResource(R.string.settings_promo_notifications_subtitle),
                trailing = {
                    Switch(
                        checked = prefs.promoNotificationsEnabled,
                        onCheckedChange = viewModel::setPromoNotifications
                    )
                }
            )
            SettingsRow(
                icon = Icons.Rounded.PrivacyTip,
                title = stringResource(R.string.settings_preview_privacy_title),
                subtitle = prefs.notificationPrivacy.label,
                onClick = { showPrivacySheet = true }
            )
        }

        // Messaging
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_messaging))
            SettingsRow(
                icon = Icons.Rounded.Sms,
                title = stringResource(R.string.settings_default_sms_title),
                subtitle = stringResource(
                    if (isDefault) R.string.settings_default_sms_active
                    else R.string.settings_default_sms_inactive
                ),
                iconTint = if (isDefault) SiftTheme.colors.success else MaterialTheme.colorScheme.primary,
                onClick = { if (!isDefault) onRequestDefaultSms() }
            )
            if (viewModel.activeSims.size > 1) {
                val activeLabel = viewModel.activeSims
                    .firstOrNull { it.subscriptionId == prefs.defaultSimId }
                    ?.displayName ?: stringResource(R.string.settings_default_sim_ask)
                SettingsRow(
                    icon = Icons.Rounded.SimCard,
                    title = stringResource(R.string.settings_default_sim_title),
                    subtitle = activeLabel,
                    onClick = { showSimSheet = true }
                )
            }
            SettingsRow(
                icon = Icons.Rounded.Block,
                title = stringResource(R.string.settings_blocked_title),
                subtitle = stringResource(R.string.settings_blocked_subtitle),
                onClick = onOpenBlockedSenders
            )
            SettingsRow(
                icon = Icons.Rounded.Sync,
                title = stringResource(R.string.settings_resync_title),
                subtitle = stringResource(R.string.settings_resync_subtitle),
                onClick = {
                    viewModel.syncNow { threads ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.resources.getQuantityString(
                                    R.plurals.settings_resync_snackbar,
                                    threads,
                                    threads
                                )
                            )
                        }
                    }
                }
            )
        }

        // Backup & Data
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_backup))
            SettingsRow(
                icon = Icons.Rounded.Shield,
                title = stringResource(R.string.settings_export_backup_title),
                subtitle = stringResource(R.string.settings_export_backup_subtitle),
                onClick = {
                    exportPassphrase = ""
                    exportConfirmPassphrase = ""
                    exportPassphraseError = null
                    showExportPassphraseDialog = true
                }
            )
            SettingsRow(
                icon = Icons.Rounded.Sync,
                title = stringResource(R.string.settings_import_backup_title),
                subtitle = stringResource(R.string.settings_import_backup_subtitle),
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
                }
            )
        }

        // Privacy & Security
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_privacy))
            SettingsRow(
                icon = Icons.Rounded.Fingerprint,
                title = stringResource(R.string.settings_biometric_title),
                subtitle = stringResource(R.string.settings_biometric_subtitle),
                trailing = {
                    Switch(
                        checked = prefs.biometricLockEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                val bm = BiometricManager.from(context)
                                val auth = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                                if (bm.canAuthenticate(auth) == BiometricManager.BIOMETRIC_SUCCESS) {
                                    viewModel.setBiometricLock(true)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.settings_biometric_enabled_snackbar)
                                        )
                                    }
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.settings_biometric_unavailable_snackbar)
                                        )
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
                title = stringResource(R.string.settings_link_warning_title),
                subtitle = stringResource(R.string.settings_link_warning_subtitle),
                trailing = {
                    Switch(
                        checked = prefs.linkCopyWarningEnabled,
                        onCheckedChange = viewModel::setLinkCopyWarning
                    )
                }
            )
            SettingsRow(
                icon = Icons.Rounded.Shield,
                title = stringResource(R.string.settings_privacy_promise_title),
                subtitle = stringResource(R.string.settings_privacy_promise_subtitle),
                iconTint = SiftTheme.colors.success,
                onClick = { showPrivacyDashboard = true }
            )
        }

        // About
        item {
            SettingsSectionHeader(title = stringResource(R.string.settings_section_about))
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.app_full_name),
                subtitle = stringResource(R.string.settings_about_subtitle, BuildConfig.VERSION_NAME)
            )
        }
    }

    if (showThemeSheet) {
        ModalBottomSheet(onDismissRequest = { showThemeSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme_mode_title),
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

    if (showPaletteSheet) {
        ModalBottomSheet(onDismissRequest = { showPaletteSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
                Text(
                    text = stringResource(R.string.settings_color_palette_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm)
                )
                ColorPaletteTheme.entries.forEach { palette ->
                    val swatch = paletteSwatchColor(palette)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setColorPalette(palette)
                                viewModel.setDynamicColor(false)
                                showPaletteSheet = false
                            }
                            .padding(horizontal = SiftSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .height(24.dp)
                                .width(24.dp)
                                .background(swatch, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = palette.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (prefs.colorPalette == palette && !prefs.useDynamicColor) FontWeight.SemiBold else FontWeight.Normal
                                )
                            )
                            Text(
                                text = palette.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SiftTheme.colors.mutedText
                            )
                        }
                        if (prefs.colorPalette == palette && !prefs.useDynamicColor) {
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
                    text = stringResource(R.string.settings_notification_preview_sheet_title),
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
                    text = stringResource(R.string.settings_default_sim_title),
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
                    .padding(start = SiftSpacing.lg, end = SiftSpacing.lg, bottom = 36.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = SiftTheme.colors.success
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.settings_privacy_promise_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_privacy_promise_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(SiftSpacing.md)) {
                        PrivacyPromiseItem(
                            title = stringResource(R.string.privacy_promise_item_offline_title),
                            detail = stringResource(R.string.privacy_promise_item_offline_detail)
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            thickness = 0.5.dp,
                            color = SiftTheme.colors.hairline
                        )
                        PrivacyPromiseItem(
                            title = stringResource(R.string.privacy_promise_item_local_title),
                            detail = stringResource(R.string.privacy_promise_item_local_detail)
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            thickness = 0.5.dp,
                            color = SiftTheme.colors.hairline
                        )
                        PrivacyPromiseItem(
                            title = stringResource(R.string.privacy_promise_item_backups_title),
                            detail = stringResource(R.string.privacy_promise_item_backups_detail)
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            thickness = 0.5.dp,
                            color = SiftTheme.colors.hairline
                        )
                        PrivacyPromiseItem(
                            title = stringResource(R.string.privacy_promise_item_clean_title),
                            detail = stringResource(R.string.privacy_promise_item_clean_detail)
                        )
                    }
                }
            }
        }
    }

    if (showExportPassphraseDialog) {
        AlertDialog(
            onDismissRequest = { showExportPassphraseDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    stringResource(R.string.settings_export_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column {
                    Text(
                        text = stringResource(
                            R.string.settings_export_dialog_body,
                            BackupCrypto.MIN_PASSPHRASE_LENGTH
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = exportPassphrase,
                        onValueChange = {
                            exportPassphrase = it
                            exportPassphraseError = null
                        },
                        label = { Text(stringResource(R.string.settings_passphrase_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = exportConfirmPassphrase,
                        onValueChange = {
                            exportConfirmPassphrase = it
                            exportPassphraseError = null
                        },
                        label = { Text(stringResource(R.string.settings_confirm_passphrase_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!exportPassphraseError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = exportPassphraseError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        exportPassphrase.length < BackupCrypto.MIN_PASSPHRASE_LENGTH ->
                            exportPassphraseError = context.getString(
                                R.string.settings_passphrase_short_error,
                                BackupCrypto.MIN_PASSPHRASE_LENGTH
                            )
                        exportPassphrase != exportConfirmPassphrase ->
                            exportPassphraseError = context.getString(
                                R.string.settings_passphrase_mismatch_error
                            )
                        else -> {
                            pendingExportPassphrase = exportPassphrase
                            showExportPassphraseDialog = false
                            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            exportLauncher.launch("sift-sms-encrypted-$date.json")
                        }
                    }
                }) {
                    Text(
                        stringResource(R.string.action_continue),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportPassphraseDialog = false }) {
                    Text(
                        stringResource(R.string.action_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    pendingImportEncryptedContent?.let { encryptedContent ->
        AlertDialog(
            onDismissRequest = { pendingImportEncryptedContent = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    stringResource(R.string.settings_import_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.settings_import_dialog_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = importPassphrase,
                        onValueChange = {
                            importPassphrase = it
                            importPassphraseError = null
                        },
                        label = { Text(stringResource(R.string.settings_passphrase_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!importPassphraseError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = importPassphraseError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (importPassphrase.isEmpty()) {
                        importPassphraseError = context.getString(
                            R.string.settings_passphrase_required_error
                        )
                        return@TextButton
                    }
                    viewModel.importEncryptedBackup(encryptedContent, importPassphrase) { result ->
                        result.fold(
                            onSuccess = { stats ->
                                pendingImportEncryptedContent = null
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            R.string.settings_import_success_snackbar,
                                            stats.messagesCount,
                                            stats.conversationsCount
                                        )
                                    )
                                }
                            },
                            onFailure = { err ->
                                importPassphraseError = err.localizedMessage
                                    ?: context.getString(R.string.settings_decrypt_error_fallback)
                            }
                        )
                    }
                }) {
                    Text(
                        stringResource(R.string.settings_decrypt_import_action),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportEncryptedContent = null }) {
                    Text(
                        stringResource(R.string.action_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

@Composable
private fun PrivacyPromiseItem(title: String, detail: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
