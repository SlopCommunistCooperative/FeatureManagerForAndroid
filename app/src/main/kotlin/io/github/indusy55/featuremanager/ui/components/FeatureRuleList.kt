package io.github.indusy55.featuremanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.core.FeatureCategory
import io.github.indusy55.featuremanager.data.Decision
import io.github.indusy55.featuremanager.data.DeviceFeatureItem
import io.github.indusy55.featuremanager.i18n.localizedDescription
import io.github.indusy55.featuremanager.i18n.localizedLabel
import io.github.indusy55.featuremanager.ui.theme.AppLayout
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun RuleDecisionSelector(
    current: Decision,
    onSelect: (Decision) -> Unit,
    modifier: Modifier = Modifier,
    options: List<Decision> = Decision.entries
) {
    val colors = MiuixTheme.colorScheme
    val outerShape = RoundedCornerShape(AppLayout.controlRadius)
    val itemShape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .clip(outerShape)
            .background(colors.secondaryVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { decision ->
            val selected = current == decision
            val background = when {
                !selected -> Color.Transparent
                decision == Decision.FORCE_TRUE -> colors.tertiaryContainer
                decision == Decision.FORCE_FALSE -> colors.errorContainer
                else -> colors.surfaceContainer
            }
            val foreground = when {
                !selected -> colors.onSecondaryVariant
                decision == Decision.FORCE_TRUE -> colors.onTertiaryContainer
                decision == Decision.FORCE_FALSE -> colors.onErrorContainer
                else -> colors.onSurface
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(itemShape)
                    .background(background)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onSelect(decision) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(decision.labelRes()),
                    style = MiuixTheme.textStyles.footnote1,
                    color = foreground,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

private fun Decision.labelRes(): Int = when (this) {
    Decision.DEFAULT -> R.string.decision_default
    Decision.FORCE_TRUE -> R.string.decision_enable
    Decision.FORCE_FALSE -> R.string.decision_disable
}

@Composable
fun FeatureRuleRow(
    item: DeviceFeatureItem,
    decision: Decision,
    onDecisionChange: (Decision) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    first: Boolean = true,
    last: Boolean = true,
    onRemoveCustom: (() -> Unit)? = null
) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(
        topStart = if (first) AppLayout.cardRadius else 0.dp,
        topEnd = if (first) AppLayout.cardRadius else 0.dp,
        bottomStart = if (last) AppLayout.cardRadius else 0.dp,
        bottomEnd = if (last) AppLayout.cardRadius else 0.dp
    )
    val description = item.spec.localizedDescription()
    val label = item.spec.localizedLabel()
    val isCustom = item.spec.category == FeatureCategory.CUSTOM
    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.lg, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MiuixTheme.textStyles.headline2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (label != item.spec.name) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.spec.name,
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(AppSpacing.sm))
                    if (isCustom) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RuleDecisionSelector(
                                current = decision,
                                onSelect = onDecisionChange,
                                modifier = Modifier.width(98.dp),
                                options = listOf(Decision.FORCE_TRUE, Decision.FORCE_FALSE)
                            )
                            if (onRemoveCustom != null) {
                                IconButton(
                                    onClick = onRemoveCustom,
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
                    } else {
                        RuleDecisionSelector(
                            current = decision,
                            onSelect = onDecisionChange,
                            modifier = Modifier.width(146.dp)
                        )
                    }
                }
                if (!compact && description.isNotBlank()) {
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
            if (!last) {
                HorizontalDivider(modifier = Modifier.padding(start = AppSpacing.lg))
            }
        }
    }
}

@Composable
fun FeatureCategoryHeader(category: FeatureCategory) {
    Text(
        text = stringResource(category.titleRes),
        style = MiuixTheme.textStyles.subtitle,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = AppSpacing.lg, top = AppSpacing.lg, bottom = AppSpacing.sm)
    )
}

fun LazyListScope.featureRuleItems(
    grouped: Map<FeatureCategory, List<DeviceFeatureItem>>,
    rules: Map<String, Decision>,
    onDecisionChange: (String, Decision) -> Unit,
    onRemoveCustom: (String) -> Unit,
    compact: Boolean
) {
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
            FeatureRuleRow(
                item = item,
                decision = rules[item.spec.name] ?: Decision.DEFAULT,
                onDecisionChange = { onDecisionChange(item.spec.name, it) },
                compact = compact,
                first = index == 0,
                last = index == categoryItems.lastIndex,
                onRemoveCustom = if (item.spec.category == FeatureCategory.CUSTOM) {
                    { onRemoveCustom(item.spec.name) }
                } else {
                    null
                }
            )
        }
    }
}
