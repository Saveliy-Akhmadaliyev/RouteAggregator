package com.example.routeaggregator.ui.screens

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Держатель состояния главного экрана.
 *
 * Принимает действие от представления, прогоняет его через [reduce] и, если
 * действие требует данных, запускает эффект через [RouteEffectHandler]. Ответ
 * хранилища снова проходит через [reduce]. Всё изменение состояния — в одном
 * месте, в представлении прямых присваиваний нет.
 *
 * Состояние хранится в [StateFlow] — его собирает [RouteListViewModel].
 */
class RouteListStore(
    private val effectHandler: RouteEffectHandler,
    private val scope: CoroutineScope,
    initialState: RouteListState
) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<RouteListState> = _state.asStateFlow()

    /** Принимает действие и направляет его по одному из двух путей. */
    fun dispatch(action: RouteListAction) {
        _state.value = reduce(_state.value, action)
        when (action) {
            is RouteListAction.DateSelected -> launchSync(_state.value.inFlightSyncId, action.millis)
            is RouteListAction.RetryRequested -> launchSync(_state.value.inFlightSyncId, _state.value.selectedDateMillis)
            is RouteListAction.SaveRequested -> launchEffect { effectHandler.save(action.item) }
            is RouteListAction.DeleteRequested -> launchEffect { effectHandler.remove(action.item.uid) }
            is RouteListAction.RestoreRequested -> launchEffect { effectHandler.save(action.item) }
            else -> Unit
        }
    }

    /** Читает сохранённые маршруты с диска при старте. */
    fun load() {
        launchEffect { effectHandler.load() }
    }

    private fun launchSync(requestId: Long, dateMillis: Long) {
        scope.launch {
            val result = effectHandler.sync(requestId, dateMillis)
            _state.value = reduce(_state.value, result)
        }
    }

    private fun launchEffect(block: suspend () -> Unit) {
        scope.launch { block() }
    }
}
