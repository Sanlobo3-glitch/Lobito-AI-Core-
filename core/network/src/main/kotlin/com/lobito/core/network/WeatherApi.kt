package com.lobito.core.network

// Richard: Hemos eliminado los imports de Retrofit para saltar el error de kapt en Termux
interface WeatherApi {
    suspend fun getCurrentWeather(
        city: String,
        apiKey: String = "",
        units: String = "metric",
        lang: String = "es"
    ): WeatherResponse
}

data class WeatherResponse(
    val main: Main,
    val weather: List<Weather>,
    val name: String
)

data class Main(
    val temp: Double
)

data class Weather(
    val description: String,
    val icon: String
)
