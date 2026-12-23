package com.example.routeaggregator.ui.screens

/**
 * Исполнитель действий: чистая функция `(State, Action) -> State`.
 *
 * Единственное место, где меняется состояние экрана. Побочных эффектов нет,
 * поэтому функцию можно тестировать без Android и без реального хранилища.
 * В `when` нет ветки `else` — компилятор напоминает о каждом необработанном
 * действии.
 */
fun reduce(state: RouteListState, action: RouteListAction): RouteListState = when (action) {
    is RouteListAction.DateSelected -> state.copy(
        selectedDateMillis = action.millis,
        isLoading = true,
        error = null,
        inFlightSyncId = state.inFlightSyncId + 1,
        // Фильтры привязаны к выбранной дате — при её смене сбрасываем, чтобы
        // порог не «устарел» и не отфильтровал всё расписание новой даты.
        departureFromMillis = null,
        arrivalUntilMillis = null
    )

    is RouteListAction.RetryRequested -> state.copy(
        isLoading = true,
        error = null,
        inFlightSyncId = state.inFlightSyncId + 1
    )

    is RouteListAction.AddRequested -> state.copy(customColor = DEFAULT_COLOR_ARGB)

    is RouteListAction.CustomColorChanged -> state.copy(customColor = action.color)

    is RouteListAction.SortModeSelected -> state.copy(sortMode = action.mode)

    is RouteListAction.DepartureFromChanged -> state.copy(departureFromMillis = action.millis)

    is RouteListAction.ArrivalUntilChanged -> state.copy(arrivalUntilMillis = action.millis)

    // Список изменится, когда вернётся ответ хранилища (Removed/Saved).
    is RouteListAction.DeleteRequested -> state
    is RouteListAction.RestoreRequested -> state
    is RouteListAction.SaveRequested -> state

    is RouteListAction.Loaded -> state.copy(routes = action.routes, isLoaded = true)

    is RouteListAction.Synced ->
        if (action.requestId != state.inFlightSyncId) {
            // Устаревший ответ: пришёл запрос, запущенный раньше текущего — игнорируем.
            state
        } else {
            state.copy(routes = action.routes, isLoading = false, isLoaded = true, error = null)
        }

    is RouteListAction.SyncFailed ->
        if (action.requestId != state.inFlightSyncId) {
            state
        } else {
            state.copy(isLoading = false, error = action.message)
        }

    is RouteListAction.Saved -> state.copy(routes = action.routes)

    is RouteListAction.Removed -> state.copy(routes = action.routes)
}
