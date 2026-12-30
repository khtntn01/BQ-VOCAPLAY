package com.example.ui.vocabulary

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Word
import com.example.ui.viewmodel.WordViewModel

@Composable
fun AddWordFromVietnameseDialog(
    wordViewModel: WordViewModel,
    onDismiss: () -> Unit,
    onWordSaved: (Word) -> Unit
) {
    var vietnameseInput by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf("B1") }
    var isGenerating by remember { mutableStateOf(false) }
    var generatedWord by remember { mutableStateOf<Word?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Editable fields for when generated
    var editWord by remember { mutableStateOf("") }
    var editPartOfSpeech by remember { mutableStateOf("(n) Danh từ") }
    var editPronunciation by remember { mutableStateOf("") }
    var editMeaning by remember { mutableStateOf("") }
    var editExample by remember { mutableStateOf("") }
    var editTranslation by remember { mutableStateOf("") }
    var editTopic by remember { mutableStateOf("") }

    fun generate() {
        if (vietnameseInput.isBlank()) return
        isGenerating = true
        errorMessage = null
        wordViewModel.generateWordFromVietnamese(vietnameseInput.trim(), selectedLevel) { word, error ->
            isGenerating = false
            if (error != null) {
                errorMessage = error
            } else if (word != null) {
                generatedWord = word
                editWord = word.word
                editPartOfSpeech = word.displayPartOfSpeech
                editPronunciation = word.pronunciation
                editMeaning = word.meaning
                editExample = word.example
                editTranslation = word.translation
                editTopic = word.topic
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🇻🇳", fontSize = 20.sp)
                        }
                        Column {
                            Text(
                                text = "Tạo Từ Vựng Từ Tiếng Việt",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Nhập nghĩa tiếng Việt, AI tự động sinh từ tiếng Anh chuẩn",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Vietnamese Input Field
                    OutlinedTextField(
                        value = vietnameseInput,
                        onValueChange = { 
                            vietnameseInput = it
                            if (generatedWord != null) generatedWord = null
                        },
                        label = { Text("Nhập từ / cụm từ / ý nghĩa tiếng Việt") },
                        placeholder = { Text("Ví dụ: sự kiên trì, người chu đáo, vượt qua khó khăn...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        trailingIcon = {
                            if (vietnameseInput.isNotEmpty()) {
                                IconButton(onClick = { 
                                    vietnameseInput = ""
                                    generatedWord = null
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Xóa")
                                }
                            }
                        }
                    )

                    // Quick suggestion chips
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Gợi ý nhanh:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val suggestions = listOf("sự kiên trì", "sáng tạo", "ấm cúng", "khởi nghiệp", "tự lập", "thân thiện", "đáng tin cậy", "bền vững")
                            items(suggestions) { sugg ->
                                AssistChip(
                                    onClick = {
                                        vietnameseInput = sugg
                                        generate()
                                    },
                                    label = { Text(sugg, fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    // Level selector chips
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Trình độ từ vựng mong muốn:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val levels = listOf("A1", "A2", "B1", "B2", "C1")
                            levels.forEach { lvl ->
                                FilterChip(
                                    selected = selectedLevel == lvl,
                                    onClick = { selectedLevel = lvl },
                                    label = { Text(lvl) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Generate Button
                    Button(
                        onClick = { generate() },
                        enabled = vietnameseInput.isNotBlank() && !isGenerating,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI đang tìm từ tiếng Anh phù hợp nhất...")
                        } else {
                            Text("Tạo từ vựng bằng AI ✨", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Error display
                    if (errorMessage != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("⚠️", fontSize = 20.sp)
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // Generated Result Preview & Edit Card
                    if (generatedWord != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Kết quả đề xuất từ AI:",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { wordViewModel.speak(editWord) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Text("🔊", fontSize = 18.sp)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = editWord,
                                        onValueChange = { editWord = it },
                                        label = { Text("Từ tiếng Anh") },
                                        modifier = Modifier.weight(1.2f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = editPronunciation,
                                        onValueChange = { editPronunciation = it },
                                        label = { Text("Phiên âm") },
                                        modifier = Modifier.weight(0.8f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                OutlinedTextField(
                                    value = editPartOfSpeech,
                                    onValueChange = { editPartOfSpeech = it },
                                    label = { Text("Từ loại (ví dụ: (n) Danh từ, (v) Động từ...)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp)
                                )

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(com.example.data.PartOfSpeechHelper.standardTypes) { posType ->
                                        FilterChip(
                                            selected = editPartOfSpeech.equals(posType, ignoreCase = true),
                                            onClick = { editPartOfSpeech = posType },
                                            label = { Text(posType, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = editMeaning,
                                    onValueChange = { editMeaning = it },
                                    label = { Text("Tất cả nghĩa tiếng Việt") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 3,
                                    shape = RoundedCornerShape(10.dp)
                                )

                                OutlinedTextField(
                                    value = editExample,
                                    onValueChange = { editExample = it },
                                    label = { Text("Câu ví dụ tiếng Anh") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 3,
                                    shape = RoundedCornerShape(10.dp)
                                )

                                OutlinedTextField(
                                    value = editTranslation,
                                    onValueChange = { editTranslation = it },
                                    label = { Text("Dịch nghĩa câu ví dụ") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 2,
                                    shape = RoundedCornerShape(10.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = editTopic,
                                        onValueChange = { editTopic = it },
                                        label = { Text("Chủ đề") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = selectedLevel,
                                        onValueChange = { selectedLevel = it },
                                        label = { Text("Cấp độ") },
                                        modifier = Modifier.weight(0.6f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Đóng")
                    }

                    Button(
                        onClick = {
                            if (editWord.isNotBlank() && editMeaning.isNotBlank()) {
                                val newWord = Word(
                                    word = editWord.trim(),
                                    pronunciation = editPronunciation.trim(),
                                    meaning = editMeaning.trim(),
                                    example = editExample.trim(),
                                    translation = editTranslation.trim(),
                                    topic = if (editTopic.isNotBlank()) editTopic.trim() else "Từ vựng AI",
                                    level = selectedLevel,
                                    partOfSpeech = com.example.data.PartOfSpeechHelper.formatDisplay(
                                        editPartOfSpeech.trim(),
                                        editWord.trim(),
                                        editMeaning.trim(),
                                        editExample.trim()
                                    )
                                )
                                wordViewModel.addWord(newWord)
                                onWordSaved(newWord)
                            }
                        },
                        enabled = generatedWord != null && editWord.isNotBlank(),
                        modifier = Modifier.weight(2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Lưu vào kho từ vựng 💾", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
