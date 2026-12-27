package com.sift.sms.ui.theme

import androidx.compose.ui.graphics.Color

// Brand accent — restrained Signal Vermilion inspired by minimalist hardware design
val SiftVermilion = Color(0xFFD94126)
val SiftVermilionDark = Color(0xFFFF6B4A)
val SiftVermilionContainerLight = Color(0xFFFCE9E5)
val SiftVermilionContainerDark = Color(0xFF3A1E19)

// Light theme neutrals (warm alabaster paper + crisp ink)
val LightBackground = Color(0xFFF8F8F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF3F3EF)
val LightSurfaceContainer = Color(0xFFECECE7)
val LightSurfaceContainerHigh = Color(0xFFE4E4DD)
val LightOnSurface = Color(0xFF141413)
val LightOnSurfaceVariant = Color(0xFF5F5F5A)
val LightOnSurfaceMuted = Color(0xFF8B8B84)
val LightOutline = Color(0xFFD5D5CE)
val LightOutlineVariant = Color(0xFFE6E6DF)

// Dark theme neutrals (true graphite OLED-friendly surfaces — independently tuned)
val DarkBackground = Color(0xFF0B0B0C)
val DarkSurface = Color(0xFF121214)
val DarkSurfaceContainerLow = Color(0xFF161619)
val DarkSurfaceContainer = Color(0xFF1C1C20)
val DarkSurfaceContainerHigh = Color(0xFF26262B)
val DarkOnSurface = Color(0xFFF2F2EE)
val DarkOnSurfaceVariant = Color(0xFF9E9E97)
val DarkOnSurfaceMuted = Color(0xFF6E6E68)
val DarkOutline = Color(0xFF34343B)
val DarkOutlineVariant = Color(0xFF232328)

// Message bubbles
val LightOutgoingBubble = Color(0xFF141413)
val LightOutgoingBubbleText = Color(0xFFF8F8F6)
val LightIncomingBubble = Color(0xFFECECE7)
val LightIncomingBubbleText = Color(0xFF141413)

val DarkOutgoingBubble = Color(0xFF2E2E36)
val DarkOutgoingBubbleText = Color(0xFFF4F4F0)
val DarkIncomingBubble = Color(0xFF19191D)
val DarkIncomingBubbleText = Color(0xFFECECE7)

// Subtle semantic tones for category badges (restrained saturation)
val CategoryPersonalLight = Color(0xFF2F5E4E)
val CategoryPersonalDark = Color(0xFF7BC4A9)
val CategoryTransactionsLight = Color(0xFF29527A)
val CategoryTransactionsDark = Color(0xFF7CB2E8)
val CategoryTravelLight = Color(0xFF5E4585)
val CategoryTravelDark = Color(0xFFB59BE0)
val CategoryOtpLight = SiftVermilion
val CategoryOtpDark = SiftVermilionDark
val CategoryPromotionsLight = Color(0xFF7A5629)
val CategoryPromotionsDark = Color(0xFFE2B16F)
val CategoryOtherLight = Color(0xFF5F5F5A)
val CategoryOtherDark = Color(0xFF9E9E97)

// Avatar fallback palette (muted architectural tones)
val AvatarPaletteLight = listOf(
    Color(0xFF2E3436),
    Color(0xFF2F5E4E),
    Color(0xFF29527A),
    Color(0xFF6E473B),
    Color(0xFF524861),
    Color(0xFF5F5B4C)
)

val AvatarPaletteDark = listOf(
    Color(0xFF3C4246),
    Color(0xFF355E50),
    Color(0xFF335270),
    Color(0xFF6E4B41),
    Color(0xFF564C64),
    Color(0xFF5C5849)
)

val SuccessLight = Color(0xFF1F6E4A)
val SuccessDark = Color(0xFF64C796)
val WarningLight = Color(0xFF9A5B13)
val WarningDark = Color(0xFFF0B45A)
val ErrorLight = Color(0xFFBA2D25)
val ErrorDark = Color(0xFFFF7A70)
