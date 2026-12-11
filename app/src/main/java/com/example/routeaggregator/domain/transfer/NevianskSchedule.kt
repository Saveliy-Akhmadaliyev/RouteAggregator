package com.example.routeaggregator.domain.transfer

import com.example.routeaggregator.domain.model.NevianskBusSchedule
import kotlinx.datetime.LocalTime

/**
 * Расписание пригородных автобусов Невьянск — Кировград.
 */
val nevianskSchedule: List<NevianskBusSchedule> = listOf(
    NevianskBusSchedule(LocalTime(7, 0), isWorkingAtWeekend = false),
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
