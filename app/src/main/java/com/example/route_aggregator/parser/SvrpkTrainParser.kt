package com.example.route_aggregator.parser

import android.util.Log
import com.example.route_aggregator.model.BusTrip
import com.example.route_aggregator.model.FreeSeats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.serialization.InternalSerializationApi
import kotlinx.datetime.atStartOfDayIn
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private val svrpkClient = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build()

/**
 * Главная функция: собирает и "Финисты" (с точными местами), и обычные электрички (со всех страниц).
 */
@OptIn(InternalSerializationApi::class)
suspend fun fetchAllTrainsFromSvrpk(targetDate: LocalDate): List<BusTrip> = withContext(Dispatchers.IO) {
    val finistTrips = fetchFinistTrains(targetDate)
    val suburbanTrips = fetchRegularSuburbanTrains(targetDate)

    // Объединяем оба списка и сортируем по времени отправления
    return@withContext (finistTrips + suburbanTrips).sortedBy { it.departureTime }
}

/**
 * 1. Загружает "Финисты" (Комфортные поезда) и объединяет сдвоенные составы.
 */
@OptIn(InternalSerializationApi::class)
private fun fetchFinistTrains(targetDate: LocalDate): List<BusTrip> {
    val yekaterinburgZone = TimeZone.of("Asia/Yekaterinburg")
    val startOfDaySeconds = targetDate.atStartOfDayIn(yekaterinburgZone).epochSeconds
    val nowSeconds = kotlinx.datetime.Clock.System.now().epochSeconds

// Если выбран сегодняшний день и полночь уже прошла — берём текущее время (плюс 1 минута запаса)
    val dateTimestampSeconds = maxOf(startOfDaySeconds, nowSeconds + 60)

    val url = "https://api.svrpk.ru/api/v2/train-tickets" +
            "?station_from=ekaterinburg-passazirskii" +
            "&station_to=neviansk" +
            "&is_return=0" +
            "&route-trip-fare=0" +
            "&date=$dateTimestampSeconds"

    Log.d("PARSER_TEST", "fetchFinistTrains: URL - $url")

    val jsonString = executeGetRequest(url)
    val rootObject = JSONObject(jsonString)
    val dataArray = rootObject.optJSONArray("data") ?: return emptyList()

    // Вспомогательная структура для склейки сдвоенных поездов
    data class RawFinist(
        val number: String,
        val name: String,
        val departureTime: LocalTime,
        val arrivalTime: LocalTime,
        val freeSeats: Int
    )

    val rawList = mutableListOf<RawFinist>()
    for (i in 0 until dataArray.length()) {
        val trainObj = dataArray.optJSONObject(i) ?: continue
        val number = trainObj.optString("number").trim()
        val name = trainObj.optString("name").trim()
        val depStr = trainObj.optJSONObject("departure_data")?.optString("time") ?: continue
        val arrStr = trainObj.optJSONObject("arrival_data")?.optString("time") ?: continue
        val places = trainObj.optInt("place_count", 0)

        if (depStr.isNotEmpty() && arrStr.isNotEmpty()) {
            rawList.add(
                RawFinist(
                    number = number,
                    name = name,
                    departureTime = LocalTime.parse(depStr),
                    arrivalTime = LocalTime.parse(arrStr),
                    freeSeats = places
                )
            )
        }
    }

    // Группируем по времени отправления и прибытия, чтобы объединить сдвоенные составы
    return rawList.groupBy { it.departureTime to it.arrivalTime }
        .map { (times, group) ->
            // Ищем состав с буквой "д" в номере, если нет — берём первый попавшийся
            val mainTrain = group.firstOrNull { it.number.contains("д", ignoreCase = true) }
                ?: group.first()

            val totalFreeSeats = group.sumOf { it.freeSeats }
            val totalCapacity = 361 * group.size // Учитываем вместимость всех сцепленных составов

            BusTrip(
                routeName = "Финист №${mainTrain.number} ${mainTrain.name}",
                departureTime = times.first,
                arrivalTime = times.second,
                totalSeats = totalCapacity,
                freeSeats = FreeSeats(totalFreeSeats.toString())
            )
        }
}

/**
 * 2. Загружает обычные пригородные электрички со всех страниц пагинации,
 * отфильтровывая "Финисты" (rail_type == "Комфортный").
 */
@OptIn(InternalSerializationApi::class)
private fun fetchRegularSuburbanTrains(targetDate: LocalDate): List<BusTrip> {
    val result = mutableListOf<BusTrip>()
    // LocalDate.toString() в kotlinx-datetime по умолчанию возвращает формат "YYYY-MM-DD"
    val dateIsoString = targetDate.toString()

    var currentPage = 1
    var totalPages = 1

    while (currentPage <= totalPages) {
        val url = "https://api.svrpk.ru/api/v1/trains/find-by/stations/2030000/2030118" +
                "?date=$dateIsoString&count=200&page=$currentPage"

//        val url = "https://svrpk.ru" +
//                "?date=$dateIsoString&count=200&page=$currentPage"

        val jsonString = executeGetRequest(url)
        val rootObject = JSONObject(jsonString)

        // На первой странице узнаём общее количество страниц из meta.pagination.total_pages
        if (currentPage == 1) {
            val pagination = rootObject.optJSONObject("meta")?.optJSONObject("pagination")
            totalPages = pagination?.optInt("total_pages", 1) ?: 1
        }

        val dataArray = rootObject.optJSONArray("data")
        if (dataArray != null) {
            for (i in 0 until dataArray.length()) {
                val trainObj = dataArray.optJSONObject(i) ?: continue

                // Убираем "Финисты" (у них rail_type = "Комфортный" и places_count != null)
                val railType = trainObj.optString("rail_type")
                if (railType.equals("Комфортный", ignoreCase = true) || !trainObj.isNull("places_count")) {
                    continue
                }

                val number = trainObj.optString("train_number").trim()
                val name = trainObj.optString("name").trim()
                val depStr = trainObj.optString("departure_time")
                val arrStr = trainObj.optString("arrival_time")

                if (depStr.isNotEmpty() && arrStr.isNotEmpty()) {
                    result.add(
                        BusTrip(
                            routeName = "Электричка №$number $name",
                            departureTime = LocalTime.parse(depStr),
                            arrivalTime = LocalTime.parse(arrStr),
                            totalSeats = 1000,
                            freeSeats = FreeSeats("1000")
                        )
                    )
                }
            }
        }
        currentPage++
    }

    return result
}

private fun executeGetRequest(url: String): String {
    val request = Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
        .header("Accept", "application/json")//, text/plain, */*")
//        .header("X-Requested-With", "XMLHttpRequest")
//        .header("Origin", "https://svrpk.ru")
//        .header("Referer", "https://svrpk.ru")
        .build()

    svrpkClient.newCall(request).execute().use { response ->
        val bodyText = response.body?.string() ?: throw IOException("Пустой ответ от api.svrpk.ru")
        if (!response.isSuccessful) {
            throw IOException("Ошибка HTTP ${response.code}: ${bodyText.take(200)}")
        }
        // Защита: если сервер всё-таки прислал HTML вместо JSON, выведем начало текста в ошибку
        if (bodyText.trimStart().startsWith("<")) {
            throw IOException("Сервер снова вернул HTML для URL: $url")
        }
        return bodyText
    }
}
