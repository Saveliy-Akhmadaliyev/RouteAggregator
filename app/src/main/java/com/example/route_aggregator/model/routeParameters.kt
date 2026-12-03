package com.example.route_aggregator.model

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.route_aggregator.extensions.makeLDT
import com.example.route_aggregator.extensions.minus
import com.example.route_aggregator.extensions.plus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.time.LocalTime
import java.util.Dictionary
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

enum class RouteParams {
    KIROVGRAD {
        override val text = "Кировград"
    },
    NEVIANSK_B {
        override val text = "Невьянск Автобус"
    },
    NEVIANSK_T {
        override val text = "Невьянск Поезд"
    };

    abstract val text: String
}

fun RouteParams.getTransferInfo(time: LocalDateTime): String? = when (this) {
    RouteParams.KIROVGRAD -> null
    RouteParams.NEVIANSK_B -> "Невьянск ${nevianskBusLambda(time).departureTime} - Кировград ${nevianskBusLambda(time).arrivalTime}"
    RouteParams.NEVIANSK_T -> "Невьянск ${nevianskTrainLambda(time).departureTime} - Кировград ${nevianskTrainLambda(time).arrivalTime}"
}

fun RouteParams.getArrivalTime(time: LocalDateTime): LocalDateTime = when (this) {
    RouteParams.KIROVGRAD -> kirovgradLambda(time)
    RouteParams.NEVIANSK_T -> nevianskTrainLambda(time).arrivalTime.makeLDT(time)
    RouteParams.NEVIANSK_B -> nevianskBusLambda(time).arrivalTime.makeLDT(time)
}

private val timeZone = TimeZone.UTC
private val schedule = nevianskSchedule

// Автобус обычно приезжает на 20 минут раньше
private val kirovgradLambda = { time: LocalDateTime ->
    time.toInstant(timeZone)
        .minus(20.minutes)
        .toLocalDateTime(timeZone)
}

// Останавливаются на вокзале, делаем запас 10 минут, чтобы было время добежать до автостанции
@RequiresApi(Build.VERSION_CODES.O)
private val nevianskTrainLambda = { time: LocalDateTime ->
    val index = findConnectingBusIndex(time, 10.minutes)

    schedule[index]
}

// Автобусы останавливаются на остановке у выезда из города, поэтому наоборот добавляем время
@RequiresApi(Build.VERSION_CODES.O)
private val nevianskBusLambda = { time: LocalDateTime ->
    val index = findConnectingBusIndex(time, (-20).minutes)

    schedule[index]
}

@RequiresApi(Build.VERSION_CODES.O)
private fun findConnectingBusIndex(arrivalDateTime: LocalDateTime, timeAdjustment: Duration): Int /*LocalDateTime */{
    val readyInstant = arrivalDateTime.toInstant(timeZone).plus(timeAdjustment)
    val readyDateTime = readyInstant.toLocalDateTime(timeZone)

    val isTodayWeekend = readyDateTime.dayOfWeek == DayOfWeek.SATURDAY || readyDateTime.dayOfWeek == DayOfWeek.SUNDAY

    val todayBusIndex = schedule.indexOfFirst { bus ->
        val workToday = bus.isWorkingAtWeekend || !isTodayWeekend
        workToday && bus.departureTime >= readyDateTime.time
    }

    if (todayBusIndex != -1) {
        return todayBusIndex
    }

    // Если в этот день рейсов больше нет
    val tomorrowDate = readyDateTime.date.plus(1, DateTimeUnit.DAY)
    val isTomorrowWeekend = tomorrowDate.dayOfWeek == DayOfWeek.SATURDAY || tomorrowDate.dayOfWeek == DayOfWeek.SUNDAY

    val tomorrowBusIndex = schedule.indexOfFirst { bus ->
        bus.isWorkingAtWeekend || !isTomorrowWeekend
    }

    return tomorrowBusIndex
}