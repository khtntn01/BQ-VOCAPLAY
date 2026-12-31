package com.example.lockscreen

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    const val KEY_SOUND_ENABLED = "lock_screen_sound_enabled"
    const val KEY_CURRENT_WORD_SPOKEN = "lock_screen_current_word_spoken"
    const val KEY_CURRENT_SENTENCE_SPOKEN = "lock_screen_current_sentence_spoken"
    const val KEY_USE_SELECTED_ONLY = "lock_screen_use_selected_only"
    const val KEY_SELECTED_WORDS_ITEMS_JSON = "lock_screen_selected_words_items_json"
    const val KEY_SELECTED_SENTENCES_ITEMS_JSON = "lock_screen_selected_sentences_items_json"
    const val KEY_SELECTED_WORD_INDEX = "lock_screen_selected_word_index"
    const val KEY_SELECTED_SENTENCE_INDEX = "lock_screen_selected_sentence_index"
    const val KEY_LAST_EVENT_LOG = "lock_screen_last_event_log"
    const val KEY_LAST_PREVIEW_SUMMARY = "lock_screen_last_preview_summary"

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

    fun isSoundEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SOUND_ENABLED, false)
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    fun setCurrentSpokenPair(context: Context, wordText: String, sentenceText: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CURRENT_WORD_SPOKEN, wordText.trim())
            .putString(KEY_CURRENT_SENTENCE_SPOKEN, sentenceText.trim())
            .apply()
    }

    fun getCurrentSpokenPair(context: Context): Pair<String, String> {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val w = p.getString(KEY_CURRENT_WORD_SPOKEN, "").orEmpty().trim()
        val s = p.getString(KEY_CURRENT_SENTENCE_SPOKEN, "").orEmpty().trim()
        return Pair(w, s)
    }

    fun isUseSelectedOnly(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_USE_SELECTED_ONLY, false)
    }

    fun setUseSelectedOnly(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_USE_SELECTED_ONLY, enabled)
            .apply()
    }

    fun saveSelectedWords(context: Context, items: List<LockScreenWordItem>) {
        val arr = JSONArray()
        items.distinctBy { it.word.trim().lowercase() }.forEach { w ->
            if (w.word.isNotBlank() && w.meaning.isNotBlank()) {
                arr.put(
                    org.json.JSONObject().apply {
                        put("word", w.word.trim())
                        put("pronunciation", w.pronunciation)
                        put("meaning", w.meaning)
                        put("partOfSpeech", w.partOfSpeech)
                        put("example", w.example)
                        put("translation", w.translation)
                        put("topic", w.topic)
                        put("level", w.level)
                        put("learnedStatus", w.learnedStatus)
                        put("isFavorite", w.isFavorite)
                    }
                )
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_WORDS_ITEMS_JSON, arr.toString())
            .putInt(KEY_SELECTED_WORD_INDEX, 0)
            .apply()
    }

    fun loadSelectedWords(context: Context): List<LockScreenWordItem> {
        val list = mutableListOf<LockScreenWordItem>()
        try {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SELECTED_WORDS_ITEMS_JSON, null)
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
        return list
    }

    fun saveSelectedSentences(context: Context, items: List<LockScreenSentenceItem>) {
        val arr = JSONArray()
        items.distinctBy { it.structure.trim().lowercase() }.forEach { s ->
            if (s.structure.isNotBlank() && s.meaning.isNotBlank()) {
                arr.put(
                    org.json.JSONObject().apply {
                        put("structure", s.structure.trim())
                        put("spokenText", s.spokenText.ifBlank { s.structure })
                        put("pronunciation", s.pronunciation)
                        put("meaning", s.meaning)
                        put("example", s.example)
                        put("exampleTranslation", s.exampleTranslation)
                        put("topic", s.topic)
                        put("level", s.level)
                        put("isFavorite", s.isFavorite)
                    }
                )
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_SENTENCES_ITEMS_JSON, arr.toString())
            .putInt(KEY_SELECTED_SENTENCE_INDEX, 0)
            .apply()
    }

    fun loadSelectedSentences(context: Context): List<LockScreenSentenceItem> {
        val list = mutableListOf<LockScreenSentenceItem>()
        try {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SELECTED_SENTENCES_ITEMS_JSON, null)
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
        return list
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
            .getString(KEY_LAST_EVENT_LOG, "Chưa có cập nhật nào.") ?: "Chưa có cập nhật nào."
    }

    fun setLastSummary(context: Context, summary: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_PREVIEW_SUMMARY, summary)
            .apply()
    }

    fun getLastSummary(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_PREVIEW_SUMMARY, "") ?: ""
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
                        partOfSpeech = "(n) Danh từ"
                    ),
                    LockScreenWordItem(
                        word = "explore",
                        pronunciation = "/ɪkˈsplɔːr/",
                        meaning = "khám phá, thám hiểm",
                        partOfSpeech = "(v) Động từ"
                    ),
                    LockScreenWordItem(
                        word = "innovative",
                        pronunciation = "/ˈɪn.ə.və.tɪv/",
                        meaning = "sáng tạo, đổi mới",
                        partOfSpeech = "(adj) Tính từ"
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
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val useSelected = isUseSelectedOnly(context)

        val word = if (wantWord) {
            val selectedWords = if (useSelected) loadSelectedWords(context) else emptyList()
            if (selectedWords.isNotEmpty()) {
                val idx = prefs.getInt(KEY_SELECTED_WORD_INDEX, 0).let { kotlin.math.abs(it) % selectedWords.size }
                prefs.edit().putInt(KEY_SELECTED_WORD_INDEX, (idx + 1) % selectedWords.size).apply()
                selectedWords[idx]
            } else {
                loadAllWords(context).randomOrNull()
            }
        } else null

        val sent = if (wantSent) {
            val selectedSents = if (useSelected) loadSelectedSentences(context) else emptyList()
            if (selectedSents.isNotEmpty()) {
                val idx = prefs.getInt(KEY_SELECTED_SENTENCE_INDEX, 0).let { kotlin.math.abs(it) % selectedSents.size }
                prefs.edit().putInt(KEY_SELECTED_SENTENCE_INDEX, (idx + 1) % selectedSents.size).apply()
                selectedSents[idx]
            } else {
                loadAllSentences(context).randomOrNull()
            }
        } else null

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

/**
 * Pure Lock-Screen Wallpaper Rotation Service.
 * Zero popups! Zero heads-up notifications! Zero overlay permissions required!
 *
 * Whenever the phone locks (ACTION_SCREEN_OFF) or unlocks (ACTION_USER_PRESENT),
 * it renders a crisp full-screen Word / Sentence Pattern wallpaper (FLAG_LOCK ONLY)
 * containing strictly: Word/Sentence, IPA pronunciation, and Vietnamese meaning.
 * So the instant the screen lights up, it is RIGHT THERE on the lock screen wallpaper itself!
 */
class LockScreenService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var screenReceiver: BroadcastReceiver? = null
    private var lastRotateMs: Long = 0L
    private var lastSpeakMs: Long = 0L

    @Volatile
    private var ttsReady: Boolean = false
    private var tts: TextToSpeech? = null
    private var pendingSpeakPair: Pair<String, String>? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var activeSpeakWakeLock: PowerManager.WakeLock? = null

    companion object {
        private const val SERVICE_CHANNEL_ID = "lock_screen_service_channel"
        private const val SERVICE_NOTIF_ID = 3101
        const val CARD_NOTIF_ID = 3102
        const val ACTION_TEST_SPEAK = "com.example.lockscreen.ACTION_TEST_SPEAK"
        const val EXTRA_SKIP_INITIAL_ROTATE = "skip_initial_rotate"

        @Volatile
        var isRunning: Boolean = false

        fun start(context: Context, skipInitialRotate: Boolean = false) {
            try {
                val intent = Intent(context, LockScreenService::class.java).apply {
                    putExtra(EXTRA_SKIP_INITIAL_ROTATE, skipInitialRotate)
                }
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                LockScreenPrefs.writeLog(context, "Lỗi startForegroundService: ${e.javaClass.simpleName}: ${e.message}")
            }
        }

        fun speakPreviewNow(context: Context) {
            try {
                val intent = Intent(context, LockScreenService::class.java).apply {
                    action = ACTION_TEST_SPEAK
                }
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                LockScreenPrefs.writeLog(context, "Lỗi phát thử âm thanh: ${e.message}")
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

        /** Immediately renders & applies a fresh lock-screen wallpaper (FLAG_LOCK). */
        fun rotateWallpaperNow(context: Context, reason: String = "manual"): Result<String> {
            if (!com.example.license.LicenseManager.hasFullAccess(context)) {
                return Result.failure(IllegalStateException("Đã hết 30 ngày dùng thử. Vui lòng kích hoạt bản quyền!"))
            }
            if (!LockScreenPrefs.showWord(context) && !LockScreenPrefs.showSentence(context)) {
                return Result.failure(IllegalStateException("Đang tắt cả Từ vựng lẫn Mẫu câu."))
            }
            val (w, s) = LockScreenPrefs.pickRandomPair(context)
            val res = LockScreenWallpaperRenderer.applyLockScreenWallpaper(context, w, s)
            res.onSuccess { summary ->
                val wordSpoken = w?.word.orEmpty()
                val sentSpoken = s?.let { it.spokenText.ifBlank { it.structure } }.orEmpty()
                LockScreenPrefs.setCurrentSpokenPair(context, wordSpoken, sentSpoken)
                LockScreenPrefs.setLastSummary(context, summary)
                LockScreenPrefs.writeLog(context, "Đã cập nhật ảnh nền khóa ($reason): $summary")
            }.onFailure { err ->
                LockScreenPrefs.writeLog(context, "Lỗi đặt ảnh nền khóa ($reason): ${err.javaClass.simpleName}: ${err.message}")
            }
            return res
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createChannel()
        startForegroundSafely()
        // Remove any legacy popup notification if upgrading from older version
        try {
            (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(CARD_NOTIF_ID)
        } catch (_: Exception) {}
        registerScreenReceiver()
        if (LockScreenPrefs.isSoundEnabled(this)) {
            ensureTtsInitialized()
        }
        LockScreenPrefs.writeLog(this, "Đã bật đổi ảnh nền màn hình khóa tự động.")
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
        if (intent?.action == ACTION_TEST_SPEAK) {
            speakCurrentWallpaperAudio(reason = "nghe thử", force = true)
            return START_STICKY
        }
        if (LockScreenPrefs.isSoundEnabled(this)) {
            ensureTtsInitialized()
        }
        // Apply immediately when started if enabled (avoid double-rotate when Settings explicitly triggers applyNow)
        val skipInitial = intent?.getBooleanExtra(EXTRA_SKIP_INITIAL_ROTATE, false) == true
        val forceRotate = intent?.getBooleanExtra("rotate_now", false) == true
        if (forceRotate || (!skipInitial && LockScreenPrefs.getLastSummary(this).isBlank())) {
            scope.launch { rotateWallpaperSafely("khởi động") }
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
            } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        isRunning = false
        try {
            screenReceiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {}
        screenReceiver = null
        stopSpeakingAndRelease()
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        ttsReady = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val serviceChannel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "Tự đổi ảnh nền màn hình khóa",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Tự động cập nhật Từ vựng / Mẫu câu lên ảnh nền màn hình khóa khi tắt màn hình"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(serviceChannel)
        }
    }

    private fun startForegroundSafely() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            3101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val modeText = when {
            LockScreenPrefs.showWord(this) && LockScreenPrefs.showSentence(this) -> "Từ vựng & Mẫu câu"
            LockScreenPrefs.showWord(this) -> "Chỉ Từ vựng"
            LockScreenPrefs.showSentence(this) -> "Chỉ Mẫu câu"
            else -> "Tạm tắt"
        }

        val soundSuffix = if (LockScreenPrefs.isSoundEnabled(this)) " • 🔊 Âm thanh BẬT" else ""
        // VISIBILITY_SECRET: does NOT appear on the lock screen at all!
        val notif = NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("BQ VocaPlay • Ảnh nền màn hình khóa")
            .setContentText("Đang tự cập nhật: $modeText$soundSuffix (không pop-up)")
            .setOngoing(true)
            .setSilent(true)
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
            LockScreenPrefs.writeLog(this, "Lỗi startForeground: ${e.message}")
            try {
                startForeground(SERVICE_NOTIF_ID, notif)
            } catch (_: Exception) {}
        }
    }

    private fun registerScreenReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        stopSpeakingAndRelease()
                        rotateWallpaperSafely("tắt màn hình")
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        if (LockScreenPrefs.isSoundEnabled(this@LockScreenService)) {
                            speakCurrentWallpaperAudio(reason = "bật sáng màn hình", force = false)
                        }
                    }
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
            LockScreenPrefs.writeLog(this, "Lỗi registerReceiver: ${e.message}")
        }
    }

    private fun ensureTtsInitialized() {
        if (tts != null) return
        try {
            tts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        tts?.language = Locale.US
                        tts?.setSpeechRate(0.90f)
                        tts?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) {
                                if (utteranceId == "BQ_LOCK_END") {
                                    abandonFocusAndReleaseWakeLock()
                                }
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                abandonFocusAndReleaseWakeLock()
                            }
                        })
                        ttsReady = true
                        pendingSpeakPair?.let { (w, s) ->
                            pendingSpeakPair = null
                            executeSpeak(w, s, "chờ khởi tạo TTS")
                        }
                    } catch (e: Exception) {
                        LockScreenPrefs.writeLog(this, "Lỗi cấu hình TTS: ${e.message}")
                    }
                } else {
                    ttsReady = false
                    LockScreenPrefs.writeLog(this, "Không thể khởi tạo TextToSpeech (mã $status).")
                }
            }
        } catch (e: Exception) {
            LockScreenPrefs.writeLog(this, "Lỗi khởi tạo TTS: ${e.message}")
        }
    }

    private fun speakCurrentWallpaperAudio(reason: String, force: Boolean) {
        if (!com.example.license.LicenseManager.hasFullAccess(this)) return
        if (!force && !LockScreenPrefs.isSoundEnabled(this)) return
        val now = System.currentTimeMillis()
        if (!force && now - lastSpeakMs < 2500L) return
        lastSpeakMs = now

        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (am != null && am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
            LockScreenPrefs.writeLog(this, "Âm lượng đa phương tiện đang tắt (0), bỏ qua đọc.")
            return
        }

        val (wordText, sentText) = LockScreenPrefs.getCurrentSpokenPair(this)
        val wantW = if (LockScreenPrefs.showWord(this)) wordText else ""
        val wantS = if (LockScreenPrefs.showSentence(this)) sentText else ""
        if (wantW.isBlank() && wantS.isBlank()) {
            LockScreenPrefs.writeLog(this, "Chưa có nội dung tiếng Anh để đọc ($reason).")
            return
        }

        ensureTtsInitialized()
        if (!ttsReady) {
            pendingSpeakPair = Pair(wantW, wantS)
            return
        }
        executeSpeak(wantW, wantS, reason)
    }

    private fun executeSpeak(wordText: String, sentText: String, reason: String) {
        val engine = tts ?: return
        try {
            stopSpeakingAndRelease()
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            activeSpeakWakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BQVocaPlay:LockSpeak")?.apply {
                acquire(9000L)
            }
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && am != null) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            }

            if (wordText.isNotBlank() && sentText.isNotBlank()) {
                engine.speak(wordText, TextToSpeech.QUEUE_FLUSH, null, "BQ_LOCK_WORD")
                engine.playSilentUtterance(550L, TextToSpeech.QUEUE_ADD, "BQ_LOCK_GAP")
                engine.speak(sentText, TextToSpeech.QUEUE_ADD, null, "BQ_LOCK_END")
            } else if (wordText.isNotBlank()) {
                engine.speak(wordText, TextToSpeech.QUEUE_FLUSH, null, "BQ_LOCK_END")
            } else if (sentText.isNotBlank()) {
                engine.speak(sentText, TextToSpeech.QUEUE_FLUSH, null, "BQ_LOCK_END")
            }
            val label = listOf(wordText, sentText).filter { it.isNotBlank() }.joinToString(" • ")
            LockScreenPrefs.writeLog(this, "🔊 Đã đọc ($reason): $label")
        } catch (e: Exception) {
            abandonFocusAndReleaseWakeLock()
            LockScreenPrefs.writeLog(this, "Lỗi đọc âm thanh: ${e.message}")
        }
    }

    private fun stopSpeakingAndRelease() {
        try { tts?.stop() } catch (_: Exception) {}
        abandonFocusAndReleaseWakeLock()
    }

    private fun abandonFocusAndReleaseWakeLock() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am?.abandonAudioFocusRequest(it) }
            }
        } catch (_: Exception) {}
        audioFocusRequest = null
        try {
            if (activeSpeakWakeLock?.isHeld == true) activeSpeakWakeLock?.release()
        } catch (_: Exception) {}
        activeSpeakWakeLock = null
    }

    private fun rotateWallpaperSafely(reason: String) {
        if (!LockScreenPrefs.isEnabled(this)) return
        if (!LockScreenPrefs.showWord(this) && !LockScreenPrefs.showSentence(this)) return

        val now = System.currentTimeMillis()
        if (now - lastRotateMs < 2000L) return
        lastRotateMs = now

        val wakeLock = try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BQVocaPlay:WallpaperUpdate")?.apply {
                acquire(4000L)
            }
        } catch (_: Exception) { null }

        scope.launch {
            try {
                rotateWallpaperNow(this@LockScreenService, reason)
            } finally {
                try { if (wakeLock?.isHeld == true) wakeLock.release() } catch (_: Exception) {}
            }
        }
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
