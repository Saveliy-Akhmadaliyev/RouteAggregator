package com.example.routeaggregator.data.local.room

import com.example.routeaggregator.data.local.RouteLocalDataSource
import com.example.routeaggregator.data.local.withoutExpired
import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Реализация локального кэша [RouteLocalDataSource] поверх Room.
 *
 * Список наблюдается через `Flow` из [RouteDao.observeAll], разовые операции —
 * suspend-функции DAO. Просроченные рейсы чистятся «лениво» (на чтении и в потоке),
 * как это делал прежний файловый `RouteStorage`.
 */
class RoomRouteLocalDataSource(
    private val dao: RouteDao
) : RouteLocalDataSource {

    override fun observeAll(): Flow<List<RouteItem>> =
        dao.observeAll().map { entities -> entities.mapNotNull { it.toDomain() }.withoutExpired() }

    override suspend fun loadAll(): List<RouteItem> =
        dao.getAll().mapNotNull { it.toDomain() }.withoutExpired()

    override suspend fun saveAll(items: List<RouteItem>) {
        dao.clear()
        dao.upsertAll(items.map { it.toEntity() })
    }

    override suspend fun get(uid: String): RouteItem? =
        dao.getById(uid)?.toDomain()

    override suspend fun save(item: RouteItem) {
        dao.upsert(item.toEntity())
    }

    override suspend fun delete(uid: String) {
        dao.deleteById(uid)
    }
}
