package io.github.indusy55.featuremanager.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.ui.FeatureIcon
import io.github.indusy55.featuremanager.ui.LocalListPane
import io.github.indusy55.featuremanager.ui.components.EmptyState
import io.github.indusy55.featuremanager.ui.theme.AppSpacing
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.GridView

const val LIST_DETAIL_ROLE_KEY = "featuremanager.listDetailRole"
const val TOP_LEVEL_TAB_KEY = "featuremanager.topLevelTab"
const val ROLE_HOME = "list:home"
const val ROLE_APPS = "list:apps"
const val ROLE_TEMPLATES = "list:templates"
const val ROLE_FEATURES = "list:features"
const val ROLE_SETTINGS = "tab:settings"
const val ROLE_DETAIL = "detail"

fun listPaneMetadata(role: String): Map<String, Any> = mapOf(
    LIST_DETAIL_ROLE_KEY to role,
    TOP_LEVEL_TAB_KEY to role
)

fun topLevelMetadata(role: String): Map<String, Any> = mapOf(TOP_LEVEL_TAB_KEY to role)

fun detailPaneMetadata(): Map<String, Any> = mapOf(LIST_DETAIL_ROLE_KEY to ROLE_DETAIL)

private const val LIST_PREFIX = "list:"

/** Progress (0..1) of the predictive back gesture that closes the detail pane. */
val LocalDetailBackProgress: ProvidableCompositionLocal<State<Float>> =
    staticCompositionLocalOf { mutableFloatStateOf(0f) }

@Immutable
data class ListDetailSceneStrategy<T : Any>(
    private val enabled: Boolean
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!enabled) return null
        val lastEntry = entries.lastOrNull() ?: return null
        val lastRole = lastEntry.metadata[LIST_DETAIL_ROLE_KEY] as? String

        if (lastRole != null && lastRole.startsWith(LIST_PREFIX)) {
            val previousEntries = entries.dropLast(1)
            return ListDetailScene(
                key = "listDetail:$lastRole",
                entries = listOf(lastEntry),
                previousEntries = emptyList(),
                listEntry = lastEntry,
                detailEntry = null,
                listRole = lastRole
            )
        }

        if (lastRole != ROLE_DETAIL) return null

        val listIndex = entries.indexOfLast { entry ->
            (entry.metadata[LIST_DETAIL_ROLE_KEY] as? String)?.startsWith(LIST_PREFIX) == true
        }
        if (listIndex < 0) return null
        val listEntry = entries[listIndex]
        val listRole = listEntry.metadata[LIST_DETAIL_ROLE_KEY] as String
        val previousEntries = entries.dropLast(1)

        return ListDetailScene(
            key = "listDetail:$listRole",
            entries = listOf(listEntry, lastEntry),
            previousEntries = emptyList(),
            listEntry = listEntry,
            detailEntry = lastEntry,
            listRole = listRole
        )
    }
}

private data class ListDetailScene<T : Any>(
    override val key: Any,
    override val entries: List<NavEntry<T>>,
    override val previousEntries: List<NavEntry<T>>,
    val listEntry: NavEntry<T>,
    val detailEntry: NavEntry<T>?,
    val listRole: String
) : Scene<T> {
    override val content: @Composable () -> Unit = {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
            ) {
                CompositionLocalProvider(LocalListPane provides true) {
                    listEntry.Content()
                }
            }
            VerticalDivider(modifier = Modifier.fillMaxHeight())
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
            ) {
                val placeholderModifier = if (detailEntry != null) {
                    Modifier.fillMaxSize().clearAndSetSemantics { }
                } else {
                    Modifier.fillMaxSize()
                }
                Box(modifier = placeholderModifier) {
                    ListDetailPlaceholder(role = listRole)
                }
                AnimatedContent(
                    targetState = detailEntry,
                    contentKey = { entry -> entry?.contentKey ?: "empty" },
                    transitionSpec = {
                        when {
                            initialState != null && targetState != null -> ContentTransform(
                                targetContentEnter = slideInHorizontally(
                                    tween(220, easing = DetailEasing)
                                ) { it / 14 },
                                initialContentExit = slideOutHorizontally(
                                    tween(220, easing = DetailEasing)
                                ) { -it / 16 },
                                targetContentZIndex = 1f
                            )

                            targetState != null -> ContentTransform(
                                targetContentEnter = slideInHorizontally(
                                    tween(240, easing = DetailEasing)
                                ) { it / 14 },
                                initialContentExit = ExitTransition.None,
                                targetContentZIndex = 1f
                            )

                            else -> ContentTransform(
                                targetContentEnter = EnterTransition.None,
                                initialContentExit = ExitTransition.None
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "listDetailPane"
                ) { entry ->
                    if (entry != null) {
                        val progress = LocalDetailBackProgress.current
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = progress.value * size.width
                                }
                        ) {
                            entry.Content()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListDetailPlaceholder(role: String) {
    val isTemplates = role == ROLE_TEMPLATES
    val isFeatures = role == ROLE_FEATURES
    val titleText = stringResource(
        when {
            isTemplates -> R.string.template_detail_title
            isFeatures -> R.string.features_title
            else -> R.string.rules_detail_title
        }
    )
    val emptyTitle = stringResource(
        when {
            isTemplates -> R.string.placeholder_templates_title
            isFeatures -> R.string.placeholder_features_title
            else -> R.string.placeholder_apps_title
        }
    )
    val emptyMessage = stringResource(
        when {
            isTemplates -> R.string.placeholder_templates_message
            isFeatures -> R.string.placeholder_features_message
            else -> R.string.placeholder_apps_message
        }
    )
    val icon = when {
        isTemplates -> MiuixIcons.Folder
        isFeatures -> FeatureIcon
        else -> MiuixIcons.GridView
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { SmallTopAppBar(title = titleText) }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(
                icon = icon,
                title = emptyTitle,
                message = emptyMessage,
                modifier = Modifier.padding(AppSpacing.xxl)
            )
        }
    }
}

private val DetailEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
