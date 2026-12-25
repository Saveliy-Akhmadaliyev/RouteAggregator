package com.example.routeaggregator.data.remote.todo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * HTTP-клиент объектного хранилища курса (hive.mrdekk.ru/todo).
 *
 * Добавляет Bearer-токен ко всем запросам через перехватчик и возвращает сырое
 * тело ответа строкой; разбор тела — в [TodoParser]. Ошибки HTTP превращаются в
 * [TodoApiException] с флагом `isUnsynchronized` для `400 unsynchronizedData`.
 */
class TodoClient(
    token: String,
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
            chain.proceed(request)
        }
        .build()

    /** `GET /objects` — все объекты пользователя и текущая ревизия. */
    suspend fun getAll(): String = execute {
        Request.Builder()
            .url("${BASE_URL}objects")
            .get()
            .build()
    }

    /** `POST /objects` — создаёт объект с клиентским id. */
    suspend fun create(revision: Long, body: String): String = execute {
        Request.Builder()
            .url("${BASE_URL}objects")
            .header("X-Last-Known-Revision", revision.toString())
            .post(body.toRequestBody(jsonMediaType))
            .build()
    }

    /** `PUT /objects/{id}` — полностью заменяет объект. */
    suspend fun update(id: String, revision: Long, body: String): String = execute {
        Request.Builder()
            .url("${BASE_URL}objects/$id")
            .header("X-Last-Known-Revision", revision.toString())
            .put(body.toRequestBody(jsonMediaType))
            .build()
    }

    /** `DELETE /objects/{id}` — удаляет объект (создаёт tombstone). */
    suspend fun delete(id: String, revision: Long): String = execute {
        Request.Builder()
            .url("${BASE_URL}objects/$id")
            .header("X-Last-Known-Revision", revision.toString())
            .delete()
            .build()
    }

    private suspend fun execute(requestFactory: () -> Request): String = withContext(Dispatchers.IO) {
        client.newCall(requestFactory()).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (response.isSuccessful) {
                bodyText
            } else {
                val message = parseErrorBody(bodyText)
                throw TodoApiException(
                    statusCode = response.code,
                    isUnsynchronized = message?.contains(UNSYNCHRONIZED_ERROR) == true,
                    message = message ?: "Ошибка HTTP ${response.code}",
                )
            }
        }
    }

    private companion object {
        const val BASE_URL = "https://hive.mrdekk.ru/todo/"
        const val UNSYNCHRONIZED_ERROR = "unsynchronizedData"
    }
}
