package io.github.indusy55.featuremanager.data

import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.core.ConfigContract
import io.github.indusy55.featuremanager.core.FeatureCatalog

/**
 * Tri-state feature override rule for an app or template:
 * - [DEFAULT]: Delegate to original ApplicationPackageManager
 * - [FORCE_TRUE]: Force hasSystemFeature -> true, and synthesize FeatureInfo(name, 0, 0) in getSystemAvailableFeatures
 * - [FORCE_FALSE]: Force hasSystemFeature -> false, and strip from getSystemAvailableFeatures
 */
enum class Decision {
    DEFAULT,
    FORCE_TRUE,
    FORCE_FALSE;

    val isOverride: Boolean
        get() = this != DEFAULT
}

data class AppFeatureConfig(
    val packageName: String,
    val rules: Map<String, Decision> = emptyMap(),
    val appliedTemplates: List<String> = emptyList(),
    val updatedAt: Long = 0L,
    val enabled: Boolean = true,
    val featureLabels: Map<String, String> = emptyMap(),
) {
    val activeRules: Map<String, Decision>
        get() = rules.filterValues { it != Decision.DEFAULT }

    val addedFeatures: List<String>
        get() = rules.asSequence()
            .filter { it.value == Decision.FORCE_TRUE }
            .map { it.key }
            .sorted()
            .toList()

    val removedFeatures: List<String>
        get() = rules.asSequence()
            .filter { it.value == Decision.FORCE_FALSE }
            .map { it.key }
            .sorted()
            .toList()

    val hasActiveRules: Boolean
        get() = rules.values.any { it != Decision.DEFAULT }
    val isEffective: Boolean
        get() = enabled && hasActiveRules

    val enabledCount: Int
        get() = rules.values.count { it == Decision.FORCE_TRUE }

    val disabledCount: Int
        get() = rules.values.count { it == Decision.FORCE_FALSE }

    val fingerprint: String
        get() = ConfigContract.fingerprint(addedFeatures, removedFeatures)
}

data class FeatureTemplate(
    val id: String,
    val name: String = "",
    val subtitle: String = "",
    val description: String = "",
    val rules: Map<String, Decision>,
    val builtIn: Boolean = false,
    val badge: String = "",
    @param:StringRes val nameRes: Int = 0,
    @param:StringRes val subtitleRes: Int = 0,
    @param:StringRes val descriptionRes: Int = 0,
    @param:StringRes val badgeRes: Int = 0,
    val featureLabels: Map<String, String> = emptyMap()
) {
    val enabledCount: Int
        get() = rules.values.count { it == Decision.FORCE_TRUE }

    val disabledCount: Int
        get() = rules.values.count { it == Decision.FORCE_FALSE }

    fun displayName(context: Context): String =
        if (nameRes != 0) context.getString(nameRes) else name

    fun displaySubtitle(context: Context): String =
        if (subtitleRes != 0) context.getString(subtitleRes) else subtitle

    fun displayDescription(context: Context): String =
        if (descriptionRes != 0) context.getString(descriptionRes) else description

    fun displayBadge(context: Context): String =
        if (badgeRes != 0) context.getString(badgeRes) else badge
}

/** Keeps only non-blank labels whose feature still has an active rule. */
fun cleanFeatureLabels(
    labels: Map<String, String>,
    activeFeatures: Collection<String>
): Map<String, String> {
    if (labels.isEmpty() || activeFeatures.isEmpty()) return emptyMap()
    val active = activeFeatures.toSet()
    val cleaned = LinkedHashMap<String, String>()
    for ((key, value) in labels) {
        if (key in active) {
            val trimmed = value.trim()
            if (trimmed.isNotEmpty()) cleaned[key] = trimmed
        }
    }
    return cleaned
}

enum class ThemeMode(@param:StringRes val labelRes: Int) {
    SYSTEM(R.string.settings_theme_system),
    LIGHT(R.string.settings_theme_light),
    DARK(R.string.settings_theme_dark)
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val pureBlackDark: Boolean = false,
    val homeGridColumns: Int = 4,
    val compactCards: Boolean = false,
    val showSystemAppsByDefault: Boolean = false,
    val autoRequestScopeOnSave: Boolean = true
)

const val LOADED_FRESH_MS = 15 * 60 * 1000L

data class LoadedProcessState(
    val packageName: String,
    val processName: String = packageName,
    val configVersion: Int = 0,
    val timestamp: Long = 0L,
    val addedCount: Int = 0,
    val removedCount: Int = 0,
    val rulesFingerprint: String = ""
) {
    fun matchesRules(configRevision: Int, expectedFingerprint: String?): Boolean =
        if (!expectedFingerprint.isNullOrBlank()) {
            rulesFingerprint == expectedFingerprint
        } else {
            configVersion == configRevision
        }

    fun isFresh(now: Long = System.currentTimeMillis()): Boolean =
        timestamp > 0L && now >= timestamp && now - timestamp < LOADED_FRESH_MS

    fun isFreshlyLoaded(
        configRevision: Int,
        expectedFingerprint: String?,
        now: Long = System.currentTimeMillis()
    ): Boolean = isFresh(now) && matchesRules(configRevision, expectedFingerprint)
}

fun AppFeatureConfig.isFreshlyLoaded(
    loaded: LoadedProcessState?,
    configRevision: Int,
    now: Long = System.currentTimeMillis()
): Boolean = loaded != null && enabled && loaded.isFreshlyLoaded(configRevision, fingerprint, now)

data class PersistedAppState(
    val revision: Int = 1,
    val appConfigs: Map<String, AppFeatureConfig> = emptyMap(),
    val customTemplates: List<FeatureTemplate> = emptyList(),
    val customFeatures: Map<String, String> = emptyMap(),
    val settings: AppearanceSettings = AppearanceSettings(),
    val loadedStates: Map<String, LoadedProcessState> = emptyMap()
) {
    val allTemplates: List<FeatureTemplate>
        get() = BuiltinTemplates.ALL + customTemplates

    internal fun restoreAppRules(previous: AppFeatureConfig): PersistedAppState {
        val pkg = previous.packageName
        if (!previous.hasActiveRules) return copy(appConfigs = appConfigs - pkg)

        // Keep a later switch change if the app still has rules.
        val enabled = appConfigs[pkg]?.enabled ?: previous.enabled
        return copy(appConfigs = appConfigs + (pkg to previous.copy(enabled = enabled)))
    }
}

object BuiltinTemplates {
    val VARIANT_PC = FeatureTemplate(
        id = "builtin_variant_pc",
        rules = linkedMapOf(
            PackageManager.FEATURE_PC to Decision.FORCE_TRUE,
            FeatureCatalog.FEATURE_CHROME_ARC to Decision.FORCE_TRUE,
            FeatureCatalog.FEATURE_CHROME_ARC_DEVICE_MGMT to Decision.FORCE_TRUE,
            FeatureCatalog.FEATURE_DESKTOP_GMS to Decision.FORCE_TRUE,
            PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT to Decision.FORCE_TRUE,
            PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS to Decision.FORCE_TRUE,
            PackageManager.FEATURE_FAKETOUCH to Decision.FORCE_TRUE,
            PackageManager.FEATURE_SCREEN_LANDSCAPE to Decision.FORCE_TRUE,
            PackageManager.FEATURE_USB_HOST to Decision.FORCE_TRUE,
            PackageManager.FEATURE_ETHERNET to Decision.FORCE_TRUE,
            FeatureCatalog.FEATURE_TELEVISION to Decision.FORCE_FALSE,
            PackageManager.FEATURE_LEANBACK to Decision.FORCE_FALSE,
            PackageManager.FEATURE_LEANBACK_ONLY to Decision.FORCE_FALSE,
            PackageManager.FEATURE_WATCH to Decision.FORCE_FALSE,
            PackageManager.FEATURE_AUTOMOTIVE to Decision.FORCE_FALSE,
            PackageManager.FEATURE_TELEPHONY to Decision.FORCE_FALSE
        ),
        builtIn = true,
        nameRes = R.string.template_pc_name,
        subtitleRes = R.string.template_pc_subtitle,
        descriptionRes = R.string.template_pc_desc,
        badgeRes = R.string.template_pc_badge
    )

    val VARIANT_TV = FeatureTemplate(
        id = "builtin_variant_tv",
        rules = linkedMapOf(
            PackageManager.FEATURE_LEANBACK to Decision.FORCE_TRUE,
            PackageManager.FEATURE_LEANBACK_ONLY to Decision.FORCE_TRUE,
            FeatureCatalog.FEATURE_TELEVISION to Decision.FORCE_TRUE,
            PackageManager.FEATURE_LIVE_TV to Decision.FORCE_TRUE,
            PackageManager.FEATURE_FAKETOUCH to Decision.FORCE_TRUE,
            PackageManager.FEATURE_SCREEN_LANDSCAPE to Decision.FORCE_TRUE,
            PackageManager.FEATURE_ETHERNET to Decision.FORCE_TRUE,
            PackageManager.FEATURE_TOUCHSCREEN to Decision.FORCE_FALSE,
            PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH to Decision.FORCE_FALSE,
            PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH_DISTINCT to Decision.FORCE_FALSE,
            PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH_JAZZHAND to Decision.FORCE_FALSE,
            PackageManager.FEATURE_PC to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_CHROME_ARC to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_CHROME_ARC_DEVICE_MGMT to Decision.FORCE_FALSE,
            PackageManager.FEATURE_WATCH to Decision.FORCE_FALSE,
            PackageManager.FEATURE_AUTOMOTIVE to Decision.FORCE_FALSE,
            PackageManager.FEATURE_TELEPHONY to Decision.FORCE_FALSE
        ),
        builtIn = true,
        nameRes = R.string.template_tv_name,
        subtitleRes = R.string.template_tv_subtitle,
        descriptionRes = R.string.template_tv_desc,
        badgeRes = R.string.template_tv_badge
    )

    val VARIANT_TABLET = FeatureTemplate(
        id = "builtin_variant_tablet",
        rules = linkedMapOf(
            PackageManager.FEATURE_TOUCHSCREEN to Decision.FORCE_TRUE,
            PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH to Decision.FORCE_TRUE,
            PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT to Decision.FORCE_TRUE,
            PackageManager.FEATURE_PICTURE_IN_PICTURE to Decision.FORCE_TRUE,
            PackageManager.FEATURE_SCREEN_LANDSCAPE to Decision.FORCE_TRUE,
            PackageManager.FEATURE_SCREEN_PORTRAIT to Decision.FORCE_TRUE,
            PackageManager.FEATURE_TELEPHONY to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_TELEVISION to Decision.FORCE_FALSE,
            PackageManager.FEATURE_LEANBACK to Decision.FORCE_FALSE,
            PackageManager.FEATURE_LEANBACK_ONLY to Decision.FORCE_FALSE,
            PackageManager.FEATURE_PC to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_CHROME_ARC to Decision.FORCE_FALSE,
            PackageManager.FEATURE_WATCH to Decision.FORCE_FALSE,
            PackageManager.FEATURE_AUTOMOTIVE to Decision.FORCE_FALSE
        ),
        builtIn = true,
        nameRes = R.string.template_tablet_name,
        subtitleRes = R.string.template_tablet_subtitle,
        descriptionRes = R.string.template_tablet_desc,
        badgeRes = R.string.template_tablet_badge
    )

    val VARIANT_PHONE = FeatureTemplate(
        id = "builtin_variant_phone",
        rules = linkedMapOf(
            PackageManager.FEATURE_TOUCHSCREEN to Decision.FORCE_TRUE,
            PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH to Decision.FORCE_TRUE,
            PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH_DISTINCT to Decision.FORCE_TRUE,
            PackageManager.FEATURE_TELEPHONY to Decision.FORCE_TRUE,
            PackageManager.FEATURE_SCREEN_PORTRAIT to Decision.FORCE_TRUE,
            PackageManager.FEATURE_SCREEN_LANDSCAPE to Decision.FORCE_TRUE,
            PackageManager.FEATURE_PC to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_CHROME_ARC to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_CHROME_ARC_DEVICE_MGMT to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_TELEVISION to Decision.FORCE_FALSE,
            PackageManager.FEATURE_LEANBACK to Decision.FORCE_FALSE,
            PackageManager.FEATURE_LEANBACK_ONLY to Decision.FORCE_FALSE,
            PackageManager.FEATURE_AUTOMOTIVE to Decision.FORCE_FALSE,
            PackageManager.FEATURE_WATCH to Decision.FORCE_FALSE
        ),
        builtIn = true,
        nameRes = R.string.template_phone_name,
        subtitleRes = R.string.template_phone_subtitle,
        descriptionRes = R.string.template_phone_desc,
        badgeRes = R.string.template_phone_badge
    )

    val VARIANT_AUTOMOTIVE = FeatureTemplate(
        id = "builtin_variant_automotive",
        rules = linkedMapOf(
            PackageManager.FEATURE_AUTOMOTIVE to Decision.FORCE_TRUE,
            PackageManager.FEATURE_SCREEN_LANDSCAPE to Decision.FORCE_TRUE,
            PackageManager.FEATURE_LOCATION_GPS to Decision.FORCE_TRUE,
            PackageManager.FEATURE_TOUCHSCREEN to Decision.FORCE_TRUE,
            PackageManager.FEATURE_PC to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_CHROME_ARC to Decision.FORCE_FALSE,
            FeatureCatalog.FEATURE_TELEVISION to Decision.FORCE_FALSE,
            PackageManager.FEATURE_LEANBACK to Decision.FORCE_FALSE,
            PackageManager.FEATURE_WATCH to Decision.FORCE_FALSE
        ),
        builtIn = true,
        nameRes = R.string.template_automotive_name,
        subtitleRes = R.string.template_automotive_subtitle,
        descriptionRes = R.string.template_automotive_desc,
        badgeRes = R.string.template_automotive_badge
    )

    val ALL: List<FeatureTemplate> = listOf(
        VARIANT_PC,
        VARIANT_TV,
        VARIANT_TABLET,
        VARIANT_PHONE,
        VARIANT_AUTOMOTIVE
    )
}
