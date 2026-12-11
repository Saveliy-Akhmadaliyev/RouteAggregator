package com.example.routeaggregator.util

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atDate
import kotlinx.datetime.plus
import kotlin.time.Duration

private const val NANOS_PER_DAY = 24L * 60 * 60 * 1_000_000_000

/**
 * Прибавляет длительность к времени суток с переходом через полночь.
 */
fun LocalTime.plus(duration: Duration): LocalTime {
    val newNanos = Math.floorMod(toNanosecondOfDay() + duration.inWholeNanoseconds, NANOS_PER_DAY)
    return LocalTime.fromNanosecondOfDay(newNanos)
}

/**
 * Вычитает длительность из времени суток с переходом через полночь.
 */
fun LocalTime.minus(duration: Duration): LocalTime {
    val newNanos = Math.floorMod(toNanosecondOfDay() - duration.inWholeNanoseconds, NANOS_PER_DAY)
    return LocalTime.fromNanosecondOfDay(newNanos)
}

/**
 * Привязывает время к дате, при необходимости перенося его на следующий день.
 */
fun LocalTime.makeLDT(time: LocalDateTime): LocalDateTime {
    return if (this < time.time) {
        this.atDate(time.date.plus(1, DateTimeUnit.DAY))
    } else {
        this.atDate(time.date)
    }
}
