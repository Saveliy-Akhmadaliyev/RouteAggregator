package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.RouteItem

/**
 * Контракт сервиса походов за данными для главного экрана.
 *
 * Реализация получает зависимости через конструктор. Правки (`load`/`save`/`remove`)
 * обновляют репозиторий, а обновления списка приходят на экран через поток
 * [com.example.routeaggregator.data.sync.RouteRepository.observeRoutes], поэтому эти
 * методы ничего не возвращают. Только `sync` возвращает новое действие `Synced`/`SyncFailed`,
 * чтобы остановить спиннер и защититься от гонки через `inFlightSyncId`.
 */
interface RouteEffectHandler {
    suspend fun load()
    suspend fun sync(requestId: Long, dateMillis: Long): RouteListAction
    suspend fun save(item: RouteItem)
    suspend fun remove(uid: String)
}
