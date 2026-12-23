package com.example.routeaggregator.domain.model

import android.graphics.Color
import kotlinx.datetime.LocalDateTime
import java.util.UUID

/**
 * Доменная модель готового маршрута.
 *
 * Все поля неизменяемые: обновление состояния выполняется через [copy].
 */
data class RouteItem(
    val uid: String = UUID.randomUUID().toString(),
    val routeName: String,
    val departureDateTime: LocalDateTime,
    val arrivalDateTime: LocalDateTime,
    val totalSeats: Int,
    val freeSeats: FreeSeats,
    val priority: RoutePriority = RoutePriority.USUAL,
    val color: Int = Color.WHITE,
    val transportType: TransportType = TransportType.MANUAL,
    val transferInfo: String? = null,
    val isSelected: Boolean = false
)
