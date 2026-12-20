package com.abhi.smartspend

import android.app.Application
import com.abhi.smartspend.data.AppDb
import com.abhi.smartspend.data.Repo
import com.abhi.smartspend.data.SettingsStore
import com.abhi.smartspend.reminders.Notifier
import com.abhi.smartspend.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SmartSpendApp : Application() {

    lateinit var repo: Repo

    private val appScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        repo = Repo(
            AppDb.create(this),
            SettingsStore(this)
        )

        Notifier.ensureChannel(this)

        appScope.launch {

            // Create default categories without sample transactions.
            repo.ensureDefaultCategories()

            val prefs = repo.settings.reminderPrefs.first()

            if (prefs.enabled) {
                ReminderScheduler.schedule(
                    this@SmartSpendApp,
                    prefs.hour,
                    prefs.minute,
                    replace = false
                )
            }
        }
    }
}