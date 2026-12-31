package com.example.license

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.launch

@Composable
fun LicenseSettingsCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var state by remember { mutableStateOf(LicenseManager.loadState(context)) }
    var keyInput by remember { mutableStateOf(state.licenseKey) }
    var nameInput by remember { mutableStateOf(state.customerName) }
    var contactInput by remember { mutableStateOf(state.contact) }
    var serverUrlInput by remember { mutableStateOf(state.serverUrl) }

    var showQr by remember { mutableStateOf(false) }
    var showServerConfig by remember { mutableStateOf(state.serverUrl.isBlank()) }
    var showDeactivateDialog by remember { mutableStateOf(false) }

    var isBusy by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    fun copyToClipboard(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "📋 Đã sao chép $label!", Toast.LENGTH_SHORT).show()
    }

    val effectiveStatus = state.effectiveStatus
    val (badgeLabel, badgeBg, badgeFg) = when (effectiveStatus) {
        LicenseManager.STATUS_ACTIVE -> Triple("✅ Đã kích hoạt", Color(0xFFE8F5E9), Color(0xFF1B5E20))
        LicenseManager.STATUS_EXPIRED -> Triple("⏰ Đã hết hạn", Color(0xFFFFF3E0), Color(0xFFE65100))
        LicenseManager.STATUS_BLOCKED -> Triple("⛔ Bị khóa", Color(0xFFFFEBEE), Color(0xFFB71C1C))
        LicenseManager.STATUS_WRONG_DEVICE -> Triple("⚠️ Sai thiết bị", Color(0xFFFFF8E1), Color(0xFFE65100))
        else -> Triple("Chưa kích hoạt", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("license_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔐", fontSize = 26.sp)
                    Column {
                        Text("Thông tin bản quyền & Kích hoạt", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Quản lý key qua Google Sheet • Gắn theo mã máy (HWID)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = badgeLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg
                    )
                }
            }

            HorizontalDivider()

            // License Info Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("• Ứng dụng: BQ VocaPlay (Android)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("• Tác giả / Chủ tài khoản: ${LicenseManager.PAYMENT_OWNER}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mã máy của bạn (HWID):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = state.hwid,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(
                            onClick = { copyToClipboard("mã máy (HWID)", state.hwid) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("📋 Sao chép", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (state.licenseKey.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp))
                        Text("• Mã Key: ${state.licenseKey}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        if (state.customerName.isNotBlank()) {
                            Text("• Khách hàng: ${state.customerName}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (state.contact.isNotBlank()) {
                            Text("• SĐT / Email: ${state.contact}", style = MaterialTheme.typography.bodySmall)
                        }
                        val planText = if (state.days == 0) "Vĩnh viễn" else "${state.days} ngày"
                        Text("• Gói bản quyền: $planText", style = MaterialTheme.typography.bodySmall)
                        if (state.expiresAt.isNotBlank()) {
                            Text("• Ngày hết hạn: ${state.expiresAt}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = badgeFg)
                        }
                        if (state.activatedAt.isNotBlank()) {
                            Text("• Ngày kích hoạt: ${state.activatedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (state.lastCheckedAt.isNotBlank()) {
                            Text("• Lần cuối kiểm tra: ${state.lastCheckedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Activation Form
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it.uppercase() },
                label = { Text("Mã Key bản quyền") },
                placeholder = { Text("VD: BQVP-ABCD-EFGH-IJKL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("license_key_input"),
                shape = RoundedCornerShape(10.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Tên khách hàng") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = contactInput,
                    onValueChange = { contactInput = it },
                    label = { Text("SĐT / Email") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        isBusy = true
                        feedbackText = null
                        scope.launch {
                            val res = LicenseManager.activateOnline(context, keyInput, nameInput, contactInput)
                            isBusy = false
                            state = LicenseManager.loadState(context)
                            res.onSuccess {
                                keyInput = it.licenseKey
                                nameInput = it.customerName
                                contactInput = it.contact
                                feedbackIsError = false
                                feedbackText = "✅ ${it.lastMessage.ifBlank { "Kích hoạt bản quyền thành công!" }}"
                                Toast.makeText(context, "✅ Kích hoạt bản quyền thành công!", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                feedbackIsError = true
                                feedbackText = "❌ ${err.localizedMessage ?: "Kích hoạt thất bại."}"
                            }
                        }
                    },
                    enabled = !isBusy && keyInput.isNotBlank(),
                    modifier = Modifier.weight(1.3f).testTag("license_activate_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (isBusy) "Đang xử lý..." else "🔑 Kích hoạt bản quyền", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (state.licenseKey.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            isBusy = true
                            feedbackText = null
                            scope.launch {
                                val res = LicenseManager.checkOnline(context)
                                isBusy = false
                                state = LicenseManager.loadState(context)
                                res.onSuccess {
                                    feedbackIsError = false
                                    feedbackText = "✅ ${it.lastMessage.ifBlank { "Bản quyền hợp lệ!" }}"
                                }.onFailure { err ->
                                    feedbackIsError = true
                                    feedbackText = "⚠️ ${err.localizedMessage ?: "Không kiểm tra được."}"
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🔄 Kiểm tra", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (state.licenseKey.isNotBlank()) {
                TextButton(
                    onClick = { showDeactivateDialog = true },
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("🗑️ Gỡ mã key khỏi thiết bị này", fontSize = 11.5.sp)
                }
            }

            feedbackText?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (feedbackIsError) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (feedbackIsError) Color(0xFFB71C1C) else Color(0xFF1B5E20)
                    )
                }
            }

            // Expandable VietQR Payment Section
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showQr = !showQr }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("💳 Thanh toán & Nhận key (VietQR BIDV)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(if (showQr) "▲ Ẩn" else "▼ Xem mã QR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (showQr) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.license_qr_bidv),
                                contentDescription = "Mã VietQR BIDV thanh toán bản quyền BQ VocaPlay",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .padding(6.dp)
                            )
                            Text(LicenseManager.PAYMENT_OWNER, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall)
                            Text("STK: ${LicenseManager.PAYMENT_ACCOUNT} • ${LicenseManager.PAYMENT_BANK}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            val transferNote = "BQVP ${state.hwid}"
                            Text("Nội dung CK gợi ý: $transferNote", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { copyToClipboard("số tài khoản BIDV", LicenseManager.PAYMENT_ACCOUNT) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("📋 Sao chép STK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { copyToClipboard("nội dung chuyển khoản", transferNote) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("📋 Chép nội dung CK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Google Apps Script Server Config
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showServerConfig = !showServerConfig }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⚙️ Cấu hình máy chủ Google Sheet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(if (showServerConfig) "▲ Ẩn" else "▼ Mở", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (showServerConfig) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Dán URL Web App (đuôi /exec) đã triển khai từ Google Sheet \"${LicenseManager.SHEET_NAME}\":",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = serverUrlInput,
                                onValueChange = { serverUrlInput = it.trim() },
                                label = { Text("URL Google Apps Script (/exec)") },
                                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        LicenseManager.saveServerUrl(context, serverUrlInput)
                                        state = LicenseManager.loadState(context)
                                        feedbackIsError = false
                                        feedbackText = "✅ Đã lưu URL máy chủ Google Sheet!"
                                        Toast.makeText(context, "Đã lưu URL máy chủ!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("💾 Lưu URL", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        LicenseManager.saveServerUrl(context, serverUrlInput)
                                        state = LicenseManager.loadState(context)
                                        isBusy = true
                                        scope.launch {
                                            val res = LicenseManager.pingServer(context)
                                            isBusy = false
                                            res.onSuccess { msg ->
                                                feedbackIsError = false
                                                feedbackText = "✅ $msg"
                                            }.onFailure { err ->
                                                feedbackIsError = true
                                                feedbackText = "❌ ${err.localizedMessage ?: "Lỗi kết nối."}"
                                            }
                                        }
                                    },
                                    enabled = !isBusy && serverUrlInput.startsWith("https://"),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("📡 Kiểm tra kết nối", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text("Gỡ key khỏi thiết bị?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Thao tác này chỉ xóa thông tin bản quyền lưu trên máy này. Muốn chuyển sang máy khác, quản trị viên cần Reset mã máy (HWID) trên Google Sheet \"${LicenseManager.SHEET_NAME}\".")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LicenseManager.deactivateLocal(context)
                        state = LicenseManager.loadState(context)
                        keyInput = ""
                        feedbackText = "ℹ️ Đã gỡ mã key khỏi thiết bị này."
                        feedbackIsError = false
                        showDeactivateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Gỡ key")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) { Text("Hủy") }
            }
        )
    }
}
