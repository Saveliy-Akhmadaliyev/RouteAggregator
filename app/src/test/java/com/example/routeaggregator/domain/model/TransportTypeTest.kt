package com.example.routeaggregator.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Тест авто-цветов видов транспорта: все ветки [defaultColor], включая «Южный».
 */
class TransportTypeTest {

    @Test
    fun directBus_isBlue() {
        assertEquals(0xFF2196F3.toInt(), TransportType.DIRECT_BUS.defaultColor("Автобус"))
    }

    @Test
    fun transitBus_isGreen() {
        assertEquals(0xFF4CAF50.toInt(), TransportType.TRANSIT_BUS.defaultColor("Автобус через Невьянск"))
    }

    @Test
    fun transitBusWithYuzhny_isDarkGreen() {
        assertEquals(0xFF2E7D32.toInt(), TransportType.TRANSIT_BUS.defaultColor("Южный автобус"))
    }

    @Test
    fun transitBusWithYuzhny_ignoresCase() {
        assertEquals(0xFF2E7D32.toInt(), TransportType.TRANSIT_BUS.defaultColor("южный"))
    }

    @Test
    fun finist_isRed() {
        assertEquals(0xFFEF5350.toInt(), TransportType.FINIST.defaultColor("Финист"))
    }

    @Test
    fun electric_isWhite() {
        assertEquals(0xFFFFFFFF.toInt(), TransportType.ELECTRIC.defaultColor("Электричка"))
    }

    @Test
    fun manual_isWhite() {
        assertEquals(0xFFFFFFFF.toInt(), TransportType.MANUAL.defaultColor("Мой маршрут"))
    }
}
