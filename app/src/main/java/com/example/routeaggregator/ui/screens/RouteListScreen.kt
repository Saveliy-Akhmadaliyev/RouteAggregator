package com.example.routeaggregator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import com.example.routeaggregator.util.toDisplayDate
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime

/**
 * Экран списка маршрутов с состояниями загрузки, ошибки и пустого списка.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteListScreen(
    routes: List<RouteItem>,
    isLoading: Boolean,
    error: String?,
    selectedDateMillis: Long,
    onSelectDate: () -> Unit,
    onAdd: () -> Unit,
    onItemClick: (RouteItem) -> Unit,
    onDelete: (RouteItem) -> Unit,
    onRestore: (RouteItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Маршруты") },
                actions = {
                    TextButton(onClick = onSelectDate) {
                        Text(selectedDateMillis.toDisplayDate())
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Добавить маршрут"
                )
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when {
            isLoading -> Box(
                modifier = contentModifier,
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            error != null -> Column(
                modifier = contentModifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyLarge
                )
                Button(
                    onClick = onRetry,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text("Повторить")
                }
            }

            routes.isEmpty() -> Box(
                modifier = contentModifier,
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Маршрутов нет. Выберите дату, чтобы загрузить расписание.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            else -> LazyColumn(
                modifier = contentModifier,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(routes, key = { it.uid }) { item ->
                    DismissibleRouteItem(
                        item = item,
                        onClick = { onItemClick(item) },
                        onDismiss = { dismissed ->
                            onDelete(dismissed)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Маршрут удалён",
                                    actionLabel = "Отменить",
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onRestore(dismissed)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Элемент списка, обёрнутый в [SwipeToDismissBox]: свайп влево открывает фон
 * «Удалить», завершённый жест сообщает об удалении наверх.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DismissibleRouteItem(
    item: RouteItem,
    onClick: () -> Unit,
    onDismiss: (RouteItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDismiss(item)
            }
            // Сдвиг всегда «отскакивает» назад; удаление (или отмену) делает список.
            value == SwipeToDismissBoxValue.Settled
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { DismissBackground() },
        modifier = modifier
    ) {
        RouteListItem(item = item, onClick = onClick)
    }
}

/**
 * Красный фон, проступающий при свайпе: иконка удаления справа.
 */
@Composable
private fun DismissBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.error)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "Удалить",
            tint = MaterialTheme.colorScheme.onError
        )
    }
}

private fun previewRoutes(): List<RouteItem> = listOf(
    RouteItem(
        uid = "1",
        routeName = "Екатеринбург → Кировград",
        departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
        arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
        totalSeats = 45,
        freeSeats = FreeSeats("12"),
        color = 0xFF2196F3.toInt()
    ),
    RouteItem(
        uid = "2",
        routeName = "Екатеринбург → Невьянск → Кировград",
        departureDateTime = LocalDateTime(2026, 12, 20, 9, 30),
        arrivalDateTime = LocalDateTime(2026, 12, 20, 12, 0),
        totalSeats = 40,
        freeSeats = FreeSeats("25+"),
        priority = RoutePriority.HIGH,
        color = 0xFFEF5350.toInt(),
        transferInfo = "Невьянск 11:00 - Кировград 11:50",
        isSelected = true
    )
)

@Preview(showBackground = true)
@Composable
private fun RouteListScreenPreview() {
    RouteAggregatorTheme {
        RouteListScreen(
            routes = previewRoutes(),
            isLoading = false,
            error = null,
            selectedDateMillis = 1_700_000_000_000L,
            onSelectDate = {},
            onAdd = {},
            onItemClick = {},
            onDelete = {},
            onRestore = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteListScreenLoadingPreview() {
    RouteAggregatorTheme {
        RouteListScreen(
            routes = emptyList(),
            isLoading = true,
            error = null,
            selectedDateMillis = 1_700_000_000_000L,
            onSelectDate = {},
            onAdd = {},
            onItemClick = {},
            onDelete = {},
            onRestore = {},
            onRetry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteListScreenEmptyPreview() {
    RouteAggregatorTheme {
        RouteListScreen(
            routes = emptyList(),
            isLoading = false,
            error = null,
            selectedDateMillis = 1_700_000_000_000L,
            onSelectDate = {},
            onAdd = {},
            onItemClick = {},
            onDelete = {},
            onRestore = {},
            onRetry = {}
        )
    }
}
