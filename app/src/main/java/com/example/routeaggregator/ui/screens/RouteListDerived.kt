package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.util.toEpochMillis
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Duration

/**
 * Производные функции списка маршрутов: сортировка и фильтрация не хранятся в
 * [RouteListState] отдельно, а вычисляются из `routes` + настроек. Представление
 * остаётся «глупым», состояние одно, редюсер не разрастается.
 */

/**
 * Время в дороге: прибытие минус отправление, считается через `Instant` в
 * `TimeZone.UTC`, потому что пересадка может уводить на следующий день.
 */
fun RouteItem.travelDuration(): Duration =
    arrivalDateTime.toInstant(TimeZone.UTC) - departureDateTime.toInstant(TimeZone.UTC)

/**
 * Отправление в миллисекундах эпохи (UTC) — для сравнения с фильтром.
 */
fun RouteItem.departureEpochMillis(): Long =
    departureDateTime.toEpochMillis(TimeZone.UTC)

/**
 * Прибытие в миллисекундах эпохи (UTC) — для сравнения с фильтром.
 */
fun RouteItem.arrivalEpochMillis(): Long =
    arrivalDateTime.toEpochMillis(TimeZone.UTC)

/**
 * Список маршрутов для показа: сначала фильтрация по границам времени, затем
 * сортировка по выбранному режиму.
 */
fun displayedRoutes(state: RouteListState): List<RouteItem> {
    val departureFrom = state.departureFromMillis
    val arrivalUntil = state.arrivalUntilMillis

    val filtered = state.routes
        .filter { departureFrom == null || it.departureEpochMillis() >= departureFrom }
        .filter { arrivalUntil == null || it.arrivalEpochMillis() <= arrivalUntil }

    return when (state.sortMode) {
        SortMode.NONE -> filtered
        SortMode.BY_DEPARTURE -> filtered.sortedBy { it.departureDateTime }
        SortMode.BY_DURATION -> filtered.sortedBy { it.travelDuration() }
    }
}
