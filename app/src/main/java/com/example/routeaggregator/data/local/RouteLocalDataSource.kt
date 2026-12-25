package com.example.routeaggregator.data.local

import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.coroutines.flow.Flow

/**
 * Контракт локального кэша маршрутов (аналог `FileStorage` из образца ToDo).
 *
 * Все операции main-safe: реализация выполняет ввод-вывод на фоновом диспетчере
 * (Room делает это сам). Просроченные рейсы чистятся при чтении и наблюдении.
 */
interface RouteLocalDataSource {
    /** Поток всего списка маршрутов — подписчик получает обновления при любой правке. */
    fun observeAll(): Flow<List<RouteItem>>

    /** Читает весь список маршрутов из кэша. */
    suspend fun loadAll(): List<RouteItem>

    /** Перезаписывает весь список маршрутов в кэше. */
    suspend fun saveAll(items: List<RouteItem>)

    /** Читает один маршрут по uid; отсутствующий — null. */
    suspend fun get(uid: String): RouteItem?

    /** Добавляет маршрут или заменяет существующий с тем же uid. */
    suspend fun save(item: RouteItem)

    /** Удаляет маршрут по uid. */
    suspend fun delete(uid: String)
}
