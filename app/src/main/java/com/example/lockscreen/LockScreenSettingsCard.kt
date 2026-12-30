package com.example.lockscreen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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

    var hasOverlayPerm by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context))
    }
    var hasNotifPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Re-check permissions whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
                hasNotifPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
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
                        "Tự động hiện 1 từ vựng hoặc mẫu câu tiếng Anh ngay khi bật sáng màn hình trước khi bạn mở khóa điện thoại.",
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
                                "🔒 Đã bật hiển thị trên màn hình khóa! Hãy cấp quyền bên dưới để hoạt động ổn định.",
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
                        "Quyền cần cấp để tự hiện khi bật màn hình:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (hasOverlayPerm) Color(0xFF2E7D32).copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (hasOverlayPerm) "✅ Hiển thị trên ứng dụng khác" else "⚠️ Hiển thị trên ứng dụng khác",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Text(
                                    text = "Cho phép hiện thẻ học ngay trước màn hình khóa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!hasOverlayPerm) {
                                Button(
                                    onClick = {
                                        try {
                                            val i = Intent(
                                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                            context.startActivity(i)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Hãy mở Cài đặt → Ứng dụng → BQ VocaPlay → Hiển thị trên ứng dụng khác", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Cấp quyền", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (hasNotifPerm) Color(0xFF2E7D32).copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (hasNotifPerm) "✅ Quyền Thông báo" else "⚠️ Quyền Thông báo",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Text(
                                    text = "Dùng cho dịch vụ chạy nền & thông báo trên màn hình khóa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!hasNotifPerm) {
                                Button(
                                    onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Cho phép", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Content mode selection
                Text(
                    "Nội dung hiển thị trên màn hình khóa:",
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
                        Text("Hiển thị 1 từ vựng + phiên âm + nghĩa + đọc âm thanh", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Text("Hiển thị 1 mẫu câu + phiên âm + nghĩa + đọc âm thanh", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                }
                                if (s != null) {
                                    putExtra("sent_structure", s.structure)
                                    putExtra("sent_spoken", s.spokenText)
                                    putExtra("sent_ipa", s.pronunciation)
                                    putExtra("sent_meaning", s.meaning)
                                    putExtra("sent_example", s.example)
                                    putExtra("sent_translation", s.exampleTranslation)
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
