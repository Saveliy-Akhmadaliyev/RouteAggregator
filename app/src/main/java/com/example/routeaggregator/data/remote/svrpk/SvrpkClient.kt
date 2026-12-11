package com.example.routeaggregator.data.remote.svrpk

import com.example.routeaggregator.domain.model.BusTrip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.time.ExperimentalTime

/**
 * Клиент API Свердловской пригородной компании (api.svrpk.ru).
 */
object SvrpkClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Загружает «Финисты» и обычные электрички, объединяет и сортирует по времени.
     */
    suspend fun fetchAllTrains(targetDate: LocalDate): List<BusTrip> = withContext(Dispatchers.IO) {
        val finistTrips = parseFinistTrains(fetchFinistJson(targetDate))
        val suburbanTrips = fetchAllSuburbanTrains(targetDate)

        (finistTrips + suburbanTrips).sortedBy { it.departureTime }
    }

    @OptIn(ExperimentalTime::class)
    private fun fetchFinistJson(targetDate: LocalDate): String {
        val yekaterinburgZone = TimeZone.of("Asia/Yekaterinburg")
        val startOfDaySeconds = targetDate.atStartOfDayIn(yekaterinburgZone).epochSeconds
        val nowSeconds = Clock.System.now().epochSeconds

        // Для сегодняшнего дня берём текущее время с запасом в минуту
        val dateTimestampSeconds = maxOf(startOfDaySeconds, nowSeconds + 60)

        val url = "https://api.svrpk.ru/api/v2/train-tickets" +
            "?station_from=ekaterinburg-passazirskii" +
            "&station_to=neviansk" +
            "&is_return=0" +
            "&route-trip-fare=0" +
            "&date=$dateTimestampSeconds"

        return executeGetRequest(url)
    }

    private fun fetchAllSuburbanTrains(targetDate: LocalDate): List<BusTrip> {
        val result = mutableListOf<BusTrip>()
        val dateIsoString = targetDate.toString()

        var currentPage = 1
        var totalPages = 1

        while (currentPage <= totalPages) {
            val url = "https://api.svrpk.ru/api/v1/trains/find-by/stations/2030000/2030118" +
                "?date=$dateIsoString&count=200&page=$currentPage"

            val page = parseSuburbanPage(executeGetRequest(url))
            result.addAll(page.trips)

            if (currentPage == 1) {
                totalPages = page.totalPages
            }
            currentPage++
        }

        return result
    }

    private fun executeGetRequest(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            val bodyText = response.body?.string()
                ?: throw IOException("Пустой ответ от api.svrpk.ru")

            if (!response.isSuccessful) {
                throw IOException("Ошибка HTTP ${response.code}: ${bodyText.take(200)}")
            }
            if (bodyText.trimStart().startsWith("<")) {
                throw IOException("Сервер вернул HTML вместо JSON для URL: $url")
            }
            return bodyText
        }
    }
}
