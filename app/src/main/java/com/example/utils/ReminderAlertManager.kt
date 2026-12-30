package com.example.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class QuickDisplayWord(
    val word: String,
    val pronunciation: String,
    val meaning: String,
    val partOfSpeech: String = ""
)

data class QuickDisplaySentence(
    val structure: String,
    val spokenText: String,
    val pronunciation: String,
    val meaning: String,
    val example: String = "",
    val exampleTranslation: String = ""
)

data class ReminderPopupAlert(
    val id: Long = System.currentTimeMillis(),
    val type: String, // "popup" (Popup biểu ngữ) or "sound" (Thông báo kèm chuông)
    val soundSource: String, // "alarm", "mp3", "recorded"
    val title: String,
    val message: String,
    val timeLabel: String,
    val soundSourceLabel: String,
    val featuredWord: QuickDisplayWord? = null,
    val featuredSentence: QuickDisplaySentence? = null
)

object ReminderAlertManager {
    const val PREFS_QUICK_DISPLAY = "app_prefs"
    const val KEY_QUICK_DISPLAY_ENABLED = "quick_display_enabled"
    const val KEY_QUICK_DISPLAY_SHOW_WORD = "quick_display_show_word"
    const val KEY_QUICK_DISPLAY_SHOW_SENTENCE = "quick_display_show_sentence"
    const val KEY_CACHED_WORDS_JSON = "cached_quick_words_v1"
    const val KEY_CACHED_SENTENCES_JSON = "cached_quick_sentences_v1"

    const val SOUND_SOURCE_ALARM = "alarm"
    const val SOUND_SOURCE_MP3 = "mp3"
    const val SOUND_SOURCE_RECORDED = "recorded"

    private const val CUSTOM_MP3_FILE_NAME = "custom_reminder_sound.mp3"
    private const val RECORDED_VOICE_FILE_NAME = "recorded_reminder_voice.m4a"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private var toneLoopJob: Job? = null
    private var autoStopJob: Job? = null
    private var mediaRecorder: MediaRecorder? = null

    private val _activeAlert = MutableStateFlow<ReminderPopupAlert?>(null)
    val activeAlert: StateFlow<ReminderPopupAlert?> = _activeAlert.asStateFlow()

    private val _isPlayingSound = MutableStateFlow(false)
    val isPlayingSound: StateFlow<Boolean> = _isPlayingSound.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()
    private var recordingTimerJob: Job? = null

    @Volatile
    private var lastTriggeredMinuteKey: String = ""

    fun shouldTriggerForMinute(dateKey: String, hour: Int, minute: Int): Boolean {
        val key = "$dateKey-$hour-$minute"
        if (lastTriggeredMinuteKey == key) return false
        lastTriggeredMinuteKey = key
        return true
    }

    fun getCustomMp3File(context: Context): File {
        return File(context.filesDir, CUSTOM_MP3_FILE_NAME)
    }

    fun getRecordedVoiceFile(context: Context): File {
        return File(context.filesDir, RECORDED_VOICE_FILE_NAME)
    }

    fun hasCustomMp3(context: Context): Boolean {
        val file = getCustomMp3File(context)
        return file.exists() && file.length() > 0L
    }

    fun hasRecordedVoice(context: Context): Boolean {
        val file = getRecordedVoiceFile(context)
        return file.exists() && file.length() > 0L
    }

    fun copyMp3FromUri(context: Context, uri: Uri): Pair<Boolean, String> {
        return try {
            var displayName = "am_thanh_nhac_nho.mp3"
            if (uri.scheme == "content") {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (idx != -1) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) displayName = name
                        }
                    }
                }
            } else {
                uri.lastPathSegment?.let { if (it.isNotBlank()) displayName = it }
            }

            val destFile = getCustomMp3File(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return Pair(false, "Không thể đọc file âm thanh đã chọn.")

            if (destFile.exists() && destFile.length() > 0L) {
                Pair(true, displayName)
            } else {
                Pair(false, "File âm thanh rỗng hoặc không hợp lệ.")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(false, "Lỗi khi tải file âm thanh: ${e.localizedMessage}")
        }
    }

    fun startVoiceRecording(context: Context): Result<Unit> {
        stopAudio()
        stopVoiceRecording()
        return try {
            val outFile = getRecordedVoiceFile(context)
            if (outFile.exists()) outFile.delete()

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(128000)
            recorder.setAudioSamplingRate(44100)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()

            mediaRecorder = recorder
            _isRecording.value = true
            _recordingSeconds.value = 0

            recordingTimerJob?.cancel()
            recordingTimerJob = scope.launch {
                while (_isRecording.value) {
                    delay(1000L)
                    _recordingSeconds.value += 1
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            _isRecording.value = false
            Result.failure(e)
        }
    }

    fun stopVoiceRecording(): Boolean {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        val recorder = mediaRecorder
        mediaRecorder = null
        _isRecording.value = false
        if (recorder != null) {
            return try {
                recorder.stop()
                recorder.release()
                true
            } catch (e: Exception) {
                e.printStackTrace()
                try {
                    recorder.release()
                } catch (_: Exception) {}
                false
            }
        }
        return false
    }

    fun getSoundSourceDescription(context: Context, soundSource: String): String {
        val prefs = context.getSharedPreferences(ReminderScheduler.PREFS_NAME, Context.MODE_PRIVATE)
        return when (soundSource) {
            SOUND_SOURCE_MP3 -> {
                val mp3Name = prefs.getString(ReminderScheduler.KEY_REMINDER_MP3_NAME, "") ?: ""
                if (mp3Name.isNotBlank() && hasCustomMp3(context)) {
                    "Nhạc MP3: $mp3Name"
                } else {
                    "Nhạc MP3 (Chưa tải file - Dùng chuông báo thức)"
                }
            }
            SOUND_SOURCE_RECORDED -> {
                if (hasRecordedVoice(context)) {
                    "Ghi âm giọng nói cá nhân"
                } else {
                    "Ghi âm (Chưa có bản ghi - Dùng chuông báo thức)"
                }
            }
            else -> "Chuông báo thức hệ thống"
        }
    }

    fun pickQuickDisplayItems(context: Context): Pair<QuickDisplayWord?, QuickDisplaySentence?> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_QUICK_DISPLAY, Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean(KEY_QUICK_DISPLAY_ENABLED, true)
            if (!enabled) return Pair(null, null)

            val showWord = prefs.getBoolean(KEY_QUICK_DISPLAY_SHOW_WORD, true)
            val showSentence = prefs.getBoolean(KEY_QUICK_DISPLAY_SHOW_SENTENCE, true)

            var pickedWord: QuickDisplayWord? = null
            if (showWord) {
                val raw = prefs.getString(KEY_CACHED_WORDS_JSON, null)
                if (!raw.isNullOrBlank()) {
                    val arr = org.json.JSONArray(raw)
                    if (arr.length() > 0) {
                        val obj = arr.getJSONObject(kotlin.random.Random.nextInt(arr.length()))
                        pickedWord = QuickDisplayWord(
                            word = obj.optString("word"),
                            pronunciation = obj.optString("pronunciation"),
                            meaning = obj.optString("meaning"),
                            partOfSpeech = obj.optString("partOfSpeech")
                        )
                    }
                }
            }

            var pickedSentence: QuickDisplaySentence? = null
            if (showSentence) {
                val raw = prefs.getString(KEY_CACHED_SENTENCES_JSON, null)
                if (!raw.isNullOrBlank()) {
                    val arr = org.json.JSONArray(raw)
                    if (arr.length() > 0) {
                        val obj = arr.getJSONObject(kotlin.random.Random.nextInt(arr.length()))
                        pickedSentence = QuickDisplaySentence(
                            structure = obj.optString("structure"),
                            spokenText = obj.optString("spokenText", obj.optString("structure")),
                            pronunciation = obj.optString("pronunciation"),
                            meaning = obj.optString("meaning"),
                            example = obj.optString("example"),
                            exampleTranslation = obj.optString("exampleTranslation")
                        )
                    }
                } else {
                    val defaults = com.example.data.InitialSentencePatterns.defaultList
                    if (defaults.isNotEmpty()) {
                        val s = defaults.random()
                        pickedSentence = QuickDisplaySentence(
                            structure = s.structure,
                            spokenText = s.example.ifBlank { s.spokenStructure },
                            pronunciation = s.pronunciation,
                            meaning = s.meaning,
                            example = s.example,
                            exampleTranslation = s.exampleTranslation
                        )
                    }
                }
            }

            Pair(pickedWord, pickedSentence)
        } catch (_: Exception) {
            Pair(null, null)
        }
    }

    fun triggerReminderAlert(
        context: Context,
        type: String,
        soundSource: String? = null,
        customMessage: String? = null
    ) {
        val prefs = context.getSharedPreferences(ReminderScheduler.PREFS_NAME, Context.MODE_PRIVATE)
        val resolvedSoundSource = soundSource
            ?: prefs.getString(ReminderScheduler.KEY_REMINDER_SOUND_SOURCE, SOUND_SOURCE_ALARM)
            ?: SOUND_SOURCE_ALARM
        val savedMessage = customMessage
            ?: prefs.getString(ReminderScheduler.KEY_REMINDER_MESSAGE, "")
            ?: ""
        val finalMessage = savedMessage.ifBlank {
            "Hãy dành 5-10 phút ôn luyện từ vựng hôm nay để duy trì chuỗi lửa Streak và nhớ từ vựng vĩnh viễn nhé! 🔥"
        }

        val cal = java.util.Calendar.getInstance()
        val timeLabel = String.format(
            java.util.Locale.US,
            "%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE)
        )

        val title = if (type == "sound") {
            "⏰ Đến giờ ôn luyện tiếng Anh rồi!"
        } else {
            "📚 Nhắc nhở ôn tập - BQ VocaPlay"
        }

        val (featuredWord, featuredSentence) = pickQuickDisplayItems(context)

        _activeAlert.value = ReminderPopupAlert(
            type = type,
            soundSource = resolvedSoundSource,
            title = title,
            message = finalMessage,
            timeLabel = timeLabel,
            soundSourceLabel = getSoundSourceDescription(context, resolvedSoundSource),
            featuredWord = featuredWord,
            featuredSentence = featuredSentence
        )

        if (type == "sound") {
            playReminderSound(context, resolvedSoundSource, loop = true)
        } else {
            stopAudio()
        }
    }

    fun dismissAlert() {
        stopAudio()
        _activeAlert.value = null
    }

    fun playReminderSound(context: Context, soundSource: String, loop: Boolean = true) {
        stopAudio()
        val appContext = context.applicationContext

        try {
            val player = MediaPlayer()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            player.setAudioAttributes(audioAttrs)

            var dataSourceSet = false

            when (soundSource) {
                SOUND_SOURCE_MP3 -> {
                    val mp3File = getCustomMp3File(appContext)
                    if (mp3File.exists() && mp3File.length() > 0L) {
                        player.setDataSource(mp3File.absolutePath)
                        dataSourceSet = true
                    }
                }
                SOUND_SOURCE_RECORDED -> {
                    val recFile = getRecordedVoiceFile(appContext)
                    if (recFile.exists() && recFile.length() > 0L) {
                        player.setDataSource(recFile.absolutePath)
                        dataSourceSet = true
                    }
                }
            }

            if (!dataSourceSet) {
                // Default to alarm ringtone
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                if (alarmUri != null) {
                    try {
                        player.setDataSource(appContext, alarmUri)
                        dataSourceSet = true
                    } catch (_: Exception) {
                        dataSourceSet = false
                    }
                }
            }

            if (!dataSourceSet) {
                // Fallback to bundled raw sound resource so emulator always plays clear sound
                val afd = appContext.resources.openRawResourceFd(R.raw.match_victory_sound)
                if (afd != null) {
                    player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    dataSourceSet = true
                }
            }

            if (dataSourceSet) {
                player.isLooping = loop
                player.setOnCompletionListener {
                    if (!loop) {
                        _isPlayingSound.value = false
                    }
                }
                player.prepare()
                player.start()
                mediaPlayer = player
                _isPlayingSound.value = true

                autoStopJob?.cancel()
                autoStopJob = scope.launch {
                    delay(if (loop) 60_000L else 30_000L)
                    stopAudio()
                }
                return
            } else {
                player.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Ultimate fallback: synthesized alarm bell via ToneGenerator
        startFallbackAlarmTone(loop)
    }

    private fun startFallbackAlarmTone(loop: Boolean) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_ALARM, 100)
            toneGenerator = tg
            _isPlayingSound.value = true
            toneLoopJob?.cancel()
            toneLoopJob = scope.launch {
                val repeats = if (loop) 20 else 3
                repeat(repeats) {
                    if (!_isPlayingSound.value) return@launch
                    tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
                    delay(600L)
                }
                stopAudio()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _isPlayingSound.value = false
        }
    }

    fun stopAudio() {
        autoStopJob?.cancel()
        autoStopJob = null
        toneLoopJob?.cancel()
        toneLoopJob = null

        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {}
            try {
                mp.release()
            } catch (_: Exception) {}
        }
        mediaPlayer = null

        toneGenerator?.let { tg ->
            try {
                tg.stopTone()
                tg.release()
            } catch (_: Exception) {}
        }
        toneGenerator = null

        _isPlayingSound.value = false
    }
}
