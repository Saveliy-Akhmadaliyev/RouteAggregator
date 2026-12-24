package com.example.routeaggregator.data.remote

import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.coroutines.delay
import org.slf4j.LoggerFactory

/**
 * Заглушка бэкенда: имитирует сетевые операции над маршрутами.
 *
 * Ничего не отправляет по-настоящему — только пишет в лог и ждёт [networkDelayMillis],
 * чтобы сеть не отличалась по поведению от реальной. Реального сервера для правок
 * в проекте нет, поэтому все операции здесь — «успешные».
 */
class LoggingRouteRemoteDataSource(
    private val networkDelayMillis: Long = 300L
) : RouteRemoteDataSource {

    private val log = LoggerFactory.getLogger(LoggingRouteRemoteDataSource::class.java)

    override suspend fun push(item: RouteItem) {
        delay(networkDelayMillis)
        log.info("Отправляем маршрут на сервер: {}", item.uid)
    }

    override suspend fun remove(uid: String) {
        delay(networkDelayMillis)
        log.info("Удаляем маршрут на сервере: {}", uid)
    }
}
