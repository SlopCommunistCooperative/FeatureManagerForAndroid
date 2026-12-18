package io.github.indusy55.featuremanager.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.indusy55.featuremanager.core.FeatureCategory
import io.github.indusy55.featuremanager.core.FeatureSpec
import io.github.indusy55.featuremanager.data.FeatureTemplate

fun FeatureSpec.resolveLabel(context: Context): String =
    if (labelRes != 0) context.getString(labelRes) else labelText.ifBlank { name }

fun FeatureSpec.resolveDescription(context: Context): String =
    if (descriptionRes != 0) context.getString(descriptionRes) else descriptionText

fun FeatureCategory.resolveTitle(context: Context): String = context.getString(titleRes)

@Composable
fun FeatureSpec.localizedLabel(): String =
    if (labelRes != 0) stringResource(labelRes) else labelText.ifBlank { name }

@Composable
fun FeatureSpec.localizedDescription(): String =
    if (descriptionRes != 0) stringResource(descriptionRes) else descriptionText

@Composable
fun FeatureCategory.localizedTitle(): String = stringResource(titleRes)

@Composable
fun FeatureTemplate.localizedName(): String =
    if (nameRes != 0) stringResource(nameRes) else name

@Composable
fun FeatureTemplate.localizedSubtitle(): String =
    if (subtitleRes != 0) stringResource(subtitleRes) else subtitle

@Composable
fun FeatureTemplate.localizedDescription(): String =
    if (descriptionRes != 0) stringResource(descriptionRes) else description

@Composable
fun FeatureTemplate.localizedBadge(): String =
    if (badgeRes != 0) stringResource(badgeRes) else badge
