package com.tanusha.topoff.data.smartcar

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tanusha.topoff.MainActivity
import com.tanusha.topoff.R
import com.tanusha.topoff.model.FillUp

/** Posts "Fill-up detected" notifications. Tapping one opens the app's price dialog for that fill-up. */
object FillUpNotifier {
    private const val CHANNEL_ID = "fill_ups"

    /** Extra on the tap intent: which fill-up to ask the price for. */
    const val EXTRA_FILL_UP_ID = "fillUpId"

    /** Android 8+ needs a "channel" (a category the user can mute in Settings). Safe to call many times. */
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "Fill-ups", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "When TopOff notices you filled the tank"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun notifyFillUp(context: Context, fillUp: FillUp) {
        if (!canNotify(context)) return
        createChannel(context)

        val tap = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_FILL_UP_ID, fillUp.id)
        val pending = PendingIntent.getActivity(
            context, fillUp.id.toInt(), tap,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = "Fill-up detected: ~${fillUp.gallons} gal at ${fillUp.station}. Tap to set the price"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fuel)
            .setContentTitle("Fill-up detected")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(fillUp.id.toInt(), notification)
    }

    /** On Android 13+ the user must have said yes to the permission; otherwise just check they're not muted. */
    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
