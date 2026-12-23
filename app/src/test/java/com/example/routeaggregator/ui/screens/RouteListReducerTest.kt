package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тест исполнителя действий [reduce] без Android-окружения и без реального
 * хранилища: подаём действие на известном состоянии и сверяем результат.
 */
class RouteListReducerTest {

    private fun sampleRoute(uid: String = "1") = RouteItem(
        uid = uid,
        routeName = "Екатеринбург → Кировград",
        departureDateTime = LocalDateTime(2026, 12, 20, 7, 0),
        arrivalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
        totalSeats = 45,
        freeSeats = FreeSeats("12"),
        color = 0xFF2196F3.toInt()
    )

    @Test
    fun synced_updatesRoutes_andStopsLoading() {
        val routes = listOf(sampleRoute())
        val state = RouteListState(routes = emptyList(), isLoading = true, inFlightSyncId = 1)

        val result = reduce(state, RouteListAction.Synced(requestId = 1, routes = routes))

        assertEquals(routes, result.routes)
        assertFalse(result.isLoading)
        assertTrue(result.isLoaded)
        assertNull(result.error)
    }

    @Test
    fun synced_withStaleRequestId_isIgnored() {
        val state = RouteListState(routes = emptyList(), isLoading = true, inFlightSyncId = 2)

        val result = reduce(
            state,
            RouteListAction.Synced(requestId = 1, routes = listOf(sampleRoute()))
        )

        assertEquals(emptyList<RouteItem>(), result.routes)
        assertTrue(result.isLoading)
    }

    @Test
    fun dateSelected_startsLoading_andIncrementsRequestId() {
        val state = RouteListState(inFlightSyncId = 0)

        val result = reduce(state, RouteListAction.DateSelected(millis = 1_700_000_000_000L))

        assertEquals(1_700_000_000_000L, result.selectedDateMillis)
        assertTrue(result.isLoading)
        assertEquals(1L, result.inFlightSyncId)
        assertNull(result.error)
    }

    @Test
    fun addRequested_resetsCustomColorToWhite() {
        val state = RouteListState(customColor = 0xFF2196F3.toLong())

        val result = reduce(state, RouteListAction.AddRequested)

        assertEquals(DEFAULT_COLOR_ARGB, result.customColor)
    }

    @Test
    fun sortModeSelected_updatesSortMode() {
        val state = RouteListState(sortMode = SortMode.NONE)

        val result = reduce(state, RouteListAction.SortModeSelected(SortMode.BY_DURATION))

        assertEquals(SortMode.BY_DURATION, result.sortMode)
    }

    @Test
    fun departureFromChanged_updatesFilter() {
        val state = RouteListState()

        val result = reduce(state, RouteListAction.DepartureFromChanged(1_700L))

        assertEquals(1_700L, result.departureFromMillis)
    }

    @Test
    fun departureFromChanged_clearsFilterOnNull() {
        val state = RouteListState(departureFromMillis = 1_700L)

        val result = reduce(state, RouteListAction.DepartureFromChanged(null))

        assertNull(result.departureFromMillis)
    }

    @Test
    fun arrivalUntilChanged_updatesFilter() {
        val state = RouteListState()

        val result = reduce(state, RouteListAction.ArrivalUntilChanged(2_000L))

        assertEquals(2_000L, result.arrivalUntilMillis)
    }

    @Test
    fun dateSelected_resetsFilters() {
        val state = RouteListState(departureFromMillis = 1L, arrivalUntilMillis = 2L)

        val result = reduce(state, RouteListAction.DateSelected(millis = 1_700_000_000_000L))

        assertNull(result.departureFromMillis)
        assertNull(result.arrivalUntilMillis)
    }
}
