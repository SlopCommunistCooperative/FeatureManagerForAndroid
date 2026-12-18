package io.github.indusy55.featuremanager.ui.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.data.AppFeatureConfig
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.data.Decision
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.i18n.resolveDescription
import io.github.indusy55.featuremanager.i18n.resolveLabel
import io.github.indusy55.featuremanager.i18n.resolveTitle
import io.github.indusy55.featuremanager.service.FrameworkService
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.components.AppIcon
import io.github.indusy55.featuremanager.ui.components.AppScopeStatusChip
import io.github.indusy55.featuremanager.ui.components.CustomFeatureDialog
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.components.RuleCountSummary
import io.github.indusy55.featuremanager.ui.components.SearchField
import io.github.indusy55.featuremanager.ui.components.featureRuleItems
import io.github.indusy55.featuremanager.ui.components.formatLoadedTime
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRulesScreen(
    packageName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val repo = remember(context) { FeatureRepository.get(context) }
    val appRepo = remember(context) { AppListRepository.get(context) }
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val installedApps by appRepo.installedApps.collectAsStateWithLifecycle()
    val deviceFeatures by appRepo.deviceFeatures.collectAsStateWithLifecycle()
    val framework by FrameworkService.status.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        FrameworkService.scopeEvents.collect { message ->
            snackbarHostState.showSnackbar(message.resolve(context))
        }
    }

    val config = remember(state.appConfigs, packageName) {
        state.appConfigs[packageName] ?: AppFeatureConfig(packageName = packageName)
    }
    val loadedState = state.loadedStates[packageName]
    val appInfo = remember(installedApps, packageName) {
        installedApps.firstOrNull { it.packageName == packageName }
    }
    val appLabel = appInfo?.label?.takeIf { it.isNotBlank() } ?: packageName
    val unknownText = stringResource(R.string.unknown)
    val appVersion = appInfo?.versionName?.takeIf { it.isNotBlank() } ?: unknownText

    var query by rememberSaveable(packageName) { mutableStateOf("") }
    var replaceExisting by rememberSaveable(packageName) { mutableStateOf(false) }
    var showFeatureDialog by rememberSaveable(packageName) { mutableStateOf(false) }
    var showTemplateDialog by rememberSaveable(packageName) { mutableStateOf(false) }
    var showMoreSheet by rememberSaveable(packageName) { mutableStateOf(false) }
    var autoScopeRequested by rememberSaveable(packageName) { mutableStateOf(false) }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun runUndoable(message: String, action: () -> Unit) {
        val previousRules = config.rules
        val previousTemplates = config.appliedTemplates
        val previousLabels = config.featureLabels
        action()
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = resources.getString(R.string.action_undo),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                repo.setAppRules(
                    packageName,
                    previousRules,
                    previousTemplates,
                    previousLabels
                )
            }
        }
    }

    fun maybeAutoRequestScope() {
        if (!autoScopeRequested &&
            state.settings.autoRequestScopeOnSave &&
            framework.isConnected &&
            !framework.isPackageInScope(packageName)
        ) {
            autoScopeRequested = true
            FrameworkService.requestScope(listOf(packageName))
        }
    }

    val catalog = remember(deviceFeatures, config.rules.keys, config.featureLabels) {
        appRepo.buildCatalogWithDeviceState(
            extraKeys = config.rules.keys,
            customLabels = config.featureLabels
        )
    }
    val groupedFeatures = remember(catalog, query, context) {
        val keyword = query.trim()
        catalog.asSequence()
            .filter { item ->
                keyword.isEmpty() ||
                    item.spec.name.contains(keyword, ignoreCase = true) ||
                    item.spec.resolveLabel(context).contains(keyword, ignoreCase = true) ||
                    item.spec.resolveDescription(context).contains(keyword, ignoreCase = true) ||
                    item.spec.category.resolveTitle(context).contains(keyword, ignoreCase = true)
            }
            .groupBy { it.spec.category }
    }

    val templates = remember(state.customTemplates) { state.allTemplates }
    val inScope = framework.isPackageInScope(packageName)
    val loadedTime = loadedState?.let { formatLoadedTime(it.timestamp) } ?: unknownText

    Scaffold(
        modifier = modifier,
        topBar = {
            AdaptiveTopAppBar(
                title = appLabel,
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
                    IconButton(onClick = { showFeatureDialog = true }) {
                        Icon(
                            imageVector = MiuixIcons.Add,
                            contentDescription = stringResource(R.string.template_editor_add_custom_title),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (config.hasActiveRules) {
                        IconButton(onClick = { showMoreSheet = true }) {
                            Icon(
                                imageVector = MiuixIcons.More,
                                contentDescription = stringResource(R.string.app_rules_more_actions),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) }
    ) { padding ->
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
                item(key = "overview", contentType = "overview") {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = AppSpacing.md),
                        cornerRadius = AppLayout.cardRadius,
                        insideMargin = PaddingValues(AppSpacing.lg)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppIcon(packageName = packageName, size = 40.dp)
                                Spacer(Modifier.width(AppSpacing.md))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = packageName,
                                        style = MiuixTheme.textStyles.body1.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.app_rules_config_line,
                                            appVersion
                                        ),
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(AppSpacing.sm))
                                AppScopeStatusChip(
                                    packageName = packageName,
                                    frameworkStatus = framework,
                                    loadedState = loadedState,
                                    configRevision = state.revision,
                                    expectedFingerprint = config.fingerprint,
                                    rulesEnabled = config.enabled
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (loadedState != null) {
                                        stringResource(
                                            R.string.app_rules_loaded_line,
                                            loadedTime
                                        )
                                    } else {
                                        stringResource(R.string.app_rules_not_loaded)
                                    },
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                if (config.appliedTemplates.isNotEmpty()) {
                                    Text(
                                        text = stringResource(
                                            R.string.app_rules_applied_templates,
                                            config.appliedTemplates.joinToString(", ")
                                        ),
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RuleCountSummary(config = config, modifier = Modifier.weight(1f))
                                Text(
                                    text = stringResource(R.string.app_rules_enable_switch),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                Spacer(Modifier.width(AppSpacing.sm))
                                Switch(
                                    checked = config.enabled,
                                    onCheckedChange = { enabled ->
                                        repo.setAppEnabled(packageName, enabled)
                                        if (enabled) maybeAutoRequestScope()
                                    }
                                )
                            }
                            if (!inScope) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                                ) {
                                    Button(
                                        onClick = { FrameworkService.requestScope(listOf(packageName)) },
                                        enabled = framework.isConnected,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_request_scope),
                                            style = MiuixTheme.textStyles.button
                                        )
                                    }
                                    Button(
                                        onClick = { showTemplateDialog = true },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColorsPrimary()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.app_rules_apply_template),
                                            style = MiuixTheme.textStyles.button
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Button(
                                        onClick = { showTemplateDialog = true },
                                        colors = ButtonDefaults.buttonColorsPrimary()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.app_rules_apply_template),
                                            style = MiuixTheme.textStyles.button
                                        )
                                    }
                                }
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
                            placeholder = stringResource(R.string.app_rules_search)
                        )
                    }
                }

                featureRuleItems(
                    grouped = groupedFeatures,
                    rules = config.rules,
                    onDecisionChange = { feature, decision ->
                        repo.setDecision(packageName, feature, decision)
                        maybeAutoRequestScope()
                    },
                    onRemoveCustom = { feature ->
                        val label = catalog
                            .firstOrNull { it.spec.name == feature }
                            ?.spec
                            ?.resolveLabel(context)
                            ?: feature
                        runUndoable(resources.getString(R.string.snack_feature_removed, label)) {
                            repo.setDecision(packageName, feature, Decision.DEFAULT)
                        }
                    },
                    compact = state.settings.compactCards
                )

                if (groupedFeatures.values.all { it.isEmpty() }) {
                    item(key = "empty", contentType = "empty") {
                        EmptyState(
                            icon = MiuixIcons.Search,
                            title = stringResource(R.string.app_rules_empty_title),
                            message = stringResource(R.string.app_rules_empty_message),
                            modifier = Modifier.padding(vertical = AppSpacing.xxl)
                        )
                    }
                }
            }
        }

        CustomFeatureDialog(
            show = showFeatureDialog,
            existingFeature = { feature -> catalog.any { it.spec.name == feature } },
            onAdd = { feature, displayName ->
                repo.setDecision(
                    packageName,
                    feature,
                    Decision.FORCE_TRUE,
                    label = displayName.ifBlank { null }
                )
                notify(
                    resources.getString(
                        R.string.snack_feature_added,
                        displayName.ifBlank { feature }
                    )
                )
                maybeAutoRequestScope()
            },
            onDismissRequest = { showFeatureDialog = false }
        )

        OverlayBottomSheet(
            show = showMoreSheet,
            title = appLabel,
            onDismissRequest = { showMoreSheet = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                BasicComponent(
                    title = stringResource(R.string.action_clear_rules),
                    titleColor = BasicComponentDefaults.titleColor(
                        color = MiuixTheme.colorScheme.error
                    ),
                    enabled = config.hasActiveRules,
                    onClick = {
                        showMoreSheet = false
                        runUndoable(
                            resources.getString(R.string.snack_rules_cleared, appLabel)
                        ) {
                            repo.clearAppRules(packageName)
                        }
                    }
                )
                TextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showMoreSheet = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        OverlayBottomSheet(
            show = showTemplateDialog,
            title = stringResource(R.string.app_rules_choose_template),
            onDismissRequest = { showTemplateDialog = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = replaceExisting,
                            role = Role.Checkbox,
                            onValueChange = { replaceExisting = it }
                        )
                        .padding(vertical = AppSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        state = ToggleableState(replaceExisting),
                        onClick = null
                    )
                    Spacer(Modifier.width(AppSpacing.sm))
                    Text(
                        text = stringResource(R.string.app_rules_replace_current),
                        style = MiuixTheme.textStyles.body2
                    )
                }
                if (templates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.app_rules_no_templates),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        state = rememberLazyListState()
                    ) {
                        items(
                            items = templates,
                            key = { it.id },
                            contentType = { "template" }
                        ) { template ->
                            val name = template.displayName(context)
                            val counts = resources.getString(
                                R.string.configured_app_counts,
                                template.enabledCount,
                                template.disabledCount
                            )
                            BasicComponent(
                                title = name,
                                summary = counts,
                                onClick = {
                                    showTemplateDialog = false
                                    runUndoable(
                                        resources.getString(
                                            if (replaceExisting) {
                                                R.string.snack_template_replaced
                                            } else {
                                                R.string.snack_template_merged
                                            },
                                            name
                                        )
                                    ) {
                                        repo.applyTemplatePatch(
                                            listOf(packageName),
                                            template,
                                            replaceExisting
                                        )
                                    }
                                    maybeAutoRequestScope()
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
                TextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showTemplateDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
