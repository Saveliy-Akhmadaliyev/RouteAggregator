package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.data.sync.RouteRepository
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.util.toLocalDateTime

/**
 * Реализация [RouteEffectHandler] поверх [RouteRepository].
 *
 * Получает [RouteRepository] через конструктор, а результат возвращает новым
 * действием — состояние сам не трогает. Чтение и запись данных не живут ни в
 * представлении, ни в [reduce].
 */
class RouteRepositoryEffectHandler(
    private val repository: RouteRepository
) : RouteEffectHandler {

    override suspend fun load(): RouteListAction =
        RouteListAction.Loaded(repository.load())

    override suspend fun sync(requestId: Long, dateMillis: Long): RouteListAction = try {
        RouteListAction.Synced(
            requestId = requestId,
            routes = repository.sync(dateMillis.toLocalDateTime().date)
        )
    } catch (e: Exception) {
        RouteListAction.SyncFailed(
            requestId = requestId,
            message = e.message ?: "Не удалось загрузить маршруты"
        )
    }

    override suspend fun save(item: RouteItem): RouteListAction =
        RouteListAction.Saved(repository.save(item))

    override suspend fun remove(uid: String): RouteListAction =
        RouteListAction.Removed(repository.remove(uid))
}
