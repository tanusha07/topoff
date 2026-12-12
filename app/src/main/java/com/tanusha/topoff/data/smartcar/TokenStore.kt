package com.tanusha.topoff.data.smartcar

import android.content.Context
import androidx.core.content.edit

/** Remembers the Smartcar login between app launches. (Plain prefs for now; encrypt before Play Store.) */
class TokenStore(context: Context) {
    private val prefs = context.getSharedPreferences("smartcar", Context.MODE_PRIVATE)

    var accessToken: String?
        get() = prefs.getString("access", null)
        set(v) = prefs.edit { putString("access", v) }

    /** Smartcar's id for the person who connected their car (returned by the Connect page). */
    var userId: String?
        get() = prefs.getString("userId", null)
        set(v) = prefs.edit { putString("userId", v) }

    var expiresAtMillis: Long
        get() = prefs.getLong("expires", 0L)
        set(v) = prefs.edit { putLong("expires", v) }

    var vehicleId: String?
        get() = prefs.getString("vehicle", null)
        set(v) = prefs.edit { putString("vehicle", v) }

    /** Last known fuel % and odometer, used to spot a fill-up. */
    var lastFuelPercent: Float
        get() = prefs.getFloat("lastFuel", -1f)
        set(v) = prefs.edit { putFloat("lastFuel", v) }

    var lastOdometerMiles: Int
        get() = prefs.getInt("lastOdo", -1)
        set(v) = prefs.edit { putInt("lastOdo", v) }

    var lastSyncMillis: Long
        get() = prefs.getLong("lastSync", 0L)
        set(v) = prefs.edit { putLong("lastSync", v) }

    /** One-time code we put in the Connect link; the redirect must bring it back. Survives the app being killed while the browser is open. */
    var pendingState: String?
        get() = prefs.getString("pendingState", null)
        set(v) = prefs.edit { putString("pendingState", v) }

    val isConnected: Boolean get() = userId != null

    fun clear() = prefs.edit { clear() }
}
