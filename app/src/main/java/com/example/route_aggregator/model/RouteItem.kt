package com.example.route_aggregator.model

import android.graphics.Color
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimePeriod
import kotlinx.serialization.InternalSerializationApi
import java.util.UUID
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.util.Dictionary
import kotlin.time.Duration.Companion.minutes

data class RouteItem @OptIn(InternalSerializationApi::class) constructor(
    val uid: String = UUID.randomUUID().toString(),
    val routeName: String,
    val departureDateTime: LocalDateTime,
    val arrivalDateTime: LocalDateTime,
    val totalSeats: Int,
    val freeSeats: FreeSeats,
    val priority: RoutePriority = RoutePriority.USUAL,
    val color: Int = Color.WHITE,
    val transferInfo: String? = null, // Необязательное поле (пригодится для транзитных маршрутов!)
    val isSelected: Boolean = false   // Булев флаг (например, выбран пользователем)
)

// Перечисление с тремя вариантами (требование задания)
enum class RoutePriority {
    LOW,      // Неудобный / долгий
    USUAL,    // Обычный (значение по умолчанию)
    HIGH      // Удобный / приоритетный
}

// Временная функция-конвертер для простой связи BusTrip -> RouteItem
// Позже мы заменим её на полноценную прослойку с расчетом пересадок
@OptIn(InternalSerializationApi::class)
fun BusTrip.toRouteItem(cityParams: RouteParams, targetDate: LocalDate): RouteItem {

    val arrivalDate = if (this.arrivalTime < this.departureTime) {
        targetDate.plus(DatePeriod(days = 1))
    } else {
        targetDate
    }

    return RouteItem(
        routeName = this.routeName,

        departureDateTime = targetDate
            .atTime(this.departureTime),

        arrivalDateTime = cityParams.getArrivalTime(
            arrivalDate.atTime(this.arrivalTime)
        ),

        totalSeats = this.totalSeats,
        freeSeats = this.freeSeats,

        transferInfo = cityParams.getTransferInfo(targetDate.atTime(this.arrivalTime))
    )
}


