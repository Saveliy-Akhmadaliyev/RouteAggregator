package com.example.route_aggregator.model

import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable


@InternalSerializationApi
@JvmInline
@Serializable
value class FreeSeats(val raw: String) {
    // Проверяет, является ли запись интервалом (например, "6-10")
    val isRange: Boolean
        get() = raw.contains("-")

    // Проверяет, указано ли примерное количество (например, "25+")
    val isApproximate: Boolean
        get() = raw.contains("+")

    // Проверяет, указано ли точное число (например, "11" или "0")
    val isExact: Boolean
        get() = !isRange && !isApproximate && raw.toIntOrNull() != null


    fun minSeats(): Int {
        return raw.substringBefore("-")
            .replace("+", "")
            .trim()
            .toIntOrNull() ?: 0
    }
}