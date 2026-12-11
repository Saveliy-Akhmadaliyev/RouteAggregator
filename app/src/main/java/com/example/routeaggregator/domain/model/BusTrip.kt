package com.example.routeaggregator.domain.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/**
 * Сырой рейс, полученный из внешнего источника.
 */
@Serializable
data class BusTrip(
    val routeName: String,
    val departureTime: LocalTime,
    val arrivalTime: LocalTime,
    val totalSeats: Int,
    val freeSeats: FreeSeats
)
