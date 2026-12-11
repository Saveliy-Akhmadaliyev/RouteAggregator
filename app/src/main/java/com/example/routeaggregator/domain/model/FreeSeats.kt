package com.example.routeaggregator.domain.model

import kotlinx.serialization.Serializable

/**
 * Свободные места в том виде, в котором их отдаёт перевозчик:
 * точное число ("12"), интервал ("6-10") или примерное значение ("25+").
 */
@JvmInline
@Serializable
value class FreeSeats(val raw: String) {
    val isRange: Boolean
        get() = raw.contains("-")

    val isApproximate: Boolean
        get() = raw.contains("+")

    val isExact: Boolean
        get() = !isRange && !isApproximate && raw.toIntOrNull() != null

    fun minSeats(): Int {
        return raw.substringBefore("-")
            .replace("+", "")
            .trim()
            .toIntOrNull() ?: 0
    }
}
