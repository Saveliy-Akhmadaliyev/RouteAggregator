package com.example.route_aggregator

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.route_aggregator.extensions.minus
import com.example.route_aggregator.extensions.plus
import com.example.route_aggregator.model.FreeSeats
import com.example.route_aggregator.model.ParsedSchedule
import com.example.route_aggregator.model.RouteItem
import com.example.route_aggregator.model.RouteParams
import com.example.route_aggregator.model.json
import com.example.route_aggregator.model.parseRouteItem
import com.example.route_aggregator.model.toRouteItem
import com.example.route_aggregator.parser.fetchActualRacesHtml
import com.example.route_aggregator.parser.fetchAllTrainsFromSvrpk
import com.example.route_aggregator.parser.parseDirectTrips
import com.example.route_aggregator.parser.saveScheduleToFile
import fetchHtmlFromETraffic
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.serialization.InternalSerializationApi
import kotlin.time.Duration.Companion.minutes

class MainActivity : AppCompatActivity(){
    @OptIn(InternalSerializationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            try {

                val FROM_ID = "ekaterinburg"
                val KOROVGRAD_ID = "24573"
                val NEVIANSK_ID = "82412"
                val DATE = "04.12.2026"

                val parts = DATE.split(".")
                val targetData = LocalDate(
                    year = parts[2].toInt(),
                    monthNumber = parts[1].toInt(),
                    dayOfMonth = parts[0].toInt()
                )

                Log.d("PARSER_TEST", "Дата спарсилась так: ${targetData.toString()}")
                Log.d("PARSER_TEST", "Начинаем скачивание страницы...")

                val parsedTrainTrips = fetchAllTrainsFromSvrpk(targetDate = targetData)

                val scheduleTrain = ParsedSchedule(
                    fromCity = "Екатеринбург",
                    toCity = RouteParams.NEVIANSK_T,
                    targetDate = targetData,
                    parseTimestamp = System.currentTimeMillis(),
                    trips = parsedTrainTrips
                )

                Log.d("PARSER_TEST", "Успех, fetchTrainsFromSvrpk отработал!")

                val trainRouteItems = scheduleTrain.trips.map {
                    it.toRouteItem(RouteParams.NEVIANSK_T, targetData)
                }


                // Внутри lifecycleScope.launch в MainActivity.kt:
                val kirovgradHtml = fetchHtmlFromETraffic(  //fetchActualRacesHtml(
                    fromId = FROM_ID,
                    toId = KOROVGRAD_ID,
                    date = DATE
                )

                val nevianskHtml = fetchHtmlFromETraffic(
                    fromId = FROM_ID,
                    toId = NEVIANSK_ID,
                    date = DATE
                )

                val fileKirovgrad = java.io.File(filesDir, "Kirovgrad.html")
                fileKirovgrad.writeText(kirovgradHtml)
                Log.d("PARSER_TEST", "Сырой HTML сохранен в файл: ${fileKirovgrad.absolutePath}")

                val fileNeviansk = java.io.File(filesDir, "Neviansk.html")
                fileNeviansk.writeText(nevianskHtml)
                Log.d("PARSER_TEST", "Сырой HTML сохранен в файл: ${fileNeviansk.absolutePath}")

// 1. Парсим сырые рейсы
                val parsedTripsKirovgrad = parseDirectTrips(kirovgradHtml)

                val scheduleKirovgrad = ParsedSchedule(
                    fromCity = "Екатеринбург",
                    toCity = RouteParams.KIROVGRAD,
                    targetDate = targetData,
                    parseTimestamp = System.currentTimeMillis(),
                    trips = parsedTripsKirovgrad
                )

                Log.d("PARSER_TEST", "Успех! Длина: ${kirovgradHtml.length} символов")
                Log.d("PARSER_TEST", kirovgradHtml.take(1000))

                val parsedTripsNeviansk = parseDirectTrips(nevianskHtml)

                val scheduleNeviansk = ParsedSchedule(
                    fromCity = "Екатеринбург",
                    toCity = RouteParams.NEVIANSK_B,
                    targetDate = targetData,
                    parseTimestamp = System.currentTimeMillis(),
                    trips = parsedTripsNeviansk
                )

                Log.d("PARSER_TEST", "Успех! Длина: ${nevianskHtml.length} символов")
                Log.d("PARSER_TEST", nevianskHtml.take(1000))

// 2. Превращаем их в доменные сущности RouteItem (пока через простую связь)
                val kirovgradRouteItems = scheduleKirovgrad.trips.map {
                    it.toRouteItem(scheduleKirovgrad.toCity, scheduleKirovgrad.targetDate)
                }

                val nevianskRouteItems = scheduleNeviansk.trips.map {
                    it.toRouteItem(scheduleNeviansk.toCity, scheduleNeviansk.targetDate)
                }

// 3. Сохраняем через ваш новый FileStorage
                val storage = FileStorage(this@MainActivity)
                storage.addAll(kirovgradRouteItems)
                storage.addAll(trainRouteItems)
                storage.addAll(nevianskRouteItems)
                storage.saveToFile()

// 4. Проверяем загрузку обратно с диска
                val checkStorage = FileStorage(this@MainActivity)
                checkStorage.loadFromFile()
                Log.d("STORAGE_TEST", "Загружено маршрутов из файла: ${checkStorage.items.size}")

                // 5. Круговой тест
                val a = kirovgradRouteItems.first().json
                val b = parseRouteItem(a)
                Log.d("CIRCULE_TEST", "json object: ${a}")
                Log.d("CIRCULE_TEST", "pars object: ${b}")

            }catch (e: Exception){
                Log.e("PARSER_TEST", "Ошибка: ${e.javaClass.simpleName} -> ${e.message}", e)
            }
        }
    }
}