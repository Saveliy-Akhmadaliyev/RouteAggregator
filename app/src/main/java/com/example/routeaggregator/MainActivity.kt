package com.example.routeaggregator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.example.routeaggregator.di.AppContainer
import com.example.routeaggregator.ui.navigation.RouteNavHost
import com.example.routeaggregator.ui.screens.RouteListState
import com.example.routeaggregator.ui.screens.RouteListStore
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import kotlinx.datetime.Clock

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            RouteAggregatorTheme {
                RouteAggregatorApp()
            }
        }
    }
}

@Composable
private fun RouteAggregatorApp() {
    val context = LocalContext.current
    val container = remember { AppContainer(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    // Хранилище состояния переживает поворот: сохраняем только дату и цвет,
    // список маршрутов перечитывается с диска заново (store.load()).
    val store = rememberSaveable(
        saver = listSaver<RouteListStore, Long>(
            save = { listOf(it.state.selectedDateMillis, it.state.customColor) },
            restore = { saved ->
                RouteListStore(
                    effectHandler = container.effectHandler,
                    scope = scope,
                    initialState = RouteListState(
                        selectedDateMillis = saved[0],
                        customColor = saved[1]
                    )
                )
            }
        )
    ) {
        RouteListStore(
            effectHandler = container.effectHandler,
            scope = scope,
            initialState = RouteListState(
                selectedDateMillis = Clock.System.now().toEpochMilliseconds()
            )
        )
    }

    LaunchedEffect(store) {
        store.load()
    }

    RouteNavHost(
        navController = navController,
        state = store.state,
        onAction = store::dispatch
    )
}
