package io.github.indusy55.featuremanager

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SceneInfo
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.indusy55.featuremanager.data.AppListRepository
import io.github.indusy55.featuremanager.service.FrameworkService
import io.github.indusy55.featuremanager.ui.FeatureIcon
import io.github.indusy55.featuremanager.ui.HomeIcon
import io.github.indusy55.featuremanager.ui.LocalTwoPane
import io.github.indusy55.featuremanager.ui.main.AppRulesScreen
import io.github.indusy55.featuremanager.ui.main.AppsScreen
import io.github.indusy55.featuremanager.ui.main.FeatureDetailScreen
import io.github.indusy55.featuremanager.ui.main.FeaturesScreen
import io.github.indusy55.featuremanager.ui.main.HomeScreen
import io.github.indusy55.featuremanager.ui.main.SettingsScreen
import io.github.indusy55.featuremanager.ui.main.TemplateEditorScreen
import io.github.indusy55.featuremanager.ui.main.TemplatesScreen
import io.github.indusy55.featuremanager.ui.navigation.AppStandardEasing
import io.github.indusy55.featuremanager.ui.navigation.AppTransitionEffects
import io.github.indusy55.featuremanager.ui.navigation.CompactTransitionEffects
import io.github.indusy55.featuremanager.ui.navigation.ListDetailSceneStrategy
import io.github.indusy55.featuremanager.ui.navigation.LocalDetailBackProgress
import io.github.indusy55.featuremanager.ui.navigation.NoNavTransform
import io.github.indusy55.featuremanager.ui.navigation.ROLE_APPS
import io.github.indusy55.featuremanager.ui.navigation.ROLE_FEATURES
import io.github.indusy55.featuremanager.ui.navigation.ROLE_HOME
import io.github.indusy55.featuremanager.ui.navigation.ROLE_SETTINGS
import io.github.indusy55.featuremanager.ui.navigation.ROLE_TEMPLATES
import io.github.indusy55.featuremanager.ui.navigation.compactPopTransform
import io.github.indusy55.featuremanager.ui.navigation.compactPredictivePopTransform
import io.github.indusy55.featuremanager.ui.navigation.compactTransitionTransform
import io.github.indusy55.featuremanager.ui.navigation.detailPaneMetadata
import io.github.indusy55.featuremanager.ui.navigation.listPaneMetadata
import io.github.indusy55.featuremanager.ui.navigation.topLevelMetadata
import io.github.indusy55.featuremanager.ui.rememberAdaptiveLayout
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.theme.MiuixTheme

private sealed interface TopLevelRoute {
    val key: NavKey
    val labelRes: Int
    val icon: ImageVector
}

private data object HomeRoute : TopLevelRoute {
    override val key: NavKey = HomeTab
    override val labelRes: Int = R.string.nav_home
    override val icon: ImageVector = HomeIcon
}

private data object AppsRoute : TopLevelRoute {
    override val key: NavKey = AppsTab
    override val labelRes: Int = R.string.nav_apps
    override val icon: ImageVector = MiuixIcons.GridView
}

private data object TemplatesRoute : TopLevelRoute {
    override val key: NavKey = TemplatesTab
    override val labelRes: Int = R.string.nav_templates
    override val icon: ImageVector = MiuixIcons.Folder
}

private data object FeaturesRoute : TopLevelRoute {
    override val key: NavKey = FeaturesTab
    override val labelRes: Int = R.string.nav_features
    override val icon: ImageVector = FeatureIcon
}

private data object SettingsRoute : TopLevelRoute {
    override val key: NavKey = SettingsTab
    override val labelRes: Int = R.string.nav_settings
    override val icon: ImageVector = MiuixIcons.Settings
}

private val TOP_LEVEL_ROUTES = listOf(HomeRoute, AppsRoute, TemplatesRoute, FeaturesRoute, SettingsRoute)

/** Full 64dp-high, equal-width touch target for the phone bottom navigation bar. */
@Composable
private fun RowScope.AppNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String
) {
    val colors = MiuixTheme.colorScheme
    val tint = if (selected) {
        colors.onSurfaceContainer
    } else {
        colors.onSurfaceContainer.copy(alpha = 0.4f)
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .height(64.dp)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Image(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(top = 8.dp).size(26.dp),
                colorFilter = ColorFilter.tint(tint)
            )
            Text(
                text = label,
                modifier = Modifier.padding(bottom = 8.dp),
                color = tint,
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun MainNavigation() {
    val nav = rememberSaveable(saver = NavKeyBackStackSaver) {
        TopLevelBackStack<NavKey>(HomeTab)
    }
    val context = LocalContext.current
    val adaptive = rememberAdaptiveLayout()

    LaunchedEffect(Unit) {
        AppListRepository.get(context).ensureLoaded()
    }
    LifecycleResumeEffect(Unit) {
        FrameworkService.refreshStatus()
        onPauseOrDispose { }
    }

    val directBack: () -> Unit = remember(nav, context) {
        {
            if (!nav.removeLast()) {
                context.findActivity()?.finish()
            }
        }
    }
    val backDispatcher = remember { BackDispatcher() }
    val onBack: () -> Unit = remember(backDispatcher) {
        { backDispatcher.dispatch() }
    }
    val entryProvider = remember(nav, onBack) {
        entryProvider<NavKey> {
            entry<HomeTab>(metadata = listPaneMetadata(ROLE_HOME)) {
                HomeScreen(
                    onOpenAppRules = { pkg -> nav.openDetail(AppRulesScreen(pkg)) },
                    onOpenApps = { nav.addTopLevel(AppsTab) }
                )
            }
            entry<AppsTab>(metadata = listPaneMetadata(ROLE_APPS)) {
                AppsScreen(
                    onOpenAppRules = { pkg -> nav.openDetail(AppRulesScreen(pkg)) }
                )
            }
            entry<TemplatesTab>(metadata = listPaneMetadata(ROLE_TEMPLATES)) {
                TemplatesScreen(
                    onOpenTemplateEditor = { id -> nav.openDetail(TemplateEditorScreen(id)) }
                )
            }
            entry<FeaturesTab>(metadata = listPaneMetadata(ROLE_FEATURES)) {
                FeaturesScreen(
                    onOpenFeature = { name -> nav.openDetail(FeatureDetailScreen(name)) }
                )
            }
            entry<FeatureDetailScreen>(metadata = detailPaneMetadata()) { key ->
                FeatureDetailScreen(
                    featureName = key.featureName,
                    onBack = onBack
                )
            }
            entry<SettingsTab>(metadata = topLevelMetadata(ROLE_SETTINGS)) {
                SettingsScreen()
            }
            entry<AppRulesScreen>(metadata = detailPaneMetadata()) { key ->
                AppRulesScreen(
                    packageName = key.packageName,
                    onBack = onBack
                )
            }
            entry<TemplateEditorScreen>(metadata = detailPaneMetadata()) { key ->
                TemplateEditorScreen(
                    templateId = key.templateId,
                    onBack = onBack
                )
            }
        }
    }
    val sceneStrategy = remember(adaptive.twoPane) {
        ListDetailSceneStrategy<NavKey>(enabled = adaptive.twoPane)
    }
    val entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator<NavKey>())

    CompositionLocalProvider(
        LocalTwoPane provides adaptive.twoPane
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!adaptive.wide) {
                    NavigationBar(mode = NavigationBarDisplayMode.IconAndText) {
                        TOP_LEVEL_ROUTES.forEach { route ->
                            AppNavigationBarItem(
                                selected = nav.topLevelKey == route.key,
                                onClick = { nav.addTopLevel(route.key) },
                                icon = route.icon,
                                label = stringResource(route.labelRes)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (adaptive.wide) {
                val detailBackProgress = remember { Animatable(0f) }
                val detailBackProgressState = remember(detailBackProgress) {
                    derivedStateOf { detailBackProgress.value }
                }
                val committingBack = remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                val detailOpen = nav.backStack.lastOrNull().let {
                    it is AppRulesScreen ||
                        it is TemplateEditorScreen ||
                        it is FeatureDetailScreen
                }
                val currentDetailOpen = rememberUpdatedState(detailOpen)
                val animatedBack: () -> Unit = remember(
                    nav,
                    context,
                    scope,
                    detailBackProgress,
                    committingBack,
                    currentDetailOpen
                ) {
                    {
                        if (!currentDetailOpen.value) {
                            directBack()
                        } else if (!committingBack.value) {
                            committingBack.value = true
                            scope.launch {
                                val remainingMs = ((1f - detailBackProgress.value) * 220f)
                                    .toInt()
                                    .coerceAtLeast(80)
                                detailBackProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(remainingMs, easing = AppStandardEasing)
                                )
                                if (!nav.removeLast()) {
                                    context.findActivity()?.finish()
                                }
                                committingBack.value = false
                            }
                        }
                    }
                }
                backDispatcher.action = animatedBack
                val decoratedEntries = rememberDecoratedNavEntries(
                    backStack = nav.backStack,
                    entryDecorators = entryDecorators,
                    entryProvider = entryProvider
                )
                val sceneState = rememberSceneState(
                    entries = decoratedEntries,
                    sceneStrategies = listOf(sceneStrategy),
                    sceneDecoratorStrategies = emptyList(),
                    sharedTransitionScope = null,
                    onBack = directBack
                )
                val currentInfo = SceneInfo(sceneState.currentScene)
                val previousSceneInfos = sceneState.previousScenes.map { SceneInfo(it) }
                val gestureState = rememberNavigationEventState(
                    currentInfo = currentInfo,
                    backInfo = previousSceneInfos
                )

                LaunchedEffect(gestureState) {
                    snapshotFlow { gestureState.transitionState }.collect { state ->
                        when (state) {
                            is NavigationEventTransitionState.InProgress -> {
                                if (currentDetailOpen.value && !committingBack.value) {
                                    detailBackProgress.snapTo(state.latestEvent.progress)
                                }
                            }
                            is NavigationEventTransitionState.Idle -> {
                                if (!committingBack.value && detailBackProgress.value > 0f) {
                                    detailBackProgress.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(150, easing = AppStandardEasing)
                                    )
                                }
                            }
                        }
                    }
                }
                LaunchedEffect(detailOpen) {
                    if (detailOpen) {
                        if (!committingBack.value && detailBackProgress.value > 0f) {
                            detailBackProgress.snapTo(0f)
                        }
                    } else {
                        // Keep the outgoing pane offscreen until the scene is disposed.
                        delay(350)
                        detailBackProgress.snapTo(0f)
                    }
                }

                NavigationBackHandler(
                    state = gestureState,
                    isBackEnabled = nav.backStack.size > 1,
                    onBackCompleted = { animatedBack() }
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        mode = NavigationRailDisplayMode.IconAndText
                    ) {
                        TOP_LEVEL_ROUTES.forEach { route ->
                            NavigationRailItem(
                                selected = nav.topLevelKey == route.key,
                                onClick = { nav.addTopLevel(route.key) },
                                icon = route.icon,
                                label = stringResource(route.labelRes)
                            )
                        }
                    }
                    CompositionLocalProvider(
                        LocalDetailBackProgress provides detailBackProgressState
                    ) {
                        NavDisplay(
                            sceneState = sceneState,
                            navigationEventState = gestureState,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            transitionSpec = { NoNavTransform },
                            popTransitionSpec = { NoNavTransform },
                            predictivePopTransitionSpec = { _ -> NoNavTransform },
                            transitionEffects = AppTransitionEffects
                        )
                    }
                }
            } else {
                backDispatcher.action = directBack
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    NavDisplay(
                        backStack = nav.backStack,
                        onBack = directBack,
                        entryDecorators = entryDecorators,
                        modifier = Modifier.fillMaxSize(),
                        sceneStrategies = listOf(sceneStrategy),
                        transitionSpec = {
                            compactTransitionTransform(initialState, targetState)
                        },
                        popTransitionSpec = {
                            compactPopTransform(initialState, targetState)
                        },
                        predictivePopTransitionSpec = { swipeEdge ->
                            compactPredictivePopTransform(initialState, targetState, swipeEdge)
                        },
                        transitionEffects = CompactTransitionEffects,
                        entryProvider = entryProvider
                    )
                }
            }
        }
    }
}

/** Keeps an independent back stack per top-level tab (Navigation 3 common UI pattern). */
class TopLevelBackStack<T : Any> private constructor(
    private val stacks: LinkedHashMap<T, SnapshotStateList<T>>,
    initialTopLevelKey: T
) {
    constructor(startKey: T) : this(
        linkedMapOf(startKey to mutableStateListOf(startKey)),
        startKey
    )

    var topLevelKey by mutableStateOf(initialTopLevelKey)
        private set

    val backStack: SnapshotStateList<T> = mutableStateListOf()

    init {
        updateBackStack()
    }

    private fun updateBackStack() {
        backStack.clear()
        stacks.values.forEach { backStack.addAll(it) }
    }

    fun addTopLevel(key: T) {
        val existing = stacks.remove(key)
        if (existing != null) {
            stacks[key] = existing
        } else {
            stacks[key] = mutableStateListOf(key)
        }
        topLevelKey = key
        updateBackStack()
    }

    fun openDetail(key: T) {
        val currentStack = stacks[topLevelKey] ?: return
        if (currentStack.size > 1) {
            currentStack[currentStack.lastIndex] = key
        } else {
            currentStack.add(key)
        }
        updateBackStack()
    }

    fun removeLast(): Boolean {
        val currentStack = stacks[topLevelKey] ?: return false
        if (currentStack.size > 1) {
            currentStack.removeLastOrNull()
            updateBackStack()
            return true
        }
        if (stacks.size > 1) {
            stacks.remove(topLevelKey)
            topLevelKey = stacks.keys.last()
            updateBackStack()
            return true
        }
        return false
    }

    fun snapshotStacks(): List<List<T>> = stacks.values.map { it.toList() }

    companion object {
        fun <T : Any> restore(topLevelKey: T, stacks: List<List<T>>): TopLevelBackStack<T> {
            val map = linkedMapOf<T, SnapshotStateList<T>>()
            for (stack in stacks) {
                if (stack.isEmpty()) continue
                map[stack.first()] = mutableStateListOf<T>().apply { addAll(stack) }
            }
            if (map.isEmpty()) {
                map[topLevelKey] = mutableStateListOf(topLevelKey)
            }
            val actualTopLevelKey = if (map.containsKey(topLevelKey)) topLevelKey else map.keys.last()
            return TopLevelBackStack(map, actualTopLevelKey)
        }
    }
}

private const val STACK_ENTRY_SEPARATOR = '\u001F'

private fun NavKey.encodeNavKey(): String = when (this) {
    HomeTab -> "home"
    AppsTab -> "apps"
    TemplatesTab -> "templates"
    FeaturesTab -> "features"
    SettingsTab -> "settings"
    is AppRulesScreen -> "app:$packageName"
    is TemplateEditorScreen -> "template:${templateId.orEmpty()}"
    is FeatureDetailScreen -> "feature:$featureName"
    else -> "unknown"
}

private fun decodeNavKey(raw: String): NavKey? = when {
    raw == "home" -> HomeTab
    raw == "apps" -> AppsTab
    raw == "templates" -> TemplatesTab
    raw == "features" -> FeaturesTab
    raw == "settings" -> SettingsTab
    raw.startsWith("app:") -> raw.removePrefix("app:")
        .takeIf { it.isNotEmpty() }
        ?.let(::AppRulesScreen)
    raw.startsWith("template:") -> TemplateEditorScreen(
        raw.removePrefix("template:").takeIf { it.isNotEmpty() }
    )
    raw.startsWith("feature:") -> raw.removePrefix("feature:")
        .takeIf { it.isNotEmpty() }
        ?.let(::FeatureDetailScreen)
    else -> null
}

private val NavKeyBackStackSaver = Saver<TopLevelBackStack<NavKey>, ArrayList<String>>(
    save = { nav ->
        val stacks = nav.snapshotStacks()
        ArrayList<String>(stacks.size + 1).apply {
            add(nav.topLevelKey.encodeNavKey())
            stacks.forEach { stack ->
                add(stack.joinToString(STACK_ENTRY_SEPARATOR.toString()) { it.encodeNavKey() })
            }
        }
    },
    restore = { encoded ->
        val topLevelKey = encoded.firstOrNull()?.let(::decodeNavKey) ?: HomeTab
        val stacks = encoded.drop(1).mapNotNull { raw ->
            raw.split(STACK_ENTRY_SEPARATOR)
                .mapNotNull(::decodeNavKey)
                .takeIf { it.isNotEmpty() }
        }
        TopLevelBackStack.restore(topLevelKey, stacks)
    }
)

private class BackDispatcher {
    var action: () -> Unit = {}

    fun dispatch() {
        action()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
