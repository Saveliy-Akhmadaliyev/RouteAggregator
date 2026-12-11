package com.example.routeaggregator.domain.mapping

import com.example.routeaggregator.domain.model.BusTrip
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RouteParams
import com.example.routeaggregator.domain.transfer.getArrivalTime
import com.example.routeaggregator.domain.transfer.getTransferInfo
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

/**
 * Преобразует сырой рейс в доменный [RouteItem] с расчётом пересадки.
 */
fun BusTrip.toRouteItem(cityParams: RouteParams, targetDate: LocalDate): RouteItem {
    val arrivalDate = if (arrivalTime < departureTime) {
        targetDate.plus(DatePeriod(days = 1))
    } else {
        targetDate
    }

    return RouteItem(
        routeName = routeName,
        departureDateTime = targetDate.atTime(departureTime),
        arrivalDateTime = cityParams.getArrivalTime(arrivalDate.atTime(arrivalTime)),
        totalSeats = totalSeats,
        freeSeats = freeSeats,
        transferInfo = cityParams.getTransferInfo(targetDate.atTime(arrivalTime))
    )
}
