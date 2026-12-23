package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.RouteItem

/**
 * ARGB белого цвета как Long — значение, которое даёт `Color.White.toArgb().toLong()`.
 *
 * Цвет храним как `Long`, а не как Compose `Color`, чтобы состояние и исполнитель
 * действий оставались чистыми и тестировались без Android/Compose. Конвертация
 * туда-обратно происходит на границе с UI (`Color(long)` и `toArgb().toLong()`).
 */
internal const val DEFAULT_COLOR_ARGB: Long = -1L

/**
 * Единственное место, хранящее всю правду о главном экране (список маршрутов).
 *
 * Все поля неизменяемые; новое состояние получается только через `copy()` в
 * [reduce]. Прямых присваиваний в представлении нет.
 */
data class RouteListState(
    val routes: List<RouteItem> = emptyList(),
    /** Маршруты прочитаны с диска при старте (нужно экрану редактирования). */
    val isLoaded: Boolean = false,
    /** Идёт синхронизация расписания (показывает спиннер в списке). */
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedDateMillis: Long = 0L,
    val customColor: Long = DEFAULT_COLOR_ARGB,
    /** Номер последнего запущенного запроса синхронизации — для защиты от гонки. */
    val inFlightSyncId: Long = 0L,
    /** Режим сортировки списка. */
    val sortMode: SortMode = SortMode.NONE,
    /** Фильтр: отправление не раньше этого момента (epoch millis, UTC). */
    val departureFromMillis: Long? = null,
    /** Фильтр: прибытие не позже этого момента (epoch millis, UTC). */
    val arrivalUntilMillis: Long? = null
)
