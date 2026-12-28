package com.sift.sms.launcher

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.sift.sms.domain.model.AppIcon
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AppIconManagerTest {

    private lateinit var app: Application
    private lateinit var manager: AppIconManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        manager = AppIconManager(app)
    }

    @Test
    fun appIconCollection_hasEightUniqueVariantsWithClassicDefault() {
        assertThat(AppIcon.entries).hasSize(8)
        assertThat(AppIcon.DEFAULT).isEqualTo(AppIcon.CLASSIC)
        assertThat(AppIcon.entries.count { it.isDefault }).isEqualTo(1)
        assertThat(AppIcon.entries.map { it.id }.toSet()).hasSize(8)
        assertThat(AppIcon.entries.map { it.aliasSuffix }.toSet()).hasSize(8)
    }

    @Test
    fun fromId_resolvesValidIdsAndFallsBackToClassic() {
        assertThat(AppIcon.fromId(null)).isEqualTo(AppIcon.CLASSIC)
        assertThat(AppIcon.fromId("")).isEqualTo(AppIcon.CLASSIC)
        assertThat(AppIcon.fromId("unknown_icon")).isEqualTo(AppIcon.CLASSIC)
        AppIcon.entries.forEach { icon ->
            assertThat(AppIcon.fromId(icon.id)).isEqualTo(icon)
        }
    }

    @Test
    fun getActiveIcon_defaultsToClassicOnFreshInstall() {
        assertThat(manager.getActiveIcon()).isEqualTo(AppIcon.CLASSIC)
    }

    @Test
    fun applyIcon_switchesToEveryVariantWithOnlyOneEnabled() {
        val pm = app.packageManager

        AppIcon.entries.forEach { target ->
            val ok = manager.applyIcon(target)
            assertThat(ok).isTrue()
            assertThat(manager.getActiveIcon()).isEqualTo(target)

            val enabledCount = AppIcon.entries.count { candidate ->
                when (pm.getComponentEnabledSetting(manager.componentFor(candidate))) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> candidate.isDefault
                    else -> false
                }
            }
            assertThat(enabledCount).isEqualTo(1)
        }
    }

    @Test
    fun applyIcon_supportsRepeatedSwitchingBackToClassic() {
        val sequence = listOf(
            AppIcon.MIDNIGHT,
            AppIcon.SAGE,
            AppIcon.SNOW,
            AppIcon.OBSIDIAN,
            AppIcon.LAVENDER,
            AppIcon.MONO,
            AppIcon.EMBER,
            AppIcon.CLASSIC
        )
        sequence.forEach { icon ->
            assertThat(manager.applyIcon(icon)).isTrue()
            assertThat(manager.getActiveIcon()).isEqualTo(icon)
        }
    }

    @Test
    fun componentFor_usesManifestNamespaceWithDebugPackageName() {
        val component = manager.componentFor(AppIcon.SAGE)
        assertThat(component.packageName).isEqualTo(app.packageName)
        assertThat(component.className).isEqualTo("${AppIcon.MANIFEST_NAMESPACE}.launcher.Sage")
    }

    @Test
    fun reconcileWithSaved_fixesDuplicateEnabledAliases() {
        val pm = app.packageManager
        pm.setComponentEnabledSetting(
            manager.componentFor(AppIcon.CLASSIC),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        pm.setComponentEnabledSetting(
            manager.componentFor(AppIcon.EMBER),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        // Duplicate active state cannot return a single icon
        assertThat(manager.getActiveIcon()).isNull()

        manager.reconcileWithSaved(AppIcon.EMBER)
        assertThat(manager.getActiveIcon()).isEqualTo(AppIcon.EMBER)
    }

    @Test
    fun applyIcon_doesNotModifyMainActivityComponentState() {
        val mainComponent = ComponentName(app.packageName, "${AppIcon.MANIFEST_NAMESPACE}.MainActivity")
        val before = app.packageManager.getComponentEnabledSetting(mainComponent)

        manager.applyIcon(AppIcon.OBSIDIAN)
        manager.applyIcon(AppIcon.SNOW)

        val after = app.packageManager.getComponentEnabledSetting(mainComponent)
        assertThat(after).isEqualTo(before)
    }
}
