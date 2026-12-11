package com.example.routeaggregator.data.local

import android.content.Context
import com.example.routeaggregator.domain.model.ParsedSchedule
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Сохранение и загрузка расписаний в JSON — удобно для отладки и кеширования.
 */
object ScheduleStorage {
    fun save(context: Context, schedule: ParsedSchedule, filename: String) {
        val jsonString = Json.encodeToString(schedule)
        File(context.filesDir, filename).writeText(jsonString)
    }

    fun load(context: Context, filename: String): ParsedSchedule? {
        val file = File(context.filesDir, filename)
        if (!file.exists()) return null

        return try {
            Json.decodeFromString<ParsedSchedule>(file.readText())
        } catch (e: Exception) {
            null
        }
    }
}
