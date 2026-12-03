package com.example.route_aggregator

import android.content.Context
import com.example.route_aggregator.model.RouteItem
import com.example.route_aggregator.model.json
import com.example.route_aggregator.model.parseRouteItem
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.json.JSONArray
import java.io.File
import kotlin.collections.removeAll
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlinx.datetime.Clock

class FileStorage(
    context: Context,
    fileName: String = "routes_storage.json",
    // Разумный срок: удаляем рейс через 15 минут после его отправления
    private val expirationGracePeriod: Duration = 15.minutes
) {
    // Файл во внутреннем хранилище приложения (/data/data/ваш.пакет/files/routes_storage.json)
    private val storageFile = File(context.filesDir, fileName)

    // Внутренний изменяемый список в оперативной памяти
    private val _items = mutableListOf<RouteItem>()

    // Публичный неизменяемый список для чтения снаружи (защита от случайного изменения)
    val items: List<RouteItem>
        get() {
            purgeExpired()
            return _items.toList()
        }

    /**
     * Добавляет новый маршрут в список.
     * Если маршрут с таким uid уже существует, он заменяется на новый.
     */
    fun add(item: RouteItem) {
        purgeExpired()
        val existingIndex = _items.indexOfFirst { it.uid == item.uid }
        if (existingIndex != -1) {
            _items[existingIndex] = item
        } else {
            _items.add(item)
        }
    }

    /**
     * Удобный метод: добавляет сразу целый список маршрутов (например, после парсинга).
     */
    fun addAll(newItems: List<RouteItem>) {
        newItems.forEach { add(it) }
    }

    /**
     * Удаляет маршрут по его уникальному идентификатору uid.
     * Возвращает true, если элемент был найден и удалён.
     */
    fun remove(uid: String): Boolean {
        return _items.removeAll { it.uid == uid }
    }

    /**
     * Полностью очищает список в памяти.
     */
    fun clear() {
        _items.clear()
    }

    /**
     * Записывает текущий список маршрутов в файл на диск в виде JSONArray.
     */
    fun saveToFile() {
        purgeExpired()
        writeCurrentItemsToDisk()
    }

    private fun writeCurrentItemsToDisk() {
        val jsonArray = JSONArray()
        for (item in _items) {
            jsonArray.put(item.json)
        }
        storageFile.writeText(jsonArray.toString(4))
    }

    /**
     * Читает файл с диска и восстанавливает список маршрутов в память.
     * Если файла нет или он повреждён, приложение не падает.
     */
    fun loadFromFile() {
        if (!storageFile.exists()) return

        try {
            val content = storageFile.readText()
            if (content.isBlank()) return

            val jsonArray = JSONArray(content)
            val loadedItems = mutableListOf<RouteItem>()

            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.optJSONObject(i) ?: continue
                // Используем нашу безопасную функцию разбора из этапа 2
                val parsedItem = parseRouteItem(jsonObject)
                if (parsedItem != null) {
                    loadedItems.add(parsedItem)
                }
            }

            _items.clear()
            _items.addAll(loadedItems)

            // Вычищаем протухшие записи сразу при загрузке
            purgeExpired()

        } catch (e: Exception) {
            // Защита от битого JSON-файла
            e.printStackTrace()
        }
    }

    /**
     * «Ленивая» очистка: удаляет просроченные маршруты, которые НЕ помечены как выбранные (isSelected == false).
     * Если список изменился — сразу синхронизирует файл на диске.
     */
    @OptIn(ExperimentalTime::class)
    private fun purgeExpired(): Boolean {
        if (_items.isEmpty()) return false

        val expirationThreshold = Clock.System.now().minus(expirationGracePeriod)
        val systemTimeZone = TimeZone.currentSystemDefault()

        val wasRemoved = _items.removeAll { route ->
            // Выбранные пользователем маршруты (аналог isDone) не самоуничтожаем!
            if (route.isSelected) {
                false
            } else {
                val departureInstant = route.departureDateTime.toInstant(systemTimeZone)
                departureInstant < expirationThreshold
            }
        }

        if (wasRemoved) {
            writeCurrentItemsToDisk()
        }

        return wasRemoved
    }


}