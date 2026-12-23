package com.example.routeaggregator.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Держатель состояния главного экрана.
 *
 * Принимает действие от представления, прогоняет его через [reduce] и, если
 * действие требует данных, запускает эффект через [RouteEffectHandler]. Ответ
 * хранилища снова проходит через [reduce]. Всё изменение состояния — в одном
 * месте, в представлении прямых присваиваний нет.
 */
class RouteListStore(
    private val effectHandler: RouteEffectHandler,
    private val scope: CoroutineScope,
    initialState: RouteListState
) {
    var state by mutableStateOf(initialState)
        private set

    /** Принимает действие и направляет его по одному из двух путей. */
    fun dispatch(action: RouteListAction) {
        state = reduce(state, action)
        when (action) {
            is RouteListAction.DateSelected -> launchSync(state.inFlightSyncId, action.millis)
            is RouteListAction.RetryRequested -> launchSync(state.inFlightSyncId, state.selectedDateMillis)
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
        launchEffect { effectHandler.sync(requestId, dateMillis) }
    }

    private fun launchEffect(block: suspend () -> RouteListAction) {
        scope.launch {
            val result = block()
            state = reduce(state, result)
        }
    }
}
