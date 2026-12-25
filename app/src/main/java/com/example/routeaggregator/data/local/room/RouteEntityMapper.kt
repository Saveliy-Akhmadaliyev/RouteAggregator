package com.example.routeaggregator.data.local.room

import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.domain.model.TransportType
import kotlinx.datetime.LocalDateTime

/**
 * Преобразование «сущность Room ↔ доменная модель».
 *
 * Разбор не падает на битых данных: неизвестные значения enum заменяются на
 * безопасные по умолчанию, повреждённые даты дают `null` (вызывающий код
 * отбрасывает такие строки через `mapNotNull`).
 */
fun RouteEntity.toDomain(): RouteItem? {
    return try {
        RouteItem(
            uid = uid,
            routeName = routeName,
            departureDateTime = LocalDateTime.parse(departureDateTime),
            arrivalDateTime = LocalDateTime.parse(arrivalDateTime),
            totalSeats = totalSeats,
            freeSeats = FreeSeats(freeSeats),
            priority = runCatching { RoutePriority.valueOf(priority) }
                .getOrDefault(RoutePriority.USUAL),
            color = color,
            transportType = runCatching { TransportType.valueOf(transportType) }
                .getOrDefault(TransportType.MANUAL),
            transferInfo = transferInfo,
            isSelected = isSelected
        )
    } catch (e: Exception) {
        null
    }
}

/** Упаковывает доменную модель в сущность Room. */
fun RouteItem.toEntity(): RouteEntity = RouteEntity(
    uid = uid,
    routeName = routeName,
    departureDateTime = departureDateTime.toString(),
    arrivalDateTime = arrivalDateTime.toString(),
    totalSeats = totalSeats,
    freeSeats = freeSeats.raw,
    priority = priority.name,
    color = color,
    transportType = transportType.name,
    transferInfo = transferInfo,
    isSelected = isSelected
)
