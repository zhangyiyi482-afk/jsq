package com.example.jsqapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class WeatherFragment : Fragment() {

    private lateinit var weatherContainer: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvError: TextView
    private lateinit var tvWeatherTitle: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_weather, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        weatherContainer = view.findViewById(R.id.weatherContainer)
        progressBar = view.findViewById(R.id.progressWeather)
        tvError = view.findViewById(R.id.tvWeatherError)
        tvWeatherTitle = view.findViewById(R.id.tvWeatherTitle)
        tvWeatherTitle.text = getString(
            R.string.weather_title_with_city,
            WeatherApiHelper.CITY_NAME
        )

        view.findViewById<Button>(R.id.btnRefreshWeather).setOnClickListener {
            loadWeather()
        }

        loadWeather()
    }

    private fun loadWeather() {
        progressBar.visibility = View.VISIBLE
        tvError.visibility = View.GONE
        weatherContainer.removeAllViews()

        lifecycleScope.launch {
            val result = WeatherApiHelper.fetchThreeDayForecast()
            progressBar.visibility = View.GONE

            result.onSuccess { days ->
                days.forEach { day ->
                    addWeatherCard(day)
                }
            }.onFailure {
                tvError.visibility = View.VISIBLE
                tvError.text = getString(R.string.weather_error) + "\n" + it.message
            }
        }
    }

    private fun addWeatherCard(day: WeatherDay) {
        val card = layoutInflater.inflate(R.layout.item_weather_day, weatherContainer, false)
        card.findViewById<TextView>(R.id.tvDate).text = "日期：${day.date}"
        card.findViewById<TextView>(R.id.tvDayWeather).text = "白天天气：${day.textDay}"
        card.findViewById<TextView>(R.id.tvNightWeather).text = "夜间天气：${day.textNight}"
        card.findViewById<TextView>(R.id.tvTemp).text =
            "温度：${day.tempMin}℃ ~ ${day.tempMax}℃"
        card.findViewById<TextView>(R.id.tvHumidity).text = "相对湿度：${day.humidity}%"
        card.findViewById<TextView>(R.id.tvWind).text =
            "风向风力：${day.windDir} ${day.windScale}级"
        card.findViewById<TextView>(R.id.tvPrecip).text = "降水量：${day.precip} mm"
        card.findViewById<TextView>(R.id.tvPressure).text = "大气压强：${day.pressure} hPa"
        weatherContainer.addView(card)
    }
}
