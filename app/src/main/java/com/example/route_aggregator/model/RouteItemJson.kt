package com.example.route_aggregator.model

import android.graphics.Color
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.InternalSerializationApi
import org.json.JSONObject
import java.time.LocalTime

// Константы для ключей JSON, чтобы избежать опечаток при чтении и записи
private const val KEY_UID = "uid"
private const val KEY_ROUTE_NAME = "routeName"
private const val KEY_DEPARTURE_TIME = "departureTime"
private const val KEY_ARRIVAL_TIME = "arrivalTime"
private const val KEY_TOTAL_SEATS = "totalSeats"
private const val KEY_FREE_SEATS = "freeSeats"
private const val KEY_PRIORITY = "priority"
private const val KEY_COLOR = "color"
private const val KEY_TRANSFER_INFO = "transferInfo"
private const val KEY_IS_SELECTED = "isSelected"

/**
 * Вычислимое свойство-расширение для упаковки RouteItem в JSONObject.
 */
@OptIn(InternalSerializationApi::class)
val RouteItem.json: JSONObject
    get() = JSONObject().apply {
        put(KEY_UID, uid)
        put(KEY_ROUTE_NAME, routeName)
        put(KEY_DEPARTURE_TIME, departureDateTime)
        put(KEY_ARRIVAL_TIME, arrivalDateTime)
        put(KEY_TOTAL_SEATS, totalSeats)
        // Value class сохраняем как обычную строку (примитив)
        put(KEY_FREE_SEATS, freeSeats.raw)
        put(KEY_IS_SELECTED, isSelected)

        // Записываем приоритет только если он отличается от обычного (USUAL)
        if (priority != RoutePriority.USUAL) {
            put(KEY_PRIORITY, priority.name)
        }

        // Записываем цвет только если он не белый (Color.WHITE)
        if (color != Color.WHITE) {
            put(KEY_COLOR, color)
        }

        // Необязательное поле пишем только если оно задано
        if (transferInfo != null) {
            put(KEY_TRANSFER_INFO, transferInfo)
        }
    }

/**
 * Функция верхнего уровня для безопасного разбора JSONObject в RouteItem.
 * Возвращает null, если JSON повреждён или отсутствуют обязательные поля.
 */
@OptIn(InternalSerializationApi::class)
fun parseRouteItem(json: JSONObject): RouteItem? {
    return try {
        // Проверяем наличие и непустоту всех обязательных строковых полей
        val uid = json.optString(KEY_UID).takeIf { it.isNotEmpty() } ?: return null
        val routeName = json.optString(KEY_ROUTE_NAME).takeIf { it.isNotEmpty() } ?: return null
        val departureDataTime = json.optString(KEY_DEPARTURE_TIME).takeIf { it.isNotEmpty() } ?: return null
        val arrivalDataTime = json.optString(KEY_ARRIVAL_TIME).takeIf { it.isNotEmpty() } ?: return null
        val freeSeatsRaw = json.optString(KEY_FREE_SEATS).takeIf { it.isNotEmpty() } ?: return null

        // Проверяем обязательное числовое поле totalSeats
        if (!json.has(KEY_TOTAL_SEATS)) return null
        val totalSeats = json.getInt(KEY_TOTAL_SEATS)

        // Читаем приоритет: если ключа нет или значение неизвестно — ставим USUAL
        val priorityName = json.optString(KEY_PRIORITY)
        val priority = if (priorityName.isNotEmpty()) {
            runCatching { RoutePriority.valueOf(priorityName) }.getOrDefault(RoutePriority.USUAL)
        } else {
            RoutePriority.USUAL
        }

        // Читаем цвет: если ключа нет — ставим Color.WHITE по умолчанию
        val color = if (json.has(KEY_COLOR)) {
            json.optInt(KEY_COLOR, Color.WHITE)
        } else {
            Color.WHITE
        }

        // Читаем необязательную заметку о пересадке
        val transferInfo = if (json.has(KEY_TRANSFER_INFO) && !json.isNull(KEY_TRANSFER_INFO)) {
            json.optString(KEY_TRANSFER_INFO).takeIf { it.isNotEmpty() }
        } else {
            null
        }

        // Читаем флаг выбора (по умолчанию false)
        val isSelected = json.optBoolean(KEY_IS_SELECTED, false)

        RouteItem(
            uid = uid,
            routeName = routeName,
            departureDateTime = LocalDateTime.parse(departureDataTime),
            arrivalDateTime = LocalDateTime.parse(arrivalDataTime),
            totalSeats = totalSeats,
            freeSeats = FreeSeats(freeSeatsRaw),
            priority = priority,
            color = color,
            transferInfo = transferInfo,
            isSelected = isSelected
        )
    } catch (e: Exception) {
        // Если возникла любая ошибка типов или парсинга — не роняем приложение
        null
    }
}