package io.github.indusy55.featuremanager.data

import android.content.Context
import android.content.Intent
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.core.ConfigContract
import io.github.indusy55.featuremanager.core.FeatureCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class ResolvedConfigSnapshot(
    val packageName: String,
    val add: Array<String>,
    val remove: Array<String>,
    val version: Int,
    val hasActiveRules: Boolean
)

class FeatureRepository private constructor(private val appContext: Context) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    @Volatile
    private var currentState: PersistedAppState = loadFromDisk()

    private val _stateFlow = MutableStateFlow(currentState)
    val stateFlow: StateFlow<PersistedAppState> = _stateFlow.asStateFlow()

    val current: PersistedAppState
        get() = currentState

    fun getAppConfig(packageName: String): AppFeatureConfig {
        return currentState.appConfigs[packageName] ?: AppFeatureConfig(packageName = packageName)
    }

    fun resolveForProvider(packageName: String): ResolvedConfigSnapshot {
        val state = currentState
        val config = state.appConfigs[packageName]
        if (config == null || !config.enabled || !config.hasActiveRules) {
            return ResolvedConfigSnapshot(
                packageName = packageName,
                add = emptyArray(),
                remove = emptyArray(),
                version = state.revision,
                hasActiveRules = false
            )
        }
        return ResolvedConfigSnapshot(
            packageName = packageName,
            add = config.addedFeatures.toTypedArray(),
            remove = config.removedFeatures.toTypedArray(),
            version = state.revision,
            hasActiveRules = true
        )
    }

    fun setDecision(
        packageName: String,
        featureName: String,
        decision: Decision,
        label: String? = null
    ) {
        val cleanFeature = featureName.trim()
        if (cleanFeature.isEmpty()) return
        mutate(bumpRevision = true, notifyChange = true) { state ->
            val existing = state.appConfigs[packageName] ?: AppFeatureConfig(packageName = packageName)
            val nextRules = existing.rules.toMutableMap()
            val nextLabels = existing.featureLabels.toMutableMap()
            if (decision == Decision.DEFAULT) {
                nextRules.remove(cleanFeature)
                nextLabels.remove(cleanFeature)
            } else {
                nextRules[cleanFeature] = decision
                if (label != null) {
                    val cleanLabel = label.trim()
                    if (cleanLabel.isEmpty()) {
                        nextLabels.remove(cleanFeature)
                    } else {
                        nextLabels[cleanFeature] = cleanLabel
                    }
                }
            }
            val nextConfigs = state.appConfigs.toMutableMap()
            if (nextRules.isEmpty()) {
                nextConfigs.remove(packageName)
            } else {
                nextConfigs[packageName] = existing.copy(
                    rules = nextRules,
                    featureLabels = cleanFeatureLabels(nextLabels, nextRules.keys),
                    updatedAt = System.currentTimeMillis()
                )
            }
            state.copy(appConfigs = nextConfigs)
        }
    }

    fun setAppRules(
        packageName: String,
        rules: Map<String, Decision>,
        appliedTemplates: List<String>? = null,
        featureLabels: Map<String, String>? = null
    ) {
        mutate(bumpRevision = true, notifyChange = true) { state ->
            val existing = state.appConfigs[packageName] ?: AppFeatureConfig(packageName = packageName)
            val cleaned = rules
                .mapKeys { it.key.trim() }
                .filter { it.key.isNotEmpty() && it.value != Decision.DEFAULT }
            val cleanedLabels = if (featureLabels != null) {
                cleanFeatureLabels(featureLabels, cleaned.keys)
            } else {
                cleanFeatureLabels(existing.featureLabels, cleaned.keys)
            }
            val nextConfigs = state.appConfigs.toMutableMap()
            if (cleaned.isEmpty()) {
                nextConfigs.remove(packageName)
            } else {
                nextConfigs[packageName] = existing.copy(
                    rules = cleaned,
                    featureLabels = cleanedLabels,
                    appliedTemplates = appliedTemplates ?: existing.appliedTemplates,
                    updatedAt = System.currentTimeMillis()
                )
            }
            state.copy(appConfigs = nextConfigs)
        }
    }

    fun clearAppRules(packageName: String) {
        mutate(bumpRevision = true, notifyChange = true) { state ->
            val nextConfigs = state.appConfigs.toMutableMap()
            nextConfigs.remove(packageName)
            state.copy(appConfigs = nextConfigs)
        }
    }

    fun setAppEnabled(packageName: String, enabled: Boolean) {
        mutate(bumpRevision = true, notifyChange = true) { state ->
            val config = state.appConfigs[packageName] ?: return@mutate state
            val nextConfigs = state.appConfigs.toMutableMap()
            nextConfigs[packageName] = config.copy(
                enabled = enabled,
                updatedAt = System.currentTimeMillis()
            )
            state.copy(appConfigs = nextConfigs)
        }
    }

    /**
     * Applies a [FeatureTemplate] as a patch over one or more target packages.
     * - When [replaceExisting] is false (default patch mode), non-DEFAULT rules in [template]
     *   override matching features in the target app while leaving unrelated features intact.
     * - When [replaceExisting] is true, the app's rules are replaced with the template's rules.
     */
    fun applyTemplatePatch(
        packageNames: Collection<String>,
        template: FeatureTemplate,
        replaceExisting: Boolean = false
    ) {
        if (packageNames.isEmpty()) return
        val now = System.currentTimeMillis()
        mutate(bumpRevision = true, notifyChange = true) { state ->
            val nextConfigs = state.appConfigs.toMutableMap()
            for (pkg in packageNames) {
                if (!ConfigContract.isValidPackageName(pkg)) continue
                val existing = nextConfigs[pkg] ?: AppFeatureConfig(packageName = pkg)
                val mergedRules = if (replaceExisting) {
                    mutableMapOf()
                } else {
                    existing.rules.toMutableMap()
                }
                val mergedLabels = if (replaceExisting) {
                    mutableMapOf()
                } else {
                    existing.featureLabels.toMutableMap()
                }
                for ((feat, decision) in template.rules) {
                    val key = feat.trim()
                    if (key.isEmpty()) continue
                    if (decision == Decision.DEFAULT) {
                        mergedRules.remove(key)
                        mergedLabels.remove(key)
                    } else {
                        mergedRules[key] = decision
                        val templateLabel = template.featureLabels[key]?.trim()
                        when {
                            !templateLabel.isNullOrEmpty() -> mergedLabels[key] = templateLabel
                            replaceExisting -> mergedLabels.remove(key)
                        }
                    }
                }
                val cleanedLabels = cleanFeatureLabels(mergedLabels, mergedRules.keys)
                val templateName = template.displayName(appContext)
                val nextTemplates = if (replaceExisting) {
                    listOf(templateName)
                } else {
                    (existing.appliedTemplates + templateName).distinct().takeLast(4)
                }
                if (mergedRules.isEmpty()) {
                    nextConfigs.remove(pkg)
                } else {
                    nextConfigs[pkg] = existing.copy(
                        rules = mergedRules,
                        featureLabels = cleanedLabels,
                        appliedTemplates = nextTemplates,
                        updatedAt = now
                    )
                }
            }
            state.copy(appConfigs = nextConfigs)
        }
    }

    fun saveCustomTemplate(template: FeatureTemplate) {
        val cleanedRules = template.rules
            .mapKeys { it.key.trim() }
            .filter { it.key.isNotEmpty() && it.value != Decision.DEFAULT }
        val normalized = template.copy(
            name = template.name.trim().ifEmpty { appContext.getString(R.string.template_untitled) },
            subtitle = template.subtitle.trim().ifEmpty {
                appContext.getString(R.string.template_default_subtitle)
            },
            rules = cleanedRules,
            featureLabels = cleanFeatureLabels(template.featureLabels, cleanedRules.keys),
            builtIn = false,
            nameRes = 0,
            subtitleRes = 0,
            descriptionRes = 0,
            badgeRes = 0
        )
        mutate(bumpRevision = false, notifyChange = false) { state ->
            val list = state.customTemplates.toMutableList()
            val index = list.indexOfFirst { it.id == normalized.id }
            if (index >= 0) {
                list[index] = normalized
            } else {
                list.add(normalized)
            }
            state.copy(customTemplates = list)
        }
    }

    fun deleteCustomTemplate(templateId: String) {
        mutate(bumpRevision = false, notifyChange = false) { state ->
            state.copy(
                customTemplates = state.customTemplates.filterNot { it.id == templateId }
            )
        }
    }

    fun saveCustomFeature(name: String, displayName: String) {
        val cleanName = name.trim()
        if (!ConfigContract.isValidPackageName(cleanName)) return
        if (FeatureCatalog.findSpec(cleanName) != null) return
        val cleanLabel = displayName.trim()
        mutate(bumpRevision = false, notifyChange = false) { state ->
            if (state.customFeatures[cleanName] == cleanLabel) return@mutate state
            val updated = LinkedHashMap(state.customFeatures)
            updated[cleanName] = cleanLabel
            state.copy(customFeatures = updated)
        }
    }

    fun deleteCustomFeature(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val now = System.currentTimeMillis()
        val affectsRules = currentState.appConfigs.values.any { cleanName in it.rules } ||
            currentState.customTemplates.any { cleanName in it.rules }
        mutate(bumpRevision = affectsRules, notifyChange = affectsRules) { state ->
            if (cleanName !in state.customFeatures &&
                state.appConfigs.values.none { cleanName in it.rules || cleanName in it.featureLabels } &&
                state.customTemplates.none { cleanName in it.rules || cleanName in it.featureLabels }
            ) {
                return@mutate state
            }
            val nextConfigs = LinkedHashMap<String, AppFeatureConfig>()
            for ((pkg, config) in state.appConfigs) {
                if (cleanName !in config.rules && cleanName !in config.featureLabels) {
                    nextConfigs[pkg] = config
                    continue
                }
                val nextRules = config.rules - cleanName
                if (nextRules.isNotEmpty()) {
                    nextConfigs[pkg] = config.copy(
                        rules = nextRules,
                        featureLabels = config.featureLabels - cleanName,
                        updatedAt = now
                    )
                }
            }
            val nextTemplates = state.customTemplates.map { template ->
                if (cleanName !in template.rules && cleanName !in template.featureLabels) {
                    template
                } else {
                    template.copy(
                        rules = template.rules - cleanName,
                        featureLabels = template.featureLabels - cleanName
                    )
                }
            }
            state.copy(
                appConfigs = nextConfigs,
                customTemplates = nextTemplates,
                customFeatures = state.customFeatures - cleanName
            )
        }
    }

    fun duplicateAsCustomTemplate(source: FeatureTemplate): FeatureTemplate {
        val copy = FeatureTemplate(
            id = "custom_${System.currentTimeMillis()}",
            name = appContext.getString(R.string.template_copy_name, source.displayName(appContext)),
            subtitle = source.displaySubtitle(appContext),
            description = source.displayDescription(appContext),
            rules = LinkedHashMap(source.rules),
            builtIn = false,
            badge = appContext.getString(R.string.badge_custom),
            featureLabels = source.featureLabels
        )
        saveCustomTemplate(copy)
        return copy
    }

    fun updateSettings(transform: (AppearanceSettings) -> AppearanceSettings) {
        mutate(bumpRevision = false, notifyChange = false) { state ->
            state.copy(settings = transform(state.settings))
        }
    }

    fun markConfigLoaded(loaded: LoadedProcessState) {
        mutate(bumpRevision = false, notifyChange = false) { state ->
            val nextLoaded = state.loadedStates.toMutableMap()
            nextLoaded[loaded.packageName] = loaded
            state.copy(loadedStates = nextLoaded)
        }
    }

    fun exportToJsonString(): String {
        return serializeState(currentState).toString(2)
    }

    fun importFromJsonString(rawJson: String): Result<Int> {
        return runCatching {
            val parsed = deserializeState(JSONObject(rawJson))
            mutate(bumpRevision = true, notifyChange = true) { current ->
                current.copy(
                    appConfigs = current.appConfigs + parsed.appConfigs,
                    customTemplates = (current.customTemplates + parsed.customTemplates)
                        .distinctBy { it.id },
                    customFeatures = current.customFeatures + parsed.customFeatures
                )
            }
            parsed.appConfigs.size
        }
    }

    private fun mutate(
        bumpRevision: Boolean,
        notifyChange: Boolean,
        block: (PersistedAppState) -> PersistedAppState
    ) {
        val updated = synchronized(lock) {
            val candidate = block(currentState)
            if (candidate == currentState) return
            val withRev = if (bumpRevision) {
                candidate.copy(revision = currentState.revision + 1)
            } else {
                candidate
            }
            saveToDiskLocked(withRev)
            currentState = withRev
            withRev
        }
        _stateFlow.value = updated
        if (notifyChange) {
            runCatching {
                appContext.sendBroadcast(
                    Intent(ConfigContract.ACTION_CONFIG_CHANGED).apply {
                        putExtra(ConfigContract.EXTRA_VERSION, updated.revision)
                    }
                )
            }
        }
    }

    private fun loadFromDisk(): PersistedAppState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return PersistedAppState()
        return runCatching { deserializeState(JSONObject(raw)) }
            .getOrElse { PersistedAppState() }
    }

    private fun saveToDiskLocked(state: PersistedAppState) {
        val serialized = serializeState(state).toString()
        prefs.edit().putString(KEY_STATE_JSON, serialized).apply()
    }

    private fun serializeState(state: PersistedAppState): JSONObject {
        val root = JSONObject()
        root.put("revision", state.revision)

        val appsObj = JSONObject()
        for ((pkg, cfg) in state.appConfigs) {
            if (!cfg.hasActiveRules) continue
            val cfgObj = JSONObject()
            val rulesObj = JSONObject()
            for ((feat, dec) in cfg.rules) {
                if (dec != Decision.DEFAULT) {
                    rulesObj.put(feat, dec.name)
                }
            }
            cfgObj.put("rules", rulesObj)
            cfgObj.put("featureLabels", JSONObject(cfg.featureLabels))
            cfgObj.put("appliedTemplates", JSONArray(cfg.appliedTemplates))
            cfgObj.put("enabled", cfg.enabled)
            appsObj.put(pkg, cfgObj)
        }
        root.put("appConfigs", appsObj)

        val templatesArr = JSONArray()
        for (tpl in state.customTemplates) {
            val tplObj = JSONObject()
            tplObj.put("id", tpl.id)
            tplObj.put("name", tpl.name)
            tplObj.put("subtitle", tpl.subtitle)
            tplObj.put("description", tpl.description)
            tplObj.put("badge", tpl.badge)
            val rulesObj = JSONObject()
            for ((feat, dec) in tpl.rules) {
                if (dec != Decision.DEFAULT) {
                    rulesObj.put(feat, dec.name)
                }
            }
            tplObj.put("rules", rulesObj)
            tplObj.put("featureLabels", JSONObject(tpl.featureLabels))
            templatesArr.put(tplObj)
        }
        root.put("customTemplates", templatesArr)

        val customFeaturesObj = JSONObject()
        for ((name, label) in state.customFeatures) {
            customFeaturesObj.put(name, label)
        }
        root.put("customFeatures", customFeaturesObj)

        val settingsObj = JSONObject().apply {
            put("themeMode", state.settings.themeMode.name)
            put("dynamicColor", state.settings.dynamicColor)
            put("pureBlackDark", state.settings.pureBlackDark)
            put("homeGridColumns", state.settings.homeGridColumns)
            put("compactCards", state.settings.compactCards)
            put("showSystemAppsByDefault", state.settings.showSystemAppsByDefault)
            put("autoRequestScopeOnSave", state.settings.autoRequestScopeOnSave)
        }
        root.put("settings", settingsObj)

        val loadedObj = JSONObject()
        for ((pkg, l) in state.loadedStates) {
            loadedObj.put(
                pkg,
                JSONObject().apply {
                    put("processName", l.processName)
                    put("configVersion", l.configVersion)
                    put("timestamp", l.timestamp)
                    put("addedCount", l.addedCount)
                    put("removedCount", l.removedCount)
                    put("rulesFingerprint", l.rulesFingerprint)
                }
            )
        }
        root.put("loadedStates", loadedObj)
        return root
    }

    private fun deserializeState(root: JSONObject): PersistedAppState {
        val revision = root.optInt("revision", 1).coerceAtLeast(1)

        val appConfigs = LinkedHashMap<String, AppFeatureConfig>()
        val appsObj = root.optJSONObject("appConfigs")
        if (appsObj != null) {
            val keys = appsObj.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val cfgObj = appsObj.optJSONObject(pkg) ?: continue
                val rulesObj = cfgObj.optJSONObject("rules")
                val rules = LinkedHashMap<String, Decision>()
                if (rulesObj != null) {
                    val featKeys = rulesObj.keys()
                    while (featKeys.hasNext()) {
                        val feat = featKeys.next()
                        val decName = rulesObj.optString(feat)
                        val dec = runCatching { Decision.valueOf(decName) }
                            .getOrDefault(Decision.DEFAULT)
                        if (dec != Decision.DEFAULT) {
                            rules[feat] = dec
                        }
                    }
                }
                val appliedTemplates = mutableListOf<String>()
                val tplArr = cfgObj.optJSONArray("appliedTemplates")
                if (tplArr != null) {
                    for (i in 0 until tplArr.length()) {
                        val name = tplArr.optString(i)
                        if (name.isNotBlank()) appliedTemplates.add(name)
                    }
                }
                if (rules.isNotEmpty()) {
                    val featureLabels = cleanFeatureLabels(
                        readFeatureLabels(cfgObj.optJSONObject("featureLabels")),
                        rules.keys
                    )
                    appConfigs[pkg] = AppFeatureConfig(
                        packageName = pkg,
                        rules = rules,
                        featureLabels = featureLabels,
                        appliedTemplates = appliedTemplates,
                        enabled = cfgObj.optBoolean("enabled", true),
                        updatedAt = cfgObj.optLong("updatedAt", 0L)
                    )
                }
            }
        }

        val customTemplates = mutableListOf<FeatureTemplate>()
        val templatesArr = root.optJSONArray("customTemplates")
        if (templatesArr != null) {
            for (i in 0 until templatesArr.length()) {
                val tplObj = templatesArr.optJSONObject(i) ?: continue
                val id = tplObj.optString("id").ifBlank { "custom_$i" }
                val name = tplObj.optString("name").ifBlank {
                    appContext.getString(R.string.template_untitled)
                }
                val subtitle = tplObj.optString(
                    "subtitle",
                    appContext.getString(R.string.template_default_subtitle)
                )
                val description = tplObj.optString("description", "")
                val badge = tplObj.optString("badge", appContext.getString(R.string.badge_custom))
                val rulesObj = tplObj.optJSONObject("rules")
                val rules = LinkedHashMap<String, Decision>()
                if (rulesObj != null) {
                    val featKeys = rulesObj.keys()
                    while (featKeys.hasNext()) {
                        val feat = featKeys.next()
                        val dec = runCatching { Decision.valueOf(rulesObj.optString(feat)) }
                            .getOrDefault(Decision.DEFAULT)
                        if (dec != Decision.DEFAULT) {
                            rules[feat] = dec
                        }
                    }
                }
                customTemplates.add(
                    FeatureTemplate(
                        id = id,
                        name = name,
                        subtitle = subtitle,
                        description = description,
                        rules = rules,
                        builtIn = false,
                        badge = badge,
                        featureLabels = cleanFeatureLabels(
                            readFeatureLabels(tplObj.optJSONObject("featureLabels")),
                            rules.keys
                        )
                    )
                )
            }
        }

        val customFeatures = LinkedHashMap<String, String>()
        root.optJSONObject("customFeatures")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val name = keys.next().trim()
                if (name.isNotEmpty()) {
                    customFeatures[name] = obj.optString(name).trim()
                }
            }
        }
        val builtInNames = FeatureCatalog.KNOWN_FEATURES.mapTo(HashSet()) { it.name }
        val nativeNames = runCatching {
            appContext.packageManager.systemAvailableFeatures
                ?.mapNotNull { info -> info?.name?.takeIf { it.isNotBlank() } }
                ?.toSet()
                ?: emptySet()
        }.getOrDefault(emptySet())
        fun registerLegacyCustom(name: String, label: String = "") {
            val cleanName = name.trim()
            if (cleanName.isEmpty() || cleanName in builtInNames || cleanName in nativeNames) return
            if (!customFeatures.containsKey(cleanName)) {
                customFeatures[cleanName] = label.trim()
            }
        }
        for (config in appConfigs.values) {
            for ((key, label) in config.featureLabels) registerLegacyCustom(key, label)
            for (key in config.rules.keys) registerLegacyCustom(key)
        }
        for (template in customTemplates) {
            for ((key, label) in template.featureLabels) registerLegacyCustom(key, label)
            for (key in template.rules.keys) registerLegacyCustom(key)
        }

        val settingsObj = root.optJSONObject("settings")
        val settings = if (settingsObj != null) {
            AppearanceSettings(
                themeMode = runCatching {
                    ThemeMode.valueOf(settingsObj.optString("themeMode", ThemeMode.SYSTEM.name))
                }.getOrDefault(ThemeMode.SYSTEM),
                dynamicColor = settingsObj.optBoolean("dynamicColor", true),
                pureBlackDark = settingsObj.optBoolean("pureBlackDark", false),
                homeGridColumns = settingsObj.optInt("homeGridColumns", 4).coerceIn(1, 4),
                compactCards = settingsObj.optBoolean("compactCards", false),
                showSystemAppsByDefault = settingsObj.optBoolean("showSystemAppsByDefault", false),
                autoRequestScopeOnSave = settingsObj.optBoolean("autoRequestScopeOnSave", true)
            )
        } else {
            AppearanceSettings()
        }

        val loadedStates = LinkedHashMap<String, LoadedProcessState>()
        val loadedObj = root.optJSONObject("loadedStates")
        if (loadedObj != null) {
            val keys = loadedObj.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val item = loadedObj.optJSONObject(pkg) ?: continue
                loadedStates[pkg] = LoadedProcessState(
                    packageName = pkg,
                    processName = item.optString("processName", pkg),
                    configVersion = item.optInt("configVersion", 0),
                    timestamp = item.optLong("timestamp", 0L),
                    addedCount = item.optInt("addedCount", 0),
                    removedCount = item.optInt("removedCount", 0),
                    rulesFingerprint = item.optString("rulesFingerprint", ""),
                )
            }
        }

        return PersistedAppState(
            revision = revision,
            appConfigs = appConfigs,
            customTemplates = customTemplates,
            customFeatures = customFeatures,
            settings = settings,
            loadedStates = loadedStates
        )
    }

    private fun readFeatureLabels(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val labels = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val label = obj.optString(key).trim()
            if (key.isNotBlank() && label.isNotEmpty()) {
                labels[key] = label
            }
        }
        return labels
    }

    companion object {
        private const val PREFS_NAME = "feature_manager_store"
        private const val KEY_STATE_JSON = "persisted_state_v1"

        @Volatile
        private var instance: FeatureRepository? = null

        fun get(context: Context): FeatureRepository {
            return instance ?: synchronized(this) {
                instance ?: FeatureRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
