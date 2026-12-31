package com.example.lockscreen

import android.app.ActivityOptions
import android.app.AlarmManager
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
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.InitialSentencePatterns
import com.example.utils.ReminderAlertManager
import kotlinx.coroutines.flow.firstOrNull
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    const val KEY_LAST_EVENT_LOG = "lock_screen_last_event_log"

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

    fun writeLog(context: Context, message: String) {
        try {
            val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_EVENT_LOG, "[$ts] $message")
                .apply()
        } catch (_: Exception) {}
    }

    fun getLastLog(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_EVENT_LOG, "Chưa có sự kiện nào.") ?: "Chưa có sự kiện nào."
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

    private val mainHandler = Handler(Looper.getMainLooper())
    private var screenReceiver: BroadcastReceiver? = null
    private var preparedWord: LockScreenWordItem? = null
    private var preparedSentence: LockScreenSentenceItem? = null
    private var lastTriggerTimeMs: Long = 0L
    private var retryRunnable: Runnable? = null

    companion object {
        private const val SERVICE_CHANNEL_ID = "lock_screen_service_channel"
        private const val CARD_CHANNEL_ID = "lock_screen_card_channel_v2"
        private const val SERVICE_NOTIF_ID = 3101
        private const val CARD_NOTIF_ID = 3102

        @Volatile
        var isRunning: Boolean = false

        fun start(context: Context) {
            try {
                val intent = Intent(context, LockScreenService::class.java)
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                LockScreenPrefs.writeLog(context, "Lỗi startForegroundService: ${e.javaClass.simpleName}: ${e.message}")
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, LockScreenService::class.java)
                context.stopService(intent)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(CARD_NOTIF_ID)
            } catch (_: Exception) {}
            isRunning = false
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
        isRunning = true
        createChannels()
        startForegroundSafely()
        preloadNextPair()
        registerScreenReceiver()
        LockScreenPrefs.writeLog(this, "Dịch vụ màn hình khóa đã sẵn sàng (onCreate).")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!LockScreenPrefs.isEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        isRunning = true
        startForegroundSafely()
        if (screenReceiver == null) {
            registerScreenReceiver()
        }
        if (preparedWord == null && preparedSentence == null) {
            preloadNextPair()
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (LockScreenPrefs.isEnabled(this)) {
            try {
                val restartIntent = Intent(applicationContext, LockScreenService::class.java)
                val pi = PendingIntent.getService(
                    applicationContext,
                    3109,
                    restartIntent,
                    PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                )
                val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                am?.set(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 1500L,
                    pi
                )
                LockScreenPrefs.writeLog(this, "Đặt lịch tự khởi động lại sau khi đóng app từ đa nhiệm.")
            } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        isRunning = false
        retryRunnable?.let { mainHandler.removeCallbacks(it) }
        retryRunnable = null
        try {
            screenReceiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {}
        screenReceiver = null
        LockScreenPrefs.writeLog(this, "Dịch vụ màn hình khóa đã dừng.")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val serviceChannel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "Chạy nền thẻ học màn hình khóa",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Giữ chế độ hiển thị từ vựng/mẫu câu khi bật sáng màn hình khóa hoạt động"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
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
                setBypassDnd(false)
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
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(pi)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(SERVICE_NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(SERVICE_NOTIF_ID, notif)
            }
        } catch (e: Exception) {
            LockScreenPrefs.writeLog(this, "Lỗi startForeground: ${e.javaClass.simpleName}: ${e.message}")
            try {
                startForeground(SERVICE_NOTIF_ID, notif)
            } catch (_: Exception) {}
        }
    }

    private fun registerScreenReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> onScreenTurnedOff(context)
                    Intent.ACTION_SCREEN_ON -> onScreenTurnedOn(context)
                    Intent.ACTION_USER_PRESENT -> {
                        retryRunnable?.let { mainHandler.removeCallbacks(it) }
                        retryRunnable = null
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            priority = IntentFilter.SYSTEM_HIGH_PRIORITY
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(receiver, filter)
            }
            screenReceiver = receiver
        } catch (e: Exception) {
            LockScreenPrefs.writeLog(this, "Lỗi registerReceiver: ${e.message}")
        }
    }

    private fun preloadNextPair() {
        val (w, s) = LockScreenPrefs.pickRandomPair(this)
        preparedWord = w
        preparedSentence = s
    }

    private fun onScreenTurnedOff(context: Context) {
        retryRunnable?.let { mainHandler.removeCallbacks(it) }
        retryRunnable = null
        LockScreenWordActivity.isVisible = false
        if (!LockScreenPrefs.isEnabled(context)) return
        if (!LockScreenPrefs.showWord(context) && !LockScreenPrefs.showSentence(context)) return

        // Pre-pick synchronously from SharedPreferences cache (0ms, zero DB lag!)
        preloadNextPair()

        // Also refresh public lock-screen notification immediately so even before unlocking it's right there
        val w = preparedWord
        val s = preparedSentence
        if (w != null || s != null) {
            val intent = buildLockIntent(context, w, s)
            postLockScreenNotification(context, intent, w, s, triggerFullScreen = false)
        }
    }

    private fun onScreenTurnedOn(context: Context) {
        if (!LockScreenPrefs.isEnabled(context)) return
        if (!LockScreenPrefs.showWord(context) && !LockScreenPrefs.showSentence(context)) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerTimeMs < 900L) return
        lastTriggerTimeMs = now

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = km == null || km.isKeyguardLocked || km.isDeviceLocked
        val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Settings.canDrawOverlays(context)
        val hasFsi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.canUseFullScreenIntent() ?: true
        } else true

        if (!isLocked) {
            LockScreenPrefs.writeLog(context, "SCREEN_ON bỏ qua (máy đang mở khóa).")
            return
        }

        // Briefly hold a partial wake lock (max 2.5s) so Android doesn't stall our launch while waking CPU
        val wakeLock = try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BQVocaPlay:LockScreenWake")?.apply {
                acquire(2500L)
            }
        } catch (_: Exception) { null }

        try {
            // Use synchronously pre-picked item (or pick right now in <1ms) — NO slow Room Flow wait!
            if (preparedWord == null && preparedSentence == null) {
                preloadNextPair()
            }
            val word = preparedWord
            val sentence = preparedSentence
            if (word == null && sentence == null) {
                LockScreenPrefs.writeLog(context, "SCREEN_ON nhưng không có từ/mẫu câu nào để hiện.")
                return
            }

            val lockIntent = buildLockIntent(context, word, sentence)
            var launchResult = ""

            // Strategy 1: Direct startActivity with explicit background-activity-start permission flags
            if (hasOverlay) {
                launchResult += tryLaunchActivity(context, lockIntent)
            } else {
                launchResult += "noOverlay;"
            }

            // Strategy 2: Always cancel & re-post fresh public lock-screen notification WITH fullScreenIntent
            postLockScreenNotification(context, lockIntent, word, sentence, triggerFullScreen = true)
            launchResult += "notif+fsi(fsiPerm=$hasFsi);"

            LockScreenPrefs.writeLog(
                context,
                "SCREEN_ON (locked=$isLocked, overlay=$hasOverlay, fsi=$hasFsi) -> $launchResult"
            )

            // Strategy 3: One quick retry 280ms later if OEM wake animation swallowed the first startActivity
            retryRunnable?.let { mainHandler.removeCallbacks(it) }
            val r = Runnable {
                try {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val stillLocked = km == null || km.isKeyguardLocked || km.isDeviceLocked
                    if (!LockScreenWordActivity.isVisible && stillLocked && (pm?.isInteractive != false)) {
                        if (hasOverlay) {
                            val retryRes = tryLaunchActivity(context, lockIntent)
                            LockScreenPrefs.writeLog(context, "RETRY +280ms -> $retryRes")
                        }
                    }
                } catch (_: Exception) {}
                // Preload next item for the next screen wake
                preloadNextPair()
            }
            retryRunnable = r
            mainHandler.postDelayed(r, 280L)
        } finally {
            // WakeLock auto-releases after 2.5s; keep safe release guard
            mainHandler.postDelayed({
                try { if (wakeLock?.isHeld == true) wakeLock.release() } catch (_: Exception) {}
            }, 1200L)
        }
    }

    private fun tryLaunchActivity(context: Context, lockIntent: Intent): String {
        val optsBundle = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    .toBundle()
            } else null
        } catch (_: Exception) { null }

        return try {
            if (optsBundle != null) {
                context.startActivity(lockIntent, optsBundle)
            } else {
                context.startActivity(lockIntent)
            }
            "startActivity=OK;"
        } catch (e: Exception) {
            // Fallback via PendingIntent.send()
            try {
                val pi = PendingIntent.getActivity(
                    context,
                    Random.nextInt(4000, 9000),
                    lockIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                if (optsBundle != null) {
                    pi.send(context, 0, null, null, null, null, optsBundle)
                } else {
                    pi.send()
                }
                "startActivityErr(${e.javaClass.simpleName})+piSend=OK;"
            } catch (e2: Exception) {
                "startFail(${e.javaClass.simpleName}/${e2.javaClass.simpleName});"
            }
        }
    }

    private fun buildLockIntent(
        context: Context,
        word: LockScreenWordItem?,
        sentence: LockScreenSentenceItem?
    ): Intent {
        return Intent(context, LockScreenWordActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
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
    }

    private fun postLockScreenNotification(
        context: Context,
        lockIntent: Intent,
        word: LockScreenWordItem?,
        sentence: LockScreenSentenceItem?,
        triggerFullScreen: Boolean
    ) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            // Cancel previous card notification FIRST so Android re-triggers lock-screen / fullScreenIntent!
            nm.cancel(CARD_NOTIF_ID)

            val reqCode = Random.nextInt(10000, 99999)
            val pi = PendingIntent.getActivity(
                context,
                reqCode,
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

            val builder = NotificationCompat.Builder(context, CARD_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(fullBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody).setBigContentTitle(title))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setSilent(true)
                .setOngoing(false)
                .setContentIntent(pi)

            if (triggerFullScreen) {
                builder.setFullScreenIntent(pi, true)
            }

            nm.notify(CARD_NOTIF_ID, builder.build())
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
