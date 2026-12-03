package com.example.route_aggregator.parser

import com.example.route_aggregator.model.BusTrip
import com.example.route_aggregator.model.FreeSeats
import kotlinx.datetime.LocalTime
import kotlinx.serialization.InternalSerializationApi
import org.jsoup.Jsoup
import org.jsoup.nodes.Document


@OptIn(InternalSerializationApi::class)
fun parseDirectTrips(html: String): List<BusTrip> {
    val trips = mutableListOf<BusTrip>()
    val document: Document = Jsoup.parse(html)

    // Ищем все блоки с рейсами
    val raceElements = document.select("div.grid-row")

    // Если рейсов нет, Jsoup вернет пустой список, функция просто вернет пустой list
    for (element in raceElements) {
        try {
            // 1. Время отправления и прибытия
            val departureTime = element.selectFirst("div.dispatch .time")?.text() ?: ""
            val arrivalTime = element.selectFirst("div.arrival .time")?.text() ?: ""

            // 2. Название маршрута
            val routeName = element.selectFirst("div.route")?.text() ?: ""

            // 3. Места (парсим текст)
            val busInfoText = element.selectFirst("div.bus.info")?.text() ?: ""

            // Регулярка для поиска "Автобус 43 места" -> берем 43
            //val totalSeatsRegex = Regex("""Автобус\s+(\d+)\s+мест""")
            val totalSeatsRegex = Regex("""(\d+)\s+мест""")
            val totalSeats = totalSeatsRegex.find(busInfoText)?.groupValues?.get(1)?.toIntOrNull() ?: 0

            // Ищем формат: "6-10", "25+", "11" или "свободных мест нет"
            val freeSeatsValue: FreeSeats = if (busInfoText.contains("свободных мест нет")) {
                FreeSeats("0")
            } else {
                // Захватываем комбинацию из цифр, дефиса и плюса после "свободно:"
                val freeSeatsRegex = Regex("""свободно:\s*([\d\-+]+)""")
                val matchedString = freeSeatsRegex.find(busInfoText)?.groupValues?.get(1) ?: "0"
                FreeSeats(matchedString)
            }

            // Добавляем в список только если есть время (защита от пустых блоков)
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
            // Если один рейс не распарсился (например, изменилась верстка),
            // мы просто его пропускаем, чтобы не уронить весь парсинг.
            e.printStackTrace()
        }
    }
    return trips
}