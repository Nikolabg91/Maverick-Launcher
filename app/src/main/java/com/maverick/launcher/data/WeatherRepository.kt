package com.maverick.launcher.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class Weather(val temperature: Int, val code: Int, val city: String)

data class City(val name: String, val latitude: String, val longitude: String) {
    companion object {
        val BEOGRAD = City("Beograd", "44.8125", "20.4612")
    }
}

/** Trenutno vreme sa Open-Meteo (besplatno, bez API kljuca). */
class WeatherRepository {
    suspend fun fetch(city: City = City.BEOGRAD): Weather = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&current=temperature_2m,weather_code",
        )
        val conn = url.openConnection() as HttpURLConnection
        val body = try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
        val current = JSONObject(body).getJSONObject("current")
        Weather(
            temperature = current.getDouble("temperature_2m").roundToInt(),
            code = current.getInt("weather_code"),
            city = city.name,
        )
    }
}
