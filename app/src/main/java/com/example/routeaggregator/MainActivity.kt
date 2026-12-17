package com.example.routeaggregator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.routeaggregator.data.sync.RouteRepository
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.ui.edit.RouteEditScreen
import com.example.routeaggregator.ui.screens.DateSelectionScreen
import com.example.routeaggregator.ui.screens.RouteListScreen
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

    var routes by remember { mutableStateOf<List<RouteItem>>(emptyList()) }
    var isLoaded by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedDateMillis by rememberSaveable {
        mutableStateOf(Clock.System.now().toEpochMilliseconds())
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var editingUid by rememberSaveable { mutableStateOf<String?>(null) }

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

    val editingItem = routes.firstOrNull { it.uid == editingUid }

    when {
        editingUid != null && editingItem != null -> RouteEditScreen(
            item = editingItem,
            onSave = { updated ->
                scope.launch {
                    routes = repository.save(updated)
                    editingUid = null
                }
            },
            onDelete = {
                scope.launch {
                    routes = repository.remove(editingItem.uid)
                    editingUid = null
                }
            },
            onBack = { editingUid = null }
        )

        // После поворота routes ещё грузятся — ждём, не сбрасываем editingUid.
        editingUid != null && !isLoaded -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        editingUid != null -> LaunchedEffect(editingUid) { editingUid = null }

        showDatePicker -> DateSelectionScreen(
            initialSelectedDateMillis = selectedDateMillis,
            onConfirm = { millis ->
                selectedDateMillis = millis
                showDatePicker = false
                scope.launch { syncDate(millis) }
            },
            onCancel = { showDatePicker = false }
        )

        else -> RouteListScreen(
            routes = routes,
            isLoading = isSyncing,
            error = error,
            selectedDateMillis = selectedDateMillis,
            onSelectDate = { showDatePicker = true },
            onItemClick = { editingUid = it.uid },
            onRetry = { scope.launch { syncDate(selectedDateMillis) } }
        )
    }
}
