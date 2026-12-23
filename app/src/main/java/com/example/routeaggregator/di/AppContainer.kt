package com.example.routeaggregator.di

import android.content.Context
import com.example.routeaggregator.data.local.RouteStorage
import com.example.routeaggregator.data.sync.RouteRepository
import com.example.routeaggregator.data.sync.RouteSyncService
import com.example.routeaggregator.ui.screens.RouteEffectHandler
import com.example.routeaggregator.ui.screens.RouteRepositoryEffectHandler

/**
 * Граф зависимостей: создаёт хранилище, сервис и всё остальное и связывает их.
 *
 * Ни один компонент не создаёт свои зависимости сам — все получают их через
 * конструктор отсюда.
 */
class AppContainer(context: Context) {
    private val storage = RouteStorage(context)
    private val syncService = RouteSyncService()
    private val repository = RouteRepository(storage, syncService)

    val effectHandler: RouteEffectHandler = RouteRepositoryEffectHandler(repository)
}
