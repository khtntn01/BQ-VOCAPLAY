package com.example.lockscreen

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.InitialSentencePatterns
import com.example.utils.ReminderAlertManager
import org.json.JSONArray
import kotlin.random.Random

data class LockScreenWordItem(
    val word: String,
    val pronunciation: String,
    val meaning: String,
    val partOfSpeech: String = "",
    val example: String = "",
    val translation: String = ""
)

data class LockScreenSentenceItem(
    val structure: String,
    val spokenText: String,
    val pronunciation: String,
    val meaning: String,
    val example: String = "",
    val exampleTranslation: String = ""
)

object LockScreenPrefs {
    const val PREFS_NAME = "app_prefs"
    const val KEY_ENABLED = "lock_screen_enabled"
    const val KEY_SHOW_WORD = "lock_screen_show_word"
    const val KEY_SHOW_SENTENCE = "lock_screen_show_sentence"

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun showWord(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SHOW_WORD, true)
    }

    fun showSentence(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SHOW_SENTENCE, true)
    }

    fun loadAllWords(context: Context): List<LockScreenWordItem> {
        val list = mutableListOf<LockScreenWordItem>()
        try {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(ReminderAlertManager.KEY_CACHED_WORDS_JSON, null)
            if (!raw.isNullOrBlank()) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val w = obj.optString("word")
                    val m = obj.optString("meaning")
                    if (w.isNotBlank() && m.isNotBlank()) {
                        list.add(
                            LockScreenWordItem(
                                word = w,
                                pronunciation = obj.optString("pronunciation"),
                                meaning = m,
                                partOfSpeech = obj.optString("partOfSpeech"),
                                example = obj.optString("example"),
                                translation = obj.optString("translation")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        if (list.isEmpty()) {
            list.addAll(
                listOf(
                    LockScreenWordItem(
                        word = "serendipity",
                        pronunciation = "/ˌser.ənˈdɪp.ə.ti/",
                        meaning = "sự tình cờ may mắn",
                        partOfSpeech = "(n) Danh từ",
                        example = "Finding her old diary was a happy serendipity.",
                        translation = "Tìm lại cuốn nhật ký cũ của cô ấy là một sự tình cờ may mắn."
                    ),
                    LockScreenWordItem(
                        word = "explore",
                        pronunciation = "/ɪkˈsplɔːr/",
                        meaning = "khám phá, thám hiểm",
                        partOfSpeech = "(v) Động từ",
                        example = "We decided to explore the ancient forest.",
                        translation = "Chúng tôi quyết định thám hiểm khu rừng cổ kính."
                    ),
                    LockScreenWordItem(
                        word = "innovative",
                        pronunciation = "/ˈɪn.ə.və.tɪv/",
                        meaning = "sáng tạo, đổi mới",
                        partOfSpeech = "(adj) Tính từ",
                        example = "The company is known for its innovative designs.",
                        translation = "Công ty nổi tiếng với các thiết kế đổi mới sáng tạo."
                    )
                )
            )
        }
        return list
    }

    fun loadAllSentences(context: Context): List<LockScreenSentenceItem> {
        val list = mutableListOf<LockScreenSentenceItem>()
        try {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(ReminderAlertManager.KEY_CACHED_SENTENCES_JSON, null)
            if (!raw.isNullOrBlank()) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val s = obj.optString("structure")
                    val m = obj.optString("meaning")
                    if (s.isNotBlank() && m.isNotBlank()) {
                        list.add(
                            LockScreenSentenceItem(
                                structure = s,
                                spokenText = obj.optString("spokenText", s),
                                pronunciation = obj.optString("pronunciation"),
                                meaning = m,
                                example = obj.optString("example"),
                                exampleTranslation = obj.optString("exampleTranslation")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        if (list.isEmpty()) {
            InitialSentencePatterns.defaultList.forEach { s ->
                list.add(
                    LockScreenSentenceItem(
                        structure = s.structure,
                        spokenText = s.example.ifBlank { s.spokenStructure },
                        pronunciation = s.pronunciation,
                        meaning = s.meaning,
                        example = s.example,
                        exampleTranslation = s.exampleTranslation
                    )
                )
            }
        }
        return list
    }

    fun pickRandomPair(context: Context): Pair<LockScreenWordItem?, LockScreenSentenceItem?> {
        val wantWord = showWord(context)
        val wantSent = showSentence(context)
        val word = if (wantWord) loadAllWords(context).randomOrNull() else null
        val sent = if (wantSent) loadAllSentences(context).randomOrNull() else null
        return Pair(word, sent)
    }
}

class LockScreenService : Service() {

    private var screenReceiver: BroadcastReceiver? = null
    private var lastTriggerTimeMs: Long = 0L

    companion object {
        private const val SERVICE_CHANNEL_ID = "lock_screen_service_channel"
        private const val CARD_CHANNEL_ID = "lock_screen_card_channel"
        private const val SERVICE_NOTIF_ID = 3101
        private const val CARD_NOTIF_ID = 3102

        fun start(context: Context) {
            try {
                val intent = Intent(context, LockScreenService::class.java)
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, LockScreenService::class.java)
                context.stopService(intent)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(CARD_NOTIF_ID)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun syncServiceState(context: Context) {
            if (LockScreenPrefs.isEnabled(context) &&
                (LockScreenPrefs.showWord(context) || LockScreenPrefs.showSentence(context))
            ) {
                start(context)
            } else {
                stop(context)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startForegroundSafely()
        registerScreenReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!LockScreenPrefs.isEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundSafely()
        if (screenReceiver == null) {
            registerScreenReceiver()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        try {
            screenReceiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {}
        screenReceiver = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val serviceChannel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "Chạy nền thẻ học màn hình khóa",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Giữ chế độ hiển thị từ vựng/mẫu câu khi bật sáng màn hình khóa hoạt động"
                setShowBadge(false)
            }
            nm.createNotificationChannel(serviceChannel)

            val cardChannel = NotificationChannel(
                CARD_CHANNEL_ID,
                "Thẻ Từ vựng / Mẫu câu trên màn hình khóa",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Hiển thị nhanh từ vựng hoặc mẫu câu tiếng Anh trước khi mở khóa điện thoại"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(cardChannel)
        }
    }

    private fun startForegroundSafely() {
        val openSettingsIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            3101,
            openSettingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val modeText = when {
            LockScreenPrefs.showWord(this) && LockScreenPrefs.showSentence(this) -> "Từ vựng & Mẫu câu"
            LockScreenPrefs.showWord(this) -> "Chỉ Từ vựng"
            LockScreenPrefs.showSentence(this) -> "Chỉ Mẫu câu"
            else -> "Đã tạm tắt nội dung"
        }

        val notif = NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("BQ VocaPlay • Màn hình khóa đang bật")
            .setContentText("Sẵn sàng hiển thị: $modeText khi bật sáng màn hình")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setContentIntent(pi)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(SERVICE_NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(SERVICE_NOTIF_ID, notif)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun registerScreenReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_ON -> onScreenTurnedOn(context)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(receiver, filter)
            }
            screenReceiver = receiver
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun onScreenTurnedOn(context: Context) {
        if (!LockScreenPrefs.isEnabled(context)) return
        if (!LockScreenPrefs.showWord(context) && !LockScreenPrefs.showSentence(context)) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerTimeMs < 1500L) return
        lastTriggerTimeMs = now

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = km?.isKeyguardLocked ?: true
        if (!isLocked) return

        val (word, sentence) = LockScreenPrefs.pickRandomPair(context)
        if (word == null && sentence == null) return

        val lockIntent = Intent(context, LockScreenWordActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra("from_screen_on", true)
            putExtra("random_seed", Random.nextInt(1, 100000))
            if (word != null) {
                putExtra("word_text", word.word)
                putExtra("word_ipa", word.pronunciation)
                putExtra("word_meaning", word.meaning)
                putExtra("word_pos", word.partOfSpeech)
                putExtra("word_example", word.example)
                putExtra("word_translation", word.translation)
            }
            if (sentence != null) {
                putExtra("sent_structure", sentence.structure)
                putExtra("sent_spoken", sentence.spokenText)
                putExtra("sent_ipa", sentence.pronunciation)
                putExtra("sent_meaning", sentence.meaning)
                putExtra("sent_example", sentence.example)
                putExtra("sent_translation", sentence.exampleTranslation)
            }
        }

        // Always update public lock-screen notification (works on all OEMs & acts as full-screen fallback)
        postLockScreenNotification(context, lockIntent, word, sentence)

        // Launch full card directly over lock screen when allowed (Overlay permission on Android 10+)
        val canLaunchDirectly = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Settings.canDrawOverlays(context)
        if (canLaunchDirectly) {
            try {
                context.startActivity(lockIntent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun postLockScreenNotification(
        context: Context,
        lockIntent: Intent,
        word: LockScreenWordItem?,
        sentence: LockScreenSentenceItem?
    ) {
        try {
            val pi = PendingIntent.getActivity(
                context,
                3102,
                lockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = when {
                word != null && sentence != null -> "📚 ${word.word}  •  💬 Mẫu câu mới"
                word != null -> "📚 ${word.word} ${word.pronunciation}".trim()
                sentence != null -> "💬 ${sentence.structure}"
                else -> "BQ VocaPlay"
            }

            val body = buildString {
                if (word != null) {
                    append("${word.word} (${word.meaning})")
                }
                if (sentence != null) {
                    if (isNotEmpty()) append("\n")
                    append("${sentence.structure}")
                    if (sentence.pronunciation.isNotBlank()) append(" ${sentence.pronunciation}")
                    append(" — ${sentence.meaning}")
                }
            }

            val notif = NotificationCompat.Builder(context, CARD_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body).setBigContentTitle(title))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setSilent(true)
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true)
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(CARD_NOTIF_ID, notif)
        } catch (_: Exception) {}
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.MY_PACKAGE_REPLACED"
        ) {
            LockScreenService.syncServiceState(context)
        }
    }
}
