package com.example.jsqapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class WeatherDay(
    val date: String,
    val textDay: String,
    val textNight: String,
    val tempMax: String,
    val tempMin: String,
    val humidity: String,
    val windDir: String,
    val windScale: String,
    val precip: String,
    val pressure: String
)

object WeatherApiHelper {

    // 在和风天气控制台 → 设置 中查看你的 API Host
    // 格式类似：abc1234xyz.def.qweatherapi.com（不要加 https://）
    const val API_HOST = "p94ewujnhf.re.qweatherapi.com"

    const val API_KEY = "33a68693ffd3410784a27173234ea3c4"
    const val LOCATION_ID = "101180101" // 郑州
    const val CITY_NAME = "郑州"

    private val client = OkHttpClient()

    suspend fun fetchThreeDayForecast(): Result<List<WeatherDay>> = withContext(Dispatchers.IO) {
        try {
            if (API_HOST.contains("请替换")) {
                return@withContext Result.failure(
                    Exception("请先在 WeatherApiHelper.kt 中填写你的 API Host")
                )
            }

            val url = "https://$API_HOST/v7/weather/3d?location=$LOCATION_ID"
            val request = Request.Builder()
                .url(url)
                .addHeader("X-QW-Api-Key", API_KEY)
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext Result.failure(
                Exception("响应为空")
            )

            val json = JSONObject(body)

            if (json.has("error")) {
                val error = json.getJSONObject("error")
                val title = error.optString("title", "请求失败")
                val detail = error.optString("detail", body)
                return@withContext Result.failure(Exception("$title: $detail"))
            }

            if (json.optString("code") != "200") {
                return@withContext Result.failure(
                    Exception("API 错误码: ${json.optString("code", "未知")}")
                )
            }

            val dailyArray = json.getJSONArray("daily")
            val list = mutableListOf<WeatherDay>()
            for (i in 0 until dailyArray.length()) {
                val item = dailyArray.getJSONObject(i)
                list.add(
                    WeatherDay(
                        date = item.optString("fxDate"),
                        textDay = item.optString("textDay"),
                        textNight = item.optString("textNight"),
                        tempMax = item.optString("tempMax"),
                        tempMin = item.optString("tempMin"),
                        humidity = item.optString("humidity"),
                        windDir = item.optString("windDirDay"),
                        windScale = item.optString("windScaleDay"),
                        precip = item.optString("precip"),
                        pressure = item.optString("pressure")
                    )
                )
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
