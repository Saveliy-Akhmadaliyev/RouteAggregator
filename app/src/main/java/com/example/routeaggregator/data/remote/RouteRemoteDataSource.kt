package com.example.routeaggregator.data.remote

import com.example.routeaggregator.domain.model.RouteItem

/**
 * Контракт сетевого источника данных.
 *
 * Сервер — источник правды для списка маршрутов: при старте список читается через
 * [load], а каждое изменение маршрута сразу уходит в API ([push]/[remove]).
 * [sync] сверяет полный список с сервером (создание/обновление/удаление по одному).
 */
interface RouteRemoteDataSource {
    /** Загружает весь список маршрутов с сервера. */
    suspend fun load(): List<RouteItem>

    /** Отправляет маршрут на сервер (создание или обновление). */
    suspend fun push(item: RouteItem)

    /** Удаляет маршрут на сервере по uid. */
    suspend fun remove(uid: String)

    /** Приводит сервер в соответствие с полным списком [items]. */
    suspend fun sync(items: List<RouteItem>)
}
