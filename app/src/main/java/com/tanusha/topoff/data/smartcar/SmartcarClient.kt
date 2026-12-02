package com.tanusha.topoff.data.smartcar

import android.net.Uri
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
            .appendQueryParameter("response_type", "none")   // 2026 model: Connect returns user_id, not a code
            .appendQueryParameter("application_id", APPLICATION_ID)
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("mode", MODE)
            .appendQueryParameter("state", state)
            .build()
    }

    /** Step 2 of login: remember who connected. Tokens are application-level now (see appToken). */
    fun completeConnect(userId: String) {
        tokens.userId = userId
        tokens.vehicleId = null
    }

    /**
     * Application access token (OAuth 2.0 client credentials). Valid 1 hour, no refresh token.
     * Docs: https://smartcar.com/docs/api-reference/authorization/request-access-token
     */
    private suspend fun appToken(): String = withContext(Dispatchers.IO) {
        val cached = tokens.accessToken
        if (cached != null && System.currentTimeMillis() < tokens.expiresAtMillis - 60_000) return@withContext cached
        val conn = (URL("https://iam.smartcar.com/oauth2/token").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        val body = "grant_type=client_credentials&client_id=${Uri.encode(CLIENT_ID)}&client_secret=${Uri.encode(CLIENT_SECRET)}"
        conn.outputStream.use { it.write(body.toByteArray()) }
        val json = readJson(conn)
        tokens.accessToken = json.getString("access_token")
        tokens.expiresAtMillis = System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000
        tokens.accessToken!!
    }

    /** Reads everything we need from the first vehicle on the account. */
    suspend fun fetchStatus(): VehicleStatus = withContext(Dispatchers.IO) {
        val token = appToken()
        val userId = tokens.userId ?: error("Not connected")
        val vehicleId = tokens.vehicleId ?: run {
            val list = get("/vehicles", token, userId).getJSONArray("vehicles")
            if (list.length() == 0) error("No vehicle on this Smartcar account")
            list.getString(0).also { tokens.vehicleId = it }
        }
        val info = get("/vehicles/$vehicleId", token, userId)
        val fuel = get("/vehicles/$vehicleId/fuel", token, userId)
        val odo = get("/vehicles/$vehicleId/odometer", token, userId)
        val loc = runCatching { get("/vehicles/$vehicleId/location", token, userId) }.getOrNull()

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

    private fun get(path: String, token: String, userId: String): JSONObject {
        val conn = (URL("https://api.smartcar.com/v2.0$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("sc-user-id", userId)           // which connected user's cars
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
