package com.example.route_aggregator.extensions

import com.example.route_aggregator.model.nevianskSchedule
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atDate
import kotlinx.datetime.plus
import kotlin.time.Duration

private val schedule = nevianskSchedule

fun LocalTime.plus(duration: Duration): LocalTime {
    val dayNanos = 24L * 60 * 60 * 1_000_000_000
    val newNanos = (this.toNanosecondOfDay() + duration.inWholeNanoseconds).mod(dayNanos)
    return LocalTime.fromNanosecondOfDay(newNanos)
}

fun LocalTime.minus(duration: Duration): LocalTime {
    val dayNanos = 24L * 60 * 60 * 1_000_000_000
    val newNanos = (this.toNanosecondOfDay() - duration.inWholeNanoseconds).mod(dayNanos)
    return LocalTime.fromNanosecondOfDay(newNanos)
}

fun LocalTime.makeLDT(time: LocalDateTime): LocalDateTime {
    return if (this < time.time) {
        this.atDate(time.date.plus(1, DateTimeUnit.DAY))
    } else {
        this.atDate(time.date)
    }
}
