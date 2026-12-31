package com.example.lockscreen

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.WordViewModel

@Composable
fun LockScreenSettingsCard(wordViewModel: WordViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val enabled by wordViewModel.lockScreenEnabled.collectAsStateWithLifecycle()
    val showWord by wordViewModel.lockScreenShowWord.collectAsStateWithLifecycle()
    val showSentence by wordViewModel.lockScreenShowSentence.collectAsStateWithLifecycle()

    fun checkOverlay(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    fun checkNotif(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun checkFullScreen(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm?.canUseFullScreenIntent() ?: true
    }

    fun checkBatteryUnrestricted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    var hasOverlayPerm by remember { mutableStateOf(checkOverlay()) }
    var hasNotifPerm by remember { mutableStateOf(checkNotif()) }
    var hasFullScreenPerm by remember { mutableStateOf(checkFullScreen()) }
    var hasBatteryUnrestricted by remember { mutableStateOf(checkBatteryUnrestricted()) }
    var serviceRunning by remember { mutableStateOf(LockScreenService.isRunning) }
    var lastLogText by remember { mutableStateOf(LockScreenPrefs.getLastLog(context)) }

    fun refreshDiagnostics() {
        hasOverlayPerm = checkOverlay()
        hasNotifPerm = checkNotif()
        hasFullScreenPerm = checkFullScreen()
        hasBatteryUnrestricted = checkBatteryUnrestricted()
        serviceRunning = LockScreenService.isRunning
        lastLogText = LockScreenPrefs.getLastLog(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshDiagnostics()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            Toast.makeText(context, "✅ Đã cấp quyền thông báo cho màn hình khóa!", Toast.LENGTH_SHORT).show()
            LockScreenService.syncServiceState(context)
        } else {
            Toast.makeText(context, "⚠️ Chưa cấp quyền thông báo. Android cần quyền này để giữ thẻ học màn hình khóa.", Toast.LENGTH_LONG).show()
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_screen_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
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
                        Text("🔒", fontSize = 22.sp)
                        Text("Hiển thị trên màn hình khóa", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Hiển thị đầy đủ từ vựng / mẫu câu (từ loại, chủ đề, trình độ, phiên âm, nghĩa, ví dụ, dịch nghĩa & nút đọc) ngay khi bật sáng màn hình trước khi mở khóa điện thoại.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { newVal ->
                        wordViewModel.updateLockScreenSettings(enabled = newVal)
                        LockScreenService.syncServiceState(context)
                        if (newVal) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            Toast.makeText(
                                context,
                                "🔒 Đã bật hiển thị trên màn hình khóa! Hãy cấp đầy đủ các quyền bên dưới để tự hiện ngay khi sáng màn hình.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Toast.makeText(context, "Đã tắt hiển thị trên màn hình khóa.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("lock_screen_master_switch")
                )
            }

            if (enabled) {
                HorizontalDivider()

                // Permission Checklist
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Quyền cần cấp để tự hiện ngay khi bật sáng màn hình:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        PermissionStatusRow(
                            granted = hasOverlayPerm,
                            title = "Hiển thị trên ứng dụng khác",
                            desc = "Bắt buộc để mở thẻ học trực tiếp trước khi mở khóa",
                            buttonLabel = "Cấp quyền",
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Mở Cài đặt → Ứng dụng → BQ VocaPlay → Hiển thị trên ứng dụng khác", Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        PermissionStatusRow(
                            granted = hasFullScreenPerm,
                            title = "Hiển thị toàn màn hình (Android 14+)",
                            desc = "Giúp hiện ngay khi chưa mở khóa trên Android 14 / 15",
                            buttonLabel = "Mở quyền",
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}"))
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Mở Cài đặt → Ứng dụng → Quyền truy cập đặc biệt → Thông báo toàn màn hình", Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionStatusRow(
                            granted = hasNotifPerm,
                            title = "Quyền Thông báo",
                            desc = "Dùng cho dịch vụ chạy nền & thông báo trên màn hình khóa",
                            buttonLabel = "Cho phép",
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        PermissionStatusRow(
                            granted = hasBatteryUnrestricted,
                            title = "Không giới hạn pin (chạy nền)",
                            desc = "Tránh hệ thống tự tắt thẻ học màn hình khóa khi máy nghỉ lâu",
                            buttonLabel = "Bỏ giới hạn",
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
                            }
                        )
                    }

                    Text(
                        "💡 Với máy Xiaomi / Oppo / Vivo / Samsung: hãy mở cài đặt ứng dụng BQ VocaPlay bên dưới → bật 'Tự khởi chạy', 'Hiển thị trên màn hình khóa' và 'Cửa sổ pop-up khi chạy nền'.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                )
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("⚙️ Mở cài đặt ứng dụng BQ VocaPlay (Quyền OEM)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Live Diagnostic Status Box
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (serviceRunning) "🟢 Dịch vụ chạy nền: Đang hoạt động" else "🔴 Dịch vụ chạy nền: Đang tắt",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (serviceRunning) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                                )
                                TextButton(
                                    onClick = {
                                        LockScreenService.syncServiceState(context)
                                        refreshDiagnostics()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("↻ Làm mới", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = "Nhật ký gần nhất: $lastLogText",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Content mode selection
                Text(
                    "Nội dung mặc định hiển thị trên màn hình khóa:",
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
                        },
                        label = { Text("📚 Chỉ từ", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !showWord && showSentence,
                        onClick = {
                            wordViewModel.updateLockScreenSettings(enabled = true, showWord = false, showSentence = true)
                            LockScreenService.syncServiceState(context)
                        },
                        label = { Text("💬 Chỉ câu", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = showWord && showSentence,
                        onClick = {
                            wordViewModel.updateLockScreenSettings(enabled = true, showWord = true, showSentence = true)
                            LockScreenService.syncServiceState(context)
                        },
                        label = { Text("✨ Cả 2", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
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
                        Text("📚 Từ vựng trên màn hình khóa", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("Đầy đủ: từ, từ loại, chủ đề, trình độ, IPA, nghĩa, ví dụ & âm thanh", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showWord,
                        onCheckedChange = {
                            wordViewModel.updateLockScreenSettings(showWord = it)
                            LockScreenService.syncServiceState(context)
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
                        Text("Đầy đủ: cấu trúc, chủ đề, trình độ, IPA, nghĩa, ví dụ & âm thanh", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showSentence,
                        onCheckedChange = {
                            wordViewModel.updateLockScreenSettings(showSentence = it)
                            LockScreenService.syncServiceState(context)
                        },
                        modifier = Modifier.testTag("lock_screen_sentence_switch")
                    )
                }

                if (!showWord && !showSentence) {
                    Text(
                        "⚠️ Bạn đang tắt cả Từ vựng lẫn Mẫu câu. Hãy bật ít nhất 1 mục để hiển thị trên màn hình khóa!",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            val (w, s) = LockScreenPrefs.pickRandomPair(context)
                            val previewIntent = Intent(context, LockScreenWordActivity::class.java).apply {
                                putExtra("is_preview", true)
                                if (w != null) {
                                    putExtra("word_text", w.word)
                                    putExtra("word_ipa", w.pronunciation)
                                    putExtra("word_meaning", w.meaning)
                                    putExtra("word_pos", w.partOfSpeech)
                                    putExtra("word_example", w.example)
                                    putExtra("word_translation", w.translation)
                                    putExtra("word_topic", w.topic)
                                    putExtra("word_level", w.level)
                                    putExtra("word_status", w.learnedStatus)
                                }
                                if (s != null) {
                                    putExtra("sent_structure", s.structure)
                                    putExtra("sent_spoken", s.spokenText)
                                    putExtra("sent_ipa", s.pronunciation)
                                    putExtra("sent_meaning", s.meaning)
                                    putExtra("sent_example", s.example)
                                    putExtra("sent_translation", s.exampleTranslation)
                                    putExtra("sent_topic", s.topic)
                                    putExtra("sent_level", s.level)
                                }
                            }
                            context.startActivity(previewIntent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("👁️ Xem thử màn hình khóa ngay", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    granted: Boolean,
    title: String,
    desc: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (granted) Color(0xFF2E7D32).copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = if (granted) "✅ $title" else "⚠️ $title",
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!granted) {
            Button(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(buttonLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
