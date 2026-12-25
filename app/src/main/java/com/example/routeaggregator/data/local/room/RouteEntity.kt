package com.example.routeaggregator.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Представление маршрута для хранения в Room.
 *
 * Отдельный от доменной модели [com.example.routeaggregator.domain.model.RouteItem]
 * класс: в колонках лежат только примитивы (строки/числа/флаги), а преобразование
 * в доменные типы (`LocalDateTime`, `RoutePriority`, `TransportType`, `FreeSeats`)
 * выполняет [RouteEntityMapper]. Это хранилище, а не модель экрана.
 */
@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey val uid: String,
    val routeName: String,
    /** ISO-строка `LocalDateTime`, например "2026-12-20T07:00". */
    val departureDateTime: String,
    val arrivalDateTime: String,
    val totalSeats: Int,
    /** Сырое значение свободных мест ("12", "6-10", "25+"). */
    val freeSeats: String,
    /** Имя [com.example.routeaggregator.domain.model.RoutePriority] ("LOW"/"USUAL"/"HIGH"). */
    val priority: String,
    val color: Int,
    /** Имя [com.example.routeaggregator.domain.model.TransportType]. */
    val transportType: String,
    val transferInfo: String?,
    val isSelected: Boolean
)
