package com.example.routeaggregator.domain.model

import com.example.routeaggregator.util.plus
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.minutes

/**
 * Один рейс пригородного автобуса Невьянск — Кировград.
 *
 * @param isWorkingAtWeekend true, если рейс выполняется в выходные дни.
 */
class NevianskBusSchedule(
    val departureTime: LocalTime,
    val isWorkingAtWeekend: Boolean = true
) {
    val arrivalTime: LocalTime = departureTime.plus(45.minutes)
}
