package com.example.routeaggregator.domain.model

/**
 * Направления, между которыми строятся маршруты.
 */
enum class RouteParams(val text: String) {
    KIROVGRAD("Кировград"),
    NEVIANSK_B("Невьянск Автобус"),
    NEVIANSK_T("Невьянск Поезд")
}
