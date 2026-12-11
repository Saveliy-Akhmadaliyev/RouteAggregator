package com.example.routeaggregator.domain.transfer

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.routeaggregator.domain.model.RouteParams
import com.example.routeaggregator.util.makeLDT
import com.example.routeaggregator.util.minus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private val timeZone = TimeZone.UTC
private val schedule = nevianskSchedule

/**
 * Описание пересадки в Невьянске для готового маршрута.
 */
fun RouteParams.getTransferInfo(time: LocalDateTime): String? = when (this) {
    RouteParams.KIROVGRAD -> null
    RouteParams.NEVIANSK_B -> {
        val bus = nevianskBusLambda(time)
        "Невьянск ${bus.departureTime} - Кировград ${bus.arrivalTime}"
    }

    RouteParams.NEVIANSK_T -> {
        val bus = nevianskTrainLambda(time)
        "Невьянск ${bus.departureTime} - Кировград ${bus.arrivalTime}"
    }
}

/**
 * Время прибытия в конечный пункт с учётом пересадки.
 */
fun RouteParams.getArrivalTime(time: LocalDateTime): LocalDateTime = when (this) {
    RouteParams.KIROVGRAD -> kirovgradLambda(time)
    RouteParams.NEVIANSK_T -> nevianskTrainLambda(time).arrivalTime.makeLDT(time)
    RouteParams.NEVIANSK_B -> nevianskBusLambda(time).arrivalTime.makeLDT(time)
}

// Автобус обычно приезжает на 20 минут раньше
private val kirovgradLambda = { time: LocalDateTime ->
    time.toInstant(timeZone)
        .minus(20.minutes)
        .toLocalDateTime(timeZone)
}

// Поезда останавливаются на вокзале: добавляем 10 минут на переход до автостанции
private val nevianskTrainLambda = { time: LocalDateTime ->
    val index = findConnectingBusIndex(time, 10.minutes)
    schedule[index]
}

// Автобусы останавливаются на выезде из города: пересадка быстрее на 20 минут
private val nevianskBusLambda = { time: LocalDateTime ->
    val index = findConnectingBusIndex(time, (-20).minutes)
    schedule[index]
}

@RequiresApi(Build.VERSION_CODES.O)
private fun findConnectingBusIndex(arrivalDateTime: LocalDateTime, timeAdjustment: Duration): Int {
    val readyInstant = arrivalDateTime.toInstant(timeZone).plus(timeAdjustment)
    val readyDateTime = readyInstant.toLocalDateTime(timeZone)

    val isTodayWeekend = readyDateTime.dayOfWeek == DayOfWeek.SATURDAY ||
        readyDateTime.dayOfWeek == DayOfWeek.SUNDAY

    val todayBusIndex = schedule.indexOfFirst { bus ->
        val workToday = bus.isWorkingAtWeekend || !isTodayWeekend
        workToday && bus.departureTime >= readyDateTime.time
    }

    if (todayBusIndex != -1) {
        return todayBusIndex
    }

    // Если в этот день рейсов больше нет — берём первый рейс следующего дня
    val tomorrowDate = readyDateTime.date.plus(1, DateTimeUnit.DAY)
    val isTomorrowWeekend = tomorrowDate.dayOfWeek == DayOfWeek.SATURDAY ||
        tomorrowDate.dayOfWeek == DayOfWeek.SUNDAY

    return schedule.indexOfFirst { bus ->
        bus.isWorkingAtWeekend || !isTomorrowWeekend
    }
}
