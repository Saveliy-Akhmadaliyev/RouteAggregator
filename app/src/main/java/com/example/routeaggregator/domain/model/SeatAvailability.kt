package com.example.routeaggregator.domain.model

/**
 * Чистые производные признаки наличия билетов на маршруте.
 *
 * Используются только представлением (серый/красный вид карточки) и не меняют
 * состояние напрямую. Функции не зависят от Android-классов.
 */

/**
 * Билетов не осталось: карточка сереет так же, как уже отбывший рейс.
 *
 * Ручные маршруты (созданные через «+») не имеют понятия билетов, поэтому для
 * них признак всегда ложь, даже если у них `freeSeats == "0"`.
 */
fun RouteItem.isSoldOut(): Boolean =
    transportType != TransportType.MANUAL && freeSeats.minSeats() <= 0

/**
 * Осталось мало билетов — карточка подсвечивается красным.
 *
 * Порог зависит от вида транспорта: автобус — 1..5 мест, электричка — 1..50.
 * «Финист» и ручные маршруты не подсвечиваются (порог не определён).
 */
fun RouteItem.isLowSeats(): Boolean {
    val free = freeSeats.minSeats()
    return when (transportType) {
        TransportType.DIRECT_BUS, TransportType.TRANSIT_BUS -> free in 1..5
        TransportType.ELECTRIC -> free in 1..50
        TransportType.FINIST, TransportType.MANUAL -> false
    }
}
