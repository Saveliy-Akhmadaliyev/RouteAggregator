package com.example.routeaggregator.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.routeaggregator.data.sync.RouteRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

/**
 * Тонкая обёртка ViewModel поверх [RouteListStore].
 *
 * Владеет хранилищем состояния и подписывается на поток маршрутов репозитория:
 * любое изменение кэша приходит как действие [RouteListAction.RoutesChanged] и
 * сразу отражается на экране (в том числе правки с экрана редактирования).
 * Наружу отдаёт [state] как [StateFlow], который представление собирает через
 * `collectAsStateWithLifecycle`.
 */
class RouteListViewModel(
    repository: RouteRepository,
    effectHandler: RouteEffectHandler
) : ViewModel() {

    private val store = RouteListStore(
        effectHandler = effectHandler,
        scope = viewModelScope,
        initialState = RouteListState(
            selectedDateMillis = Clock.System.now().toEpochMilliseconds()
        )
    )

    val state: StateFlow<RouteListState> = store.state

    init {
        viewModelScope.launch {
            repository.observeRoutes().collect { routes ->
                store.dispatch(RouteListAction.RoutesChanged(routes))
            }
        }
        store.load()
    }

    /** Прокидывает действие пользователя в хранилище. */
    fun dispatch(action: RouteListAction) = store.dispatch(action)
}
