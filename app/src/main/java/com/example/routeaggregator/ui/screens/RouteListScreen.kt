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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.routeaggregator.util.toDisplayTime
import com.example.routeaggregator.util.toEpochMillis
import com.example.routeaggregator.util.toLocalDateTime
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime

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
    sortMode: SortMode,
    departureFromMillis: Long?,
    arrivalUntilMillis: Long?,
    onSelectDate: () -> Unit,
    onAdd: () -> Unit,
    onItemClick: (RouteItem) -> Unit,
    onDelete: (RouteItem) -> Unit,
    onRestore: (RouteItem) -> Unit,
    onRetry: () -> Unit,
    onSortModeSelected: (SortMode) -> Unit,
    onDepartureFromChanged: (Long?) -> Unit,
    onArrivalUntilChanged: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf<TimeFilterTarget?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Маршруты") },
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Сортировка и фильтры"
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            SortMenuItem(
                                label = "Без сортировки",
                                selected = sortMode == SortMode.NONE,
                                onClick = {
                                    onSortModeSelected(SortMode.NONE)
                                    sortMenuExpanded = false
                                }
                            )
                            SortMenuItem(
                                label = "По времени отправления",
                                selected = sortMode == SortMode.BY_DEPARTURE,
                                onClick = {
                                    onSortModeSelected(SortMode.BY_DEPARTURE)
                                    sortMenuExpanded = false
                                }
                            )
                            SortMenuItem(
                                label = "По времени в дороге",
                                selected = sortMode == SortMode.BY_DURATION,
                                onClick = {
                                    onSortModeSelected(SortMode.BY_DURATION)
                                    sortMenuExpanded = false
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Фильтры по времени") },
                                onClick = {
                                    sortMenuExpanded = false
                                    showFilterDialog = true
                                }
                            )
                        }
                    }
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

    if (showFilterDialog) {
        FilterDialog(
            departureFromMillis = departureFromMillis,
            arrivalUntilMillis = arrivalUntilMillis,
            onPickDepartureFrom = {
                showFilterDialog = false
                timePickerTarget = TimeFilterTarget.DEPARTURE_FROM
            },
            onPickArrivalUntil = {
                showFilterDialog = false
                timePickerTarget = TimeFilterTarget.ARRIVAL_UNTIL
            },
            onReset = {
                onDepartureFromChanged(null)
                onArrivalUntilChanged(null)
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }

    timePickerTarget?.let { target ->
        RouteTimePickerDialog(
            title = when (target) {
                TimeFilterTarget.DEPARTURE_FROM -> "Отправление с"
                TimeFilterTarget.ARRIVAL_UNTIL -> "Прибытие до"
            },
            initialMillis = when (target) {
                TimeFilterTarget.DEPARTURE_FROM -> departureFromMillis
                TimeFilterTarget.ARRIVAL_UNTIL -> arrivalUntilMillis
            },
            selectedDateMillis = selectedDateMillis,
            onConfirm = { millis ->
                when (target) {
                    TimeFilterTarget.DEPARTURE_FROM -> onDepartureFromChanged(millis)
                    TimeFilterTarget.ARRIVAL_UNTIL -> onArrivalUntilChanged(millis)
                }
                timePickerTarget = null
            },
            onDismiss = { timePickerTarget = null }
        )
    }
}

/**
 * Какой из двух фильтров по времени редактирует открытый тайм-пикер.
 */
private enum class TimeFilterTarget {
    DEPARTURE_FROM,
    ARRIVAL_UNTIL
}

/**
 * Пункт меню сортировки с галочкой у выбранного режима.
 */
@Composable
private fun SortMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        trailingIcon = if (selected) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = "Выбрано") }
        } else {
            null
        }
    )
}

/**
 * Диалог с двумя фильтрами по времени: «отправление с» и «прибытие до».
 */
@Composable
private fun FilterDialog(
    departureFromMillis: Long?,
    arrivalUntilMillis: Long?,
    onPickDepartureFrom: () -> Unit,
    onPickArrivalUntil: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Фильтры по времени") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterTimeRow(
                    label = "Отправление с",
                    value = formatFilterTime(departureFromMillis),
                    onClick = onPickDepartureFrom
                )
                FilterTimeRow(
                    label = "Прибытие до",
                    value = formatFilterTime(arrivalUntilMillis),
                    onClick = onPickArrivalUntil
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово") }
        },
        dismissButton = {
            TextButton(onClick = onReset) { Text("Сбросить") }
        }
    )
}

/**
 * Строка диалога фильтра: подпись и текущее значение, по нажатию — выбор времени.
 */
@Composable
private fun FilterTimeRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick) {
        Text("$label: $value")
    }
}

/**
 * Тайм-пикер для выбора границы фильтра. Возвращает выбранное время как
 * миллисекунды эпохи (UTC) на дате поездки.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouteTimePickerDialog(
    title: String,
    initialMillis: Long?,
    selectedDateMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val initial = remember(initialMillis) {
        if (initialMillis == null) {
            LocalTime(0, 0)
        } else {
            val ldt = initialMillis.toLocalDateTime(TimeZone.UTC)
            LocalTime(ldt.hour, ldt.minute)
        }
    }
    val timePickerState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = timePickerState) },
        confirmButton = {
            TextButton(onClick = {
                val date = selectedDateMillis.toLocalDateTime().date
                val millis = date.atTime(LocalTime(timePickerState.hour, timePickerState.minute))
                    .toEpochMillis(TimeZone.UTC)
                onConfirm(millis)
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

/**
 * Показывает значение фильтра как «07:30» или «—», если фильтр не задан.
 */
private fun formatFilterTime(millis: Long?): String {
    if (millis == null) return "—"
    return millis.toLocalDateTime(TimeZone.UTC).toDisplayTime()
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
            sortMode = SortMode.NONE,
            departureFromMillis = null,
            arrivalUntilMillis = null,
            onSelectDate = {},
            onAdd = {},
            onItemClick = {},
            onDelete = {},
            onRestore = {},
            onRetry = {},
            onSortModeSelected = {},
            onDepartureFromChanged = {},
            onArrivalUntilChanged = {}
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
            sortMode = SortMode.NONE,
            departureFromMillis = null,
            arrivalUntilMillis = null,
            onSelectDate = {},
            onAdd = {},
            onItemClick = {},
            onDelete = {},
            onRestore = {},
            onRetry = {},
            onSortModeSelected = {},
            onDepartureFromChanged = {},
            onArrivalUntilChanged = {}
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
            sortMode = SortMode.NONE,
            departureFromMillis = null,
            arrivalUntilMillis = null,
            onSelectDate = {},
            onAdd = {},
            onItemClick = {},
            onDelete = {},
            onRestore = {},
            onRetry = {},
            onSortModeSelected = {},
            onDepartureFromChanged = {},
            onArrivalUntilChanged = {}
        )
    }
}
