package com.example.routeaggregator.domain.serialization

import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.domain.model.TransportType
import kotlinx.datetime.LocalDateTime
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Круговой тест [RouteItem.json] / [parseRouteItem] для нового поля
 * `transportType`, включая фолбэк-вывод типа из uid для старых файлов.
 */
class RouteItemJsonTest {

    private fun sample(transportType: TransportType): RouteItem {
        val uid = when (transportType) {
            TransportType.DIRECT_BUS -> "KIROVGRAD|Автобус|2026-12-20T07:00"
            TransportType.TRANSIT_BUS -> "NEVIANSK_B|Автобус|2026-12-20T07:00"
            TransportType.FINIST -> "NEVIANSK_T|Финист|2026-12-20T07:00"
            TransportType.ELECTRIC -> "NEVIANSK_T|Электричка|2026-12-20T07:00"
            TransportType.MANUAL -> "e1b2c3d4-5678-4abc-9def-0123456789ab"
        }
        val routeName = when (transportType) {
            TransportType.FINIST -> "Финист"
            TransportType.ELECTRIC -> "Электричка"
            else -> "Автобус"
        }
        return RouteItem(
            uid = uid,
            routeName = routeName,
            departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
            arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
            totalSeats = 45,
            freeSeats = FreeSeats("12"),
            priority = RoutePriority.HIGH,
            color = 0xFF2196F3.toInt(),
            transportType = transportType,
            transferInfo = null,
            isSelected = true
        )
    }

    @Test
    fun roundTrip_forAllTransportTypes() {
        TransportType.entries.forEach { type ->
            val item = sample(type)
            assertEquals("Тип $type", item, parseRouteItem(item.json))
        }
    }

    @Test
    fun roundTrip_preservesAllFields() {
        val item = sample(TransportType.FINIST)
        assertEquals(item, parseRouteItem(item.json))
    }

    @Test
    fun parse_missingTransportType_infersDirectBusFromUid() {
        val json = sample(TransportType.DIRECT_BUS).json
        json.remove("transportType")
        assertEquals(TransportType.DIRECT_BUS, parseRouteItem(json)?.transportType)
    }

    @Test
    fun parse_missingTransportType_infersFinistFromRouteName() {
        val json = sample(TransportType.FINIST).json
        json.remove("transportType")
        assertEquals(TransportType.FINIST, parseRouteItem(json)?.transportType)
    }

    @Test
    fun parse_missingTransportType_infersManualFromUuidUid() {
        val json = sample(TransportType.MANUAL).json
        json.remove("transportType")
        assertEquals(TransportType.MANUAL, parseRouteItem(json)?.transportType)
    }

    @Test
    fun parse_brokenJson_returnsNull() {
        assertNull(parseRouteItem(JSONObject()))
    }
}
