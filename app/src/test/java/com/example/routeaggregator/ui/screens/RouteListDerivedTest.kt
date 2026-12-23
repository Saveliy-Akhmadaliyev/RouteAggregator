package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

/**
 * Тест производных функций списка: длительность в дороге и
 * [displayedRoutes] (фильтрация + сортировка).
 */
class RouteListDerivedTest {

    private fun route(
        uid: String,
        departure: LocalDateTime,
        arrival: LocalDateTime
    ) = RouteItem(
        uid = uid,
        routeName = "r",
        departureDateTime = departure,
        arrivalDateTime = arrival,
        totalSeats = 45,
        freeSeats = FreeSeats("12")
    )

    private fun epochMillis(ldt: LocalDateTime): Long =
        ldt.toInstant(TimeZone.UTC).toEpochMilliseconds()

    @Test
    fun travelDuration_countsAcrossMidnight() {
        val item = route(
            "1",
            LocalDateTime(2026, 12, 20, 23, 0),
            LocalDateTime(2026, 12, 21, 1, 30)
        )
        assertEquals(150.minutes, item.travelDuration())
    }

    @Test
    fun travelDuration_sameDay() {
        val item = route(
            "1",
            LocalDateTime(2026, 12, 20, 7, 0),
            LocalDateTime(2026, 12, 20, 9, 20)
        )
        assertEquals(140.minutes, item.travelDuration())
    }

    @Test
    fun sort_none_preservesOrder() {
        val a = route("a", LocalDateTime(2026, 12, 20, 9, 0), LocalDateTime(2026, 12, 20, 10, 0))
        val b = route("b", LocalDateTime(2026, 12, 20, 7, 0), LocalDateTime(2026, 12, 20, 8, 0))
        val state = RouteListState(routes = listOf(a, b), sortMode = SortMode.NONE)
        assertEquals(listOf("a", "b"), displayedRoutes(state).map { it.uid })
    }

    @Test
    fun sort_byDeparture() {
        val a = route("a", LocalDateTime(2026, 12, 20, 9, 0), LocalDateTime(2026, 12, 20, 10, 0))
        val b = route("b", LocalDateTime(2026, 12, 20, 7, 0), LocalDateTime(2026, 12, 20, 8, 0))
        val state = RouteListState(routes = listOf(a, b), sortMode = SortMode.BY_DEPARTURE)
        assertEquals(listOf("b", "a"), displayedRoutes(state).map { it.uid })
    }

    @Test
    fun sort_byDuration() {
        val long = route("long", LocalDateTime(2026, 12, 20, 7, 0), LocalDateTime(2026, 12, 20, 12, 0))
        val short = route("short", LocalDateTime(2026, 12, 20, 8, 0), LocalDateTime(2026, 12, 20, 9, 0))
        val state = RouteListState(routes = listOf(long, short), sortMode = SortMode.BY_DURATION)
        assertEquals(listOf("short", "long"), displayedRoutes(state).map { it.uid })
    }

    @Test
    fun filter_departureFrom_keepsOnlyLater() {
        val early = route("early", LocalDateTime(2026, 12, 20, 6, 0), LocalDateTime(2026, 12, 20, 7, 0))
        val late = route("late", LocalDateTime(2026, 12, 20, 10, 0), LocalDateTime(2026, 12, 20, 11, 0))
        val threshold = epochMillis(LocalDateTime(2026, 12, 20, 8, 0))
        val state = RouteListState(routes = listOf(early, late), departureFromMillis = threshold)
        assertEquals(listOf("late"), displayedRoutes(state).map { it.uid })
    }

    @Test
    fun filter_arrivalUntil_keepsOnlyEarlier() {
        val early = route("early", LocalDateTime(2026, 12, 20, 6, 0), LocalDateTime(2026, 12, 20, 9, 0))
        val late = route("late", LocalDateTime(2026, 12, 20, 10, 0), LocalDateTime(2026, 12, 20, 15, 0))
        val threshold = epochMillis(LocalDateTime(2026, 12, 20, 12, 0))
        val state = RouteListState(routes = listOf(early, late), arrivalUntilMillis = threshold)
        assertEquals(listOf("early"), displayedRoutes(state).map { it.uid })
    }

    @Test
    fun filter_nullBounds_keepAll() {
        val a = route("a", LocalDateTime(2026, 12, 20, 6, 0), LocalDateTime(2026, 12, 20, 7, 0))
        val b = route("b", LocalDateTime(2026, 12, 20, 10, 0), LocalDateTime(2026, 12, 20, 11, 0))
        val state = RouteListState(routes = listOf(a, b))
        assertEquals(listOf("a", "b"), displayedRoutes(state).map { it.uid })
    }
}
