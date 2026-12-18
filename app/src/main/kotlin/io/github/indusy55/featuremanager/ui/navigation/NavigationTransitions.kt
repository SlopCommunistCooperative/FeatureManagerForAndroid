package io.github.indusy55.featuremanager.ui.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplayTransitionEffects
import androidx.navigationevent.NavigationEvent

internal val AppTransitionEffects = NavDisplayTransitionEffects(
    enableCornerClip = false,
    dimAmount = 0f,
    blockInputDuringTransition = true
)

internal val CompactTransitionEffects = AppTransitionEffects.copy(
    popDirectionFollowsSwipeEdge = true
)

internal val NoNavTransform: ContentTransform =
    EnterTransition.None togetherWith ExitTransition.None

internal val AppStandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private const val PushDurationMs = 260
private const val PopDurationMs = 240

private fun Scene<NavKey>.owningTabRole(): String? =
    (previousEntries + entries).asReversed().firstNotNullOfOrNull { entry ->
        entry.metadata[TOP_LEVEL_TAB_KEY] as? String
    }

private fun Scene<NavKey>.hasDetailEntry(): Boolean =
    entries.any { entry ->
        entry.metadata[LIST_DETAIL_ROLE_KEY] == ROLE_DETAIL
    }

private fun tabSwitchTransform(): ContentTransform = NoNavTransform

// Opaque slide only: the incoming scene covers the outgoing one, so there is no double exposure.
private fun detailPushTransform(): ContentTransform =
    slideInHorizontally(tween(PushDurationMs, easing = AppStandardEasing)) { it / 5 } togetherWith
        slideOutHorizontally(tween(PushDurationMs, easing = AppStandardEasing)) { -it / 16 }

private fun detailPopTransform(): ContentTransform =
    ContentTransform(
        targetContentEnter = slideInHorizontally(
            tween(PopDurationMs, easing = AppStandardEasing)
        ) { -it / 5 },
        initialContentExit = slideOutHorizontally(
            tween(PopDurationMs, easing = AppStandardEasing)
        ) { it }
    )

private fun detailReplaceTransform(): ContentTransform =
    slideInHorizontally(tween(220, easing = AppStandardEasing)) { it / 12 } togetherWith
        slideOutHorizontally(tween(220, easing = AppStandardEasing)) { -it / 16 }

/** Forward/push motion for compact layouts; tab switches never slide sideways. */
internal fun compactTransitionTransform(
    initialState: Scene<NavKey>,
    targetState: Scene<NavKey>
): ContentTransform {
    val fromTab = initialState.owningTabRole()
    val toTab = targetState.owningTabRole()
    return when {
        fromTab != toTab -> tabSwitchTransform()
        initialState.hasDetailEntry() && targetState.hasDetailEntry() -> detailReplaceTransform()
        targetState.hasDetailEntry() -> detailPushTransform()
        else -> tabSwitchTransform()
    }
}

/** Back/pop motion for compact layouts, including returning to another tab's stack. */
internal fun compactPopTransform(
    initialState: Scene<NavKey>,
    targetState: Scene<NavKey>
): ContentTransform {
    val fromTab = initialState.owningTabRole()
    val toTab = targetState.owningTabRole()
    return when {
        fromTab != toTab -> tabSwitchTransform()
        initialState.hasDetailEntry() -> detailPopTransform()
        else -> tabSwitchTransform()
    }
}

/** Predictive back transform that tracks the gesture progress continuously. */
internal fun compactPredictivePopTransform(
    initialState: Scene<NavKey>,
    targetState: Scene<NavKey>,
    swipeEdge: Int
): ContentTransform {
    val fromTab = initialState.owningTabRole()
    val toTab = targetState.owningTabRole()
    return when {
        fromTab != toTab -> tabSwitchTransform()
        initialState.hasDetailEntry() ->
            if (swipeEdge == NavigationEvent.EDGE_RIGHT) {
                ContentTransform(
                    targetContentEnter = slideInHorizontally(
                        tween(PopDurationMs, easing = AppStandardEasing)
                    ) { it / 5 },
                    initialContentExit = slideOutHorizontally(
                        tween(PopDurationMs, easing = AppStandardEasing)
                    ) { -it }
                )
            } else {
                detailPopTransform()
            }
        else -> tabSwitchTransform()
    }
}
