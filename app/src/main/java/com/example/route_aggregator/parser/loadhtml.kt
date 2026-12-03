import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

suspend fun fetchHtmlFromETraffic(
    fromId: String,     // для Екатеринбурга это "ekaterinburg"
    toId: String,       // для Кировграда это "24573", для Невьянска "82412"
    date: String        // формат "DD.MM.YYYY", например "31.10.2026"
): String = withContext(Dispatchers.IO) {

    // Формируем URL: https://e-traffic.ru/depot/ekaterinburg/24573/31.10.2026
    val url = "https://e-traffic.ru/depot/$fromId/$toId/$date"

    Log.d("PARSER_TEST", "URL ${url}")

    val client = OkHttpClient().newBuilder()
        .connectTimeout(30, TimeUnit.SECONDS) // Ждем подключения до 30 сек
        .readTimeout(30, TimeUnit.SECONDS)    // Ждем скачивания ответа до 30 сек
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val request = Request.Builder()
        .url(url)
        // Добавляем User-Agent, чтобы сайт не думал, что мы бот
        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
        .build()

    client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            throw IOException("Ошибка сервера: ${response.code}")
        }
        // Получаем HTML
        return@withContext response.body?.string() ?: throw IOException("Пустой ответ")
    }
}