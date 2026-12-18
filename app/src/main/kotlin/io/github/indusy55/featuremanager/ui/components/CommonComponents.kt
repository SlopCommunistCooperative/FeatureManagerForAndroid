package io.github.indusy55.featuremanager.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.core.ConfigContract
import io.github.indusy55.featuremanager.data.AppFeatureConfig
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.data.FeatureTemplate
import io.github.indusy55.featuremanager.data.LoadedProcessState
import io.github.indusy55.featuremanager.i18n.localizedDescription
import io.github.indusy55.featuremanager.i18n.localizedName
import io.github.indusy55.featuremanager.service.FrameworkStatus
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.icon.basic.SearchCleanup
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AppIcon(packageName: String, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repo = remember(context) { AppListRepository.get(context) }
    val icon by produceState<ImageBitmap?>(
        initialValue = repo.getCachedIcon(packageName),
        packageName,
        repo
    ) {
        value = repo.getCachedIcon(packageName) ?: repo.loadAppIcon(packageName)
    }
    val shape = RoundedCornerShape(size / 4)
    if (icon != null) {
        Image(
            bitmap = icon!!,
            contentDescription = null,
            modifier = modifier.size(size).clip(shape)
        )
    } else {
        Box(
            modifier = modifier.size(size).clip(shape)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = packageName.substringAfterLast('.').take(1).uppercase(Locale.ROOT),
                style = MiuixTheme.textStyles.title4,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
    }
}

enum class BadgeTone { SUCCESS, WARNING, ERROR, INFO, NEUTRAL }

@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    modifier: Modifier = Modifier
) {
    val colors = MiuixTheme.colorScheme
    val (container, content) = when (tone) {
        BadgeTone.SUCCESS -> colors.tertiaryContainer to colors.onTertiaryContainer
        BadgeTone.WARNING -> colors.secondaryVariant to colors.onSecondaryVariant
        BadgeTone.ERROR -> colors.errorContainer to colors.onErrorContainer
        BadgeTone.INFO -> colors.secondaryVariant to colors.onSecondaryVariant
        BadgeTone.NEUTRAL -> colors.surfaceContainerHigh to colors.onSurfaceSecondary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(container)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2,
            color = content,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppScopeStatusChip(
    packageName: String,
    frameworkStatus: FrameworkStatus,
    loadedState: LoadedProcessState?,
    modifier: Modifier = Modifier,
    configRevision: Int? = null,
    expectedFingerprint: String? = null,
    rulesEnabled: Boolean = true
) {
    val matches = when {
        loadedState == null -> false
        !expectedFingerprint.isNullOrBlank() -> loadedState.rulesFingerprint == expectedFingerprint
        configRevision != null -> loadedState.configVersion == configRevision
        else -> true
    }
    val isOutdated = loadedState != null && !matches
    val isFresh = loadedState != null && matches && loadedState.isFresh()
    val (textRes, tone) = when {
        !rulesEnabled -> R.string.scope_status_disabled to BadgeTone.NEUTRAL
        isOutdated -> R.string.scope_status_pending to BadgeTone.WARNING
        isFresh -> R.string.scope_status_loaded to BadgeTone.SUCCESS
        frameworkStatus.isProcessHooked(packageName) ->
            R.string.scope_status_running to BadgeTone.INFO
        frameworkStatus.isPackageInScope(packageName) ->
            R.string.scope_status_in_scope to BadgeTone.INFO
        else -> R.string.scope_status_not_in_scope to BadgeTone.ERROR
    }
    StatusBadge(text = stringResource(textRes), tone = tone, modifier = modifier)
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        Spacer(Modifier.height(AppSpacing.lg))
        Text(text = title, style = MiuixTheme.textStyles.title4)
        Spacer(Modifier.height(AppSpacing.sm))
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(AppSpacing.xl))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text(actionLabel, style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null
) {
    val colors = MiuixTheme.colorScheme
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = MiuixTheme.textStyles.body1.copy(color = colors.onSurface),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(start = 14.dp, end = if (query.isEmpty()) 14.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = MiuixIcons.Basic.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurfaceVariantSummary
                )
                Spacer(Modifier.width(AppSpacing.sm))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MiuixTheme.textStyles.body1,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Basic.SearchCleanup,
                            contentDescription = stringResource(R.string.action_clear_search),
                            modifier = Modifier.size(18.dp),
                            tint = colors.onSurfaceVariantSummary
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = MiuixTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary
            )
            Spacer(Modifier.height(6.dp))
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                insideMargin = DpSize(16.dp, if (singleLine) 11.dp else 12.dp),
                cornerRadius = AppLayout.cardRadius,
                label = "",
                borderColor = if (isError) colors.error else colors.primary,
                textStyle = MiuixTheme.textStyles.body1,
                singleLine = singleLine,
                minLines = minLines,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactionSource
            )
            if (value.isEmpty() && !focused && !placeholder.isNullOrEmpty()) {
                Text(
                    text = placeholder,
                    style = MiuixTheme.textStyles.body1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
fun TextActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    minWidth: Dp = 0.dp,
    minHeight: Dp = 40.dp,
    insideMargin: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
) {
    val colors = MiuixTheme.colorScheme
    TextButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            color = Color.Transparent,
            disabledColor = Color.Transparent,
            textColor = if (danger) colors.error else colors.primary,
            disabledTextColor = colors.disabledOnSecondaryVariant
        ),
        minWidth = minWidth,
        minHeight = minHeight,
        insideMargin = insideMargin
    )
}

@Composable
fun TemplateCard(
    template: FeatureTemplate,
    onClick: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = AppLayout.cardRadius,
        insideMargin = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = AppLayout.cardRadius, topEnd = AppLayout.cardRadius))
                    .clickable(onClick = onClick)
                    .padding(start = AppSpacing.lg, end = AppSpacing.lg, top = 14.dp, bottom = AppSpacing.sm)
            ) {
                Text(text = template.localizedName(), style = MiuixTheme.textStyles.title4)
                val description = template.localizedDescription()
                if (description.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = description,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = AppSpacing.lg, end = AppSpacing.xs, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.configured_app_counts,
                        template.enabledCount,
                        template.disabledCount
                    ),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f)
                )
                TextActionButton(
                    text = stringResource(R.string.action_apply_short),
                    onClick = onApply,
                    insideMargin = PaddingValues(horizontal = AppSpacing.md, vertical = AppSpacing.sm)
                )
            }
        }
    }
}

@Composable
fun ConfiguredAppCard(
    packageName: String,
    label: String,
    config: AppFeatureConfig,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    loaded: Boolean = false,
    compact: Boolean = false
) {
    val colors = MiuixTheme.colorScheme
    val iconSize = if (compact) 44.dp else 48.dp
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = AppLayout.cardRadius,
        onClick = onClick,
        onLongPress = onLongClick,
        showIndication = true,
        insideMargin = PaddingValues(horizontal = AppSpacing.sm, vertical = AppSpacing.md)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(iconSize),
                contentAlignment = Alignment.TopEnd
            ) {
                Box(modifier = Modifier.alpha(if (config.enabled) 1f else 0.35f)) {
                    AppIcon(packageName = packageName, size = iconSize)
                }
                if (loaded) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                            .border(2.dp, colors.surfaceContainer, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(AppSpacing.sm))
            Text(
                text = label,
                style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (config.enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.55f)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.configured_app_counts,
                    config.enabledCount,
                    config.disabledCount
                ),
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1
            )
            Text(
                text = when {
                    !config.enabled -> stringResource(R.string.rules_disabled_label)
                    loaded -> stringResource(R.string.scope_status_loaded)
                    else -> stringResource(R.string.scope_status_pending)
                },
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CustomFeatureDialog(
    show: Boolean,
    existingFeature: (String) -> Boolean,
    onAdd: (featureName: String, displayName: String) -> Unit,
    onDismissRequest: () -> Unit
) {
    var featureInput by rememberSaveable(show) { mutableStateOf("") }
    var displayNameInput by rememberSaveable(show) { mutableStateOf("") }
    val trimmed = featureInput.trim()
    val valid = ConfigContract.isValidPackageName(trimmed)
    val invalid = trimmed.isNotEmpty() && !valid
    val duplicate = valid && existingFeature(trimmed)
    val canAdd = trimmed.isNotEmpty() && valid && !duplicate
    val colors = MiuixTheme.colorScheme

    fun submit() {
        if (!canAdd) return
        onAdd(trimmed, displayNameInput.trim())
        onDismissRequest()
    }

    OverlayDialog(
        show = show,
        title = stringResource(R.string.template_editor_add_custom_title),
        onDismissRequest = onDismissRequest
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
            AppTextField(
                value = featureInput,
                onValueChange = { featureInput = it },
                label = stringResource(R.string.custom_feature_id_label),
                placeholder = stringResource(R.string.feature_name_hint),
                isError = invalid || duplicate,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            if (invalid) {
                Text(
                    text = stringResource(R.string.template_editor_feature_invalid),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.error
                )
            } else if (duplicate) {
                Text(
                    text = stringResource(R.string.template_editor_feature_exists),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.error
                )
            }
            AppTextField(
                value = displayNameInput,
                onValueChange = { if (it.length <= 60) displayNameInput = it },
                label = stringResource(R.string.custom_feature_display_name_label),
                placeholder = stringResource(R.string.custom_feature_display_name_hint),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                TextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { submit() },
                    enabled = canAdd,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text(
                        text = stringResource(R.string.action_add),
                        style = MiuixTheme.textStyles.button
                    )
                }
            }
        }
    }
}

private val loadedTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault())

fun formatLoadedTime(timestamp: Long): String? {
    if (timestamp <= 0L) return null
    return loadedTimeFormatter.format(Instant.ofEpochMilli(timestamp))
}

@Composable
fun RuleCountSummary(config: AppFeatureConfig, modifier: Modifier = Modifier) {
    Text(
        text = if (!config.hasActiveRules) {
            stringResource(R.string.rules_empty)
        } else {
            stringResource(
                R.string.configured_app_counts,
                config.enabledCount,
                config.disabledCount
            )
        },
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = modifier
    )
}
