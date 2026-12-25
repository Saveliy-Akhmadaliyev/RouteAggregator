package com.example.routeaggregator.data.local

import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime

/**
 * Убирает просроченные маршруты (отправление прошло больше [expirationGracePeriod]
 * назад), кроме выбранных пользователем (`isSelected == true`).
 *
 * Вынесено из старого `RouteStorage`, чтобы одна и та же логика применялась и при
 * разовом чтении, и при наблюдении через [kotlinx.coroutines.flow.Flow].
 */
@OptIn(ExperimentalTime::class)
fun List<RouteItem>.withoutExpired(
    expirationGracePeriod: Duration = 15.minutes
): List<RouteItem> {
    val expirationThreshold = Clock.System.now().minus(expirationGracePeriod)
    val systemTimeZone = TimeZone.currentSystemDefault()
    return filter { route ->
        route.isSelected || route.departureDateTime.toInstant(systemTimeZone) >= expirationThreshold
    }
}
