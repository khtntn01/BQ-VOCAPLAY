package com.example.lockscreen

import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    var isApplying by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(LockScreenPrefs.isSoundEnabled(context)) }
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
                            Text("TỪ VỰNG", fontSize = 8.sp, color = Color(0xFF7DD3FC), letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                            Text("serendipity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("/ˌser.ənˈdɪp.ə.ti/", fontSize = 10.sp, fontStyle = FontStyle.Italic, color = Color(0xFFC4B5FD))
                            Text("sự tình cờ may mắn", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFDE68A))
                        }
                        if (showWord && showSentence) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        if (showSentence && !showWord) {
                            Text("MẪU CÂU", fontSize = 8.sp, color = Color(0xFFD8B4FE), letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "How have you been?",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text("/haʊ hæv juː biːn/", fontSize = 10.sp, fontStyle = FontStyle.Italic, color = Color(0xFF7DD3FC))
                            Text("Dạo này bạn thế nào rồi?", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFDE68A))
                        } else if (showSentence) {
                            Text("How have you been? — Dạo này bạn thế nào?", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
                        }
                    }
                }

                // Content mode selection
                Text(
                    "Nội dung hiển thị trên ảnh nền khóa:",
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

                // Individual toggles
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
}
