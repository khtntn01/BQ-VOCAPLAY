@file:OptIn(ExperimentalLayoutApi::class)

package com.example

import android.os.Bundle
import android.widget.Toast
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.Manifest
import android.graphics.Bitmap
import com.example.ui.vocabulary.CameraAiVocabularyDialog
import com.example.ui.vocabulary.AddWordFromVietnameseDialog
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.Word
import com.example.data.GrammarQuestion
import com.example.data.GrammarSection
import com.example.data.GrammarTopic
import com.example.ui.grammar.IrregularVerbsContent
import com.example.lockscreen.LockScreenService
import com.example.lockscreen.LockScreenSettingsCard
import com.example.ui.sentences.DailyQuickDisplayCard
import com.example.ui.sentences.QuickDisplaySettingsCard
import com.example.ui.sentences.SentenceImportExportSection
import com.example.ui.sentences.SentencePatternsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.WordViewModel
import com.example.ui.viewmodel.BluetoothDuelViewModel
import com.example.ui.game.BluetoothDuelLayout
import com.example.ui.viewmodel.ImportResult
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            enableEdgeToEdge()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
        handleReminderIntent(intent)
        try {
            LockScreenService.syncServiceState(this)
        } catch (_: Throwable) {}
        setContent {
            val wordViewModel: WordViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            val selectedTheme by wordViewModel.selectedTheme.collectAsStateWithLifecycle()
            val themeMode by wordViewModel.themeMode.collectAsStateWithLifecycle()
            
            val isDark = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            
            MyApplicationTheme(
                darkTheme = isDark,
                selectedTheme = selectedTheme
            ) {
                MainContainer(wordViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleReminderIntent(intent)
    }

    private fun handleReminderIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("from_reminder_notification", false) == true) {
            val type = intent.getStringExtra("reminder_type") ?: "popup"
            val soundSource = intent.getStringExtra("reminder_sound_source")
            val customMsg = intent.getStringExtra("reminder_custom_message")
            if (com.example.utils.ReminderAlertManager.activeAlert.value == null) {
                com.example.utils.ReminderAlertManager.triggerReminderAlert(
                    context = this,
                    type = type,
                    soundSource = soundSource,
                    customMessage = customMsg
                )
            }
        }
    }
}

@Composable
fun MainContainer(wordViewModel: WordViewModel) {
    val gameViewModel: GameViewModel = viewModel()
    val bluetoothDuelViewModel: BluetoothDuelViewModel = viewModel()
    val userProfile by wordViewModel.userProfile.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    wordViewModel.onAppForegroundChanged(true)
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    wordViewModel.onAppForegroundChanged(false)
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            wordViewModel.flushStudyTimeNow()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var currentTab by remember { mutableStateOf("home") }
    var showFlashcardsSession by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        com.example.license.LicenseManager.loadState(context)
        com.example.license.LicenseManager.syncAccessOnline(context)
    }
    val licenseState by com.example.license.LicenseManager.stateFlow.collectAsStateWithLifecycle()
    val hasFullAccess = licenseState.hasFullAccess

    LaunchedEffect(hasFullAccess) {
        if (!hasFullAccess) {
            showFlashcardsSession = false
        }
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                currentTab = currentTab,
                hasFullAccess = hasFullAccess,
                onTabSelected = {
                    currentTab = it
                    bluetoothDuelViewModel.exitDuel()
                    gameViewModel.backToMenu()
                }
            )
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                    },
                    label = "TabTransition"
                ) { targetTab ->
                    val allowed = targetTab in com.example.license.LicenseManager.ALLOWED_EXPIRED_TABS || hasFullAccess
                    if (!allowed) {
                        com.example.license.TrialExpiredLockScreen(
                            licenseState = licenseState,
                            onOpenSettings = { currentTab = "settings" },
                            onOpenGrammar = { currentTab = "grammar" },
                            onOpenAi = { currentTab = "ai" }
                        )
                    } else {
                        when (targetTab) {
                            "home" -> HomeScreen(
                                wordViewModel = wordViewModel,
                                onStartSession = { showFlashcardsSession = true },
                                onPracticeGames = { currentTab = "games" },
                                onStartBluetoothDuel = {
                                    currentTab = "games"
                                    gameViewModel.startBluetoothDuelGame()
                                },
                                onNavigateToCommunication = { currentTab = "communication" },
                                onNavigateToSentences = { currentTab = "sentences" },
                                onNavigateToSettings = { currentTab = "settings" }
                            )
                            "words" -> WordsScreen(wordViewModel = wordViewModel)
                            "sentences" -> SentencePatternsScreen(
                                wordViewModel = wordViewModel,
                                onOpenSettings = { currentTab = "settings" }
                            )
                            "grammar" -> GrammarScreen(wordViewModel = wordViewModel)
                            "games" -> GamesScreen(
                                gameViewModel = gameViewModel,
                                bluetoothDuelViewModel = bluetoothDuelViewModel
                            )
                            "ai" -> ChatAiScreen(
                                wordViewModel = wordViewModel,
                                onNavigateToSettings = { currentTab = "settings" }
                            )
                            "communication" -> CommunicationScreen(
                                wordViewModel = wordViewModel,
                                onNavigateToSettings = { currentTab = "settings" }
                            )
                            "settings" -> SettingsScreen(wordViewModel = wordViewModel)
                        }
                    }
                }

                // Spaced Repetition Practice Session Overlays
                if (showFlashcardsSession && hasFullAccess) {
                    FlashcardsSessionDialog(
                        wordViewModel = wordViewModel,
                        onDismiss = { showFlashcardsSession = false }
                    )
                }

                // Study Reminder Popup Overlay
                com.example.ui.reminder.ReminderPopupOverlay(
                    onStartReviewNow = {
                        if (hasFullAccess) {
                            currentTab = "home"
                            showFlashcardsSession = true
                        } else {
                            currentTab = "settings"
                        }
                    },
                    onSpeakText = { text, rate ->
                        wordViewModel.speakWithRate(text, rate, forceEnglish = true)
                    }
                )
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    currentTab: String,
    hasFullAccess: Boolean = true,
    onTabSelected: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        val scrollState = androidx.compose.foundation.rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(vertical = 8.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val items = listOf(
                Triple("home", "Trang chủ", "🏠"),
                Triple("words", "Từ vựng", "📚"),
                Triple("sentences", "Mẫu câu", "💬"),
                Triple("grammar", "Ngữ pháp", "📝"),
                Triple("games", "Trò chơi", "🎮"),
                Triple("communication", "Giao tiếp", "🗣️"),
                Triple("ai", "Chat AI", "🤖"),
                Triple("settings", "Cài đặt", "⚙")
            )

            items.forEach { (route, label, emoji) ->
                val isSelected = currentTab == route
                val isLocked = !hasFullAccess && route !in com.example.license.LicenseManager.ALLOWED_EXPIRED_TABS
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                            else Color.Transparent
                        )
                        .clickable { onTabSelected(route) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(if (isLocked) "🔒" else emoji, fontSize = if (isSelected) 22.sp else 18.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isLocked) 0.6f else 1f)
                    )
                }
            }
        }
    }
}

// --- HOME SCREEN ---
@Composable
fun HomeScreen(
    wordViewModel: WordViewModel,
    onStartSession: () -> Unit,
    onPracticeGames: () -> Unit,
    onStartBluetoothDuel: () -> Unit,
    onNavigateToCommunication: () -> Unit,
    onNavigateToSentences: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val userProfile by wordViewModel.userProfile.collectAsStateWithLifecycle()
    val words by wordViewModel.allWords.collectAsStateWithLifecycle()
    val reviewQueue by wordViewModel.reviewQueue.collectAsStateWithLifecycle()
    val sentencePatterns by wordViewModel.allSentencePatterns.collectAsStateWithLifecycle()
    val quickDisplayEnabled by wordViewModel.quickDisplayEnabled.collectAsStateWithLifecycle()
    val showWordItem by wordViewModel.showWordItem.collectAsStateWithLifecycle()
    val showSentenceItem by wordViewModel.showSentenceItem.collectAsStateWithLifecycle()
    val featuredSeed by wordViewModel.featuredSeed.collectAsStateWithLifecycle()

    var showStreakDialog by remember { mutableStateOf(false) }
    var showXpDialog by remember { mutableStateOf(false) }
    var showShopDialog by remember { mutableStateOf(false) }
    var showProgressDialog by remember { mutableStateOf(false) }

    val boosterActionsLeft by wordViewModel.boosterActionsLeft.collectAsStateWithLifecycle()
    val streakFreezeCount by wordViewModel.streakFreezeCount.collectAsStateWithLifecycle()
    val aiPassCount by wordViewModel.aiPassCount.collectAsStateWithLifecycle()
    val unlockedThemes by wordViewModel.unlockedThemes.collectAsStateWithLifecycle()

    val todayStudySeconds by wordViewModel.todayStudySeconds.collectAsStateWithLifecycle()
    val weekStudySeconds by wordViewModel.weekStudySeconds.collectAsStateWithLifecycle()
    val monthStudySeconds by wordViewModel.monthStudySeconds.collectAsStateWithLifecycle()
    val allTimeStudySeconds by wordViewModel.allTimeStudySeconds.collectAsStateWithLifecycle()
    val currentSessionSeconds by wordViewModel.currentSessionSeconds.collectAsStateWithLifecycle()
    val totalTrackedDays by wordViewModel.totalTrackedDays.collectAsStateWithLifecycle()

    val learnedWords = words.count { it.learnedStatus == "MASTERED" }
    val starredLearningWords = words.count { it.isFavorite }
    val totalWords = words.size
    val completionPercent = if (totalWords > 0) (learnedWords.toFloat() / totalWords * 100).toInt() else 0
    val calculatedLevel = (learnedWords / 5) + 1

    LaunchedEffect(learnedWords) {
        wordViewModel.syncLevelWithMasteredWords(learnedWords)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "BQ VOCAPLAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Sẵn sàng chinh phục từ mới! 🚀",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                
                // Avatar Badge with level (measured first so it never wraps)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .wrapContentWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { showXpDialog = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("A", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Text(
                        text = "Cấp độ $calculatedLevel",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Gamification metrics grid
        item {
            // Streak Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showStreakDialog = true },
                colors = CardDefaults.cardColors(containerColor = Color(0xFFD1E4FF)),
                border = BorderStroke(1.dp, Color(0xFFBAC7DB)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("🔥", fontSize = 28.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${userProfile.streak} Ngày Học Liên Tục!",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = Color(0xFF001D36)
                        )
                        Text(
                            text = "STREAK HÀNG NGÀY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF001D36).copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // Daily Quick Display Card (1 Word, 1 Sentence Pattern, or Both — toggled in Settings)
        item {
            DailyQuickDisplayCard(
                words = words,
                sentences = sentencePatterns,
                quickDisplayEnabled = quickDisplayEnabled,
                showWord = showWordItem,
                showSentence = showSentenceItem,
                seed = featuredSeed,
                onShuffle = { wordViewModel.shuffleFeaturedItems() },
                onSpeak = { text, rate -> wordViewModel.speakWithRate(text, rate, forceEnglish = true) },
                onOpenSentences = onNavigateToSentences,
                onOpenSettings = onNavigateToSettings
            )
        }

        // Circular progress container (High Density specification)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        wordViewModel.flushStudyTimeNow()
                        showProgressDialog = true
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TIẾN ĐỘ HỌC TẬP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = "$completionPercent% Mục tiêu",
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(140.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { if (totalWords > 0) learnedWords.toFloat() / totalWords else 0f },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 12.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$learnedWords/$totalWords",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Từ đã nhớ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stats grid bottom row
                    HorizontalDivider(modifier = Modifier.fillMaxWidth(), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Đang học (⭐)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$starredLearningWords", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        VerticalDivider(modifier = Modifier.height(30.dp), thickness = 1.dp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Đã thuộc (✅)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$learnedWords", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        }
                        VerticalDivider(modifier = Modifier.height(30.dp), thickness = 1.dp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Tổng từ (📚)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$totalWords", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(modifier = Modifier.fillMaxWidth(), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Real-time study duration summary directly on Home Tiến Độ Học Tập card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⏱️ Thời gian học thực tế",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = "Chi tiết ➔",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Trong ngày",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = wordViewModel.formatStudyDuration(todayStudySeconds),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "7 ngày",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = wordViewModel.formatStudyDuration(weekStudySeconds),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "30 ngày",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = wordViewModel.formatStudyDuration(monthStudySeconds),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Phiên hiện tại: ${wordViewModel.formatStudyDuration(currentSessionSeconds)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = "Tổng tích lũy: ${wordViewModel.formatStudyDuration(allTimeStudySeconds)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Primary Call to Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onStartSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_session_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("Bắt đầu ôn tập (Spaced Repetition)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = if (reviewQueue.isNotEmpty()) "Có ${reviewQueue.size} từ cần ôn tập hôm nay" else "Không có từ nào cần ôn tập, hãy học từ mới!",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        Text("➔", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }

                OutlinedButton(
                    onClick = onPracticeGames,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Luyện tập qua Trò chơi ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("🎮", fontSize = 16.sp)
                    }
                }

                Button(
                    onClick = onStartBluetoothDuel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Đấu trường 1vs1 (Kịch tính) ", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onTertiary)
                        Text("⚔️🔥", fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Card(
                    onClick = onNavigateToCommunication,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("🗣️", fontSize = 32.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phòng Giao Tiếp AI Trực Tiếp",
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Trò chuyện trực tiếp cùng giáo viên bản xứ Emma hoặc Alex. Nhắc nhở và sửa lỗi ngữ pháp tức thì!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                lineHeight = 16.sp
                            )
                        }
                        Text("➔", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }

        // Daily Challenge Box
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("💡", fontSize = 32.sp)
                    Column {
                        Text("Nhiệm vụ hàng ngày", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Ôn tập 5 từ vựng hoặc chơi bất kỳ game nào để duy trì chuỗi ngày học liên tiếp của bạn!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    if (showStreakDialog) {
        StreakDetailsDialog(
            streakCount = userProfile.streak,
            streakFreezes = streakFreezeCount,
            onBuyFreeze = {
                val success = wordViewModel.buyStreakFreeze()
                if (success) {
                    Toast.makeText(context, "Đã mua Thẻ Đóng Băng Streak thành công! ❄️", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không đủ Xu Vàng! Hãy tích cực học để tích lũy thêm. 🪙", Toast.LENGTH_SHORT).show()
                }
            },
            canBuyFreeze = userProfile.coins >= 100,
            onDismiss = { showStreakDialog = false }
        )
    }

    if (showXpDialog) {
        XpDetailsDialog(
            profile = userProfile,
            boosterActionsLeft = boosterActionsLeft,
            masteredWordsCount = learnedWords,
            onBuyBooster = {
                val success = wordViewModel.buyDoubleXpBooster()
                if (success) {
                    Toast.makeText(context, "Đã kích hoạt Nhân đôi XP cho 5 lần học tiếp theo! ⚡", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không đủ Xu Vàng! 🪙", Toast.LENGTH_SHORT).show()
                }
            },
            canBuyBooster = userProfile.coins >= 50,
            onDismiss = { showXpDialog = false }
        )
    }

    if (showShopDialog) {
        CoinsShopDialog(
            profile = userProfile,
            boosterActionsLeft = boosterActionsLeft,
            streakFreezes = streakFreezeCount,
            aiPasses = aiPassCount,
            unlockedThemes = unlockedThemes,
            onBuyBooster = {
                val success = wordViewModel.buyDoubleXpBooster()
                if (success) {
                    Toast.makeText(context, "Đã mua Nhân đôi XP thành công! ⚡", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không đủ Xu Vàng! 🪙", Toast.LENGTH_SHORT).show()
                }
            },
            onBuyFreeze = {
                val success = wordViewModel.buyStreakFreeze()
                if (success) {
                    Toast.makeText(context, "Đã mua Thẻ Đóng Băng Streak thành công! ❄️", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không đủ Xu Vàng! 🪙", Toast.LENGTH_SHORT).show()
                }
            },
            onBuyAiPass = {
                val success = wordViewModel.buyAiPass()
                if (success) {
                    Toast.makeText(context, "Đã mua 3 Vé AI Gemini thành công! 🧠", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không đủ Xu Vàng! 🪙", Toast.LENGTH_SHORT).show()
                }
            },
            onBuyTheme = { themeId, cost ->
                val success = wordViewModel.buyTheme(themeId, cost)
                if (success) {
                    Toast.makeText(context, "Đã mở khóa Tông màu Cao cấp thành công! Hãy vào Cài đặt để kích hoạt. 🎨", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Không đủ Xu Vàng! 🪙", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showShopDialog = false }
        )
    }

    if (showProgressDialog) {
        StudyProgressReportDialog(
            words = words,
            wordViewModel = wordViewModel,
            onDismiss = { showProgressDialog = false }
        )
    }
}

// --- WORDS SCREEN ---
@Composable
fun WordsScreen(wordViewModel: WordViewModel) {
    val words by wordViewModel.filteredWords.collectAsStateWithLifecycle()
    val allWordsList by wordViewModel.allWords.collectAsStateWithLifecycle()
    val topics by wordViewModel.topics.collectAsStateWithLifecycle()
    val searchQuery by wordViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedTopic by wordViewModel.selectedTopic.collectAsStateWithLifecycle()
    val selectedLevel by wordViewModel.selectedLevel.collectAsStateWithLifecycle()
    val selectedPartOfSpeech by wordViewModel.selectedPartOfSpeech.collectAsStateWithLifecycle()
    val aiState by wordViewModel.aiState.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var showAiDeckDialog by remember { mutableStateOf(false) }
    var showAddFromVietnameseDialog by remember { mutableStateOf(false) }
    var showCameraSourceChooser by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var wordToEdit by remember { mutableStateOf<Word?>(null) }
    var selectedDetailWord by remember { mutableStateOf<Word?>(null) }
    var wordToDelete by remember { mutableStateOf<Word?>(null) }

    val context = LocalContext.current

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val bitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                    android.graphics.ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                capturedBitmap = bitmap
            } catch (e: Exception) {
                Toast.makeText(context, "Không thể tải ảnh: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Cần cấp quyền Camera để chụp ảnh!", Toast.LENGTH_SHORT).show()
        }
    }

    // Alert or loading feedback
    LaunchedEffect(aiState) {
        if (aiState is WordViewModel.AiState.Success) {
            Toast.makeText(context, (aiState as WordViewModel.AiState.Success).message, Toast.LENGTH_LONG).show()
            wordViewModel.resetAiState()
        } else if (aiState is WordViewModel.AiState.Error) {
            Toast.makeText(context, (aiState as WordViewModel.AiState.Error).error, Toast.LENGTH_LONG).show()
            wordViewModel.resetAiState()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Thư viện từ vựng", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { showCameraSourceChooser = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text("📸", fontSize = 18.sp)
                }
                IconButton(
                    onClick = { showAddFromVietnameseDialog = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text("🇻🇳", fontSize = 18.sp)
                }
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Text("➕", fontSize = 18.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Action Bar
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Button(
                    onClick = { showCameraSourceChooser = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("📸 Camera AI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            item {
                FilledTonalButton(
                    onClick = { showAddFromVietnameseDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("🇻🇳 Nhập Tiếng Việt", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            item {
                OutlinedButton(
                    onClick = { showAiDeckDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("🤖 Bộ từ chủ đề", fontSize = 13.sp)
                }
            }
            item {
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("➕ Thêm thủ công", fontSize = 13.sp)
                }
            }
            item {
                var showWordsExportMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { showWordsExportMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("📤 Xuất file từ vựng", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = showWordsExportMenu,
                        onDismissRequest = { showWordsExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("📘 Xuất file Word (.docx)", fontWeight = FontWeight.Bold) },
                            onClick = {
                                showWordsExportMenu = false
                                wordViewModel.exportAndShareVocabulary(context, com.example.utils.VocabFileHelper.FORMAT_WORD)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("📊 Xuất file Excel (.xlsx)", fontWeight = FontWeight.Bold) },
                            onClick = {
                                showWordsExportMenu = false
                                wordViewModel.exportAndShareVocabulary(context, com.example.utils.VocabFileHelper.FORMAT_EXCEL)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("📄 Xuất file TXT (.txt)", fontWeight = FontWeight.Bold) },
                            onClick = {
                                showWordsExportMenu = false
                                wordViewModel.exportAndShareVocabulary(context, com.example.utils.VocabFileHelper.FORMAT_TXT)
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { wordViewModel.setSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Tìm kiếm từ vựng, từ loại (n, v, adj...), nghĩa hoặc chủ đề...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { wordViewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Quick Part of Speech (Từ loại) Filter Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val posFilters = listOf("All" to "Tất cả loại từ") +
                com.example.data.PartOfSpeechHelper.standardTypes.map { it to it }
            items(posFilters) { (posKey, posLabel) ->
                val isSelected = selectedPartOfSpeech == posKey
                FilterChip(
                    selected = isSelected,
                    onClick = { wordViewModel.setSelectedPartOfSpeech(posKey) },
                    label = {
                        Text(
                            text = posLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Quick Topic Filters FlowRow / LazyRow
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(topics) { topic ->
                val isSelected = selectedTopic == topic
                FilterChip(
                    selected = isSelected,
                    onClick = { wordViewModel.setSelectedTopic(topic) },
                    label = { Text(topic) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Word count summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hiển thị ${words.size}/${allWordsList.size} từ vựng",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (aiState is WordViewModel.AiState.Generating) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                    Text("AI đang tạo...", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Words List
        if (words.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📭", fontSize = 48.sp)
                    Text(
                        "Không tìm thấy từ vựng nào khớp với bộ lọc.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(words) { item ->
                    WordItemCard(
                        word = item,
                        onClick = { selectedDetailWord = item },
                        onFavoriteToggle = { wordViewModel.toggleFavorite(item) },
                        onMasteredToggle = { wordViewModel.toggleMastered(item) },
                        onSpeak = { wordViewModel.speak(item.word) },
                        onDelete = { wordToDelete = item },
                        onEdit = { wordToEdit = item }
                    )
                }
            }
        }
    }

    // --- DIALOGS FOR ADDS / EDITS / AI CREATIONS ---

    if (showAddDialog) {
        WordAddEditDialog(
            wordToEdit = null,
            onDismiss = { showAddDialog = false },
            onSave = { word ->
                wordViewModel.addWord(word)
                showAddDialog = false
            }
        )
    }

    if (wordToEdit != null) {
        WordAddEditDialog(
            wordToEdit = wordToEdit,
            onDismiss = { wordToEdit = null },
            onSave = { word ->
                wordViewModel.updateWord(word)
                wordToEdit = null
            }
        )
    }

    if (selectedDetailWord != null) {
        WordDetailDialog(
            word = selectedDetailWord!!,
            wordViewModel = wordViewModel,
            onDismiss = { selectedDetailWord = null },
            onGenerateAiExample = {
                wordViewModel.generateAiExample(selectedDetailWord!!)
                selectedDetailWord = null // dismiss detail first to show loader
            }
        )
    }

    if (showAiDeckDialog) {
        AiDeckGenerationDialog(
            onDismiss = { showAiDeckDialog = false },
            onGenerate = { topic, level, count ->
                wordViewModel.generateThemeDeck(topic, level, count)
                showAiDeckDialog = false
            }
        )
    }

    if (wordToDelete != null) {
        AlertDialog(
            onDismissRequest = { wordToDelete = null },
            title = { Text("Xác nhận xóa từ vựng 🗑️") },
            text = { Text("Bạn có chắc chắn muốn xóa từ \"${wordToDelete?.word}\" (${wordToDelete?.meaning}) khỏi kho từ vựng của mình không? Hành động này không thể hoàn tác.") },
            confirmButton = {
                Button(
                    onClick = {
                        wordToDelete?.let {
                            wordViewModel.deleteWord(it)
                        }
                        wordToDelete = null
                        Toast.makeText(context, "Đã xóa từ vựng thành công!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xóa", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { wordToDelete = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    if (showCameraSourceChooser) {
        AlertDialog(
            onDismissRequest = { showCameraSourceChooser = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📸", fontSize = 24.sp)
                    Text("Thêm từ vựng qua Camera AI", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "AI sẽ quan sát hình ảnh và tự động nhận diện các sự vật, hành động rồi đề xuất từ vựng tiếng Anh tương ứng kèm phiên âm, nghĩa và ví dụ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showCameraSourceChooser = false
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPermission) {
                                    cameraLauncher.launch(null)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("📷", fontSize = 28.sp)
                            Column {
                                Text("Chụp ảnh bằng Camera", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("Bật camera để chụp trực tiếp đồ vật hoặc khung cảnh", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showCameraSourceChooser = false
                                galleryLauncher.launch("image/*")
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("🖼️", fontSize = 28.sp)
                            Column {
                                Text("Chọn ảnh từ Thư viện", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("Chọn ảnh có sẵn trong thiết bị để AI phân tích", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCameraSourceChooser = false }) {
                    Text("Đóng")
                }
            }
        )
    }

    if (capturedBitmap != null) {
        CameraAiVocabularyDialog(
            bitmap = capturedBitmap!!,
            wordViewModel = wordViewModel,
            onDismiss = { capturedBitmap = null },
            onRetake = {
                capturedBitmap = null
                showCameraSourceChooser = true
            },
            onWordsAdded = { addedWords ->
                capturedBitmap = null
                Toast.makeText(context, "Đã thêm thành công ${addedWords.size} từ vựng từ Camera AI! 🎉", Toast.LENGTH_LONG).show()
            }
        )
    }

    if (showAddFromVietnameseDialog) {
        AddWordFromVietnameseDialog(
            wordViewModel = wordViewModel,
            onDismiss = { showAddFromVietnameseDialog = false },
            onWordSaved = { savedWord ->
                showAddFromVietnameseDialog = false
                Toast.makeText(context, "Đã thêm từ \"${savedWord.word}\" thành công! 🎉", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun PartOfSpeechBadge(
    posText: String,
    modifier: Modifier = Modifier
) {
    val lower = posText.lowercase()
    val (bgColor, textColor, borderColor) = when {
        lower.contains("(n)") || lower.contains("danh từ") ->
            Triple(Color(0xFFE3F2FD), Color(0xFF0D47A1), Color(0xFF64B5F6))
        lower.contains("(v)") || lower.contains("động từ") ->
            Triple(Color(0xFFE8F5E9), Color(0xFF1B5E20), Color(0xFF81C784))
        lower.contains("(adj)") || lower.contains("tính từ") ->
            Triple(Color(0xFFFFF3E0), Color(0xFFE65100), Color(0xFFFFB74D))
        lower.contains("(adv)") || lower.contains("trạng từ") ->
            Triple(Color(0xFFF3E5F5), Color(0xFF4A148C), Color(0xFFBA68C8))
        else ->
            Triple(Color(0xFFE0F2F1), Color(0xFF004D40), Color(0xFF4DB6AC))
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f))
    ) {
        Text(
            text = posText,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun WordItemCard(
    word: Word,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onMasteredToggle: () -> Unit,
    onSpeak: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }
    val isMastered = word.learnedStatus == "MASTERED"
    val posLabel = word.displayPartOfSpeech

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            val wordFontSize = when {
                word.word.length > 28 -> 11.sp
                word.word.length > 22 -> 12.sp
                word.word.length > 18 -> 13.5.sp
                word.word.length > 14 -> 15.sp
                else -> 17.sp
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = word.word,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = wordFontSize,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier.weight(1f, fill = false)
                )
                PartOfSpeechBadge(posText = posLabel)
            }
            if (word.pronunciation.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = word.pronunciation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = word.meaning,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = word.topic,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (isMastered || word.isFavorite) {
                        Badge(
                            containerColor = if (isMastered) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = if (isMastered) "✅ Đã thuộc" else "⭐ Đang học",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isMastered) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Text("🔊", fontSize = 17.sp)
                    }

                    IconButton(
                        onClick = onFavoriteToggle,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Text(if (word.isFavorite) "⭐" else "☆", fontSize = 19.sp)
                    }

                    IconButton(
                        onClick = onMasteredToggle,
                        modifier = Modifier.size(34.dp)
                    ) {
                        if (isMastered) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Đã thuộc",
                                tint = Color(0xFF2E7D32)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Chưa thuộc",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { expandedMenu = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(expanded = expandedMenu, onDismissRequest = { expandedMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Sửa từ vựng") },
                                onClick = {
                                    expandedMenu = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Xóa từ vựng", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    expandedMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Dialog to Add/Edit word
@Composable
fun WordAddEditDialog(
    wordToEdit: Word?,
    onDismiss: () -> Unit,
    onSave: (Word) -> Unit
) {
    var wordStr by remember { mutableStateOf(wordToEdit?.word ?: "") }
    var partOfSpeechStr by remember { mutableStateOf(wordToEdit?.displayPartOfSpeech ?: "(n) Danh từ") }
    var pronunciationStr by remember { mutableStateOf(wordToEdit?.pronunciation ?: "") }
    var meaningStr by remember { mutableStateOf(wordToEdit?.meaning ?: "") }
    var exampleStr by remember { mutableStateOf(wordToEdit?.example ?: "") }
    var translationStr by remember { mutableStateOf(wordToEdit?.translation ?: "") }
    var topicStr by remember { mutableStateOf(wordToEdit?.topic ?: "General") }
    var levelStr by remember { mutableStateOf(wordToEdit?.level ?: "Beginner") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (wordToEdit == null) "Thêm từ vựng mới" else "Chỉnh sửa từ vựng",
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = wordStr,
                    onValueChange = { wordStr = it },
                    label = { Text("Từ tiếng Anh *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Part of Speech (Từ loại) input + quick selector chips
                OutlinedTextField(
                    value = partOfSpeechStr,
                    onValueChange = { partOfSpeechStr = it },
                    label = { Text("Từ loại (ví dụ: (n) Danh từ, (v) Động từ...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Chọn nhanh từ loại:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(com.example.data.PartOfSpeechHelper.standardTypes) { posOption ->
                            val isSelected = partOfSpeechStr.equals(posOption, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { partOfSpeechStr = posOption },
                                label = { Text(posOption, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = pronunciationStr,
                    onValueChange = { pronunciationStr = it },
                    label = { Text("Phát âm (IPA)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = meaningStr,
                    onValueChange = { meaningStr = it },
                    label = { Text("Nghĩa tiếng Việt *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = exampleStr,
                    onValueChange = { exampleStr = it },
                    label = { Text("Ví dụ minh họa (English)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = translationStr,
                    onValueChange = { translationStr = it },
                    label = { Text("Dịch câu ví dụ") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = topicStr,
                    onValueChange = { topicStr = it },
                    label = { Text("Chủ đề (Topic)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Level select
                Column {
                    Text("Cấp độ", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                            val isSelected = levelStr == lvl
                            FilterChip(
                                selected = isSelected,
                                onClick = { levelStr = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Hủy")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (wordStr.isNotBlank() && meaningStr.isNotBlank()) {
                                val resolvedPos = com.example.data.PartOfSpeechHelper.formatDisplay(
                                    partOfSpeechStr.trim(),
                                    wordStr.trim(),
                                    meaningStr.trim(),
                                    exampleStr.trim()
                                )
                                val savedWord = wordToEdit?.copy(
                                    word = wordStr.trim(),
                                    pronunciation = pronunciationStr.trim(),
                                    meaning = meaningStr.trim(),
                                    example = exampleStr.trim(),
                                    translation = translationStr.trim(),
                                    topic = topicStr.trim(),
                                    level = levelStr,
                                    partOfSpeech = resolvedPos
                                ) ?: Word(
                                    word = wordStr.trim(),
                                    pronunciation = pronunciationStr.trim(),
                                    meaning = meaningStr.trim(),
                                    example = exampleStr.trim(),
                                    translation = translationStr.trim(),
                                    topic = topicStr.trim(),
                                    level = levelStr,
                                    partOfSpeech = resolvedPos
                                )
                                onSave(savedWord)
                            }
                        },
                        enabled = wordStr.isNotBlank() && meaningStr.isNotBlank()
                    ) {
                        Text("Lưu")
                    }
                }
            }
        }
    }
}

// Levenshtein distance helper for speech similarity
fun levenshtein(s: String, t: String): Int {
    if (s == t) return 0
    if (s.isEmpty()) return t.length
    if (t.isEmpty()) return s.length

    val dp = IntArray(t.length + 1) { it }
    for (i in 1..s.length) {
        var prev = i - 1
        dp[0] = i
        for (j in 1..t.length) {
            val temp = dp[j]
            if (s[i - 1] == t[j - 1]) {
                dp[j] = prev
            } else {
                dp[j] = minOf(dp[j - 1] + 1, dp[j] + 1, prev + 1)
            }
            prev = temp
        }
    }
    return dp[t.length]
}

@Composable
fun PronunciationChecker(
    targetWord: String,
    wordViewModel: WordViewModel? = null,
    onCorrectPronunciation: () -> Unit = {}
) {
    val context = LocalContext.current
    var isListening by remember { mutableStateOf(false) }
    var recognizedText by remember { mutableStateOf("") }
    var scoreResult by remember { mutableStateOf<Int?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            errorMessage = "Hãy cấp quyền Ghi âm để kiểm tra phát âm!"
        }
    }

    val speechRecognizer = remember {
        try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (e: Exception) {
            null
        }
    }

    val recognizerIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
    }

    fun calculateMatchScore(spoken: String, target: String): Int {
        val s = spoken.lowercase().trim().replace(Regex("[^a-zA-Z0-9\\s]"), "")
        val t = target.lowercase().trim().replace(Regex("[^a-zA-Z0-9\\s]"), "")
        
        if (s == t) return 100
        if (s.contains(t) || t.contains(s)) {
            val ratio = if (t.length > s.length) s.length.toFloat() / t.length else t.length.toFloat() / s.length
            return (ratio * 100).toInt().coerceIn(50, 95)
        }
        
        val maxLen = maxOf(s.length, t.length)
        if (maxLen == 0) return 0
        val dist = levenshtein(s, t)
        val similarity = (1.0 - dist.toDouble() / maxLen.toDouble()) * 100
        return similarity.toInt().coerceIn(0, 100)
    }

    val listener = remember {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                recognizedText = "Đang lắng nghe..."
                scoreResult = null
                errorMessage = null
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }
            override fun onError(error: Int) {
                isListening = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Lỗi âm thanh."
                    SpeechRecognizer.ERROR_CLIENT -> "Lỗi thiết bị hoặc không hỗ trợ."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Thiếu quyền ghi âm."
                    SpeechRecognizer.ERROR_NETWORK -> "Lỗi kết nối mạng."
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Hết thời gian kết nối."
                    SpeechRecognizer.ERROR_NO_MATCH -> "Không nhận dạng được từ, hãy thử phát âm rõ hơn!"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Hệ thống đang bận."
                    SpeechRecognizer.ERROR_SERVER -> "Lỗi máy chủ phát âm."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Không nghe thấy âm thanh."
                    else -> "Lỗi phát âm ($error)"
                }
                errorMessage = msg
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val spoken = matches[0]
                    recognizedText = spoken
                    val score = calculateMatchScore(spoken, targetWord)
                    scoreResult = score
                    if (score >= 80) {
                        onCorrectPronunciation()
                    }
                } else {
                    errorMessage = "Không tìm thấy từ khớp."
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    recognizedText = matches[0]
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
        }
    }

    val toggleListening = {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
        } else if (speechRecognizer != null) {
            try {
                if (isListening) {
                    speechRecognizer.stopListening()
                    isListening = false
                } else {
                    speechRecognizer.cancel()
                    speechRecognizer.setRecognitionListener(listener)
                    speechRecognizer.startListening(recognizerIntent)
                }
            } catch (e: Exception) {
                isListening = false
                errorMessage = "Không thể khởi động ghi âm."
            }
        } else {
            errorMessage = "Tính năng Speech-to-Text không khả dụng."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Kiểm tra phát âm",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Microphone Button
            IconButton(
                onClick = { toggleListening() },
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    )
            ) {
                Text(
                    text = if (isListening) "🛑" else "🎤",
                    fontSize = 24.sp
                )
            }

            // Status message
            Column {
                Text(
                    text = if (isListening) "Đang nghe... Hãy nói ngay!" else "Nhấn Micro để kiểm tra",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recognizedText.isNotBlank()) {
                    Text(
                        text = "Bạn nói: \"$recognizedText\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Score display
        scoreResult?.let { score ->
            val color = when {
                score >= 80 -> Color(0xFF4CAF50) // Green
                score >= 50 -> Color(0xFFFFA000) // Orange
                else -> Color(0xFFE53935) // Red
            }

            val feedback = when {
                score >= 95 -> "Tuyệt hảo! Phát âm chuẩn xác 100%"
                score >= 80 -> "Tuyệt vời! Bạn phát âm rất tốt."
                score >= 50 -> "Khá tốt! Hãy cố gắng phát âm rõ hơn nữa."
                else -> "Chưa chính xác, hãy bấm Micro và thử lại nhé!"
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
                border = BorderStroke(1.dp, color),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$score điểm 🏆",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = color
                    )
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = color
                    )
                }
            }
        }

        // Error display
        errorMessage?.let { err ->
            Text(
                text = "⚠️ $err",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// Word detail popup dialog
@Composable
fun WordDetailDialog(
    word: Word,
    wordViewModel: WordViewModel,
    onDismiss: () -> Unit,
    onGenerateAiExample: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        word.topic,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        PartOfSpeechBadge(posText = word.displayPartOfSpeech)
                        Badge(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text(
                                text = word.level,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(word.word, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                        Text(word.pronunciation, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { wordViewModel.speak(word.word) },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .size(48.dp)
                    ) {
                        Text("🔊", fontSize = 22.sp)
                    }
                }

                HorizontalDivider()

                Text("Từ loại & Ý nghĩa:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Text("${word.displayPartOfSpeech}: ${word.meaning}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)

                Spacer(modifier = Modifier.height(4.dp))

                Text("Câu ví dụ:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                if (word.example.isNotBlank()) {
                    Text(word.example, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(word.translation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                } else {
                    Text("Chưa có ví dụ.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                }

                Spacer(modifier = Modifier.height(6.dp))

                PronunciationChecker(
                    targetWord = word.word,
                    wordViewModel = wordViewModel,
                    onCorrectPronunciation = {
                        wordViewModel.awardXpAndCoins(10, 1)
                        Toast.makeText(context, "🎉 Phát âm xuất sắc! Nhận ngay +10 XP & +1 Coin!", Toast.LENGTH_SHORT).show()
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                // AI Generate Example Button
                Button(
                    onClick = onGenerateAiExample,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🤖 AI Tạo câu ví dụ mới")
                    }
                }

                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Đóng")
                }
            }
        }
    }
}

// AI Theme Deck generator dialog
@Composable
fun AiDeckGenerationDialog(
    onDismiss: () -> Unit,
    onGenerate: (topic: String, level: String, count: Int) -> Unit
) {
    var topic by remember { mutableStateOf("Travel") }
    var level by remember { mutableStateOf("Beginner") }
    var count by remember { mutableStateOf(5) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("🤖 AI Sinh Bộ Từ Vựng", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(
                    "Hãy nhập chủ đề bạn mong muốn, chọn mức độ và số lượng từ vựng cần tạo. AI Gemini sẽ thiết kế bộ từ vựng cực chất có kèm phát âm, ví dụ & dịch nghĩa hoàn hảo!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Nhập chủ đề (ví dụ: Travel, IELTS, TOEIC...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text("Mức độ học", style = MaterialTheme.typography.labelSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                            val isSelected = level == lvl
                            FilterChip(
                                selected = isSelected,
                                onClick = { level = lvl },
                                label = { Text(lvl) }
                            )
                        }
                    }
                }

                Column {
                    Text("Số lượng từ vựng cần sinh", style = MaterialTheme.typography.labelSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(3, 5, 10, 15, 20).forEach { num ->
                            val isSelected = count == num
                            FilterChip(
                                selected = isSelected,
                                onClick = { count = num },
                                label = { Text("$num từ") }
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onGenerate(topic.trim(), level, count) },
                        enabled = topic.isNotBlank()
                    ) {
                        Text("Tạo Ngay 🤖")
                    }
                }
            }
        }
    }
}

@Composable
fun FlashcardsSessionDialog(
    wordViewModel: WordViewModel,
    onDismiss: () -> Unit
) {
    // Overload variant to properly manage nextCard state
    val reviewQueue by wordViewModel.reviewQueue.collectAsStateWithLifecycle()
    val allWords by wordViewModel.allWords.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val studyList = remember(reviewQueue, allWords) {
        if (reviewQueue.isNotEmpty()) reviewQueue else allWords.shuffled().take(5)
    }

    var currentIndex by remember { mutableStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (reviewQueue.isNotEmpty()) "Lặp lại ngắt quãng" else "Ôn tập ngẫu nhiên",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(text = "${currentIndex + 1}/${studyList.size}")
                }

                if (studyList.isEmpty()) {
                    Box(modifier = Modifier.height(180.dp), contentAlignment = Alignment.Center) {
                        Text("Kho từ vựng trống. Vui lòng thêm từ vựng trước nhé!")
                    }
                    Button(onClick = onDismiss) { Text("Đóng") }
                } else {
                    val currentWord = studyList[currentIndex]

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clickable { isFlipped = !isFlipped },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isFlipped) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            if (!isFlipped) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(currentWord.word, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    PartOfSpeechBadge(posText = currentWord.displayPartOfSpeech)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Chạm để lật mặt sau 🔄", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    PartOfSpeechBadge(posText = currentWord.displayPartOfSpeech)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(currentWord.pronunciation, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(currentWord.meaning, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    if (currentWord.example.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(currentWord.example, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(currentWord.translation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isFlipped) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            // Grade buttons mapped with SM-2: 1 = Again, 2 = Hard, 3 = Good, 4 = Easy
                            val buttons = listOf(
                                Triple(1, "Quên", Color(0xFFE53935)),
                                Triple(2, "Khó", Color(0xFFFFA000)),
                                Triple(3, "Nhớ tốt", Color(0xFF4CAF50)),
                                Triple(4, "Dễ", MaterialTheme.colorScheme.primary)
                            )
                            buttons.forEach { (grade, label, color) ->
                                Button(
                                    onClick = {
                                        wordViewModel.gradeWord(currentWord.id, grade)
                                        isFlipped = false
                                        if (currentIndex + 1 < studyList.size) {
                                            currentIndex++
                                        } else {
                                            Toast.makeText(context, "Chúc mừng! Bạn đã hoàn thành buổi học hôm nay!", Toast.LENGTH_LONG).show()
                                            onDismiss()
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = color),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(2.dp)
                                ) {
                                    Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Text("Chạm vào thẻ để xem nghĩa & ví dụ.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

// --- GAMES SCREEN (10+ fully interactive games inside a single elegant dashboard!) ---
@Composable
fun GamesScreen(
    gameViewModel: GameViewModel,
    bluetoothDuelViewModel: BluetoothDuelViewModel = viewModel()
) {
    val gameState by gameViewModel.currentGameState.collectAsStateWithLifecycle()
    val score by gameViewModel.score.collectAsStateWithLifecycle()
    val earnedXp by gameViewModel.earnedXp.collectAsStateWithLifecycle()
    val earnedCoins by gameViewModel.earnedCoins.collectAsStateWithLifecycle()
    val timeLeft by gameViewModel.timeLeft.collectAsStateWithLifecycle()

    if (gameState is GameViewModel.GameState.BluetoothDuelGame) {
        BluetoothDuelLayout(
            viewModel = bluetoothDuelViewModel,
            onBackToMenu = {
                bluetoothDuelViewModel.exitDuel()
                gameViewModel.backToMenu()
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (gameState == GameViewModel.GameState.Menu) {
            Text("Trò chơi trí tuệ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Text(
                "Luyện tập từ vựng mỗi ngày giúp bạn ghi nhớ nhanh hơn x10 lần!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Scrollable Grid of Games
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // FEATURED BANNER: 1v1 Bluetooth Duel Arena
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { gameViewModel.startBluetoothDuelGame() },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("⚔️", fontSize = 26.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Đấu trường 1vs1",
                                        fontWeight = FontWeight.Black,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = Color(0xFFFF1744),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            "HOT 🔥",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "Đấu đối kháng 2 máy qua Wi-Fi / Internet / Hotspot / Bluetooth! Chọn 5 trò chơi kịch tính & Đấu AI 4 cấp độ...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Text("▶", fontSize = 18.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                }

                // Game list items
                item {
                    GameSelectionCard(
                        title = "1. Ghép Cặp Từ Vựng",
                        desc = "Nối từ tiếng Anh với nghĩa tiếng Việt tương ứng.",
                        emoji = "🔗",
                        onClick = { gameViewModel.startPairingGame() }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "2. Trắc Nghiệm 4 Lựa Chọn",
                        desc = "Chọn đáp án đúng nhất dựa trên nghĩa từ vựng.",
                        emoji = "🎯",
                        onClick = { gameViewModel.startMultipleChoiceGame(isListening = false) }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "3. Luyện Nghe Chọn Từ",
                        desc = "Nghe âm thanh phát âm mẫu (AI TTS) và tìm nghĩa phù hợp.",
                        emoji = "🎧",
                        onClick = { gameViewModel.startMultipleChoiceGame(isListening = true) }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "4. Điền Chữ Còn Thiếu",
                        desc = "Thử thách viết từ còn trống (ví dụ: a_p_e cho apple).",
                        emoji = "✏️",
                        onClick = { gameViewModel.startFillOrScrambleGame(isScramble = false) }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "5. Sắp Xếp Chữ Cái",
                        desc = "Sắp xếp lại các chữ cái bị xáo trộn để tạo từ hoàn chỉnh.",
                        emoji = "🔠",
                        onClick = { gameViewModel.startFillOrScrambleGame(isScramble = true) }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "6. Đấu Trường Tốc Độ",
                        desc = "Chạy đua với thời gian (30 giây) trả lời nhiều câu hỏi nhất!",
                        emoji = "⚡",
                        onClick = { gameViewModel.startSpeedQuizGame(30) }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "7. Lật Thẻ Tìm Cặp (Memory)",
                        desc = "Lật các thẻ bài tiếng Anh - tiếng Việt trùng khớp để ghi điểm.",
                        emoji = "🃏",
                        onClick = { gameViewModel.startMemoryCardsGame() }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "8. Thử Thách 20 Câu (Quiz)",
                        desc = "Bộ đề trắc nghiệm ngẫu nhiên kiểm tra kiến thức toàn diện.",
                        emoji = "🏆",
                        onClick = { gameViewModel.startQuizChallenge() }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "9. Vocabulary Race (Đường Đua)",
                        desc = "Đường đua tích lũy huy hiệu, đổi phần thưởng Coin siêu khủng!",
                        emoji = "🏁",
                        onClick = { gameViewModel.startRaceGame() }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "10. Luyện Phát Âm (AI Speech)",
                        desc = "Nói trực tiếp qua Micro của bạn để đối chiếu phát âm chuẩn bản xứ.",
                        emoji = "🗣️",
                        onClick = { gameViewModel.startPronunciationGame() }
                    )
                }
                item {
                    GameSelectionCard(
                        title = "11. Đấu trường 1vs1",
                        desc = "Đấu đối kháng 2 máy qua Wi-Fi nội bộ/Internet/Hotspot/Bluetooth: 5 chế độ chơi cực cuốn & Đấu AI 4 cấp độ!",
                        emoji = "⚔️",
                        onClick = { gameViewModel.startBluetoothDuelGame() }
                    )
                }
            }
        } else {
            // Active Game HUD Panel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { gameViewModel.backToMenu() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null)
                }
                Text("Điểm số: $score ⭐", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (gameState is GameViewModel.GameState.SpeedQuizGame) {
                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                        Text("Còn lại: $timeLeft giây", color = Color.White, modifier = Modifier.padding(6.dp))
                    }
                } else {
                    Spacer(modifier = Modifier.width(40.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Game Workspace Screen Switcher
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (val state = gameState) {
                    is GameViewModel.GameState.PairingGame -> PairingGameLayout(gameViewModel)
                    is GameViewModel.GameState.MultipleChoiceGame -> MultipleChoiceGameLayout(gameViewModel, isListening = false)
                    is GameViewModel.GameState.ListeningGame -> MultipleChoiceGameLayout(gameViewModel, isListening = true)
                    is GameViewModel.GameState.FillBlanksGame -> TextInputGamesLayout(gameViewModel, isScramble = false)
                    is GameViewModel.GameState.WordScrambleGame -> TextInputGamesLayout(gameViewModel, isScramble = true)
                    is GameViewModel.GameState.SpeedQuizGame -> SpeedQuizGameLayout(gameViewModel)
                    is GameViewModel.GameState.MemoryCardsGame -> MemoryCardsGameLayout(gameViewModel)
                    is GameViewModel.GameState.HangmanGame -> HangmanGameLayout(gameViewModel)
                    is GameViewModel.GameState.QuizChallengeGame -> QuizChallengeLayout(gameViewModel)
                    is GameViewModel.GameState.RaceGame -> RaceGameLayout(gameViewModel)
                    is GameViewModel.GameState.PronunciationGame -> PronunciationGameLayout(gameViewModel)
                    is GameViewModel.GameState.GameOver -> {
                        val isLoss = state.title.contains("Rất Tiếc", ignoreCase = true) || 
                            state.message.contains("chưa vượt qua", ignoreCase = true) ||
                            state.title.contains("Thất Bại", ignoreCase = true)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(if (isLoss) "💪" else "🎉", fontSize = 64.sp)
                            Text(state.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                state.message,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { gameViewModel.restartLastGame() },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
                            ) {
                                Text(if (isLoss) "Thử Lại Ngay 🔄" else "Chơi Tiếp Câu Khác 🎮")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { gameViewModel.backToMenu() },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
                            ) {
                                Text("Kết Thúc (Về Menu)")
                            }
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
fun GameSelectionCard(title: String, desc: String, emoji: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 24.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("➔", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- GAME LAYOUT 1: PAIRING GAME ---
@Composable
fun PairingGameLayout(viewModel: GameViewModel) {
    val items by viewModel.matchingPairs.collectAsStateWithLifecycle()
    val selected by viewModel.selectedPairItem.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text(
            "Ghép các cặp từ tương ứng bằng cách chọn từ tiếng Anh và nghĩa tương đương!",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            items(items) { item ->
                val isSelected = selected == item
                Card(
                    modifier = Modifier
                        .height(80.dp)
                        .clickable(enabled = !item.isMatched) { viewModel.selectPairItem(item) },
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            item.isMatched -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = when {
                            item.isMatched -> Color(0xFF4CAF50)
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = item.text,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (item.isMatched) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }
            }
        }
    }
}

// --- GAME LAYOUT 2 & 3: MULTIPLE CHOICE & LISTENING ---
@Composable
fun MultipleChoiceGameLayout(viewModel: GameViewModel, isListening: Boolean) {
    val questions by viewModel.quizQuestions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val selectedOption by viewModel.selectedOption.collectAsStateWithLifecycle()

    if (questions.isEmpty()) return

    val currentQ = questions[currentIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Câu hỏi ${currentIndex + 1}/${questions.size}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (isListening) {
            // Speak button and prompt
            Button(
                onClick = { viewModel.speak(currentQ.word.word) },
                shape = CircleShape,
                modifier = Modifier.size(80.dp)
            ) {
                Text("🔊", fontSize = 32.sp)
            }
            Text("Nghe kỹ phát âm mẫu và lựa chọn nghĩa chuẩn xác!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        } else {
            // Word display
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentQ.word.word,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(currentQ.word.pronunciation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Options
        currentQ.options.forEach { option ->
            val isCorrect = option == currentQ.correctAnswer
            val isSelected = selectedOption == option

            val cardColor = when {
                selectedOption != null && isCorrect -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                selectedOption != null && isSelected && !isCorrect -> Color(0xFFE53935).copy(alpha = 0.2f)
                else -> MaterialTheme.colorScheme.surface
            }

            val borderColor = when {
                selectedOption != null && isCorrect -> Color(0xFF4CAF50)
                selectedOption != null && isSelected && !isCorrect -> Color(0xFFE53935)
                else -> MaterialTheme.colorScheme.outlineVariant
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = selectedOption == null) { viewModel.submitOptionSelection(option) },
                colors = CardDefaults.cardColors(containerColor = cardColor),
                border = BorderStroke(1.dp, borderColor),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            selectedOption != null && isCorrect -> Color(0xFF4CAF50)
                            selectedOption != null && isSelected && !isCorrect -> Color(0xFFE53935)
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }

        if (selectedOption != null) {
            Button(
                onClick = { viewModel.nextQuestion() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (currentIndex + 1 < questions.size) "Tiếp Tục ➔" else "Xem Kết Quả")
            }
        }
    }
}

// --- GAME LAYOUT 4 & 5: FILL IN THE BLANK & SCRAMBLE ---
@Composable
fun TextInputGamesLayout(viewModel: GameViewModel, isScramble: Boolean) {
    val currentWord by viewModel.currentWord.collectAsStateWithLifecycle()
    val scrambledLettersOrBlanks by viewModel.scrambledLettersOrBlanks.collectAsStateWithLifecycle()
    val userInput by viewModel.userInput.collectAsStateWithLifecycle()

    if (currentWord == null) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = if (isScramble) "Sắp Xếp Chữ Cái" else "Điền Chữ Còn Thiếu",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )

        Card(
            modifier = Modifier.padding(10.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Gợi ý nghĩa:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = currentWord!!.meaning,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Display scramble sequence or blanks
        Text(
            text = scrambledLettersOrBlanks,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = userInput,
            onValueChange = { viewModel.setUserInput(it) },
            placeholder = { Text("Nhập từ vựng đáp án...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Button(
            onClick = { viewModel.checkTextInputAnswer() },
            modifier = Modifier.fillMaxWidth(),
            enabled = userInput.isNotBlank()
        ) {
            Text("Kiểm tra đáp án 🎯")
        }
    }
}

// --- GAME LAYOUT 6: SPEED QUIZ (RAPID-FIRE CHASE) ---
@Composable
fun SpeedQuizGameLayout(viewModel: GameViewModel) {
    val questions by viewModel.quizQuestions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()

    if (questions.isEmpty()) return
    val currentQ = questions[currentIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Hãy trả lời nhanh nhất có thể!", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = currentQ.word.word,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        currentQ.options.forEach { option ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.submitSpeedAnswer(option) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.padding(14.dp)) {
                    Text(option, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- GAME LAYOUT 7: MEMORY CARD GRID ---
@Composable
fun MemoryCardsGameLayout(viewModel: GameViewModel) {
    val cards by viewModel.memoryCards.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Lật các thẻ bài tiếng Anh - Việt khớp với nhau để tìm kiếm các cặp tương thích!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cards) { card ->
                val showContent = card.isFaceUp || card.isMatched
                Card(
                    modifier = Modifier
                        .height(90.dp)
                        .clickable(enabled = !card.isMatched && !card.isFaceUp) { viewModel.flipCard(card) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (showContent) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (showContent) {
                            Text(card.text, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                        } else {
                            Text("❓", fontSize = 24.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// --- GAME LAYOUT 8: HANGMAN ---
@Composable
fun HangmanGameLayout(viewModel: GameViewModel) {
    val wordObj by viewModel.currentWord.collectAsStateWithLifecycle()
    val guessed by viewModel.hangmanGuessedLetters.collectAsStateWithLifecycle()
    val wrongAttempts by viewModel.hangmanWrongAttempts.collectAsStateWithLifecycle()

    if (wordObj == null) return
    val word = wordObj!!.word.lowercase()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Giải cứu bí ẩn!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)

        // Visual hangman progress
        Card(
            modifier = Modifier.padding(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Số lượt thử sai: $wrongAttempts/6 ❌", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(6.dp))
                // Simple representation of gallows
                val gallows = when (wrongAttempts) {
                    0 -> " |-----\n |\n |\n |\n |\n==="
                    1 -> " |-----\n |   O\n |\n |\n |\n==="
                    2 -> " |-----\n |   O\n |   |\n |\n |\n==="
                    3 -> " |-----\n |   O\n |  /|\n |\n |\n==="
                    4 -> " |-----\n |   O\n |  /|\\\n |\n |\n==="
                    5 -> " |-----\n |   O\n |  /|\\\n |  /\n |\n==="
                    else -> " |-----\n |   O\n |  /|\\\n |  / \\\n |\n==="
                }
                Text(gallows, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        // Hint meaning
        Text("Ý nghĩa từ cần đoán: ${wordObj!!.meaning}", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

        // Word blanks representation
        val displayWord = word.map { char ->
            if (char.isLetter() && !guessed.contains(char)) '_' else char
        }.joinToString(" ")

        Text(displayWord, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)

        // Letter alphabet pad
        val alphabet = ('a'..'z').toList()
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            alphabet.forEach { char ->
                val isGuessed = guessed.contains(char)
                IconButton(
                    onClick = { viewModel.guessHangmanLetter(char) },
                    enabled = !isGuessed,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isGuessed) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(char.toString().uppercase(), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

// --- GAME LAYOUT 9: QUIZ CHALLENGE (20 QUESTIONS) ---
@Composable
fun QuizChallengeLayout(viewModel: GameViewModel) {
    val questions by viewModel.quizQuestions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val selectedOption by viewModel.selectedOption.collectAsStateWithLifecycle()

    if (questions.isEmpty()) return
    val currentQ = questions[currentIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Bộ đề Thử thách 20 câu trắc nghiệm", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / questions.size },
            modifier = Modifier.fillMaxWidth()
        )
        Text("Câu số ${currentIndex + 1}/${questions.size}", style = MaterialTheme.typography.labelMedium)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(currentQ.word.word, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }

        currentQ.options.forEach { option ->
            val isCorrect = option == currentQ.correctAnswer
            val isSelected = selectedOption == option

            val cardColor = when {
                selectedOption != null && isCorrect -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                selectedOption != null && isSelected && !isCorrect -> Color(0xFFE53935).copy(alpha = 0.2f)
                else -> MaterialTheme.colorScheme.surface
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = selectedOption == null) { viewModel.submitChallengeAnswer(option) },
                colors = CardDefaults.cardColors(containerColor = cardColor),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp)) {
                    Text(option, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (selectedOption != null) {
            Button(
                onClick = { viewModel.nextChallengeQuestion() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tiếp Tục ➔")
            }
        }
    }
}

// --- GAME LAYOUT 10: VOCABULARY RACE ---
@Composable
fun RaceGameLayout(viewModel: GameViewModel) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Đường đua thăng cấp 🏁", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        Text("Tích lũy XP từ các bài học để cán mốc huy hiệu, nhận ngay phần thưởng xu vàng vô cùng giá trị!", style = MaterialTheme.typography.bodySmall)

        // Progress bar indicators
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Kinh nghiệm hiện tại: ${profile.xp} XP ⭐", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (profile.xp.toFloat() / 1000f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(10.dp)
                )
            }
        }

        milestones.forEach { milestone ->
            val badgeUnlocked = profile.badges.split(",").contains("milestone_${milestone.id}")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (milestone.isUnlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (milestone.isUnlocked) "🏆" else "🔒", fontSize = 28.sp)
                        Column {
                            Text(milestone.name, fontWeight = FontWeight.Bold)
                            Text("Yêu cầu: ${milestone.requiredXp} XP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }

                    if (badgeUnlocked) {
                        Badge(containerColor = Color(0xFF4CAF50)) {
                            Text("Đã nhận thưởng", color = Color.White, modifier = Modifier.padding(6.dp))
                        }
                    } else if (milestone.isUnlocked) {
                        Button(
                            onClick = { viewModel.claimMilestoneReward(milestone) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA000))
                        ) {
                            Text("Nhận +${milestone.rewardCoins} Xu 🪙", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Badge(containerColor = MaterialTheme.colorScheme.outline) {
                            Text("Chưa mở khóa", modifier = Modifier.padding(6.dp))
                        }
                    }
                }
            }
        }
    }
}

// --- CHAT AI SUPPORT SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAiScreen(wordViewModel: WordViewModel, onNavigateToSettings: () -> Unit) {
    val messages by wordViewModel.chatMessages.collectAsStateWithLifecycle()
    val isLoading by wordViewModel.isChatLoading.collectAsStateWithLifecycle()
    val userApiKey by wordViewModel.userGeminiApiKey.collectAsStateWithLifecycle()
    
    var inputText by remember { mutableStateOf("") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    
    // Auto scroll to bottom when new messages arrive
    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Trợ lý học tập AI 🤖",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (userApiKey.isBlank()) "Chưa cấu hình API Key trong Cài đặt" else "Đang sử dụng API Key cá nhân của bạn ⚡",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (userApiKey.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            // Clear history button
            IconButton(
                onClick = { wordViewModel.clearChatHistory() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Text("🧹", fontSize = 18.sp)
            }
        }
        
        // Warnings if API Key is missing
        if (userApiKey.isBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "⚠️ Yêu cầu API Key để kích hoạt",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Để bảo mật và cho phép trò chuyện không giới hạn, tính năng Chat AI sử dụng API Key Gemini cá nhân của bạn (hoàn toàn miễn phí từ Google).",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onNavigateToSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Đi đến Cài đặt ⚙️", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        
        // Chat list area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                ChatBubble(message = message)
            }
            
            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🤖", fontSize = 20.sp, modifier = Modifier.padding(end = 6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "AI đang soạn câu trả lời...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        
        // Quick suggestion chips when input is empty
        if (inputText.isBlank()) {
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val suggestions = listOf(
                    "🔍 Tra nghĩa & ví dụ từ: ",
                    "⚖️ Phân biệt từ: ",
                    "✏️ Sửa lỗi câu: ",
                    "🌐 Dịch sang tiếng Anh: "
                )
                items(suggestions) { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.clickable {
                            inputText = suggestion
                        }
                    ) {
                        Text(
                            text = suggestion.trimEnd(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        
        // Input area
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
            
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Hỏi về từ vựng, dịch câu, ngữ pháp...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                shape = RoundedCornerShape(24.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank() && !isLoading) {
                            wordViewModel.sendChatMessage(inputText.trim())
                            inputText = ""
                            keyboardController?.hide()
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            
            IconButton(
                onClick = {
                    if (inputText.isNotBlank() && !isLoading) {
                        wordViewModel.sendChatMessage(inputText.trim())
                        inputText = ""
                        keyboardController?.hide()
                    }
                },
                enabled = inputText.isNotBlank() && !isLoading,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (inputText.isNotBlank() && !isLoading) MaterialTheme.colorScheme.primary 
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
            ) {
                Text(
                    text = "✈️", 
                    fontSize = 18.sp,
                    color = if (inputText.isNotBlank() && !isLoading) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ChatBubble(message: com.example.ui.viewmodel.ChatMessage) {
    val isUser = message.isUser
    val displayContent = remember(message.content) {
        if (!isUser) {
            message.content
                .replace(Regex("(?m)^\\s*#{1,6}\\s*"), "")
                .replace(Regex("(?m)^\\s*\\*\\s+"), "- ")
                .replace("*", "")
                .replace("#", "")
                .trim()
        } else {
            message.content
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            Text("🤖", fontSize = 20.sp, modifier = Modifier.padding(end = 6.dp, top = 4.dp))
        }
        
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = if (isUser) 16.dp else 4.dp,
                        topEnd = if (isUser) 4.dp else 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = 16.dp
                    )
                )
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(12.dp)
        ) {
            Text(
                text = displayContent,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )
        }
        
        if (isUser) {
            Text("👤", fontSize = 20.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
        }
    }
}

// --- CHAT AI GIAO TIẾP SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunicationScreen(wordViewModel: com.example.ui.viewmodel.WordViewModel, onNavigateToSettings: () -> Unit) {
    val messages by wordViewModel.commMessages.collectAsStateWithLifecycle()
    val isLoading by wordViewModel.isCommLoading.collectAsStateWithLifecycle()
    val partnerGender by wordViewModel.commPartnerGender.collectAsStateWithLifecycle()
    val userApiKey by wordViewModel.userGeminiApiKey.collectAsStateWithLifecycle()
    val aiPassCount by wordViewModel.aiPassCount.collectAsStateWithLifecycle()
    val commPitchMultiplier by wordViewModel.commPitchMultiplier.collectAsStateWithLifecycle()
    val commSpeedMultiplier by wordViewModel.commSpeedMultiplier.collectAsStateWithLifecycle()
    val speechLanguage by wordViewModel.commSpeechLanguage.collectAsStateWithLifecycle()

    var showVoiceConfigDialog by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    // Audio input states
    var isMicModeActive by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voiceTextResult by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val isTtsSpeaking by wordViewModel.isTtsSpeaking.collectAsStateWithLifecycle()

    // Initialize conversation greeting if empty
    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            wordViewModel.resetCommHistory()
        }
    }

    // Auto-scroll to bottom on new messages
    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Speech Recognizer setup
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            errorMessage = "Vui lòng cấp quyền Ghi âm để trò chuyện giọng nói!"
            isMicModeActive = false
        }
    }

    val speechRecognizer = remember {
        try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (e: Exception) {
            null
        }
    }

    val recognizerIntent = remember(speechLanguage) {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            when (speechLanguage) {
                "en-US" -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
                }
                "vi-VN" -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
                }
                else -> {
                    // Auto mode (Tự động song ngữ Anh - Việt)
                    val systemLocale = java.util.Locale.getDefault().toLanguageTag()
                    val primaryLang = if (systemLocale.startsWith("vi")) "vi-VN" else "en-US"
                    
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, primaryLang)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, primaryLang)
                    putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayListOf("vi-VN", "en-US"))
                    putExtra("android.speech.extra.LANGUAGE_SWITCH_ALLOWED", true)
                    putExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED", true)
                    putExtra("android.speech.extra.BILINGUAL_DETECTION", true)
                    putExtra("android.speech.extra.LANGUAGE_DETECTION_MODE", "bilingual")
                }
            }
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 400L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 400L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000L)
        }
    }

    var consecutiveMicErrors by remember { mutableIntStateOf(0) }

    val listener = remember(isMicModeActive) {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                voiceTextResult = ""
                errorMessage = null
            }
            override fun onBeginningOfSpeech() {
                consecutiveMicErrors = 0
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }
            override fun onError(error: Int) {
                isListening = false
                consecutiveMicErrors++
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
                    error == SpeechRecognizer.ERROR_AUDIO ||
                    error == SpeechRecognizer.ERROR_CLIENT ||
                    consecutiveMicErrors >= 5
                ) {
                    isMicModeActive = false
                    consecutiveMicErrors = 0
                }
                if (isMicModeActive && (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH)) {
                    // Ignore timeouts or no-match silently in continuous mode up to threshold
                    return
                }
                val errorStr = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Lỗi âm thanh."
                    SpeechRecognizer.ERROR_CLIENT -> "Đã tạm dừng mic để bảo vệ thiết bị. Nhấn lại mic để nói tiếp."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Thiếu quyền ghi âm."
                    SpeechRecognizer.ERROR_NETWORK -> "Lỗi kết nối mạng."
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Hết thời gian kết nối."
                    SpeechRecognizer.ERROR_NO_MATCH -> "Đã tạm nghỉ lắng nghe do chưa nhận diện được giọng nói."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Hệ thống đang bận."
                    SpeechRecognizer.ERROR_SERVER -> "Lỗi máy chủ phát âm."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Đã tạm dừng mic do không nghe thấy âm thanh."
                    else -> "Lỗi không xác định: $error"
                }
                errorMessage = errorStr
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                consecutiveMicErrors = 0
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val text = matches[0]
                    wordViewModel.sendCommMessage(text, isVoice = true)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    voiceTextResult = matches[0]
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    // Continuous listening manager effect with safe cooldown to prevent Binder/Audio exhaustion
    LaunchedEffect(isMicModeActive, isListening, isLoading, isTtsSpeaking) {
        if (isMicModeActive && !isListening && !isLoading && !isTtsSpeaking) {
            kotlinx.coroutines.delay(850)
            if (isMicModeActive && !isListening && !isLoading && !isTtsSpeaking) {
                if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    if (speechRecognizer != null) {
                        try {
                            speechRecognizer.cancel()
                            speechRecognizer.setRecognitionListener(listener)
                            speechRecognizer.startListening(recognizerIntent)
                        } catch (e: Exception) {
                            isMicModeActive = false
                        }
                    } else {
                        errorMessage = "SpeechRecognizer không khả dụng."
                        isMicModeActive = false
                    }
                } else {
                    permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    isMicModeActive = false
                }
            }
        } else if (!isMicModeActive && isListening) {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {}
            isListening = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
        }
    }

    val toggleListening = {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
        } else if (speechRecognizer != null) {
            isMicModeActive = !isMicModeActive
        } else {
            errorMessage = "Tính năng Ghi âm / Giao tiếp không khả dụng."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // HEADER & PARTNER SELECTOR
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (partnerGender == "female") "👩‍🦰" else "👨‍💼",
                            fontSize = 32.sp
                        )
                        Column {
                            Text(
                                text = if (partnerGender == "female") "Emma (Nữ)" else "Alex (Nam)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4CAF50))
                                )
                                Text(
                                    text = "Đang trực tuyến (Online)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF4CAF50),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Header buttons (Tuning & Reset)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // AI voice and language tuning
                        IconButton(
                            onClick = { showVoiceConfigDialog = true },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("🎛️", fontSize = 16.sp)
                        }

                        // Reset conversation history
                        IconButton(
                            onClick = { wordViewModel.resetCommHistory() },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("🔄", fontSize = 16.sp)
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Partner gender selection buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { wordViewModel.updateCommPartnerGender("female") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (partnerGender == "female") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, if (partnerGender == "female") Color.Transparent else MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(
                            text = "👩‍🦰 Đối tác Emma",
                            color = if (partnerGender == "female") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = { wordViewModel.updateCommPartnerGender("male") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (partnerGender == "male") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, if (partnerGender == "male") Color.Transparent else MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(
                            text = "👨‍💼 Đối tác Alex",
                            color = if (partnerGender == "male") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Api Key warnings
        if (userApiKey.isBlank() && aiPassCount <= 0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "⚠️ Yêu cầu API Key để kích hoạt",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Tính năng giao tiếp AI trực tiếp sử dụng API Key Gemini cá nhân của bạn (hoàn toàn miễn phí từ Google), hoặc Vé AI Gemini.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onNavigateToSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Đi đến Cài đặt ⚙️", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // TIP FOR HANDS-FREE MODE
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            ),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("💡", fontSize = 20.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chế độ Rảnh tay (Hands-free AI):",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Chỉ cần bật mic một lần (nút chuyển màu Đỏ), bạn có thể nói liên tục mà không cần ấn lại. Emma/Alex sẽ nghe và phản hồi bằng tiếng tương ứng ngay lập tức!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // CHAT WINDOW
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                CommBubble(message = message, wordViewModel = wordViewModel)
            }
 
            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (partnerGender == "female") "👩‍🦰" else "👨‍💼",
                            fontSize = 20.sp,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Đang phân tích và trả lời...",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Listening & Status overlays
        if (isMicModeActive) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isListening -> MaterialTheme.colorScheme.primaryContainer
                        isLoading -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                        isTtsSpeaking -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val indicatorColor = when {
                        isListening -> Color.Red
                        isLoading -> Color(0xFFFF9800)
                        isTtsSpeaking -> Color(0xFF4CAF50)
                        else -> Color.Gray
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                    
                    Text(
                        text = when {
                            isListening -> {
                                if (voiceTextResult.isEmpty()) {
                                    when (speechLanguage) {
                                        "en-US" -> "🎙️ Đang nghe... Hãy nói Tiếng Anh 🇬🇧"
                                        "vi-VN" -> "🎙️ Đang nghe... Hãy nói Tiếng Việt 🇻🇳"
                                        else -> "🎙️ Đang nghe... (Song ngữ Anh-Việt) 🤖"
                                    }
                                } else "🗣️ Nhận dạng: \"$voiceTextResult\""
                            }
                            isLoading -> "⚡ Emma/Alex đang phản hồi tức thì..."
                            isTtsSpeaking -> "🔊 Emma/Alex đang trả lời bằng giọng nói..."
                            else -> "⏳ Chuẩn bị lắng nghe câu tiếp theo..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isListening -> MaterialTheme.colorScheme.onPrimaryContainer
                            isLoading -> MaterialTheme.colorScheme.onSecondaryContainer
                            isTtsSpeaking -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        if (errorMessage != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { errorMessage = null },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Đóng", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // QUICK LANGUAGE SELECTOR BAR
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ngôn ngữ nói (Chuyển nhanh):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when (speechLanguage) {
                            "en-US" -> "🇬🇧 Ép nghe Tiếng Anh (Chính xác 100%)"
                            "vi-VN" -> "🇻🇳 Ép nghe Tiếng Việt (Chính xác 100%)"
                            else -> "🤖 Tự động Anh/Việt"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val langOptions = listOf(
                        "auto" to "🤖 Tự động",
                        "en-US" to "🇬🇧 Tiếng Anh",
                        "vi-VN" to "🇻🇳 Tiếng Việt"
                    )
                    langOptions.forEach { (code, label) ->
                        val isSelected = speechLanguage == code
                        FilterChip(
                            selected = isSelected,
                            onClick = { wordViewModel.updateCommSpeechLanguage(code) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // INPUT PANEL
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Microphone Button
            IconButton(
                onClick = { toggleListening() },
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (isMicModeActive) Color(0xFFE53935)
                        else MaterialTheme.colorScheme.primaryContainer
                    )
            ) {
                Text(
                    text = if (isMicModeActive) "🛑" else "🎙️",
                    fontSize = 24.sp
                )
            }

            // Keyboard Text input
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Nói bằng mic 🎤 hoặc gõ Tiếng Anh...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("comm_input_field"),
                shape = RoundedCornerShape(24.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank() && !isLoading) {
                            wordViewModel.sendCommMessage(inputText.trim(), isVoice = false)
                            inputText = ""
                            keyboardController?.hide()
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            // Send Button
            IconButton(
                onClick = {
                    if (inputText.isNotBlank() && !isLoading) {
                        wordViewModel.sendCommMessage(inputText.trim(), isVoice = false)
                        inputText = ""
                        keyboardController?.hide()
                    }
                },
                enabled = inputText.isNotBlank() && !isLoading,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (inputText.isNotBlank() && !isLoading) MaterialTheme.colorScheme.primary 
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
            ) {
                Text(
                    text = "✈️", 
                    fontSize = 18.sp,
                    color = if (inputText.isNotBlank() && !isLoading) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // AI VOICE & LANGUAGE CONFIGURATION DIALOG
    if (showVoiceConfigDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceConfigDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Cấu hình Giọng nói & Nhận dạng AI 🎛️", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Speech Recognition Language selection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Ngôn ngữ nói của bạn (Nhận dạng giọng nói):",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Nếu thiết bị không tự động nhận dạng được tiếng Anh/tiếng Việt khi bạn nói, hãy chọn rõ ngôn ngữ cụ thể dưới đây:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val languages = listOf("auto" to "Tự động 🤖", "en-US" to "Tiếng Anh 🇬🇧", "vi-VN" to "Tiếng Việt 🇻🇳")
                            languages.forEach { (code, label) ->
                                val isSelected = speechLanguage == code
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { wordViewModel.updateCommSpeechLanguage(code) },
                                    label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // AI Pitch Adjuster
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Độ cao giọng nói AI (Pitch):",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${String.format("%.2f", commPitchMultiplier)}x",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Điều chỉnh độ thanh hoặc trầm của Emma/Alex:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = commPitchMultiplier,
                            onValueChange = { wordViewModel.updateCommPitchMultiplier(it) },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Trầm hơn 🔉", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Cao hơn 🔊", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // AI Speech Rate Adjuster
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tốc độ nói của AI (Speech Speed):",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${String.format("%.2f", commSpeedMultiplier)}x",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Điều chỉnh tốc độ phát âm chậm rãi hay nhanh nhẹn:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = commSpeedMultiplier,
                            onValueChange = { wordViewModel.updateCommSpeedMultiplier(it) },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Nói chậm 🐢", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Nói nhanh ⚡", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Test Voice Pronunciation Button
                    Button(
                        onClick = {
                            val testText = if (partnerGender == "female") {
                                "Hello there! My name is Emma. Is my voice pitch and speech speed comfortable for you?"
                            } else {
                                "Hi! My name is Alex. Please check if my speaking speed and pitch are adjusted perfectly."
                            }
                            wordViewModel.speakWithGender(testText, partnerGender == "female")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("🔊 Nghe thử giọng AI", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showVoiceConfigDialog = false },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Đóng", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun CommBubble(message: com.example.ui.viewmodel.ChatMessage, wordViewModel: com.example.ui.viewmodel.WordViewModel) {
    val isUser = message.isUser
    val partnerGender by wordViewModel.commPartnerGender.collectAsStateWithLifecycle()
    val isFemale = partnerGender == "female"
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            if (!isUser) {
                Text(
                    text = if (isFemale) "👩‍🦰" else "👨‍💼", 
                    fontSize = 20.sp, 
                    modifier = Modifier.padding(end = 6.dp, top = 4.dp)
                )
            }
            
            Column(
                modifier = Modifier.widthIn(max = 280.dp),
                horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
            ) {
                // Show Voice or Text mode label for user messages
                if (isUser) {
                    Row(
                        modifier = Modifier.padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (message.isVoiceInput) "🎙️ Trò chuyện giọng nói" else "⌨️ Soạn thảo văn bản",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 10.sp
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUser) {
                            if (message.isVoiceInput) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondary
                        } else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(
                        topStart = if (isUser) 16.dp else 0.dp,
                        topEnd = if (isUser) 0.dp else 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = 16.dp
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) {
                                if (message.isVoiceInput) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSecondary
                            } else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        // Speak button and voice active status for Partner
                        if (!isUser) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (message.isVoiceInput) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Text(
                                            text = "Tự động phát âm 🔊",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                IconButton(
                                    onClick = { wordViewModel.speakWithGender(message.content, isFemale) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Text("🔊", fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
                
                // Show correction card if present
                if (!isUser && message.correction != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("💡", fontSize = 14.sp)
                                Text(
                                    text = "Nhận xét ngữ pháp & sửa lỗi:",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            
                            Text(
                                text = message.correction ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
            
            if (isUser) {
                Text("👤", fontSize = 20.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
            }
        }
    }
}

// --- GRAMMAR DATA STRUCTURES ---

val defaultGrammarTopics = listOf(
    GrammarTopic(
        id = "present_simple",
        title = "Thì Hiện Tại Đơn (Present Simple)",
        description = "Thì cơ bản nhất dùng để diễn tả sự thật hiển nhiên, thói quen hoặc hành động lặp đi lặp lại.",
        level = "Beginner",
        formula = "Động từ thường:\n(+) S + V(s/es)\n(-) S + do/does + not + V_inf\n(?) Do/Does + S + V_inf?\n\nĐộng từ tobe:\n(+) S + am/is/are + N/Adj\n(-) S + am/is/are + not + N/Adj\n(?) Am/Is/Are + S + N/Adj?",
        usage = "• Diễn tả một chân lý, sự thật hiển nhiên (The sun rises in the east).\n• Diễn tả một thói quen hoặc hành động xảy ra thường xuyên ở hiện tại (I go to school every day).\n• Diễn tả lịch trình, thời khóa biểu đã có sẵn (The train leaves at 8 AM).\n• Diễn tả suy nghĩ, cảm xúc, trạng thái ở hiện tại (She loves music).",
        signals = "• Trạng từ chỉ tần suất (Adverbs of frequency): always (luôn luôn), usually (thường xuyên), often (thường), frequently, sometimes (thỉnh thoảng), occasionally, seldom (hiếm khi), rarely (hiếm khi), hardly ever, never (không bao giờ).\n  👉 Vị trí: Đứng trước động từ thường, đứng sau động từ to be và trợ động từ.\n• Cụm từ chỉ sự lặp lại với \"every\": every day (mỗi ngày), every week (mỗi tuần), every month (mỗi tháng), every year (mỗi năm), every morning/afternoon/evening...\n• Cụm từ chỉ số lần: once a day/week (1 lần/ngày, tuần), twice a week/month (2 lần/tuần, tháng), three times a year (3 lần/năm)...\n• As a rule (theo thông lệ), on Mondays/Sundays (vào các ngày thứ Hai/Chủ Nhật).",
        examples = listOf(
            "The earth rotates around the sun." to "Trái đất tự quay quanh mặt trời (Sự thật hiển nhiên).",
            "He usually drinks coffee every morning." to "Anh ấy thường uống cà phê vào mỗi buổi sáng (Dấu hiệu: usually, every morning).",
            "Water boils at 100 degrees Celsius." to "Nước sôi ở 100 độ C.",
            "She goes to the gym three times a week." to "Cô ấy đi tập gym 3 lần một tuần (Dấu hiệu: three times a week)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "She usually _______ (work) at a hospital.",
                options = listOf("work", "works", "working", "worked"),
                correctAnswerIndex = 1,
                explanation = "Dấu hiệu 'usually' chỉ thì hiện tại đơn. Chủ ngữ là ngôi thứ ba số ít 'She' nên động từ 'work' phải thêm 's' thành 'works'."
            ),
            GrammarQuestion(
                question = "Water _______ at 100 degrees Celsius.",
                options = listOf("boil", "boils", "boiling", "is boiling"),
                correctAnswerIndex = 1,
                explanation = "Nước sôi ở 100 độ C là một sự thật hiển nhiên/quy luật tự nhiên, dùng thì hiện tại đơn với chủ ngữ số ít 'Water' (danh từ không đếm được)."
            ),
            GrammarQuestion(
                question = "They _______ (not study) on Sundays.",
                options = listOf("don't study", "doesn't study", "not study", "aren't study"),
                correctAnswerIndex = 0,
                explanation = "Dấu hiệu 'on Sundays' (vào các ngày Chủ Nhật - lặp lại). Với chủ ngữ số nhiều 'They' trong câu phủ định thì hiện tại đơn, ta dùng 'don't + V_inf'."
            )
        )
    ),
    GrammarTopic(
        id = "present_continuous",
        title = "Thì Hiện Tại Tiếp Diễn (Present Continuous)",
        description = "Diễn tả hành động đang diễn ra ngay tại thời điểm nói hoặc xung quanh thời điểm nói.",
        level = "Beginner",
        formula = "(+) S + am/is/are + V-ing\n(-) S + am/is/are + not + V-ing\n(?) Am/Is/Are + S + V-ing?",
        usage = "• Diễn tả hành động đang xảy ra ngay lúc nói (She is studying English right now).\n• Diễn tả hành động đang diễn ra xung quanh thời điểm nói nhưng không nhất thiết ngay lúc nói (I am reading a great book these days).\n• Diễn tả kế hoạch chắc chắn sẽ xảy ra trong tương lai gần, thường đã có lịch hẹn (We are flying to Tokyo tomorrow).\n• Phàn nàn về thói quen xấu lặp đi lặp lại (đi với 'always', 'constantly': He is always losing his keys!).",
        signals = "• Trạng từ chỉ thời gian hiện tại: now (bây giờ), right now (ngay bây giờ), at the moment (ngay lúc này), at present (hiện tại), currently (hiện đang), today, this week/month, these days.\n• Các câu mệnh lệnh/cảm thán thu hút sự chú ý ở đầu câu:\n  - Look! (Nhìn kìa!) / Watch out! (Coi chừng!)\n  - Listen! (Nghe kìa!)\n  - Keep silent! / Be quiet! (Hãy giữ im lặng!)\n  - Watch! / Hurry up! (Nhanh lên!)",
        examples = listOf(
            "Listen! Someone is knocking at the door." to "Nghe kìa! Có ai đó đang gõ cửa (Dấu hiệu: Listen!).",
            "They are building a new hospital at present." to "Hiện tại họ đang xây dựng một bệnh viện mới (Dấu hiệu: at present).",
            "He is always forgetting his homework!" to "Cậu ấy lúc nào cũng quên bài tập về nhà! (Phàn nàn với always)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "Be quiet! The baby _______ (sleep) in the bedroom.",
                options = listOf("sleeps", "slept", "is sleeping", "has slept"),
                correctAnswerIndex = 2,
                explanation = "Dấu hiệu 'Be quiet!' (Hãy giữ trật tự!) báo hiệu hành động đang diễn ra ngay lúc nói, chia thì Hiện tại tiếp diễn: 'is sleeping'."
            ),
            GrammarQuestion(
                question = "Look! The bus _______ (come).",
                options = listOf("comes", "is coming", "came", "will come"),
                correctAnswerIndex = 1,
                explanation = "Dấu hiệu 'Look!' ở đầu câu cho biết sự việc đang diễn ra trước mắt, dùng Hiện tại tiếp diễn 'is coming'."
            )
        )
    ),
    GrammarTopic(
        id = "present_perfect",
        title = "Thì Hiện Tại Hoàn Thành (Present Perfect)",
        description = "Diễn tả hành động đã xảy ra trong quá khứ nhưng kéo dài đến hiện tại hoặc để lại kết quả ở hiện tại.",
        level = "Intermediate",
        formula = "(+) S + have/has + V-ed / V3\n(-) S + have/has + not + V-ed / V3\n(?) Have/Has + S + V-ed / V3?",
        usage = "• Diễn tả hành động bắt đầu trong quá khứ, kéo dài đến hiện tại và có thể tiếp diễn trong tương lai (I have lived here for 5 years).\n• Diễn tả trải nghiệm, kinh nghiệm tính đến thời điểm hiện tại (I have never been to Japan).\n• Diễn tả hành động vừa mới xảy ra hoặc đã hoàn tất nhưng kết quả còn lưu lại ở hiện tại (We have just finished dinner).\n• Diễn tả hành động đã thực hiện nhiều lần từ quá khứ đến nay (She has watched this movie three times).",
        signals = "• just (vừa mới), recently / lately (gần đây).\n• already (đã... rồi - thường đứng giữa have/has và V3 hoặc cuối câu).\n• yet (chưa - dùng trong câu phủ định và nghi vấn, đặt ở cuối câu).\n• ever (đã từng), never (chưa bao giờ - dùng nói về trải nghiệm).\n• since + mốc thời gian (since 2018, since last week, since I was a child...).\n• for + khoảng thời gian (for 5 years, for a long time, for two months...).\n• so far / until now / up to now / up to the present (cho đến nay).\n• in/over the past/last + số năm (in the last 3 years).\n• This is the first/second/... time + S + have/has + V3/ed (Đây là lần đầu tiên/thứ hai...).\n• So sánh nhất + S + have/has + ever + V3/ed.",
        examples = listOf(
            "They have just built a new school near my house." to "Họ vừa mới xây một ngôi trường mới gần nhà tôi (Dấu hiệu: just).",
            "She has worked for this company since 2018." to "Cô ấy đã làm việc cho công ty này kể từ năm 2018 (Dấu hiệu: since + mốc thời gian).",
            "Have you finished your report yet?" to "Bạn đã hoàn thành báo cáo của mình chưa? (Dấu hiệu: yet ở cuối câu nghi vấn)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "He _______ (write) three books so far.",
                options = listOf("write", "wrote", "has written", "is writing"),
                correctAnswerIndex = 2,
                explanation = "Dấu hiệu 'so far' (cho đến nay) chỉ hành động kéo dài từ quá khứ đến hiện tại, chia thì hiện tại hoàn thành: 'has written'."
            ),
            GrammarQuestion(
                question = "I have lived here _______ 2015.",
                options = listOf("for", "since", "in", "ago"),
                correctAnswerIndex = 1,
                explanation = "Ta dùng 'since' trước một mốc thời gian bắt đầu hành động (2015), còn 'for' dùng trước một khoảng thời gian."
            )
        )
    ),
    GrammarTopic(
        id = "past_simple",
        title = "Thì Quá Khứ Đơn (Past Simple)",
        description = "Dùng để diễn tả một hành động đã xảy ra và chấm dứt hoàn toàn trong quá khứ.",
        level = "Beginner",
        formula = "Động từ thường:\n(+) S + V-ed / V2\n(-) S + did + not + V_inf\n(?) Did + S + V_inf?\n\nĐộng từ tobe:\n(+) S + was/were + N/Adj\n(-) S + was/were + not + N/Adj\n(?) Was/Were + S + N/Adj?",
        usage = "• Diễn tả hành động đã xảy ra và kết thúc hoàn toàn trong quá khứ tại một thời điểm xác định (They bought a car yesterday).\n• Diễn tả một chuỗi hành động xảy ra liên tiếp trong quá khứ (She entered the room, turned on the light, and sat down).\n• Diễn tả thói quen trong quá khứ nay không còn nữa (tương đương cấu trúc 'used to + V_inf').",
        signals = "• yesterday (hôm qua), yesterday morning/afternoon/evening.\n• last + thời gian: last night (tối qua), last week (tuần trước), last month (tháng trước), last year (năm ngoái), last summer...\n• khoảng thời gian + ago: two days ago (2 ngày trước), three years ago (3 năm trước), a long time ago (cách đây đã lâu)...\n• in + năm/thế kỷ trong quá khứ: in 1995, in 2020, in the 19th century...\n• in the past (trong quá khứ), the other day (hôm nọ), once upon a time (ngày xửa ngày xưa).\n• when + mệnh đề chia thì quá khứ đơn (When I was a child / When I lived in Hanoi...).",
        examples = listOf(
            "I met my best friend ten years ago." to "Tôi đã gặp người bạn thân nhất của mình 10 năm trước (Dấu hiệu: ten years ago).",
            "We watched an amazing movie last night." to "Chúng tôi đã xem một bộ phim tuyệt vời tối qua (Dấu hiệu: last night).",
            "He did not (didn't) call me yesterday." to "Anh ấy đã không gọi cho tôi ngày hôm qua (Dấu hiệu: yesterday)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "We _______ (go) to Paris last summer.",
                options = listOf("go", "goes", "went", "gone"),
                correctAnswerIndex = 2,
                explanation = "'last summer' chỉ mốc thời gian trong quá khứ, ta dùng quá khứ đơn. Động từ bất quy tắc của 'go' ở cột 2 là 'went'."
            ),
            GrammarQuestion(
                question = "Where _______ you go yesterday?",
                options = listOf("do", "did", "was", "were"),
                correctAnswerIndex = 1,
                explanation = "Trong câu hỏi thì quá khứ đơn (dấu hiệu 'yesterday') với động từ thường, ta dùng trợ động từ 'did' đặt trước chủ ngữ."
            )
        )
    ),
    GrammarTopic(
        id = "past_continuous",
        title = "Thì Quá Khứ Tiếp Diễn (Past Continuous)",
        description = "Diễn tả hành động đang diễn ra tại một thời điểm cụ thể trong quá khứ hoặc đang diễn ra thì có hành động khác xen vào.",
        level = "Intermediate",
        formula = "(+) S + was/were + V-ing\n(-) S + was/were + not + V-ing\n(?) Was/Were + S + V-ing?",
        usage = "• Diễn tả hành động đang diễn ra tại một thời điểm xác định trong quá khứ (I was having dinner at 7 PM yesterday).\n• Diễn tả một hành động đang diễn ra (chia QKTD) thì một hành động khác bất ngờ cắt ngang (chia QKĐ) (When I was walking home, it started to rain).\n• Diễn tả hai hay nhiều hành động diễn ra song song cùng lúc trong quá khứ (While my mom was cooking, my dad was reading a newspaper).",
        signals = "• at + giờ cụ thể + thời gian trong quá khứ: at 8 o'clock last night, at 5 PM yesterday...\n• at this/that time + thời gian trong quá khứ: at this time yesterday (vào giờ này hôm qua), at that time (vào lúc đó), at this time last week...\n• Liên từ \"when\" (khi) và \"while\" (trong khi):\n  - While + S + was/were + V-ing, S + V2/ed (hoặc was/were + V-ing).\n  - S + was/were + V-ing + when + S + V2/ed.",
        examples = listOf(
            "At 9 PM last night, I was doing my homework." to "Vào lúc 9 giờ tối qua, tôi đang làm bài tập về nhà (Dấu hiệu: At 9 PM last night).",
            "While we were playing football, it suddenly rained." to "Trong khi chúng tôi đang đá bóng thì trời đột nhiên mưa (Dấu hiệu: While).",
            "She was cooking while her husband was cleaning the house." to "Cô ấy đang nấu ăn trong khi chồng cô ấy đang dọn nhà (Hai hành động song song)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "They _______ (watch) TV at 8 PM yesterday.",
                options = listOf("watched", "were watching", "are watching", "have watched"),
                correctAnswerIndex = 1,
                explanation = "Dấu hiệu 'at 8 PM yesterday' (giờ cụ thể trong quá khứ) dùng thì Quá khứ tiếp diễn: 'were watching'."
            ),
            GrammarQuestion(
                question = "When the phone rang, she _______ (take) a shower.",
                options = listOf("took", "was taking", "is taking", "takes"),
                correctAnswerIndex = 1,
                explanation = "Hành động đang tắm diễn ra (was taking - QKTD) thì tiếng chuông điện thoại reo xen vào (rang - QKĐ)."
            )
        )
    ),
    GrammarTopic(
        id = "past_perfect",
        title = "Thì Quá Khứ Hoàn Thành (Past Perfect)",
        description = "Diễn tả một hành động đã xảy ra và hoàn tất trước một thời điểm hoặc một hành động khác trong quá khứ.",
        level = "Intermediate",
        formula = "(+) S + had + V-ed / V3\n(-) S + had + not (hadn't) + V-ed / V3\n(?) Had + S + V-ed / V3?",
        usage = "• Diễn tả hành động đã hoàn thành trước một hành động khác trong quá khứ (Hành động xảy ra trước dùng QKHT `had + V3/ed`, hành động xảy ra sau dùng QKĐ `V2/ed`).\n• Diễn tả hành động đã hoàn thành trước một mốc thời gian xác định trong quá khứ (by 2010, before 9 PM last night).\n• Dùng trong câu điều kiện loại 3 (If + S + had + V3/ed, S + would have + V3/ed).",
        signals = "• before (trước khi): S + had + V3/ed + BEFORE + S + V2/ed.\n• after (sau khi): AFTER + S + had + V3/ed, S + V2/ed.\n• by the time (vào lúc): BY THE TIME + S + V2/ed, S + had + V3/ed.\n• by + mốc thời gian trong quá khứ (by 10 PM last night, by the end of last year).\n• prior to that time, until then, as soon as, when, no sooner... than..., hardly/scarcely... when...",
        examples = listOf(
            "The train had left before we arrived at the station." to "Chuyến tàu đã rời đi trước khi chúng tôi đến nhà ga (Dấu hiệu: before).",
            "After he had finished his work, he went home." to "Sau khi anh ấy làm xong việc, anh ấy mới về nhà (Dấu hiệu: After).",
            "By the time the police arrived, the thief had escaped." to "Vào lúc cảnh sát tới nơi thì tên trộm đã tẩu thoát rồi (Dấu hiệu: By the time)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "By the time we got to the cinema, the movie _______ (start).",
                options = listOf("started", "has started", "had started", "was starting"),
                correctAnswerIndex = 2,
                explanation = "Cấu trúc 'By the time + S + V2/ed, S + had + V3/ed': Bộ phim đã bắt đầu trước khi chúng tôi đến rạp."
            ),
            GrammarQuestion(
                question = "She went to bed after she _______ (finish) her homework.",
                options = listOf("had finished", "finished", "has finished", "finishes"),
                correctAnswerIndex = 0,
                explanation = "Sau 'after' chỉ hành động xảy ra trước trong quá khứ nên chia ở thì Quá khứ hoàn thành 'had finished'."
            )
        )
    ),
    GrammarTopic(
        id = "future_simple",
        title = "Thì Tương Lai Đơn (Future Simple)",
        description = "Diễn tả quyết định ngay tại thời điểm nói, dự đoán không có căn cứ hoặc lời hứa, đề nghị trong tương lai.",
        level = "Beginner",
        formula = "(+) S + will + V_inf\n(-) S + will not (won't) + V_inf\n(?) Will + S + V_inf?",
        usage = "• Diễn tả một quyết định nảy sinh ngay tại thời điểm nói (I'm thirsty. I will buy some water).\n• Diễn tả một dự đoán mang tính chủ quan, không có căn cứ rõ ràng (I think it will rain tomorrow).\n• Đưa ra lời hứa, lời yêu cầu, lời đề nghị hoặc lời đe dọa (I promise I won't tell anyone).\n• Dùng trong mệnh đề chính của câu điều kiện loại 1 (If it is sunny, we will go camping).",
        signals = "• Trạng từ chỉ thời gian trong tương lai:\n  - tomorrow (ngày mai), tonight (tối nay).\n  - next + thời gian: next week (tuần tới), next month (tháng tới), next year (năm tới), next Sunday...\n  - in + khoảng thời gian: in 2 minutes (trong 2 phút nữa), in 3 days (trong 3 ngày nữa)...\n  - soon (sớm thôi), someday (một ngày nào đó), in the future (trong tương lai).\n• Động từ hoặc trạng từ chỉ quan điểm/phỏng đoán trong câu:\n  - Động từ: think (nghĩ), believe (tin), suppose (cho là), expect (kỳ vọng), hope (hy vọng), promise (hứa).\n  - Trạng từ: perhaps, maybe, probably (có lẽ), certainly (chắc chắn).",
        examples = listOf(
            "I think our team will win the match tomorrow." to "Tôi nghĩ đội của chúng ta sẽ thắng trận đấu ngày mai (Dấu hiệu: think, tomorrow).",
            "She will travel to Korea next month." to "Cô ấy sẽ đi du lịch Hàn Quốc vào tháng tới (Dấu hiệu: next month).",
            "Don't worry, I will help you with your luggage." to "Đừng lo, tôi sẽ giúp bạn mang hành lý (Quyết định ngay lúc nói)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "I think humans _______ (live) on Mars in the future.",
                options = listOf("live", "lived", "will live", "have lived"),
                correctAnswerIndex = 2,
                explanation = "Dấu hiệu 'I think' và 'in the future' diễn tả dự đoán trong tương lai, chia thì Tương lai đơn 'will live'."
            ),
            GrammarQuestion(
                question = "We _______ (visit) our grandparents next weekend.",
                options = listOf("will visit", "visited", "visits", "have visited"),
                correctAnswerIndex = 0,
                explanation = "Dấu hiệu 'next weekend' (cuối tuần tới) chỉ thời gian trong tương lai, dùng 'will visit'."
            )
        )
    ),
    GrammarTopic(
        id = "near_future",
        title = "Thì Tương Lai Gần (Near Future - Be going to)",
        description = "Diễn tả kế hoạch, dự định đã được sắp xếp từ trước hoặc dự đoán có căn cứ, dẫn chứng cụ thể ở hiện tại.",
        level = "Beginner",
        formula = "(+) S + am/is/are + going to + V_inf\n(-) S + am/is/are + not + going to + V_inf\n(?) Am/Is/Are + S + going to + V_inf?",
        usage = "• Diễn tả một dự định, kế hoạch đã được quyết định trước thời điểm nói (We are going to buy a new house next year).\n• Diễn tả một dự đoán chắc chắn sẽ xảy ra trong tương lai gần dựa trên dấu hiệu, bằng chứng cụ thể ngay trước mắt (Look at those black clouds! It is going to rain).",
        signals = "• Các trạng từ thời gian tương lai giống Tương lai đơn: tomorrow, tonight, next week/month/year, soon...\n• Điểm khác biệt quan trọng để nhận biết:\n  - Trong câu có tình huống/dấu hiệu bằng chứng rõ ràng ở hiện tại (Ví dụ: \"Look at those dark clouds!\", \"Watch out!\", \"She is pregnant...\").\n  - Trong câu nhấn mạnh kế hoạch đã chuẩn bị sẵn (đã mua vé, đã lên lịch, đã tiết kiệm tiền...).",
        examples = listOf(
            "Look at those dark clouds! It is going to rain." to "Nhìn những đám mây đen kìa! Trời sắp mưa rồi (Dự đoán có căn cứ rõ ràng).",
            "I have saved enough money. I am going to buy a motorbike next week." to "Tôi đã tiết kiệm đủ tiền. Tôi dự định mua xe máy vào tuần tới (Kế hoạch từ trước)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "Look at that car! It is driving too fast. It _______ (crash)!",
                options = listOf("crashes", "is going to crash", "crashed", "has crashed"),
                correctAnswerIndex = 1,
                explanation = "Có dấu hiệu bằng chứng trực tiếp trước mắt ('Look at that car! It is driving too fast'), nên dùng 'is going to crash'."
            ),
            GrammarQuestion(
                question = "Why did you buy so much paint? — I _______ (paint) my room tomorrow.",
                options = listOf("will paint", "am going to paint", "painted", "paint"),
                correctAnswerIndex = 1,
                explanation = "Người nói đã mua sẵn sơn từ trước (có kế hoạch/dự định trước lúc nói), nên dùng 'am going to paint'."
            )
        )
    ),
    GrammarTopic(
        id = "passive_voice",
        title = "Thể Bị Động (Passive Voice)",
        description = "Cấu trúc nhấn mạnh vào đối tượng chịu tác động của hành động. Bao gồm quy tắc 4 bước chuyển đổi và công thức bị động của các thì & động từ khuyết thiếu.",
        level = "Intermediate",
        formula = "Công thức tổng quát:\nChủ động (Active):   S + V + O\n                     │   │   │\n                     ▼   ▼   ▼\nBị động (Passive):   S + be + V3/V-ed (+ by + O)\n\n(Trong đó: 'be' chia theo đúng Thì của động từ V ở câu chủ động và hòa hợp với Chủ ngữ mới; V3/V-ed là Quá khứ phân từ).",
        usage = "• Dùng khi muốn nhấn mạnh vào đối tượng hoặc sự vật chịu tác động của hành động hơn là người thực hiện.\n• Dùng khi không biết rõ ai là người thực hiện hành động, hoặc người thực hiện không quan trọng/quá hiển nhiên (someone, people, they...).\n• Dùng trong văn viết học thuật, báo cáo khoa học, tin tức để tăng tính khách quan và trang trọng.",
        signals = "• Trong câu có cụm giới từ \"by + tân ngữ\" (by my mother, by Alexander Graham Bell, by the police...).\n• Chủ ngữ đứng đầu câu là sự vật, sự việc không thể tự thực hiện hành động của ngoại động từ (Ví dụ: The letter..., This house..., The road..., The rules...).\n• Các trạng từ chỉ thời gian của từng thì kết hợp với chủ ngữ chịu tác động.",
        detailedSections = listOf(
            GrammarSection(
                title = "🔄 I. Các bước chuyển từ câu Chủ động sang câu Bị động",
                content = "Để chuyển một câu từ Chủ động (Active) sang Bị động (Passive), bạn thực hiện lần lượt theo 4 bước chuẩn sau:\n\n" +
                    "• Bước 1: Xác định 3 thành phần chính trong câu chủ động: Chủ ngữ (S), Động từ (V - kèm Thì của nó) và Tân ngữ (O).\n" +
                    "• Bước 2: Đưa Tân ngữ (O) của câu chủ động lên đầu câu làm Chủ ngữ mới (S mới) của câu bị động.\n" +
                    "• Bước 3: Biến đổi động từ chính thành dạng \"be + V3/V-ed\". Động từ \"be\" phải chia theo đúng Thì của câu chủ động và chia số ít/số nhiều theo Chủ ngữ mới.\n" +
                    "• Bước 4: Chuyển Chủ ngữ (S) ban đầu thành \"by + Tân ngữ mới (O mới)\" đặt sau động từ.\n\n" +
                    "📌 Quy tắc quan trọng cần nhớ:\n" +
                    "1. Vị trí trạng từ: [Nơi chốn] + by O + [Thời gian]\n" +
                    "   (Trạng từ chỉ nơi chốn đứng TRƯỚC \"by O\", trạng từ chỉ thời gian đứng SAU \"by O\").\n" +
                    "2. Lược bỏ \"by O\": Bỏ \"by people, by someone, by somebody, by anyone, by they/them\" vì chủ thể chung chung không xác định. Nếu là đại từ bất định phủ định (no one, nobody, nothing) thì phải đổi câu bị động sang thể phủ định.\n" +
                    "3. Bảng đổi Đại từ nhân xưng:\n" +
                    "   I ⇄ me  |  We ⇄ us  |  You ⇄ you  |  He ⇄ him  |  She ⇄ her  |  It ⇄ it  |  They ⇄ them",
                formula = "S(chủ động) + V(chia theo thì) + O(tân ngữ)\n➔ S(mới = O cũ) + be(chia theo thì) + V3/V-ed + (Nơi chốn) + (by O mới) + (Thời gian)",
                examples = listOf(
                    "Ví dụ 1 (Phân tích 4 bước): Active: The chef prepares the meal every day. ➔ Passive: The meal is prepared by the chef every day." to "B1: S = The chef, V = prepares (HTĐ), O = the meal | B2: Đưa 'The meal' làm S mới | B3: HTĐ số ít ➔ 'is prepared' | B4: Thêm 'by the chef' trước 'every day' (Bữa ăn được chuẩn bị bởi đầu bếp mỗi ngày).",
                    "Ví dụ 2 (Đổi đại từ + Nơi chốn & Thời gian): Active: She bought a laptop at this store yesterday. ➔ Passive: A laptop was bought at this store by her yesterday." to "Chú ý: 'at this store' (nơi chốn) đứng trước 'by her', còn 'yesterday' (thời gian) đứng cuối câu (Một chiếc laptop đã được cô ấy mua ở cửa hàng này hôm qua)."
                )
            ),
            GrammarSection(
                title = "📌 1. Thể bị động với Thì Hiện tại đơn (Present Simple Passive)",
                content = "Dùng khi hành động bị động diễn ra thường xuyên, theo thói quen, lịch trình hoặc sự thật hiển nhiên ở hiện tại.",
                formula = "• Chủ động: S + V(s/es) + O\n• Bị động (+): S + am / is / are + V3/V-ed (+ by O)\n• Bị động (-): S + am / is / are + not + V3/V-ed (+ by O)\n• Bị động (?): Am / Is / Are + S + V3/V-ed (+ by O)?",
                examples = listOf(
                    "Active: My mother waters these flowers every morning. ➔ Passive: These flowers are watered by my mother every morning." to "Những bông hoa này được mẹ tôi tưới vào mỗi buổi sáng.",
                    "Active: People speak English all over the world. ➔ Passive: English is spoken all over the world." to "Tiếng Anh được nói trên toàn thế giới (Lược bỏ 'by people').",
                    "Active: Does he clean the room every day? ➔ Passive: Is the room cleaned by him every day?" to "Căn phòng có được anh ấy dọn dẹp mỗi ngày không?"
                )
            ),
            GrammarSection(
                title = "📌 2. Thể bị động với Thì Quá khứ đơn (Past Simple Passive)",
                content = "Dùng khi đối tượng chịu tác động của một hành động đã xảy ra và kết thúc hoàn toàn trong quá khứ.",
                formula = "• Chủ động: S + V2/V-ed + O\n• Bị động (+): S + was / were + V3/V-ed (+ by O)\n• Bị động (-): S + was / were + not (wasn't/weren't) + V3/V-ed (+ by O)\n• Bị động (?): Was / Were + S + V3/V-ed (+ by O)?",
                examples = listOf(
                    "Active: Alexander Graham Bell invented the telephone in 1876. ➔ Passive: The telephone was invented by Alexander Graham Bell in 1876." to "Điện thoại được phát minh bởi Alexander Graham Bell vào năm 1876.",
                    "Active: Somebody stole my bicycle yesterday. ➔ Passive: My bicycle was stolen yesterday." to "Chiếc xe đạp của tôi đã bị đánh cắp ngày hôm qua (Lược bỏ 'by somebody').",
                    "Active: Shakespeare wrote Hamlet. ➔ Passive: Hamlet was written by Shakespeare." to "Vở kịch Hamlet được viết bởi đại văn hào Shakespeare."
                )
            ),
            GrammarSection(
                title = "📌 3. Thể bị động với Thì Hiện tại hoàn thành (Present Perfect Passive)",
                content = "Dùng khi hành động tác động lên đối tượng đã bắt đầu trong quá khứ, vừa mới hoàn tất hoặc kết quả vẫn còn lưu lại ở hiện tại.",
                formula = "• Chủ động: S + have / has + V3/V-ed + O\n• Bị động (+): S + have / has + been + V3/V-ed (+ by O)\n• Bị động (-): S + have / has + not + been + V3/V-ed (+ by O)\n• Bị động (?): Have / Has + S + been + V3/V-ed (+ by O)?",
                examples = listOf(
                    "Active: The company has just launched a new smartphone. ➔ Passive: A new smartphone has just been launched by the company." to "Một mẫu điện thoại thông minh mới vừa được công ty ra mắt.",
                    "Active: They have cancelled all flights because of the storm. ➔ Passive: All flights have been cancelled because of the storm." to "Tất cả các chuyến bay đã bị hủy vì cơn bão.",
                    "Active: Have they sent the invitations yet? ➔ Passive: Have the invitations been sent yet?" to "Những tấm thiệp mời đã được gửi đi chưa?"
                )
            ),
            GrammarSection(
                title = "📌 4. Thể bị động với Thì Tương lai đơn (Future Simple Passive)",
                content = "Dùng khi hành động tác động lên đối tượng sẽ diễn ra trong tương lai.",
                formula = "• Chủ động: S + will + V_inf + O\n• Bị động (+): S + will + be + V3/V-ed (+ by O)\n• Bị động (-): S + will not (won't) + be + V3/V-ed (+ by O)\n• Bị động (?): Will + S + be + V3/V-ed (+ by O)?",
                examples = listOf(
                    "Active: The director will sign the contract tomorrow. ➔ Passive: The contract will be signed by the director tomorrow." to "Bản hợp đồng sẽ được giám đốc ký vào ngày mai.",
                    "Active: They will announce the exam results next week. ➔ Passive: The exam results will be announced next week." to "Kết quả kỳ thi sẽ được công bố vào tuần tới.",
                    "Active: Will they hold the meeting online? ➔ Passive: Will the meeting be held online?" to "Cuộc họp sẽ được tổ chức trực tuyến chứ?"
                )
            ),
            GrammarSection(
                title = "📌 5. Thể bị động với Động từ khuyết thiếu (Modal Verbs Passive)",
                content = "Áp dụng cho các động từ khuyết thiếu (Modal Verbs) như: can, could, may, might, must, should, ought to, have to, used to, need...",
                formula = "• Hiện tại/Tương lai:\n  Chủ động: S + Modal Verb + V_inf + O\n  ➔ Bị động: S + Modal Verb + be + V3/V-ed (+ by O)\n\n• Quá khứ (Modal Perfect):\n  Chủ động: S + Modal Verb + have + V3/V-ed + O\n  ➔ Bị động: S + Modal Verb + have been + V3/V-ed (+ by O)",
                examples = listOf(
                    "Active: You must finish this report before 5 PM. ➔ Passive: This report must be finished before 5 PM." to "Bản báo cáo này phải được hoàn thành trước 5 giờ chiều.",
                    "Active: Students should obey the school rules. ➔ Passive: The school rules should be obeyed by students." to "Nội quy nhà trường nên được học sinh tuân thủ.",
                    "Active: We can solve this problem easily. ➔ Passive: This problem can be solved easily." to "Vấn đề này có thể được giải quyết một cách dễ dàng.",
                    "Active: You have to wear a helmet on the motorbike. ➔ Passive: A helmet has to be worn on the motorbike." to "Mũ bảo hiểm phải được đội khi đi xe máy."
                )
            ),
            GrammarSection(
                title = "📌 6. Thể bị động với các Thì Tiếp diễn, Quá khứ hoàn thành & Tương lai gần (...Mở rộng)",
                content = "Ngoài 5 dạng trọng tâm trên, dưới đây là công thức tổng hợp các thì còn lại thường gặp trong đề thi:",
                formula = "• Hiện tại tiếp diễn (Present Continuous):\n  S + am/is/are + V-ing + O  ➔  S + am/is/are + BEING + V3/V-ed (+ by O)\n\n" +
                    "• Quá khứ tiếp diễn (Past Continuous):\n  S + was/were + V-ing + O   ➔  S + was/were + BEING + V3/V-ed (+ by O)\n\n" +
                    "• Quá khứ hoàn thành (Past Perfect):\n  S + had + V3/V-ed + O      ➔  S + had + BEEN + V3/V-ed (+ by O)\n\n" +
                    "• Tương lai gần (Be going to):\n  S + am/is/are going to + V_inf + O  ➔  S + am/is/are going to + BE + V3/V-ed (+ by O)",
                examples = listOf(
                    "HT tiếp diễn: Workers are repairing the bridge now. ➔ The bridge is being repaired by workers now." to "Cây cầu đang được các công nhân sửa chữa ngay lúc này.",
                    "QK tiếp diễn: He was washing the car at 4 PM yesterday. ➔ The car was being washed at 4 PM yesterday." to "Chiếc ô tô đang được rửa vào lúc 4 giờ chiều hôm qua.",
                    "QK hoàn thành: They had prepared dinner before we came. ➔ Dinner had been prepared before we came." to "Bữa tối đã được chuẩn bị xong trước khi chúng tôi đến.",
                    "Tương lai gần: We are going to build a new library. ➔ A new library is going to be built." to "Một thư viện mới sắp được xây dựng."
                )
            )
        ),
        examples = listOf(
            "This room is cleaned every day." to "Căn phòng này được dọn dẹp mỗi ngày (Bị động Hiện tại đơn).",
            "The telephone was invented by Alexander Graham Bell." to "Điện thoại được phát minh bởi Alexander Graham Bell (Bị động Quá khứ đơn).",
            "My bicycle has been stolen!" to "Chiếc xe đạp của tôi đã bị trộm mất rồi! (Bị động Hiện tại hoàn thành).",
            "The contract will be signed tomorrow." to "Bản hợp đồng sẽ được ký vào ngày mai (Bị động Tương lai đơn).",
            "Traffic rules must be obeyed by everyone." to "Luật giao thông phải được mọi người tuân thủ (Bị động Động từ khuyết thiếu)."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "English _______ (speak) all over the world.",
                options = listOf("speaks", "is spoken", "was spoken", "speaking"),
                correctAnswerIndex = 1,
                explanation = "Tiếng Anh không tự nói được mà phải được nói (bị động). Ở hiện tại đơn bị động, ta dùng 'am/is/are + V3', do đó 'is spoken' là đáp án đúng."
            ),
            GrammarQuestion(
                question = "The package _______ (deliver) yesterday.",
                options = listOf("was delivered", "delivered", "is delivered", "has delivered"),
                correctAnswerIndex = 0,
                explanation = "Câu bị động ở thì quá khứ đơn (có từ 'yesterday') dùng cấu trúc 'was/were + V3/ed'. 'The package' là số ít nên dùng 'was delivered'."
            ),
            GrammarQuestion(
                question = "Three new schools _______ (build) in this city since 2022.",
                options = listOf("built", "were built", "have been built", "will be built"),
                correctAnswerIndex = 2,
                explanation = "Dấu hiệu 'since 2022' là thì Hiện tại hoàn thành. Chủ ngữ 'Three new schools' là vật chịu tác động (số nhiều) nên dùng bị động HTHT: 'have been built'."
            ),
            GrammarQuestion(
                question = "The final decision _______ (make) by the manager tomorrow.",
                options = listOf("will make", "is made", "will be made", "was made"),
                correctAnswerIndex = 2,
                explanation = "Dấu hiệu 'tomorrow' (Tương lai đơn) + 'by the manager' (Bị động) ➔ công thức 'will + be + V3/ed' = 'will be made'."
            ),
            GrammarQuestion(
                question = "This medicine must _______ (keep) out of reach of children.",
                options = listOf("keep", "be kept", "kept", "being kept"),
                correctAnswerIndex = 1,
                explanation = "Bị động với động từ khuyết thiếu 'must': Modal Verb + be + V3/ed ➔ 'must be kept' (Thuốc này phải được để xa tầm tay trẻ em)."
            )
        )
    ),
    GrammarTopic(
        id = "relative_clauses",
        title = "Mệnh Đề Quan Hệ (Relative Clauses)",
        description = "Mệnh đề bổ trợ thông tin cho danh từ đứng trước bằng các đại từ quan hệ Who, Whom, Which, That, Whose.",
        level = "Advanced",
        formula = "N (người) + WHO / WHOM / WHOSE + S + V\nN (vật) + WHICH / THAT + S + V\nN (nơi chốn/thời gian/lý do) + WHERE / WHEN / WHY + S + V",
        usage = "• WHO: thay thế cho danh từ chỉ người đóng vai trò chủ ngữ.\n• WHOM: thay thế cho danh từ chỉ người đóng vai trò tân ngữ.\n• WHICH: thay thế cho danh từ chỉ vật, sự việc.\n• THAT: thay thế cho cả người lẫn vật trong mệnh đề quan hệ xác định (không dùng sau dấu phẩy hoặc giới từ).\n• WHOSE: chỉ sự sở hữu của người hoặc vật (Whose + N).",
        signals = "• Phía trước chỗ trống là danh từ chỉ người (the man, the woman, the student...) hoặc chỉ vật (the book, the house, the car...).\n• Nếu có dấu phẩy (,) ngăn cách mệnh đề chính và mệnh đề phụ (Mệnh đề quan hệ không xác định) ➔ KHÔNG được dùng 'THAT'.\n• Nếu phía sau chỗ trống là một Danh từ thuộc sở hữu của danh từ phía trước ➔ dùng 'WHOSE'.",
        examples = listOf(
            "The man who called you yesterday is my uncle." to "Người đàn ông gọi cho bạn hôm qua là chú của tôi.",
            "The book which you lent me is very interesting." to "Cuốn sách bạn cho tôi mượn rất thú vị.",
            "She is the girl whose dog was lost." to "Cô ấy là cô gái có chú chó bị thất lạc."
        ),
        quiz = listOf(
            GrammarQuestion(
                question = "The woman _______ lives next door is a doctor.",
                options = listOf("whom", "which", "who", "whose"),
                correctAnswerIndex = 2,
                explanation = "Đại từ quan hệ bổ nghĩa cho danh từ chỉ người 'The woman' làm chủ ngữ trong mệnh đề quan hệ, do đó ta dùng 'who'."
            ),
            GrammarQuestion(
                question = "The car _______ he bought is very expensive.",
                options = listOf("who", "which", "whose", "whom"),
                correctAnswerIndex = 1,
                explanation = "Đại từ quan hệ bổ nghĩa cho danh từ chỉ vật 'The car' nên ta dùng 'which'."
            )
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarScreen(wordViewModel: WordViewModel) {
    val completedTopics by wordViewModel.completedGrammarTopics.collectAsStateWithLifecycle()
    val isChecking by wordViewModel.isGrammarChecking.collectAsStateWithLifecycle()
    val checkResult by wordViewModel.grammarCheckResult.collectAsStateWithLifecycle()
    val userApiKey by wordViewModel.userGeminiApiKey.collectAsStateWithLifecycle()
    val customGrammarTopics by wordViewModel.customGrammarTopics.collectAsStateWithLifecycle()
    val isGeneratingGrammar by wordViewModel.isGeneratingGrammar.collectAsStateWithLifecycle()
    val grammarGenerationError by wordViewModel.grammarGenerationError.collectAsStateWithLifecycle()

    var activeSubTab by remember { mutableStateOf("theory") } // "theory" or "ai_checker"
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var selectedDetailTopic by remember { mutableStateOf<GrammarTopic?>(null) }
    var showAddGrammarDialog by remember { mutableStateOf(false) }
    
    // For AI Grammar checker input
    var userInputSentence by remember { mutableStateOf("") }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = if (activeSubTab == "irregular_verbs") 8.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (activeSubTab == "irregular_verbs") 8.dp else 16.dp)
    ) {
        if (activeSubTab != "irregular_verbs") {
            // Screen Header
            Text(
                text = "Ngữ pháp tiếng Anh 📝",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black
            )
        }

        // Tab selection (Pill style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple("theory", "📚 Lý thuyết", 0.82f),
                Triple("irregular_verbs", "⚡ Động từ bất quy tắc", 1.48f),
                Triple("ai_checker", "🤖 AI Sửa lỗi", 0.86f)
            ).forEach { (tab, label, tabWeight) ->
                val isSelected = activeSubTab == tab
                Box(
                    modifier = Modifier
                        .weight(tabWeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { activeSubTab = tab }
                        .padding(vertical = if (activeSubTab == "irregular_verbs") 7.dp else 10.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Contents based on active sub tab
        if (activeSubTab == "theory") {
            // SEARCH BAR AND ADD BUTTON
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Tìm kiếm bằng tiếng Anh hoặc tiếng Việt...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.text.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = TextFieldValue("") }) {
                                Icon(Icons.Default.Clear, contentDescription = null)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Button(
                    onClick = { showAddGrammarDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Thêm ➕", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // LIST OF TOPICS
            val filteredTopics = remember(searchQuery.text, customGrammarTopics) {
                val queryText = searchQuery.text
                (defaultGrammarTopics + customGrammarTopics).filter { topic ->
                    queryText.isBlank() || 
                    topic.title.contains(queryText, ignoreCase = true) || 
                    topic.description.contains(queryText, ignoreCase = true) ||
                    topic.signals.contains(queryText, ignoreCase = true) ||
                    topic.detailedSections.any {
                        it.title.contains(queryText, ignoreCase = true) ||
                        it.content.contains(queryText, ignoreCase = true) ||
                        it.formula.contains(queryText, ignoreCase = true)
                    }
                }
            }

            if (filteredTopics.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Không tìm thấy chủ đề phù hợp 📭", 
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        
                        if (searchQuery.text.isNotBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Học chủ đề \"${searchQuery.text}\" cùng AI 🤖",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Chủ đề này chưa có sẵn trong kho học liệu gốc, nhưng bạn có thể yêu cầu AI biên soạn riêng một bài học chi tiết kèm ví dụ, công thức và bài tập trắc nghiệm cho bạn ngay lập tức!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    
                                    if (isGeneratingGrammar) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Đang biên soạn bài giảng ngữ pháp... (Có thể mất đến 30 giây)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        grammarGenerationError?.let { err ->
                                            Text(
                                                text = "Lỗi: $err",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                        
                                        Button(
                                            onClick = {
                                                wordViewModel.generateCustomGrammarTopic(searchQuery.text) { topic ->
                                                    selectedDetailTopic = topic
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                        ) {
                                            Text("Biên soạn bài học bằng AI ✨", fontWeight = FontWeight.Bold)
                                        }
                                    }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredTopics) { topic ->
                        val isCompleted = completedTopics.contains(topic.id)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDetailTopic = topic },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Badge(containerColor = when (topic.level) {
                                            "Beginner" -> MaterialTheme.colorScheme.primaryContainer
                                            "Intermediate" -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> MaterialTheme.colorScheme.tertiaryContainer
                                        }) {
                                            Text(
                                                text = topic.level,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }

                                        if (topic.detailedSections.isNotEmpty()) {
                                            Badge(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                                                Text(
                                                    text = "Chuyên sâu ✨",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        if (isCompleted) {
                                            Badge(containerColor = Color(0xFFE8F5E9)) {
                                                Text(
                                                    text = "Đã học ✅",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF2E7D32),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { wordViewModel.toggleGrammarTopicCompleted(topic.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Text(if (isCompleted) "💚" else "🤍", fontSize = 16.sp)
                                    }
                                }

                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Text(
                                    text = topic.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (topic.signals.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "🔍 Dấu hiệu nhận biết:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = topic.signals.replace("\n", " "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { selectedDetailTopic = topic }) {
                                        Text("Học ngay 📖 ➡️", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (activeSubTab == "irregular_verbs") {
            // ĐỘNG TỪ BẤT QUY TẮC TAB
            IrregularVerbsContent(
                wordViewModel = wordViewModel,
                modifier = Modifier.weight(1f)
            )
        } else {
            // AI GRAMMAR CHECKER TAB
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Trợ lý sửa lỗi ngữ pháp AI 🤖",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Nhập hoặc dán câu tiếng Anh cần kiểm tra lỗi ngữ pháp, chính tả hay cách hành văn bên dưới. Trí tuệ nhân tạo Gemini sẽ ngay lập tức phát hiện lỗi sai, đưa ra cách sửa và giải thích chi tiết cho bạn!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                item {
                    OutlinedTextField(
                        value = userInputSentence,
                        onValueChange = { userInputSentence = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("grammar_check_input"),
                        placeholder = { Text("Nhập câu ví dụ: She don't like playing games...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    // Predefined error sentences for quick testing
                    Text("Câu lỗi sai mẫu (Click để thử nhanh):", style = MaterialTheme.typography.labelSmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "He go to school yesterday." to "Quá khứ",
                            "I has lived here since 3 years." to "Hoàn thành",
                            "She don't likes apples." to "Ngôi thứ 3"
                        ).forEach { (sentence, tag) ->
                            AssistChip(
                                onClick = { userInputSentence = sentence },
                                label = { Text("$tag: \"$sentence\"") }
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { 
                                if (userInputSentence.isNotBlank()) {
                                    wordViewModel.checkGrammar(userInputSentence.trim())
                                } else {
                                    Toast.makeText(context, "Vui lòng nhập câu cần kiểm tra!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = userInputSentence.isNotBlank() && !isChecking,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isChecking) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                    Text("AI đang kiểm tra...", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text("Kiểm tra ngữ pháp 🔍", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (checkResult.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { 
                                    wordViewModel.clearGrammarCheckResult()
                                    userInputSentence = ""
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Xóa 🧹")
                            }
                        }
                    }
                }

                if (checkResult.isNotEmpty()) {
                    item {
                        if (checkResult == "API_KEY_MISSING") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("⚠️ Yêu cầu cấu hình API Key", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                    Text(
                                        text = "Bạn cần lưu API Key Gemini cá nhân trong tab Cài đặt để sử dụng tính năng Sửa lỗi ngữ pháp thông minh hoàn toàn miễn phí.",
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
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
                                        Text("📝 Kết quả phân tích từ AI", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                        IconButton(onClick = {
                                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("grammar_analysis", checkResult)
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(context, "Đã sao chép phân tích!", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Text("📋", fontSize = 16.sp)
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))

                                    // Display checkResult
                                    Text(
                                        text = checkResult,
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ADD CUSTOM GRAMMAR TOPIC DIALOG (AI-GENERATED)
    if (showAddGrammarDialog) {
        var topicInputName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { 
                if (!isGeneratingGrammar) {
                    showAddGrammarDialog = false 
                }
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Học ngữ pháp mới cùng AI 🤖", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Nhập chủ đề ngữ pháp tiếng Anh bất kỳ mà bạn muốn học (Ví dụ: 'Thì quá khứ hoàn thành tiếp diễn', 'Câu điều kiện hỗn hợp', 'Danh từ đếm được và không đếm được').\n\nTrí tuệ nhân tạo Gemini sẽ ngay lập tức biên soạn bài giảng chi tiết gồm lý thuyết, công thức, cách dùng cụ thể kèm các ví dụ thực tế có dịch nghĩa, và cả bộ câu hỏi trắc nghiệm tương tác giúp bạn ôn tập và khắc sâu kiến thức ngay lập tức!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    OutlinedTextField(
                        value = topicInputName,
                        onValueChange = { topicInputName = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Nhập chủ đề bạn muốn học...") },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        enabled = !isGeneratingGrammar
                    )
                    
                    if (isGeneratingGrammar) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Text(
                                text = "AI đang biên soạn bài học chi tiết... (Có thể mất đến 30 giây)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        grammarGenerationError?.let { err ->
                            Text(
                                text = "⚠️ Lỗi: $err",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (topicInputName.isNotBlank() && !isGeneratingGrammar) {
                            wordViewModel.generateCustomGrammarTopic(topicInputName) { topic ->
                                selectedDetailTopic = topic
                                showAddGrammarDialog = false
                            }
                        }
                    },
                    enabled = topicInputName.isNotBlank() && !isGeneratingGrammar,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Tạo bài học ✨", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (!isGeneratingGrammar) {
                    TextButton(onClick = { showAddGrammarDialog = false }) {
                        Text("Hủy")
                    }
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    // GRAMMAR TOPIC DETAIL DIALOG (INCLUDES INTERACTIVE QUIZ)
    if (selectedDetailTopic != null) {
        GrammarTopicDetailDialog(
            topic = selectedDetailTopic!!,
            wordViewModel = wordViewModel,
            completedTopics = completedTopics,
            onDismiss = { selectedDetailTopic = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarTopicDetailDialog(
    topic: GrammarTopic,
    wordViewModel: WordViewModel,
    completedTopics: Set<String>,
    onDismiss: () -> Unit
) {
    val isCompleted = completedTopics.contains(topic.id)
    val scrollState = rememberScrollState()

    // Quiz states
    var isQuizMode by remember { mutableStateOf(false) }
    var currentQuestionIndex by remember { mutableStateOf(0) }
    var selectedOptionIndex by remember { mutableStateOf(-1) }
    var showQuizExplanation by remember { mutableStateOf(false) }
    var quizScore by remember { mutableStateOf(0) }
    var quizFinished by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isQuizMode) "✏️ Luyện tập Quiz" else "📚 Học Lý thuyết",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalDivider()

                Spacer(modifier = Modifier.height(10.dp))

                if (!isQuizMode) {
                    // THEORY CONTENT VIEW
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Formula box
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("📋 CÔNG THỨC (FORMULA)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = topic.formula,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Usage section
                        Column {
                            Text("💡 CÁCH DÙNG (USAGE)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = topic.usage,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Signals / Recognition section
                        if (topic.signals.isNotBlank()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "🔍 DẤU HIỆU NHẬN BIẾT (SIGNALS)",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = topic.signals,
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 21.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Detailed subsections (e.g., Passive Voice conversion steps & formulas by tense/modal verb)
                        if (topic.detailedSections.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "📖 CHI TIẾT CÁC BƯỚC & CÔNG THỨC TỪNG DẠNG",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                topic.detailedSections.forEach { section ->
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = section.title,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )

                                            if (section.content.isNotBlank()) {
                                                Text(
                                                    text = section.content,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    lineHeight = 19.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            if (section.formula.isNotBlank()) {
                                                Card(
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                                    ),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Text(
                                                            text = "📐 Công thức:",
                                                            fontWeight = FontWeight.Bold,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = section.formula,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                                            ),
                                                            lineHeight = 18.sp,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }

                                            if (section.examples.isNotEmpty()) {
                                                Text(
                                                    text = "✨ Ví dụ minh họa:",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                section.examples.forEach { (eng, vie) ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                MaterialTheme.colorScheme.surface,
                                                                RoundedCornerShape(8.dp)
                                                            )
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                                RoundedCornerShape(8.dp)
                                                            )
                                                            .padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Text(
                                                                text = eng,
                                                                fontWeight = FontWeight.Bold,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                            Text(
                                                                text = vie,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }

                                                        IconButton(
                                                            onClick = {
                                                                val cleanSpeech = eng
                                                                    .replace(Regex("^Ví dụ \\d+ \\([^)]*\\):\\s*"), "")
                                                                    .replace(Regex("^(HT tiếp diễn|QK tiếp diễn|QK hoàn thành|Tương lai gần):\\s*"), "")
                                                                    .replace("Active:", "")
                                                                    .replace("Passive:", "")
                                                                    .replace("➔", ". ")
                                                                    .trim()
                                                                wordViewModel.speak(cleanSpeech)
                                                            },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Text("🔊", fontSize = 15.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Examples list with sound play buttons
                        Column {
                            Text("🌟 VÍ DỤ MINH HỌA (EXAMPLES)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(6.dp))
                            topic.examples.forEach { (eng, vie) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(eng, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(vie, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    IconButton(
                                        onClick = { wordViewModel.speak(eng) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Text("🔊", fontSize = 16.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Learning complete toggler row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Đánh dấu hoàn thành bài học", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = isCompleted,
                                onCheckedChange = { wordViewModel.toggleGrammarTopicCompleted(topic.id) }
                            )
                        }
                    }

                    // Bottom action row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Đóng")
                        }

                        Button(
                            onClick = { 
                                isQuizMode = true
                                currentQuestionIndex = 0
                                selectedOptionIndex = -1
                                showQuizExplanation = false
                                quizScore = 0
                                quizFinished = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Làm Quiz ✏️", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // QUIZ MODE VIEW
                    Column(
                        modifier = Modifier
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (!quizFinished) {
                            val currentQuestion = topic.quiz[currentQuestionIndex]

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Câu ${currentQuestionIndex + 1}/${topic.quiz.size}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Điểm: $quizScore",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }

                            LinearProgressIndicator(
                                progress = (currentQuestionIndex.toFloat() / topic.quiz.size),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )

                            Text(
                                text = currentQuestion.question,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )

                            // Quiz options
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                currentQuestion.options.forEachIndexed { index, option ->
                                    val isSelected = selectedOptionIndex == index
                                    val isCorrect = currentQuestion.correctAnswerIndex == index

                                    val optionColor = when {
                                        showQuizExplanation && isCorrect -> Color(0xFFC8E6C9) // Green for correct answer
                                        showQuizExplanation && isSelected && !isCorrect -> Color(0xFFFFCDD2) // Red for selected wrong answer
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }

                                    val borderColor = when {
                                        showQuizExplanation && isCorrect -> Color(0xFF4CAF50)
                                        showQuizExplanation && isSelected && !isCorrect -> Color(0xFFF44336)
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(optionColor)
                                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                            .clickable(enabled = !showQuizExplanation) {
                                                selectedOptionIndex = index
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )

                                        if (showQuizExplanation) {
                                            if (isCorrect) {
                                                Text("✅", fontSize = 16.sp)
                                            } else if (isSelected) {
                                                Text("❌", fontSize = 16.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            if (selectedOptionIndex != -1 && !showQuizExplanation) {
                                Button(
                                    onClick = {
                                        showQuizExplanation = true
                                        if (selectedOptionIndex == currentQuestion.correctAnswerIndex) {
                                            quizScore += 1
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Kiểm tra đáp án")
                                }
                            }

                            if (showQuizExplanation) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("💡 GIẢI THÍCH (EXPLANATION):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(currentQuestion.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = {
                                            if (currentQuestionIndex + 1 < topic.quiz.size) {
                                                currentQuestionIndex += 1
                                                selectedOptionIndex = -1
                                                showQuizExplanation = false
                                            } else {
                                                quizFinished = true
                                                // Award some XP/Coins if they score high!
                                                if (quizScore == topic.quiz.size && !isCompleted) {
                                                    wordViewModel.toggleGrammarTopicCompleted(topic.id)
                                                }
                                            }
                                        }
                                    ) {
                                        Text(if (currentQuestionIndex + 1 < topic.quiz.size) "Câu tiếp theo ➡️" else "Xem kết quả 🏁")
                                    }
                                }
                            }
                        } else {
                            // QUIZ FINISHED VIEW
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 30.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("🎉 Hoàn thành Quiz! 🎉", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Số câu trả lời đúng:", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "$quizScore / ${topic.quiz.size}",
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (quizScore == topic.quiz.size) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (quizScore == topic.quiz.size) "Tuyệt vời! Bạn đã đạt điểm tối đa! 🌟" else "Hãy thử lại để đạt kết quả tốt hơn nhé!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(40.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { isQuizMode = false },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Học lý thuyết 📚")
                                    }

                                    Button(
                                        onClick = {
                                            currentQuestionIndex = 0
                                            selectedOptionIndex = -1
                                            showQuizExplanation = false
                                            quizScore = 0
                                            quizFinished = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Làm lại Quiz 🔄")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- STATISTICS SCREEN ---
@Composable
fun StatsScreen(wordViewModel: WordViewModel) {
    val words by wordViewModel.allWords.collectAsStateWithLifecycle()
    val profile by wordViewModel.userProfile.collectAsStateWithLifecycle()

    val total = words.size
    val learned = words.count { it.learnedStatus == "MASTERED" }
    val learning = words.count { it.learnedStatus == "LEARNING" || it.learnedStatus == "REVIEW" }
    val newWords = words.count { it.learnedStatus == "NEW" }

    // Grouping by topics
    val topicsCount = words.groupBy { it.topic }
        .mapValues { entry -> entry.value.size }
        .toList()
        .sortedByDescending { it.second }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Thống kê học tập", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)

        // General counters cards row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tổng số từ", style = MaterialTheme.typography.labelSmall)
                    Text("$total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            Card(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Đã thuộc lòng", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                    Text("$learned", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                }
            }
            Card(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Đang luyện", style = MaterialTheme.typography.labelSmall)
                    Text("$learning", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Streak & XP High Density panel
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🔥", fontSize = 36.sp)
                    Column {
                        Text("Chuỗi ngày học liên tục", fontWeight = FontWeight.Bold)
                        Text("Tiến độ đều đặn mỗi ngày", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("${profile.streak} Ngày", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            }
        }

        // Topics progression charts bars
        Text("Tiến độ theo Chủ đề", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        
        if (topicsCount.isEmpty()) {
            Text("Không có dữ liệu chủ đề.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
        } else {
            topicsCount.take(5).forEach { (topic, count) ->
                // Calculate percentage of total
                val percent = if (total > 0) count.toFloat() / total else 0f
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(topic, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("$count từ", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { percent },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

// --- IMPORT & EXPORT TXT / WORD / EXCEL SCREEN ---
fun downloadCsvTemplateToDownloads(
    context: android.content.Context,
    format: String = com.example.utils.VocabFileHelper.FORMAT_TXT,
    shareFile: Boolean = false
) {
    com.example.utils.VocabFileHelper.downloadSampleFile(
        context = context,
        format = format,
        shareFile = shareFile
    )
}

@Composable
fun ImportScreen(wordViewModel: WordViewModel, modifier: Modifier = Modifier) {
    var textInput by remember { mutableStateOf("") }
    var importResultState by remember { mutableStateOf<ImportResult?>(null) }
    var isProcessingFile by remember { mutableStateOf(false) }
    var selectedSampleFormat by remember { mutableStateOf(com.example.utils.VocabFileHelper.FORMAT_EXCEL) }
    var showExportFormatDialog by remember { mutableStateOf(false) }
    var showSampleFormatDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allWords by wordViewModel.allWords.collectAsStateWithLifecycle()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isProcessingFile = true
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val result = wordViewModel.processImportFromUri(context, uri)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    isProcessingFile = false
                    importResultState = result
                    if (result.errorMsg == null) {
                        Toast.makeText(
                            context,
                            "Nhập file thành công! Thêm ${result.success} từ mới, cập nhật ${result.duplicates} từ trùng.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(context, result.errorMsg, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    val allSupportedMimeTypes = remember {
        arrayOf(
            "text/plain",
            "text/csv",
            "text/comma-separated-values",
            "text/tab-separated-values",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "*/*"
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Action Card for Upload TXT / Word / Excel file & Export
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("📂", fontSize = 28.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Tải file lên & Xuất kho từ vựng",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Hỗ trợ tải lên và xuất file định dạng TXT (.txt), Word (.docx/.doc) và Excel (.xlsx/.xls)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Important Safety Note Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, Color(0xFF4CAF50).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🛡️", fontSize = 18.sp)
                        Text(
                            text = "Lưu ý an toàn: Khi tải file TXT, Word hoặc Excel lên, dữ liệu từ vựng cũ của bạn KHÔNG bị xóa đi. Chỉ những từ trùng lặp mới được cập nhật lại!",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                // Quick format upload buttons (TXT / Word / Excel)
                Text(
                    text = "Chọn tải file từ vựng lên từ thiết bị:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            try {
                                filePickerLauncher.launch(arrayOf("text/plain", "text/csv", "*/*"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Lỗi mở chọn file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_txt_button"),
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isProcessingFile,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text("📄 Up TXT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    FilledTonalButton(
                        onClick = {
                            try {
                                filePickerLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "application/msword",
                                        "*/*"
                                    )
                                )
                            } catch (e: Exception) {
                                Toast.makeText(context, "Lỗi mở chọn file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_word_button"),
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isProcessingFile,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text("📘 Up Word", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    FilledTonalButton(
                        onClick = {
                            try {
                                filePickerLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/vnd.ms-excel",
                                        "text/csv",
                                        "*/*"
                                    )
                                )
                            } catch (e: Exception) {
                                Toast.makeText(context, "Lỗi mở chọn file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_excel_button"),
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isProcessingFile,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text("📊 Up Excel", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Unified Upload File Button
                    Button(
                        onClick = {
                            try {
                                filePickerLauncher.launch(allSupportedMimeTypes)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Không thể mở ứng dụng chọn file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_file_button"),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isProcessingFile,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        if (isProcessingFile) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                Text("Đang đọc...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("📁", fontSize = 15.sp)
                                Text("Tải file (TXT/Word/Excel)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Export & Share File Button with Format Selection
                    Button(
                        onClick = {
                            showExportFormatDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_file_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("📤", fontSize = 15.sp)
                            Text("Xuất kho từ (${allWords.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiary)
                        }
                    }
                }
            }
        }

        // Download / Export Sample Vocabulary File Section (Word, Excel, TXT)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📥", fontSize = 24.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Xuất / Tải File Từ Vựng Mẫu (Word, Excel, TXT)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Chọn định dạng file mẫu (Word .docx, Excel .xlsx hoặc TXT .txt) để tải về máy hoặc chia sẻ.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Format selection chips for Sample File
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sampleFormats = listOf(
                        Triple(com.example.utils.VocabFileHelper.FORMAT_WORD, "📘 Word (.docx)", "Bảng Word"),
                        Triple(com.example.utils.VocabFileHelper.FORMAT_EXCEL, "📊 Excel (.xlsx)", "Bảng tính"),
                        Triple(com.example.utils.VocabFileHelper.FORMAT_TXT, "📄 TXT (.txt)", "Văn bản")
                    )
                    sampleFormats.forEach { (fmtId, fmtLabel, _) ->
                        val isSelected = selectedSampleFormat == fmtId
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSampleFormat = fmtId },
                            label = {
                                Text(
                                    text = fmtLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sample_format_chip_$fmtId")
                        )
                    }
                }

                // One-tap Export Sample Buttons for each format
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            downloadCsvTemplateToDownloads(context, format = selectedSampleFormat, shareFile = false)
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("download_sample_file_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        val fmtName = when (selectedSampleFormat) {
                            com.example.utils.VocabFileHelper.FORMAT_WORD -> "Word (.docx)"
                            com.example.utils.VocabFileHelper.FORMAT_EXCEL -> "Excel (.xlsx)"
                            else -> "TXT (.txt)"
                        }
                        Text("💾 Tải mẫu $fmtName", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    FilledTonalButton(
                        onClick = {
                            downloadCsvTemplateToDownloads(context, format = selectedSampleFormat, shareFile = true)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_sample_file_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("📤 Xuất & Chia sẻ mẫu", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSampleFormatDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🗂️ Tùy chọn xuất mẫu...", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText(
                                "Vocabulary Template",
                                com.example.utils.VocabFileHelper.buildTxtString(com.example.utils.VocabFileHelper.sampleWords)
                            )
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Đã sao chép cấu trúc mẫu vào Clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("📋 Sao chép mẫu", fontSize = 12.sp)
                    }
                }
            }
        }

        // Dialog for choosing Sample File format
        if (showSampleFormatDialog) {
            AlertDialog(
                onDismissRequest = { showSampleFormatDialog = false },
                title = {
                    Text("Xuất file từ vựng mẫu 📥", fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Chọn định dạng file từ vựng mẫu bạn muốn xuất về máy:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                showSampleFormatDialog = false
                                selectedSampleFormat = com.example.utils.VocabFileHelper.FORMAT_WORD
                                downloadCsvTemplateToDownloads(context, com.example.utils.VocabFileHelper.FORMAT_WORD, shareFile = true)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("📘 Xuất file mẫu Word (.docx)", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                showSampleFormatDialog = false
                                selectedSampleFormat = com.example.utils.VocabFileHelper.FORMAT_EXCEL
                                downloadCsvTemplateToDownloads(context, com.example.utils.VocabFileHelper.FORMAT_EXCEL, shareFile = true)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("📊 Xuất file mẫu Excel (.xlsx)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                showSampleFormatDialog = false
                                selectedSampleFormat = com.example.utils.VocabFileHelper.FORMAT_TXT
                                downloadCsvTemplateToDownloads(context, com.example.utils.VocabFileHelper.FORMAT_TXT, shareFile = true)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("📄 Xuất file mẫu Văn bản (.txt)", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showSampleFormatDialog = false }) {
                        Text("Đóng")
                    }
                }
            )
        }

        // Dialog for choosing Full Vocabulary Export format
        if (showExportFormatDialog) {
            AlertDialog(
                onDismissRequest = { showExportFormatDialog = false },
                title = {
                    Text("Xuất kho từ vựng (${allWords.size} từ) 📤", fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Chọn định dạng file bạn muốn xuất và chia sẻ:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                showExportFormatDialog = false
                                wordViewModel.exportAndShareVocabulary(context, com.example.utils.VocabFileHelper.FORMAT_WORD)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("📘 Xuất dạng Word (.docx)", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                showExportFormatDialog = false
                                wordViewModel.exportAndShareVocabulary(context, com.example.utils.VocabFileHelper.FORMAT_EXCEL)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("📊 Xuất dạng Excel (.xlsx)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                showExportFormatDialog = false
                                wordViewModel.exportAndShareVocabulary(context, com.example.utils.VocabFileHelper.FORMAT_TXT)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("📄 Xuất dạng Văn bản (.txt)", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showExportFormatDialog = false }) {
                        Text("Hủy")
                    }
                }
            )
        }

        // Manual text paste area
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hoặc dán trực tiếp danh sách từ vựng vào đây (hỗ trợ trường Từ loại):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Mỗi dòng 1 từ vựng phân tách bằng dấu | hoặc dấu phẩy / chấm phẩy (có trường Từ loại):\napple | (n) Danh từ | /ˈæpəl/ | quả táo | An apple a day | Mỗi ngày một quả táo | Food | A1\nexplore | (v) Động từ | /ɪkˈsplɔːr/ | khám phá | We explore the world | Chúng tôi khám phá thế giới | Travel | B1") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                maxLines = 10,
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = {
                    if (textInput.isNotBlank()) {
                        val result = wordViewModel.importFromCsvText(textInput)
                        importResultState = result
                        if (result.errorMsg == null) {
                            textInput = ""
                            Toast.makeText(context, "Nhập dữ liệu văn bản thành công!", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = textInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Nhập từ văn bản dán 📂", fontWeight = FontWeight.Bold)
            }
        }

        // Display results
        importResultState?.let { res ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Kết quả Import dữ liệu:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text("✅ Thêm mới thành công: ${res.success} từ vựng", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                    Text("🔄 Trùng lặp & đã cập nhật: ${res.duplicates} từ vựng", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    if (res.errors > 0) {
                        Text("❌ Dòng bị lỗi/bỏ qua: ${res.errors} dòng", color = MaterialTheme.colorScheme.error)
                    }
                    Text("🛡️ Toàn bộ các từ vựng cũ khác của bạn đều được giữ nguyên an toàn.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (res.errorMsg != null) {
                        Text("Lỗi: ${res.errorMsg}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- SETTINGS / API CONFIGURATION ---
@Composable
fun SettingsScreen(wordViewModel: WordViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion by wordViewModel.appVersion.collectAsStateWithLifecycle()
    
    val userApiKey by wordViewModel.userGeminiApiKey.collectAsStateWithLifecycle()
    var apiKeyInput by remember(userApiKey) { mutableStateOf(userApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }
    var downloadedSizeText by remember { mutableStateOf("") }
    var latestReleaseInfo by remember { mutableStateOf<com.example.utils.GitHubReleaseInfo?>(null) }
    var updateErrorMsg by remember { mutableStateOf<String?>(null) }
    var downloadedApkFile by remember { mutableStateOf<java.io.File?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Cài đặt hệ thống", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)

        // API settings informational row
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Cấu hình AI Gemini 🤖", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Ứng dụng BQ VocaPlay tích hợp trí tuệ nhân tạo Gemini 3.5 Flash để hỗ trợ dịch thuật, sinh ví dụ, đề xuất từ vựng và đàm thoại trực tiếp tại tab Chat AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Mã API Key Gemini cá nhân") },
                    placeholder = { Text("Nhập mã bắt đầu bằng AIzaSy...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_api_key_input"),
                    visualTransformation = if (showApiKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Text(if (showApiKey) "👁️" else "🙈")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (apiKeyInput.isNotBlank()) {
                                wordViewModel.updateUserGeminiApiKey(apiKeyInput.trim())
                                Toast.makeText(context, "Đã lưu API Key thành công! 🎉", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Vui lòng nhập API Key trước khi lưu!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Lưu API Key 💾", fontWeight = FontWeight.Bold)
                    }
                    
                    OutlinedButton(
                        onClick = {
                            wordViewModel.updateUserGeminiApiKey("")
                            apiKeyInput = ""
                            Toast.makeText(context, "Đã xóa API Key thành công!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Xóa API Key ❌", fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider()
                
                Text(
                    "Hướng dẫn lấy API Key Gemini miễn phí 📋",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                uriHandler.openUri("https://aistudio.google.com/")
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1. Nhấp vào đây để mở: Google AI Studio 🔗",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "2. Đăng nhập bằng tài khoản Google của bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "3. Click chọn nút 'Get API key' ở góc trái màn hình.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "4. Click 'Create API key', chọn tạo khóa mới cho dự án của bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "5. Sao chép đoạn mã (chuỗi chữ số bắt đầu bằng AIzaSy...) và dán vào ô ở trên rồi nhấp 'Lưu'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔒 Bảo mật: API Key của bạn chỉ được lưu cục bộ trên bộ nhớ máy, đảm bảo an toàn tuyệt đối và không tải lên bất kỳ máy chủ bên ngoài nào.",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // --- GAME SOUND SETTINGS ---
        val isGameSoundEnabled by wordViewModel.isGameSoundEnabled.collectAsStateWithLifecycle()

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (isGameSoundEnabled) "🔊" else "🔇", fontSize = 22.sp)
                            Text("Âm thanh trò chơi", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            if (isGameSoundEnabled) "Đang bật nhạc chiến thắng chung cuộc và hiệu ứng âm thanh trong các trò chơi."
                            else "Đã tắt toàn bộ hiệu ứng âm thanh và nhạc chiến thắng trong trò chơi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isGameSoundEnabled,
                        onCheckedChange = { enabled ->
                            wordViewModel.updateGameSoundEnabled(enabled)
                            if (enabled) {
                                Toast.makeText(context, "Đã bật âm thanh trò chơi! 🔊", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Đã tắt âm thanh trò chơi! 🔇", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("game_sound_switch")
                    )
                }

                if (isGameSoundEnabled) {
                    OutlinedButton(
                        onClick = {
                            com.example.util.DuelSoundEffectManager.playMatchChampion(context, scope)
                            Toast.makeText(context, "Đang phát thử âm thanh chiến thắng chung cuộc! 🏆🎵", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🎵 Nghe thử âm thanh Chiến thắng chung cuộc", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // --- QUICK DISPLAY SETTINGS (1 Word / 1 Sentence Pattern / Both) ---
        QuickDisplaySettingsCard(wordViewModel = wordViewModel)

        // --- LOCK SCREEN LEARNING CARD SETTINGS (Android) ---
        LockScreenSettingsCard(wordViewModel = wordViewModel)

        // --- STUDY REMINDER SETTINGS ---
        val isReminderEnabled by wordViewModel.isReminderEnabled.collectAsStateWithLifecycle()
        val reminderType by wordViewModel.reminderType.collectAsStateWithLifecycle()
        val reminderHour by wordViewModel.reminderHour.collectAsStateWithLifecycle()
        val reminderMinute by wordViewModel.reminderMinute.collectAsStateWithLifecycle()
        val reminderSoundSource by wordViewModel.reminderSoundSource.collectAsStateWithLifecycle()
        val reminderMp3Name by wordViewModel.reminderMp3Name.collectAsStateWithLifecycle()
        val reminderHasRecording by wordViewModel.reminderHasRecording.collectAsStateWithLifecycle()
        val reminderCustomMessage by wordViewModel.reminderCustomMessage.collectAsStateWithLifecycle()
        val isRecordingVoice by com.example.utils.ReminderAlertManager.isRecording.collectAsStateWithLifecycle()
        val recordingSeconds by com.example.utils.ReminderAlertManager.recordingSeconds.collectAsStateWithLifecycle()
        val isPlayingReminderPreview by com.example.utils.ReminderAlertManager.isPlayingSound.collectAsStateWithLifecycle()

        var reminderMsgInput by remember(reminderCustomMessage) { mutableStateOf(reminderCustomMessage) }
        var showTimePicker by remember { mutableStateOf(false) }

        val mp3PickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val (ok, nameOrErr) = com.example.utils.ReminderAlertManager.copyMp3FromUri(context, uri)
                if (ok) {
                    wordViewModel.updateReminderMp3File(nameOrErr)
                    Toast.makeText(context, "✅ Đã tải âm thanh nhắc nhở: $nameOrErr", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "❌ $nameOrErr", Toast.LENGTH_LONG).show()
                }
            }
        }

        val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                val res = com.example.utils.ReminderAlertManager.startVoiceRecording(context)
                if (res.isSuccess) {
                    Toast.makeText(context, "🎙️ Đang ghi âm giọng nói nhắc nhở...", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không thể bắt đầu ghi âm: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(context, "Vui lòng cấp quyền Micro để ghi âm giọng nói nhắc nhở!", Toast.LENGTH_LONG).show()
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("⏰", fontSize = 22.sp)
                            Text("Nhắc nhở ôn luyện", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Nhắc nhở ôn từ vựng hàng ngày bằng Chuông báo thức / MP3 / Ghi âm hoặc Popup biểu ngữ kèm Icon App.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isReminderEnabled,
                        onCheckedChange = { enabled ->
                            wordViewModel.updateReminderSettings(enabled, reminderType, reminderHour, reminderMinute)
                            if (enabled) {
                                Toast.makeText(context, "Đã bật nhắc nhở ôn luyện lúc ${String.format("%02d:%02d", reminderHour, reminderMinute)}! ⏰", Toast.LENGTH_SHORT).show()
                            } else {
                                com.example.utils.ReminderAlertManager.stopAudio()
                                Toast.makeText(context, "Đã tắt nhắc nhở ôn luyện.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("reminder_enable_switch")
                    )
                }

                if (isReminderEnabled) {
                    HorizontalDivider()

                    // Time display banner & action buttons
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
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
                                Column {
                                    Text(
                                        text = "Thời gian thông báo:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${String.format("%02d:%02d", reminderHour, reminderMinute)} Hàng ngày",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = if (reminderType == "sound") "🔔 Kèm chuông" else "💬 Popup biểu ngữ",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showTimePicker = true },
                                    modifier = Modifier.weight(1.3f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("🕒 Chỉnh sửa giờ nhắc", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val testIntent = Intent(context, com.example.receiver.ReminderReceiver::class.java).apply {
                                            putExtra("reminder_type", reminderType)
                                            putExtra("reminder_sound_source", reminderSoundSource)
                                            putExtra("reminder_custom_message", reminderMsgInput)
                                            putExtra("is_test", true)
                                        }
                                        context.sendBroadcast(testIntent)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("test_reminder_now_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("🔔 Thử Popup ngay", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Quick time selection presets
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chọn nhanh khung giờ quen thuộc:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val presets = listOf(
                                Pair(7 to 0, "🌅 07:00"),
                                Pair(12 to 0, "☀️ 12:00"),
                                Pair(19 to 30, "🌇 19:30"),
                                Pair(21 to 0, "🌙 21:00")
                            )
                            presets.forEach { (time, label) ->
                                val (h, m) = time
                                val isSelected = reminderHour == h && reminderMinute == m
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        wordViewModel.updateReminderSettings(isReminderEnabled, reminderType, h, m)
                                        Toast.makeText(context, "Đã đặt giờ nhắc nhở lúc ${String.format("%02d:%02d", h, m)}! ⏰", Toast.LENGTH_SHORT).show()
                                    },
                                    label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    // Notification Type Selection
                    Text("Chọn kiểu thông báo nhắc nhở:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)

                    val types = listOf(
                        Triple(
                            "popup",
                            "💬 Thông báo kiểu Popup biểu ngữ",
                            "Trên màn hình thông báo ở dạng Popup có nội dung nhắc nhở ôn tập kèm Icon của App."
                        ),
                        Triple(
                            "sound",
                            "🔔 Thông báo kèm Chuông",
                            "Khi đến giờ phát âm thanh (Chuông báo thức / MP3 / Ghi âm) trên màn hình Popup kèm Icon của App và dòng chữ thông báo ôn luyện."
                        )
                    )

                    types.forEach { (typeId, typeTitle, typeDesc) ->
                        val isSelected = reminderType == typeId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    com.example.utils.ReminderAlertManager.stopAudio()
                                    wordViewModel.updateReminderSettings(isReminderEnabled, typeId, reminderHour, reminderMinute)
                                    Toast.makeText(context, "Đã chọn: $typeTitle", Toast.LENGTH_SHORT).show()
                                }
                                .testTag("reminder_type_option_$typeId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        com.example.utils.ReminderAlertManager.stopAudio()
                                        wordViewModel.updateReminderSettings(isReminderEnabled, typeId, reminderHour, reminderMinute)
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = typeTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = typeDesc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Detailed configuration based on selected reminderType
                    if (reminderType == "sound") {
                        // SOUND OPTIONS: Alarm Bell, Upload MP3, or Voice Recording
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "🔊 Tùy chọn âm thanh phát trên màn hình Popup:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                // Option 1: Default Alarm Ringtone
                                val isAlarmSelected = reminderSoundSource == com.example.utils.ReminderAlertManager.SOUND_SOURCE_ALARM
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isAlarmSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, if (isAlarmSelected) MaterialTheme.colorScheme.primary else Color.Transparent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            wordViewModel.updateReminderSettings(
                                                enabled = isReminderEnabled,
                                                type = reminderType,
                                                hour = reminderHour,
                                                minute = reminderMinute,
                                                soundSource = com.example.utils.ReminderAlertManager.SOUND_SOURCE_ALARM
                                            )
                                        }
                                        .testTag("sound_source_alarm")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isAlarmSelected,
                                                onClick = {
                                                    wordViewModel.updateReminderSettings(
                                                        enabled = isReminderEnabled,
                                                        type = reminderType,
                                                        hour = reminderHour,
                                                        minute = reminderMinute,
                                                        soundSource = com.example.utils.ReminderAlertManager.SOUND_SOURCE_ALARM
                                                    )
                                                }
                                            )
                                            Column {
                                                Text("⏰ Âm thanh báo thức của chuông", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                                Text("Phát tiếng chuông báo thức mặc định khi đến giờ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                if (isPlayingReminderPreview) {
                                                    com.example.utils.ReminderAlertManager.stopAudio()
                                                } else {
                                                    com.example.utils.ReminderAlertManager.playReminderSound(
                                                        context,
                                                        com.example.utils.ReminderAlertManager.SOUND_SOURCE_ALARM,
                                                        loop = false
                                                    )
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(if (isPlayingReminderPreview && isAlarmSelected) "⏹️ Dừng" else "▶️ Nghe thử", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Option 2: Upload MP3 File
                                val isMp3Selected = reminderSoundSource == com.example.utils.ReminderAlertManager.SOUND_SOURCE_MP3
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isMp3Selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, if (isMp3Selected) MaterialTheme.colorScheme.primary else Color.Transparent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            wordViewModel.updateReminderSettings(
                                                enabled = isReminderEnabled,
                                                type = reminderType,
                                                hour = reminderHour,
                                                minute = reminderMinute,
                                                soundSource = com.example.utils.ReminderAlertManager.SOUND_SOURCE_MP3
                                            )
                                        }
                                        .testTag("sound_source_mp3")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(
                                                selected = isMp3Selected,
                                                onClick = {
                                                    wordViewModel.updateReminderSettings(
                                                        enabled = isReminderEnabled,
                                                        type = reminderType,
                                                        hour = reminderHour,
                                                        minute = reminderMinute,
                                                        soundSource = com.example.utils.ReminderAlertManager.SOUND_SOURCE_MP3
                                                    )
                                                }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("🎵 Tải âm thanh MP3 từ máy", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    text = if (reminderMp3Name.isNotBlank()) "File đã chọn: $reminderMp3Name" else "Chưa chọn file MP3 (Hãy nhấn nút Tải file MP3 bên dưới)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (reminderMp3Name.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (reminderMp3Name.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    try {
                                                        mp3PickerLauncher.launch(arrayOf("audio/mpeg", "audio/*", "*/*"))
                                                    } catch (e: Exception) {
                                                        Toast.makeText(context, "Không thể mở trình chọn nhạc: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .testTag("upload_mp3_reminder_btn"),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("📁 Tải file MP3 lên", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    if (isPlayingReminderPreview) {
                                                        com.example.utils.ReminderAlertManager.stopAudio()
                                                    } else {
                                                        com.example.utils.ReminderAlertManager.playReminderSound(
                                                            context,
                                                            com.example.utils.ReminderAlertManager.SOUND_SOURCE_MP3,
                                                            loop = false
                                                        )
                                                    }
                                                },
                                                enabled = reminderMp3Name.isNotBlank(),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(if (isPlayingReminderPreview && isMp3Selected) "⏹️ Dừng phát" else "▶️ Nghe thử MP3", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                // Option 3: Voice Recording
                                val isRecordedSelected = reminderSoundSource == com.example.utils.ReminderAlertManager.SOUND_SOURCE_RECORDED
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isRecordedSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, if (isRecordedSelected) MaterialTheme.colorScheme.primary else Color.Transparent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            wordViewModel.updateReminderSettings(
                                                enabled = isReminderEnabled,
                                                type = reminderType,
                                                hour = reminderHour,
                                                minute = reminderMinute,
                                                soundSource = com.example.utils.ReminderAlertManager.SOUND_SOURCE_RECORDED
                                            )
                                        }
                                        .testTag("sound_source_recorded")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(
                                                selected = isRecordedSelected,
                                                onClick = {
                                                    wordViewModel.updateReminderSettings(
                                                        enabled = isReminderEnabled,
                                                        type = reminderType,
                                                        hour = reminderHour,
                                                        minute = reminderMinute,
                                                        soundSource = com.example.utils.ReminderAlertManager.SOUND_SOURCE_RECORDED
                                                    )
                                                }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("🎙️ Ghi âm giọng nói nhắc nhở", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    text = when {
                                                        isRecordingVoice -> "🔴 Đang ghi âm... (${recordingSeconds}s) - Nhấn Dừng để lưu"
                                                        reminderHasRecording -> "✅ Đã có bản ghi âm giọng nói nhắc nhở"
                                                        else -> "Chưa có bản ghi âm (Nhấn Ghi âm để tự thu lời nhắc)"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when {
                                                        isRecordingVoice -> MaterialTheme.colorScheme.error
                                                        reminderHasRecording -> Color(0xFF2E7D32)
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    fontWeight = if (isRecordingVoice || reminderHasRecording) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    if (isRecordingVoice) {
                                                        val saved = com.example.utils.ReminderAlertManager.stopVoiceRecording()
                                                        if (saved) {
                                                            wordViewModel.updateReminderHasRecording(true)
                                                            Toast.makeText(context, "✅ Đã lưu bản ghi âm nhắc nhở!", Toast.LENGTH_SHORT).show()
                                                        }
                                                    } else {
                                                        val hasPerm = ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.RECORD_AUDIO
                                                        ) == PackageManager.PERMISSION_GRANTED
                                                        if (hasPerm) {
                                                            val res = com.example.utils.ReminderAlertManager.startVoiceRecording(context)
                                                            if (res.isSuccess) {
                                                                Toast.makeText(context, "🎙️ Đang ghi âm giọng nói...", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                Toast.makeText(context, "Lỗi ghi âm: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_LONG).show()
                                                            }
                                                        } else {
                                                            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .testTag("record_voice_reminder_btn"),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (isRecordingVoice) "⏹️ Dừng & Lưu (${recordingSeconds}s)" else "🎙️ Bắt đầu ghi âm",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    if (isPlayingReminderPreview) {
                                                        com.example.utils.ReminderAlertManager.stopAudio()
                                                    } else {
                                                        com.example.utils.ReminderAlertManager.playReminderSound(
                                                            context,
                                                            com.example.utils.ReminderAlertManager.SOUND_SOURCE_RECORDED,
                                                            loop = false
                                                        )
                                                    }
                                                },
                                                enabled = reminderHasRecording && !isRecordingVoice,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(if (isPlayingReminderPreview && isRecordedSelected) "⏹️ Dừng phát" else "▶️ Nghe bản ghi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // POPUP PREVIEW WITH APP ICON (Shown for BOTH Sound Popup and Banner Popup modes)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_popup_preview_with_app_icon")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Image(
                                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_launcher_custom),
                                    contentDescription = "Icon của App BQ VocaPlay",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (reminderType == "sound") {
                                            "🔔 Xem trước Popup kèm Chuông & Icon App"
                                        } else {
                                            "💬 Xem trước Popup biểu ngữ kèm Icon App"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (reminderType == "sound") {
                                    Text(
                                        text = "🔊 Phát: ${com.example.utils.ReminderAlertManager.getSoundSourceDescription(context, reminderSoundSource)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Text(
                                    text = reminderMsgInput.ifBlank { "Hãy dành 5-10 phút ôn luyện từ vựng hôm nay để duy trì chuỗi lửa Streak nhé!" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Custom Reminder Message Input (shown on Popup for both Sound and Popup Banner modes)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "📝 Dòng chữ thông báo ôn luyện hiển thị trên màn hình Popup:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = reminderMsgInput,
                            onValueChange = { reminderMsgInput = it },
                            placeholder = { Text("Nhập lời nhắc ôn luyện sẽ hiển thị trên màn hình Popup...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminder_custom_message_input"),
                            shape = RoundedCornerShape(10.dp),
                            maxLines = 3
                        )
                        Button(
                            onClick = {
                                wordViewModel.updateReminderSettings(
                                    enabled = isReminderEnabled,
                                    type = reminderType,
                                    hour = reminderHour,
                                    minute = reminderMinute,
                                    soundSource = reminderSoundSource,
                                    customMessage = reminderMsgInput.trim()
                                )
                                Toast.makeText(context, "✅ Đã lưu nội dung dòng chữ thông báo ôn luyện!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.align(Alignment.End),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("💾 Lưu lời nhắc", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (showTimePicker) {
            var selectedHour by remember { mutableStateOf(reminderHour) }
            var selectedMinute by remember { mutableStateOf(reminderMinute) }

            AlertDialog(
                onDismissRequest = { showTimePicker = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🕒", fontSize = 24.sp)
                        Text("Chỉnh sửa thời gian nhắc", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Digital Clock Display
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = String.format("%02d", selectedHour),
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = " : ",
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = String.format("%02d", selectedMinute),
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Steppers for Hour
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Giờ (0 - 23):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { selectedHour = if (selectedHour <= 0) 23 else selectedHour - 1 },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Text("−", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.width(48.dp)
                                ) {
                                    Text(
                                        text = "${selectedHour}h",
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { selectedHour = if (selectedHour >= 23) 0 else selectedHour + 1 },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Steppers for Minute
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Phút (0 - 59):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { selectedMinute = if (selectedMinute <= 0) 55 else (selectedMinute - 5).coerceAtLeast(0) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Text("−", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.width(48.dp)
                                ) {
                                    Text(
                                        text = "${selectedMinute}m",
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { selectedMinute = if (selectedMinute >= 55) 0 else (selectedMinute + 5).coerceAtMost(59) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Quick step adjustments
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Điều chỉnh nhanh:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(
                                    onClick = { selectedHour = (selectedHour - 1 + 24) % 24 },
                                    label = { Text("-1h") },
                                    modifier = Modifier.weight(1f)
                                )
                                AssistChip(
                                    onClick = { selectedHour = (selectedHour + 1) % 24 },
                                    label = { Text("+1h") },
                                    modifier = Modifier.weight(1f)
                                )
                                AssistChip(
                                    onClick = { selectedMinute = (selectedMinute - 15 + 60) % 60 },
                                    label = { Text("-15m") },
                                    modifier = Modifier.weight(1f)
                                )
                                AssistChip(
                                    onClick = { selectedMinute = (selectedMinute + 15) % 60 },
                                    label = { Text("+15m") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Slider for Minute precision
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Kéo thanh trượt chọn phút:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${selectedMinute} phút", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = selectedMinute.toFloat(),
                                onValueChange = { selectedMinute = it.toInt() },
                                valueRange = 0f..59f,
                                steps = 58
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            wordViewModel.updateReminderSettings(isReminderEnabled, reminderType, selectedHour, selectedMinute)
                            showTimePicker = false
                            Toast.makeText(context, "Đã lưu giờ nhắc nhở lúc ${String.format("%02d:%02d", selectedHour, selectedMinute)} hàng ngày! ⏰", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Lưu thời gian 💾", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTimePicker = false }) {
                        Text("Hủy")
                    }
                }
            )
        }

        // Theme mode selection card (Light / Dark / System)
        val selectedMode by wordViewModel.themeMode.collectAsStateWithLifecycle()
        val modes = listOf(
            Triple("light", "Giao diện Sáng ☀️", "Trải nghiệm sáng sủa, dễ nhìn dưới ánh sáng mạnh."),
            Triple("dark", "Giao diện Tối 🌙", "Dịu mắt khi học tập ban đêm và tối ưu pin."),
            Triple("system", "Theo Hệ Thống 📱", "Tự động đồng bộ với chế độ hiển thị của điện thoại.")
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Chế độ hiển thị 🌓", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tùy chỉnh chế độ hiển thị sáng hoặc tối cho phù hợp với sở thích của bạn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                modes.forEach { (modeId, modeName, modeDesc) ->
                    val isSelected = selectedMode == modeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                else Color.Transparent
                            )
                            .clickable {
                                wordViewModel.updateThemeMode(modeId)
                                Toast.makeText(context, "Đã đổi sang $modeName!", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = modeName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = modeDesc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = { 
                                wordViewModel.updateThemeMode(modeId)
                                Toast.makeText(context, "Đã đổi sang $modeName!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }

        // Theme color selection card
        val selectedTheme by wordViewModel.selectedTheme.collectAsStateWithLifecycle()
        val unlockedThemes by wordViewModel.unlockedThemes.collectAsStateWithLifecycle()
        val themes = mutableListOf(
            Triple("blue", "Xanh Đại Dương (Ocean Blue) 💙", Color(0xFF1565C0)),
            Triple("green", "Ngọc Lục Bảo (Forest Green) 💚", Color(0xFF2E7D32)),
            Triple("purple", "Tím Hoàng Gia (Sunset Amethyst) 💜", Color(0xFF6A1B9A)),
            Triple("orange", "Cam Nhiệt Huyết (Solar Orange) 🧡", Color(0xFFD84315))
        )
        if (unlockedThemes.contains("sakura")) {
            themes.add(Triple("sakura", "Hồng Anh Đào (Sakura Blossom) 🌸", Color(0xFFEC407A)))
        }
        if (unlockedThemes.contains("neon")) {
            themes.add(Triple("neon", "Tương Lai Neon (Cyberpunk Neon) ⚡", Color(0xFF00E5FF)))
        }
        if (unlockedThemes.contains("midnight")) {
            themes.add(Triple("midnight", "Đêm Huyền Bí (Obsidian Black) 🖤", Color(0xFF212121)))
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tông màu chủ đạo 🎨", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tùy chỉnh màu sắc chính của ứng dụng để tăng cảm hứng học tập.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                themes.forEach { (themeId, themeName, themeColor) ->
                    val isSelected = selectedTheme == themeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                else Color.Transparent
                            )
                            .clickable {
                                wordViewModel.updateTheme(themeId)
                                Toast.makeText(context, "Đã đổi tông màu sang $themeName!", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Color Circle Preview
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(themeColor)
                        )
                        Text(
                            text = themeName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        RadioButton(
                            selected = isSelected,
                            onClick = { 
                                wordViewModel.updateTheme(themeId)
                                Toast.makeText(context, "Đã đổi tông màu sang $themeName!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }

        // Embedded Import Card (phần nhập đưa vào cài đặt - Luôn hiển thị đầy đủ)
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            )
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
                    Text("📂", fontSize = 28.sp)
                    Column {
                        Text("Nhập & Xuất từ vựng hàng loạt", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Hỗ trợ xuất file mẫu và tải lên file TXT, Word (.docx), Excel (.xlsx)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                
                HorizontalDivider()
                
                ImportScreen(wordViewModel = wordViewModel)
            }
        }

        // Embedded Sentence Patterns Import / Export Card
        SentenceImportExportSection(wordViewModel = wordViewModel)

        // --- LICENSE INFORMATION & ACTIVATION (Google Sheet + VietQR) ---
        com.example.license.LicenseSettingsCard()

        // --- FEATURE: APP VERSION & UPDATE MANAGEMENT ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_version_card"),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            )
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
                    Text("🔄", fontSize = 28.sp)
                    Column {
                        Text("Phiên bản & Cập nhật", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Quản lý phiên bản hệ thống và nhận tính năng mới", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                
                HorizontalDivider()
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Phiên bản hiện tại (cài trên máy)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(currentVersion, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    val rel = latestReleaseInfo
                    val badgeColor = when {
                        rel == null -> MaterialTheme.colorScheme.secondaryContainer
                        rel.isNewerThanCurrent -> MaterialTheme.colorScheme.errorContainer
                        else -> Color(0xFFE8F5E9)
                    }
                    val badgeText = when {
                        rel == null -> "GitHub Releases"
                        rel.isNewerThanCurrent -> "Có bản mới ${rel.tagName} 🆕"
                        else -> "Mới nhất ✅"
                    }
                    val badgeTextColor = when {
                        rel == null -> MaterialTheme.colorScheme.onSecondaryContainer
                        rel.isNewerThanCurrent -> MaterialTheme.colorScheme.onErrorContainer
                        else -> Color(0xFF2E7D32)
                    }

                    Badge(containerColor = badgeColor) {
                        Text(
                            text = badgeText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTextColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Button(
                    onClick = {
                        isCheckingUpdate = true
                        updateErrorMsg = null
                        downloadedApkFile = null
                        scope.launch {
                            val result = com.example.utils.AppUpdateHelper.checkLatestRelease(
                                currentVersionName = com.example.BuildConfig.VERSION_NAME
                            )
                            isCheckingUpdate = false
                            result.onSuccess { info ->
                                latestReleaseInfo = info
                                showUpdateDialog = true
                            }.onFailure { err ->
                                updateErrorMsg = err.localizedMessage ?: "Không thể kết nối GitHub."
                                showUpdateDialog = true
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_update_button"),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isCheckingUpdate
                ) {
                    if (isCheckingUpdate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Text("Đang kiểm tra trên GitHub...", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text("Kiểm tra cập nhật ngay 🔄", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = { com.example.utils.AppUpdateHelper.openInBrowser(context) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("🌐 Mở trang GitHub Releases", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        // Dangerous Zone resets
        Text("Vùng nguy hiểm ⚠️", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)

        Button(
            onClick = {
                wordViewModel.deleteAllWords()
                Toast.makeText(context, "Đã xóa toàn bộ từ vựng trong kho của bạn!", Toast.LENGTH_LONG).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Xóa Toàn Bộ Kho Từ Vựng 🗑️", fontWeight = FontWeight.Bold)
        }
    }

    if (showUpdateDialog) {
        val info = latestReleaseInfo
        val errMsg = updateErrorMsg
        Dialog(onDismissRequest = { if (!isDownloading) showUpdateDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errMsg != null || info == null) {
                        Text(
                            text = "⚠️ Không thể kiểm tra cập nhật",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = errMsg ?: "Vui lòng kiểm tra kết nối Internet và thử lại.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showUpdateDialog = false },
                                modifier = Modifier.weight(1f)
                            ) { Text("Đóng") }
                            Button(
                                onClick = {
                                    com.example.utils.AppUpdateHelper.openInBrowser(context)
                                    showUpdateDialog = false
                                },
                                modifier = Modifier.weight(1.3f)
                            ) { Text("Mở GitHub 🌐", fontWeight = FontWeight.Bold) }
                        }
                    } else if (info.isNewerThanCurrent) {
                        Text(
                            text = "🎉 Có Bản Cập Nhật Mới ${info.tagName}!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Trên GitHub: ${info.tagName}${if (info.apkSizeBytes > 0L) " (${com.example.utils.AppUpdateHelper.formatMb(info.apkSizeBytes)})" else ""}\nĐang cài trên máy: $currentVersion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider()
                        if (info.notes.isNotBlank()) {
                            Text("🚀 Ghi chú phát hành:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = info.notes.take(1200),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }

                        if (isDownloading) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (downloadedSizeText.isNotBlank()) "Đang tải: $downloadedSizeText" else "Đang tải APK từ GitHub...",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text("${(downloadProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if (downloadedApkFile != null) {
                            Button(
                                onClick = {
                                    downloadedApkFile?.let { file ->
                                        com.example.utils.AppUpdateHelper.openInstallApk(context, file)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("📦 Mở trình cài đặt ${info.tagName}", fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { showUpdateDialog = false },
                                modifier = Modifier.align(Alignment.End)
                            ) { Text("Đóng") }
                        } else {
                            if (info.apkDownloadUrl != null) {
                                Button(
                                    onClick = {
                                        isDownloading = true
                                        downloadProgress = 0f
                                        downloadedSizeText = ""
                                        scope.launch {
                                            val dlRes = com.example.utils.AppUpdateHelper.downloadApk(
                                                context = context,
                                                downloadUrl = info.apkDownloadUrl,
                                                fileName = info.apkFileName ?: "BQ-VocaPlay-${info.tagName}.apk",
                                                expectedSizeBytes = info.apkSizeBytes,
                                                onProgress = { frac, done, total ->
                                                    downloadProgress = frac
                                                    downloadedSizeText = if (total > 0L) {
                                                        "${com.example.utils.AppUpdateHelper.formatMb(done)} / ${com.example.utils.AppUpdateHelper.formatMb(total)}"
                                                    } else {
                                                        com.example.utils.AppUpdateHelper.formatMb(done)
                                                    }
                                                }
                                            )
                                            isDownloading = false
                                            dlRes.onSuccess { file ->
                                                downloadedApkFile = file
                                                com.example.utils.AppUpdateHelper.openInstallApk(context, file)
                                            }.onFailure { dlErr ->
                                                Toast.makeText(
                                                    context,
                                                    "Lỗi tải APK: ${dlErr.localizedMessage}. Bạn có thể tải trực tiếp qua trình duyệt!",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("update_now_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("🚀 Tải & Cài đặt ${info.tagName}", fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showUpdateDialog = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cancel_update_button")
                                ) { Text("Để sau") }
                                OutlinedButton(
                                    onClick = {
                                        com.example.utils.AppUpdateHelper.openInBrowser(
                                            context,
                                            info.apkDownloadUrl ?: info.htmlUrl
                                        )
                                    },
                                    modifier = Modifier.weight(1.3f)
                                ) { Text("Tải bằng trình duyệt", fontSize = 12.sp) }
                            }
                        }
                    } else {
                        Text(
                            text = "✨ Bạn Đang Ở Bản Mới Nhất!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Phiên bản trên máy: $currentVersion\nBản mới nhất trên GitHub: ${info.tagName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 22.sp
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🛡️", fontSize = 24.sp)
                            Text(
                                "Đã xác thực trực tiếp với GitHub Releases (khtntn01/BQ-VOCAPLAY).",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = { showUpdateDialog = false },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Đóng")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PronunciationGameLayout(gameViewModel: GameViewModel) {
    val quizQuestions by gameViewModel.quizQuestions.collectAsStateWithLifecycle()
    val currentIndex by gameViewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    
    if (quizQuestions.isEmpty() || currentIndex >= quizQuestions.size) {
        return
    }
    
    val currentQuestion = quizQuestions[currentIndex]
    val currentWord = currentQuestion.word
    
    var hasSucceeded by remember(currentIndex) { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Card header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Câu hỏi ${currentIndex + 1}/${quizQuestions.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    text = currentWord.topic,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        
        // Giant Word Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = currentWord.word,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                
                Text(
                    text = currentWord.pronunciation,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
                
                Text(
                    text = currentWord.meaning,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(10.dp))
                
                // Audio Speaker
                FilledIconButton(
                    onClick = { gameViewModel.speak(currentWord.word) },
                    modifier = Modifier.size(56.dp)
                ) {
                    Text("🔊", fontSize = 24.sp)
                }
                
                Text(
                    text = "Hãy nghe phát âm mẫu trước khi luyện tập!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
        
        Spacer(modifier = Modifier.height(6.dp))
        
        // Embedded Pronunciation Checker
        PronunciationChecker(
            targetWord = currentWord.word,
            onCorrectPronunciation = {
                if (!hasSucceeded) {
                    hasSucceeded = true
                    gameViewModel.submitPronunciationSuccess()
                }
            }
        )
        
        // Next button appears when correct
        if (hasSucceeded) {
            Button(
                onClick = { gameViewModel.nextPronunciationQuestion() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .animateContentSize(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tuyệt Vời! Tiếp Tục ➔", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// --- GAMIFICATION DETAILS DIALOGS ---

@Composable
fun StreakDetailsDialog(
    streakCount: Int,
    streakFreezes: Int,
    onBuyFreeze: () -> Unit,
    canBuyFreeze: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Text("🔥", fontSize = 48.sp) },
        title = {
            Text(
                "Chuỗi Học Tập (Streak)",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Bạn đang có chuỗi học tập liên tục ${streakCount} ngày! 🌟",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "Duy trì streak bằng cách học ít nhất 1 từ vựng hoặc hoàn thành 1 câu đố mỗi ngày. Streak giúp bạn xây dựng thói quen học tập bền bỉ và hiệu quả nhất!",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("❄️ BẢO VỆ CHUỖI (STREAK FREEZE)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Bạn hiện đang sở hữu: $streakFreezes Thẻ Đóng Băng",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Thẻ Đóng Băng sẽ tự động được sử dụng để bảo vệ Streak của bạn nếu bạn lỡ quên không mở app học tập vào ngày hôm đó.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onBuyFreeze,
                            enabled = canBuyFreeze,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Mua thêm ❄️ (100 Xu)")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@Composable
fun XpDetailsDialog(
    profile: com.example.data.UserProfile,
    boosterActionsLeft: Int,
    masteredWordsCount: Int,
    onBuyBooster: () -> Unit,
    canBuyBooster: Boolean,
    onDismiss: () -> Unit
) {
    val currentLevel = (masteredWordsCount / 5) + 1
    val wordsInCurrentLevel = masteredWordsCount % 5
    val wordsNeeded = 5 - wordsInCurrentLevel
    val progress = wordsInCurrentLevel.toFloat() / 5f
    
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Text("⭐", fontSize = 48.sp) },
        title = {
            Text(
                "Cấp Độ & Kinh Nghiệm",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Cấp độ hiện tại: Cấp $currentLevel",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Text(
                    "Số từ đã thuộc (Mastered): $masteredWordsCount từ vựng",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${wordsInCurrentLevel}/5 từ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        Text("Còn lại $wordsNeeded từ cần thuộc để lên Cấp ${currentLevel + 1} 🎉", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Text(
                    "Kinh nghiệm tích lũy: ${profile.xp} XP",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Công thức xếp cấp độ: Cấp độ = (Số từ đã thuộc / 5) + 1. Cứ mỗi 5 từ vựng chuyển sang trạng thái Đã thuộc (Mastered), bạn sẽ tăng 1 Cấp độ và được thưởng +20 Xu Vàng!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("⚡ THẺ NHÂN ĐÔI XP (XP BOOSTER)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        if (boosterActionsLeft > 0) {
                            Text(
                                "Booster ĐANG HOẠT ĐỘNG: Còn lại $boosterActionsLeft lần học được nhân đôi XP! 🔥",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                "Chưa kích hoạt Booster.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Text(
                            "Kích hoạt thẻ này để nhận gấp đôi điểm kinh nghiệm khi học từ mới, trả lời đúng hoặc hoàn thành trò chơi, giúp bạn lên cấp nhanh chóng!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onBuyBooster,
                            enabled = canBuyBooster,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Mua Booster ⚡ (50 Xu)")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@Composable
fun CoinsShopDialog(
    profile: com.example.data.UserProfile,
    boosterActionsLeft: Int,
    streakFreezes: Int,
    aiPasses: Int,
    unlockedThemes: Set<String>,
    onBuyBooster: () -> Unit,
    onBuyFreeze: () -> Unit,
    onBuyAiPass: () -> Unit,
    onBuyTheme: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cửa Hàng Xu Vàng 🪙", fontWeight = FontWeight.Black)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(Color(0xFFFFDDAE), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("🪙", fontSize = 14.sp)
                    Text("${profile.coins}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF2C1600))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Hãy sử dụng Xu vàng tích lũy từ học tập để mở khóa các tính năng bổ trợ đặc biệt dưới đây!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                HorizontalDivider()
                
                // Item 1: XP Booster
                ShopItemRow(
                    emoji = "⚡",
                    title = "Nhân Đôi XP (XP Booster)",
                    desc = "Nhận x2 XP cho 5 lần học hoặc câu trả đúng tiếp theo. Hiện tại còn $boosterActionsLeft lượt.",
                    price = 50,
                    userCoins = profile.coins,
                    onBuy = onBuyBooster
                )

                HorizontalDivider()

                // Item 2: Streak Freeze
                ShopItemRow(
                    emoji = "❄️",
                    title = "Đóng Băng Streak",
                    desc = "Tự động bảo vệ streak nếu bạn quên vào học 1 ngày. Hiện có: $streakFreezes thẻ.",
                    price = 100,
                    userCoins = profile.coins,
                    onBuy = onBuyFreeze
                )

                HorizontalDivider()

                // Item 3: Gemini AI Pass
                ShopItemRow(
                    emoji = "🧠",
                    title = "Vé AI Gemini Trí Tuệ",
                    desc = "Nhận 3 lượt trợ lý AI giải thích, sửa lỗi ngữ pháp chi tiết không cần cài API Key. Hiện có: $aiPasses lượt.",
                    price = 80,
                    userCoins = profile.coins,
                    onBuy = onBuyAiPass
                )

                HorizontalDivider()
                
                Text(
                    "TÔNG MÀU CAO CẤP (PREMIUM THEMES)",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                
                // Theme 1: Sakura
                val isSakuraUnlocked = unlockedThemes.contains("sakura")
                ShopThemeItemRow(
                    emoji = "🌸",
                    title = "Hồng Anh Đào (Sakura Blossom)",
                    color = Color(0xFFEC407A),
                    price = 120,
                    isUnlocked = isSakuraUnlocked,
                    userCoins = profile.coins,
                    onBuy = { onBuyTheme("sakura", 120) }
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Theme 2: Neon
                val isNeonUnlocked = unlockedThemes.contains("neon")
                ShopThemeItemRow(
                    emoji = "⚡",
                    title = "Tương Lai Neon (Cyberpunk)",
                    color = Color(0xFF00E5FF),
                    price = 120,
                    isUnlocked = isNeonUnlocked,
                    userCoins = profile.coins,
                    onBuy = { onBuyTheme("neon", 120) }
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Theme 3: Midnight Obsidian
                val isMidnightUnlocked = unlockedThemes.contains("midnight")
                ShopThemeItemRow(
                    emoji = "🖤",
                    title = "Đêm Huyền Bí (Obsidian)",
                    color = Color(0xFF212121),
                    price = 120,
                    isUnlocked = isMidnightUnlocked,
                    userCoins = profile.coins,
                    onBuy = { onBuyTheme("midnight", 120) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@Composable
fun ShopItemRow(
    emoji: String,
    title: String,
    desc: String,
    price: Int,
    userCoins: Int,
    onBuy: () -> Unit
) {
    val canAfford = userCoins >= price
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 28.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(
            onClick = onBuy,
            enabled = canAfford,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.height(36.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (canAfford) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("🪙", fontSize = 12.sp)
                Text("$price", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ShopThemeItemRow(
    emoji: String,
    title: String,
    color: Color,
    price: Int,
    isUnlocked: Boolean,
    userCoins: Int,
    onBuy: () -> Unit
) {
    val canAfford = userCoins >= price
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 24.sp)
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(color)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (isUnlocked) "Đã sở hữu ✅" else "Chưa sở hữu 🔒",
                style = MaterialTheme.typography.labelSmall,
                color = if (isUnlocked) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (isUnlocked) {
            Badge(containerColor = Color(0xFFE8F5E9)) {
                Text("ĐÃ SỞ HỮU", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        } else {
            Button(
                onClick = onBuy,
                enabled = canAfford,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.height(32.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) Color(0xFFFFA000) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("🪙", fontSize = 10.sp)
                    Text("$price", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun StudyProgressReportDialog(
    words: List<com.example.data.Word>,
    wordViewModel: WordViewModel,
    onDismiss: () -> Unit
) {
    val totalWords = words.size
    val mastered = words.count { it.learnedStatus == "MASTERED" }
    val starredLearning = words.count { it.isFavorite }
    val learning = words.count { it.learnedStatus == "LEARNING" }
    val review = words.count { it.learnedStatus == "REVIEW" }
    val newWords = words.count { it.learnedStatus == "NEW" }
    val activeReviewCycle = learning + review

    val completionPercent = if (totalWords > 0) (mastered.toFloat() / totalWords * 100).toInt() else 0
    val calculatedLevel = (mastered / 5) + 1

    LaunchedEffect(Unit) {
        wordViewModel.flushStudyTimeNow()
    }

    val currentSessionSeconds by wordViewModel.currentSessionSeconds.collectAsStateWithLifecycle()
    val todayStudySeconds by wordViewModel.todayStudySeconds.collectAsStateWithLifecycle()
    val weekStudySeconds by wordViewModel.weekStudySeconds.collectAsStateWithLifecycle()
    val monthStudySeconds by wordViewModel.monthStudySeconds.collectAsStateWithLifecycle()
    val allTimeStudySeconds by wordViewModel.allTimeStudySeconds.collectAsStateWithLifecycle()
    val totalTrackedDays by wordViewModel.totalTrackedDays.collectAsStateWithLifecycle()
    val last7DaysStudyList by wordViewModel.last7DaysStudyList.collectAsStateWithLifecycle()
    val totalReviewsCompleted by wordViewModel.totalReviewsCompleted.collectAsStateWithLifecycle()
    val todayReviewsCompleted by wordViewModel.todayReviewsCompleted.collectAsStateWithLifecycle()
    val userProfile by wordViewModel.userProfile.collectAsStateWithLifecycle()
    val reviewQueue by wordViewModel.reviewQueue.collectAsStateWithLifecycle()

    val currentSessionStr = wordViewModel.formatStudyDuration(currentSessionSeconds)
    val todayStr = wordViewModel.formatStudyDuration(todayStudySeconds)
    val dailyAvgSec = allTimeStudySeconds / totalTrackedDays.coerceAtLeast(1)
    val dailyAvgStr = wordViewModel.formatStudyDuration(dailyAvgSec) + " / ngày"
    val weekActualStr = wordViewModel.formatStudyDuration(weekStudySeconds)
    val monthActualStr = wordViewModel.formatStudyDuration(monthStudySeconds)
    val allTimeStr = wordViewModel.formatStudyDuration(allTimeStudySeconds)

    // Real topic distribution from actual database words
    val topicStats = remember(words) {
        words.groupBy { it.topic.ifBlank { "Chung" } }
            .map { (topic, list) ->
                Triple(topic, list.count { it.learnedStatus == "MASTERED" }, list.size)
            }
            .sortedByDescending { it.third }
    }

    // Determine current learning phase based on real mastered count
    val stageTitle: String
    val stageBadge: String
    val stageDesc: String
    when {
        mastered < 20 -> {
            stageBadge = "Giai Đoạn 1"
            stageTitle = "Khởi Động & Xây Dựng Thói Quen 🚀"
            stageDesc = "Bạn đã thuộc $mastered/$totalWords từ. Hãy tập trung nắm chắc các từ vựng căn bản, duy trì chuỗi Streak và ôn tập hàng đợi Spaced Repetition mỗi ngày."
        }
        mastered in 20..79 -> {
            stageBadge = "Giai Đoạn 2"
            stageTitle = "Tăng Tốc & Đa Dạng Hóa Vốn Từ ⚡"
            stageDesc = "Bạn đã thuộc $mastered/$totalWords từ. Hãy mở rộng vốn từ đa chủ đề, chinh phục các trò chơi tốc độ và luyện nghe phát âm."
        }
        else -> {
            stageBadge = "Giai Đoạn 3"
            stageTitle = "Bứt Phá & Ứng Dụng Thực Chiến 🏆"
            stageDesc = "Bạn đã làm chủ $mastered/$totalWords từ vựng! Hãy luyện phản xạ nhanh qua Đấu trường 1vs1 và giao tiếp đối thoại AI trực tiếp."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("📊 Báo Cáo Học Tập Thực Tế", fontWeight = FontWeight.Black)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Circular completion indicator and real account summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(68.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { completionPercent.toFloat() / 100f },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 6.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                        Text("$completionPercent%", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Tiến độ thực tế: $mastered/$totalWords từ đã thuộc", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Cấp $calculatedLevel • ${userProfile.xp} XP • ${userProfile.coins} Xu • Streak ${userProfile.streak} ngày 🔥",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Lượt chấm thẻ ôn tập: Hôm nay $todayReviewsCompleted lượt (Tổng $totalReviewsCompleted lượt)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1. THỜI GIAN SỬ DỤNG & HỌC TẬP THỰC TẾ
                Text(
                    "THỜI GIAN HỌC TẬP THỰC TẾ (CỘNG DỒN THEO NGÀY) ⏱️",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudyTimeStatCard(
                            modifier = Modifier.weight(1f),
                            icon = "🕒",
                            label = "Phiên Hiện Tại",
                            value = currentSessionStr,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                        StudyTimeStatCard(
                            modifier = Modifier.weight(1f),
                            icon = "☀️",
                            label = "Hôm Nay (Cộng Dồn)",
                            value = todayStr,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                            contentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudyTimeStatCard(
                            modifier = Modifier.weight(1f),
                            icon = "📆",
                            label = "7 Ngày Gần Nhất",
                            value = weekActualStr,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StudyTimeStatCard(
                            modifier = Modifier.weight(1f),
                            icon = "📊",
                            label = "30 Ngày Gần Nhất",
                            value = monthActualStr,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudyTimeStatCard(
                            modifier = Modifier.fillMaxWidth(),
                            icon = "🏆",
                            label = "Tổng Thời Gian Sử Dụng App",
                            value = allTimeStr,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Real 7-day daily history bar chart
                if (last7DaysStudyList.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "📈 Lịch Sử Thời Gian Học 7 Ngày Qua (Thực Tế)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val maxSec = (last7DaysStudyList.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(60L)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                last7DaysStudyList.forEach { (dayLabel, sec) ->
                                    val barRatio = (sec.toFloat() / maxSec.toFloat()).coerceIn(0.05f, 1f)
                                    val shortTime = when {
                                        sec >= 3600L -> "${sec / 3600}h"
                                        sec >= 60L -> "${sec / 60}p"
                                        sec > 0L -> "${sec}s"
                                        else -> "0s"
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            shortTime,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sec > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .height((48.dp * barRatio).coerceAtLeast(4.dp))
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(
                                                    if (sec > 0L) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            dayLabel,
                                            fontSize = 9.sp,
                                            fontWeight = if (dayLabel == "H.Nay") FontWeight.ExtraBold else FontWeight.Medium,
                                            color = if (dayLabel == "H.Nay") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 2. TRẠNG THÁI ÔN TẬP TỪ VỰNG THỰC TẾ
                Text(
                    "THỐNG KÊ KHO TỪ VỰNG & ÔN TẬP THỰC TẾ 📚",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProgressStatRow(label = "🎉 Đã thuộc làu (Mastered)", count = mastered, total = totalWords, color = Color(0xFF4CAF50))
                    ProgressStatRow(label = "🔄 Đang trong chu kỳ ôn (Learning/Review)", count = activeReviewCycle, total = totalWords, color = Color(0xFF2196F3))
                    ProgressStatRow(label = "🆕 Từ mới chưa học (New)", count = newWords, total = totalWords, color = Color(0xFF9C27B0))
                    ProgressStatRow(label = "⭐ Từ đánh dấu sao (Yêu thích)", count = starredLearning, total = totalWords, color = Color(0xFFFF9800))
                    ProgressStatRow(label = "⏳ Đến hạn cần ôn tập ngay hôm nay", count = reviewQueue.size, total = totalWords, color = Color(0xFFE91E63))
                    ProgressStatRow(label = "📚 Tổng số từ vựng hiện có trong kho", count = totalWords, total = totalWords, color = MaterialTheme.colorScheme.primary)
                }

                // Real topic breakdown
                if (topicStats.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        "TIẾN ĐỘ THEO CHỦ ĐỀ TRONG KHO 🗂️",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        topicStats.take(6).forEach { (topicName, masteredInTopic, totalInTopic) ->
                            ProgressStatRow(
                                label = "• Chủ đề $topicName (Đã thuộc $masteredInTopic/$totalInTopic)",
                                count = masteredInTopic,
                                total = totalInTopic,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                HorizontalDivider()

                // 3. LỘ TRÌNH VÀ ĐÁNH GIÁ DỰA TRÊN SỐ LIỆU THỰC
                Text("ĐÁNH GIÁ & ĐỀ XUẤT TỪ DỮ LIỆU THỰC 🎯", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    stageBadge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(stageTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(stageDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🎯 Hành Động Cần Thực Hiện Dựa Trên Dữ Liệu Hiện Tại:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        
                        val reviewTarget = if (reviewQueue.isNotEmpty()) {
                            "Cần ôn ngay ${reviewQueue.size} từ vựng đã đến hạn trong hàng đợi Spaced Repetition."
                        } else {
                            "Bạn đã hoàn thành hết các từ đến hạn ôn hôm nay (0 từ tồn đọng)."
                        }
                        val unmasteredCount = (totalWords - mastered).coerceAtLeast(0)
                        val newWordTarget = if (unmasteredCount > 0) {
                            "Còn $unmasteredCount từ trong kho chưa thuộc làu ($newWords từ mới, $activeReviewCycle từ đang ôn)."
                        } else {
                            "Bạn đã thuộc 100% số từ hiện có! Hãy thêm từ vựng mới để mở rộng vốn từ."
                        }
                        val streakTarget = "Chuỗi học thực tế hiện tại: ${userProfile.streak} ngày liên tiếp (Đã ghi nhận $totalTrackedDays ngày hoạt động)."

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Text("•", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                            Text(reviewTarget, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Text("•", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                            Text(newWordTarget, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Text("•", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                            Text(streakTarget, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Đóng Báo Cáo")
            }
        }
    )
}

@Composable
fun StudyTimeStatCard(
    modifier: Modifier = Modifier,
    icon: String,
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(icon, fontSize = 14.sp)
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ProgressStatRow(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val fraction = if (total > 0) count.toFloat() / total.toFloat() else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text("$count từ (${(fraction * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        )
    }
}
