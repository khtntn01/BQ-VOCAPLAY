package com.example.lockscreen

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class LockScreenWordActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    companion object {
        @Volatile
        var isVisible: Boolean = false
        @Volatile
        var isAlive: Boolean = false
    }

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val externalWordState = mutableStateOf<LockScreenWordItem?>(null)
    private val externalSentenceState = mutableStateOf<LockScreenSentenceItem?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isAlive = true

        // True edge-to-edge full screen immediately (no white flash, no popup chrome!)
        window.setBackgroundDrawable(ColorDrawable(0xFF071426.toInt()))
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        hideSystemBars()
        cancelCardNotification()

        tts = try {
            TextToSpeech(this, this)
        } catch (_: Throwable) {
            null
        }

        externalWordState.value = readWordFromIntent(intent)
        externalSentenceState.value = readSentenceFromIntent(intent)
        val isPreview = intent?.getBooleanExtra("is_preview", false) == true

        setContent {
            val showWord = remember { LockScreenPrefs.showWord(this@LockScreenWordActivity) }
            val showSentence = remember { LockScreenPrefs.showSentence(this@LockScreenWordActivity) }

            var allWords by remember { mutableStateOf(LockScreenPrefs.loadAllWords(this@LockScreenWordActivity)) }
            var allSentences by remember { mutableStateOf(LockScreenPrefs.loadAllSentences(this@LockScreenWordActivity)) }

            var wordIndex by remember {
                mutableStateOf(if (allWords.isNotEmpty()) Random.nextInt(allWords.size) else 0)
            }
            var sentenceIndex by remember {
                mutableStateOf(if (allSentences.isNotEmpty()) Random.nextInt(allSentences.size) else 0)
            }

            var overrideWord by externalWordState
            var overrideSentence by externalSentenceState

            // Sync full Room database lists quietly in background (no loading spinner!)
            LaunchedEffect(Unit) {
                val (dbWords, dbSents) = withContext(Dispatchers.IO) {
                    Pair(
                        LockScreenPrefs.loadAllWordsFromDbOrCache(this@LockScreenWordActivity),
                        LockScreenPrefs.loadAllSentencesFromDbOrCache(this@LockScreenWordActivity)
                    )
                }
                if (dbWords.isNotEmpty()) allWords = dbWords
                if (dbSents.isNotEmpty()) allSentences = dbSents
            }

            var nowText by remember { mutableStateOf(formatClock()) }
            var dateText by remember { mutableStateOf(formatDate()) }
            LaunchedEffect(Unit) {
                while (true) {
                    nowText = formatClock()
                    dateText = formatDate()
                    delay(10_000L)
                }
            }

            val activeWord = if (showWord) {
                overrideWord ?: allWords.getOrNull(wordIndex.coerceIn(0, (allWords.size - 1).coerceAtLeast(0)))
            } else null

            val activeSentence = if (showSentence) {
                overrideSentence ?: allSentences.getOrNull(sentenceIndex.coerceIn(0, (allSentences.size - 1).coerceAtLeast(0)))
            } else null

            MinimalFullScreenLockUI(
                clockText = nowText,
                dateText = dateText,
                isPreview = isPreview,
                word = activeWord,
                sentence = activeSentence,
                onSpeak = { text -> speakEnglish(text) },
                onPrev = {
                    overrideWord = null
                    overrideSentence = null
                    if (allWords.isNotEmpty()) wordIndex = (wordIndex - 1 + allWords.size) % allWords.size
                    if (allSentences.isNotEmpty()) sentenceIndex = (sentenceIndex - 1 + allSentences.size) % allSentences.size
                },
                onShuffle = {
                    overrideWord = null
                    overrideSentence = null
                    if (allWords.size > 1) wordIndex = (wordIndex + 1 + Random.nextInt(allWords.size - 1)) % allWords.size
                    if (allSentences.size > 1) sentenceIndex = (sentenceIndex + 1 + Random.nextInt(allSentences.size - 1)) % allSentences.size
                },
                onNext = {
                    overrideWord = null
                    overrideSentence = null
                    if (allWords.isNotEmpty()) wordIndex = (wordIndex + 1) % allWords.size
                    if (allSentences.isNotEmpty()) sentenceIndex = (sentenceIndex + 1) % allSentences.size
                },
                onUnlock = { finish() }
            )
        }
    }

    private fun hideSystemBars() {
        try {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.navigationBars())
            controller.isAppearanceLightStatusBars = false
        } catch (_: Exception) {}
    }

    private fun cancelCardNotification() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(LockScreenService.CARD_NOTIF_ID)
        } catch (_: Exception) {}
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        cancelCardNotification()
        val nw = readWordFromIntent(intent)
        val ns = readSentenceFromIntent(intent)
        if (nw != null) externalWordState.value = nw
        if (ns != null) externalSentenceState.value = ns
    }

    override fun onResume() {
        super.onResume()
        isVisible = true
        hideSystemBars()
        cancelCardNotification()
    }

    override fun onPause() {
        isVisible = false
        super.onPause()
    }

    override fun onDestroy() {
        isVisible = false
        isAlive = false
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            try {
                tts?.language = Locale("en", "US")
            } catch (_: Exception) {}
        }
    }

    private fun speakEnglish(text: String) {
        if (!ttsReady || tts == null || text.isBlank()) return
        lifecycleScope.launch {
            try {
                tts?.language = Locale("en", "US")
                tts?.setPitch(1.0f)
                tts?.setSpeechRate(0.95f)
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lockscreen_${System.currentTimeMillis()}")
            } catch (_: Exception) {}
        }
    }

    private fun readWordFromIntent(intent: Intent?): LockScreenWordItem? {
        val w = intent?.getStringExtra("word_text").orEmpty()
        val m = intent?.getStringExtra("word_meaning").orEmpty()
        if (w.isBlank() || m.isBlank()) return null
        return LockScreenWordItem(
            word = w,
            pronunciation = intent?.getStringExtra("word_ipa").orEmpty(),
            meaning = m
        )
    }

    private fun readSentenceFromIntent(intent: Intent?): LockScreenSentenceItem? {
        val s = intent?.getStringExtra("sent_structure").orEmpty()
        val m = intent?.getStringExtra("sent_meaning").orEmpty()
        if (s.isBlank() || m.isBlank()) return null
        return LockScreenSentenceItem(
            structure = s,
            spokenText = intent?.getStringExtra("sent_spoken").orEmpty().ifBlank { s },
            pronunciation = intent?.getStringExtra("sent_ipa").orEmpty(),
            meaning = m
        )
    }

    private fun formatClock(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    private fun formatDate(): String =
        SimpleDateFormat("EEEE, dd/MM", Locale("vi", "VN")).format(Date())
            .replaceFirstChar { it.uppercase() }
}

/**
 * Clean, distraction-free, true FULL-SCREEN lock-screen learning display.
 * NO popup card borders — strictly: Sentence/Word + IPA Pronunciation + Vietnamese Meaning.
 */
@Composable
private fun MinimalFullScreenLockUI(
    clockText: String,
    dateText: String,
    isPreview: Boolean,
    word: LockScreenWordItem?,
    sentence: LockScreenSentenceItem?,
    onSpeak: (String) -> Unit,
    onPrev: () -> Unit,
    onShuffle: () -> Unit,
    onNext: () -> Unit,
    onUnlock: () -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF071426),
            Color(0xFF0D213D),
            Color(0xFF132E52),
            Color(0xFF09182C)
        )
    )

    var totalDragY by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { totalDragY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        totalDragY += dragAmount
                        if (totalDragY < -140f) {
                            totalDragY = 0f
                            onUnlock()
                        }
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle Native-Style Lock Screen Clock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text(
                    text = clockText,
                    fontSize = 60.sp,
                    fontWeight = FontWeight.Thin,
                    color = Color.White.copy(alpha = 0.94f),
                    letterSpacing = 2.sp
                )
                Text(
                    text = if (isPreview) "$dateText  •  Xem thử" else dateText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.62f)
                )
            }

            // Center Open Typography (ONLY Word / Sentence, IPA Pronunciation, Meaning)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (word != null) {
                    Text(
                        text = "TỪ VỰNG",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.5.sp,
                        color = Color(0xFF7DD3FC).copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = word.word,
                        fontSize = if (sentence != null) 42.sp else 50.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        lineHeight = if (sentence != null) 48.sp else 56.sp
                    )
                    if (word.pronunciation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = word.pronunciation,
                            fontSize = if (sentence != null) 18.sp else 21.sp,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFC4B5FD),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = word.meaning,
                        fontSize = if (sentence != null) 22.sp else 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFDE68A),
                        textAlign = TextAlign.Center,
                        lineHeight = if (sentence != null) 29.sp else 34.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { onSpeak(word.word) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🔊", fontSize = 18.sp)
                    }
                }

                if (word != null && sentence != null) {
                    Spacer(modifier = Modifier.height(28.dp))
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }

                if (sentence != null) {
                    Text(
                        text = "MẪU CÂU",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.5.sp,
                        color = Color(0xFFD8B4FE).copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = sentence.structure,
                        fontSize = if (word != null) 27.sp else 33.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        lineHeight = if (word != null) 34.sp else 42.sp
                    )
                    if (sentence.pronunciation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = sentence.pronunciation,
                            fontSize = if (word != null) 16.sp else 18.sp,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF7DD3FC),
                            textAlign = TextAlign.Center,
                            lineHeight = 23.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = sentence.meaning,
                        fontSize = if (word != null) 20.sp else 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFDE68A),
                        textAlign = TextAlign.Center,
                        lineHeight = if (word != null) 27.sp else 32.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { onSpeak(sentence.spokenText.ifBlank { sentence.structure }) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🔊", fontSize = 18.sp)
                    }
                }

                if (word == null && sentence == null) {
                    Text(
                        text = "Hãy bật Từ vựng hoặc Mẫu câu trong Cài đặt BQ VocaPlay.",
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Minimal Bottom Controls + Swipe/Tap to Unlock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "‹  Trước",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onPrev() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    Text(
                        text = "↻ Đổi",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onShuffle() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    Text(
                        text = "Tiếp  ›",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onNext() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onUnlock
                    )
                ) {
                    Text(
                        text = "⌃",
                        fontSize = 20.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                    Text(
                        text = if (isPreview) "Chạm hoặc vuốt lên để đóng" else "Vuốt lên hoặc chạm để mở khóa",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}
