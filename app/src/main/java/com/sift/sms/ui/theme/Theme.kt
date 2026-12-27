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
import com.sift.sms.domain.model.ColorPaletteTheme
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
        SmsCategory.TRAVEL -> if (isDark) CategoryTravelDark else CategoryTravelLight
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

private val OceanLightColorScheme = LightColorScheme.copy(
    primary = Color(0xFF1E62B0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EEF9),
    onPrimaryContainer = Color(0xFF0A2A52),
    background = Color(0xFFF5F7FA),
    surfaceContainerLow = Color(0xFFEEF2F6),
    surfaceContainer = Color(0xFFE5EAF0),
    surfaceContainerHigh = Color(0xFFDCE3EB),
    outlineVariant = Color(0xFFDDE3EB)
)

private val OceanDarkColorScheme = DarkColorScheme.copy(
    primary = Color(0xFF64A8FF),
    onPrimary = Color(0xFF062347),
    primaryContainer = Color(0xFF163252),
    onPrimaryContainer = Color(0xFFCDE3FF),
    background = Color(0xFF0A0D12),
    surface = Color(0xFF10151C),
    surfaceContainerLow = Color(0xFF141A22),
    surfaceContainer = Color(0xFF1A222C),
    surfaceContainerHigh = Color(0xFF232D3B),
    outlineVariant = Color(0xFF222B38)
)

private val ForestLightColorScheme = LightColorScheme.copy(
    primary = Color(0xFF1F6E4A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F2EB),
    onPrimaryContainer = Color(0xFF0A3320),
    background = Color(0xFFF5F8F6),
    surfaceContainerLow = Color(0xFFEEF3F0),
    surfaceContainer = Color(0xFFE5ECE8),
    surfaceContainerHigh = Color(0xFFDBE5DF),
    outlineVariant = Color(0xFFDDE5DF)
)

private val ForestDarkColorScheme = DarkColorScheme.copy(
    primary = Color(0xFF65C996),
    onPrimary = Color(0xFF07311E),
    primaryContainer = Color(0xFF153828),
    onPrimaryContainer = Color(0xFFC5F2DB),
    background = Color(0xFF0A0E0C),
    surface = Color(0xFF101613),
    surfaceContainerLow = Color(0xFF141C18),
    surfaceContainer = Color(0xFF1A241F),
    surfaceContainerHigh = Color(0xFF233029),
    outlineVariant = Color(0xFF212E27)
)

@Composable
fun SiftSmsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: ColorPaletteTheme = ColorPaletteTheme.SIFT,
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
        colorPalette == ColorPaletteTheme.OCEAN -> if (darkTheme) OceanDarkColorScheme else OceanLightColorScheme
        colorPalette == ColorPaletteTheme.FOREST -> if (darkTheme) ForestDarkColorScheme else ForestLightColorScheme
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

fun paletteSwatchColor(palette: ColorPaletteTheme): Color = when (palette) {
    ColorPaletteTheme.SIFT -> LightColorScheme.primary
    ColorPaletteTheme.OCEAN -> OceanLightColorScheme.primary
    ColorPaletteTheme.FOREST -> ForestLightColorScheme.primary
}
