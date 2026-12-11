package com.example.routeaggregator.data.remote.etraffic

import com.example.routeaggregator.domain.model.BusTrip
import com.example.routeaggregator.domain.model.FreeSeats
import kotlinx.datetime.LocalTime
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/**
 * Разбирает HTML-страницу e-traffic.ru в список рейсов.
 *
 * Повреждённый блок пропускается, чтобы не ломать разбор всей страницы.
 */
fun parseDirectTrips(html: String): List<BusTrip> {
    val trips = mutableListOf<BusTrip>()
    val document: Document = Jsoup.parse(html)
    val raceElements = document.select("div.grid-row")

    for (element in raceElements) {
        try {
            val departureTime = element.selectFirst("div.dispatch .time")?.text() ?: ""
            val arrivalTime = element.selectFirst("div.arrival .time")?.text() ?: ""
            val routeName = element.selectFirst("div.route")?.text() ?: ""
            val busInfoText = element.selectFirst("div.bus.info")?.text() ?: ""

            val totalSeatsRegex = Regex("""(\d+)\s+мест""")
            val totalSeats = totalSeatsRegex.find(busInfoText)
                ?.groupValues?.get(1)
                ?.toIntOrNull() ?: 0

            val freeSeatsValue: FreeSeats = if (busInfoText.contains("свободных мест нет")) {
                FreeSeats("0")
            } else {
                val freeSeatsRegex = Regex("""свободно:\s*([\d\-+]+)""")
                val matchedString = freeSeatsRegex.find(busInfoText)
                    ?.groupValues?.get(1) ?: "0"
                FreeSeats(matchedString)
            }

            if (departureTime.isNotEmpty() && arrivalTime.isNotEmpty()) {
                trips.add(
                    BusTrip(
                        routeName = routeName,
                        departureTime = LocalTime.parse(departureTime),
                        arrivalTime = LocalTime.parse(arrivalTime),
                        totalSeats = totalSeats,
                        freeSeats = freeSeatsValue
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    return trips
}
