package com.sift.sms.domain.model

/**
 * Deterministic local SMS categories supported by Sift.
 * Kept modular for future on-device ML classification.
 */
enum class SmsCategory(
    val id: String,
    val displayName: String,
    val shortLabel: String
) {
    PERSONAL("personal", "Personal", "Personal"),
    OTP("otp", "OTP & Auth", "OTPs"),
    TRANSACTIONS("transactions", "Transactions", "Transactions"),
    TRAVEL("travel", "Travel & Booking", "Travel"),
    PROMOTIONS("promotions", "Promotions", "Promos"),
    OTHER("other", "Other", "Other");

    companion object {
        fun fromId(id: String?): SmsCategory =
            entries.firstOrNull { it.id == id } ?: OTHER
    }
}

enum class MessageDirection {
    INCOMING,
    OUTGOING
}

enum class MessageStatus {
    RECEIVED,
    SENDING,
    SENT,
    DELIVERED,
    FAILED
}

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Follow system"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class NotificationPrivacy(val id: String, val label: String, val description: String) {
    FULL("full", "Show sender & message", "Display full preview in notifications"),
    SENDER_ONLY("sender_only", "Sender name only", "Hide message text on lock screen"),
    HIDDEN("hidden", "Hide everything", "Show only \"New message\"");

    companion object {
        fun fromId(id: String?): NotificationPrivacy =
            entries.firstOrNull { it.id == id } ?: FULL
    }
}

data class Conversation(
    val threadId: Long,
    val address: String,
    val displayName: String,
    val contactPhotoUri: String? = null,
    val isKnownContact: Boolean = false,
    val snippet: String,
    val lastTimestamp: Long,
    val unreadCount: Int,
    val category: SmsCategory,
    val isCategoryPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isSpam: Boolean = false,
    val isBlocked: Boolean = false,
    val hasStarred: Boolean = false,
    val lastDirection: MessageDirection = MessageDirection.INCOMING,
    val lastOtpCode: String? = null,
    val messageCount: Int = 1,
    val subscriptionId: Int = -1,
    val deletedAt: Long? = null
)

data class SmsMessage(
    val id: Long,
    val systemId: Long? = null,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val direction: MessageDirection,
    val status: MessageStatus,
    val isRead: Boolean,
    val isStarred: Boolean,
    val category: SmsCategory,
    val otpCode: String? = null,
    val subscriptionId: Int = -1,
    val isMultipart: Boolean = false,
    val deletedAt: Long? = null
)

data class SimInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val number: String? = null
)

enum class ColorPaletteTheme(val id: String, val label: String, val description: String) {
    SIFT("sift", "Sift Vermilion", "Warm paper & signal vermilion"),
    OCEAN("ocean", "Nordic Ocean", "Cool slate & cerulean blue"),
    FOREST("forest", "Emerald Forest", "Soft sage & botanical green");

    companion object {
        fun fromId(id: String?): ColorPaletteTheme =
            entries.firstOrNull { it.id == id } ?: SIFT
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: ColorPaletteTheme = ColorPaletteTheme.SIFT,
    val useDynamicColor: Boolean = false,
    val appIcon: AppIcon = AppIcon.DEFAULT,
    val notificationPrivacy: NotificationPrivacy = NotificationPrivacy.FULL,
    val notificationsEnabled: Boolean = true,
    val promoNotificationsEnabled: Boolean = false,
    val defaultSimId: Int = -1,
    val biometricLockEnabled: Boolean = false,
    val linkCopyWarningEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val lastSyncTimestamp: Long = 0L
)

data class CategorySummary(
    val category: SmsCategory,
    val conversationCount: Int,
    val unreadCount: Int
)

data class BlockedSender(
    val address: String,
    val displayName: String? = null,
    val blockedAt: Long,
    val reason: String? = null
)
