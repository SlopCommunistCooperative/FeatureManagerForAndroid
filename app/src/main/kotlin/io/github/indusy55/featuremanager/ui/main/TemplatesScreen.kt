package io.github.indusy55.featuremanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyColumnItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.data.InstalledAppInfo
import io.github.indusy55.featuremanager.service.FrameworkService
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.PinnedFilterHeader
import io.github.indusy55.featuremanager.ui.components.AppIcon
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.components.SearchField
import io.github.indusy55.featuremanager.ui.components.StringSetSaver
import io.github.indusy55.featuremanager.ui.components.TemplateCard
import io.github.indusy55.featuremanager.ui.components.TextActionButton
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class TemplateFilter { ALL, BUILT_IN, CUSTOM }

@Composable
fun TemplatesScreen(
    onOpenTemplateEditor: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val repo = remember(context) { FeatureRepository.get(context) }
    val appRepo = remember(context) { AppListRepository.get(context) }
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val installedApps by appRepo.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by appRepo.isLoadingApps.collectAsStateWithLifecycle()
    val framework by FrameworkService.status.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    var applyTemplateId by rememberSaveable { mutableStateOf<String?>(null) }
    var applyDialogVisible by rememberSaveable { mutableStateOf(false) }
    val windowHeight = LocalWindowInfo.current.containerDpSize.height
    val applyDialogMinHeight = remember(windowHeight) {
        minOf(windowHeight * 0.84f, 680.dp)
    }

    LaunchedEffect(Unit) {
        FrameworkService.scopeEvents.collect { message ->
            snackbarHostState.showSnackbar(message.resolve(context))
        }
    }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val templates = remember(state.customTemplates) { state.allTemplates }
    val filter = TemplateFilter.entries[filterIndex.coerceIn(TemplateFilter.entries.indices)]
    val visibleTemplates = remember(templates, query, filter, context) {
        val keyword = query.trim()
        templates.filter { template ->
            val matchesFilter = when (filter) {
                TemplateFilter.ALL -> true
                TemplateFilter.BUILT_IN -> template.builtIn
                TemplateFilter.CUSTOM -> !template.builtIn
            }
            val matchesQuery = keyword.isEmpty() ||
                listOf(
                    template.displayName(context),
                    template.displaySubtitle(context),
                    template.displayDescription(context),
                    template.displayBadge(context)
                ).any { it.contains(keyword, ignoreCase = true) } ||
                template.rules.keys.any { it.contains(keyword, ignoreCase = true) }
            matchesFilter && matchesQuery
        }
    }

    val filterTabs = listOf(
        stringResource(R.string.templates_filter_all),
        stringResource(R.string.templates_filter_builtin),
        stringResource(R.string.templates_filter_custom)
    )
    val applyTemplate = applyTemplateId?.let { id -> templates.firstOrNull { it.id == id } }
    val applyAutoRequestScope = state.settings.autoRequestScopeOnSave && framework.isConnected

    Scaffold(
        modifier = modifier,
        topBar = {
            AdaptiveTopAppBar(
                title = stringResource(R.string.templates_title),
                actions = {
                    IconButton(onClick = { onOpenTemplateEditor(null) }) {
                        Icon(
                            imageVector = MiuixIcons.Add,
                            contentDescription = stringResource(R.string.templates_new),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            PinnedFilterHeader(maxWidth = AppLayout.gridMaxWidth) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.templates_search_placeholder)
                )
                TabRow(
                    tabs = filterTabs,
                    selectedTabIndex = filterIndex.coerceIn(TemplateFilter.entries.indices),
                    onTabSelected = { filterIndex = it }
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    state = rememberLazyGridState(),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = AppLayout.gridMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = AppSpacing.md,
                        end = AppSpacing.md,
                        bottom = AppSpacing.xxl
                    ),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    if (visibleTemplates.isEmpty()) {
                        item(
                            key = "empty",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = "empty"
                        ) {
                            EmptyState(
                                icon = MiuixIcons.Folder,
                                title = stringResource(R.string.templates_empty_title),
                                message = stringResource(R.string.templates_empty_message),
                                actionLabel = stringResource(R.string.templates_new),
                                onAction = { onOpenTemplateEditor(null) },
                                modifier = Modifier.padding(vertical = AppSpacing.xxl)
                            )
                        }
                    } else {
                        items(
                            items = visibleTemplates,
                            key = { it.id },
                            contentType = { "template" }
                        ) { template ->
                            TemplateCard(
                                template = template,
                                onClick = { onOpenTemplateEditor(template.id) },
                                onApply = {
                                    applyTemplateId = template.id
                                    applyDialogVisible = true
                                }
                            )
                        }
                    }
                }
            }
        }

        OverlayDialog(
            show = applyDialogVisible && applyTemplate != null,
            modifier = Modifier
                .widthIn(min = 600.dp, max = 600.dp)
                .heightIn(min = applyDialogMinHeight),
            title = applyTemplate?.let {
                resources.getString(R.string.templates_apply_title, it.displayName(context))
            },
            onDismissRequest = { applyDialogVisible = false },
            onDismissFinished = {
                applyDialogVisible = false
                applyTemplateId = null
            }
        ) {
            if (applyTemplate != null) {
                key(applyTemplate.id) {
                    ApplyTemplateContent(
                        apps = installedApps,
                        isLoading = isLoadingApps,
                        onDismiss = { applyDialogVisible = false },
                        onConfirm = { packages, replaceExisting ->
                            repo.applyTemplatePatch(packages, applyTemplate, replaceExisting)
                            if (applyAutoRequestScope) {
                                val needScope = packages.filterNot { framework.isPackageInScope(it) }
                                if (needScope.isNotEmpty()) {
                                    FrameworkService.requestScope(needScope)
                                }
                            }
                            notify(
                                resources.getString(
                                    R.string.templates_applied,
                                    applyTemplate.displayName(context),
                                    packages.size
                                )
                            )
                            applyDialogVisible = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplyTemplateContent(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (packages: List<String>, replaceExisting: Boolean) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet<String>())
    }
    var replaceExisting by rememberSaveable { mutableStateOf(false) }

    val keyword = query.trim()
    val visibleApps = remember(apps, keyword) {
        if (keyword.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.contains(keyword, ignoreCase = true) ||
                    it.packageName.contains(keyword, ignoreCase = true)
            }
        }
    }
    val allVisibleSelected = visibleApps.isNotEmpty() && visibleApps.all { it.packageName in selected }
    val colors = MiuixTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        SearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(R.string.apps_search_placeholder)
        )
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
                text = stringResource(R.string.templates_apply_replace),
                style = MiuixTheme.textStyles.body2
            )
        }
        when {
            isLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.templates_apply_loading),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary
                )
            }

            visibleApps.isEmpty() -> Text(
                text = stringResource(R.string.templates_apply_empty),
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary
            )

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.templates_apply_targets, visibleApps.size),
                        style = MiuixTheme.textStyles.subtitle,
                        modifier = Modifier.weight(1f)
                    )
                    TextActionButton(
                        text = stringResource(
                            if (allVisibleSelected) {
                                R.string.templates_apply_clear_selection
                            } else {
                                R.string.templates_apply_select_visible
                            }
                        ),
                        onClick = {
                            val visiblePkgs = visibleApps.map { it.packageName }.toSet()
                            selected = if (allVisibleSelected) {
                                selected - visiblePkgs
                            } else {
                                selected + visiblePkgs
                            }
                        },
                        insideMargin = PaddingValues(horizontal = AppSpacing.sm, vertical = 8.dp)
                    )
                    TextActionButton(
                        text = stringResource(R.string.templates_apply_clear),
                        onClick = { selected = emptySet() },
                        enabled = selected.isNotEmpty(),
                        insideMargin = PaddingValues(horizontal = AppSpacing.sm, vertical = 8.dp)
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    state = rememberLazyListState(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lazyColumnItems(
                        items = visibleApps,
                        key = { it.packageName },
                        contentType = { "app" }
                    ) { app ->
                        val isSelected = app.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(AppLayout.controlRadius))
                                .background(
                                    if (isSelected) {
                                        colors.tertiaryContainer
                                    } else {
                                        colors.surfaceContainer
                                    }
                                )
                                .clickable {
                                    selected = if (isSelected) {
                                        selected - app.packageName
                                    } else {
                                        selected + app.packageName
                                    }
                                }
                                .padding(vertical = AppSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                state = ToggleableState(isSelected),
                                onClick = null
                            )
                            Spacer(Modifier.width(AppSpacing.sm))
                            AppIcon(packageName = app.packageName, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MiuixTheme.textStyles.body2.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = colors.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            TextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onConfirm(selected.toList(), replaceExisting) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text(
                    text = stringResource(R.string.action_apply_short),
                    style = MiuixTheme.textStyles.button
                )
            }
        }
    }
}
