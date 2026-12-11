package com.example.routeaggregator.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * Результат разбора расписания одного направления.
 */
@Serializable
data class ParsedSchedule(
    val fromCity: String,
    val toCity: RouteParams,
    val targetDate: LocalDate,
    val parseTimestamp: Long,
    val trips: List<BusTrip>
)
