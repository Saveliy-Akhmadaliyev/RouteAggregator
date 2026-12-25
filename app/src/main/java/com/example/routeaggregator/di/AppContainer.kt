package com.example.routeaggregator.di

import android.content.Context
import android.provider.Settings
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.routeaggregator.BuildConfig
import com.example.routeaggregator.data.local.RouteLocalDataSource
import com.example.routeaggregator.data.local.room.RouteDatabase
import com.example.routeaggregator.data.local.room.RoomRouteLocalDataSource
import com.example.routeaggregator.data.remote.RouteRemoteDataSource
import com.example.routeaggregator.data.remote.todo.TodoClient
import com.example.routeaggregator.data.remote.todo.TodoRemoteDataSource
import com.example.routeaggregator.data.sync.RouteRepository
import com.example.routeaggregator.data.sync.RouteSyncService
import com.example.routeaggregator.ui.screens.RouteEffectHandler
import com.example.routeaggregator.ui.screens.RouteListViewModel
import com.example.routeaggregator.ui.screens.RouteRepositoryEffectHandler
import java.util.UUID

/**
 * Граф зависимостей: создаёт кэш, сетевой источник данных, сервис синхронизации и
 * репозиторий, связывает их и отдаёт фабрику ViewModel.
 *
 * Ни один компонент не создаёт свои зависимости сам — все получают их через
 * конструктор отсюда.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val local: RouteLocalDataSource = RoomRouteLocalDataSource(
        dao = RouteDatabase.getInstance(appContext).routeDao()
    )
    private val remote: RouteRemoteDataSource = TodoRemoteDataSource(
        client = TodoClient(token = BuildConfig.TODO_BACKEND_TOKEN),
        deviceId = deviceId(appContext)
    )
    private val syncService = RouteSyncService()
    private val repository = RouteRepository(local, remote, syncService)

    val effectHandler: RouteEffectHandler = RouteRepositoryEffectHandler(repository)

    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            RouteListViewModel(repository, effectHandler)
        }
    }

    /**
     * Стабильный идентификатор устройства для поля `last_updated_by`.
     *
     * Используется `Settings.Secure.ANDROID_ID`; если его нет (эмуляторы, редкие
     * устройства) — генерируется случайный UUID на время жизни процесса.
     */
    private fun deviceId(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        return androidId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
    }
}
