package com.example.routeaggregator.data.sync

import android.content.Context
import com.example.routeaggregator.data.local.RouteStorage
import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * Единая точка доступа к маршрутам: чтение с диска, синхронизация и правки.
 *
 * Владеет единственным экземпляром [RouteStorage], чтобы пользовательские
 * пометки (история, цвет, приоритет) не терялись между загрузками.
 */
class RouteRepository(context: Context) {
    private val storage = RouteStorage(context)
    private val syncService = RouteSyncService(context)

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
