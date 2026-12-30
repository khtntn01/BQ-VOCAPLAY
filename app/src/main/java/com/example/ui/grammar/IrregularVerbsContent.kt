package com.example.ui.grammar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IrregularVerb
import com.example.data.IrregularVerbData
import com.example.data.IrregularVerbGroup
import com.example.ui.viewmodel.WordViewModel

enum class IrregularVerbSearchScope(
    val label: String,
    val placeholder: String
) {
    ALL("Tất cả", "Tìm V1, V2, V3 hoặc nghĩa..."),
    V1("Theo V1", "Nhập động từ cột V1..."),
    V2("Theo V2", "Nhập động từ cột V2..."),
    V3("Theo V3", "Nhập động từ cột V3..."),
    MEANING("Theo nghĩa", "Nhập nghĩa tiếng Việt...")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IrregularVerbsContent(
    wordViewModel: WordViewModel,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchScope by remember { mutableStateOf(IrregularVerbSearchScope.ALL) }
    var selectedGroup by remember { mutableStateOf(IrregularVerbGroup.ALL) }
    var selectedSubGroup by remember { mutableStateOf<String?>(null) }
    var showOnlyBookmarked by remember { mutableStateOf(false) }
    var bookmarkedVerbIds by remember { mutableStateOf(setOf<Int>()) }
    var hideV2V3PracticeMode by remember { mutableStateOf(false) }

    var showSearchScopeMenu by remember { mutableStateOf(false) }
    var showGroupFilterMenu by remember { mutableStateOf(false) }
    var showGroupTipDialog by remember { mutableStateOf(false) }

    val filteredVerbs = remember(
        searchQuery,
        searchScope,
        selectedGroup,
        selectedSubGroup,
        showOnlyBookmarked,
        bookmarkedVerbIds
    ) {
        val query = searchQuery.trim().lowercase()
        IrregularVerbData.verbs.filter { verb ->
            val matchesSearch = if (query.isEmpty()) {
                true
            } else {
                when (searchScope) {
                    IrregularVerbSearchScope.ALL ->
                        verb.v1.lowercase().contains(query) ||
                            verb.v2.lowercase().contains(query) ||
                            verb.v3.lowercase().contains(query) ||
                            verb.meaning.lowercase().contains(query)
                    IrregularVerbSearchScope.V1 ->
                        verb.v1.lowercase().contains(query)
                    IrregularVerbSearchScope.V2 ->
                        verb.v2.lowercase().contains(query)
                    IrregularVerbSearchScope.V3 ->
                        verb.v3.lowercase().contains(query)
                    IrregularVerbSearchScope.MEANING ->
                        verb.meaning.lowercase().contains(query)
                }
            }

            val matchesGroup = selectedGroup == IrregularVerbGroup.ALL || verb.group == selectedGroup
            val matchesSubGroup = selectedSubGroup == null || verb.subGroup == selectedSubGroup
            val matchesBookmark = !showOnlyBookmarked || bookmarkedVerbIds.contains(verb.id)

            matchesSearch && matchesGroup && matchesSubGroup && matchesBookmark
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. ULTRA-COMPACT SEARCH & FILTER BAR (Row 1: Search Input + Search Scope Menu + Filter Menu + Practice Toggle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact Search Box with integrated Search Scope selector
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Search Scope Dropdown Trigger (V1 / V2 / V3 / Nghĩa / Tất cả)
                    Box {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showSearchScopeMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = searchScope.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Chọn cột tìm kiếm",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSearchScopeMenu,
                            onDismissRequest = { showSearchScopeMenu = false }
                        ) {
                            IrregularVerbSearchScope.values().forEach { scope ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = scope.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (searchScope == scope) FontWeight.Bold else FontWeight.Normal,
                                            color = if (searchScope == scope) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        searchScope = scope
                                        showSearchScopeMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Tìm kiếm",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = searchScope.placeholder,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("irregular_verb_search")
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Xóa tìm kiếm",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Compact Irregular Verb Filter Menu Button
            Box {
                val isFiltered = selectedGroup != IrregularVerbGroup.ALL || showOnlyBookmarked || selectedSubGroup != null
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFiltered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showGroupFilterMenu = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Lọc động từ",
                            tint = if (isFiltered) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = when {
                                showOnlyBookmarked -> "⭐ Đã lưu"
                                selectedSubGroup != null -> "Nhóm 5*"
                                selectedGroup == IrregularVerbGroup.ALL -> "Lọc"
                                else -> selectedGroup.shortName
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFiltered) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = if (isFiltered) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showGroupFilterMenu,
                    onDismissRequest = { showGroupFilterMenu = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "📋 Tất cả động từ (${IrregularVerbData.verbs.size})",
                                fontSize = 13.sp,
                                fontWeight = if (selectedGroup == IrregularVerbGroup.ALL && !showOnlyBookmarked) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            selectedGroup = IrregularVerbGroup.ALL
                            selectedSubGroup = null
                            showOnlyBookmarked = false
                            showGroupFilterMenu = false
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "⭐ Đã đánh dấu lưu (${bookmarkedVerbIds.size})",
                                fontSize = 13.sp,
                                fontWeight = if (showOnlyBookmarked) FontWeight.Bold else FontWeight.Normal,
                                color = if (showOnlyBookmarked) Color(0xFFE65100) else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            showOnlyBookmarked = !showOnlyBookmarked
                            showGroupFilterMenu = false
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    IrregularVerbGroup.values().filter { it != IrregularVerbGroup.ALL }.forEach { group ->
                        val isSelected = selectedGroup == group && selectedSubGroup == null
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${group.badgeIcon} ${group.title}",
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                selectedGroup = group
                                selectedSubGroup = null
                                showOnlyBookmarked = false
                                showGroupFilterMenu = false
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    // Sub-group quick filters for Group 5 inside the menu so no extra row is needed
                    listOf(
                        "Mẫu i ➔ a ➔ u" to "   ↳ Nhóm 5: Mẫu i ➔ a ➔ u",
                        "Mẫu ear ➔ ore ➔ orn" to "   ↳ Nhóm 5: Mẫu ear ➔ ore ➔ orn",
                        "Mẫu ew ➔ own" to "   ↳ Nhóm 5: Mẫu ew ➔ own",
                        "Biến đổi đặc biệt" to "   ↳ Nhóm 5: Biến đổi đặc biệt"
                    ).forEach { (subKey, label) ->
                        val isSubSelected = selectedGroup == IrregularVerbGroup.GROUP_5 && selectedSubGroup == subKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSubSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                selectedGroup = IrregularVerbGroup.GROUP_5
                                selectedSubGroup = subKey
                                showOnlyBookmarked = false
                                showGroupFilterMenu = false
                            }
                        )
                    }
                }
            }

            // Practice Mode Toggle (Ẩn V2/V3 để tự dò bài)
            FilledIconToggleButton(
                checked = hideV2V3PracticeMode,
                onCheckedChange = { hideV2V3PracticeMode = it },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp),
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    checkedContainerColor = Color(0xFF673AB7),
                    checkedContentColor = Color.White,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(
                    text = if (hideV2V3PracticeMode) "🧠" else "👁️",
                    fontSize = 15.sp
                )
            }
        }

        // 2. ULTRA-SLIM QUICK BAR (One-tap Search By V1/V2/V3/Nghĩa pills + Compact Status/Reset)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IrregularVerbSearchScope.values().forEach { scope ->
                val selected = searchScope == scope
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { searchScope = scope }
                ) {
                    Text(
                        text = when (scope) {
                            IrregularVerbSearchScope.ALL -> "Tất cả"
                            IrregularVerbSearchScope.V1 -> "V1"
                            IrregularVerbSearchScope.V2 -> "V2"
                            IrregularVerbSearchScope.V3 -> "V3"
                            IrregularVerbSearchScope.MEANING -> "Nghĩa"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Quick bookmark filter pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showOnlyBookmarked) Color(0xFFFFB300) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showOnlyBookmarked = !showOnlyBookmarked }
            ) {
                Text(
                    text = "⭐ (${bookmarkedVerbIds.size})",
                    fontSize = 10.5.sp,
                    fontWeight = if (showOnlyBookmarked) FontWeight.Bold else FontWeight.Medium,
                    color = if (showOnlyBookmarked) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            if (selectedGroup != IrregularVerbGroup.ALL) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showGroupTipDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = selectedSubGroup ?: selectedGroup.shortName,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Mẹo nhớ",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            Text(
                text = "${filteredVerbs.size} từ" + if (hideV2V3PracticeMode) " • Chạm V2/V3 để mở" else "",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (hideV2V3PracticeMode) Color(0xFF673AB7) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 3. IRREGULAR VERBS TABLE (Dạng bảng)
        if (filteredVerbs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("🔍", fontSize = 36.sp)
                    Text(
                        text = "Không tìm thấy động từ phù hợp",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    TextButton(
                        onClick = {
                            searchQuery = ""
                            searchScope = IrregularVerbSearchScope.ALL
                            selectedGroup = IrregularVerbGroup.ALL
                            selectedSubGroup = null
                            showOnlyBookmarked = false
                        }
                    ) {
                        Text("Đặt lại bộ lọc")
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // TABLE HEADER ROW
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableHeaderCell(
                            text = "V1",
                            subText = "Nguyên mẫu",
                            modifier = Modifier.weight(1f)
                        )
                        TableVerticalHeaderDivider()
                        TableHeaderCell(
                            text = "V2",
                            subText = "Quá khứ",
                            modifier = Modifier.weight(1f)
                        )
                        TableVerticalHeaderDivider()
                        TableHeaderCell(
                            text = "V3",
                            subText = "Phân từ",
                            modifier = Modifier.weight(1f)
                        )
                        TableVerticalHeaderDivider()
                        TableHeaderCell(
                            text = "Nghĩa",
                            subText = "Tiếng Việt",
                            modifier = Modifier.weight(1.25f)
                        )
                        TableVerticalHeaderDivider()
                        Text(
                            text = "🔊/⭐",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(46.dp)
                        )
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    // TABLE BODY ROWS
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = filteredVerbs,
                            key = { _, verb -> verb.id }
                        ) { index, verb ->
                            val isBookmarked = bookmarkedVerbIds.contains(verb.id)
                            IrregularVerbTableRow(
                                index = index,
                                verb = verb,
                                isBookmarked = isBookmarked,
                                hideV2V3 = hideV2V3PracticeMode,
                                onToggleBookmark = {
                                    bookmarkedVerbIds = if (isBookmarked) {
                                        bookmarkedVerbIds - verb.id
                                    } else {
                                        bookmarkedVerbIds + verb.id
                                    }
                                },
                                onSpeakWord = { wordViewModel.speak(it) },
                                onSpeakAllThree = {
                                    wordViewModel.speak("${verb.v1}, ${verb.v2}, ${verb.v3}")
                                }
                            )
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Optional compact tip dialog only when user taps the info icon on a selected group
    if (showGroupTipDialog && selectedGroup != IrregularVerbGroup.ALL) {
        AlertDialog(
            onDismissRequest = { showGroupTipDialog = false },
            title = {
                Text(
                    text = "${selectedGroup.badgeIcon} ${selectedGroup.title}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = selectedGroup.description,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = selectedGroup.memoryTip,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupTipDialog = false }) {
                    Text("Đóng", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    subText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center
        )
        Text(
            text = subText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun TableVerticalHeaderDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
    )
}

@Composable
private fun IrregularVerbTableRow(
    index: Int,
    verb: IrregularVerb,
    isBookmarked: Boolean,
    hideV2V3: Boolean,
    onToggleBookmark: () -> Unit,
    onSpeakWord: (String) -> Unit,
    onSpeakAllThree: () -> Unit
) {
    var isRevealed by remember(hideV2V3) { mutableStateOf(!hideV2V3) }
    var isExpandedExample by remember { mutableStateOf(false) }

    val rowBgColor = if (index % 2 == 0) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBgColor)
            .testTag("verb_card_${verb.v1}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // V1 Cell (Tap to speak V1)
            VerbTableCell(
                word = verb.v1,
                pronunciation = verb.v1Pronunciation,
                accentColor = MaterialTheme.colorScheme.primary,
                isMasked = false,
                onClick = { onSpeakWord(verb.v1) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            VerbTableVerticalDivider()

            // V2 Cell (Tap to speak V2, or reveal if practice mode is active)
            VerbTableCell(
                word = verb.v2,
                pronunciation = verb.v2Pronunciation,
                accentColor = Color(0xFFD81B60),
                isMasked = hideV2V3 && !isRevealed,
                onClick = {
                    if (hideV2V3 && !isRevealed) {
                        isRevealed = true
                    } else {
                        onSpeakWord(verb.v2)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            VerbTableVerticalDivider()

            // V3 Cell (Tap to speak V3, or reveal if practice mode is active)
            VerbTableCell(
                word = verb.v3,
                pronunciation = verb.v3Pronunciation,
                accentColor = Color(0xFF00796B),
                isMasked = hideV2V3 && !isRevealed,
                onClick = {
                    if (hideV2V3 && !isRevealed) {
                        isRevealed = true
                    } else {
                        onSpeakWord(verb.v3)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            VerbTableVerticalDivider()

            // Meaning Cell (Tap to toggle example sentence if available)
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight()
                    .clickable(enabled = verb.exampleSentence != null) {
                        isExpandedExample = !isExpandedExample
                    }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = verb.meaning,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (verb.exampleSentence != null) {
                    Text(
                        text = if (isExpandedExample) "Ẩn ví dụ ▲" else "Ví dụ ▼",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            VerbTableVerticalDivider()

            // Compact Action Cell: Speak All 3 + Bookmark
            Row(
                modifier = Modifier
                    .width(46.dp)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSpeakAllThree,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Đọc 3 cột",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.size(22.dp)
                ) {
                    Text(
                        text = if (isBookmarked) "⭐" else "☆",
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Expandable Example Sentence Row inside Table
        AnimatedVisibility(visible = isExpandedExample && verb.exampleSentence != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = verb.exampleSentence.orEmpty(),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun VerbTableVerticalDivider() {
    Box(
        modifier = Modifier
            .width(0.6.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    )
}

@Composable
private fun VerbTableCell(
    word: String,
    pronunciation: String,
    accentColor: Color,
    isMasked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isMasked) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = accentColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "???",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        } else {
            Text(
                text = word,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp
            )
            if (pronunciation.isNotBlank()) {
                Text(
                    text = pronunciation,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
