package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.data.sync.RouteRepository
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.util.toLocalDateTime

/**
 * Реализация [RouteEffectHandler] поверх [RouteRepository].
 *
 * Правки делегируются репозиторию, а список на экран приходит через поток
 * `observeRoutes`. Только `sync` возвращает ответ хранилища, чтобы reducer мог
 * снять спиннер и отбросить устаревший ответ по `inFlightSyncId`.
 */
class RouteRepositoryEffectHandler(
    private val repository: RouteRepository
) : RouteEffectHandler {

    override suspend fun load() {
        repository.load()
    }

    override suspend fun sync(requestId: Long, dateMillis: Long): RouteListAction = try {
        RouteListAction.Synced(
            requestId = requestId,
            routes = repository.refresh(dateMillis.toLocalDateTime().date)
        )
    } catch (e: Exception) {
        RouteListAction.SyncFailed(
            requestId = requestId,
            message = e.message ?: "Не удалось загрузить маршруты"
        )
    }

    override suspend fun save(item: RouteItem) {
        repository.save(item)
    }

    override suspend fun remove(uid: String) {
        repository.delete(uid)
    }
}
