package com.example.route_aggregator.model

import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

@InternalSerializationApi
@Serializable
data class BusTrip(
    val routeName: String,
    val departureTime: LocalTime,
    val arrivalTime: LocalTime,
    val totalSeats: Int,
    val freeSeats: FreeSeats
)

@InternalSerializationApi
@Serializable
data class ParsedSchedule(
    val fromCity: String,       // "Екатеринбург"
    val toCity: RouteParams,         // "Кировград"
    val targetDate: LocalDate,
    val parseTimestamp: Long,   // Время парсинга (System.currentTimeMillis())
    val trips: List<BusTrip>
)