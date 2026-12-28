package com.sift.sms.domain.model

/**
 * Available launcher icon variants for Sift.
 *
 * Each entry corresponds 1:1 to an `<activity-alias>` in `AndroidManifest.xml`
 * pointing to `.MainActivity`, plus adaptive icon resources under `res/mipmap-anydpi-v26/`.
 * Keep [id] values stable once shipped because they are persisted in DataStore.
 */
enum class AppIcon(
    val id: String,
    val displayName: String,
    val aliasSuffix: String,
    val backgroundColor: Long,
    val bubbleColor: Long,
    val linesColor: Long,
    val dotColor: Long,
    val isDefault: Boolean = false
) {
    CLASSIC(
        id = "classic",
        displayName = "Classic",
        aliasSuffix = ".launcher.Classic",
        backgroundColor = 0xFF141413,
        bubbleColor = 0xFFF8F8F6,
        linesColor = 0xFF141413,
        dotColor = 0xFFD94126,
        isDefault = true
    ),
    MIDNIGHT(
        id = "midnight",
        displayName = "Midnight",
        aliasSuffix = ".launcher.Midnight",
        backgroundColor = 0xFF0E1A2B,
        bubbleColor = 0xFFEEF3F8,
        linesColor = 0xFF0E1A2B,
        dotColor = 0xFF5B9BF0
    ),
    SAGE(
        id = "sage",
        displayName = "Sage",
        aliasSuffix = ".launcher.Sage",
        backgroundColor = 0xFF3D5A4C,
        bubbleColor = 0xFFF5F8F5,
        linesColor = 0xFF2A4035,
        dotColor = 0xFF96C8AE
    ),
    EMBER(
        id = "ember",
        displayName = "Ember",
        aliasSuffix = ".launcher.Ember",
        backgroundColor = 0xFF9E3E26,
        bubbleColor = 0xFFFDF4F0,
        linesColor = 0xFF6E2818,
        dotColor = 0xFFE8A87C
    ),
    MONO(
        id = "mono",
        displayName = "Mono",
        aliasSuffix = ".launcher.Mono",
        backgroundColor = 0xFF232322,
        bubbleColor = 0xFFF2F2F0,
        linesColor = 0xFF232322,
        dotColor = 0xFF7A7A76
    ),
    LAVENDER(
        id = "lavender",
        displayName = "Lavender",
        aliasSuffix = ".launcher.Lavender",
        backgroundColor = 0xFF50456E,
        bubbleColor = 0xFFF6F3FA,
        linesColor = 0xFF3A3152,
        dotColor = 0xFFC7B6EB
    ),
    OBSIDIAN(
        id = "obsidian",
        displayName = "Obsidian",
        aliasSuffix = ".launcher.Obsidian",
        backgroundColor = 0xFF070708,
        bubbleColor = 0xFF25252A,
        linesColor = 0xFFE8E8E4,
        dotColor = 0xFFFF6B4A
    ),
    SNOW(
        id = "snow",
        displayName = "Snow",
        aliasSuffix = ".launcher.Snow",
        backgroundColor = 0xFFF4F4F0,
        bubbleColor = 0xFF141413,
        linesColor = 0xFFF4F4F0,
        dotColor = 0xFFD94126
    );

    companion object {
        val DEFAULT: AppIcon = CLASSIC

        /** Manifest namespace prefix used to build fully qualified `<activity-alias>` names. */
        const val MANIFEST_NAMESPACE = "com.sift.sms"

        fun fromId(id: String?): AppIcon =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
