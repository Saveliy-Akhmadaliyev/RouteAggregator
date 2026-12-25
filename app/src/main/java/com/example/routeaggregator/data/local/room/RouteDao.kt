package com.example.routeaggregator.data.local.room

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Доступ к маршрутам в Room.
 *
 * Наблюдаемые данные отдаются через [Flow] ([observeAll]), разовые операции —
 * suspend-функции (main-safe: Room сам переключает их на свой фоновый диспетчер).
 */
@Dao
interface RouteDao {

    /** Поток всего списка маршрутов: подписчик получает обновления при каждой правке. */
    @Query("SELECT * FROM routes")
    fun observeAll(): Flow<List<RouteEntity>>

    /** Разовое чтение всего списка. */
    @Query("SELECT * FROM routes")
    suspend fun getAll(): List<RouteEntity>

    /** Читает один маршрут по uid; отсутствующий — null. */
    @Query("SELECT * FROM routes WHERE uid = :uid")
    suspend fun getById(uid: String): RouteEntity?

    /**
     * Добавляет маршрут или обновляет существующий с тем же uid.
     * [Upsert] обновляет строку на месте (не двигает порядок вставки).
     */
    @Upsert
    suspend fun upsert(entity: RouteEntity)

    /** Добавляет/обновляет список маршрутов. */
    @Upsert
    suspend fun upsertAll(entities: List<RouteEntity>)

    /** Удаляет маршрут по uid. */
    @Query("DELETE FROM routes WHERE uid = :uid")
    suspend fun deleteById(uid: String)

    /** Очищает таблицу (нужно для полной перезаписи списка). */
    @Query("DELETE FROM routes")
    suspend fun clear()
}
