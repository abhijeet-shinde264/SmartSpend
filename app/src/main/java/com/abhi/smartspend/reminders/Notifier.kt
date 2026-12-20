package com.abhi.smartspend.reminders

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.abhi.smartspend.MainActivity
import com.abhi.smartspend.R
import com.abhi.smartspend.data.Notice

object Notifier {
    const val CHANNEL_ID = "emi_reminders"

    fun ensureChannel(ctx: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "EMI reminders", NotificationManager.IMPORTANCE_HIGH)
            .apply { description = "A reminder the day before each EMI is debited" }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** False when the user denied the permission or switched notifications off for the app. */
    fun canPost(ctx: Context): Boolean = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    /** Returns false if nothing was shown. Reusing the same [id] replaces an earlier copy instead of duplicating it. */
    @SuppressLint("MissingPermission") // canPost() checks the permission
    fun show(ctx: Context, id: Int, notice: Notice): Boolean {
        if (!canPost(ctx)) return false
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notice.title)
            .setContentText(notice.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notice.body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
        return true
    }
}