package com.example.routeaggregator.data.local.room

import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.domain.model.TransportType
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Круговой тест маппера [RouteEntity] ↔ [RouteItem] и безопасность разбора.
 */
class RouteEntityMapperTest {

    private fun sample(transportType: TransportType, transferInfo: String? = null): RouteItem =
        RouteItem(
            uid = "uid-$transportType",
            routeName = "Екатеринбург → Кировград",
            departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
            arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
            totalSeats = 45,
            freeSeats = FreeSeats("12"),
            priority = RoutePriority.HIGH,
            color = 0xFF2196F3.toInt(),
            transportType = transportType,
            transferInfo = transferInfo,
            isSelected = true
        )

    @Test
    fun roundTrip_forAllTransportTypes() {
        TransportType.entries.forEach { type ->
            val item = sample(type)
            assertEquals("Тип $type", item, item.toEntity().toDomain())
        }
    }

    @Test
    fun roundTrip_preservesAllFields() {
        val item = sample(TransportType.FINIST, transferInfo = "Невьянск 11:00 - Кировград 11:50")
        assertEquals(item, item.toEntity().toDomain())
    }

    @Test
    fun roundTrip_nullTransferInfo() {
        val item = sample(TransportType.DIRECT_BUS, transferInfo = null)
        assertEquals(item, item.toEntity().toDomain())
    }

    @Test
    fun toDomain_unknownPriority_fallsBackToUsual() {
        val entity = sample(TransportType.MANUAL).toEntity().copy(priority = "НЕИЗВЕСТНО")
        assertEquals(RoutePriority.USUAL, entity.toDomain()?.priority)
    }

    @Test
    fun toDomain_brokenDateTime_returnsNull() {
        val entity = sample(TransportType.MANUAL).toEntity().copy(departureDateTime = "не дата")
        assertNull(entity.toDomain())
    }
}
