package com.tanusha.topoff.data.smartcar

import android.net.Uri
import android.util.Base64
import com.tanusha.topoff.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** What the car reports right now. */
data class VehicleStatus(
    val vehicleId: String,
    val make: String,
    val model: String,
    val year: Int,
    val fuelPercent: Float,      // 0..100
    val rangeMiles: Double?,
    val odometerMiles: Int,
    val latitude: Double?,
    val longitude: Double?
)

/**
 * Talks to Smartcar with plain HTTP (no extra libraries).
 * Docs: https://smartcar.com/docs
 */
class SmartcarClient(private val tokens: TokenStore) {

    companion object {
        /** Shown on the dashboard's Application details tab; used by the Connect login page. */
        const val APPLICATION_ID = BuildConfig.SMARTCAR_APPLICATION_ID
        /** From the API credentials tab (client_…); used only to exchange/refresh tokens. */
        const val CLIENT_ID = BuildConfig.SMARTCAR_CLIENT_ID
        private const val CLIENT_SECRET = BuildConfig.SMARTCAR_CLIENT_SECRET
        val REDIRECT_URI = "sc$APPLICATION_ID://exchange"
        private const val SCOPE = "read_vehicle_info read_fuel read_odometer read_location"

        /** "simulated" = Smartcar's fake cars (what we use for now). "live" = real cars. */
        const val MODE = "simulated"

        val isConfigured: Boolean get() = APPLICATION_ID.isNotBlank() && CLIENT_ID.isNotBlank() && CLIENT_SECRET.isNotBlank()

        /** The web page where the user logs in to their car brand and approves TopOff. */
        fun connectUrl(state: String): Uri = Uri.parse("https://connect.smartcar.com/oauth/authorize")
            .buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("application_id", APPLICATION_ID)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("mode", MODE)
            .appendQueryParameter("state", state)
            .build()
    }

    /** Step 2 of login: swap the one-time code Smartcar gave us for tokens we can keep. */
    suspend fun exchangeCode(code: String) = withContext(Dispatchers.IO) {
        val body = "grant_type=authorization_code&code=${Uri.encode(code)}&redirect_uri=${Uri.encode(REDIRECT_URI)}"
        val json = postToken(body)
        saveTokens(json)
    }

    private suspend fun refreshIfNeeded() = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() < tokens.expiresAtMillis - 60_000 && tokens.accessToken != null) return@withContext
        val refresh = tokens.refreshToken ?: error("Not connected")
        val json = postToken("grant_type=refresh_token&refresh_token=${Uri.encode(refresh)}")
        saveTokens(json)
    }

    private fun saveTokens(json: JSONObject) {
        tokens.accessToken = json.getString("access_token")
        tokens.refreshToken = json.getString("refresh_token")
        tokens.expiresAtMillis = System.currentTimeMillis() + json.getLong("expires_in") * 1000
    }

    private fun postToken(body: String): JSONObject {
        val conn = (URL("https://auth.smartcar.com/oauth/token").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            val basic = Base64.encodeToString("$CLIENT_ID:$CLIENT_SECRET".toByteArray(), Base64.NO_WRAP)
            setRequestProperty("Authorization", "Basic $basic")
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        conn.outputStream.use { it.write(body.toByteArray()) }
        return readJson(conn)
    }

    /** Reads everything we need from the first vehicle on the account. */
    suspend fun fetchStatus(): VehicleStatus = withContext(Dispatchers.IO) {
        refreshIfNeeded()
        val vehicleId = tokens.vehicleId ?: run {
            val list = get("/vehicles").getJSONArray("vehicles")
            if (list.length() == 0) error("No vehicle on this Smartcar account")
            list.getString(0).also { tokens.vehicleId = it }
        }
        val info = get("/vehicles/$vehicleId")
        val fuel = get("/vehicles/$vehicleId/fuel")
        val odo = get("/vehicles/$vehicleId/odometer")
        val loc = runCatching { get("/vehicles/$vehicleId/location") }.getOrNull()

        VehicleStatus(
            vehicleId = vehicleId,
            make = info.optString("make"),
            model = info.optString("model"),
            year = info.optInt("year"),
            fuelPercent = (fuel.optDouble("percentRemaining", 0.0) * 100).toFloat(),
            rangeMiles = fuel.optDouble("range").takeIf { !it.isNaN() },
            odometerMiles = odo.getDouble("distance").toInt(),
            latitude = loc?.optDouble("latitude"),
            longitude = loc?.optDouble("longitude")
        )
    }

    private fun get(path: String): JSONObject {
        val conn = (URL("https://api.smartcar.com/v2.0$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer ${tokens.accessToken}")
            setRequestProperty("SC-Unit-System", "imperial")   // miles, not km
        }
        return readJson(conn)
    }

    private fun readJson(conn: HttpURLConnection): JSONObject {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        if (code !in 200..299) error("Smartcar error $code: $text")
        return JSONObject(text)
    }
}
