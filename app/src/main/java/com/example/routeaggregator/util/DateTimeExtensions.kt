package com.example.routeaggregator.util

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atDate
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.ExperimentalTime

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

/**
 * Форматирует миллисекунды эпохи в дату вида «17.12.2026» в текущем часовом поясе.
 */
@OptIn(ExperimentalTime::class)
fun Long.toDisplayDate(): String {
    val date = Instant.fromEpochMilliseconds(this)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
    return "${date.dayOfMonth}.${date.monthNumber}.${date.year}"
}

/**
 * Преобразует локальное дату-время в миллисекунды эпохи в заданном часовом поясе.
 */
fun LocalDateTime.toEpochMillis(
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): Long = toInstant(timeZone).toEpochMilliseconds()

/**
 * Преобразует миллисекунды эпохи в локальное дату-время в заданном часовом поясе.
 */
@OptIn(ExperimentalTime::class)
fun Long.toLocalDateTime(
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): LocalDateTime = Instant.fromEpochMilliseconds(this).toLocalDateTime(timeZone)

/**
 * Форматирует время в вид «07:00».
 */
fun LocalDateTime.toDisplayTime(): String {
    val h = hour.toString().padStart(2, '0')
    val m = minute.toString().padStart(2, '0')
    return "$h:$m"
}

/**
 * Форматирует дату и время в вид «17.12.2026 07:00».
 */
fun LocalDateTime.toDisplayDateTime(): String =
    "${date.dayOfMonth}.${date.monthNumber}.${date.year} ${toDisplayTime()}"
