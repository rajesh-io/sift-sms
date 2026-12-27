package com.sift.sms.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sift.sms.R
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme

@Composable
fun OnboardingScreen(
    isDefaultSmsApp: Boolean,
    hasSmsPermissions: Boolean,
    onRequestDefaultSms: () -> Unit,
    onRequestPermissions: () -> Unit,
    onFinish: (loadSamples: Boolean) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = SiftSpacing.xl, vertical = SiftSpacing.lg),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top minimal brand mark + animated step indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_wordmark),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) { idx ->
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (step == idx) 22.dp else 8.dp,
                        animationSpec = tween(220),
                        label = "stepWidth"
                    )
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(indicatorWidth)
                            .clip(CircleShape)
                            .background(
                                if (step == idx) MaterialTheme.colorScheme.primary
                                else SiftTheme.colors.hairline
                            )
                    )
                }
            }
        }

        AnimatedContent(
            targetState = step,
            label = "onboardingStep",
            modifier = Modifier.weight(1f)
        ) { currentStep ->
            if (currentStep == 0) {
                WelcomeStep()
            } else {
                SetupStep(
                    isDefaultSmsApp = isDefaultSmsApp,
                    hasSmsPermissions = hasSmsPermissions,
                    onRequestDefaultSms = onRequestDefaultSms,
                    onRequestPermissions = onRequestPermissions
                )
            }
        }

        // Bottom actions
        Column(modifier = Modifier.fillMaxWidth()) {
            if (step == 0) {
                Button(
                    onClick = { step = 1 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_get_started),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Button(
                    onClick = {
                        when {
                            !isDefaultSmsApp -> onRequestDefaultSms()
                            !hasSmsPermissions -> onRequestPermissions()
                            else -> onFinish(false)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    val labelRes = when {
                        !isDefaultSmsApp -> R.string.onboarding_cta_default_sms
                        !hasSmsPermissions -> R.string.onboarding_cta_permissions
                        else -> R.string.onboarding_cta_open_inbox
                    }
                    Text(stringResource(labelRes), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = { onFinish(false) }) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!hasSmsPermissions) {
                        TextButton(onClick = { onFinish(true) }) {
                            Text(
                                text = stringResource(R.string.onboarding_try_samples),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(SiftSpacing.md))
        Text(
            text = stringResource(R.string.onboarding_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(SiftSpacing.xxl))

        FeatureBullet(
            icon = Icons.Rounded.AutoAwesomeMosaic,
            title = stringResource(R.string.onboarding_bullet_sort_title),
            subtitle = stringResource(R.string.onboarding_bullet_sort_desc)
        )
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
        FeatureBullet(
            icon = Icons.Rounded.WifiOff,
            title = stringResource(R.string.onboarding_bullet_offline_title),
            subtitle = stringResource(R.string.onboarding_bullet_offline_desc)
        )
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
        FeatureBullet(
            icon = Icons.Rounded.Lock,
            title = stringResource(R.string.onboarding_bullet_privacy_title),
            subtitle = stringResource(R.string.onboarding_bullet_privacy_desc)
        )
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
    }
}

@Composable
private fun SetupStep(
    isDefaultSmsApp: Boolean,
    hasSmsPermissions: Boolean,
    onRequestDefaultSms: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
        Text(
            text = stringResource(R.string.onboarding_setup_title),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(SiftSpacing.xs))
        Text(
            text = stringResource(R.string.onboarding_setup_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(SiftSpacing.xl))

        SetupOptionCard(
            icon = Icons.Rounded.Sms,
            title = stringResource(R.string.onboarding_default_sms_title),
            subtitle = stringResource(R.string.onboarding_default_sms_desc),
            completed = isDefaultSmsApp,
            onClick = onRequestDefaultSms
        )
        Spacer(modifier = Modifier.height(SiftSpacing.sm))
        SetupOptionCard(
            icon = Icons.Rounded.Lock,
            title = stringResource(R.string.onboarding_permissions_title),
            subtitle = stringResource(R.string.onboarding_permissions_desc),
            completed = hasSmsPermissions,
            onClick = onRequestPermissions
        )
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
    }
}

@Composable
private fun FeatureBullet(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(SiftSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SetupOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    completed: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (completed) {
        SiftTheme.colors.success.copy(alpha = 0.5f)
    } else {
        SiftTheme.colors.hairline
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = !completed, onClick = onClick)
            .padding(SiftSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    if (completed) SiftTheme.colors.success.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (completed) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (completed) SiftTheme.colors.success else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(SiftSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (completed) stringResource(R.string.label_ready) else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (completed) SiftTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!completed) {
            Spacer(modifier = Modifier.width(SiftSpacing.xs))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = SiftTheme.colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
