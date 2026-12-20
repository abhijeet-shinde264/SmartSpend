package com.abhi.smartspend.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.abhi.smartspend.SmartSpendApp
import com.abhi.smartspend.data.EmiLogic
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Runs once a day, even when the app is closed. Notifies about EMIs debited tomorrow. */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        val repo = (applicationContext as SmartSpendApp).repo
        if (!repo.settings.reminderPrefs.first().enabled) {
            Result.success()
        } else {
            val today = LocalDate.now()
            val snap = repo.reminderSnapshot(today)
            val notice = EmiLogic.notificationFor(today, snap.emis, snap.paid, snap.balanceMinor)
            if (notice != null) {
                // Same id for the same "tomorrow", so a retry never shows it twice.
                Notifier.show(applicationContext, today.plusDays(1).toEpochDay().toInt(), notice)
            }
            Result.success()
        }
    } catch (e: Exception) {
        Result.retry()
    }
}