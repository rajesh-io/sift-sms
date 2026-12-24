package com.sift.sms.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        // Top minimal brand mark + step indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "sift",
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
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (step == idx) 22.dp else 8.dp)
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
                    Text("Get started", style = MaterialTheme.typography.labelLarge)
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
                    val label = when {
                        !isDefaultSmsApp -> "Set as default SMS app"
                        !hasSmsPermissions -> "Grant permissions"
                        else -> "Open inbox"
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = { onFinish(false) }) {
                        Text(
                            text = "Skip for now",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!hasSmsPermissions) {
                        TextButton(onClick = { onFinish(true) }) {
                            Text(
                                text = "Preview with samples",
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
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Messages,\nquietly sorted.",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(SiftSpacing.md))
        Text(
            text = "A calm, offline-first SMS organizer built for speed and privacy. No accounts, no ads, no cloud.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(SiftSpacing.xxl))

        FeatureBullet(
            icon = Icons.Rounded.AutoAwesomeMosaic,
            title = "Automatic local sorting",
            subtitle = "Separates personal chats, OTPs, transactions, and promotions on your device."
        )
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
        FeatureBullet(
            icon = Icons.Rounded.WifiOff,
            title = "Zero internet required",
            subtitle = "Sift does not even request the INTERNET permission. Your SMS never leaves your phone."
        )
        Spacer(modifier = Modifier.height(SiftSpacing.lg))
        FeatureBullet(
            icon = Icons.Rounded.Lock,
            title = "Private by design",
            subtitle = "Lock-screen privacy controls, optional biometric lock, and zero tracking SDKs."
        )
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
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Quick setup",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(SiftSpacing.xs))
        Text(
            text = "Grant access so Sift can receive, organize, and send your SMS messages natively.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(SiftSpacing.xl))

        SetupOptionCard(
            icon = Icons.Rounded.Sms,
            title = "Default SMS app",
            subtitle = "Required by Android to send, delete, and manage incoming messages.",
            completed = isDefaultSmsApp,
            onClick = onRequestDefaultSms
        )
        Spacer(modifier = Modifier.height(SiftSpacing.sm))
        SetupOptionCard(
            icon = Icons.Rounded.Lock,
            title = "SMS, Contacts & Notifications",
            subtitle = "Shows contact names, imports existing messages, and alerts you privately.",
            completed = hasSmsPermissions,
            onClick = onRequestPermissions
        )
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
    val borderColor = if (completed) SiftTheme.colors.success.copy(alpha = 0.5f) else SiftTheme.colors.hairline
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
                text = if (completed) "Ready" else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (completed) SiftTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
