package com.sift.sms.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sift.sms.domain.model.SmsCategory
import com.sift.sms.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = SiftVermilion,
    onPrimary = Color.White,
    primaryContainer = SiftVermilionContainerLight,
    onPrimaryContainer = Color(0xFF5C1509),
    secondary = LightOnSurface,
    onSecondary = LightBackground,
    secondaryContainer = LightSurfaceContainer,
    onSecondaryContainer = LightOnSurface,
    tertiary = CategoryTransactionsLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFDCDCD4),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SiftVermilionDark,
    onPrimary = Color(0xFF2B0802),
    primaryContainer = SiftVermilionContainerDark,
    onPrimaryContainer = Color(0xFFFFCFC4),
    secondary = DarkOnSurface,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceContainer,
    onSecondaryContainer = DarkOnSurface,
    tertiary = CategoryTransactionsDark,
    onTertiary = Color(0xFF0A243D),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF070708),
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF2F2F36),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorDark,
    onError = Color(0xFF3E0A07)
)

val SiftShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object SiftSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

@Immutable
data class SiftExtendedColors(
    val isDark: Boolean,
    val outgoingBubble: Color,
    val outgoingBubbleText: Color,
    val incomingBubble: Color,
    val incomingBubbleText: Color,
    val mutedText: Color,
    val hairline: Color,
    val success: Color,
    val warning: Color,
    val avatarPalette: List<Color>
) {
    fun categoryColor(category: SmsCategory): Color = when (category) {
        SmsCategory.PERSONAL -> if (isDark) CategoryPersonalDark else CategoryPersonalLight
        SmsCategory.TRANSACTIONS -> if (isDark) CategoryTransactionsDark else CategoryTransactionsLight
        SmsCategory.OTP -> if (isDark) CategoryOtpDark else CategoryOtpLight
        SmsCategory.PROMOTIONS -> if (isDark) CategoryPromotionsDark else CategoryPromotionsLight
        SmsCategory.OTHER -> if (isDark) CategoryOtherDark else CategoryOtherLight
    }
}

private val LightExtendedColors = SiftExtendedColors(
    isDark = false,
    outgoingBubble = LightOutgoingBubble,
    outgoingBubbleText = LightOutgoingBubbleText,
    incomingBubble = LightIncomingBubble,
    incomingBubbleText = LightIncomingBubbleText,
    mutedText = LightOnSurfaceMuted,
    hairline = LightOutlineVariant,
    success = SuccessLight,
    warning = WarningLight,
    avatarPalette = AvatarPaletteLight
)

private val DarkExtendedColors = SiftExtendedColors(
    isDark = true,
    outgoingBubble = DarkOutgoingBubble,
    outgoingBubbleText = DarkOutgoingBubbleText,
    incomingBubble = DarkIncomingBubble,
    incomingBubbleText = DarkIncomingBubbleText,
    mutedText = DarkOnSurfaceMuted,
    hairline = DarkOutlineVariant,
    success = SuccessDark,
    warning = WarningDark,
    avatarPalette = AvatarPaletteDark
)

val LocalSiftColors = staticCompositionLocalOf { LightExtendedColors }

object SiftTheme {
    val colors: SiftExtendedColors
        @Composable get() = LocalSiftColors.current
}

@Composable
fun SiftSmsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSiftColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SiftTypography,
            shapes = SiftShapes,
            content = content
        )
    }
}
