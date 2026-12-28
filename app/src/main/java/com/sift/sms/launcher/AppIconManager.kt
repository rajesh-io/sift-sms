package com.sift.sms.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.sift.sms.domain.model.AppIcon
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Safely switches between `<activity-alias>` launcher icons using [PackageManager].
 *
 * Design notes:
 * - Resolves alias component classes against [AppIcon.MANIFEST_NAMESPACE] (`com.sift.sms`)
 *   while passing `context.packageName` as the package argument so both release (`com.sift.sms`)
 *   and debug (`com.sift.sms.debug`) builds target the exact merged manifest components.
 * - Enables the target alias **before** disabling the remaining aliases so the app is never
 *   momentarily left without a launcher entry.
 * - Uses [PackageManager.DONT_KILL_APP] and never modifies `.MainActivity` or the application node.
 */
@Singleton
class AppIconManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Enables [target] and disables all other launcher aliases.
     *
     * @return `true` if all component updates completed without error, `false` otherwise.
     */
    fun applyIcon(target: AppIcon): Boolean {
        val pm = context.packageManager
        return runCatching {
            val targetComponent = componentFor(target)
            if (!isAliasEnabled(pm, target, targetComponent)) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            AppIcon.entries.forEach { candidate ->
                if (candidate == target) return@forEach
                val candidateComponent = componentFor(candidate)
                if (isAliasEnabled(pm, candidate, candidateComponent)) {
                    pm.setComponentEnabledSetting(
                        candidateComponent,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        }.getOrElse { false }
    }

    /**
     * Returns the single active [AppIcon] if exactly one alias is enabled,
     * or `null` if zero or multiple aliases are enabled (needs reconciliation).
     */
    fun getActiveIcon(): AppIcon? {
        val pm = context.packageManager
        val enabled = AppIcon.entries.filter { icon ->
            isAliasEnabled(pm, icon, componentFor(icon))
        }
        return enabled.singleOrNull()
    }

    /**
     * Ensures the launcher alias state matches [saved] after app upgrades or restores.
     * Acts as a strict no-op when already consistent to avoid unnecessary launcher refreshes.
     */
    fun reconcileWithSaved(saved: AppIcon) {
        if (getActiveIcon() != saved) {
            applyIcon(saved)
        }
    }

    internal fun componentFor(icon: AppIcon): ComponentName =
        ComponentName(context.packageName, "${AppIcon.MANIFEST_NAMESPACE}${icon.aliasSuffix}")

    private fun isAliasEnabled(
        pm: PackageManager,
        icon: AppIcon,
        component: ComponentName
    ): Boolean = when (pm.getComponentEnabledSetting(component)) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
        else -> icon.isDefault
    }
}
