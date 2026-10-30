package com.example.marle.core.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/**
 * Стандартный транзишен-набор для второстепенных маршрутов (не табов):
 * вперёд — влево, назад — вправо, поп — зеркально. Вынесен из `:app`/NavGraph —
 * здесь он единственный source of truth, повтор блоков `enterTransition = ...`
 * на каждом маршруте больше не нужен (backlog 13.6).
 */

private val forwardTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeIn(tween(300))
}

private val backwardTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeOut(tween(300))
}

private val popForwardTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeOut(tween(300))
}

private val popBackwardTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeIn(tween(300))
}

/**
 * `composable(route)` со стандартными переходами.
 *
 * Табы нижней панели (`Overview`, `History`, `Goals`, `Categories`, `Settings`).
 * используют дефолты `NavHost` — им нужен не этот хелпер, а прямой `composable`.
 *
 * Локальный возврат из content — `return@screen` (было `return@composable`).
 */
fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = arguments,
        enterTransition = { forwardTransition() },
        exitTransition = { backwardTransition() },
        popEnterTransition = { popBackwardTransition() },
        popExitTransition = { popForwardTransition() }
    ) { entry -> content(entry) }
}
