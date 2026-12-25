package com.example.routeaggregator.data.local.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Локальная база данных приложения (Room).
 *
 * Версия схемы — 1. Схема экспортируется в `app/schemas` (см. `ksp` в
 * `app/build.gradle.kts`), чтобы при будущих изменениях модели писать миграции
 * и проверять их через `MigrationTestHelper`.
 */
@Database(entities = [RouteEntity::class], version = 1, exportSchema = true)
abstract class RouteDatabase : RoomDatabase() {

    abstract fun routeDao(): RouteDao

    companion object {
        @Volatile
        private var instance: RouteDatabase? = null

        fun getInstance(context: Context): RouteDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RouteDatabase::class.java,
                    "routes.db"
                ).build().also { instance = it }
            }
    }
}
