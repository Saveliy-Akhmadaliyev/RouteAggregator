package com.example.routeaggregator.data.remote.todo

import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.serialization.json
import com.example.routeaggregator.domain.serialization.parseRouteItem
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.util.UUID

private val jsonParser = Json { ignoreUnknownKeys = true }

/**
 * Безопасно разбирает тело `GET /objects`. Битый JSON → null.
 */
fun parseObjectsResponse(body: String): ObjectsResponse? = runCatching {
    jsonParser.decodeFromString(ObjectsResponse.serializer(), body)
}.getOrNull()

/**
 * Безопасно разбирает тело `POST/PUT/DELETE /objects`. Битый JSON → null.
 */
fun parseObjectResponse(body: String): ObjectResponse? = runCatching {
    jsonParser.decodeFromString(ObjectResponse.serializer(), body)
}.getOrNull()

/**
 * Извлекает текст ошибки из тела `{ "errors": [...] }`. Нет массива → null.
 */
fun parseErrorBody(body: String): String? = runCatching {
    jsonParser.decodeFromString(ErrorResponse.serializer(), body)
        .errors
        .takeIf { it.isNotEmpty() }
        ?.joinToString("; ")
}.getOrNull()

/**
 * Сериализует сетевой объект в JSON-строку для тела запроса.
 */
fun encodeStorageObject(obj: StorageObject): String =
    jsonParser.encodeToString(StorageObject.serializer(), obj)

/**
 * Превращает доменный `uid` в стабильный UUID-ключ бэкенда.
 *
 * Ручные маршруты уже имеют uid в формате UUID — он используется как есть.
 * Синхронизированные маршруты имеют детерминированный uid вида
 * `"KIROVGRAD|Автобус|2026-12-20T07:00"`; из него выводится детерминированный
 * UUID (v3), одинаковый на всех устройствах, поэтому повторная синхронизация
 * не создаёт дублей.
 */
fun String.toBackendId(): String {
    val parsed = runCatching { UUID.fromString(this) }.getOrNull()
    return if (parsed != null) {
        parsed.toString()
    } else {
        UUID.nameUUIDFromBytes(toByteArray()).toString()
    }
}

/**
 * Упаковывает [RouteItem] в сетевой [StorageObject].
 *
 * `payload` — JSON доменной модели (из [RouteItem.json]), `id` — стабильный UUID.
 * [existingCreatedAt] сохраняет серверное время создания при обновлении; для
 * нового объекта обе метки времени равны текущему моменту.
 */
fun RouteItem.toStorageObject(
    deviceId: String,
    existingCreatedAt: Long? = null,
): StorageObject {
    val nowSeconds = System.currentTimeMillis() / 1000
    return StorageObject(
        id = uid.toBackendId(),
        payload = jsonParser.parseToJsonElement(json.toString()),
        createdAt = existingCreatedAt ?: nowSeconds,
        changedAt = nowSeconds,
        lastUpdatedBy = deviceId,
    )
}

/**
 * Достаёт [RouteItem] из `payload` сетевого объекта. Битый payload → null.
 */
fun StorageObject.toRouteItem(): RouteItem? = runCatching {
    parseRouteItem(JSONObject(payload.toString()))
}.getOrNull()
