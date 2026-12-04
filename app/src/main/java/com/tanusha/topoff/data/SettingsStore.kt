package com.tanusha.topoff.data

import android.content.Context
import androidx.core.content.edit

/**
 * The user's own choices. Kept apart from TokenStore so that disconnecting the car
 * (which wipes the login) doesn't also forget the tank size.
 */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Tank size in gallons; turns a fuel-% jump into gallons. Default is a typical sedan. */
    var tankGallons: Float
        get() = prefs.getFloat("tank", 13f)
        set(v) = prefs.edit { putFloat("tank", v) }

    /** Check the car in the background every 15 minutes. */
    var autoSync: Boolean
        get() = prefs.getBoolean("autoSync", true)
        set(v) = prefs.edit { putBoolean("autoSync", v) }

    /** We ask for the notification permission only once; Android decides after that. */
    var notificationsAsked: Boolean
        get() = prefs.getBoolean("notifAsked", false)
        set(v) = prefs.edit { putBoolean("notifAsked", v) }
}
