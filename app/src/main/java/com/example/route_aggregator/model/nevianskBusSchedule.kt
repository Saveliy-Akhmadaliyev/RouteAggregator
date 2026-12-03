package com.example.route_aggregator.model

import com.example.route_aggregator.extensions.plus
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class NevianskBusSchedule(
    val departureTime: LocalTime,
    val isWorkingAtWeekend: Boolean = true
) {
    val arrivalTime: LocalTime = departureTime.plus(45.minutes)
}

val nevianskSchedule = listOf<NevianskBusSchedule>(
    NevianskBusSchedule(LocalTime(7, 0), false),
    NevianskBusSchedule(LocalTime(8, 0)),
    NevianskBusSchedule(LocalTime(8, 50)),
    NevianskBusSchedule(LocalTime(9, 50)),
    NevianskBusSchedule(LocalTime(11, 0)),
    NevianskBusSchedule(LocalTime(12, 0)),
    NevianskBusSchedule(LocalTime(13, 5)),
    NevianskBusSchedule(LocalTime(14, 35)),
    NevianskBusSchedule(LocalTime(16, 0)),
    NevianskBusSchedule(LocalTime(17, 15)),
    NevianskBusSchedule(LocalTime(18, 0)),
    NevianskBusSchedule(LocalTime(20, 0))
)