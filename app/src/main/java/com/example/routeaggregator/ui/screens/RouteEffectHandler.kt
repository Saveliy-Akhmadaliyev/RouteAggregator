package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.RouteItem

/**
 * Контракт сервиса походов за данными для главного экрана.
 *
 * Реализация получает зависимости через конструктор и возвращает результат
 * новым действием. Интерфейс нужен, чтобы в тестах подменять реальный сервис
 * фейковым (например, с искусственной задержкой для проверки гонки).
 */
interface RouteEffectHandler {
    suspend fun load(): RouteListAction
    suspend fun sync(requestId: Long, dateMillis: Long): RouteListAction
    suspend fun save(item: RouteItem): RouteListAction
    suspend fun remove(uid: String): RouteListAction
}
