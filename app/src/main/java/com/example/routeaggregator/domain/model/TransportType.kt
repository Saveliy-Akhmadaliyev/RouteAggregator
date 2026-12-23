package com.example.routeaggregator.domain.model

/**
 * Вид транспорта, которым выполняется маршрут.
 *
 * Нужен, чтобы назначать каждому виду транспорта свой цвет по умолчанию и
 * применять разные пороги «мало билетов» для автобуса и электрички.
 */
enum class TransportType {
    /** Прямой автобус до Кировграда. */
    DIRECT_BUS,

    /** Автобус с пересадкой через Невьянск. */
    TRANSIT_BUS,

    /** Скоростной поезд «Финист». */
    FINIST,

    /** Обычная пригородная электричка. */
    ELECTRIC,

    /** Маршрут, созданный пользователем вручную через «+» (без авто-цвета). */
    MANUAL
}

/**
 * Цвет вида транспорта по умолчанию (ARGB-литерал `Int`, без Android-классов).
 *
 * Для транзитного автобуса «Южный» получает тёмно-зелёный вместо обычного
 * зелёного. Ручной маршрут и электричка — белый (авто-цвета нет).
 */
fun TransportType.defaultColor(routeName: String): Int = when (this) {
    TransportType.DIRECT_BUS -> 0xFF2196F3.toInt()               // синий
    TransportType.TRANSIT_BUS -> if (routeName.contains("Южный", ignoreCase = true)) {
        0xFF2E7D32.toInt()                                       // тёмно-зелёный
    } else {
        0xFF4CAF50.toInt()                                       // зелёный
    }
    TransportType.FINIST -> 0xFFEF5350.toInt()                   // красный
    TransportType.ELECTRIC -> 0xFFFFFFFF.toInt()                 // белый
    TransportType.MANUAL -> 0xFFFFFFFF.toInt()                   // без авто-цвета
}
