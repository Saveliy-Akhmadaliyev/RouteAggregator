package com.example.route_aggregator.parser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.TimeUnit

// Простейшее хранилище кук в памяти на время одного цикла запроса
private class SessionCookieJar : CookieJar {
    private val cookiesMap = mutableMapOf<String, Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (cookie in cookies) {
            cookiesMap[cookie.name] = cookie
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return cookiesMap.values.toList()
    }
}

suspend fun fetchActualRacesHtml(
    fromId: String,
    toId: String,
    date: String
): String = withContext(Dispatchers.IO) {

    // Обратите внимание: в браузере Referer был без даты!
    val baseRouteUrl = "https://e-traffic.ru"
    val ajaxUrl = "https://e-traffic.ru"
    val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:161.0) Gecko/20100101 Firefox/161.0"

    val client = OkHttpClient.Builder()
        .followRedirects(false) // Отключаем авто-редирект, чтобы видеть код ответа 302 сразу
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // 1. Заходим на базовую страницу маршрута и руками забираем Set-Cookie и токен
    val initialRequest = Request.Builder()
        .url(baseRouteUrl)
        .header("User-Agent", userAgent)
        .build()

    var sessionCookie = ""
    val csrfToken = client.newCall(initialRequest).execute().use { response ->
        val html = response.body?.string() ?: throw IOException("Пустой HTML")

        // Вытаскиваем session_id напрямую из заголовков ответа
        val rawCookies = response.headers("Set-Cookie")
        sessionCookie = rawCookies.joinToString("; ") { it.substringBefore(";") }

        val tokenRegex = Regex("""'X-Csrf-Token'\s*:\s*'([a-f0-9]+)'""")
        tokenRegex.find(html)?.groupValues?.get(1)
            ?: throw IOException("Не удалось найти X-Csrf-Token")
    }

    // 2. Отправляем POST-запрос, принудительно передавая Cookie строкой
    val formBody = FormBody.Builder()
        .add("dispatch_point_id", fromId)
        .add("arrival_point_id", toId)
        .add("dispatch_date", date)
        .build()

    val ajaxRequest = Request.Builder()
        .url(ajaxUrl)
        .post(formBody)
        .header("User-Agent", userAgent)
        .header("Cookie", sessionCookie) // Принудительно передаём куку!
        .header("Accept", "text/html, */*; q=0.01")
        .header("X-Requested-With", "XMLHttpRequest")
        .header("X-Csrf-Token", csrfToken)
        .header("Origin", "https://e-traffic.ru")
        .header("Referer", baseRouteUrl)
        .build()

    client.newCall(ajaxRequest).execute().use { ajaxResponse ->
        if (ajaxResponse.code == 302) {
            throw IOException("Редирект на ${ajaxResponse.header("Location")}. Переданные куки: $sessionCookie")
        }
        if (!ajaxResponse.isSuccessful) {
            throw IOException("Ошибка AJAX-запроса: ${ajaxResponse.code}")
        }
        return@withContext ajaxResponse.body?.string() ?: throw IOException("Пустой AJAX-ответ")
    }
}
