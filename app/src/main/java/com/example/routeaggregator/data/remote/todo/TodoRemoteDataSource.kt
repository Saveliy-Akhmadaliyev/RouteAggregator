package com.example.routeaggregator.data.remote.todo

import com.example.routeaggregator.data.remote.RouteRemoteDataSource
import com.example.routeaggregator.domain.model.RouteItem
import org.slf4j.LoggerFactory

/**
 * Реализация [RouteRemoteDataSource] поверх объектного хранилища курса.
 *
 * Сервер — источник правды: при старте список читается через [load], а каждое
 * изменение (создание/обновление/удаление) сразу уходит в API. Клиент хранит в
 * памяти текущую `revision` и `created_at` известных серверу объектов, чтобы
 * отличать создание (POST) от обновления (PUT) и корректно выставлять заголовок
 * `X-Last-Known-Revision`.
 *
 * Все вызовы идут из [com.example.routeaggregator.data.sync.RouteRepository] под
 * его `Mutex`, поэтому отдельная синхронизация здесь не нужна.
 */
class TodoRemoteDataSource(
    private val client: TodoClient,
    private val deviceId: String,
) : RouteRemoteDataSource {

    private val log = LoggerFactory.getLogger(TodoRemoteDataSource::class.java)

    /** Текущая ревизия сервера; обновляется после каждого ответа. */
    private var revision: Long = 0L

    /** id → created_at известных серверу объектов (нужно для PUT). */
    private val knownCreatedAt = mutableMapOf<String, Long>()

    /** id объектов, которые, как известно клиенту, существуют на сервере. */
    private val knownIds = mutableSetOf<String>()

    override suspend fun load(): List<RouteItem> {
        val response = parseObjectsResponse(client.getAll())
            ?: throw TodoApiException(null, false, "Не удалось разобрать список с сервера")
        revision = response.revision
        knownCreatedAt.clear()
        knownIds.clear()

        val items = mutableListOf<RouteItem>()
        response.objects.forEach { obj ->
            knownCreatedAt[obj.id] = obj.createdAt
            knownIds.add(obj.id)
            obj.toRouteItem()?.let(items::add)
        }
        return items
    }

    override suspend fun push(item: RouteItem) {
        withRevisionRetry { rev ->
            val id = item.uid.toBackendId()
            val body = encodeStorageObject(
                item.toStorageObject(deviceId, knownCreatedAt[id])
            )
            val responseBody = if (knownIds.contains(id)) {
                client.update(id, rev, body)
            } else {
                client.create(rev, body)
            }
            applyObjectResponse(responseBody)
        }
    }

    override suspend fun remove(uid: String) {
        withRevisionRetry { rev ->
            val id = uid.toBackendId()
            applyObjectResponse(client.delete(id, rev), removedId = id)
        }
    }

    override suspend fun sync(items: List<RouteItem>) {
        // Сервер должен отражать весь список: сначала удаляем лишние объекты,
        // затем создаём/обновляем оставшиеся.
        val targetIds = items.map { it.uid.toBackendId() }.toSet()
        val toDelete = knownIds.filter { it !in targetIds }

        for (id in toDelete) {
            withRevisionRetry { rev ->
                applyObjectResponse(client.delete(id, rev), removedId = id)
            }
        }
        for (item in items) {
            push(item)
        }
    }

    /**
     * Повторяет изменяющую операцию, если сервер отверг её как несинхронизированную
     * (`400 unsynchronizedData`): перечитывает список и выполняет операцию ещё раз.
     */
    private suspend fun withRevisionRetry(block: suspend (rev: Long) -> Unit) {
        try {
            block(revision)
        } catch (e: TodoApiException) {
            if (!e.isUnsynchronized) throw e
            log.warn("Ревизия устарела, перечитываю данные и повторяю операцию")
            reloadKnownState()
            block(revision)
        }
    }

    /** Перечитывает список с сервера, обновляя ревизию и известные объекты. */
    private suspend fun reloadKnownState() {
        val response = parseObjectsResponse(client.getAll())
            ?: throw TodoApiException(null, false, "Не удалось разобрать список с сервера")
        revision = response.revision
        knownCreatedAt.clear()
        knownIds.clear()
        response.objects.forEach { obj ->
            knownCreatedAt[obj.id] = obj.createdAt
            knownIds.add(obj.id)
        }
    }

    /** Обновляет ревизию и книгу известных объектов по ответу сервера. */
    private fun applyObjectResponse(body: String, removedId: String? = null) {
        val response = parseObjectResponse(body)
            ?: throw TodoApiException(null, false, "Не удалось разобрать ответ сервера")
        revision = response.revision

        if (removedId != null) {
            knownIds.remove(removedId)
            knownCreatedAt.remove(removedId)
        } else {
            response.item?.let {
                knownIds.add(it.id)
                knownCreatedAt[it.id] = it.createdAt
            }
        }
    }
}
