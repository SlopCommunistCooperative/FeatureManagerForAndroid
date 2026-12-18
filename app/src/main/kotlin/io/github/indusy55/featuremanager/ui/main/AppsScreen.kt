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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.service.FrameworkService
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.PinnedFilterHeader
import io.github.indusy55.featuremanager.ui.components.AppIcon
import io.github.indusy55.featuremanager.ui.components.AppScopeStatusChip
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.components.SearchField
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class AppFilter { ALL, THIRD_PARTY, SYSTEM, CONFIGURED }

@Composable
fun AppsScreen(
    onOpenAppRules: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appRepo = remember(context) { AppListRepository.get(context) }
    val repo = remember(context) { FeatureRepository.get(context) }
    val installedApps by appRepo.installedApps.collectAsStateWithLifecycle()
    val isLoading by appRepo.isLoadingApps.collectAsStateWithLifecycle()
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val framework by FrameworkService.status.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        FrameworkService.scopeEvents.collect { message ->
            snackbarHostState.showSnackbar(message.resolve(context))
        }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var filterIndex by rememberSaveable {
        mutableIntStateOf(if (state.settings.showSystemAppsByDefault) 0 else 1)
    }

    val configuredPackages = remember(state.appConfigs) {
        state.appConfigs.asSequence()
            .filter { it.value.hasActiveRules }
            .map { it.key }
            .toSet()
    }
    val filter = AppFilter.entries[filterIndex.coerceIn(AppFilter.entries.indices)]
    val visibleApps = remember(installedApps, configuredPackages, query, filter) {
        val keyword = query.trim()
        installedApps.asSequence()
            .filter { app ->
                val matchesQuery = keyword.isEmpty() ||
                    app.label.contains(keyword, ignoreCase = true) ||
                    app.packageName.contains(keyword, ignoreCase = true)
                val matchesFilter = when (filter) {
                    AppFilter.ALL -> true
                    AppFilter.SYSTEM -> app.isSystemApp
                    AppFilter.THIRD_PARTY -> !app.isSystemApp
                    AppFilter.CONFIGURED -> app.packageName in configuredPackages
                }
                matchesQuery && matchesFilter
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            .toList()
    }

    val disconnectedMessage = stringResource(R.string.snack_scope_framework_disconnected)

    fun requestScope(packageName: String) {
        if (!framework.isConnected) {
            scope.launch { snackbarHostState.showSnackbar(disconnectedMessage) }
            return
        }
        FrameworkService.requestScope(listOf(packageName))
    }

    val filterTabs = listOf(
        stringResource(R.string.apps_filter_all),
        stringResource(R.string.apps_filter_user),
        stringResource(R.string.apps_filter_system),
        stringResource(R.string.apps_filter_configured)
    )
    val emptyMessage = if (query.isBlank()) {
        stringResource(R.string.apps_empty_default)
    } else {
        stringResource(R.string.apps_empty_query, query)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            AdaptiveTopAppBar(
                title = stringResource(R.string.apps_title),
                actions = {
                    IconButton(onClick = {
                        FrameworkService.refreshStatus()
                        scope.launch { appRepo.ensureLoaded(forceRefresh = true) }
                    }) {
                        Icon(
                            imageVector = MiuixIcons.Refresh,
                            contentDescription = stringResource(R.string.apps_refresh),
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
            PinnedFilterHeader(maxWidth = AppLayout.listMaxWidth) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.apps_search_placeholder)
                )
                TabRow(
                    tabs = filterTabs,
                    selectedTabIndex = filterIndex.coerceIn(AppFilter.entries.indices),
                    onTabSelected = { filterIndex = it }
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = rememberLazyListState(),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = AppLayout.listMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = AppSpacing.md,
                        end = AppSpacing.md,
                        bottom = AppSpacing.xl
                    ),
                    verticalArrangement = Arrangement.Top
                ) {
                if (isLoading) {
                    item(key = "loading", contentType = "loading") {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().padding(bottom = AppSpacing.sm)
                        )
                    }
                }

                if (visibleApps.isEmpty() && !isLoading) {
                    item(key = "empty", contentType = "empty") {
                        EmptyState(
                            icon = MiuixIcons.GridView,
                            title = stringResource(R.string.apps_empty_title),
                            message = emptyMessage,
                            modifier = Modifier.padding(vertical = AppSpacing.xxl)
                        )
                    }
                } else {
                    itemsIndexed(
                        items = visibleApps,
                        key = { _, app -> app.packageName },
                        contentType = { _, _ -> "app" }
                    ) { index, app ->
                        val inScope = framework.isPackageInScope(app.packageName)
                        val hooked = framework.isProcessHooked(app.packageName)
                        val config = state.appConfigs[app.packageName]
                        val loaded = state.loadedStates[app.packageName]
                        val isFirst = index == 0
                        val isLast = index == visibleApps.lastIndex
                        val rowShape = RoundedCornerShape(
                            topStart = if (isFirst) AppLayout.cardRadius else 0.dp,
                            topEnd = if (isFirst) AppLayout.cardRadius else 0.dp,
                            bottomStart = if (isLast) AppLayout.cardRadius else 0.dp,
                            bottomEnd = if (isLast) AppLayout.cardRadius else 0.dp
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAppRules(app.packageName) }
                                    .padding(horizontal = AppSpacing.lg, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(packageName = app.packageName, size = 40.dp)
                                Spacer(Modifier.width(AppSpacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label.takeIf { it.isNotBlank() } ?: app.packageName,
                                        style = MiuixTheme.textStyles.body1.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(AppSpacing.sm))
                                when {
                                    config != null && config.hasActiveRules -> {
                                        AppScopeStatusChip(
                                            packageName = app.packageName,
                                            frameworkStatus = framework,
                                            loadedState = loaded,
                                            configRevision = state.revision,
                                            expectedFingerprint = config.fingerprint,
                                            rulesEnabled = config.enabled
                                        )
                                    }

                                    hooked -> Text(
                                        text = stringResource(R.string.scope_running_short),
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )

                                    inScope -> Text(
                                        text = stringResource(R.string.scope_status_in_scope),
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )

                                    framework.isConnected -> {
                                        IconButton(
                                            onClick = { requestScope(app.packageName) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = MiuixIcons.Add,
                                                contentDescription = stringResource(
                                                    R.string.action_request_scope
                                                ),
                                                modifier = Modifier.size(20.dp),
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                            )
                                        }
                                    }
                                }
                            }
                            if (!isLast) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp),
                                    color = MiuixTheme.colorScheme.dividerLine
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}
