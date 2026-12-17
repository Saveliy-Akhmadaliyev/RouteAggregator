package com.example.routeaggregator.data.sync

import android.content.Context
import com.example.routeaggregator.data.local.RouteStorage
import com.example.routeaggregator.data.remote.etraffic.ETrafficClient
import com.example.routeaggregator.data.remote.etraffic.parseDirectTrips
import com.example.routeaggregator.data.remote.svrpk.SvrpkClient
import com.example.routeaggregator.domain.mapping.toRouteItem
import com.example.routeaggregator.domain.model.ParsedSchedule
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RouteParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * Собирает маршруты из всех источников, преобразует их в доменную модель
 * и сохраняет в локальное хранилище.
 */
class RouteSyncService(private val context: Context) {

    suspend fun sync(targetDate: LocalDate, storage: RouteStorage): List<RouteItem> = withContext(Dispatchers.IO) {
        val trainRoutes = loadTrainRoutes(targetDate)
        val kirovgradRoutes = loadBusRoutes(
            targetDate = targetDate,
            destinationId = KIROVGRAD_ID,
            destination = RouteParams.KIROVGRAD
        )
        val nevianskRoutes = loadBusRoutes(
            targetDate = targetDate,
            destinationId = NEVIANSK_ID,
            destination = RouteParams.NEVIANSK_B
        )

        // При повторной загрузке сохраняем пользовательские пометки
        // (историю, цвет, приоритет) для уже существующих маршрутов.
        val existingItems = storage.items
        (kirovgradRoutes + trainRoutes + nevianskRoutes).forEach { fresh ->
            val existing = existingItems.firstOrNull { it.uid == fresh.uid }
            storage.add(
                if (existing == null) fresh
                else fresh.copy(
                    isSelected = existing.isSelected,
                    color = existing.color,
                    priority = existing.priority
                )
            )
        }

        storage.saveToFile()
        storage.items
    }

    private suspend fun loadTrainRoutes(targetDate: LocalDate): List<RouteItem> {
        val trips = SvrpkClient.fetchAllTrains(targetDate)
        val schedule = ParsedSchedule(
            fromCity = "Екатеринбург",
            toCity = RouteParams.NEVIANSK_T,
            targetDate = targetDate,
            parseTimestamp = System.currentTimeMillis(),
            trips = trips
        )

        return schedule.trips.map {
            it.toRouteItem(RouteParams.NEVIANSK_T, targetDate)
        }
    }

    private suspend fun loadBusRoutes(
        targetDate: LocalDate,
        destinationId: String,
        destination: RouteParams
    ): List<RouteItem> {
        val html = ETrafficClient.fetchScheduleHtml(
            fromId = FROM_ID,
            toId = destinationId,
            date = targetDate.toETrafficDate()
        )

        val schedule = ParsedSchedule(
            fromCity = "Екатеринбург",
            toCity = destination,
            targetDate = targetDate,
            parseTimestamp = System.currentTimeMillis(),
            trips = parseDirectTrips(html)
        )

        return schedule.trips.map {
            it.toRouteItem(destination, targetDate)
        }
    }

    private fun LocalDate.toETrafficDate(): String {
        val day = dayOfMonth.toString().padStart(2, '0')
        val month = monthNumber.toString().padStart(2, '0')
        return "$day.$month.$year"
    }

    private companion object {
        const val FROM_ID = "ekaterinburg"
        const val KIROVGRAD_ID = "24573"
        const val NEVIANSK_ID = "82412"
    }
}
