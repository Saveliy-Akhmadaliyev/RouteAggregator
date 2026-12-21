package com.example.routeaggregator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.example.routeaggregator.data.sync.RouteRepository
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.ui.navigation.RouteNavHost
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import com.example.routeaggregator.util.toLocalDateTime
import kotlinx.coroutines.launch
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
    val repository = remember { RouteRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    var routes by remember { mutableStateOf<List<RouteItem>>(emptyList()) }
    var isLoaded by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedDateMillis by rememberSaveable {
        mutableStateOf(Clock.System.now().toEpochMilliseconds())
    }
    // Кастомный цвет маршрута (ARGB как Long), чтобы пережил поворот и переходы.
    // По умолчанию — белый (без выделения), а не первый пресет (красный).
    var customColor by rememberSaveable {
        mutableStateOf(Color.White.toArgb().toLong())
    }

    LaunchedEffect(Unit) {
        routes = repository.load()
        isLoaded = true
    }

    suspend fun syncDate(millis: Long) {
        isSyncing = true
        error = null
        try {
            routes = repository.sync(millis.toLocalDateTime().date)
        } catch (e: Exception) {
            error = e.message ?: "Не удалось загрузить маршруты"
        }
        isSyncing = false
    }

    RouteNavHost(
        navController = navController,
        routes = routes,
        isLoaded = isLoaded,
        isSyncing = isSyncing,
        error = error,
        selectedDateMillis = selectedDateMillis,
        customColor = customColor,
        onCustomColorChange = { customColor = it },
        onSyncDate = { millis ->
            selectedDateMillis = millis
            scope.launch { syncDate(millis) }
        },
        onSave = { item -> scope.launch { routes = repository.save(item) } },
        onDelete = { item -> scope.launch { routes = repository.remove(item.uid) } },
        onRestore = { item -> scope.launch { routes = repository.save(item) } }
    )
}
