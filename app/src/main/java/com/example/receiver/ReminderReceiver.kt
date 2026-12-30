package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.utils.ReminderAlertManager
import com.example.utils.ReminderScheduler

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(ReminderScheduler.PREFS_NAME, Context.MODE_PRIVATE)
        val type = intent.getStringExtra("reminder_type")
            ?: prefs.getString(ReminderScheduler.KEY_REMINDER_TYPE, "popup")
            ?: "popup"
        val soundSource = intent.getStringExtra("reminder_sound_source")
            ?: prefs.getString(ReminderScheduler.KEY_REMINDER_SOUND_SOURCE, ReminderAlertManager.SOUND_SOURCE_ALARM)
            ?: ReminderAlertManager.SOUND_SOURCE_ALARM
        val customMessage = intent.getStringExtra("reminder_custom_message")
            ?: prefs.getString(ReminderScheduler.KEY_REMINDER_MESSAGE, "")
            ?: ""
        val isTest = intent.getBooleanExtra("is_test", false)

        if (!isTest) {
            val cal = java.util.Calendar.getInstance()
            val dateKey = String.format(
                java.util.Locale.US,
                "%04d-%02d-%02d",
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            )
            val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val m = cal.get(java.util.Calendar.MINUTE)
            if (!ReminderAlertManager.shouldTriggerForMinute(dateKey, h, m)) {
                return
            }
        }

        val finalMessage = customMessage.ifBlank {
            "Hãy dành 5-10 phút ôn luyện từ vựng hôm nay để duy trì chuỗi lửa Streak và nhớ từ vựng vĩnh viễn nhé! 🔥"
        }

        // Trigger in-app Popup Alert & Sound Player (alarm bell / MP3 / recorded voice)
        ReminderAlertManager.triggerReminderAlert(
            context = context,
            type = type,
            soundSource = soundSource,
            customMessage = finalMessage
        )

        val currentAlert = ReminderAlertManager.activeAlert.value
        val notifExtras = buildString {
            append(finalMessage)
            currentAlert?.featuredWord?.let { w ->
                append("\n📚 Từ vựng: ${w.word}")
                if (w.pronunciation.isNotBlank()) append(" ${w.pronunciation}")
                append(" — ${w.meaning}")
            }
            currentAlert?.featuredSentence?.let { s ->
                append("\n💬 Mẫu câu: ${s.structure}")
                if (s.pronunciation.isNotBlank()) append(" ${s.pronunciation}")
                append(" — ${s.meaning}")
            }
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = if (type == "sound") "daily_study_reminder_alarm_v2" else "daily_study_reminder_popup_v2"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = if (type == "sound") {
                "Chuông báo nhắc nhở ôn luyện"
            } else {
                "Popup biểu ngữ nhắc nhở ôn tập"
            }
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(channelId, channelName, importance).apply {
                description = "Thông báo nhắc nhở ôn luyện từ vựng hàng ngày kèm biểu tượng ứng dụng"
                enableVibration(true)
                if (type == "popup") {
                    setSound(null, null)
                }
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("from_reminder_notification", true)
            putExtra("reminder_type", type)
            putExtra("reminder_sound_source", soundSource)
            putExtra("reminder_custom_message", finalMessage)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (type == "sound") {
            "⏰ Chuông báo ôn luyện từ vựng!"
        } else {
            "📚 Nhắc nhở ôn tập - BQ VocaPlay"
        }

        val appIconBitmap = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_custom)
                ?: BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher)
        } catch (_: Exception) {
            null
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(notifExtras)
            .setSubText("BQ VocaPlay • Nhắc nhở ôn tập")
            .setStyle(NotificationCompat.BigTextStyle().bigText(notifExtras).setBigContentTitle(title))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(if (type == "sound") NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)

        if (appIconBitmap != null) {
            builder.setLargeIcon(appIconBitmap)
        }

        builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)

        try {
            notificationManager.notify(2001, builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Reschedule for tomorrow
        val enabled = prefs.getBoolean(ReminderScheduler.KEY_REMINDER_ENABLED, false)
        if (enabled) {
            val hour = prefs.getInt(ReminderScheduler.KEY_REMINDER_HOUR, 20)
            val minute = prefs.getInt(ReminderScheduler.KEY_REMINDER_MINUTE, 0)
            val savedType = prefs.getString(ReminderScheduler.KEY_REMINDER_TYPE, "popup") ?: "popup"
            ReminderScheduler.scheduleReminder(context, hour, minute, savedType, soundSource, finalMessage)
        }
    }
}
