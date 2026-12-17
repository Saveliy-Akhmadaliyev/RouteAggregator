package com.example.routeaggregator.ui.edit

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.ui.edit.colorpicker.ColorPicker
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import com.example.routeaggregator.util.toEpochMillis
import com.example.routeaggregator.util.toLocalDateTime
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime

/**
 * Экран создания/редактирования маршрута.
 *
 * Принимает исходный [item] (null — создание нового) и возвращает результат
 * колбэками [onSave]/[onDelete]. Состояние формы хранится через rememberSaveable,
 * чтобы значения переживали поворот экрана.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteEditScreen(
    item: RouteItem?,
    onSave: (RouteItem) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initialColorLong = when {
        item != null && item.color != AndroidColor.WHITE -> item.color.toLong()
        else -> PresetColors.first().toArgb().toLong()
    }

    var routeName by rememberSaveable { mutableStateOf(item?.routeName ?: "") }
    var departureMillis by rememberSaveable {
        mutableStateOf(
            item?.departureDateTime?.toEpochMillis()
                ?: Clock.System.now().toEpochMilliseconds()
        )
    }
    var isSelected by rememberSaveable { mutableStateOf(item?.isSelected ?: false) }
    var priorityName by rememberSaveable { mutableStateOf(item?.priority?.name ?: RoutePriority.USUAL.name) }
    // Выбранный цвет маршрута (пресет или кастомный), ARGB как Long.
    var customColor by rememberSaveable { mutableStateOf(initialColorLong) }
    var showColorPicker by rememberSaveable { mutableStateOf(false) }

    val priority = runCatching { RoutePriority.valueOf(priorityName) }
        .getOrDefault(RoutePriority.USUAL)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(if (item == null) "Новый маршрут" else "Редактирование маршрута") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (showColorPicker) {
            // Отдельный «экран» выбора кастомного цвета.
            ColorPicker(
                color = Color(customColor),
                onColorChange = { customColor = it.toArgb().toLong() },
                onConfirm = { showColorPicker = false },
                modifier = Modifier
                    .padding(innerPadding)
                    .imePadding()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RouteCard(
                    routeName = routeName.ifBlank { "Маршрут без названия" },
                    departureMillis = departureMillis,
                    isSelected = isSelected
                )
                RouteNameField(
                    value = routeName,
                    onValueChange = { routeName = it }
                )
                DepartureDateField(
                    departureMillis = departureMillis,
                    onDateSelected = { departureMillis = it }
                )
                SelectedToggle(
                    isSelected = isSelected,
                    onCheckedChange = { isSelected = it }
                )
                ColorSelector(
                    selectedColor = Color(customColor),
                    onColorSelected = { customColor = it.toArgb().toLong() },
                    onOpenColorPicker = { showColorPicker = true }
                )
                PrioritySelector(
                    selectedPriority = priority,
                    onPrioritySelected = { priorityName = it.name }
                )
                Button(
                    onClick = {
                        onSave(
                            buildRouteItem(
                                original = item,
                                routeName = routeName,
                                departureMillis = departureMillis,
                                isSelected = isSelected,
                                priority = priority,
                                color = Color(customColor)
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Сохранить")
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Удалить")
                    }
                }
            }
        }
    }
}

/**
 * Собирает [RouteItem] из состояния формы, сохраняя неизменяемые поля исходного
 * маршрута (uid, места, пересадку) при редактировании.
 */
private fun buildRouteItem(
    original: RouteItem?,
    routeName: String,
    departureMillis: Long,
    isSelected: Boolean,
    priority: RoutePriority,
    color: Color
): RouteItem {
    val departure = departureMillis.toLocalDateTime()
    val colorInt = color.toArgb()
    return if (original == null) {
        RouteItem(
            routeName = routeName,
            departureDateTime = departure,
            arrivalDateTime = departure,
            totalSeats = 0,
            freeSeats = FreeSeats("0"),
            isSelected = isSelected,
            priority = priority,
            color = colorInt
        )
    } else {
        original.copy(
            routeName = routeName,
            departureDateTime = departure,
            isSelected = isSelected,
            priority = priority,
            color = colorInt
        )
    }
}

private fun sampleRouteItem() = RouteItem(
    routeName = "Екатеринбург → Кировград",
    departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
    arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
    totalSeats = 45,
    freeSeats = FreeSeats("12"),
    priority = RoutePriority.USUAL,
    color = 0xFF2196F3.toInt(),
    isSelected = true
)

@Preview(showBackground = true)
@Composable
private fun RouteEditScreenPreview() {
    RouteAggregatorTheme {
        RouteEditScreen(
            item = sampleRouteItem(),
            onSave = {},
            onDelete = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteEditScreenNewPreview() {
    RouteAggregatorTheme {
        RouteEditScreen(
            item = null,
            onSave = {},
            onDelete = null,
            onBack = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 420)
@Composable
private fun RouteEditScreenLandscapePreview() {
    RouteAggregatorTheme {
        RouteEditScreen(
            item = sampleRouteItem(),
            onSave = {},
            onDelete = {},
            onBack = {}
        )
    }
}
