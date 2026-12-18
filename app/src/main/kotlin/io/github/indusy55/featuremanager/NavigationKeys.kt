package io.github.indusy55.featuremanager

import androidx.navigation3.runtime.NavKey

data object HomeTab : NavKey

data object AppsTab : NavKey

data object TemplatesTab : NavKey

data object FeaturesTab : NavKey

data object SettingsTab : NavKey

data class AppRulesScreen(val packageName: String) : NavKey

data class TemplateEditorScreen(val templateId: String?) : NavKey

data class FeatureDetailScreen(val featureName: String) : NavKey
