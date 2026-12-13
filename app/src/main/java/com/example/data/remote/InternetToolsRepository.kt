package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WeatherForecastDay(
    val dateLabel: String,
    val maxTempC: Double,
    val minTempC: Double,
    val condition: String
)

data class WeatherReport(
    val city: String,
    val country: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val condition: String,
    val daily: List<WeatherForecastDay>
)

data class NewsHeadline(
    val title: String,
    val link: String,
    val pubDate: String
)

class InternetToolsRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeatherByCity(city: String): Result<WeatherReport> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(city.trim().ifEmpty { "Karachi" }, "UTF-8")
            val geoReq = Request.Builder()
                .url("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                .get()
                .build()

            val (lat, lon, resolvedCity, country) = client.newCall(geoReq).execute().use { res ->
                if (!res.isSuccessful) error("Geocoding HTTP ${res.code}")
                val json = JSONObject(res.body?.string().orEmpty())
                val results = json.optJSONArray("results")
                if (results == null || results.length() == 0) {
                    error("City '$city' not found")
                }
                val first = results.getJSONObject(0)
                Quad(
                    first.getDouble("latitude"),
                    first.getDouble("longitude"),
                    first.optString("name", city),
                    first.optString("country", "")
                )
            }

            fetchWeatherByCoords(lat, lon, resolvedCity, country)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchWeatherByCoords(
        lat: Double,
        lon: Double,
        cityLabel: String = "Current Location",
        countryLabel: String = ""
    ): Result<WeatherReport> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=5"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Weather HTTP ${res.code}")
                val root = JSONObject(res.body?.string().orEmpty())
                val current = root.getJSONObject("current")
                val dailyObj = root.getJSONObject("daily")
                val dates = dailyObj.getJSONArray("time")
                val maxArr = dailyObj.getJSONArray("temperature_2m_max")
                val minArr = dailyObj.getJSONArray("temperature_2m_min")
                val codeArr = dailyObj.getJSONArray("weather_code")

                val days = (0 until dates.length()).map { i ->
                    WeatherForecastDay(
                        dateLabel = dates.getString(i),
                        maxTempC = maxArr.getDouble(i),
                        minTempC = minArr.getDouble(i),
                        condition = wmoCodeToCondition(codeArr.getInt(i))
                    )
                }

                Result.success(
                    WeatherReport(
                        city = cityLabel,
                        country = countryLabel,
                        temperatureC = current.getDouble("temperature_2m"),
                        feelsLikeC = current.optDouble("apparent_temperature", current.getDouble("temperature_2m")),
                        humidityPercent = current.optInt("relative_humidity_2m", 50),
                        windKmh = current.optDouble("wind_speed_10m", 0.0),
                        condition = wmoCodeToCondition(current.optInt("weather_code", 0)),
                        daily = days
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun convertCurrency(amount: Double, from: String, to: String): Result<Double> =
        withContext(Dispatchers.IO) {
            try {
                val f = from.trim().uppercase()
                val t = to.trim().uppercase()
                if (f == t) return@withContext Result.success(amount)
                // Frankfurter supports major currencies; if PKR is requested we fetch USD base & compute fallback rate or check rates
                val url = "https://api.frankfurter.app/latest?amount=$amount&from=$f&to=$t"
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        // Fallback to open.er-api.com which includes PKR, AED, SAR, etc.
                        return@withContext convertViaOpenErApi(amount, f, t)
                    }
                    val json = JSONObject(res.body?.string().orEmpty())
                    val rates = json.optJSONObject("rates")
                    if (rates != null && rates.has(t)) {
                        Result.success(rates.getDouble(t))
                    } else {
                        convertViaOpenErApi(amount, f, t)
                    }
                }
            } catch (e: Exception) {
                convertViaOpenErApi(amount, from.trim().uppercase(), to.trim().uppercase())
            }
        }

    private fun convertViaOpenErApi(amount: Double, from: String, to: String): Result<Double> {
        return try {
            val req = Request.Builder()
                .url("https://open.er-api.com/v6/latest/$from")
                .get()
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Currency API HTTP ${res.code}")
                val json = JSONObject(res.body?.string().orEmpty())
                val rates = json.getJSONObject("rates")
                if (!rates.has(to)) error("Currency code $to not supported")
                Result.success(amount * rates.getDouble(to))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchNewsHeadlines(): Result<List<NewsHeadline>> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://feeds.bbci.co.uk/news/world/rss.xml")
                .get()
                .build()
            val xml = client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("News HTTP ${res.code}")
                res.body?.string().orEmpty()
            }
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            val items = mutableListOf<NewsHeadline>()
            var inItem = false
            var title = ""
            var link = ""
            var pubDate = ""
            var currentTag = ""

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && items.size < 12) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name
                        if (currentTag == "item") {
                            inItem = true
                            title = ""
                            link = ""
                            pubDate = ""
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inItem) {
                            when (currentTag) {
                                "title" -> title += parser.text
                                "link" -> link += parser.text
                                "pubDate" -> pubDate += parser.text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "item" && inItem) {
                            if (title.isNotBlank()) {
                                items.add(NewsHeadline(title.trim(), link.trim(), pubDate.trim()))
                            }
                            inItem = false
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun triggerSmartHomeWebhook(
        webhookUrl: String,
        bearerToken: String,
        deviceName: String,
        deviceType: String,
        powerOn: Boolean,
        level: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (webhookUrl.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No smart home webhook URL configured."))
        }
        try {
            val payload = JSONObject().apply {
                put("device", deviceName)
                put("type", deviceType)
                put("powerOn", powerOn)
                put("level", level)
            }.toString()
            val builder = Request.Builder()
                .url(webhookUrl.trim())
                .post(payload.toRequestBody("application/json".toMediaType()))
            if (bearerToken.isNotBlank()) {
                builder.addHeader("Authorization", "Bearer ${bearerToken.trim()}")
            }
            client.newCall(builder.build()).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Webhook HTTP ${res.code}"))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun evaluateMathExpression(expr: String): Result<Double> {
        return try {
            val clean = expr.replace("×", "*").replace("÷", "/").replace(" ", "")
            if (clean.isEmpty()) error("Empty expression")
            Result.success(MathParser(clean).parse())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun wmoCodeToCondition(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private class MathParser(private val str: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw IllegalArgumentException("Unexpected character: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Invalid expression")
            }
            return x
        }
    }
}
