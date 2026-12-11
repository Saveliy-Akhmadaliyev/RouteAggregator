package com.example.routeaggregator.data.local

import android.content.Context
import androidx.datastore.core.FileStorage
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.serialization.json
import com.example.routeaggregator.domain.serialization.parseRouteItem
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.json.JSONArray
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import org.slf4j.LoggerFactory

/**
 * Локальное хранилище маршрутов во внутреннем каталоге приложения.
 *
 * Устаревшие рейсы удаляются «лениво» при обращении к [items] или во время сохранения.
 */
class RouteStorage(
    context: Context,
    fileName: String = "routes_storage.json",
    private val expirationGracePeriod: Duration = 15.minutes
) {
    private val log = LoggerFactory.getLogger(FileStorage::class.java)
    private val storageFile = File(context.filesDir, fileName)
    private val _items = mutableListOf<RouteItem>()

    val items: List<RouteItem>
        get() {
            purgeExpired()
            return _items.toList()
        }

    /**
     * Добавляет маршрут или заменяет существующий с тем же uid.
     */
    fun add(item: RouteItem) {
        purgeExpired()
        val existingIndex = _items.indexOfFirst { it.uid == item.uid }
        if (existingIndex != -1) {
            log.info("Меняем маршрут {} на {}", _items[existingIndex], item)
            _items[existingIndex] = item
        } else {
            _items.add(item)
            log.info("Добавляем новый маршрут: {}", item)
        }
    }

    fun addAll(newItems: List<RouteItem>) {
        log.info("Добавляем несколько маршрутов:")
        newItems.forEach(::add)
    }

    fun remove(uid: String): Boolean {
        log.info("Удаляем маршруть с id: {}", uid)
        return _items.removeAll { it.uid == uid }
    }

    fun clear() {
        log.info("Очищаем хранилище!")
        _items.clear()
    }

    fun saveToFile() {
        purgeExpired()
        log.info("Загружаем данные на диск!")
        writeCurrentItemsToDisk()
    }

    private fun writeCurrentItemsToDisk() {
        val jsonArray = JSONArray()
        for (item in _items) {
            jsonArray.put(item.json)
        }
        storageFile.writeText(jsonArray.toString(4))
        log.info("Данные записанны в файл!")
    }

    /**
     * Загружает маршруты с диска. Отсутствующий или битый файл не роняет приложение.
     */
    fun loadFromFile() {
        if (!storageFile.exists())
        {
            log.error("Storage не создан, загрузка данных не возможна!")
            return
        }

        try {
            val content = storageFile.readText()
            if (content.isBlank())
            {
                log.error("Storage оказался пуст!")
                return
            }

            val jsonArray = JSONArray(content)
            val loadedItems = mutableListOf<RouteItem>()

            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.optJSONObject(i) ?: continue
                val parsedItem = parseRouteItem(jsonObject)
                if (parsedItem != null) {
                    loadedItems.add(parsedItem)
                }
            }

            _items.clear()
            _items.addAll(loadedItems)

            log.info("Данные успешно загружены с диска")

            purgeExpired()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Удаляет просроченные маршруты, кроме выбранных пользователем.
     * При изменении списка сразу синхронизирует файл.
     */
    @OptIn(ExperimentalTime::class)
    private fun purgeExpired(): Boolean {
        if (_items.isEmpty()) return false

        val expirationThreshold = Clock.System.now().minus(expirationGracePeriod)
        val systemTimeZone = TimeZone.currentSystemDefault()

        val wasRemoved = _items.removeAll { route ->
            if (route.isSelected) {
                false
            } else {
                route.departureDateTime.toInstant(systemTimeZone) < expirationThreshold
            }
        }

        if (wasRemoved) {
            log.info("Удалены простроченные маршруты!")
            writeCurrentItemsToDisk()
        }

        return wasRemoved
    }
}
