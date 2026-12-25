package com.example.routeaggregator.data.remote.todo

/**
 * Ошибка обращения к бэкенду курса.
 *
 * [isUnsynchronized] — сервер вернул `400 unsynchronizedData`: ревизия клиента
 * устарела, данные изменили с другого устройства. В этом случае нужно заново
 * прочитать список и повторить операцию.
 */
class TodoApiException(
    val statusCode: Int?,
    val isUnsynchronized: Boolean,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
