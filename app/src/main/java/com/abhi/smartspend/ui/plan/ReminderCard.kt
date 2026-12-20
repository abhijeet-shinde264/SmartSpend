package com.abhi.smartspend.ui.plan

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abhi.smartspend.SmartSpendApp
import com.abhi.smartspend.data.Notice
import com.abhi.smartspend.data.ReminderPrefs
import com.abhi.smartspend.data.ReminderTime
import com.abhi.smartspend.reminders.Notifier
import com.abhi.smartspend.reminders.ReminderScheduler
import com.abhi.smartspend.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderCard() {
    val ctx = LocalContext.current
    val settings = remember { (ctx.applicationContext as SmartSpendApp).repo.settings }
    val prefs by settings.reminderPrefs.collectAsStateWithLifecycle(ReminderPrefs(true, 9, 0))
    val scope = rememberCoroutineScope()
    var allowed by remember { mutableStateOf(Notifier.canPost(ctx)) }
    var showTime by remember { mutableStateOf(false) }

    // Re-check when the user comes back from system settings.
    DisposableEffect(ctx) {
        val owner = ctx as? LifecycleOwner
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) allowed = Notifier.canPost(ctx)
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = Notifier.canPost(ctx)
    }

    fun update(enabled: Boolean = prefs.enabled, hour: Int = prefs.hour, minute: Int = prefs.minute) {
        scope.launch {
            settings.setReminder(enabled, hour, minute)
            if (enabled) ReminderScheduler.schedule(ctx, hour, minute, replace = true)
            else ReminderScheduler.cancel(ctx)
        }
    }

    fun openNotificationSettings() {
        ctx.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        )
    }

    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Sheet)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("EMI reminders", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = prefs.enabled, onCheckedChange = { update(enabled = it) })
            }
            Text(
                "A notification the day before each EMI is debited, even when the app is closed.",
                style = MaterialTheme.typography.bodyMedium, color = InkSoft
            )

            if (prefs.enabled) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reminder time", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { showTime = true }) { Text(ReminderTime.format(prefs.hour, prefs.minute)) }
                }
            }

            if (!allowed) {
                Text(
                    "Notifications are off for SmartSpend, so reminders can't appear.",
                    style = MaterialTheme.typography.bodyMedium, color = Red
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else openNotificationSettings()
                    }) { Text("Allow") }
                    OutlinedButton(onClick = { openNotificationSettings() }) { Text("Open settings") }
                }
            }

            OutlinedButton(
                onClick = {
                    val ok = Notifier.show(
                        ctx, 1,
                        Notice("Phone EMI ₹3,000 is debited tomorrow", "This is a test. Real reminders look like this.")
                    )
                    if (!ok) Toast.makeText(ctx, "Turn on notifications first", Toast.LENGTH_SHORT).show()
                },
                Modifier.fillMaxWidth()
            ) { Text("Send test notification") }

            HorizontalDivider(color = Hairline)
            Text(
                "Some phones (Xiaomi, Oppo, Vivo, OnePlus, Samsung) pause background apps. If reminders arrive late, " +
                        "open App info → Battery and set SmartSpend to Unrestricted.",
                style = MaterialTheme.typography.labelMedium, color = InkSoft
            )
            TextButton(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                )
            }) { Text("Open app settings") }
        }
    }

    if (showTime) {
        val state = rememberTimePickerState(initialHour = prefs.hour, initialMinute = prefs.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTime = false },
            title = { Text("Reminder time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = { update(hour = state.hour, minute = state.minute); showTime = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } }
        )
    }
}