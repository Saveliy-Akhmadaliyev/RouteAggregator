package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

private fun sampleRoute(uid: String) = RouteItem(
    uid = uid,
    routeName = "Екатеринбург → Кировград",
    departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
    arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
    totalSeats = 45,
    freeSeats = FreeSeats("12"),
    color = 0xFF2196F3.toInt()
)

/**
 * Задание 7: защита от гонки.
 *
 * Фейковый сервис с искусственной задержкой моделирует два запроса за данными,
 * из которых второй отвечает раньше первого. Без нумерации запросов экран
 * показал бы устаревший результат первого запроса; счётчик [RouteListState.inFlightSyncId]
 * в [reduce] отбрасывает такой ответ — и делает это в одном месте для всего экрана.
 */
class RouteListStoreRaceTest {

    /**
     * Первый запрос (requestId = 1) отвечает позже, второй (requestId = 2) — раньше.
     */
    private class SlowFirstEffectHandler : RouteEffectHandler {
        override suspend fun sync(requestId: Long, dateMillis: Long): RouteListAction {
            if (requestId == 1L) delay(120) else delay(20)
            return RouteListAction.Synced(requestId, listOf(sampleRoute("route-$requestId")))
        }

        override suspend fun load(): RouteListAction = RouteListAction.Loaded(emptyList())
        override suspend fun save(item: RouteItem): RouteListAction = RouteListAction.Saved(listOf(item))
        override suspend fun remove(uid: String): RouteListAction = RouteListAction.Removed(emptyList())
    }

    @Test
    fun staleResponse_isIgnored() = runBlocking {
        val store = RouteListStore(SlowFirstEffectHandler(), this, RouteListState())

        // Два запроса подряд; второй должен победить.
        store.dispatch(RouteListAction.DateSelected(millis = 1_700_000_000_000L))
        store.dispatch(RouteListAction.DateSelected(millis = 1_700_100_000_000L))

        // Ждём, пока оба запроса завершатся.
        delay(300)

        // Должен остаться результат второго (свежего) запроса, а не устаревший первого.
        assertEquals(listOf("route-2"), store.state.routes.map { it.uid })
    }
}
