package com.example.lockscreen

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.MainActivity
import com.example.R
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
    }

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val externalWordState = mutableStateOf<LockScreenWordItem?>(null)
    private val externalSentenceState = mutableStateOf<LockScreenSentenceItem?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Show cleanly OVER the lock screen WITHOUT bypassing device security
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        )

        tts = try {
            TextToSpeech(this, this)
        } catch (_: Throwable) {
            null
        }

        externalWordState.value = readWordFromIntent(intent)
        externalSentenceState.value = readSentenceFromIntent(intent)

        val isPreview = intent?.getBooleanExtra("is_preview", false) == true

        setContent {
            val initShowWord = remember { LockScreenPrefs.showWord(this@LockScreenWordActivity) }
            val initShowSentence = remember { LockScreenPrefs.showSentence(this@LockScreenWordActivity) }

            var allWords by remember { mutableStateOf(LockScreenPrefs.loadAllWords(this@LockScreenWordActivity)) }
            var allSentences by remember { mutableStateOf(LockScreenPrefs.loadAllSentences(this@LockScreenWordActivity)) }

            var wordIndex by remember {
                mutableStateOf(
                    if (allWords.isNotEmpty()) Random.nextInt(allWords.size) else 0
                )
            }
            var sentenceIndex by remember {
                mutableStateOf(
                    if (allSentences.isNotEmpty()) Random.nextInt(allSentences.size) else 0
                )
            }

            var viewMode by remember {
                mutableStateOf(
                    when {
                        initShowWord && initShowSentence -> "BOTH"
                        initShowWord -> "WORD"
                        initShowSentence -> "SENTENCE"
                        else -> "NONE"
                    }
                )
            }

            var overrideWord by externalWordState
            var overrideSentence by externalSentenceState

            // Load FULL unfiltered Room database lists asynchronously (zero truncation!)
            LaunchedEffect(Unit) {
                val (dbWords, dbSents) = withContext(Dispatchers.IO) {
                    Pair(
                        LockScreenPrefs.loadAllWordsFromDbOrCache(this@LockScreenWordActivity),
                        LockScreenPrefs.loadAllSentencesFromDbOrCache(this@LockScreenWordActivity)
                    )
                }
                if (dbWords.isNotEmpty()) {
                    allWords = dbWords
                    val target = overrideWord?.word
                    val foundIdx = if (target != null) dbWords.indexOfFirst { it.word.equals(target, ignoreCase = true) } else -1
                    wordIndex = if (foundIdx >= 0) foundIdx else Random.nextInt(dbWords.size)
                }
                if (dbSents.isNotEmpty()) {
                    allSentences = dbSents
                    val target = overrideSentence?.structure
                    val foundIdx = if (target != null) dbSents.indexOfFirst { it.structure.equals(target, ignoreCase = true) } else -1
                    sentenceIndex = if (foundIdx >= 0) foundIdx else Random.nextInt(dbSents.size)
                }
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

            val showWordCard = viewMode == "BOTH" || viewMode == "WORD"
            val showSentenceCard = viewMode == "BOTH" || viewMode == "SENTENCE"

            val activeWord = if (showWordCard) {
                overrideWord ?: allWords.getOrNull(wordIndex.coerceIn(0, (allWords.size - 1).coerceAtLeast(0)))
            } else null

            val activeSentence = if (showSentenceCard) {
                overrideSentence ?: allSentences.getOrNull(sentenceIndex.coerceIn(0, (allSentences.size - 1).coerceAtLeast(0)))
            } else null

            LockScreenCardUI(
                clockText = nowText,
                dateText = dateText,
                isPreview = isPreview,
                viewMode = viewMode,
                onChangeViewMode = { newMode ->
                    viewMode = newMode
                    // Also allow user to switch mode cleanly on lock screen without touching saved default unless wanted
                },
                word = activeWord,
                wordPositionText = if (allWords.isNotEmpty() && activeWord != null) {
                    val idx = allWords.indexOfFirst { it.word.equals(activeWord.word, ignoreCase = true) }.takeIf { it >= 0 } ?: wordIndex
                    "${idx + 1}/${allWords.size}"
                } else "",
                sentence = activeSentence,
                sentencePositionText = if (allSentences.isNotEmpty() && activeSentence != null) {
                    val idx = allSentences.indexOfFirst { it.structure.equals(activeSentence.structure, ignoreCase = true) }.takeIf { it >= 0 } ?: sentenceIndex
                    "${idx + 1}/${allSentences.size}"
                } else "",
                onSpeak = { text, rate -> speakEnglish(text, rate) },
                onPrev = {
                    overrideWord = null
                    overrideSentence = null
                    if (allWords.isNotEmpty()) wordIndex = (wordIndex - 1 + allWords.size) % allWords.size
                    if (allSentences.isNotEmpty()) sentenceIndex = (sentenceIndex - 1 + allSentences.size) % allSentences.size
                },
                onShuffle = {
                    overrideWord = null
                    overrideSentence = null
                    if (allWords.size > 1) {
                        var next = Random.nextInt(allWords.size)
                        if (next == wordIndex) next = (next + 1) % allWords.size
                        wordIndex = next
                    }
                    if (allSentences.size > 1) {
                        var next = Random.nextInt(allSentences.size)
                        if (next == sentenceIndex) next = (next + 1) % allSentences.size
                        sentenceIndex = next
                    }
                },
                onNext = {
                    overrideWord = null
                    overrideSentence = null
                    if (allWords.isNotEmpty()) wordIndex = (wordIndex + 1) % allWords.size
                    if (allSentences.isNotEmpty()) sentenceIndex = (sentenceIndex + 1) % allSentences.size
                },
                onOpenApp = { openMainApp() },
                onCloseToUnlock = { finish() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val nw = readWordFromIntent(intent)
        val ns = readSentenceFromIntent(intent)
        if (nw != null) externalWordState.value = nw
        if (ns != null) externalSentenceState.value = ns
    }

    override fun onResume() {
        super.onResume()
        isVisible = true
    }

    override fun onPause() {
        isVisible = false
        super.onPause()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            try {
                tts?.language = Locale("en", "US")
            } catch (_: Exception) {}
        }
    }

    private fun speakEnglish(text: String, rate: Float) {
        if (!ttsReady || tts == null || text.isBlank()) return
        lifecycleScope.launch {
            try {
                tts?.language = Locale("en", "US")
                tts?.setPitch(1.0f)
                tts?.setSpeechRate(rate.coerceIn(0.5f, 1.5f))
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lockscreen_${System.currentTimeMillis()}")
            } catch (_: Exception) {}
        }
    }

    private fun openMainApp() {
        val launchMain = {
            try {
                startActivity(Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                })
            } catch (_: Exception) {}
            finish()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km != null && km.isKeyguardLocked) {
                km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() { launchMain() }
                    override fun onDismissCancelled() { }
                    override fun onDismissError() { finish() }
                })
                return
            }
        }
        launchMain()
    }

    override fun onDestroy() {
        isVisible = false
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        super.onDestroy()
    }

    private fun readWordFromIntent(intent: Intent?): LockScreenWordItem? {
        val w = intent?.getStringExtra("word_text").orEmpty()
        val m = intent?.getStringExtra("word_meaning").orEmpty()
        if (w.isBlank() || m.isBlank()) return null
        return LockScreenWordItem(
            word = w,
            pronunciation = intent?.getStringExtra("word_ipa").orEmpty(),
            meaning = m,
            partOfSpeech = intent?.getStringExtra("word_pos").orEmpty(),
            example = intent?.getStringExtra("word_example").orEmpty(),
            translation = intent?.getStringExtra("word_translation").orEmpty(),
            topic = intent?.getStringExtra("word_topic").orEmpty(),
            level = intent?.getStringExtra("word_level").orEmpty(),
            learnedStatus = intent?.getStringExtra("word_status").orEmpty().ifBlank { "NEW" }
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
            meaning = m,
            example = intent?.getStringExtra("sent_example").orEmpty(),
            exampleTranslation = intent?.getStringExtra("sent_translation").orEmpty(),
            topic = intent?.getStringExtra("sent_topic").orEmpty(),
            level = intent?.getStringExtra("sent_level").orEmpty()
        )
    }

    private fun formatClock(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    private fun formatDate(): String =
        SimpleDateFormat("EEEE, dd/MM/yyyy", Locale("vi", "VN")).format(Date())
            .replaceFirstChar { it.uppercase() }
}

@Composable
private fun LockScreenBadge(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LockScreenCardUI(
    clockText: String,
    dateText: String,
    isPreview: Boolean,
    viewMode: String,
    onChangeViewMode: (String) -> Unit,
    word: LockScreenWordItem?,
    wordPositionText: String,
    sentence: LockScreenSentenceItem?,
    sentencePositionText: String,
    onSpeak: (String, Float) -> Unit,
    onPrev: () -> Unit,
    onShuffle: () -> Unit,
    onNext: () -> Unit,
    onOpenApp: () -> Unit,
    onCloseToUnlock: () -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF0A192F), Color(0xFF102A43), Color(0xFF173B63))
    )

    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Brand + Clock + Quick Filter Pills
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_custom),
                            contentDescription = "BQ VocaPlay",
                            modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            text = if (isPreview) "BQ VOCAPLAY • XEM THỬ MÀN HÌNH KHÓA" else "BQ VOCAPLAY • HỌC NGAY TRƯỚC KHI MỞ KHÓA",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp,
                            color = Color(0xFF90CAF9)
                        )
                    }
                    Text(
                        text = clockText,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = dateText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BOTH" to "✨ Cả 2", "WORD" to "📚 Từ vựng", "SENTENCE" to "💬 Mẫu câu").forEach { (id, lbl) ->
                            val selected = viewMode == id
                            Surface(
                                onClick = { onChangeViewMode(id) },
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) Color(0xFF00ACC1) else Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, if (selected) Color(0xFF80DEEA) else Color.White.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = lbl,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Middle Full Study Cards (scrollable!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (word != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, Color(0xFF64B5F6).copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Badges Row: Type, POS, Topic, Level, Status, Position
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                                        LockScreenBadge("📚 TỪ VỰNG", Color(0xFF1E88E5).copy(alpha = 0.45f), Color(0xFFE3F2FD))
                                        if (word.level.isNotBlank()) {
                                            LockScreenBadge(word.level, Color(0xFF00897B).copy(alpha = 0.45f), Color(0xFFE0F2F1))
                                        }
                                        if (word.topic.isNotBlank()) {
                                            LockScreenBadge(word.topic, Color.White.copy(alpha = 0.16f), Color.White)
                                        }
                                    }
                                    if (wordPositionText.isNotBlank()) {
                                        Text(wordPositionText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF90CAF9))
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = word.word,
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        lineHeight = 34.sp
                                    )
                                    if (word.partOfSpeech.isNotBlank()) {
                                        LockScreenBadge(word.partOfSpeech, Color(0xFF3949AB).copy(alpha = 0.55f), Color(0xFFC5CAE9))
                                    }
                                }

                                if (word.pronunciation.isNotBlank()) {
                                    Text(
                                        text = "Phiên âm: ${word.pronunciation}",
                                        fontSize = 14.5.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Color(0xFFCE93D8)
                                    )
                                }

                                Text(
                                    text = "🇻🇳 Nghĩa: ${word.meaning}",
                                    fontSize = 17.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF59D)
                                )

                                Text(
                                    text = "Trạng thái: ${LockScreenPrefs.statusLabel(word.learnedStatus)}",
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontWeight = FontWeight.SemiBold
                                )

                                if (word.example.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.25f))
                                            .padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Ví dụ: ${word.example}",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.94f)
                                        )
                                        if (word.translation.isNotBlank()) {
                                            Text(
                                                text = "Dịch: ${word.translation}",
                                                fontSize = 12.5.sp,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onSpeak(word.word, 1.0f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5))
                                    ) {
                                        Text("🔊 Đọc từ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = { onSpeak(word.word, 0.70f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                    ) {
                                        Text("🐢 Chậm 0.7x", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                                    }
                                    if (word.example.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { onSpeak(word.example, 0.95f) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                            border = BorderStroke(1.dp, Color(0xFF64B5F6).copy(alpha = 0.7f))
                                        ) {
                                            Text("▶️ Ví dụ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFBBDEFB))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (sentence != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, Color(0xFFCE93D8).copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                                        LockScreenBadge("💬 MẪU CÂU", Color(0xFF8E24AA).copy(alpha = 0.5f), Color(0xFFF3E5F5))
                                        if (sentence.level.isNotBlank()) {
                                            LockScreenBadge(sentence.level, Color(0xFF00897B).copy(alpha = 0.45f), Color(0xFFE0F2F1))
                                        }
                                        if (sentence.topic.isNotBlank()) {
                                            LockScreenBadge(sentence.topic, Color.White.copy(alpha = 0.16f), Color.White)
                                        }
                                    }
                                    if (sentencePositionText.isNotBlank()) {
                                        Text(sentencePositionText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE1BEE7))
                                    }
                                }

                                Text(
                                    text = sentence.structure,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    lineHeight = 28.sp
                                )

                                if (sentence.pronunciation.isNotBlank()) {
                                    Text(
                                        text = "Phiên âm: ${sentence.pronunciation}",
                                        fontSize = 14.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Color(0xFF80DEEA)
                                    )
                                }

                                Text(
                                    text = "🇻🇳 Nghĩa: ${sentence.meaning}",
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF59D)
                                )

                                if (sentence.example.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.25f))
                                            .padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Ví dụ: ${sentence.example}",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.94f)
                                        )
                                        if (sentence.exampleTranslation.isNotBlank()) {
                                            Text(
                                                text = "Dịch: ${sentence.exampleTranslation}",
                                                fontSize = 12.5.sp,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onSpeak(sentence.spokenText.ifBlank { sentence.structure }, 0.96f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B1FA2))
                                    ) {
                                        Text("🔊 Đọc câu", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = { onSpeak(sentence.spokenText.ifBlank { sentence.structure }, 0.70f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                    ) {
                                        Text("🐢 Chậm 0.7x", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                                    }
                                    if (sentence.example.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { onSpeak(sentence.example, 0.95f) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                            border = BorderStroke(1.dp, Color(0xFFCE93D8).copy(alpha = 0.7f))
                                        ) {
                                            Text("▶️ Ví dụ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFE1BEE7))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (word == null && sentence == null) {
                        Text(
                            text = "Bạn đang tắt cả Từ vựng và Mẫu câu trên màn hình khóa.\nHãy nhấn nút '✨ Cả 2' phía trên hoặc bật trong Cài đặt BQ VocaPlay.",
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(20.dp)
                        )
                    }
                }

                // Bottom Action Controls (Browse Previous / Shuffle / Next + Open App + Close)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPrev,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Text("⬅️ Trước", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = onShuffle,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Text("🔄 Đổi khác", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = onNext,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Text("Tiếp ➡️", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.5.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenApp,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            )
                        ) {
                            Text("📱 Mở app", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                        Button(
                            onClick = onCloseToUnlock,
                            modifier = Modifier.weight(1.7f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00ACC1),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = if (isPreview) "✓ Đóng xem thử" else "🔓 Đóng để mở khóa",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
