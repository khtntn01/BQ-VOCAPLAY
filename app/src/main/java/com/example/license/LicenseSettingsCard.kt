package com.example.license

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextAlign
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
                        Text("Thông tin & Kích hoạt bản quyền", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "BQ VocaPlay • Bản quyền chính hãng theo mã máy",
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
                    Text("• Tác giả / Chủ bản quyền: ${LicenseManager.PAYMENT_OWNER}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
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

            // Always-Visible VietQR Payment Card with Copy buttons for Account Number & Bank Name
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "💳 Thanh toán & Nhận key bản quyền",
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Quét mã VietQR hoặc sao chép thông tin chuyển khoản bên dưới:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Image(
                        painter = painterResource(id = R.drawable.license_qr_bidv),
                        contentDescription = "Mã VietQR BIDV thanh toán bản quyền BQ VocaPlay",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(6.dp)
                    )

                    val transferNote = "BQVP ${state.hwid}"

                    // Account Holder
                    Text(
                        text = "Chủ tài khoản: ${LicenseManager.PAYMENT_OWNER}",
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    // Bank Name Row + Copy
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ngân hàng:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(LicenseManager.PAYMENT_BANK, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                            FilledTonalButton(
                                onClick = { copyToClipboard("tên ngân hàng", LicenseManager.PAYMENT_BANK) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("📋 Chép NH", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Account Number Row + Copy
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Số tài khoản:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    LicenseManager.PAYMENT_ACCOUNT,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            FilledTonalButton(
                                onClick = { copyToClipboard("số tài khoản", LicenseManager.PAYMENT_ACCOUNT) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("📋 Chép STK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Transfer Note Row + Copy
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Nội dung chuyển khoản gợi ý:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    transferNote,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            OutlinedButton(
                                onClick = { copyToClipboard("nội dung chuyển khoản", transferNote) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("📋 Chép ND", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                Text("Thao tác này chỉ xóa thông tin bản quyền lưu trên máy này. Muốn chuyển sang máy khác, vui lòng liên hệ tác giả để Reset mã máy (HWID).")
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
