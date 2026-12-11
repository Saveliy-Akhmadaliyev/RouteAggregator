package com.example.routeaggregator.data.remote.etraffic

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Клиент сайта e-traffic.ru.
 *
 * Содержит два способа получения HTML:
 * - [fetchScheduleHtml] — обычный GET страницы расписания;
 * - [fetchActualRacesHtml] — AJAX-запрос с cookie и CSRF-токеном.
 */
object ETrafficClient {
    private const val BASE_URL = "https://e-traffic.ru"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:161.0) Gecko/20100101 Firefox/161.0"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Загружает HTML страницы расписания.
     *
     * @param date дата в формате "DD.MM.YYYY".
     */
    suspend fun fetchScheduleHtml(
        fromId: String,
        toId: String,
        date: String
    ): String = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/depot/$fromId/$toId/$date"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Ошибка сервера: ${response.code}")
            }
            response.body?.string() ?: throw IOException("Пустой ответ")
        }
    }

    /**
     * Загружает HTML через AJAX-запрос: сначала получает cookie и X-Csrf-Token,
     * затем отправляет POST с параметрами маршрута.
     */
    suspend fun fetchActualRacesHtml(
        fromId: String,
        toId: String,
        date: String
    ): String = withContext(Dispatchers.IO) {
        val noRedirectClient = OkHttpClient.Builder()
            .followRedirects(false)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val initialRequest = Request.Builder()
            .url(BASE_URL)
            .header("User-Agent", USER_AGENT)
            .build()

        var sessionCookie = ""
        val csrfToken = noRedirectClient.newCall(initialRequest).execute().use { response ->
            val html = response.body?.string() ?: throw IOException("Пустой HTML")

            sessionCookie = response.headers("Set-Cookie")
                .joinToString("; ") { it.substringBefore(";") }

            val tokenRegex = Regex("""'X-Csrf-Token'\s*:\s*'([a-f0-9]+)'""")
            tokenRegex.find(html)?.groupValues?.get(1)
                ?: throw IOException("Не удалось найти X-Csrf-Token")
        }

        val formBody = FormBody.Builder()
            .add("dispatch_point_id", fromId)
            .add("arrival_point_id", toId)
            .add("dispatch_date", date)
            .build()

        val ajaxRequest = Request.Builder()
            .url(BASE_URL)
            .post(formBody)
            .header("User-Agent", USER_AGENT)
            .header("Cookie", sessionCookie)
            .header("Accept", "text/html, */*; q=0.01")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("X-Csrf-Token", csrfToken)
            .header("Origin", BASE_URL)
            .header("Referer", BASE_URL)
            .build()

        noRedirectClient.newCall(ajaxRequest).execute().use { response ->
            if (response.code == 302) {
                throw IOException(
                    "Редирект на ${response.header("Location")}. Переданные куки: $sessionCookie"
                )
            }
            if (!response.isSuccessful) {
                throw IOException("Ошибка AJAX-запроса: ${response.code}")
            }
            response.body?.string() ?: throw IOException("Пустой AJAX-ответ")
        }
    }
}
