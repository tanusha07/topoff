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
    val fuelPercent: Float?,     // 0..100, null when the car sent no fuel level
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
        /** A stalled request must not hold the sync lock forever. */
        private const val TIMEOUT_MS = 15_000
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
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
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

    /**
     * Reads everything we need from the user's first connected vehicle (Smartcar API v3).
     * Docs: https://smartcar.com/docs/api-reference/list-connections and /list-signals
     */
    suspend fun fetchStatus(): VehicleStatus = withContext(Dispatchers.IO) {
        val token = appToken()
        val userId = tokens.userId ?: error("Not connected")

        // 1) Which vehicle? (the list defaults to live cars, so ask for our mode explicitly)
        val connections = get(
            "/connections?filter[userId]=${Uri.encode(userId)}&filter[vehicle.mode]=$MODE&page[size]=10",
            token, userId
        ).getJSONArray("data")
        if (connections.length() == 0) error("No vehicle connected for this user")
        val first = connections.getJSONObject(0)
        val vehicleId = first.getJSONObject("relationships").getJSONObject("vehicle").getJSONObject("data").getString("id")
        tokens.vehicleId = vehicleId
        val attrs = first.getJSONObject("attributes").optJSONObject("vehicle")

        // 2) All signals in one call.
        val signals = get("/vehicles/$vehicleId/signals?page[size]=100", token, userId).getJSONArray("data")
        val byCode = HashMap<String, JSONObject>()
        for (i in 0 until signals.length()) {
            val a = signals.getJSONObject(i).getJSONObject("attributes")
            val body = a.optJSONObject("body") ?: continue
            byCode[a.getString("code")] = body
        }
        val fuel = byCode["internalcombustionengine-fuellevel"]
        val range = byCode["internalcombustionengine-range"]
        val odo = byCode["odometer-traveleddistance"] ?: error("Vehicle did not report an odometer")
        val loc = byCode["location-preciselocation"]

        VehicleStatus(
            vehicleId = vehicleId,
            make = attrs?.optString("make") ?: "",
            model = attrs?.optString("model") ?: "",
            year = attrs?.optInt("year") ?: 0,
            fuelPercent = fuel?.takeIf { it.has("value") && !it.isNull("value") }?.optDouble("value")?.toFloat(),
            rangeMiles = range?.let { toMiles(it) },
            odometerMiles = toMiles(odo).toInt(),
            latitude = loc?.optDouble("latitude"),
            longitude = loc?.optDouble("longitude")
        )
    }

    /** Smartcar reports distances in km unless told otherwise; we show miles. */
    private fun toMiles(body: JSONObject): Double {
        val v = body.optDouble("value", 0.0)
        return when (body.optString("unit").lowercase()) {
            "mi", "mile", "miles" -> v
            else -> v * 0.621371
        }
    }

    private fun get(path: String, token: String, userId: String): JSONObject {
        val conn = (URL("https://vehicle.api.smartcar.com/v3$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("sc-user-id", userId)   // which connected user's cars
            setRequestProperty("Accept", "application/json")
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
