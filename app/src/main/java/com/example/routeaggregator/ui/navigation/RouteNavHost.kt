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
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.ui.edit.RouteEditScreen
import com.example.routeaggregator.ui.edit.colorpicker.ColorPicker
import com.example.routeaggregator.ui.screens.DateSelectionScreen
import com.example.routeaggregator.ui.screens.RouteListScreen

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
 * Состояние (список маршрутов, выбранная дата, кастомный цвет) живёт на верхнем
 * уровне и передаётся сюда параметрами; экраны получают данные и колбэки и не
 * знают про [NavHostController].
 */
@Composable
fun RouteNavHost(
    navController: NavHostController,
    routes: List<RouteItem>,
    isLoaded: Boolean,
    isSyncing: Boolean,
    error: String?,
    selectedDateMillis: Long,
    customColor: Long,
    onCustomColorChange: (Long) -> Unit,
    onSyncDate: (Long) -> Unit,
    onSave: (RouteItem) -> Unit,
    onDelete: (RouteItem) -> Unit,
    onRestore: (RouteItem) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = RouteDestinations.LIST,
        modifier = modifier
    ) {
        composable(RouteDestinations.LIST) {
            RouteListScreen(
                routes = routes,
                isLoading = isSyncing,
                error = error,
                selectedDateMillis = selectedDateMillis,
                onSelectDate = { navController.navigate(RouteDestinations.DATE) },
                onAdd = {
                    onCustomColorChange(Color.White.toArgb().toLong())
                    navController.navigate(RouteDestinations.NEW_EDIT) {
                        launchSingleTop = true
                    }
                },
                onItemClick = { item ->
                    onCustomColorChange(item.color.toLong())
                    navController.navigate(RouteDestinations.edit(item.uid))
                },
                onDelete = onDelete,
                onRestore = onRestore,
                onRetry = { onSyncDate(selectedDateMillis) }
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
            val item = routes.firstOrNull { it.uid == uid }

            when {
                // После поворота список ещё грузится — ждём, не показываем «новый».
                !isLoaded -> Box(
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
                    customColor = Color(customColor),
                    onCustomColorChange = { onCustomColorChange(it.toArgb().toLong()) },
                    onOpenColorPicker = {
                        navController.navigate(RouteDestinations.COLOR_PICKER)
                    },
                    onSave = { updated ->
                        onSave(updated)
                        navController.popBackStack()
                    },
                    onDelete = item?.let { existing ->
                        {
                            onDelete(existing)
                            navController.popBackStack()
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(RouteDestinations.DATE) {
            DateSelectionScreen(
                initialSelectedDateMillis = selectedDateMillis,
                onConfirm = { millis ->
                    onSyncDate(millis)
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
                color = Color(customColor),
                onColorChange = { onCustomColorChange(it.toArgb().toLong()) },
                onConfirm = { navController.popBackStack() },
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            )
        }
    }
}
