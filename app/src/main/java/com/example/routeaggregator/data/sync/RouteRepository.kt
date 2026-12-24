package com.example.routeaggregator.data.sync

import com.example.routeaggregator.data.local.RouteLocalDataSource
import com.example.routeaggregator.data.remote.RouteRemoteDataSource
import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate

/**
 * Единая точка доступа к маршрутам.
 *
 * Источник правды — локальный кэш [RouteLocalDataSource]; список маршрутов лежит в
 * [MutableStateFlow] и отдаётся наружу потоком [observeRoutes]. Команды правок сначала
 * меняют кэш, затем публикуют обновление и только потом обращаются к сети-заглушке.
 * Загрузка расписания идёт через [RouteSyncService] и тоже завершается записью в кэш.
 */
class RouteRepository(
    private val local: RouteLocalDataSource,
    private val remote: RouteRemoteDataSource,
    private val syncService: RouteSyncService
) {
    private val mutex = Mutex()

    // `null`, пока кэш не прочитан с диска: поток не эмитит пустой список заранее,
    // поэтому экран отличает «ещё не загружено» от «загружено пусто».
    private val _routes = MutableStateFlow<List<RouteItem>?>(null)

    /** Поток маршрутов — подписчик получает обновления при любой правке. */
    fun observeRoutes(): Flow<List<RouteItem>> = _routes.filterNotNull()

    /** Разовое чтение одного маршрута по uid (без подписки на поток). */
    suspend fun getRoute(uid: String): RouteItem? = local.get(uid)

    /** Читает кэш с диска и публикует список в поток. */
    suspend fun load(): List<RouteItem> = mutex.withLock {
        val items = local.loadAll()
        _routes.value = items
        items
    }

    /** Сохраняет маршрут: кэш → поток → сеть-заглушка. */
    suspend fun save(item: RouteItem) = mutex.withLock {
        local.save(item)
        _routes.value = local.loadAll()
        remote.push(item)
    }

    /** Удаляет маршрут по uid: кэш → поток → сеть-заглушка. */
    suspend fun delete(uid: String) = mutex.withLock {
        local.delete(uid)
        _routes.value = local.loadAll()
        remote.remove(uid)
    }

    /**
     * Синхронизирует расписание с реальными источниками и публикует обновление.
     *
     * Свежие маршруты сливаются с уже сохранёнными по uid, а не перезаписывают их:
     * ручные маршруты и маршруты упавшего источника остаются в списке.
     */
    suspend fun refresh(date: LocalDate): List<RouteItem> = mutex.withLock {
        val existing = local.loadAll()
        val fresh = syncService.sync(date, existing)
        val merged = mergeByUid(existing, fresh)
        local.saveAll(merged)
        _routes.value = merged
        merged
    }

    /** Заменяет/добавляет свежие маршруты, сохраняя всё, чего нет в свежем списке. */
    private fun mergeByUid(existing: List<RouteItem>, fresh: List<RouteItem>): List<RouteItem> {
        val byUid = LinkedHashMap<String, RouteItem>()
        existing.forEach { byUid[it.uid] = it }
        fresh.forEach { byUid[it.uid] = it }
        return byUid.values.toList()
    }
}
