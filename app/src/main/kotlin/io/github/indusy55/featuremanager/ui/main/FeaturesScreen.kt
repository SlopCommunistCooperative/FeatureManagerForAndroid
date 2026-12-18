package io.github.indusy55.featuremanager.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.core.FeatureCatalog
import io.github.indusy55.featuremanager.core.FeatureCategory
import io.github.indusy55.featuremanager.core.FeatureSpec
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.i18n.localizedLabel
import io.github.indusy55.featuremanager.i18n.resolveDescription
import io.github.indusy55.featuremanager.i18n.resolveLabel
import io.github.indusy55.featuremanager.i18n.resolveTitle
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.FeatureIcon
import io.github.indusy55.featuremanager.ui.PinnedFilterHeader
import io.github.indusy55.featuremanager.ui.components.CustomFeatureDialog
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.components.FeatureCategoryHeader
import io.github.indusy55.featuremanager.ui.components.SearchField
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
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
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class FeatureFilter {
    ALL,
    BUILT_IN,
    CUSTOM
}

@Composable
fun FeaturesScreen(
    onOpenFeature: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val repo = remember(context) { FeatureRepository.get(context) }
    val appRepo = remember(context) { AppListRepository.get(context) }
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val deviceFeatures by appRepo.deviceFeatures.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        appRepo.loadDeviceSystemFeatures()
    }

    val catalog = remember(deviceFeatures, state.customFeatures) {
        appRepo.buildCatalogWithDeviceState(
            extraKeys = state.customFeatures.keys,
            customLabels = state.customFeatures
        )
    }
    val filter = FeatureFilter.entries[filterIndex.coerceIn(FeatureFilter.entries.indices)]
    val keyword = query.trim()
    val grouped = remember(catalog, keyword, filter, context) {
        catalog.asSequence()
            .filter { item ->
                val category = item.spec.category
                when (filter) {
                    FeatureFilter.ALL -> true
                    FeatureFilter.BUILT_IN -> category != FeatureCategory.CUSTOM
                    FeatureFilter.CUSTOM -> category == FeatureCategory.CUSTOM
                }
            }
            .filter { item ->
                keyword.isEmpty() ||
                    item.spec.name.contains(keyword, ignoreCase = true) ||
                    item.spec.resolveLabel(context).contains(keyword, ignoreCase = true) ||
                    item.spec.resolveDescription(context).contains(keyword, ignoreCase = true) ||
                    item.spec.category.resolveTitle(context).contains(keyword, ignoreCase = true)
            }
            .toList()
            .groupBy { it.spec.category }
    }

    val filterTabs = listOf(
        stringResource(R.string.features_filter_all),
        stringResource(R.string.features_filter_builtin),
        stringResource(R.string.features_filter_custom)
    )
    val pendingDeleteSpec = pendingDelete?.let { name ->
        catalog.firstOrNull { it.spec.name == name }?.spec
    }
    val pendingDeleteLabel = pendingDeleteSpec?.localizedLabel() ?: pendingDelete.orEmpty()

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            AdaptiveTopAppBar(
                title = stringResource(R.string.features_title),
                actions = {
                    IconButton(onClick = {
                        scope.launch { appRepo.loadDeviceSystemFeatures() }
                    }) {
                        Icon(
                            imageVector = MiuixIcons.Refresh,
                            contentDescription = stringResource(R.string.features_refresh),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = MiuixIcons.Add,
                            contentDescription = stringResource(R.string.custom_feature_add_title),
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
                    placeholder = stringResource(R.string.features_search_placeholder)
                )
                TabRow(
                    tabs = filterTabs,
                    selectedTabIndex = filterIndex.coerceIn(FeatureFilter.entries.indices),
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
                        .fillMaxHeight()
                        .widthIn(max = AppLayout.listMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = AppSpacing.md,
                        end = AppSpacing.md,
                        bottom = AppSpacing.xxl
                    )
                ) {
                    if (grouped.isEmpty()) {
                        val customEmpty = filter == FeatureFilter.CUSTOM && keyword.isEmpty()
                        item(key = "empty", contentType = "empty") {
                            EmptyState(
                                icon = if (customEmpty) FeatureIcon else MiuixIcons.Search,
                                title = stringResource(
                                    if (customEmpty) {
                                        R.string.features_custom_empty_title
                                    } else {
                                        R.string.features_empty_title
                                    }
                                ),
                                message = stringResource(
                                    if (customEmpty) {
                                        R.string.features_custom_empty_message
                                    } else {
                                        R.string.features_empty_message
                                    }
                                ),
                                actionLabel = if (customEmpty) {
                                    stringResource(R.string.custom_feature_add_title)
                                } else {
                                    null
                                },
                                onAction = if (customEmpty) {
                                    { showAddDialog = true }
                                } else {
                                    null
                                },
                                modifier = Modifier.padding(vertical = AppSpacing.xxl)
                            )
                        }
                    } else {
                        FeatureCategory.entries.forEach { category ->
                            val categoryItems = grouped[category].orEmpty()
                            if (categoryItems.isEmpty()) return@forEach
                            item(
                                key = "feature_header_${category.name}",
                                contentType = "header"
                            ) {
                                FeatureCategoryHeader(category = category)
                            }
                            itemsIndexed(
                                items = categoryItems,
                                key = { _, item -> "feature_${item.spec.name}" },
                                contentType = { _, _ -> category.name }
                            ) { index, item ->
                                val isCustom = category == FeatureCategory.CUSTOM
                                FeatureCatalogRow(
                                    spec = item.spec,
                                    isCustom = isCustom,
                                    first = index == 0,
                                    last = index == categoryItems.lastIndex,
                                    onClick = { onOpenFeature(item.spec.name) },
                                    onDelete = if (isCustom) {
                                        { pendingDelete = item.spec.name }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        val existingNames = remember(catalog) {
            catalog.mapTo(HashSet()) { it.spec.name }
        }
        CustomFeatureDialog(
            show = showAddDialog,
            existingFeature = { feature -> feature in existingNames },
            onAdd = { feature, displayName ->
                repo.saveCustomFeature(feature, displayName)
                query = ""
                filterIndex = FeatureFilter.CUSTOM.ordinal
                showAddDialog = false
                notify(
                    resources.getString(
                        R.string.features_snack_added,
                        displayName.ifBlank { FeatureCatalog.simplifyFeatureName(feature) }
                    )
                )
            },
            onDismissRequest = { showAddDialog = false }
        )

        OverlayDialog(
            show = pendingDelete != null,
            title = stringResource(R.string.features_delete_title),
            onDismissRequest = { pendingDelete = null }
        ) {
            val deleteName = pendingDelete
            if (deleteName != null) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                    Text(
                        text = stringResource(
                            R.string.features_delete_message,
                            pendingDeleteLabel
                        ),
                        style = MiuixTheme.textStyles.body2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        TextButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { pendingDelete = null },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                pendingDelete = null
                                repo.deleteCustomFeature(deleteName)
                                notify(
                                    resources.getString(
                                        R.string.features_snack_deleted,
                                        pendingDeleteLabel
                                    )
                                )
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

@Composable
private fun FeatureCatalogRow(
    spec: FeatureSpec,
    isCustom: Boolean,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(
        topStart = if (first) AppLayout.cardRadius else 0.dp,
        topEnd = if (first) AppLayout.cardRadius else 0.dp,
        bottomStart = if (last) AppLayout.cardRadius else 0.dp,
        bottomEnd = if (last) AppLayout.cardRadius else 0.dp
    )
    val label = spec.localizedLabel()
    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onClick)
                    .padding(
                        start = AppSpacing.lg,
                        end = if (onDelete != null) AppSpacing.xs else AppSpacing.lg,
                        top = 10.dp,
                        bottom = 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MiuixTheme.textStyles.body1.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (label != spec.name) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = spec.name,
                            style = MiuixTheme.textStyles.footnote2,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Delete,
                            contentDescription = stringResource(
                                R.string.action_delete_custom_feature
                            ),
                            modifier = Modifier.size(18.dp),
                            tint = colors.error
                        )
                    }
                }
            }
            if (!last) {
                HorizontalDivider(modifier = Modifier.padding(start = AppSpacing.lg))
            }
        }
    }
}
