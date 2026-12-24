package com.example.routeaggregator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.example.routeaggregator.di.AppContainer
import com.example.routeaggregator.ui.navigation.RouteNavHost
import com.example.routeaggregator.ui.screens.RouteListViewModel
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme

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
    val navController = rememberNavController()

    // ViewModel переживает поворот экрана и держит всё состояние главного экрана.
    val viewModel: RouteListViewModel = viewModel(factory = container.viewModelFactory)

    val state by viewModel.state.collectAsStateWithLifecycle()

    RouteNavHost(
        navController = navController,
        state = state,
        onAction = viewModel::dispatch
    )
}
