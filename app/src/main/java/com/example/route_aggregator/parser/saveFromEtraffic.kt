package com.example.route_aggregator.parser

import com.example.route_aggregator.model.ParsedSchedule
import android.content.Context
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import java.io.File

// Сохранение в JSON
@OptIn(InternalSerializationApi::class)
fun saveScheduleToFile(context: Context, schedule: ParsedSchedule, filename: String) {
    val jsonString = Json.encodeToString(schedule)
    val file = File(context.filesDir, filename)
    file.writeText(jsonString)
}

// Загрузка из JSON (пригодится для второго скрипта)
@OptIn(InternalSerializationApi::class)
fun loadScheduleFromFile(context: Context, filename: String): ParsedSchedule? {
    val file = File(context.filesDir, filename)
    if (!file.exists()) return null

    return try {
        val jsonString = file.readText()
        Json.decodeFromString<ParsedSchedule>(jsonString)
    } catch (e: Exception) {
        null // Если файл битый
    }
}