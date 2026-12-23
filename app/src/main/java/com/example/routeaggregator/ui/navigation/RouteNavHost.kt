package com.example.routeaggregator.ui.navigation

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.routeaggregator.ui.edit.RouteEditScreen
import com.example.routeaggregator.ui.edit.colorpicker.ColorPicker
import com.example.routeaggregator.ui.screens.DateSelectionScreen
import com.example.routeaggregator.ui.screens.RouteListAction
import com.example.routeaggregator.ui.screens.RouteListScreen
import com.example.routeaggregator.ui.screens.RouteListState
import com.example.routeaggregator.ui.screens.displayedRoutes

/**
 * Адреса экранов (маршруты) навигации. Строковые, как в Compose Navigation.
 */
object RouteDestinations {
    const val LIST = "list"
    const val EDIT_PATTERN = "edit?uid={uid}"
    const val NEW_EDIT = "edit"
    const val DATE = "date"
    const val COLOR_PICKER = "colorPicker"
    const val ARG_UID = "uid"

    fun edit(uid: String): String = "edit?uid=$uid"
}

/**
 * Граф навигации приложения на Navigation-Compose.
 *
 * Получает состояние [state] и отдаёт изменения наверх колбэком [onAction] —
 * экраны не знают про [NavHostController] и не трогают состояние напрямую.
 */
@Composable
fun RouteNavHost(
    navController: NavHostController,
    state: RouteListState,
    onAction: (RouteListAction) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = RouteDestinations.LIST,
        modifier = modifier
    ) {
        composable(RouteDestinations.LIST) {
            RouteListScreen(
                routes = displayedRoutes(state),
                isLoading = state.isLoading,
                error = state.error,
                selectedDateMillis = state.selectedDateMillis,
                sortMode = state.sortMode,
                departureFromMillis = state.departureFromMillis,
                arrivalUntilMillis = state.arrivalUntilMillis,
                onSelectDate = { navController.navigate(RouteDestinations.DATE) },
                onAdd = {
                    onAction(RouteListAction.AddRequested)
                    navController.navigate(RouteDestinations.NEW_EDIT) {
                        launchSingleTop = true
                    }
                },
                onItemClick = { item ->
                    onAction(RouteListAction.CustomColorChanged(item.color.toLong()))
                    navController.navigate(RouteDestinations.edit(item.uid))
                },
                onDelete = { onAction(RouteListAction.DeleteRequested(it)) },
                onRestore = { onAction(RouteListAction.RestoreRequested(it)) },
                onRetry = { onAction(RouteListAction.RetryRequested) },
                onSortModeSelected = { onAction(RouteListAction.SortModeSelected(it)) },
                onDepartureFromChanged = { onAction(RouteListAction.DepartureFromChanged(it)) },
                onArrivalUntilChanged = { onAction(RouteListAction.ArrivalUntilChanged(it)) }
            )
        }

        composable(
            route = RouteDestinations.EDIT_PATTERN,
            arguments = listOf(
                navArgument(RouteDestinations.ARG_UID) {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val uid = backStackEntry.arguments
                ?.getString(RouteDestinations.ARG_UID)
                .orEmpty()
            val item = state.routes.firstOrNull { it.uid == uid }

            when {
                // После поворота список ещё грузится — ждём, не показываем «новый».
                !state.isLoaded -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

                // Маршрута с таким uid больше нет — возвращаемся в список.
                uid.isNotEmpty() && item == null -> LaunchedEffect(uid) {
                    navController.popBackStack()
                }

                else -> RouteEditScreen(
                    item = item,
                    customColor = Color(state.customColor),
                    onCustomColorChange = { onAction(RouteListAction.CustomColorChanged(it.toArgb().toLong())) },
                    onOpenColorPicker = {
                        navController.navigate(RouteDestinations.COLOR_PICKER)
                    },
                    onSave = { updated ->
                        onAction(RouteListAction.SaveRequested(updated))
                        navController.popBackStack()
                    },
                    onDelete = item?.let { existing ->
                        {
                            onAction(RouteListAction.DeleteRequested(existing))
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(RouteDestinations.DATE) {
            DateSelectionScreen(
                initialSelectedDateMillis = state.selectedDateMillis,
                onConfirm = { millis ->
                    onAction(RouteListAction.DateSelected(millis))
                    navController.popBackStack()
                },
                onCancel = { navController.popBackStack() }
            )
        }

        composable(
            route = RouteDestinations.COLOR_PICKER,
            enterTransition = { slideInVertically(initialOffsetY = { it }) },
            exitTransition = { slideOutVertically(targetOffsetY = { it }) },
            popEnterTransition = { slideInVertically(initialOffsetY = { it }) },
            popExitTransition = { slideOutVertically(targetOffsetY = { it }) }
        ) {
            ColorPicker(
                color = Color(state.customColor),
                onColorChange = { onAction(RouteListAction.CustomColorChanged(it.toArgb().toLong())) },
                onConfirm = { navController.popBackStack() },
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            )
        }
    }
}
