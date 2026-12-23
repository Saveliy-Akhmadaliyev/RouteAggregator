package com.example.routeaggregator.data.sync

import com.example.routeaggregator.data.local.RouteStorage
import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * Единая точка доступа к маршрутам: чтение с диска, синхронизация и правки.
 *
 * Получает [RouteStorage] и [RouteSyncService] через конструктор — зависимости
 * создаёт контейнер, а не сам класс.
 */
class RouteRepository(
    private val storage: RouteStorage,
    private val syncService: RouteSyncService
) {
    suspend fun load(): List<RouteItem> = withContext(Dispatchers.IO) {
        storage.loadFromFile()
        storage.items
    }

    suspend fun sync(date: LocalDate): List<RouteItem> =
        syncService.sync(date, storage)

    suspend fun save(item: RouteItem): List<RouteItem> = withContext(Dispatchers.IO) {
        storage.add(item)
        storage.saveToFile()
        storage.items
    }

    suspend fun remove(uid: String): List<RouteItem> = withContext(Dispatchers.IO) {
        storage.remove(uid)
        storage.saveToFile()
        storage.items
    }
}
