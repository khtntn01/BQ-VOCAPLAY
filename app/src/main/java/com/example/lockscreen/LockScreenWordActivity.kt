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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LockScreenWordActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Show cleanly OVER the lock screen WITHOUT bypassing device security
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        tts = try {
            TextToSpeech(this, this)
        } catch (_: Throwable) {
            null
        }

        val initialWord = readWordFromIntent(intent) ?: if (LockScreenPrefs.showWord(this)) {
            LockScreenPrefs.loadAllWords(this).randomOrNull()
        } else null

        val initialSentence = readSentenceFromIntent(intent) ?: if (LockScreenPrefs.showSentence(this)) {
            LockScreenPrefs.loadAllSentences(this).randomOrNull()
        } else null

        val isPreview = intent?.getBooleanExtra("is_preview", false) == true

        setContent {
            var currentWord by remember { mutableStateOf(initialWord) }
            var currentSentence by remember { mutableStateOf(initialSentence) }
            var nowText by remember { mutableStateOf(formatClock()) }
            var dateText by remember { mutableStateOf(formatDate()) }

            LaunchedEffect(Unit) {
                while (true) {
                    nowText = formatClock()
                    dateText = formatDate()
                    delay(10_000L)
                }
            }

            LockScreenCardUI(
                clockText = nowText,
                dateText = dateText,
                isPreview = isPreview,
                word = currentWord,
                sentence = currentSentence,
                onSpeak = { text, rate -> speakEnglish(text, rate) },
                onShuffle = {
                    val (nw, ns) = LockScreenPrefs.pickRandomPair(this@LockScreenWordActivity)
                    currentWord = nw
                    currentSentence = ns
                },
                onOpenApp = { openMainApp() },
                onCloseToUnlock = { finish() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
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
        try {
            tts?.language = Locale("en", "US")
            tts?.setPitch(1.0f)
            tts?.setSpeechRate(rate.coerceIn(0.5f, 1.5f))
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lockscreen_${System.currentTimeMillis()}")
        } catch (_: Exception) {}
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
                    override fun onDismissSucceeded() {
                        launchMain()
                    }
                    override fun onDismissCancelled() {
                        // Stay safely on lock screen if user cancels authentication
                    }
                    override fun onDismissError() {
                        finish()
                    }
                })
                return
            }
        }
        launchMain()
    }

    override fun onDestroy() {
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
            translation = intent?.getStringExtra("word_translation").orEmpty()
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
            exampleTranslation = intent?.getStringExtra("sent_translation").orEmpty()
        )
    }

    private fun formatClock(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    private fun formatDate(): String =
        SimpleDateFormat("EEEE, dd/MM/yyyy", Locale("vi", "VN")).format(Date())
            .replaceFirstChar { it.uppercase() }
}

@Composable
private fun LockScreenCardUI(
    clockText: String,
    dateText: String,
    isPreview: Boolean,
    word: LockScreenWordItem?,
    sentence: LockScreenSentenceItem?,
    onSpeak: (String, Float) -> Unit,
    onShuffle: () -> Unit,
    onOpenApp: () -> Unit,
    onCloseToUnlock: () -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0B192C),
            Color(0xFF102A43),
            Color(0xFF173B63)
        )
    )

    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Brand + Clock Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_custom),
                            contentDescription = "BQ VocaPlay",
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            text = if (isPreview) "BQ VOCAPLAY • XEM THỬ MÀN HÌNH KHÓA" else "BQ VOCAPLAY • HỌC NHANH TRƯỚC KHI MỞ KHÓA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = Color(0xFF90CAF9)
                        )
                    }
                    Text(
                        text = clockText,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = dateText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                // Middle Learning Cards (scrollable if both Word & Sentence are shown)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (word != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, Color(0xFF64B5F6).copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF1E88E5).copy(alpha = 0.35f)
                                    ) {
                                        Text(
                                            text = "📚 TỪ VỰNG",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFFBBDEFB)
                                        )
                                    }
                                    if (word.partOfSpeech.isNotBlank()) {
                                        Text(
                                            text = word.partOfSpeech,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF90CAF9)
                                        )
                                    }
                                }
                                Text(
                                    text = word.word,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    lineHeight = 36.sp
                                )
                                if (word.pronunciation.isNotBlank()) {
                                    Text(
                                        text = word.pronunciation,
                                        fontSize = 15.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Color(0xFFCE93D8)
                                    )
                                }
                                Text(
                                    text = "🇻🇳 ${word.meaning}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF59D)
                                )
                                if (word.example.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.22f))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = word.example,
                                            fontSize = 13.5.sp,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                        if (word.translation.isNotBlank()) {
                                            Text(
                                                text = "➔ ${word.translation}",
                                                fontSize = 12.sp,
                                                color = Color.White.copy(alpha = 0.68f)
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onSpeak(word.word, 1.0f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5))
                                    ) {
                                        Text("🔊 Nghe từ", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = { onSpeak(word.example.ifBlank { word.word }, 0.72f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                    ) {
                                        Text("🐢 Chậm 0.7x", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    if (sentence != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, Color(0xFFCE93D8).copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF8E24AA).copy(alpha = 0.4f)
                                ) {
                                    Text(
                                        text = "💬 MẪU CÂU",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFE1BEE7)
                                    )
                                }
                                Text(
                                    text = sentence.structure,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    lineHeight = 29.sp
                                )
                                if (sentence.pronunciation.isNotBlank()) {
                                    Text(
                                        text = sentence.pronunciation,
                                        fontSize = 14.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Color(0xFF80DEEA)
                                    )
                                }
                                Text(
                                    text = "🇻🇳 ${sentence.meaning}",
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF59D)
                                )
                                if (sentence.example.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.22f))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Ví dụ: ${sentence.example}",
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                        if (sentence.exampleTranslation.isNotBlank()) {
                                            Text(
                                                text = "➔ ${sentence.exampleTranslation}",
                                                fontSize = 12.sp,
                                                color = Color.White.copy(alpha = 0.68f)
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onSpeak(sentence.spokenText.ifBlank { sentence.structure }, 0.96f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B1FA2))
                                    ) {
                                        Text("🔊 Đọc câu", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = { onSpeak(sentence.spokenText.ifBlank { sentence.structure }, 0.7f) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                    ) {
                                        Text("🐢 Chậm 0.7x", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    if (word == null && sentence == null) {
                        Text(
                            text = "Bạn đang tắt cả Từ vựng và Mẫu câu trên màn hình khóa.\nHãy bật ít nhất 1 mục trong Cài đặt BQ VocaPlay.",
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(20.dp)
                        )
                    }
                }

                // Bottom Action Controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onShuffle,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Text("🔄 Đổi khác", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                        }
                        FilledTonalButton(
                            onClick = onOpenApp,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            )
                        ) {
                            Text("📱 Mở app", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Button(
                        onClick = onCloseToUnlock,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00ACC1),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (isPreview) "✓ Đóng xem thử" else "🔓 Đóng để mở khóa điện thoại",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}
