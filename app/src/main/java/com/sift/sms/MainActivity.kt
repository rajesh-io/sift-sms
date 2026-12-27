package com.sift.sms

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sift.sms.data.local.PreferencesDataSource
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.model.AppPreferences
import com.sift.sms.sms.SmsRoleHelper
import com.sift.sms.sms.notification.NotificationHelper
import com.sift.sms.ui.navigation.SiftNavHost
import com.sift.sms.ui.screens.onboarding.OnboardingScreen
import com.sift.sms.ui.theme.SiftSmsTheme
import com.sift.sms.worker.SmsSyncWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var preferencesDataSource: PreferencesDataSource

    @Inject
    lateinit var roleHelper: SmsRoleHelper

    @Inject
    lateinit var repository: SmsRepository

    private var deepLinkThreadId by mutableStateOf<Long?>(null)
    private var deepLinkRecipient by mutableStateOf<String?>(null)
    private var isUnlocked by mutableStateOf(false)
    private var biometricLockActive = false

    override fun onStop() {
        super.onStop()
        if (biometricLockActive) {
            isUnlocked = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntent(intent)

        setContent {
            val prefsOrNull by preferencesDataSource.preferences.collectAsStateWithLifecycle(
                initialValue = null
            )
            val scope = rememberCoroutineScope()

            var isDefaultSmsApp by remember { mutableStateOf(roleHelper.isDefaultSmsApp()) }
            var hasSmsPermissions by remember {
                mutableStateOf(roleHelper.hasReadSmsPermission() && roleHelper.hasSendSmsPermission())
            }

            val roleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                isDefaultSmsApp = roleHelper.isDefaultSmsApp()
                if (isDefaultSmsApp && roleHelper.hasReadSmsPermission()) {
                    SmsSyncWorker.enqueueOneTime(this, incremental = false)
                }
            }

            val permissionsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                hasSmsPermissions = roleHelper.hasReadSmsPermission() && roleHelper.hasSendSmsPermission()
                if (roleHelper.hasReadSmsPermission()) {
                    SmsSyncWorker.enqueueOneTime(this, incremental = false)
                }
            }

            val prefs = prefsOrNull
            LaunchedEffect(prefs?.biometricLockEnabled, isUnlocked) {
                if (prefs == null) return@LaunchedEffect
                biometricLockActive = prefs.biometricLockEnabled
                if (prefs.biometricLockEnabled && !isUnlocked) {
                    promptBiometric { isUnlocked = true }
                } else if (!prefs.biometricLockEnabled) {
                    isUnlocked = true
                }
            }

            var isImporting by remember { mutableStateOf(false) }

            SiftSmsTheme(
                themeMode = prefs?.themeMode ?: AppPreferences().themeMode,
                colorPalette = prefs?.colorPalette ?: AppPreferences().colorPalette,
                useDynamicColor = prefs?.useDynamicColor ?: false
            ) {
                when {
                    prefs == null -> {
                        // Clean surface while DataStore loads (~10ms) to avoid flashing locked content
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    }
                    prefs.biometricLockEnabled && !isUnlocked -> {
                        BiometricLockScreen(onUnlock = { promptBiometric { isUnlocked = true } })
                    }
                    isImporting -> {
                        ImportingMessagesScreen()
                    }
                    !prefs.onboardingCompleted -> {
                        OnboardingScreen(
                            isDefaultSmsApp = isDefaultSmsApp,
                            hasSmsPermissions = hasSmsPermissions,
                            onRequestDefaultSms = {
                                roleHelper.createRequestDefaultSmsIntent()?.let { roleLauncher.launch(it) }
                            },
                            onRequestPermissions = {
                                permissionsLauncher.launch(roleHelper.requiredRuntimePermissions())
                            },
                            onFinish = { loadSamples ->
                                isImporting = true
                                scope.launch {
                                    try {
                                        if (loadSamples) {
                                            repository.seedSampleMessagesIfEmpty()
                                        } else if (roleHelper.hasReadSmsPermission()) {
                                            repository.syncMessages(incremental = false)
                                        }
                                        preferencesDataSource.setOnboardingCompleted(true)
                                    } finally {
                                        isImporting = false
                                    }
                                }
                            }
                        )
                    }
                    else -> {
                        SiftNavHost(
                            initialThreadId = deepLinkThreadId,
                            initialRecipient = deepLinkRecipient,
                            onRequestDefaultSms = {
                                roleHelper.createRequestDefaultSmsIntent()?.let { roleLauncher.launch(it) }
                            },
                            onConsumeDeepLink = {
                                deepLinkThreadId = null
                                deepLinkRecipient = null
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val threadId = intent.getLongExtra(NotificationHelper.EXTRA_THREAD_ID, -1L)
        if (threadId > 0L) {
            deepLinkThreadId = threadId
            return
        }
        val scheme = intent.data?.scheme
        if (scheme == "sms" || scheme == "smsto" || scheme == "mms" || scheme == "mmsto") {
            val number = intent.data?.schemeSpecificPart?.substringBefore("?")?.trim()
            if (!number.isNullOrEmpty()) {
                deepLinkRecipient = number
            }
        }
    }

    private fun promptBiometric(onSuccess: () -> Unit) {
        val biometricManager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (biometricManager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_prompt_title))
            .setSubtitle(getString(R.string.biometric_prompt_subtitle))
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun BiometricLockScreen(onUnlock: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.biometric_locked_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.biometric_locked_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onUnlock,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.background
            )
        ) {
            Text(stringResource(R.string.biometric_unlock_action))
        }
    }
}

@Composable
private fun ImportingMessagesScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.importing_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.importing_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}
