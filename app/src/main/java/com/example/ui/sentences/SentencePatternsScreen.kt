@file:OptIn(ExperimentalLayoutApi::class)

package com.example.ui.sentences

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SentencePattern
import com.example.data.Word
import com.example.ui.viewmodel.ImportResult
import com.example.ui.viewmodel.WordViewModel
import com.example.utils.SentenceFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SentencePatternsScreen(
    wordViewModel: WordViewModel,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val allPatterns by wordViewModel.allSentencePatterns.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf("ALL") }
    var selectedLevel by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingPattern by remember { mutableStateOf<SentencePattern?>(null) }
    var deletingPattern by remember { mutableStateOf<SentencePattern?>(null) }

    val topics = remember(allPatterns) {
        allPatterns.map { it.topic.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val levels = listOf("ALL", "A1", "A2", "B1", "B2", "C1")

    val filteredPatterns = remember(allPatterns, searchQuery, selectedTopic, selectedLevel) {
        val q = searchQuery.trim().lowercase()
        allPatterns.filter { p ->
            val matchTopic = when (selectedTopic) {
                "ALL" -> true
                "FAV" -> p.isFavorite
                else -> p.topic.equals(selectedTopic, ignoreCase = true)
            }
            val matchLevel = selectedLevel == "ALL" || p.level.equals(selectedLevel, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                p.structure.lowercase().contains(q) ||
                p.pronunciation.lowercase().contains(q) ||
                p.meaning.lowercase().contains(q) ||
                p.example.lowercase().contains(q) ||
                p.exampleTranslation.lowercase().contains(q) ||
                p.topic.lowercase().contains(q)
            matchTopic && matchLevel && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "💬 Mẫu câu tiếng Anh",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Hiển thị ${filteredPatterns.size}/${allPatterns.size} mẫu câu • Cấu trúc, phiên âm, nghĩa & âm thanh",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("add_sentence_pattern_button")
            ) {
                Text("➕ Thêm", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Quick tip bar linking to Import/Export in Settings
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenSettings() },
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "📂 Xuất/nhập file mẫu câu (Word, Excel, TXT) & bật/tắt hiển thị trong Cài đặt",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Mở ➔",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Search Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Tìm cấu trúc câu, nghĩa tiếng Việt, chủ đề...") },
            leadingIcon = { Text("🔍", fontSize = 16.sp) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    TextButton(onClick = { searchQuery = "" }) {
                        Text("✕")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sentence_search_input"),
            shape = RoundedCornerShape(14.dp)
        )

        // Topic Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTopic == "ALL",
                onClick = { selectedTopic = "ALL" },
                label = { Text("Tất cả (${allPatterns.size})", fontSize = 12.sp) }
            )
            FilterChip(
                selected = selectedTopic == "FAV",
                onClick = { selectedTopic = "FAV" },
                label = { Text("⭐ Yêu thích (${allPatterns.count { it.isFavorite }})", fontSize = 12.sp) }
            )
            topics.forEach { topic ->
                FilterChip(
                    selected = selectedTopic == topic,
                    onClick = { selectedTopic = topic },
                    label = { Text(topic, fontSize = 12.sp) }
                )
            }
        }

        // Level Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            levels.forEach { lvl ->
                val label = if (lvl == "ALL") "Mọi trình độ" else "Cấp $lvl"
                FilterChip(
                    selected = selectedLevel == lvl,
                    onClick = { selectedLevel = lvl },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }

        // Patterns List
        if (filteredPatterns.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("💬", fontSize = 48.sp)
                    Text(
                        text = if (allPatterns.isEmpty()) "Chưa có mẫu câu nào" else "Không tìm thấy mẫu câu phù hợp",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showAddDialog = true }) {
                            Text("➕ Thêm mẫu câu")
                        }
                        if (allPatterns.isEmpty()) {
                            OutlinedButton(onClick = {
                                wordViewModel.resetDefaultSentencePatterns()
                                Toast.makeText(context, "Đã khôi phục 30 mẫu câu mặc định!", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("♻️ Khôi phục mẫu gốc")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredPatterns, key = { it.id }) { item ->
                    SentencePatternCard(
                        item = item,
                        onSpeakStructure = {
                            wordViewModel.speakWithRate(item.spokenStructure, 1.0f, forceEnglish = true)
                        },
                        onSpeakSlow = {
                            wordViewModel.speakWithRate(item.example.ifBlank { item.spokenStructure }, 0.70f, forceEnglish = true)
                        },
                        onSpeakExample = {
                            val txt = item.example.ifBlank { item.spokenStructure }
                            wordViewModel.speakWithRate(txt, 1.0f, forceEnglish = true)
                        },
                        onToggleFavorite = { wordViewModel.toggleSentenceFavorite(item) },
                        onEdit = { editingPattern = item },
                        onDelete = { deletingPattern = item }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditSentencePatternDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { newItem ->
                wordViewModel.addSentencePattern(newItem)
                showAddDialog = false
                Toast.makeText(context, "✅ Đã thêm mẫu câu mới! (+5 XP)", Toast.LENGTH_SHORT).show()
            }
        )
    }

    editingPattern?.let { current ->
        AddEditSentencePatternDialog(
            initial = current,
            onDismiss = { editingPattern = null },
            onSave = { updated ->
                wordViewModel.updateSentencePattern(updated)
                editingPattern = null
                Toast.makeText(context, "✅ Đã cập nhật mẫu câu!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    deletingPattern?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPattern = null },
            title = { Text("Xóa mẫu câu?", fontWeight = FontWeight.Bold) },
            text = { Text("Bạn có chắc muốn xóa mẫu câu \"${target.structure}\" không?") },
            confirmButton = {
                Button(
                    onClick = {
                        wordViewModel.deleteSentencePattern(target)
                        deletingPattern = null
                        Toast.makeText(context, "🗑️ Đã xóa mẫu câu!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPattern = null }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun SentencePatternCard(
    item: SentencePattern,
    onSpeakStructure: () -> Unit,
    onSpeakSlow: () -> Unit,
    onSpeakExample: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top badges & action icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = item.topic,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = item.level,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
                        Text(if (item.isFavorite) "⭐" else "☆", fontSize = 18.sp)
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Text("✏️", fontSize = 15.sp)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Text("🗑️", fontSize = 15.sp)
                    }
                }
            }

            // Structure
            Text(
                text = item.structure,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                lineHeight = 23.sp
            )

            // Pronunciation IPA
            if (item.pronunciation.isNotBlank()) {
                Text(
                    text = item.pronunciation,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Medium
                )
            }

            // Vietnamese Meaning
            Text(
                text = "🇻🇳 ${item.meaning}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Example box
            if (item.example.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Ví dụ: ${item.example}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (item.exampleTranslation.isNotBlank()) {
                            Text(
                                text = "➔ ${item.exampleTranslation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Audio playback row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSpeakStructure,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("🔊 Đọc câu", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onSpeakSlow,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("🐢 Chậm 0.7x", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (item.example.isNotBlank()) {
                    OutlinedButton(
                        onClick = onSpeakExample,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("▶️ Ví dụ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditSentencePatternDialog(
    initial: SentencePattern?,
    onDismiss: () -> Unit,
    onSave: (SentencePattern) -> Unit
) {
    var structure by remember(initial) { mutableStateOf(initial?.structure ?: "") }
    var pronunciation by remember(initial) { mutableStateOf(initial?.pronunciation ?: "") }
    var meaning by remember(initial) { mutableStateOf(initial?.meaning ?: "") }
    var example by remember(initial) { mutableStateOf(initial?.example ?: "") }
    var exampleTranslation by remember(initial) { mutableStateOf(initial?.exampleTranslation ?: "") }
    var topic by remember(initial) { mutableStateOf(initial?.topic ?: "Giao tiếp hàng ngày") }
    var level by remember(initial) { mutableStateOf(initial?.level ?: "A2") }

    val levelOptions = listOf("A1", "A2", "B1", "B2", "C1")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) "➕ Thêm mẫu câu mới" else "✏️ Chỉnh sửa mẫu câu",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = structure,
                    onValueChange = { structure = it },
                    label = { Text("Cấu trúc câu tiếng Anh *") },
                    placeholder = { Text("VD: Would you mind + V-ing?") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = pronunciation,
                    onValueChange = { pronunciation = it },
                    label = { Text("Phiên âm (IPA)") },
                    placeholder = { Text("VD: /wʊd juː maɪnd/") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("Nghĩa tiếng Việt *") },
                    placeholder = { Text("VD: Bạn có phiền nếu làm gì không?") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    label = { Text("Câu ví dụ tiếng Anh (đọc âm thanh)") },
                    placeholder = { Text("VD: Would you mind opening the window?") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = exampleTranslation,
                    onValueChange = { exampleTranslation = it },
                    label = { Text("Dịch câu ví dụ") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Chủ đề") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                Text("Trình độ:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    levelOptions.forEach { lvl ->
                        FilterChip(
                            selected = level == lvl,
                            onClick = { level = lvl },
                            label = { Text(lvl, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val result = (initial ?: SentencePattern(
                                structure = structure.trim(),
                                pronunciation = pronunciation.trim(),
                                meaning = meaning.trim()
                            )).copy(
                                structure = structure.trim(),
                                pronunciation = pronunciation.trim(),
                                meaning = meaning.trim(),
                                example = example.trim(),
                                exampleTranslation = exampleTranslation.trim(),
                                topic = topic.trim().ifBlank { "Giao tiếp hàng ngày" },
                                level = level
                            )
                            onSave(result)
                        },
                        enabled = structure.isNotBlank() && meaning.isNotBlank(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("💾 Lưu mẫu câu", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Reusable Home Screen Quick Display Card: displays 1 Word, 1 Sentence Pattern, or Both,
 * controlled by user preferences in Settings.
 */
@Composable
fun DailyQuickDisplayCard(
    words: List<Word>,
    sentences: List<SentencePattern>,
    quickDisplayEnabled: Boolean,
    showWord: Boolean,
    showSentence: Boolean,
    seed: Int,
    onShuffle: () -> Unit,
    onSpeak: (String, Float) -> Unit,
    onOpenSentences: () -> Unit,
    onOpenSettings: () -> Unit
) {
    if (!quickDisplayEnabled || (!showWord && !showSentence)) return

    val featuredWord = remember(words, seed) {
        if (words.isEmpty()) null else words[kotlin.math.abs((seed * 7 + 3)) % words.size]
    }
    val featuredSentence = remember(sentences, seed) {
        if (sentences.isEmpty()) null else sentences[kotlin.math.abs((seed * 5 + 1)) % sentences.size]
    }

    if ((!showWord || featuredWord == null) && (!showSentence || featuredSentence == null)) return

    val modeBadge = when {
        showWord && showSentence -> "Từ vựng + Mẫu câu"
        showWord -> "Chỉ Từ vựng"
        else -> "Chỉ Mẫu câu"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_quick_display_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("✨", fontSize = 18.sp)
                    Text(
                        text = "Hiển thị nhanh hôm nay",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = modeBadge,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onShuffle, modifier = Modifier.size(32.dp)) {
                        Text("🔄", fontSize = 15.sp)
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(32.dp)) {
                        Text("⚙️", fontSize = 15.sp)
                    }
                }
            }

            if (showWord && featuredWord != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "📚 1 TỪ VỰNG TIẾNG ANH",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = featuredWord.word,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = featuredWord.shortPartOfSpeechSymbol,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (featuredWord.pronunciation.isNotBlank()) {
                                Text(
                                    text = featuredWord.pronunciation,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = featuredWord.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledTonalButton(
                                onClick = { onSpeak(featuredWord.word, 1.0f) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Text("🔊", fontSize = 16.sp)
                            }
                            TextButton(
                                onClick = { onSpeak(featuredWord.word, 0.7f) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("🐢", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            if (showSentence && featuredSentence != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSentences() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "💬 1 MẪU CÂU TIẾNG ANH",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = featuredSentence.structure,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (featuredSentence.pronunciation.isNotBlank()) {
                                Text(
                                    text = featuredSentence.pronunciation,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = featuredSentence.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    onSpeak(featuredSentence.example.ifBlank { featuredSentence.spokenStructure }, 0.95f)
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Text("🔊", fontSize = 16.sp)
                            }
                            TextButton(
                                onClick = {
                                    onSpeak(featuredSentence.example.ifBlank { featuredSentence.spokenStructure }, 0.7f)
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("🐢", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings Card: Toggle displaying 1 English word, 1 sentence pattern, or both
 * across Home Screen & Reminder Popup/Notifications.
 */
@Composable
fun QuickDisplaySettingsCard(wordViewModel: WordViewModel) {
    val context = LocalContext.current
    val enabled by wordViewModel.quickDisplayEnabled.collectAsStateWithLifecycle()
    val showWord by wordViewModel.showWordItem.collectAsStateWithLifecycle()
    val showSentence by wordViewModel.showSentenceItem.collectAsStateWithLifecycle()
    val reminderType by wordViewModel.reminderType.collectAsStateWithLifecycle()
    val reminderSoundSource by wordViewModel.reminderSoundSource.collectAsStateWithLifecycle()
    val reminderCustomMessage by wordViewModel.reminderCustomMessage.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_display_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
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
                        Text("👁️", fontSize = 22.sp)
                        Text("Hiển thị Từ vựng / Mẫu câu", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Tùy chọn bật/tắt hiển thị 1 từ vựng, 1 mẫu câu tiếng Anh hoặc cả 2 trên Trang chủ và Popup nhắc nhở.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = {
                        wordViewModel.updateQuickDisplaySettings(enabled = it)
                        Toast.makeText(
                            context,
                            if (it) "Đã bật hiển thị nhanh Từ vựng / Mẫu câu!" else "Đã tắt thẻ hiển thị nhanh.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("quick_display_master_switch")
                )
            }

            if (enabled) {
                HorizontalDivider()

                Text(
                    "Chọn nhanh chế độ hiển thị:",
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
                            wordViewModel.updateQuickDisplaySettings(enabled = true, showWord = true, showSentence = false)
                        },
                        label = { Text("📚 Chỉ từ", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !showWord && showSentence,
                        onClick = {
                            wordViewModel.updateQuickDisplaySettings(enabled = true, showWord = false, showSentence = true)
                        },
                        label = { Text("💬 Chỉ câu", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = showWord && showSentence,
                        onClick = {
                            wordViewModel.updateQuickDisplaySettings(enabled = true, showWord = true, showSentence = true)
                        },
                        label = { Text("✨ Cả 2", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Individual ON/OFF switches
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
                        Text("📚 Hiển thị Từ vựng tiếng Anh", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("Gồm từ vựng, phiên âm IPA, nghĩa tiếng Việt & nút nghe", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showWord,
                        onCheckedChange = {
                            wordViewModel.updateQuickDisplaySettings(showWord = it)
                        },
                        modifier = Modifier.testTag("quick_display_word_switch")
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
                        Text("💬 Hiển thị Mẫu câu tiếng Anh", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("Gồm cấu trúc câu, phiên âm IPA, nghĩa tiếng Việt & nút nghe", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showSentence,
                        onCheckedChange = {
                            wordViewModel.updateQuickDisplaySettings(showSentence = it)
                        },
                        modifier = Modifier.testTag("quick_display_sentence_switch")
                    )
                }

                if (!showWord && !showSentence) {
                    Text(
                        "⚠️ Bạn đang tắt cả hai mục. Hãy bật ít nhất Từ vựng hoặc Mẫu câu để hiển thị!",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            val testIntent = Intent(context, com.example.receiver.ReminderReceiver::class.java).apply {
                                putExtra("reminder_type", reminderType)
                                putExtra("reminder_sound_source", reminderSoundSource)
                                putExtra("reminder_custom_message", reminderCustomMessage)
                                putExtra("is_test", true)
                            }
                            context.sendBroadcast(testIntent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🔔 Xem thử hiển thị trên Popup ngay", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

/**
 * Settings Card: Batch Import & Export English Sentence Patterns (TXT, Word .docx, Excel .xlsx, Paste Text).
 */
@Composable
fun SentenceImportExportSection(wordViewModel: WordViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allPatterns by wordViewModel.allSentencePatterns.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    var importResultState by remember { mutableStateOf<ImportResult?>(null) }
    var isProcessingFile by remember { mutableStateOf(false) }
    var selectedSampleFormat by remember { mutableStateOf(SentenceFileHelper.FORMAT_EXCEL) }
    var showExportDialog by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isProcessingFile = true
            scope.launch(Dispatchers.IO) {
                val res = wordViewModel.processSentenceImportFromUri(context, uri)
                withContext(Dispatchers.Main) {
                    isProcessingFile = false
                    importResultState = res
                    if (res.errorMsg == null) {
                        Toast.makeText(
                            context,
                            "✅ Nhập mẫu câu thành công! Thêm ${res.success} câu mới, cập nhật ${res.duplicates} câu trùng.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(context, res.errorMsg, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    val allMimeTypes = remember {
        arrayOf(
            "text/plain",
            "text/csv",
            "text/tab-separated-values",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "*/*"
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sentence_import_export_card"),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💬", fontSize = 28.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nhập & Xuất Mẫu câu tiếng Anh", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "7 cột: Cấu trúc câu | Phiên âm | Nghĩa tiếng Việt | Ví dụ | Dịch ví dụ | Chủ đề | Trình độ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { filePickerLauncher.launch(allMimeTypes) },
                    modifier = Modifier.weight(1f),
                    enabled = !isProcessingFile,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (isProcessingFile) "Đang đọc..." else "📥 Nhập file mẫu câu", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { showExportDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text("📤 Xuất (${allPatterns.size} câu)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Sample template download
            Text("Tải file mẫu câu chuẩn:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    SentenceFileHelper.FORMAT_WORD to "📘 Word",
                    SentenceFileHelper.FORMAT_EXCEL to "📊 Excel",
                    SentenceFileHelper.FORMAT_TXT to "📄 TXT"
                ).forEach { (fmt, label) ->
                    FilterChip(
                        selected = selectedSampleFormat == fmt,
                        onClick = { selectedSampleFormat = fmt },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { SentenceFileHelper.downloadSampleFile(context, selectedSampleFormat, shareFile = false) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("💾 Tải file mẫu", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(
                            ClipData.newPlainText("Sentence Pattern Template", SentenceFileHelper.buildTxtString(SentenceFileHelper.samplePatterns))
                        )
                        Toast.makeText(context, "Đã sao chép mẫu câu chuẩn!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("📋 Sao chép mẫu", fontSize = 12.sp)
                }
            }

            // Paste box
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                label = { Text("Hoặc dán trực tiếp danh sách mẫu câu") },
                placeholder = { Text("How have you been? | /haʊ hæv juː biːn/ | Dạo này bạn thế nào? | ... | ... | Giao tiếp hàng ngày | A1") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = RoundedCornerShape(10.dp)
            )
            Button(
                onClick = {
                    val res = wordViewModel.importSentencesFromText(textInput)
                    importResultState = res
                    if (res.errorMsg == null) {
                        textInput = ""
                        Toast.makeText(context, "✅ Đã nhập mẫu câu từ văn bản!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, res.errorMsg, Toast.LENGTH_LONG).show()
                    }
                },
                enabled = textInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Nhập mẫu câu từ văn bản dán 📂", fontWeight = FontWeight.Bold)
            }

            importResultState?.let { res ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Kết quả nhập mẫu câu:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text("✅ Thêm mới: ${res.success} mẫu câu", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        Text("🔄 Cập nhật trùng lặp: ${res.duplicates} mẫu câu", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        if (res.errors > 0) {
                            Text("❌ Dòng lỗi/bỏ qua: ${res.errors}", color = MaterialTheme.colorScheme.error)
                        }
                        if (res.errorMsg != null) {
                            Text("Lỗi: ${res.errorMsg}", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        wordViewModel.resetDefaultSentencePatterns()
                        Toast.makeText(context, "♻️ Đã khôi phục 30 mẫu câu gốc!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("♻️ Khôi phục mẫu gốc", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = {
                        wordViewModel.deleteAllSentencePatterns()
                        Toast.makeText(context, "🗑️ Đã xóa toàn bộ mẫu câu!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("🗑️ Xóa hết mẫu câu", fontSize = 11.sp)
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Xuất kho mẫu câu (${allPatterns.size} câu) 📤", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Chọn định dạng file bạn muốn xuất:", style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            showExportDialog = false
                            wordViewModel.exportAndShareSentencePatterns(context, SentenceFileHelper.FORMAT_WORD)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("📘 Xuất Word (.docx)", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            showExportDialog = false
                            wordViewModel.exportAndShareSentencePatterns(context, SentenceFileHelper.FORMAT_EXCEL)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("📊 Xuất Excel (.xlsx)", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            wordViewModel.exportAndShareSentencePatterns(context, SentenceFileHelper.FORMAT_TXT)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("📄 Xuất Văn bản (.txt)", fontWeight = FontWeight.Bold) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Hủy") }
            }
        )
    }
}
