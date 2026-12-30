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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.InitialSentencePatterns
import com.example.utils.ReminderAlertManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.json.JSONArray
import kotlin.random.Random

data class LockScreenWordItem(
    val word: String,
    val pronunciation: String,
    val meaning: String,
    val partOfSpeech: String = "",
    val example: String = "",
    val translation: String = "",
    val topic: String = "",
    val level: String = "",
    val learnedStatus: String = "NEW",
    val isFavorite: Boolean = false
)

data class LockScreenSentenceItem(
    val structure: String,
    val spokenText: String,
    val pronunciation: String,
    val meaning: String,
    val example: String = "",
    val exampleTranslation: String = "",
    val topic: String = "",
    val level: String = "",
    val isFavorite: Boolean = false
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

    suspend fun loadAllWordsFromDbOrCache(context: Context): List<LockScreenWordItem> {
        try {
            val dbWords = AppDatabase.getDatabase(context).wordDao().getAllWords().firstOrNull()
            if (!dbWords.isNullOrEmpty()) {
                return dbWords.map { w ->
                    LockScreenWordItem(
                        word = w.word,
                        pronunciation = w.pronunciation,
                        meaning = w.meaning,
                        partOfSpeech = w.displayPartOfSpeech,
                        example = w.example,
                        translation = w.translation,
                        topic = w.topic,
                        level = w.level,
                        learnedStatus = w.learnedStatus,
                        isFavorite = w.isFavorite
                    )
                }
            }
        } catch (_: Exception) {}
        return loadAllWords(context)
    }

    suspend fun loadAllSentencesFromDbOrCache(context: Context): List<LockScreenSentenceItem> {
        try {
            val dbSents = AppDatabase.getDatabase(context).sentencePatternDao().getAllSentencePatterns().firstOrNull()
            if (!dbSents.isNullOrEmpty()) {
                return dbSents.map { s ->
                    LockScreenSentenceItem(
                        structure = s.structure,
                        spokenText = s.example.ifBlank { s.spokenStructure },
                        pronunciation = s.pronunciation,
                        meaning = s.meaning,
                        example = s.example,
                        exampleTranslation = s.exampleTranslation,
                        topic = s.topic,
                        level = s.level,
                        isFavorite = s.isFavorite
                    )
                }
            }
        } catch (_: Exception) {}
        return loadAllSentences(context)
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
                                translation = obj.optString("translation"),
                                topic = obj.optString("topic"),
                                level = obj.optString("level"),
                                learnedStatus = obj.optString("learnedStatus", "NEW"),
                                isFavorite = obj.optBoolean("isFavorite", false)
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
                        translation = "Tìm lại cuốn nhật ký cũ của cô ấy là một sự tình cờ may mắn.",
                        topic = "Daily Conversation",
                        level = "Advanced"
                    ),
                    LockScreenWordItem(
                        word = "explore",
                        pronunciation = "/ɪkˈsplɔːr/",
                        meaning = "khám phá, thám hiểm",
                        partOfSpeech = "(v) Động từ",
                        example = "We decided to explore the ancient forest.",
                        translation = "Chúng tôi quyết định thám hiểm khu rừng cổ kính.",
                        topic = "Travel",
                        level = "Intermediate"
                    ),
                    LockScreenWordItem(
                        word = "innovative",
                        pronunciation = "/ˈɪn.ə.və.tɪv/",
                        meaning = "sáng tạo, đổi mới",
                        partOfSpeech = "(adj) Tính từ",
                        example = "The company is known for its innovative designs.",
                        translation = "Công ty nổi tiếng với các thiết kế đổi mới sáng tạo.",
                        topic = "Business",
                        level = "Advanced"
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
                                exampleTranslation = obj.optString("exampleTranslation"),
                                topic = obj.optString("topic"),
                                level = obj.optString("level"),
                                isFavorite = obj.optBoolean("isFavorite", false)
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
                        exampleTranslation = s.exampleTranslation,
                        topic = s.topic,
                        level = s.level,
                        isFavorite = s.isFavorite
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

    fun statusLabel(status: String): String {
        return when (status.uppercase()) {
            "MASTERED" -> "Đã thuộc ✅"
            "REVIEW" -> "Cần ôn 🔁"
            "LEARNING" -> "Đang học 📖"
            else -> "Từ mới ✨"
        }
    }
}

class LockScreenService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var screenReceiver: BroadcastReceiver? = null
    private var lastTriggerTimeMs: Long = 0L
    private var pendingScreenOffRunnable: Runnable? = null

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
        pendingScreenOffRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingScreenOffRunnable = null
        try {
            screenReceiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {}
        screenReceiver = null
        serviceScope.cancel()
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
                description = "Hiển thị đầy đủ từ vựng hoặc mẫu câu tiếng Anh trước khi mở khóa điện thoại"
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
            .setContentText("Sẵn sàng hiển thị đầy đủ: $modeText ngay khi sáng màn hình")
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
                    Intent.ACTION_SCREEN_OFF -> onScreenTurnedOff(context)
                    Intent.ACTION_SCREEN_ON -> onScreenTurnedOn(context)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(receiver, filter)
            }
            screenReceiver = receiver
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun onScreenTurnedOff(context: Context) {
        if (!LockScreenPrefs.isEnabled(context)) return
        if (!LockScreenPrefs.showWord(context) && !LockScreenPrefs.showSentence(context)) return

        // Pre-prepare & show card while screen is OFF (turnScreenOn=false so screen stays off)
        // That way the FULL learning card is ALREADY rendered the exact millisecond the user wakes the screen!
        pendingScreenOffRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null && !pm.isInteractive) {
                triggerLockScreenDisplay(context, forceFresh = true, onlyIfNotInteractive = true)
            }
        }
        pendingScreenOffRunnable = r
        mainHandler.postDelayed(r, 350L)
    }

    private fun onScreenTurnedOn(context: Context) {
        pendingScreenOffRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingScreenOffRunnable = null

        if (!LockScreenPrefs.isEnabled(context)) return
        if (!LockScreenPrefs.showWord(context) && !LockScreenPrefs.showSentence(context)) return

        // If our card was already pre-launched on SCREEN_OFF and is visible, just keep it there cleanly!
        if (LockScreenWordActivity.isVisible) {
            return
        }

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = km == null || km.isKeyguardLocked || km.isDeviceLocked
        if (!isLocked) return

        triggerLockScreenDisplay(context, forceFresh = true, onlyIfNotInteractive = false)
    }

    private fun triggerLockScreenDisplay(
        context: Context,
        forceFresh: Boolean,
        onlyIfNotInteractive: Boolean
    ) {
        val now = System.currentTimeMillis()
        if (!forceFresh && now - lastTriggerTimeMs < 1200L) return
        if (onlyIfNotInteractive && now - lastTriggerTimeMs < 800L) return
        lastTriggerTimeMs = now

        serviceScope.launch {
            val wantWord = LockScreenPrefs.showWord(context)
            val wantSent = LockScreenPrefs.showSentence(context)
            val words = if (wantWord) LockScreenPrefs.loadAllWordsFromDbOrCache(context) else emptyList()
            val sentences = if (wantSent) LockScreenPrefs.loadAllSentencesFromDbOrCache(context) else emptyList()

            val word = words.randomOrNull()
            val sentence = sentences.randomOrNull()
            if (word == null && sentence == null) return@launch

            val lockIntent = Intent(context, LockScreenWordActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                putExtra("from_screen_event", true)
                putExtra("random_seed", Random.nextInt(1, 100000))
                if (word != null) {
                    putExtra("word_text", word.word)
                    putExtra("word_ipa", word.pronunciation)
                    putExtra("word_meaning", word.meaning)
                    putExtra("word_pos", word.partOfSpeech)
                    putExtra("word_example", word.example)
                    putExtra("word_translation", word.translation)
                    putExtra("word_topic", word.topic)
                    putExtra("word_level", word.level)
                    putExtra("word_status", word.learnedStatus)
                }
                if (sentence != null) {
                    putExtra("sent_structure", sentence.structure)
                    putExtra("sent_spoken", sentence.spokenText)
                    putExtra("sent_ipa", sentence.pronunciation)
                    putExtra("sent_meaning", sentence.meaning)
                    putExtra("sent_example", sentence.example)
                    putExtra("sent_translation", sentence.exampleTranslation)
                    putExtra("sent_topic", sentence.topic)
                    putExtra("sent_level", sentence.level)
                }
            }

            // Always update public lock-screen notification with FULL details (great fallback on strict OEMs)
            postLockScreenNotification(context, lockIntent, word, sentence)

            val canLaunchDirectly = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Settings.canDrawOverlays(context)
            if (canLaunchDirectly) {
                mainHandler.post {
                    try {
                        context.startActivity(lockIntent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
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
                word != null && sentence != null -> "📚 ${word.word}  •  💬 ${sentence.structure}"
                word != null -> "📚 ${word.word} ${word.partOfSpeech} ${word.pronunciation}".replace(Regex("\\s+"), " ").trim()
                sentence != null -> "💬 ${sentence.structure}"
                else -> "BQ VocaPlay"
            }

            val fullBody = buildString {
                if (word != null) {
                    append("📚 TỪ VỰNG: ${word.word}")
                    if (word.partOfSpeech.isNotBlank()) append(" (${word.partOfSpeech})")
                    if (word.pronunciation.isNotBlank()) append("\nPhiên âm: ${word.pronunciation}")
                    append("\nNghĩa: ${word.meaning}")
                    if (word.example.isNotBlank()) {
                        append("\nVí dụ: ${word.example}")
                        if (word.translation.isNotBlank()) append("\nDịch: ${word.translation}")
                    }
                    if (word.topic.isNotBlank() || word.level.isNotBlank()) {
                        append("\n[${listOf(word.topic, word.level).filter { it.isNotBlank() }.joinToString(" • ")}]")
                    }
                }
                if (sentence != null) {
                    if (isNotEmpty()) append("\n\n")
                    append("💬 MẪU CÂU: ${sentence.structure}")
                    if (sentence.pronunciation.isNotBlank()) append("\nPhiên âm: ${sentence.pronunciation}")
                    append("\nNghĩa: ${sentence.meaning}")
                    if (sentence.example.isNotBlank()) {
                        append("\nVí dụ: ${sentence.example}")
                        if (sentence.exampleTranslation.isNotBlank()) append("\nDịch: ${sentence.exampleTranslation}")
                    }
                    if (sentence.topic.isNotBlank() || sentence.level.isNotBlank()) {
                        append("\n[${listOf(sentence.topic, sentence.level).filter { it.isNotBlank() }.joinToString(" • ")}]")
                    }
                }
            }

            val notif = NotificationCompat.Builder(context, CARD_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(fullBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody).setBigContentTitle(title))
                .setPriority(NotificationCompat.PRIORITY_MAX)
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
