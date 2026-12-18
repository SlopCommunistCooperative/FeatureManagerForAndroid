package io.github.indusy55.featuremanager.ui.main

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.data.isFreshlyLoaded
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.HomeIcon
import io.github.indusy55.featuremanager.ui.LocalListPane
import io.github.indusy55.featuremanager.ui.PinnedFilterHeader
import io.github.indusy55.featuremanager.ui.components.ConfiguredAppCard
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.components.SearchField
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class HomeFilter { ALL, EFFECTIVE }

@Composable
fun HomeScreen(
    onOpenAppRules: (String) -> Unit,
    onOpenApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val repo = remember(context) { FeatureRepository.get(context) }
    val appRepo = remember(context) { AppListRepository.get(context) }
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val installedApps by appRepo.installedApps.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    var actionPackage by rememberSaveable { mutableStateOf<String?>(null) }

    val labels = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }
    val appInfoFailedMessage = stringResource(R.string.snack_app_info_failed)

    fun openAppDetails(pkg: String) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$pkg")
            )
            context.startActivity(intent)
        }.onFailure {
            scope.launch { snackbarHostState.showSnackbar(appInfoFailedMessage) }
        }
    }

    val filter = HomeFilter.entries[filterIndex.coerceIn(HomeFilter.entries.indices)]
    val configuredApps = remember(
        state.appConfigs,
        state.loadedStates,
        state.revision,
        labels,
        query,
        filter
    ) {
        val keyword = query.trim()
        val now = System.currentTimeMillis()
        state.appConfigs.values.asSequence()
            .filter { it.hasActiveRules }
            .filter {
                filter == HomeFilter.ALL ||
                    it.isFreshlyLoaded(state.loadedStates[it.packageName], state.revision, now)
            }
            .filter { config ->
                keyword.isEmpty() ||
                    config.packageName.contains(keyword, ignoreCase = true) ||
                    (labels[config.packageName] ?: config.packageName)
                        .contains(keyword, ignoreCase = true)
            }
            .sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) {
                    labels[it.packageName] ?: it.packageName
                }
            )
            .toList()
    }

    val hasAnyConfig = remember(state.appConfigs) {
        state.appConfigs.values.any { it.hasActiveRules }
    }
    val inListPane = LocalListPane.current
    val maxGridColumns = state.settings.homeGridColumns.coerceIn(1, 4)
        .let { if (inListPane) it.coerceAtMost(2) else it }
    val filterTabs = listOf(
        stringResource(R.string.home_filter_all),
        stringResource(R.string.home_filter_effective)
    )
    val emptyMessage = when {
        hasAnyConfig && query.isBlank() -> stringResource(R.string.home_empty_filtered)
        query.isBlank() -> stringResource(R.string.home_empty_default)
        else -> stringResource(R.string.home_empty_query, query)
    }
    val appName = stringResource(R.string.app_name)

    Scaffold(
        modifier = modifier,
        topBar = {
            AdaptiveTopAppBar(
                title = appName,
                actions = {
                    IconButton(onClick = onOpenApps) {
                        Icon(
                            imageVector = MiuixIcons.Add,
                            contentDescription = stringResource(R.string.home_add_app_rule),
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
                    placeholder = stringResource(R.string.home_search_configured)
                )
                TabRow(
                    tabs = filterTabs,
                    selectedTabIndex = filterIndex.coerceIn(HomeFilter.entries.indices),
                    onTabSelected = { filterIndex = it }
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = AppLayout.gridMaxWidth)
                        .fillMaxWidth()
                ) {
                    val gap = AppSpacing.md.value
                    val minCardWidth = 140f
                    val gridColumns = remember(maxWidth, maxGridColumns) {
                        val usable = (maxWidth.value - AppSpacing.md.value * 2).coerceAtLeast(minCardWidth)
                        val fit = ((usable + gap) / (minCardWidth + gap)).toInt().coerceAtLeast(1)
                        fit.coerceAtMost(maxGridColumns)
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        state = rememberLazyGridState(),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = AppSpacing.md,
                            end = AppSpacing.md,
                            bottom = AppSpacing.xl
                        ),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        if (configuredApps.isEmpty()) {
                            item(
                                key = "empty",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = "empty"
                            ) {
                                val showCta = !hasAnyConfig && query.isBlank()
                                EmptyState(
                                    icon = HomeIcon,
                                    title = stringResource(R.string.home_empty_title),
                                    message = emptyMessage,
                                    actionLabel = if (showCta) {
                                        stringResource(R.string.home_add_app_rule)
                                    } else {
                                        null
                                    },
                                    onAction = if (showCta) onOpenApps else null,
                                    modifier = Modifier.padding(vertical = AppSpacing.xxxl)
                                )
                            }
                        } else {
                            items(
                                items = configuredApps,
                                key = { it.packageName },
                                contentType = { "app" }
                            ) { config ->
                                val loaded = state.loadedStates[config.packageName]
                                ConfiguredAppCard(
                                    packageName = config.packageName,
                                    label = labels[config.packageName] ?: config.packageName,
                                    config = config,
                                    onClick = { onOpenAppRules(config.packageName) },
                                    onLongClick = { actionPackage = config.packageName },
                                    loaded = config.isFreshlyLoaded(loaded, state.revision),
                                    compact = state.settings.compactCards
                                )
                            }
                        }
                    }
                }
            }
        }

        val actionConfig = actionPackage?.let { state.appConfigs[it] }
        val actionLabel = actionConfig?.let { labels[it.packageName] ?: it.packageName }
        OverlayBottomSheet(
            show = actionConfig != null,
            title = actionLabel,
            onDismissRequest = { actionPackage = null }
        ) {
            if (actionConfig != null) {
                val displayName = actionLabel ?: actionConfig.packageName
                Column(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BasicComponent(
                        title = stringResource(R.string.action_app_info),
                        summary = actionConfig.packageName,
                        onClick = {
                            actionPackage = null
                            openAppDetails(actionConfig.packageName)
                        }
                    )
                    BasicComponent(
                        title = stringResource(
                            if (actionConfig.enabled) {
                                R.string.action_disable_rules
                            } else {
                                R.string.action_enable_rules
                            }
                        ),
                        onClick = {
                            actionPackage = null
                            repo.setAppEnabled(actionConfig.packageName, !actionConfig.enabled)
                        }
                    )
                    BasicComponent(
                        title = stringResource(R.string.action_remove_rules),
                        titleColor = BasicComponentDefaults.titleColor(
                            color = MiuixTheme.colorScheme.error
                        ),
                        onClick = {
                            val previousRules = actionConfig.rules
                            val previousTemplates = actionConfig.appliedTemplates
                            val previousLabels = actionConfig.featureLabels
                            actionPackage = null
                            repo.clearAppRules(actionConfig.packageName)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = resources.getString(
                                        R.string.snack_rules_cleared,
                                        displayName
                                    ),
                                    actionLabel = resources.getString(R.string.action_undo),
                                    duration = SnackbarDuration.Long
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    repo.setAppRules(
                                        actionConfig.packageName,
                                        previousRules,
                                        previousTemplates,
                                        previousLabels
                                    )
                                }
                            }
                        }
                    )
                    TextButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { actionPackage = null },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
