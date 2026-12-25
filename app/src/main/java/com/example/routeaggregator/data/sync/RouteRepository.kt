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
import org.slf4j.LoggerFactory

/**
 * Единая точка доступа к маршрутам.
 *
 * Сервер — источник правды для списка: при старте список читается с бэкенда через
 * [RouteRemoteDataSource.load] и кладётся в локальный кэш [RouteLocalDataSource].
 * Правки сначала меняют кэш и публикуют обновление в [MutableStateFlow], затем уходят
 * в сеть ([RouteRemoteDataSource.push]/[remove]); при недоступности сети ошибка
 * логируется, и правка остаётся локальной до следующей успешной загрузки.
 * Загрузка расписания идёт через [RouteSyncService] и тоже завершается записью в кэш.
 */
class RouteRepository(
    private val local: RouteLocalDataSource,
    private val remote: RouteRemoteDataSource,
    private val syncService: RouteSyncService
) {
    private val log = LoggerFactory.getLogger(RouteRepository::class.java)

    private val mutex = Mutex()

    // `null`, пока кэш не прочитан с диска: поток не эмитит пустой список заранее,
    // поэтому экран отличает «ещё не загружено» от «загружено пусто».
    private val _routes = MutableStateFlow<List<RouteItem>?>(null)

    /** Поток маршрутов — подписчик получает обновления при любой правке. */
    fun observeRoutes(): Flow<List<RouteItem>> = _routes.filterNotNull()

    /** Разовое чтение одного маршрута по uid (без подписки на поток). */
    suspend fun getRoute(uid: String): RouteItem? = local.get(uid)

    /** Читает список с сервера и публикует его в поток; при ошибке — локальный кэш. */
    suspend fun load(): List<RouteItem> = mutex.withLock {
        val items = try {
            val remoteItems = remote.load()
            local.saveAll(remoteItems)
            remoteItems
        } catch (e: Exception) {
            log.warn("Не удалось загрузить маршруты с сервера, беру локальный кэш: {}", e.message)
            local.loadAll()
        }
        _routes.value = items
        items
    }

    /** Сохраняет маршрут: кэш → поток → сеть. */
    suspend fun save(item: RouteItem) = mutex.withLock {
        local.save(item)
        _routes.value = local.loadAll()
        try {
            remote.push(item)
        } catch (e: Exception) {
            log.warn("Не удалось сохранить маршрут на сервере: {}", e.message)
        }
    }

    /** Удаляет маршрут по uid: кэш → поток → сеть. */
    suspend fun delete(uid: String) = mutex.withLock {
        local.delete(uid)
        _routes.value = local.loadAll()
        try {
            remote.remove(uid)
        } catch (e: Exception) {
            log.warn("Не удалось удалить маршрут на сервере: {}", e.message)
        }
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
        try {
            remote.sync(merged)
        } catch (e: Exception) {
            log.warn("Не удалось синхронизировать список с сервером: {}", e.message)
        }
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
