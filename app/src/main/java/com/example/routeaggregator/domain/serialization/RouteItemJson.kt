package com.example.routeaggregator.domain.serialization

import android.graphics.Color
import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import kotlinx.datetime.LocalDateTime
import org.json.JSONObject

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
 * Упаковывает [RouteItem] в JSONObject.
 *
 * Значения по умолчанию и null-поля не записываются, чтобы уменьшить размер файла.
 */
val RouteItem.json: JSONObject
    get() = JSONObject().apply {
        put(KEY_UID, uid)
        put(KEY_ROUTE_NAME, routeName)
        put(KEY_DEPARTURE_TIME, departureDateTime.toString())
        put(KEY_ARRIVAL_TIME, arrivalDateTime.toString())
        put(KEY_TOTAL_SEATS, totalSeats)
        put(KEY_FREE_SEATS, freeSeats.raw)
        put(KEY_IS_SELECTED, isSelected)

        if (priority != RoutePriority.USUAL) {
            put(KEY_PRIORITY, priority.name)
        }

        if (color != Color.WHITE) {
            put(KEY_COLOR, color)
        }

        if (transferInfo != null) {
            put(KEY_TRANSFER_INFO, transferInfo)
        }
    }

/**
 * Безопасно разбирает JSONObject в [RouteItem].
 *
 * Возвращает null при повреждённом JSON или отсутствии обязательных полей.
 */
fun parseRouteItem(json: JSONObject): RouteItem? {
    return try {
        val uid = json.optString(KEY_UID).takeIf { it.isNotEmpty() } ?: return null
        val routeName = json.optString(KEY_ROUTE_NAME).takeIf { it.isNotEmpty() } ?: return null
        val departureDateTime = json.optString(KEY_DEPARTURE_TIME).takeIf { it.isNotEmpty() } ?: return null
        val arrivalDateTime = json.optString(KEY_ARRIVAL_TIME).takeIf { it.isNotEmpty() } ?: return null
        val freeSeatsRaw = json.optString(KEY_FREE_SEATS).takeIf { it.isNotEmpty() } ?: return null

        if (!json.has(KEY_TOTAL_SEATS)) return null
        val totalSeats = json.getInt(KEY_TOTAL_SEATS)

        val priorityName = json.optString(KEY_PRIORITY)
        val priority = if (priorityName.isNotEmpty()) {
            runCatching { RoutePriority.valueOf(priorityName) }.getOrDefault(RoutePriority.USUAL)
        } else {
            RoutePriority.USUAL
        }

        val color = if (json.has(KEY_COLOR)) {
            json.optInt(KEY_COLOR, Color.WHITE)
        } else {
            Color.WHITE
        }

        val transferInfo = if (json.has(KEY_TRANSFER_INFO) && !json.isNull(KEY_TRANSFER_INFO)) {
            json.optString(KEY_TRANSFER_INFO).takeIf { it.isNotEmpty() }
        } else {
            null
        }

        val isSelected = json.optBoolean(KEY_IS_SELECTED, false)

        RouteItem(
            uid = uid,
            routeName = routeName,
            departureDateTime = LocalDateTime.parse(departureDateTime),
            arrivalDateTime = LocalDateTime.parse(arrivalDateTime),
            totalSeats = totalSeats,
            freeSeats = FreeSeats(freeSeatsRaw),
            priority = priority,
            color = color,
            transferInfo = transferInfo,
            isSelected = isSelected
        )
    } catch (e: Exception) {
        null
    }
}
