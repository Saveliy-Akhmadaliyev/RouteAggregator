package com.example.routeaggregator.domain.model

import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тест производных признаков наличия билетов: серый при нуле мест и красный при
 * малом остатке (пороги зависят от вида транспорта).
 */
class SeatAvailabilityTest {

    private fun route(transportType: TransportType, freeSeats: String) = RouteItem(
        uid = "u",
        routeName = "r",
        departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
        arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 0),
        totalSeats = 45,
        freeSeats = FreeSeats(freeSeats),
        transportType = transportType
    )

    @Test
    fun bus_isSoldOut_whenZero() {
        assertTrue(route(TransportType.DIRECT_BUS, "0").isSoldOut())
    }

    @Test
    fun bus_notSoldOut_whenApproximate() {
        assertFalse(route(TransportType.DIRECT_BUS, "25+").isSoldOut())
    }

    @Test
    fun electric_isSoldOut_whenZero() {
        assertTrue(route(TransportType.ELECTRIC, "0").isSoldOut())
    }

    @Test
    fun manual_neverSoldOut_evenWithZero() {
        assertFalse(route(TransportType.MANUAL, "0").isSoldOut())
    }

    @Test
    fun bus_lowSeats_thresholds() {
        assertTrue(route(TransportType.DIRECT_BUS, "1").isLowSeats())
        assertTrue(route(TransportType.TRANSIT_BUS, "5").isLowSeats())
        assertFalse(route(TransportType.DIRECT_BUS, "6").isLowSeats())
        // Ноль мест — это уже серый (soldOut), а не красный (lowSeats).
        assertFalse(route(TransportType.DIRECT_BUS, "0").isLowSeats())
    }

    @Test
    fun electric_lowSeats_thresholds() {
        assertTrue(route(TransportType.ELECTRIC, "1").isLowSeats())
        assertTrue(route(TransportType.ELECTRIC, "50").isLowSeats())
        assertFalse(route(TransportType.ELECTRIC, "51").isLowSeats())
    }

    @Test
    fun finist_neverLowSeats() {
        assertFalse(route(TransportType.FINIST, "3").isLowSeats())
    }
}
