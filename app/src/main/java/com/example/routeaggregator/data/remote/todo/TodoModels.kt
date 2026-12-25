package com.example.routeaggregator.data.remote.todo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Сетевые модели объектного хранилища курса (hive.mrdekk.ru/todo).
 *
 * Поле `payload` объявлено как [JsonElement] — «какой-то JSON». В объект доменной
 * модели его превращает маппер в [TodoParser], поэтому слой сети не зависит от
 * предметной области.
 */
@Serializable
data class StorageObject(
    val id: String,
    val payload: JsonElement,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("changed_at") val changedAt: Long,
    @SerialName("last_updated_by") val lastUpdatedBy: String,
)

/** Ответ `GET /objects`. */
@Serializable
data class ObjectsResponse(
    val status: String = "ok",
    val objects: List<StorageObject> = emptyList(),
    val revision: Long = 0L,
)

/** Ответ `POST /objects`, `PUT /objects/{id}` и `DELETE /objects/{id}`. */
@Serializable
data class ObjectResponse(
    val status: String = "ok",
    @SerialName("object") val item: StorageObject? = null,
    val revision: Long = 0L,
)

/** Тело ошибки: `{ "errors": ["<сообщение>"] }`. */
@Serializable
data class ErrorResponse(
    val errors: List<String> = emptyList(),
)
