package com.example.routeaggregator.data.remote.svrpk

import com.example.routeaggregator.domain.model.BusTrip
import com.example.routeaggregator.domain.model.FreeSeats
import kotlinx.datetime.LocalTime
import org.json.JSONObject

/**
 * Результат разбора одной страницы пригородных электричек.
 */
internal data class SuburbanPage(
    val trips: List<BusTrip>,
    val totalPages: Int
)

/**
 * Разбирает ответ API с «Финистами» и объединяет сдвоенные составы.
 */
internal fun parseFinistTrains(jsonString: String): List<BusTrip> {
    val rootObject = JSONObject(jsonString)
    val dataArray = rootObject.optJSONArray("data") ?: return emptyList()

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

    return rawList.groupBy { it.departureTime to it.arrivalTime }
        .map { (times, group) ->
            val mainTrain = group.firstOrNull { it.number.contains("д", ignoreCase = true) }
                ?: group.first()

            val totalFreeSeats = group.sumOf { it.freeSeats }
            val totalCapacity = 361 * group.size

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
 * Разбирает страницу обычных пригородных электричек.
 *
 * «Финисты» отфильтровываются: у них заполнен places_count.
 */
internal fun parseSuburbanPage(jsonString: String): SuburbanPage {
    val rootObject = JSONObject(jsonString)

    val pagination = rootObject.optJSONObject("meta")?.optJSONObject("pagination")
    val totalPages = pagination?.optInt("total_pages", 1) ?: 1

    val trips = mutableListOf<BusTrip>()
    val dataArray = rootObject.optJSONArray("data")

    if (dataArray != null) {
        for (i in 0 until dataArray.length()) {
            val trainObj = dataArray.optJSONObject(i) ?: continue

            val railType = trainObj.optString("rail_type")
            if (railType.equals("Комфортный", ignoreCase = true) || !trainObj.isNull("places_count")) {
                continue
            }

            val number = trainObj.optString("train_number").trim()
            val name = trainObj.optString("name").trim()
            val depStr = trainObj.optString("departure_time")
            val arrStr = trainObj.optString("arrival_time")

            if (depStr.isNotEmpty() && arrStr.isNotEmpty()) {
                trips.add(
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

    return SuburbanPage(trips = trips, totalPages = totalPages)
}
