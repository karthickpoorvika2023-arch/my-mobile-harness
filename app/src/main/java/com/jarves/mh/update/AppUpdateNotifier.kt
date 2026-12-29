package com.jarves.mh.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.jarves.mh.MainActivity
import com.jarves.mh.R

/**
 * Posts a native Android "Update" notification whenever a newer MH Custom GitHub Release
 * is detected. Tapping the notification or its "Update Now" action immediately opens the app
 * and triggers 1-tap download + unzip + signature verification + in-place install.
 */
object AppUpdateNotifier {
    const val CHANNEL_ID = "mh_app_updates"
    const val NOTIFICATION_ID = 4109
    private const val PREFS_NAME = "mh_update_notifier"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version_code"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notifications when a new MH Custom update is ready to install"
        }
        manager.createNotificationChannel(channel)
    }

    fun showUpdateAvailable(context: Context, info: AppUpdateInfo, force: Boolean = false) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!force && prefs.getLong(KEY_LAST_NOTIFIED_VERSION, -1L) == info.versionCode) {
            return
        }
        ensureChannel(context)

        val updateIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_INSTALL_APP_UPDATE
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent = PendingIntent.getActivity(context, NOTIFICATION_ID, updateIntent, flags)

        val summary = info.notes
            .lineSequence()
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .firstOrNull { it.isNotBlank() }
            ?.take(120)
            ?: "உடனடியாக அப்டேட் செய்யத் தயாராக உள்ளது."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("MH Custom Update Ready (v${info.versionName})")
            .setContentText("தட்டினால் உடனடியாக அப்டேட் ஆகும் · $summary")
            .setStyle(NotificationCompat.BigTextStyle().bigText("தட்டினால் உடனடியாக அப்டேட் ஆகும் (download முடிந்தது!)\n$summary"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(0, "Update", pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            prefs.edit().putLong(KEY_LAST_NOTIFIED_VERSION, info.versionCode).apply()
        }
    }

    fun dismiss(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
