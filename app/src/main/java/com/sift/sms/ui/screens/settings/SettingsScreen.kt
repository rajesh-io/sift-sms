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

    fun setColorPalette(palette: com.sift.sms.domain.model.ColorPaletteTheme) = viewModelScope.launch {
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
        onResult: (Result<Pair<String, com.sift.sms.data.backup.BackupStats>>) -> Unit
    ) = viewModelScope.launch {
        onResult(runCatching { repository.exportEncryptedBackup(BuildConfig.VERSION_NAME, passphrase) })
    }

    fun importBackup(json: String, onResult: (Result<com.sift.sms.data.backup.BackupStats>) -> Unit) =
        viewModelScope.launch {
            onResult(runCatching { repository.importBackupJson(json) })
        }

    fun importEncryptedBackup(
        encryptedContent: String,
        passphrase: String,
        onResult: (Result<com.sift.sms.data.backup.BackupStats>) -> Unit
    ) = viewModelScope.launch {
        onResult(runCatching { repository.importEncryptedBackup(encryptedContent, passphrase) })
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
    val context = androidx.compose.ui.platform.LocalContext.current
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

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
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
                                    "Encrypted backup saved (${stats.conversationsCount} chats, ${stats.messagesCount} messages)"
                                )
                            }
                        },
                        onFailure = { err ->
                            scope.launch {
                                snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}")
                            }
                        }
                    )
                },
                onFailure = { err ->
                    scope.launch {
                        snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}")
                    }
                }
            )
        }
    }

    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }
        }.getOrNull()
        if (raw.isNullOrBlank()) {
            scope.launch { snackbarHostState.showSnackbar("Could not read backup file") }
            return@rememberLauncherForActivityResult
        }
        if (com.sift.sms.data.backup.BackupCrypto.isEncryptedBackup(raw)) {
            importPassphrase = ""
            importPassphraseError = null
            pendingImportEncryptedContent = raw
        } else {
            // Backward compatibility: still allow importing legacy unencrypted v1.4.0 JSON backups
            viewModel.importBackup(raw) { result ->
                result.fold(
                    onSuccess = { stats ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Imported ${stats.messagesCount} new messages (${stats.conversationsCount} chats)"
                            )
                        }
                    },
                    onFailure = { err ->
                        scope.launch {
                            snackbarHostState.showSnackbar("Import failed: ${err.localizedMessage}")
                        }
                    }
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
                title = "Theme mode",
                subtitle = prefs.themeMode.label,
                onClick = { showThemeSheet = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = "Color palette",
                subtitle = prefs.colorPalette.label,
                onClick = { showPaletteSheet = true }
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

        // Backup & Data
        item {
            SettingsSectionHeader(title = "Backup & Data")
            SettingsRow(
                icon = Icons.Rounded.Shield,
                title = "Export encrypted backup",
                subtitle = "AES-256-GCM passphrase-protected file",
                onClick = {
                    exportPassphrase = ""
                    exportConfirmPassphrase = ""
                    exportPassphraseError = null
                    showExportPassphraseDialog = true
                }
            )
            SettingsRow(
                icon = Icons.Rounded.Sync,
                title = "Import backup",
                subtitle = "Decrypt & restore encrypted or legacy backup files",
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
                }
            )
        }

        // Privacy & Security
        item {
            SettingsSectionHeader(title = "Privacy & Security")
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
                subtitle = "Private by architecture, not just by policy",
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
                    text = "Theme mode",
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
                    text = "Color palette",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = SiftSpacing.md, vertical = SiftSpacing.sm)
                )
                com.sift.sms.domain.model.ColorPaletteTheme.entries.forEach { palette ->
                    val swatch = when (palette) {
                        com.sift.sms.domain.model.ColorPaletteTheme.SIFT -> androidx.compose.ui.graphics.Color(0xFFD94126)
                        com.sift.sms.domain.model.ColorPaletteTheme.OCEAN -> androidx.compose.ui.graphics.Color(0xFF1E62B0)
                        com.sift.sms.domain.model.ColorPaletteTheme.FOREST -> androidx.compose.ui.graphics.Color(0xFF1F6E4A)
                    }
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
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .height(24.dp)
                                .width(24.dp)
                                .background(swatch, androidx.compose.foundation.shape.CircleShape)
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
                    .padding(start = SiftSpacing.lg, end = SiftSpacing.lg, bottom = 36.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = SiftTheme.colors.success
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Privacy promise", style = MaterialTheme.typography.headlineMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Private by architecture, not just by policy.",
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
                            title = "Offline only",
                            detail = "Sift does not request the INTERNET permission. Android itself prevents any data from leaving your phone."
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp, color = SiftTheme.colors.hairline)
                        PrivacyPromiseItem(
                            title = "100% on-device intelligence",
                            detail = "Categories, OTP detection, and travel reminders run locally with deterministic rules—no remote AI."
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp, color = SiftTheme.colors.hairline)
                        PrivacyPromiseItem(
                            title = "No silent cloud backups",
                            detail = "allowBackup is disabled. You decide when to export or import a local backup file."
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp, color = SiftTheme.colors.hairline)
                        PrivacyPromiseItem(
                            title = "Zero ads, trackers, or accounts",
                            detail = "No analytics SDKs, no ad networks, and no sign-in required."
                        )
                    }
                }
            }
        }
    }
    if (showExportPassphraseDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showExportPassphraseDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Encrypt backup", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(
                        text = "Choose a passphrase (at least ${com.sift.sms.data.backup.BackupCrypto.MIN_PASSPHRASE_LENGTH} characters). Your backup is encrypted with AES-256-GCM and cannot be read or recovered without it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = exportPassphrase,
                        onValueChange = {
                            exportPassphrase = it
                            exportPassphraseError = null
                        },
                        label = { Text("Passphrase") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = exportConfirmPassphrase,
                        onValueChange = {
                            exportConfirmPassphrase = it
                            exportPassphraseError = null
                        },
                        label = { Text("Confirm passphrase") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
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
                androidx.compose.material3.TextButton(onClick = {
                    when {
                        exportPassphrase.length < com.sift.sms.data.backup.BackupCrypto.MIN_PASSPHRASE_LENGTH ->
                            exportPassphraseError = "Use at least ${com.sift.sms.data.backup.BackupCrypto.MIN_PASSPHRASE_LENGTH} characters."
                        exportPassphrase != exportConfirmPassphrase ->
                            exportPassphraseError = "Passphrases do not match."
                        else -> {
                            pendingExportPassphrase = exportPassphrase
                            showExportPassphraseDialog = false
                            val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                                .format(java.util.Date())
                            exportLauncher.launch("sift-sms-encrypted-$date.json")
                        }
                    }
                }) {
                    Text("Continue", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showExportPassphraseDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    pendingImportEncryptedContent?.let { encryptedContent ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingImportEncryptedContent = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Decrypt backup", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(
                        text = "Enter the passphrase used when this encrypted backup was created.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = importPassphrase,
                        onValueChange = {
                            importPassphrase = it
                            importPassphraseError = null
                        },
                        label = { Text("Passphrase") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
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
                androidx.compose.material3.TextButton(onClick = {
                    if (importPassphrase.isEmpty()) {
                        importPassphraseError = "Enter your passphrase."
                        return@TextButton
                    }
                    viewModel.importEncryptedBackup(encryptedContent, importPassphrase) { result ->
                        result.fold(
                            onSuccess = { stats ->
                                pendingImportEncryptedContent = null
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Decrypted & imported ${stats.messagesCount} new messages (${stats.conversationsCount} chats)"
                                    )
                                }
                            },
                            onFailure = { err ->
                                importPassphraseError = err.localizedMessage
                                    ?: "Incorrect passphrase or corrupted backup file."
                            }
                        )
                    }
                }) {
                    Text("Decrypt & Import", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingImportEncryptedContent = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
