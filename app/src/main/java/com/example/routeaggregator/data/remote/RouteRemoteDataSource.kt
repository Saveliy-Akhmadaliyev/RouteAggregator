package com.example.routeaggregator.data.remote

import com.example.routeaggregator.domain.model.RouteItem

/**
 * Контракт сетевого источника данных (заглушка бэкенда).
 *
 * В приложении пока нет сервера для правок маршрутов, поэтому создание/удаление
 * оформлено как заглушка: реализация пишет в лог и имитирует задержку сети.
 * Загрузка расписания остаётся реальной и идёт через [com.example.routeaggregator.data.sync.RouteSyncService].
 */
interface RouteRemoteDataSource {
    /** Отправляет маршрут на «сервер» (создание или обновление). */
    suspend fun push(item: RouteItem)

    /** Удаляет маршрут на «сервере» по uid. */
    suspend fun remove(uid: String)
}
