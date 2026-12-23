package com.example.routeaggregator.ui.screens

import com.example.routeaggregator.domain.model.RouteItem

/**
 * Все способы изменить главный экран.
 *
 * Иерархия намеренно `sealed` и без ветки `else` в [reduce], чтобы компилятор
 * заставлял обрабатывать каждый новый случай. Действия делятся на две группы:
 * намерения пользователя и ответы хранилища.
 */
sealed class RouteListAction {

    /** Пользователь выбрал дату поездки на экране календаря. */
    data class DateSelected(val millis: Long) : RouteListAction()

    /** Пользователь нажал «Повторить» после ошибки. */
    data object RetryRequested : RouteListAction()

    /** Пользователь нажал «+» — создание нового маршрута. */
    data object AddRequested : RouteListAction()

    /** Пользователь сменил цвет маршрута (на любом экране). */
    data class CustomColorChanged(val color: Long) : RouteListAction()

    /** Пользователь выбрал режим сортировки списка. */
    data class SortModeSelected(val mode: SortMode) : RouteListAction()

    /** Пользователь изменил фильтр «отправление не раньше». */
    data class DepartureFromChanged(val millis: Long?) : RouteListAction()

    /** Пользователь изменил фильтр «прибытие не позже». */
    data class ArrivalUntilChanged(val millis: Long?) : RouteListAction()

    /** Пользователь свайпнул маршрут — удаление. */
    data class DeleteRequested(val item: RouteItem) : RouteListAction()

    /** Пользователь нажал «Отменить» в снекбаре после удаления. */
    data class RestoreRequested(val item: RouteItem) : RouteListAction()

    /** Пользователь сохранил маршрут на экране редактирования. */
    data class SaveRequested(val item: RouteItem) : RouteListAction()

    /** Ответ хранилища: маршруты прочитаны с диска. */
    data class Loaded(val routes: List<RouteItem>) : RouteListAction()

    /** Ответ хранилища: синхронизация завершена. */
    data class Synced(val requestId: Long, val routes: List<RouteItem>) : RouteListAction()

    /** Ответ хранилища: синхронизация не удалась. */
    data class SyncFailed(val requestId: Long, val message: String) : RouteListAction()

    /** Ответ хранилища: маршрут сохранён. */
    data class Saved(val routes: List<RouteItem>) : RouteListAction()

    /** Ответ хранилища: маршрут удалён. */
    data class Removed(val routes: List<RouteItem>) : RouteListAction()
}
