package io.github.indusy55.featuremanager.ui.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.data.Decision
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.data.FeatureTemplate
import io.github.indusy55.featuremanager.data.cleanFeatureLabels
import io.github.indusy55.featuremanager.i18n.resolveDescription
import io.github.indusy55.featuremanager.i18n.resolveLabel
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.components.AppTextField
import io.github.indusy55.featuremanager.ui.components.CustomFeatureDialog
import io.github.indusy55.featuremanager.ui.components.DecisionMapSaver
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.components.SearchField
import io.github.indusy55.featuremanager.ui.components.StringMapSaver
import io.github.indusy55.featuremanager.ui.components.TextActionButton
import io.github.indusy55.featuremanager.ui.components.featureRuleItems
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TemplateEditorScreen(
    templateId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val repo = remember(context) { FeatureRepository.get(context) }
    val appRepo = remember(context) { AppListRepository.get(context) }
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val deviceFeatures by appRepo.deviceFeatures.collectAsStateWithLifecycle()
    val settings = state.settings

    val source = if (templateId == null) {
        null
    } else {
        state.allTemplates.firstOrNull { it.id == templateId }
    }
    val templateMissing = templateId != null && source == null

    var editingId by rememberSaveable(templateId) { mutableStateOf(templateId) }
    var name by rememberSaveable(templateId) {
        mutableStateOf(source?.displayName(context).orEmpty())
    }
    var subtitle by rememberSaveable(templateId) {
        mutableStateOf(source?.displaySubtitle(context).orEmpty())
    }
    var description by rememberSaveable(templateId) {
        mutableStateOf(source?.displayDescription(context).orEmpty())
    }
    var rules by rememberSaveable(templateId, stateSaver = DecisionMapSaver) {
        mutableStateOf<Map<String, Decision>>(LinkedHashMap(source?.rules.orEmpty()))
    }
    var featureLabels by rememberSaveable(templateId, stateSaver = StringMapSaver) {
        mutableStateOf(source?.featureLabels ?: emptyMap())
    }
    var query by rememberSaveable(templateId) { mutableStateOf("") }
    var showDeleteConfirm by rememberSaveable(templateId) { mutableStateOf(false) }
    var showFeatureDialog by rememberSaveable(templateId) { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val editingBuiltIn = editingId != null &&
        state.allTemplates.firstOrNull { it.id == editingId }?.builtIn == true
    val editableCustom = editingId?.let { id ->
        state.customTemplates.firstOrNull { it.id == id }
    }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun setDecision(feature: String, decision: Decision, label: String? = null) {
        val next = LinkedHashMap(rules)
        val nextLabels = featureLabels.toMutableMap()
        if (decision == Decision.DEFAULT) {
            next.remove(feature)
            nextLabels.remove(feature)
        } else {
            next[feature] = decision
            if (label != null) {
                val cleanLabel = label.trim()
                if (cleanLabel.isEmpty()) {
                    nextLabels.remove(feature)
                } else {
                    nextLabels[feature] = cleanLabel
                }
            }
        }
        rules = next
        featureLabels = cleanFeatureLabels(nextLabels, next.keys)
    }

    fun saveTemplate() {
        val finalName = name.trim().ifEmpty { resources.getString(R.string.template_untitled) }
        val finalSubtitle = subtitle.trim().ifEmpty {
            resources.getString(R.string.template_default_subtitle)
        }
        val finalId = when {
            editingId.isNullOrBlank() || editingBuiltIn -> "custom_${System.currentTimeMillis()}"
            else -> editingId!!
        }
        val badge = when {
            editingBuiltIn -> resources.getString(R.string.template_builtin_copy_badge)
            else -> editableCustom?.badge?.takeIf { it.isNotBlank() }
                ?: resources.getString(R.string.badge_custom)
        }
        val savedRules = rules.filterValues { it != Decision.DEFAULT }
        val savedLabels = cleanFeatureLabels(featureLabels, savedRules.keys)
        repo.saveCustomTemplate(
            FeatureTemplate(
                id = finalId,
                name = finalName,
                subtitle = finalSubtitle,
                description = description.trim(),
                rules = savedRules,
                builtIn = false,
                badge = badge,
                featureLabels = savedLabels
            )
        )
        editingId = finalId
        name = finalName
        subtitle = finalSubtitle
        featureLabels = savedLabels
        notify(resources.getString(R.string.template_editor_saved, finalName))
    }

    fun duplicateTemplate(template: FeatureTemplate) {
        val copy = repo.duplicateAsCustomTemplate(template)
        editingId = copy.id
        name = copy.displayName(context)
        subtitle = copy.displaySubtitle(context)
        description = copy.displayDescription(context)
        rules = LinkedHashMap(copy.rules)
        featureLabels = cleanFeatureLabels(copy.featureLabels, copy.rules.keys)
        notify(resources.getString(R.string.templates_duplicated, copy.displayName(context)))
    }

    val ruleKeys = rules.keys
    val catalog = remember(deviceFeatures, ruleKeys, featureLabels) {
        appRepo.buildCatalogWithDeviceState(
            extraKeys = ruleKeys,
            customLabels = featureLabels
        )
    }
    val keyword = query.trim()
    val grouped = remember(catalog, keyword, context) {
        catalog.filter { item ->
            keyword.isEmpty() ||
                item.spec.name.contains(keyword, ignoreCase = true) ||
                item.spec.resolveLabel(context).contains(keyword, ignoreCase = true) ||
                item.spec.resolveDescription(context).contains(keyword, ignoreCase = true)
        }.groupBy { it.spec.category }
    }
    val title = when {
        templateId == null -> stringResource(R.string.template_editor_new)
        templateMissing -> stringResource(R.string.template_editor_not_found)
        editingBuiltIn -> stringResource(R.string.template_editor_edit_copy)
        else -> stringResource(R.string.template_editor_edit)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            AdaptiveTopAppBar(
                title = title,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                actions = {
                    if (!templateMissing) {
                        IconButton(onClick = { showFeatureDialog = true }) {
                            Icon(
                                imageVector = MiuixIcons.Add,
                                contentDescription = stringResource(R.string.template_editor_add_custom_title),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        TextActionButton(
                            text = stringResource(R.string.action_save),
                            onClick = { saveTemplate() },
                            insideMargin = PaddingValues(horizontal = AppSpacing.md, vertical = 9.dp)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) }
    ) { padding ->
        if (templateMissing) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = MiuixIcons.Folder,
                    title = stringResource(R.string.template_editor_not_found),
                    message = stringResource(R.string.template_editor_not_found_message),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onBack
                )
            }
        } else {
            val contentPadding = PaddingValues(
                start = AppSpacing.md,
                end = AppSpacing.md,
                top = AppSpacing.md,
                bottom = AppSpacing.xxl
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = AppLayout.listMaxWidth)
                        .fillMaxWidth()
                        .imePadding(),
                    state = rememberLazyListState(),
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.Top
                ) {
                    item(key = "meta", contentType = "meta") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = AppSpacing.xl),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                        ) {
                            AppTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = stringResource(R.string.template_editor_name),
                                modifier = Modifier.fillMaxWidth()
                            )
                            AppTextField(
                                value = subtitle,
                                onValueChange = { subtitle = it },
                                label = stringResource(R.string.template_editor_subtitle),
                                modifier = Modifier.fillMaxWidth()
                            )
                            AppTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = stringResource(R.string.template_editor_description),
                                singleLine = false,
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = stringResource(
                                    R.string.configured_app_counts,
                                    rules.values.count { it == Decision.FORCE_TRUE },
                                    rules.values.count { it == Decision.FORCE_FALSE }
                                ),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            if (editingBuiltIn) {
                                Text(
                                    text = stringResource(R.string.template_editor_builtin_notice),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            if (editableCustom != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                                ) {
                                    TextActionButton(
                                        text = stringResource(R.string.action_duplicate_template),
                                        onClick = { duplicateTemplate(editableCustom) },
                                        insideMargin = PaddingValues(
                                            horizontal = AppSpacing.sm,
                                            vertical = AppSpacing.sm
                                        )
                                    )
                                    TextActionButton(
                                        text = stringResource(R.string.template_editor_delete),
                                        onClick = { showDeleteConfirm = true },
                                        danger = true,
                                        insideMargin = PaddingValues(
                                            horizontal = AppSpacing.sm,
                                            vertical = AppSpacing.sm
                                        )
                                    )
                                }
                            }
                        }
                    }

                    stickyHeader(key = "search") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MiuixTheme.colorScheme.surface)
                                .padding(top = AppSpacing.xs, bottom = AppSpacing.sm)
                        ) {
                            SearchField(
                                query = query,
                                onQueryChange = { query = it },
                                placeholder = stringResource(R.string.template_editor_search)
                            )
                        }
                    }

                    featureRuleItems(
                        grouped = grouped,
                        rules = rules,
                        onDecisionChange = { feature, decision ->
                            setDecision(feature, decision)
                        },
                        onRemoveCustom = { feature ->
                            val label = catalog
                                .firstOrNull { it.spec.name == feature }
                                ?.spec
                                ?.resolveLabel(context)
                                ?: feature
                            setDecision(feature, Decision.DEFAULT)
                            notify(resources.getString(R.string.snack_feature_removed, label))
                        },
                        compact = settings.compactCards
                    )

                    if (grouped.isEmpty()) {
                        item(key = "empty", contentType = "empty") {
                            EmptyState(
                                icon = MiuixIcons.Folder,
                                title = stringResource(R.string.template_editor_empty_title),
                                message = stringResource(R.string.template_editor_empty_message),
                                modifier = Modifier.padding(vertical = AppSpacing.xxl)
                            )
                        }
                    }
                }
            }
        }

        CustomFeatureDialog(
            show = showFeatureDialog,
            existingFeature = { feature -> catalog.any { it.spec.name == feature } },
            onAdd = { feature, displayName ->
                setDecision(feature, Decision.FORCE_TRUE, displayName)
                notify(
                    resources.getString(
                        R.string.template_editor_added_feature,
                        displayName.ifBlank { feature }
                    )
                )
            },
            onDismissRequest = { showFeatureDialog = false }
        )

        OverlayDialog(
            show = showDeleteConfirm && editableCustom != null,
            title = stringResource(R.string.templates_delete_title),
            onDismissRequest = { showDeleteConfirm = false }
        ) {
            if (editableCustom != null) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                    Text(
                        text = stringResource(
                            R.string.template_editor_delete_message,
                            editableCustom.displayName(context)
                        ),
                        style = MiuixTheme.textStyles.body2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        TextButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { showDeleteConfirm = false },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                repo.deleteCustomTemplate(editableCustom.id)
                                onBack()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                color = MiuixTheme.colorScheme.error,
                                contentColor = MiuixTheme.colorScheme.onError
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.action_delete),
                                style = MiuixTheme.textStyles.button
                            )
                        }
                    }
                }
            }
        }
    }
}
