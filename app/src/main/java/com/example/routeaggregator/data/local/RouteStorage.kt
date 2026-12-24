package com.example.routeaggregator.data.local

import android.content.Context
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.serialization.json
import com.example.routeaggregator.domain.serialization.parseRouteItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.json.JSONArray
import org.slf4j.LoggerFactory
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime

/**
 * Локальное хранилище маршрутов во внутреннем каталоге приложения.
 *
 * Кэш — файл на диске; операции main-safe: чтение и запись уходят на
 * [Dispatchers.IO] внутри каждой suspend-функции. Устаревшие рейсы удаляются
 * «лениво» — при чтении и записи, кроме выбранных пользователем.
 */
class RouteStorage(
    context: Context,
    fileName: String = "routes_storage.json",
    private val expirationGracePeriod: Duration = 15.minutes
) : RouteLocalDataSource {

    private val log = LoggerFactory.getLogger(RouteStorage::class.java)
    private val storageFile = File(context.filesDir, fileName)

    override suspend fun loadAll(): List<RouteItem> = withContext(Dispatchers.IO) {
        readFromDisk().withoutExpired()
    }

    override suspend fun saveAll(items: List<RouteItem>) = withContext(Dispatchers.IO) {
        writeToDisk(items.withoutExpired())
    }

    override suspend fun get(uid: String): RouteItem? = withContext(Dispatchers.IO) {
        readFromDisk().withoutExpired().firstOrNull { it.uid == uid }
    }

    override suspend fun save(item: RouteItem) = withContext(Dispatchers.IO) {
        val items = readFromDisk().withoutExpired().toMutableList()
        val index = items.indexOfFirst { it.uid == item.uid }
        if (index != -1) {
            items[index] = item
        } else {
            items.add(item)
        }
        writeToDisk(items)
    }

    override suspend fun delete(uid: String) = withContext(Dispatchers.IO) {
        writeToDisk(readFromDisk().withoutExpired().filter { it.uid != uid })
    }

    /**
     * Читает файл кэша. Отсутствующий или битый файл не роняет приложение.
     */
    private fun readFromDisk(): List<RouteItem> {
        if (!storageFile.exists()) return emptyList()
        return try {
            val content = storageFile.readText()
            if (content.isBlank()) return emptyList()

            val jsonArray = JSONArray(content)
            val loaded = mutableListOf<RouteItem>()
            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.optJSONObject(i) ?: continue
                parseRouteItem(jsonObject)?.let(loaded::add)
            }
            loaded
        } catch (e: Exception) {
            log.error("Не удалось прочитать хранилище", e)
            emptyList()
        }
    }

    private fun writeToDisk(items: List<RouteItem>) {
        val jsonArray = JSONArray()
        items.forEach { jsonArray.put(it.json) }
        storageFile.writeText(jsonArray.toString(4))
    }

    /**
     * Убирает просроченные маршруты (отправление прошло больше [expirationGracePeriod]
     * назад), кроме выбранных пользователем.
     */
    @OptIn(ExperimentalTime::class)
    private fun List<RouteItem>.withoutExpired(): List<RouteItem> {
        val expirationThreshold = Clock.System.now().minus(expirationGracePeriod)
        val systemTimeZone = TimeZone.currentSystemDefault()
        return filter { route ->
            route.isSelected || route.departureDateTime.toInstant(systemTimeZone) >= expirationThreshold
        }
    }
}
