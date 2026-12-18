package io.github.indusy55.featuremanager

import android.content.pm.PackageManager
import io.github.indusy55.featuremanager.core.ConfigContract
import io.github.indusy55.featuremanager.core.FeatureCatalog
import io.github.indusy55.featuremanager.data.AppFeatureConfig
import io.github.indusy55.featuremanager.data.BuiltinTemplates
import io.github.indusy55.featuremanager.data.Decision
import io.github.indusy55.featuremanager.data.LOADED_FRESH_MS
import io.github.indusy55.featuremanager.data.LoadedProcessState
import io.github.indusy55.featuremanager.data.PersistedAppState
import io.github.indusy55.featuremanager.data.cleanFeatureLabels
import io.github.indusy55.featuremanager.data.isFreshlyLoaded
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    @Test
    fun pcVariantTemplateForcesDesktopFeaturesAndRemovesTvFeatures() {
        val rules = BuiltinTemplates.VARIANT_PC.rules

        assertEquals(Decision.FORCE_TRUE, rules[PackageManager.FEATURE_PC])
        assertEquals(Decision.FORCE_TRUE, rules[FeatureCatalog.FEATURE_CHROME_ARC])
        assertEquals(Decision.FORCE_TRUE, rules[PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT])
        assertEquals(Decision.FORCE_FALSE, rules[PackageManager.FEATURE_TELEVISION])
        assertEquals(Decision.FORCE_FALSE, rules[PackageManager.FEATURE_LEANBACK])
        assertEquals(Decision.FORCE_FALSE, rules[PackageManager.FEATURE_TELEPHONY])
    }

    @Test
    fun tvVariantTemplateForcesLeanbackAndRemovesTouchscreen() {
        val rules = BuiltinTemplates.VARIANT_TV.rules

        assertEquals(Decision.FORCE_TRUE, rules[PackageManager.FEATURE_LEANBACK])
        assertEquals(Decision.FORCE_TRUE, rules[PackageManager.FEATURE_LEANBACK_ONLY])
        assertEquals(Decision.FORCE_TRUE, rules[PackageManager.FEATURE_TELEVISION])
        assertEquals(Decision.FORCE_FALSE, rules[PackageManager.FEATURE_TOUCHSCREEN])
        assertEquals(Decision.FORCE_FALSE, rules[PackageManager.FEATURE_PC])
        assertEquals(Decision.FORCE_FALSE, rules[FeatureCatalog.FEATURE_CHROME_ARC])
    }

    @Test
    fun builtinTemplatesDoNotContainConflictingDecisions() {
        for (template in BuiltinTemplates.ALL) {
            assertTrue("${template.id} has no rules", template.rules.isNotEmpty())
            assertTrue(
                "${template.id} contains DEFAULT rules",
                template.rules.values.all { it != Decision.DEFAULT }
            )
        }
    }

    @Test
    fun featureLabelsDropRemovedFeaturesAndBlankValues() {
        val labels = cleanFeatureLabels(
            mapOf(
                "com.example.mode" to "  Desktop mode  ",
                "com.example.removed" to "Removed",
                "com.example.blank" to "   "
            ),
            listOf("com.example.mode", "com.example.blank")
        )

        assertEquals(mapOf("com.example.mode" to "Desktop mode"), labels)
    }

    @Test
    fun undoClearRestoresDisabledRulesAndMetadataWithoutAffectingOtherApps() {
        val previous = AppFeatureConfig(
            packageName = "com.example.app",
            rules = mapOf("example.desktop" to Decision.FORCE_TRUE),
            appliedTemplates = listOf("Desktop"),
            enabled = false,
            featureLabels = mapOf("example.desktop" to "Desktop mode")
        )
        val other = previous.copy(packageName = "com.example.other", enabled = true)
        val cleared = PersistedAppState(appConfigs = mapOf(other.packageName to other))

        val restored = cleared.restoreAppRules(previous)

        assertEquals(previous, restored.appConfigs[previous.packageName])
        assertFalse(restored.appConfigs.getValue(previous.packageName).isEffective)
        assertEquals(other, restored.appConfigs[other.packageName])
    }

    @Test
    fun undoTemplateRemovesNewConfigOrKeepsALaterSwitchChange() {
        val pkg = "com.example.app"
        val current = AppFeatureConfig(
            packageName = pkg,
            rules = mapOf("example.desktop" to Decision.FORCE_TRUE),
            enabled = false
        )
        val state = PersistedAppState(appConfigs = mapOf(pkg to current))
        val empty = AppFeatureConfig(packageName = pkg)
        val previous = empty.copy(rules = mapOf("example.tv" to Decision.FORCE_FALSE))

        assertTrue(state.restoreAppRules(empty).appConfigs.isEmpty())
        assertEquals(previous.copy(enabled = false), state.restoreAppRules(previous).appConfigs[pkg])
    }

    @Test
    fun loadedStateUsesFingerprintBeforeRevisionAndExpires() {
        val config = AppFeatureConfig(
            packageName = "com.example.app",
            rules = mapOf("android.hardware.type.pc" to Decision.FORCE_TRUE)
        )
        val loaded = LoadedProcessState(
            packageName = config.packageName,
            configVersion = 4,
            timestamp = 1_000L,
            rulesFingerprint = config.fingerprint
        )
        val now = 2_000L

        assertTrue(loaded.isFreshlyLoaded(99, config.fingerprint, now))
        assertFalse(loaded.isFreshlyLoaded(4, "other|fingerprint", now))
        assertTrue(loaded.isFreshlyLoaded(4, null, now))
        assertFalse(loaded.isFreshlyLoaded(5, null, now))
        assertTrue(
            LoadedProcessState(
                packageName = config.packageName,
                configVersion = 4,
                timestamp = 1_000L
            ).isFreshlyLoaded(4, null, now)
        )
        assertFalse(
            loaded.isFreshlyLoaded(4, config.fingerprint, 1_000L + LOADED_FRESH_MS)
        )
        assertTrue(config.isFreshlyLoaded(loaded, 99, now))
        assertFalse(config.copy(enabled = false).isFreshlyLoaded(loaded, 99, now))
    }

    @Test
    fun topLevelBackStackReplacesOpenDetailAndRestoresStacks() {
        val nav = TopLevelBackStack<Any>("home")
        nav.openDetail("detail1")
        assertEquals(listOf("home", "detail1"), nav.backStack.toList())

        nav.openDetail("detail2")
        assertEquals(listOf("home", "detail2"), nav.backStack.toList())

        nav.addTopLevel("apps")
        nav.openDetail("detail3")
        assertEquals("apps", nav.topLevelKey)
        assertEquals(listOf("home", "detail2", "apps", "detail3"), nav.backStack.toList())

        assertTrue(nav.removeLast())
        assertEquals(listOf("home", "detail2", "apps"), nav.backStack.toList())
        assertEquals("apps", nav.topLevelKey)

        assertTrue(nav.removeLast())
        assertEquals("home", nav.topLevelKey)
        assertEquals(listOf("home", "detail2"), nav.backStack.toList())

        val restored = TopLevelBackStack.restore(
            "apps",
            listOf(listOf("home", "detail2"), listOf("apps"))
        )
        assertEquals("apps", restored.topLevelKey)
        assertEquals(listOf("home", "detail2", "apps"), restored.backStack.toList())

        val fallback = TopLevelBackStack.restore(
            "missing",
            listOf(listOf("home"), listOf("apps"))
        )
        assertEquals("apps", fallback.topLevelKey)
        assertEquals(listOf("home", "apps"), fallback.backStack.toList())
    }

    @Test
    fun packageNameValidationRejectsMalformedArguments() {
        assertTrue(ConfigContract.isValidPackageName("com.example.app"))
        assertTrue(ConfigContract.isValidPackageName("org.chromium.arc.device_management"))
        assertFalse(ConfigContract.isValidPackageName(null))
        assertFalse(ConfigContract.isValidPackageName(""))
        assertFalse(ConfigContract.isValidPackageName("com..app"))
        assertFalse(ConfigContract.isValidPackageName("com example"))
        assertFalse(ConfigContract.isValidPackageName("a".repeat(300)))
    }
}
