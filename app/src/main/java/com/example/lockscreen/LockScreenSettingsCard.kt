package com.example.lockscreen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SentencePattern
import com.example.data.Word
import com.example.ui.viewmodel.WordViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LockScreenSettingsCard(wordViewModel: WordViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val enabled by wordViewModel.lockScreenEnabled.collectAsStateWithLifecycle()
    val showWord by wordViewModel.lockScreenShowWord.collectAsStateWithLifecycle()
    val showSentence by wordViewModel.lockScreenShowSentence.collectAsStateWithLifecycle()
    val allWords by wordViewModel.allWords.collectAsStateWithLifecycle()
    val allSentences by wordViewModel.allSentencePatterns.collectAsStateWithLifecycle()

    var isApplying by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(LockScreenPrefs.isSoundEnabled(context)) }
    var useSelectedOnly by remember { mutableStateOf(LockScreenPrefs.isUseSelectedOnly(context)) }
    var selectedWords by remember { mutableStateOf(LockScreenPrefs.loadSelectedWords(context)) }
    var selectedSentences by remember { mutableStateOf(LockScreenPrefs.loadSelectedSentences(context)) }
    var showWordPicker by remember { mutableStateOf(false) }
    var showSentencePicker by remember { mutableStateOf(false) }
    var lastSummary by remember { mutableStateOf(LockScreenPrefs.getLastSummary(context)) }
    var lastLog by remember { mutableStateOf(LockScreenPrefs.getLastLog(context)) }
    var hasBatteryUnrestricted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
                    ?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        )
    }

    fun refreshState() {
        soundEnabled = LockScreenPrefs.isSoundEnabled(context)
        useSelectedOnly = LockScreenPrefs.isUseSelectedOnly(context)
        selectedWords = LockScreenPrefs.loadSelectedWords(context)
        selectedSentences = LockScreenPrefs.loadSelectedSentences(context)
        lastSummary = LockScreenPrefs.getLastSummary(context)
        lastLog = LockScreenPrefs.getLastLog(context)
        hasBatteryUnrestricted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
                ?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshState()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun applyNow(reason: String) {
        if (!showWord && !showSentence) {
            Toast.makeText(context, "Hãy bật ít nhất Từ vựng hoặc Mẫu câu trước!", Toast.LENGTH_SHORT).show()
            return
        }
        isApplying = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                LockScreenService.rotateWallpaperNow(context, reason)
            }
            isApplying = false
            refreshState()
            res.onSuccess {
                Toast.makeText(context, "✅ Đã hiển thị thẳng lên ảnh nền màn hình khóa! Hãy khóa máy rồi bật sáng xem ngay.", Toast.LENGTH_LONG).show()
            }.onFailure { err ->
                Toast.makeText(context, "❌ Không thể đặt ảnh nền khóa: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val previewWord = if (useSelectedOnly && selectedWords.isNotEmpty()) selectedWords.first() else null
    val previewSentence = if (useSelectedOnly && selectedSentences.isNotEmpty()) selectedSentences.first() else null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_screen_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🖼️", fontSize = 22.sp)
                        Text("Ảnh nền màn hình khóa", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Đặt trực tiếp Từ vựng / Mẫu câu, phiên âm IPA và nghĩa tiếng Việt lên chính hình nền màn hình khóa — hiện ngay 0ms khi sáng màn hình, KHÔNG pop-up, KHÔNG cần bấm mở, giữ nguyên ảnh nền màn hình chính!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { newVal ->
                        wordViewModel.updateLockScreenSettings(enabled = newVal)
                        if (newVal) {
                            LockScreenService.start(context, skipInitialRotate = true)
                            applyNow("bật tính năng")
                        } else {
                            LockScreenService.stop(context)
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    LockScreenWallpaperRenderer.clearLockScreenWallpaper(context)
                                }
                                LockScreenPrefs.writeLog(context, "Đã tắt & khôi phục ảnh nền khóa mặc định.")
                                refreshState()
                                Toast.makeText(context, "Đã tắt và khôi phục ảnh nền màn hình khóa mặc định!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("lock_screen_master_switch")
                )
            }

            if (enabled) {
                HorizontalDivider()

                // Mini Live Preview of the Lock Screen Wallpaper
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF061224), Color(0xFF0D213D), Color(0xFF133158))
                            )
                        )
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("08:30", fontSize = 18.sp, fontWeight = FontWeight.Light, color = Color.White.copy(alpha = 0.72f))
                        if (showWord) {
                            val wTitle = previewWord?.word ?: "serendipity"
                            val wIpa = previewWord?.pronunciation ?: "/ˌser.ənˈdɪp.ə.ti/"
                            val wMeaning = previewWord?.meaning ?: "sự tình cờ may mắn"
                            Text("TỪ VỰNG", fontSize = 8.sp, color = Color(0xFF7DD3FC), letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                            Text(wTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (wIpa.isNotBlank()) {
                                Text(wIpa, fontSize = 10.sp, fontStyle = FontStyle.Italic, color = Color(0xFFC4B5FD), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(wMeaning, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFDE68A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (showWord && showSentence) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        if (showSentence && !showWord) {
                            val sTitle = previewSentence?.structure ?: "How have you been?"
                            val sIpa = previewSentence?.pronunciation ?: "/haʊ hæv juː biːn/"
                            val sMeaning = previewSentence?.meaning ?: "Dạo này bạn thế nào rồi?"
                            Text("MẪU CÂU", fontSize = 8.sp, color = Color(0xFFD8B4FE), letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                            Text(sTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (sIpa.isNotBlank()) {
                                Text(sIpa, fontSize = 10.sp, fontStyle = FontStyle.Italic, color = Color(0xFF7DD3FC), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(sMeaning, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFDE68A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else if (showSentence) {
                            val sTitle = previewSentence?.structure ?: "How have you been?"
                            val sMeaning = previewSentence?.meaning ?: "Dạo này bạn thế nào?"
                            Text("$sTitle — $sMeaning", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Content type mode selection
                Text(
                    "Loại nội dung hiển thị trên ảnh nền khóa:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = showWord && !showSentence,
                        onClick = {
                            wordViewModel.updateLockScreenSettings(enabled = true, showWord = true, showSentence = false)
                            LockScreenService.syncServiceState(context)
                            applyNow("đổi sang Chỉ Từ vựng")
                        },
                        label = { Text("📚 Chỉ từ", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !showWord && showSentence,
                        onClick = {
                            wordViewModel.updateLockScreenSettings(enabled = true, showWord = false, showSentence = true)
                            LockScreenService.syncServiceState(context)
                            applyNow("đổi sang Chỉ Mẫu câu")
                        },
                        label = { Text("💬 Chỉ câu", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = showWord && showSentence,
                        onClick = {
                            wordViewModel.updateLockScreenSettings(enabled = true, showWord = true, showSentence = true)
                            LockScreenService.syncServiceState(context)
                            applyNow("đổi sang Cả 2")
                        },
                        label = { Text("✨ Cả 2", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Focused Study Selection Section (Random All vs Selected Items Only)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "🎯 Nguồn từ vựng / mẫu câu hiển thị:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !useSelectedOnly,
                                onClick = {
                                    useSelectedOnly = false
                                    LockScreenPrefs.setUseSelectedOnly(context, false)
                                    applyNow("chuyển sang ngẫu nhiên tất cả")
                                },
                                label = { Text("🎲 Ngẫu nhiên tất cả", fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = useSelectedOnly,
                                onClick = {
                                    useSelectedOnly = true
                                    LockScreenPrefs.setUseSelectedOnly(context, true)
                                    if (selectedWords.isNotEmpty() || selectedSentences.isNotEmpty()) {
                                        applyNow("chỉ học danh sách đã chọn")
                                    } else {
                                        Toast.makeText(context, "Hãy bấm chọn từ vựng hoặc mẫu câu bên dưới để ghim!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                label = { Text("🎯 Chỉ mục đã chọn", fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showWordPicker = true },
                                modifier = Modifier.weight(1f).testTag("pick_lockscreen_words_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text("📚 Chọn từ (${selectedWords.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { showSentencePicker = true },
                                modifier = Modifier.weight(1f).testTag("pick_lockscreen_sentences_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text("💬 Chọn câu (${selectedSentences.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        if (useSelectedOnly) {
                            if (selectedWords.isEmpty() && selectedSentences.isEmpty()) {
                                Text(
                                    "⚠️ Chưa chọn từ/câu nào — hiện tạm lấy ngẫu nhiên. Hãy bấm 'Chọn từ' hoặc 'Chọn câu' để tập trung học đúng mục bạn muốn!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE65100)
                                )
                            } else {
                                Text(
                                    "Đang lặp lần lượt qua ${selectedWords.size} từ vựng và ${selectedSentences.size} mẫu câu đã chọn mỗi lần tắt màn hình:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (selectedWords.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        selectedWords.take(10).forEach { item ->
                                            InputChip(
                                                selected = true,
                                                onClick = {
                                                    val updated = selectedWords.filterNot { it.word.equals(item.word, ignoreCase = true) }
                                                    selectedWords = updated
                                                    LockScreenPrefs.saveSelectedWords(context, updated)
                                                    if (showWord) applyNow("gỡ từ đã chọn")
                                                },
                                                label = { Text("📚 ${item.word} ✕", fontSize = 11.sp, maxLines = 1) }
                                            )
                                        }
                                        if (selectedWords.size > 10) {
                                            AssistChip(
                                                onClick = { showWordPicker = true },
                                                label = { Text("+${selectedWords.size - 10} từ", fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                }
                                if (selectedSentences.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        selectedSentences.take(6).forEach { item ->
                                            InputChip(
                                                selected = true,
                                                onClick = {
                                                    val updated = selectedSentences.filterNot { it.structure.equals(item.structure, ignoreCase = true) }
                                                    selectedSentences = updated
                                                    LockScreenPrefs.saveSelectedSentences(context, updated)
                                                    if (showSentence) applyNow("gỡ câu đã chọn")
                                                },
                                                label = {
                                                    Text(
                                                        "💬 ${item.structure.take(24)}${if (item.structure.length > 24) "…" else ""} ✕",
                                                        fontSize = 11.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                            )
                                        }
                                        if (selectedSentences.size > 6) {
                                            AssistChip(
                                                onClick = { showSentencePicker = true },
                                                label = { Text("+${selectedSentences.size - 6} câu", fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Individual switches
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("📚 Từ vựng trên màn hình khóa", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("Từ tiếng Anh + phiên âm IPA + nghĩa tiếng Việt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showWord,
                        onCheckedChange = {
                            wordViewModel.updateLockScreenSettings(showWord = it)
                            LockScreenService.syncServiceState(context)
                            if (it || showSentence) applyNow("cập nhật tùy chọn")
                        },
                        modifier = Modifier.testTag("lock_screen_word_switch")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("💬 Mẫu câu trên màn hình khóa", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("Câu tiếng Anh + phiên âm IPA + nghĩa tiếng Việt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showSentence,
                        onCheckedChange = {
                            wordViewModel.updateLockScreenSettings(showSentence = it)
                            LockScreenService.syncServiceState(context)
                            if (it || showWord) applyNow("cập nhật tùy chọn")
                        },
                        modifier = Modifier.testTag("lock_screen_sentence_switch")
                    )
                }

                // Audio playback toggle on wake
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("🔊 Âm thanh đọc trên màn hình khóa", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("Tự đọc tiếng Anh của từ/mẫu câu đang hiển thị mỗi khi bật sáng màn hình (theo âm lượng đa phương tiện).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { checked ->
                            soundEnabled = checked
                            LockScreenPrefs.setSoundEnabled(context, checked)
                            LockScreenService.syncServiceState(context)
                            Toast.makeText(
                                context,
                                if (checked) "🔊 Đã bật đọc tiếng Anh khi bật sáng màn hình khóa!" else "🔇 Đã tắt âm thanh màn hình khóa.",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("lock_screen_sound_switch")
                    )
                }

                if (soundEnabled) {
                    FilledTonalButton(
                        onClick = {
                            LockScreenService.speakPreviewNow(context)
                            Toast.makeText(context, "🔊 Đang phát thử âm thanh màn hình khóa...", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🔊 Nghe thử âm thanh đang đặt trên nền khóa", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { applyNow("đổi thủ công") },
                        enabled = !isApplying && (showWord || showSentence),
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            if (isApplying) "Đang đặt..." else "🔄 Đổi từ/câu nền khóa",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    LockScreenWallpaperRenderer.clearLockScreenWallpaper(context)
                                }
                                LockScreenPrefs.writeLog(context, "Đã khôi phục ảnh nền khóa mặc định.")
                                refreshState()
                                Toast.makeText(context, "Đã khôi phục ảnh nền màn hình khóa mặc định!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("♻️ Khôi phục nền", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !hasBatteryUnrestricted) {
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                                )
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                } catch (_: Exception) {}
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🔋 Bỏ giới hạn pin để tự đổi câu mỗi lần khóa máy", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Current Status
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (lastSummary.isNotBlank()) {
                            Text(
                                text = "✅ Đang đặt trên nền khóa: $lastSummary",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                        Text(
                            text = "Nhật ký: $lastLog",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showWordPicker) {
        SelectLockScreenWordsDialog(
            allWords = allWords,
            initiallySelected = selectedWords,
            onDismiss = { showWordPicker = false },
            onConfirm = { picked ->
                selectedWords = picked
                LockScreenPrefs.saveSelectedWords(context, picked)
                if (picked.isNotEmpty()) {
                    useSelectedOnly = true
                    LockScreenPrefs.setUseSelectedOnly(context, true)
                }
                showWordPicker = false
                if (showWord && (picked.isNotEmpty() || !useSelectedOnly)) {
                    applyNow("áp dụng ${picked.size} từ đã chọn")
                } else {
                    refreshState()
                }
            }
        )
    }

    if (showSentencePicker) {
        SelectLockScreenSentencesDialog(
            allSentences = allSentences,
            initiallySelected = selectedSentences,
            onDismiss = { showSentencePicker = false },
            onConfirm = { picked ->
                selectedSentences = picked
                LockScreenPrefs.saveSelectedSentences(context, picked)
                if (picked.isNotEmpty()) {
                    useSelectedOnly = true
                    LockScreenPrefs.setUseSelectedOnly(context, true)
                }
                showSentencePicker = false
                if (showSentence && (picked.isNotEmpty() || !useSelectedOnly)) {
                    applyNow("áp dụng ${picked.size} mẫu câu đã chọn")
                } else {
                    refreshState()
                }
            }
        )
    }
}

@Composable
private fun SelectLockScreenWordsDialog(
    allWords: List<Word>,
    initiallySelected: List<LockScreenWordItem>,
    onDismiss: () -> Unit,
    onConfirm: (List<LockScreenWordItem>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var topicFilter by remember { mutableStateOf("ALL") }
    val selectedKeys = remember {
        mutableStateListOf<String>().apply {
            addAll(initiallySelected.map { it.word.trim().lowercase() })
        }
    }
    val itemsByKey = remember(allWords, initiallySelected) {
        val map = linkedMapOf<String, LockScreenWordItem>()
        allWords.forEach { w ->
            val key = w.word.trim().lowercase()
            if (key.isNotBlank()) {
                map[key] = LockScreenWordItem(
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
        initiallySelected.forEach { item ->
            val key = item.word.trim().lowercase()
            if (key.isNotBlank() && key !in map) {
                map[key] = item
            }
        }
        map
    }

    val allItems = remember(itemsByKey) { itemsByKey.values.toList() }
    val topics = remember(allItems) {
        allItems.map { it.topic.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(allItems, query, topicFilter) {
        val q = query.trim().lowercase()
        allItems.filter { w ->
            val matchTopic = when (topicFilter) {
                "ALL" -> true
                "FAV" -> w.isFavorite
                else -> w.topic.equals(topicFilter, ignoreCase = true)
            }
            val matchQ = q.isEmpty() ||
                w.word.lowercase().contains(q) ||
                w.meaning.lowercase().contains(q) ||
                w.topic.lowercase().contains(q)
            matchTopic && matchQ
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "📚 Chọn từ vựng hiển thị màn hình khóa",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Tìm từ tiếng Anh, nghĩa, chủ đề...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = topicFilter == "ALL", onClick = { topicFilter = "ALL" }, label = { Text("Tất cả (${allItems.size})", fontSize = 11.sp) })
                    FilterChip(selected = topicFilter == "FAV", onClick = { topicFilter = "FAV" }, label = { Text("⭐ Yêu thích", fontSize = 11.sp) })
                    topics.forEach { t ->
                        FilterChip(selected = topicFilter == t, onClick = { topicFilter = t }, label = { Text(t, fontSize = 11.sp) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            filtered.forEach { item ->
                                val k = item.word.trim().lowercase()
                                if (k !in selectedKeys) selectedKeys.add(k)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) { Text("✅ Chọn đang lọc (${filtered.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    TextButton(
                        onClick = { selectedKeys.clear() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) { Text("🗑️ Bỏ chọn hết", fontSize = 11.sp, color = MaterialTheme.colorScheme.error) }
                }
                HorizontalDivider()

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Không tìm thấy từ vựng phù hợp.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.word.trim().lowercase() }) { item ->
                            val key = item.word.trim().lowercase()
                            val checked = key in selectedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent)
                                    .clickable {
                                        if (checked) selectedKeys.remove(key) else selectedKeys.add(key)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it && key !in selectedKeys) selectedKeys.add(key)
                                        else if (!it) selectedKeys.remove(key)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(item.word, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        if (item.pronunciation.isNotBlank()) {
                                            Text(item.pronunciation, style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Text(item.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (item.isFavorite) Text("⭐", fontSize = 12.sp)
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            val chosen = selectedKeys.mapNotNull { itemsByKey[it] }
                            onConfirm(chosen)
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("💾 Lưu & Áp dụng (${selectedKeys.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectLockScreenSentencesDialog(
    allSentences: List<SentencePattern>,
    initiallySelected: List<LockScreenSentenceItem>,
    onDismiss: () -> Unit,
    onConfirm: (List<LockScreenSentenceItem>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var topicFilter by remember { mutableStateOf("ALL") }
    val selectedKeys = remember {
        mutableStateListOf<String>().apply {
            addAll(initiallySelected.map { it.structure.trim().lowercase() })
        }
    }
    val itemsByKey = remember(allSentences, initiallySelected) {
        val map = linkedMapOf<String, LockScreenSentenceItem>()
        allSentences.forEach { s ->
            val key = s.structure.trim().lowercase()
            if (key.isNotBlank()) {
                map[key] = LockScreenSentenceItem(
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
        initiallySelected.forEach { item ->
            val key = item.structure.trim().lowercase()
            if (key.isNotBlank() && key !in map) {
                map[key] = item
            }
        }
        map
    }

    val allItems = remember(itemsByKey) { itemsByKey.values.toList() }
    val topics = remember(allItems) {
        allItems.map { it.topic.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(allItems, query, topicFilter) {
        val q = query.trim().lowercase()
        allItems.filter { s ->
            val matchTopic = when (topicFilter) {
                "ALL" -> true
                "FAV" -> s.isFavorite
                else -> s.topic.equals(topicFilter, ignoreCase = true)
            }
            val matchQ = q.isEmpty() ||
                s.structure.lowercase().contains(q) ||
                s.meaning.lowercase().contains(q) ||
                s.topic.lowercase().contains(q)
            matchTopic && matchQ
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "💬 Chọn mẫu câu hiển thị màn hình khóa",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Tìm mẫu câu tiếng Anh, nghĩa, chủ đề...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = topicFilter == "ALL", onClick = { topicFilter = "ALL" }, label = { Text("Tất cả (${allItems.size})", fontSize = 11.sp) })
                    FilterChip(selected = topicFilter == "FAV", onClick = { topicFilter = "FAV" }, label = { Text("⭐ Yêu thích", fontSize = 11.sp) })
                    topics.forEach { t ->
                        FilterChip(selected = topicFilter == t, onClick = { topicFilter = t }, label = { Text(t, fontSize = 11.sp) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            filtered.forEach { item ->
                                val k = item.structure.trim().lowercase()
                                if (k !in selectedKeys) selectedKeys.add(k)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) { Text("✅ Chọn đang lọc (${filtered.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    TextButton(
                        onClick = { selectedKeys.clear() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) { Text("🗑️ Bỏ chọn hết", fontSize = 11.sp, color = MaterialTheme.colorScheme.error) }
                }
                HorizontalDivider()

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Không tìm thấy mẫu câu phù hợp.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.structure.trim().lowercase() }) { item ->
                            val key = item.structure.trim().lowercase()
                            val checked = key in selectedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent)
                                    .clickable {
                                        if (checked) selectedKeys.remove(key) else selectedKeys.add(key)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it && key !in selectedKeys) selectedKeys.add(key)
                                        else if (!it) selectedKeys.remove(key)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.structure, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (item.pronunciation.isNotBlank()) {
                                        Text(item.pronunciation, style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(item.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (item.isFavorite) Text("⭐", fontSize = 12.sp)
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            val chosen = selectedKeys.mapNotNull { itemsByKey[it] }
                            onConfirm(chosen)
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("💾 Lưu & Áp dụng (${selectedKeys.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
