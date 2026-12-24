package com.example.routeaggregator.data.sync

import com.example.routeaggregator.data.remote.etraffic.ETrafficClient
import com.example.routeaggregator.data.remote.etraffic.parseDirectTrips
import com.example.routeaggregator.data.remote.svrpk.SvrpkClient
import com.example.routeaggregator.domain.mapping.toRouteItem
import com.example.routeaggregator.domain.model.ParsedSchedule
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RouteParams
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.slf4j.LoggerFactory

/**
 * Собирает маршруты из всех источников и преобразует их в доменную модель.
 *
 * Хранилище сервис не трогает: возвращает объединённый список маршрутов, а записью
 * в кэш и публикацией обновлений занимается [RouteRepository]. При повторной
 * синхронизации сохраняются пользовательские пометки `isSelected`/`color`/`priority`.
 */
class RouteSyncService {

    private val log = LoggerFactory.getLogger(RouteSyncService::class.java)

    suspend fun sync(targetDate: LocalDate, existingItems: List<RouteItem>): List<RouteItem> =
        withContext(Dispatchers.IO) {
            val fresh = mutableListOf<RouteItem>()
            var lastError: Exception? = null

            // Каждый источник грузим независимо: падение одного (например, API
            // электричек) не мешает получить маршруты из остальных.
            val sources = listOf<suspend () -> List<RouteItem>>(
                { loadTrainRoutes(targetDate) },
                { loadBusRoutes(targetDate, KIROVGRAD_ID, RouteParams.KIROVGRAD) },
                { loadBusRoutes(targetDate, NEVIANSK_ID, RouteParams.NEVIANSK_B) }
            )

            for (source in sources) {
                try {
                    fresh += source()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    log.warn("Не удалось загрузить часть расписания ({}): {}", targetDate, e.message)
                }
            }

            // Ничего не удалось загрузить — пробрасываем ошибку, чтобы экран показал её.
            if (fresh.isEmpty() && lastError != null) {
                throw lastError
            }

            mergeUserMarks(fresh, existingItems)
        }

    /**
     * Сохраняет пользовательские пометки (`isSelected`/`color`/`priority`) у уже
     * существующих маршрутов; `routeName`/`departureDateTime` обновляются из источника.
     */
    private fun mergeUserMarks(
        fresh: List<RouteItem>,
        existingItems: List<RouteItem>
    ): List<RouteItem> = fresh.map { item ->
        val existing = existingItems.firstOrNull { it.uid == item.uid }
        if (existing == null) {
            item
        } else {
            item.copy(
                isSelected = existing.isSelected,
                color = existing.color,
                priority = existing.priority
            )
        }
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
