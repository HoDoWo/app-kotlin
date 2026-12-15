package com.hodowo.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hodowo.MainActivity
import com.hodowo.R

/**
 * Puts the notices in the phone's notification bar (Android framework, not unit tested:
 * the choices are in [PhoneNotificationPlan]).
 */
class PhoneNotifier(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    /** False until the user allows notifications (Android 13+) or turns them all off. */
    fun canPost(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && manager.areNotificationsEnabled()
    }

    /** The four channels, with names in the app language (created again when it changes). */
    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val system = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            channel(PhoneChannel.ENERGY, R.string.notif_channel_energy, R.string.notif_channel_energy_body,
                NotificationManager.IMPORTANCE_LOW),
            channel(PhoneChannel.ORDERS, R.string.notif_channel_orders, R.string.notif_channel_orders_body,
                NotificationManager.IMPORTANCE_HIGH),
            channel(PhoneChannel.MESSAGES, R.string.notif_channel_messages, R.string.notif_channel_messages_body,
                NotificationManager.IMPORTANCE_HIGH),
            channel(PhoneChannel.OFFERS, R.string.notif_channel_offers, R.string.notif_channel_offers_body,
                NotificationManager.IMPORTANCE_LOW)
        )
        system.createNotificationChannels(channels)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun channel(which: PhoneChannel, name: Int, description: Int, importance: Int) =
        NotificationChannel(which.id, context.getString(name), importance).apply {
            this.description = context.getString(description)
        }

    fun post(notices: List<PhoneNotice>) {
        // Checked here, in the same function as notify(), as Android lint expects.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!manager.areNotificationsEnabled()) return
        notices.forEach { notice ->
            val notification = NotificationCompat.Builder(context, notice.channel.id)
                .setSmallIcon(R.drawable.ic_stat_hodowo)
                .setContentTitle(notice.title)
                .setContentText(notice.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(notice.body))
                .setContentIntent(openApp(notice.notificationId))
                .setAutoCancel(true)
                // The hourly update of the energy advice changes the text without ringing.
                .setOnlyAlertOnce(true)
                .setSilent(!notice.alert)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .build()
            try {
                manager.notify(notice.notificationId, notification)
            } catch (e: SecurityException) {
                // The permission was revoked in the meantime: nothing to show.
                return
            }
        }
    }

    /** Tapping opens the app on the bell's list, where each item opens its screen. */
    private fun openApp(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_OPEN_NOTIFICATIONS, true)
        return PendingIntent.getActivity(
            context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_OPEN_NOTIFICATIONS = "com.hodowo.OPEN_NOTIFICATIONS"
    }
}
