package com.example.routeaggregator.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.routeaggregator.data.local.RouteLocalDataSource
import com.example.routeaggregator.data.local.RouteStorage
import com.example.routeaggregator.data.remote.LoggingRouteRemoteDataSource
import com.example.routeaggregator.data.remote.RouteRemoteDataSource
import com.example.routeaggregator.data.sync.RouteRepository
import com.example.routeaggregator.data.sync.RouteSyncService
import com.example.routeaggregator.ui.screens.RouteEffectHandler
import com.example.routeaggregator.ui.screens.RouteListViewModel
import com.example.routeaggregator.ui.screens.RouteRepositoryEffectHandler

/**
 * Граф зависимостей: создаёт кэш, сеть-заглушку, сервис синхронизации и
 * репозиторий, связывает их и отдаёт фабрику ViewModel.
 *
 * Ни один компонент не создаёт свои зависимости сам — все получают их через
 * конструктор отсюда.
 */
class AppContainer(context: Context) {
    private val local: RouteLocalDataSource = RouteStorage(context.applicationContext)
    private val remote: RouteRemoteDataSource = LoggingRouteRemoteDataSource()
    private val syncService = RouteSyncService()
    private val repository = RouteRepository(local, remote, syncService)

    val effectHandler: RouteEffectHandler = RouteRepositoryEffectHandler(repository)

    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            RouteListViewModel(repository, effectHandler)
        }
    }
}
