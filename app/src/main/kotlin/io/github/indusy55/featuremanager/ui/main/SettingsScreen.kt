package io.github.indusy55.featuremanager.ui.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.data.FeatureRepository
import io.github.indusy55.featuremanager.data.ThemeMode
import io.github.indusy55.featuremanager.service.FrameworkService
import io.github.indusy55.featuremanager.ui.AdaptiveTopAppBar
import io.github.indusy55.featuremanager.ui.components.BadgeTone
import io.github.indusy55.featuremanager.ui.components.StatusBadge
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val repo = remember(context) { FeatureRepository.get(context) }
    val state by repo.stateFlow.collectAsStateWithLifecycle()
    val framework by FrameworkService.status.collectAsStateWithLifecycle()
    val settings = state.settings
    val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val layoutDirection = LocalLayoutDirection.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()
            if (raw.isNullOrBlank()) {
                notify(resources.getString(R.string.templates_import_unreadable))
                return@launch
            }
            repo.importFromJsonString(raw)
                .onSuccess { count ->
                    notify(resources.getString(R.string.templates_import_success, count))
                }
                .onFailure { error ->
                    notify(
                        resources.getString(
                            R.string.templates_import_failed,
                            error.message ?: resources.getString(R.string.templates_import_invalid)
                        )
                    )
                }
        }
    }

    fun exportConfig() {
        val json = repo.exportToJsonString()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard == null) {
            notify(resources.getString(R.string.templates_export_clipboard_unavailable))
            return
        }
        clipboard.setPrimaryClip(
            ClipData.newPlainText(resources.getString(R.string.app_name), json)
        )
        notify(resources.getString(R.string.templates_exported, json.length))
    }

    val themeItems = ThemeMode.entries.map { stringResource(it.labelRes) }
    val columnItems = (1..4).map { stringResource(R.string.settings_grid_columns_value, it) }
    val frameworkLabel = listOf(framework.frameworkName, framework.frameworkVersion)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { stringResource(R.string.settings_framework_unknown) }

    Scaffold(
        modifier = modifier,
        topBar = {
            AdaptiveTopAppBar(
                title = stringResource(R.string.settings_title),
                actions = {
                    IconButton(onClick = { FrameworkService.refreshStatus() }) {
                        Icon(
                            imageVector = MiuixIcons.Refresh,
                            contentDescription = stringResource(R.string.settings_refresh_status),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) }
    ) { padding ->
        val contentPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection) + AppSpacing.md,
            end = padding.calculateEndPadding(layoutDirection) + AppSpacing.md,
            top = padding.calculateTopPadding() + AppSpacing.sm,
            bottom = padding.calculateBottomPadding() + AppSpacing.xxl
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = AppLayout.listMaxWidth)
                    .fillMaxWidth(),
                state = rememberLazyListState(),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.Top
            ) {
                item(key = "appearance_title", contentType = "title") {
                    SettingsSectionTitle(
                        text = stringResource(R.string.settings_section_appearance),
                        first = true
                    )
                }
                item(key = "appearance", contentType = "card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        OverlayDropdownPreference(
                            items = themeItems,
                            selectedIndex = settings.themeMode.ordinal,
                            title = stringResource(R.string.settings_theme),
                            onSelectedIndexChange = { index ->
                                repo.updateSettings {
                                    it.copy(themeMode = ThemeMode.entries[index])
                                }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        SwitchPreference(
                            checked = settings.dynamicColor,
                            onCheckedChange = { enabled ->
                                repo.updateSettings { it.copy(dynamicColor = enabled) }
                            },
                            title = stringResource(R.string.settings_dynamic_color),
                            summary = if (dynamicColorAvailable) {
                                stringResource(R.string.settings_dynamic_color_summary)
                            } else {
                                stringResource(R.string.settings_dynamic_color_unavailable)
                            },
                            enabled = dynamicColorAvailable
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        SwitchPreference(
                            checked = settings.pureBlackDark,
                            onCheckedChange = { enabled ->
                                repo.updateSettings { it.copy(pureBlackDark = enabled) }
                            },
                            title = stringResource(R.string.settings_pure_black),
                            summary = stringResource(R.string.settings_pure_black_summary)
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        OverlayDropdownPreference(
                            items = columnItems,
                            selectedIndex = settings.homeGridColumns.coerceIn(1, 4) - 1,
                            title = stringResource(R.string.settings_grid_columns),
                            onSelectedIndexChange = { index ->
                                repo.updateSettings { it.copy(homeGridColumns = index + 1) }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        SwitchPreference(
                            checked = settings.compactCards,
                            onCheckedChange = { enabled ->
                                repo.updateSettings { it.copy(compactCards = enabled) }
                            },
                            title = stringResource(R.string.settings_compact_cards),
                            summary = stringResource(R.string.settings_compact_cards_summary)
                        )
                    }
                }

                item(key = "apps_title", contentType = "title") {
                    SettingsSectionTitle(text = stringResource(R.string.settings_section_apps))
                }
                item(key = "apps", contentType = "card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        SwitchPreference(
                            checked = settings.showSystemAppsByDefault,
                            onCheckedChange = { enabled ->
                                repo.updateSettings { it.copy(showSystemAppsByDefault = enabled) }
                            },
                            title = stringResource(R.string.settings_show_system_apps),
                            summary = stringResource(R.string.settings_show_system_apps_summary)
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        SwitchPreference(
                            checked = settings.autoRequestScopeOnSave,
                            onCheckedChange = { enabled ->
                                repo.updateSettings { it.copy(autoRequestScopeOnSave = enabled) }
                            },
                            title = stringResource(R.string.settings_auto_scope),
                            summary = stringResource(R.string.settings_auto_scope_summary)
                        )
                    }
                }

                item(key = "backup_title", contentType = "title") {
                    SettingsSectionTitle(text = stringResource(R.string.settings_section_backup))
                }
                item(key = "backup", contentType = "card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.settings_import_config),
                            summary = stringResource(R.string.settings_import_config_summary),
                            onClick = { importLauncher.launch("*/*") }
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        ArrowPreference(
                            title = stringResource(R.string.settings_export_config),
                            summary = stringResource(R.string.settings_export_config_summary),
                            onClick = { exportConfig() }
                        )
                    }
                }

                item(key = "module_title", contentType = "title") {
                    SettingsSectionTitle(text = stringResource(R.string.settings_section_module))
                }
                item(key = "module", contentType = "card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(AppSpacing.lg)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(
                                    text = stringResource(
                                        if (framework.isConnected) {
                                            R.string.settings_framework_connected
                                        } else {
                                            R.string.settings_framework_disconnected
                                        }
                                    ),
                                    tone = if (framework.isConnected) {
                                        BadgeTone.SUCCESS
                                    } else {
                                        BadgeTone.ERROR
                                    }
                                )
                                if (framework.isConnected) {
                                    Spacer(Modifier.width(AppSpacing.sm))
                                    Text(
                                        text = frameworkLabel,
                                        style = MiuixTheme.textStyles.body2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!framework.isConnected) {
                                Text(
                                    text = stringResource(
                                        R.string.settings_framework_disconnected_hint
                                    ),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }
                }

                item(key = "about_title", contentType = "title") {
                    SettingsSectionTitle(text = stringResource(R.string.settings_section_about))
                }
                item(key = "about", contentType = "card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        BasicComponent(
                            title = stringResource(R.string.app_name),
                            summary = stringResource(
                                R.string.settings_about_version,
                                versionName.ifBlank { "?" }
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(text: String, first: Boolean = false) {
    SmallTitle(
        text = text,
        insideMargin = PaddingValues(
            start = AppSpacing.lg,
            end = AppSpacing.lg,
            top = if (first) AppSpacing.xs else AppSpacing.xl,
            bottom = 6.dp
        )
    )
}
