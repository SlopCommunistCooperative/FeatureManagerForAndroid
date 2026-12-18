package io.github.indusy55.featuremanager.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.core.FeatureCatalog
import io.github.indusy55.featuremanager.core.FeatureCategory
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.i18n.localizedDescription
import io.github.indusy55.featuremanager.i18n.localizedLabel
import io.github.indusy55.featuremanager.i18n.localizedTitle
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.FeatureIcon
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun FeatureDetailScreen(
    featureName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repo = remember(context) { FeatureRepository.get(context) }
    val appRepo = remember(context) { AppListRepository.get(context) }
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val deviceFeatures by appRepo.deviceFeatures.collectAsStateWithLifecycle()
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        appRepo.loadDeviceSystemFeatures()
    }

    val catalog = remember(deviceFeatures, state.customFeatures) {
        appRepo.buildCatalogWithDeviceState(
            extraKeys = state.customFeatures.keys,
            customLabels = state.customFeatures
        )
    }
    val item = remember(catalog, featureName) {
        catalog.firstOrNull { it.spec.name == featureName }
    }
    val spec = item?.spec
    val isCustom = spec?.category == FeatureCategory.CUSTOM
    val apiInfo = FeatureCatalog.apiInfo(featureName)
    val title = if (spec != null) spec.localizedLabel() else featureName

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
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (spec == null) {
                EmptyState(
                    icon = FeatureIcon,
                    title = stringResource(R.string.features_not_found_title),
                    message = stringResource(R.string.features_not_found_message),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onBack,
                    modifier = Modifier.padding(AppSpacing.xxl)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = AppLayout.listMaxWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = AppSpacing.md,
                            end = AppSpacing.md,
                            top = AppSpacing.md,
                            bottom = AppSpacing.xxl
                        )
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(AppSpacing.lg)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                            Column {
                                Text(
                                    text = spec.localizedLabel(),
                                    style = MiuixTheme.textStyles.headline2
                                )
                                if (spec.localizedLabel() != spec.name) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = spec.name,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                            HorizontalDivider()
                            Text(
                                text = spec.category.localizedTitle(),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            val deviceAvailable = item?.deviceAvailableByDefault == true
                            val deviceVersion = item?.deviceVersion ?: 0
                            val deviceStatus = when {
                                !deviceAvailable -> stringResource(R.string.features_device_unavailable)
                                deviceVersion > 0 -> stringResource(
                                    R.string.features_device_version,
                                    deviceVersion
                                )
                                else -> stringResource(R.string.features_device_available)
                            }
                            Text(
                                text = deviceStatus,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            if (apiInfo != null && apiInfo.introducedApi > 1) {
                                Text(
                                    text = stringResource(
                                        R.string.features_api_since,
                                        apiInfo.introducedApi
                                    ),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            if (apiInfo != null && apiInfo.deprecatedApi > 0) {
                                Text(
                                    text = stringResource(
                                        R.string.features_api_deprecated,
                                        apiInfo.deprecatedApi
                                    ),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            if (!isCustom) {
                                val description = spec.localizedDescription()
                                if (description.isNotBlank()) {
                                    Text(
                                        text = description,
                                        style = MiuixTheme.textStyles.body2
                                    )
                                }
                            }
                        }
                    }

                    if (isCustom) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = AppSpacing.lg)
                        ) {
                            Button(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.error,
                                    contentColor = MiuixTheme.colorScheme.onError
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.action_delete_custom_feature),
                                    style = MiuixTheme.textStyles.button
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    OverlayDialog(
        show = showDeleteConfirm && spec != null,
        title = stringResource(R.string.features_delete_title),
        onDismissRequest = { showDeleteConfirm = false }
    ) {
        if (spec != null) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                Text(
                    text = stringResource(
                        R.string.features_delete_message,
                        spec.localizedLabel()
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
                            repo.deleteCustomFeature(featureName)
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
