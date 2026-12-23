package com.example.routeaggregator.domain.mapping

import com.example.routeaggregator.domain.model.BusTrip
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RouteParams
import com.example.routeaggregator.domain.model.TransportType
import com.example.routeaggregator.domain.transfer.getArrivalTime
import com.example.routeaggregator.domain.transfer.getTransferInfo
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

/**
 * Преобразует сырой рейс в доменный [RouteItem] с расчётом пересадки.
 *
 * [RouteItem.uid] формируется детерминированно по содержимому рейса, чтобы при
 * повторной синхронизации той же даты не создавались дубли, а существующий
 * маршрут (с пользовательскими пометками) обновлялся по тому же ключу.
 */
fun BusTrip.toRouteItem(cityParams: RouteParams, targetDate: LocalDate): RouteItem {
    val departureDateTime = targetDate.atTime(departureTime)
    val arrivalDate = if (arrivalTime < departureTime) {
        targetDate.plus(DatePeriod(days = 1))
    } else {
        targetDate
    }

    val transportType = when (cityParams) {
        RouteParams.KIROVGRAD -> TransportType.DIRECT_BUS
        RouteParams.NEVIANSK_B -> TransportType.TRANSIT_BUS
        RouteParams.NEVIANSK_T ->
            if (routeName.startsWith("Финист")) TransportType.FINIST else TransportType.ELECTRIC
    }

    return RouteItem(
        uid = "${cityParams.name}|$routeName|$departureDateTime",
        routeName = routeName,
        departureDateTime = departureDateTime,
        arrivalDateTime = cityParams.getArrivalTime(arrivalDate.atTime(arrivalTime)),
        totalSeats = totalSeats,
        freeSeats = freeSeats,
        transportType = transportType,
        transferInfo = cityParams.getTransferInfo(targetDate.atTime(arrivalTime))
    )
}
