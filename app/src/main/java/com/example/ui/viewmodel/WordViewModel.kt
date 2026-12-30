package com.example.ui.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.InitialSentencePatterns
import com.example.data.SentencePattern
import com.example.data.SentencePatternDao
import com.example.data.UserProfile
import com.example.data.Word
import com.example.data.WordRepository
import com.example.data.GrammarQuestion
import com.example.data.GrammarTopic
import com.example.api.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val content: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val correction: String? = null,
    val isVoiceInput: Boolean = false
)

class WordViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {
    private val repository: WordRepository
    private val sentenceDao: SentencePatternDao
    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false
    private val sharedPrefs = application.getSharedPreferences("app_prefs", Application.MODE_PRIVATE)

    private val _isTtsSpeaking = MutableStateFlow(false)
    val isTtsSpeaking = _isTtsSpeaking.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = WordRepository(database.wordDao())
        sentenceDao = database.sentencePatternDao()
        tts = try {
            TextToSpeech(application, this)
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
        
        // Populate initial data if empty
        viewModelScope.launch {
            try {
                repository.populateInitialDataIfNeeded()
                val existingSentences = sentenceDao.getAllSentencePatterns().firstOrNull()
                if (existingSentences.isNullOrEmpty()) {
                    sentenceDao.insertSentencePatterns(InitialSentencePatterns.defaultList)
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }

        // Keep quick-display cache synced for ReminderReceiver (background popup/notifications)
        viewModelScope.launch {
            try {
                repository.allWords.collect { words ->
                    cacheWordsForQuickDisplay(words)
                }
            } catch (_: Throwable) {}
        }
        viewModelScope.launch {
            try {
                sentenceDao.getAllSentencePatterns().collect { sentences ->
                    cacheSentencesForQuickDisplay(sentences)
                }
            } catch (_: Throwable) {}
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                try {
                    val audioAttributes = android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    tts?.setAudioAttributes(audioAttributes)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            isTtsInitialized = true
            setNaturalHumanVoice(Locale("en", "US"), isFemale = true)
            tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isTtsSpeaking.value = true
                }
                override fun onDone(utteranceId: String?) {
                    _isTtsSpeaking.value = false
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isTtsSpeaking.value = false
                }
            })
        }
    }

    private fun isVietnameseText(text: String): Boolean {
        val viChars = listOf('ă', 'â', 'đ', 'ê', 'ô', 'ơ', 'ư', 'à', 'ả', 'ã', 'á', 'ạ', 'ằ', 'ẳ', 'ẵ', 'ắ', 'ặ', 'ầ', 'ẩ', 'ẫ', 'ấ', 'ậ', 'è', 'ẻ', 'ẽ', 'é', 'ẹ', 'ề', 'ể', 'ễ', 'ế', 'ệ', 'ì', 'ỉ', 'ĩ', 'í', 'ị', 'ò', 'ỏ', 'õ', 'ó', 'ọ', 'ồ', 'ổ', 'ỗ', 'ố', 'ộ', 'ờ', 'ở', 'ỡ', 'ớ', 'ợ', 'ù', 'ủ', 'ũ', 'ú', 'ụ', 'ừ', 'ử', 'ữ', 'ứ', 'ự', 'ỳ', 'ỷ', 'ỹ', 'ý', 'ỵ')
        val lower = text.lowercase()
        val viWordCount = lower.split(Regex("\\s+")).count { word ->
            word.any { it in viChars } || word in setOf("chào", "bạn", "tôi", "mình", "không", "có", "rất", "vui", "được", "nghe", "nói", "tiếng", "việt", "anh", "giỏi", "quá", "tốt", "nhé", "nha", "đúng", "rồi", "lỗi", "sửa", "hãy", "thử", "lại", "đang")
        }
        return viWordCount >= 1 || lower.contains("chào") || lower.contains("bạn")
    }

    private fun setNaturalHumanVoice(targetLocale: Locale, isFemale: Boolean) {
        if (tts == null) return
        try {
            val langResult = tts?.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                return
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                val voices = tts?.voices ?: return
                val matchingVoices = voices.filter { 
                    it.locale.language.equals(targetLocale.language, ignoreCase = true)
                }
                if (matchingVoices.isNotEmpty()) {
                    val genderKeyword = if (isFemale) "female" else "male"
                    val oppositeKeyword = if (isFemale) "male" else "female"
                    val genderCode = if (isFemale) "-f" else "-m"
                    val oppositeCode = if (isFemale) "-m" else "-f"
                    
                    val genderFiltered = matchingVoices.filter { voice ->
                        val name = voice.name.lowercase()
                        val features = voice.features?.toString()?.lowercase() ?: ""
                        (name.contains(genderKeyword) || name.contains(genderCode) || features.contains(genderKeyword)) &&
                        !name.contains(oppositeKeyword) && !name.contains(oppositeCode)
                    }
                    val pool = if (genderFiltered.isNotEmpty()) genderFiltered else matchingVoices
                    
                    val bestVoice = pool.maxWithOrNull(compareBy<android.speech.tts.Voice> { voice ->
                        var score = 0
                        val name = voice.name.lowercase()
                        val features = voice.features?.toString()?.lowercase() ?: ""
                        
                        if (name.contains("neural") || name.contains("wavenet") || name.contains("natural") || features.contains("natural")) score += 100
                        if (name.contains("network") || name.contains("online") || name.contains("enhanced") || features.contains("network")) score += 60
                        if (name.contains("iom") || name.contains("sfg") || name.contains("tpd") || name.contains("vic") || name.contains("vid") || name.contains("vie")) score += 40
                        
                        if (voice.quality == android.speech.tts.Voice.QUALITY_VERY_HIGH) score += 50
                        if (voice.quality == android.speech.tts.Voice.QUALITY_HIGH) score += 30
                        if (voice.quality == android.speech.tts.Voice.QUALITY_NORMAL) score += 10
                        
                        if (voice.latency == android.speech.tts.Voice.LATENCY_VERY_LOW || voice.latency == android.speech.tts.Voice.LATENCY_LOW) score += 20
                        if (!voice.isNetworkConnectionRequired) score += 15
                        
                        score
                    })
                    if (bestVoice != null) {
                        tts?.voice = bestVoice
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun speak(text: String) {
        speakWithRate(text, 1.0f)
    }

    fun speakWithRate(text: String, rate: Float = 1.0f, forceEnglish: Boolean = false) {
        if (text.isBlank()) return
        if (isTtsInitialized && tts != null) {
            try {
                val isVi = !forceEnglish && isVietnameseText(text)
                val locale = if (isVi) Locale("vi", "VN") else Locale("en", "US")
                setNaturalHumanVoice(locale, isFemale = _commPartnerGender.value == "female")
                tts?.setPitch(1.0f)
                tts?.setSpeechRate(rate.coerceIn(0.5f, 1.8f))
            } catch (e: Exception) {
                e.printStackTrace()
            }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "UtteranceId_" + System.currentTimeMillis())
        }
    }

    // --- SENTENCE PATTERNS (MẪU CÂU TIẾNG ANH) & QUICK DISPLAY ---
    val allSentencePatterns: StateFlow<List<SentencePattern>> = sentenceDao.getAllSentencePatterns()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _quickDisplayEnabled = MutableStateFlow(
        sharedPrefs.getBoolean(com.example.utils.ReminderAlertManager.KEY_QUICK_DISPLAY_ENABLED, true)
    )
    val quickDisplayEnabled = _quickDisplayEnabled.asStateFlow()

    private val _showWordItem = MutableStateFlow(
        sharedPrefs.getBoolean(com.example.utils.ReminderAlertManager.KEY_QUICK_DISPLAY_SHOW_WORD, true)
    )
    val showWordItem = _showWordItem.asStateFlow()

    private val _showSentenceItem = MutableStateFlow(
        sharedPrefs.getBoolean(com.example.utils.ReminderAlertManager.KEY_QUICK_DISPLAY_SHOW_SENTENCE, true)
    )
    val showSentenceItem = _showSentenceItem.asStateFlow()

    // Lock Screen Learning Card Preferences (Android)
    private val _lockScreenEnabled = MutableStateFlow(
        sharedPrefs.getBoolean(com.example.lockscreen.LockScreenPrefs.KEY_ENABLED, false)
    )
    val lockScreenEnabled = _lockScreenEnabled.asStateFlow()

    private val _lockScreenShowWord = MutableStateFlow(
        sharedPrefs.getBoolean(com.example.lockscreen.LockScreenPrefs.KEY_SHOW_WORD, true)
    )
    val lockScreenShowWord = _lockScreenShowWord.asStateFlow()

    private val _lockScreenShowSentence = MutableStateFlow(
        sharedPrefs.getBoolean(com.example.lockscreen.LockScreenPrefs.KEY_SHOW_SENTENCE, true)
    )
    val lockScreenShowSentence = _lockScreenShowSentence.asStateFlow()

    fun updateLockScreenSettings(
        enabled: Boolean = _lockScreenEnabled.value,
        showWord: Boolean = _lockScreenShowWord.value,
        showSentence: Boolean = _lockScreenShowSentence.value
    ) {
        _lockScreenEnabled.value = enabled
        _lockScreenShowWord.value = showWord
        _lockScreenShowSentence.value = showSentence
        sharedPrefs.edit()
            .putBoolean(com.example.lockscreen.LockScreenPrefs.KEY_ENABLED, enabled)
            .putBoolean(com.example.lockscreen.LockScreenPrefs.KEY_SHOW_WORD, showWord)
            .putBoolean(com.example.lockscreen.LockScreenPrefs.KEY_SHOW_SENTENCE, showSentence)
            .apply()
    }

    private val _featuredSeed = MutableStateFlow(0)
    val featuredSeed = _featuredSeed.asStateFlow()

    fun shuffleFeaturedItems() {
        _featuredSeed.value = _featuredSeed.value + 1
    }

    fun updateQuickDisplaySettings(
        enabled: Boolean = _quickDisplayEnabled.value,
        showWord: Boolean = _showWordItem.value,
        showSentence: Boolean = _showSentenceItem.value
    ) {
        _quickDisplayEnabled.value = enabled
        _showWordItem.value = showWord
        _showSentenceItem.value = showSentence
        sharedPrefs.edit()
            .putBoolean(com.example.utils.ReminderAlertManager.KEY_QUICK_DISPLAY_ENABLED, enabled)
            .putBoolean(com.example.utils.ReminderAlertManager.KEY_QUICK_DISPLAY_SHOW_WORD, showWord)
            .putBoolean(com.example.utils.ReminderAlertManager.KEY_QUICK_DISPLAY_SHOW_SENTENCE, showSentence)
            .apply()
    }

    private fun cacheWordsForQuickDisplay(words: List<Word>) {
        try {
            val arr = JSONArray()
            words.forEach { w ->
                arr.put(
                    JSONObject().apply {
                        put("word", w.word)
                        put("pronunciation", w.pronunciation)
                        put("meaning", w.meaning)
                        put("partOfSpeech", w.displayPartOfSpeech)
                        put("example", w.example)
                        put("translation", w.translation)
                        put("topic", w.topic)
                        put("level", w.level)
                        put("learnedStatus", w.learnedStatus)
                        put("isFavorite", w.isFavorite)
                    }
                )
            }
            sharedPrefs.edit()
                .putString(com.example.utils.ReminderAlertManager.KEY_CACHED_WORDS_JSON, arr.toString())
                .apply()
        } catch (_: Exception) {}
    }

    private fun cacheSentencesForQuickDisplay(sentences: List<SentencePattern>) {
        try {
            val arr = JSONArray()
            sentences.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("structure", s.structure)
                        put("spokenText", s.example.ifBlank { s.spokenStructure })
                        put("pronunciation", s.pronunciation)
                        put("meaning", s.meaning)
                        put("example", s.example)
                        put("exampleTranslation", s.exampleTranslation)
                        put("topic", s.topic)
                        put("level", s.level)
                        put("isFavorite", s.isFavorite)
                    }
                )
            }
            sharedPrefs.edit()
                .putString(com.example.utils.ReminderAlertManager.KEY_CACHED_SENTENCES_JSON, arr.toString())
                .apply()
        } catch (_: Exception) {}
    }

    fun addSentencePattern(item: SentencePattern) {
        viewModelScope.launch(Dispatchers.IO) {
            sentenceDao.insertSentencePattern(item.copy(dateAdded = System.currentTimeMillis()))
            awardXpAndCoins(5, 1)
        }
    }

    fun updateSentencePattern(item: SentencePattern) {
        viewModelScope.launch(Dispatchers.IO) {
            sentenceDao.updateSentencePattern(item)
        }
    }

    fun toggleSentenceFavorite(item: SentencePattern) {
        viewModelScope.launch(Dispatchers.IO) {
            sentenceDao.updateSentencePattern(item.copy(isFavorite = !item.isFavorite))
        }
    }

    fun deleteSentencePattern(item: SentencePattern) {
        viewModelScope.launch(Dispatchers.IO) {
            sentenceDao.deleteSentencePattern(item)
        }
    }

    fun deleteAllSentencePatterns() {
        viewModelScope.launch(Dispatchers.IO) {
            sentenceDao.deleteAllSentencePatterns()
        }
    }

    fun resetDefaultSentencePatterns() {
        viewModelScope.launch(Dispatchers.IO) {
            importSentencePatternsWithOverwrite(InitialSentencePatterns.defaultList)
        }
    }

    fun importSentencePatternsWithOverwrite(items: List<SentencePattern>): ImportResult {
        var newCount = 0
        var dupCount = 0
        var errorCount = 0

        val existingMap = allSentencePatterns.value.associateBy { it.structure.lowercase().trim() }
        val toInsert = mutableListOf<SentencePattern>()
        val toUpdate = mutableListOf<SentencePattern>()

        for (item in items) {
            val key = item.structure.lowercase().trim()
            if (key.isBlank() || item.meaning.isBlank()) {
                errorCount++
                continue
            }
            val old = existingMap[key]
            if (old != null) {
                toUpdate.add(
                    old.copy(
                        pronunciation = item.pronunciation.ifBlank { old.pronunciation },
                        meaning = item.meaning.ifBlank { old.meaning },
                        example = item.example.ifBlank { old.example },
                        exampleTranslation = item.exampleTranslation.ifBlank { old.exampleTranslation },
                        topic = item.topic.ifBlank { old.topic },
                        level = item.level.ifBlank { old.level },
                        dateAdded = System.currentTimeMillis()
                    )
                )
                dupCount++
            } else {
                toInsert.add(item.copy(dateAdded = System.currentTimeMillis()))
                newCount++
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            toUpdate.forEach { sentenceDao.updateSentencePattern(it) }
            if (toInsert.isNotEmpty()) sentenceDao.insertSentencePatterns(toInsert)
            if (newCount > 0 || dupCount > 0) {
                awardXpAndCoins((newCount + dupCount) * 5, newCount + dupCount)
            }
        }
        return ImportResult(success = newCount, duplicates = dupCount, errors = errorCount)
    }

    fun importSentencesFromText(rawText: String): ImportResult = try {
        val rows = parseCsvText(rawText)
        val (parsed, parseErrors) = com.example.utils.SentenceFileHelper.parseRowsToSentencePatterns(rows)
        if (parsed.isEmpty()) {
            ImportResult(0, 0, parseErrors, errorMsg = "Không tìm thấy dòng mẫu câu hợp lệ nào.")
        } else {
            val res = importSentencePatternsWithOverwrite(parsed)
            ImportResult(res.success, res.duplicates, res.errors + parseErrors)
        }
    } catch (e: Exception) {
        ImportResult(0, 0, 1, errorMsg = e.localizedMessage)
    }

    fun processSentenceImportFromUri(context: android.content.Context, uri: android.net.Uri): ImportResult {
        return try {
            val rows = com.example.utils.VocabFileHelper.parseUploadedFile(context, uri)
            val (parsed, parseErrors) = com.example.utils.SentenceFileHelper.parseRowsToSentencePatterns(rows)
            if (parsed.isEmpty()) {
                return ImportResult(
                    0, 0, parseErrors,
                    errorMsg = if (rows.isEmpty()) {
                        "File rỗng hoặc không đúng định dạng TXT / Word (.docx) / Excel (.xlsx)!"
                    } else {
                        "Không tìm thấy dữ liệu mẫu câu hợp lệ trong file!"
                    }
                )
            }
            val res = importSentencePatternsWithOverwrite(parsed)
            ImportResult(res.success, res.duplicates, res.errors + parseErrors)
        } catch (e: Exception) {
            ImportResult(0, 0, 1, errorMsg = "Lỗi khi đọc file mẫu câu: ${e.localizedMessage}")
        }
    }

    fun exportAndShareSentencePatterns(
        context: android.content.Context,
        format: String = com.example.utils.SentenceFileHelper.FORMAT_EXCEL
    ) {
        viewModelScope.launch {
            com.example.utils.SentenceFileHelper.exportSentenceFile(
                context = context,
                items = allSentencePatterns.value,
                format = format
            )
        }
    }

    override fun onCleared() {
        flushStudyTimeNow()
        tts?.shutdown()
        super.onCleared()
    }

    val allWords: StateFlow<List<Word>> = repository.allWords
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteWords: StateFlow<List<Word>> = repository.favoriteWords
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _streakCount = MutableStateFlow(
        sharedPrefs.getInt("real_streak_count", 1).coerceAtLeast(1)
    )

    val userProfile: StateFlow<UserProfile> = combine(
        repository.userProfile.map { it ?: UserProfile(streak = _streakCount.value) }.catch { emit(UserProfile(streak = _streakCount.value)) },
        _streakCount
    ) { profile, savedStreak ->
        val effectiveStreak = maxOf(profile.streak, savedStreak).coerceAtLeast(1)
        if (profile.streak != effectiveStreak) {
            profile.copy(streak = effectiveStreak)
        } else {
            profile
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserProfile(streak = _streakCount.value)
    )

    val reviewQueue: StateFlow<List<Word>> = repository.getWordsForReview(System.currentTimeMillis())
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedTopic = MutableStateFlow("All")
    val selectedTopic = _selectedTopic.asStateFlow()

    private val _selectedLevel = MutableStateFlow("All")
    val selectedLevel = _selectedLevel.asStateFlow()

    private val _selectedPartOfSpeech = MutableStateFlow("All")
    val selectedPartOfSpeech = _selectedPartOfSpeech.asStateFlow()

    // Combined filtered words
    val filteredWords: StateFlow<List<Word>> = combine(
        allWords, _searchQuery, _selectedTopic, _selectedLevel, _selectedPartOfSpeech
    ) { words, query, topic, level, posFilter ->
        words.filter { word ->
            val posDisplay = word.displayPartOfSpeech
            val matchesQuery = word.word.contains(query, ignoreCase = true) ||
                    word.meaning.contains(query, ignoreCase = true) ||
                    word.topic.contains(query, ignoreCase = true) ||
                    posDisplay.contains(query, ignoreCase = true)
            
            val matchesTopic = topic == "All" || word.topic.equals(topic, ignoreCase = true)
            val matchesLevel = level == "All" || word.level.equals(level, ignoreCase = true)
            val matchesPos = posFilter == "All" ||
                    posDisplay.contains(posFilter, ignoreCase = true) ||
                    word.shortPartOfSpeechSymbol.equals(posFilter, ignoreCase = true)
            
            matchesQuery && matchesTopic && matchesLevel && matchesPos
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Unique topics list
    val topics: StateFlow<List<String>> = allWords.map { words ->
        listOf("All") + words.map { it.topic }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    // AI Status
    private val _aiState = MutableStateFlow<AiState>(AiState.Idle)
    val aiState = _aiState.asStateFlow()

    private val _selectedTheme = MutableStateFlow(
        application.getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getString("selected_theme", "blue") ?: "blue"
    )
    val selectedTheme = _selectedTheme.asStateFlow()

    fun updateTheme(theme: String) {
        _selectedTheme.value = theme
        getApplication<Application>()
            .getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putString("selected_theme", theme)
            .apply()
    }

    // --- REAL STUDY TIME & ACTIVITY TRACKING (SYSTEM CLOCK) ---
    private val _currentSessionSeconds = MutableStateFlow(1L)
    val currentSessionSeconds = _currentSessionSeconds.asStateFlow()

    private val _todayStudySeconds = MutableStateFlow(1L)
    val todayStudySeconds = _todayStudySeconds.asStateFlow()

    private val _weekStudySeconds = MutableStateFlow(1L)
    val weekStudySeconds = _weekStudySeconds.asStateFlow()

    private val _monthStudySeconds = MutableStateFlow(1L)
    val monthStudySeconds = _monthStudySeconds.asStateFlow()

    private val _totalTrackedDays = MutableStateFlow(1)
    val totalTrackedDays = _totalTrackedDays.asStateFlow()

    private val _allTimeStudySeconds = MutableStateFlow(1L)
    val allTimeStudySeconds = _allTimeStudySeconds.asStateFlow()

    private val _last7DaysStudyList = MutableStateFlow<List<Pair<String, Long>>>(emptyList())
    val last7DaysStudyList = _last7DaysStudyList.asStateFlow()

    private val _totalReviewsCompleted = MutableStateFlow(sharedPrefs.getInt("real_total_reviews_completed", 0))
    val totalReviewsCompleted = _totalReviewsCompleted.asStateFlow()

    private val _todayReviewsCompleted = MutableStateFlow(0)
    val todayReviewsCompleted = _todayReviewsCompleted.asStateFlow()

    private val dailyStudyMap = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val dailyReviewsMap = java.util.concurrent.ConcurrentHashMap<String, Int>()

    @Volatile
    private var isAppInForeground: Boolean = true
    @Volatile
    private var wasAppStopped: Boolean = false
    @Volatile
    private var sessionStartSystemMs: Long = System.currentTimeMillis()
    @Volatile
    private var sessionDateKey: String = ""
    @Volatile
    private var baseTodaySecondsAtSessionStart: Long = 0L

    private fun getTodayDateKey(systemTimeMs: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = systemTimeMs
        }
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    private fun formatDateKey(cal: java.util.Calendar): String {
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    private fun formatDayMonthLabel(cal: java.util.Calendar): String {
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        return String.format(Locale.US, "%02d/%02d", day, month)
    }

    private fun getOffsetDateKey(systemTimeMs: Long, dayOffset: Int): String {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = systemTimeMs
            add(java.util.Calendar.DAY_OF_YEAR, dayOffset)
        }
        return formatDateKey(cal)
    }

    private fun checkAndAdvanceDailyStreak(systemTimeMs: Long = System.currentTimeMillis()) {
        val todayKey = getTodayDateKey(systemTimeMs)
        val yesterdayKey = getOffsetDateKey(systemTimeMs, -1)
        val twoDaysAgoKey = getOffsetDateKey(systemTimeMs, -2)

        val savedStreak = sharedPrefs.getInt("real_streak_count", 0)
        val lastDateKey = sharedPrefs.getString("real_streak_last_date_key", "") ?: ""

        val newStreak: Int = when {
            lastDateKey == todayKey -> {
                // Reopened app on the same day: keep accumulated streak, never reset
                savedStreak.coerceAtLeast(1)
            }
            lastDateKey == yesterdayKey -> {
                // Consecutive day: increment streak by 1
                savedStreak.coerceAtLeast(1) + 1
            }
            lastDateKey.isEmpty() -> {
                // First time initializing streak
                savedStreak.coerceAtLeast(1)
            }
            lastDateKey == twoDaysAgoKey && _streakFreezeCount.value > 0 -> {
                // Missed 1 day but protected by Streak Freeze
                useStreakFreeze()
                savedStreak.coerceAtLeast(1) + 1
            }
            else -> {
                // Interrupted for >= 1 full day without freeze: reset to 1
                1
            }
        }

        _streakCount.value = newStreak
        sharedPrefs.edit()
            .putInt("real_streak_count", newStreak)
            .putString("real_streak_last_date_key", todayKey)
            .commit()

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val dbProfile = repository.getUserProfileOnce()
                val finalStreak = if (lastDateKey.isEmpty() && dbProfile.streak > newStreak) {
                    dbProfile.streak
                } else {
                    newStreak
                }
                if (finalStreak != _streakCount.value) {
                    _streakCount.value = finalStreak
                    sharedPrefs.edit()
                        .putInt("real_streak_count", finalStreak)
                        .putString("real_streak_last_date_key", todayKey)
                        .commit()
                }
                if (dbProfile.streak != finalStreak || dbProfile.lastActiveDate == 0L) {
                    repository.saveUserProfile(
                        dbProfile.copy(
                            streak = finalStreak,
                            lastActiveDate = systemTimeMs
                        )
                    )
                }
            } catch (_: Exception) {}
        }
    }

    private fun loadRealDailyMaps() {
        val studyJsonStr = sharedPrefs.getString("real_daily_study_log_v1", "{}") ?: "{}"
        try {
            val json = JSONObject(studyJsonStr)
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = json.optLong(k, 0L).coerceAtLeast(0L)
                if (v > 0L) {
                    val existing = dailyStudyMap[k] ?: 0L
                    if (v > existing) {
                        dailyStudyMap[k] = v
                    }
                }
            }
        } catch (_: Exception) {}

        val nowMs = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
        for (i in 0 until 30) {
            val c = cal.clone() as java.util.Calendar
            c.add(java.util.Calendar.DAY_OF_YEAR, -i)
            val dKey = formatDateKey(c)
            val savedDayBackup = sharedPrefs.getLong("real_today_seconds_$dKey", 0L)
            if (savedDayBackup > (dailyStudyMap[dKey] ?: 0L)) {
                dailyStudyMap[dKey] = savedDayBackup
            }
        }

        val todayKey = getTodayDateKey(nowMs)
        val savedAllTimeBackup = sharedPrefs.getLong("real_all_time_study_seconds", 0L)
        val currentMapSum = dailyStudyMap.values.sum()
        if (savedAllTimeBackup > currentMapSum) {
            val diff = savedAllTimeBackup - currentMapSum
            dailyStudyMap[todayKey] = (dailyStudyMap[todayKey] ?: 0L) + diff
        }

        val reviewsJsonStr = sharedPrefs.getString("real_daily_reviews_log_v1", "{}") ?: "{}"
        try {
            val json = JSONObject(reviewsJsonStr)
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                dailyReviewsMap[k] = json.optInt(k, 0).coerceAtLeast(0)
            }
        } catch (_: Exception) {}
    }

    private fun saveRealDailyStudyMap(commitNow: Boolean = false) {
        try {
            val todayKey = getTodayDateKey()
            val previouslySavedToday = sharedPrefs.getLong("real_today_seconds_$todayKey", 0L)
            val todaySec = maxOf(dailyStudyMap[todayKey] ?: 0L, previouslySavedToday)
            if (todaySec > 0L) {
                dailyStudyMap[todayKey] = todaySec
            }
            val previouslySavedAllTime = sharedPrefs.getLong("real_all_time_study_seconds", 0L)
            val allTimeSec = maxOf(dailyStudyMap.values.sum(), previouslySavedAllTime, todaySec)
            val json = JSONObject()
            for ((k, v) in dailyStudyMap) {
                json.put(k, v)
            }
            val editor = sharedPrefs.edit()
                .putString("real_daily_study_log_v1", json.toString())
                .putLong("real_today_seconds_$todayKey", todaySec)
                .putLong("real_week_seconds", _weekStudySeconds.value)
                .putLong("real_month_seconds", _monthStudySeconds.value)
                .putLong("real_all_time_study_seconds", allTimeSec)
            if (commitNow) {
                editor.commit()
            } else {
                editor.apply()
            }
        } catch (_: Exception) {}
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        val nowSystemMs = System.currentTimeMillis()
        if (inForeground) {
            if (wasAppStopped || !isAppInForeground) {
                // Reopened app after closing/stopping: reload saved daily totals and reset ONLY current session timer
                loadRealDailyMaps()
                checkAndAdvanceDailyStreak(nowSystemMs)
                val todayStr = getTodayDateKey(nowSystemMs)
                sessionDateKey = todayStr
                baseTodaySecondsAtSessionStart = dailyStudyMap[todayStr] ?: 0L
                sessionStartSystemMs = nowSystemMs
                _currentSessionSeconds.value = 1L
                dailyStudyMap[todayStr] = baseTodaySecondsAtSessionStart + 1L
                wasAppStopped = false
                isAppInForeground = true
                refreshRealStudyAggregates(todayStr, nowSystemMs)
                saveRealDailyStudyMap(commitNow = true)
            }
        } else {
            advanceStudyTimer(nowSystemMs)
            isAppInForeground = false
            wasAppStopped = true
            saveRealDailyStudyMap(commitNow = true)
        }
    }

    fun flushStudyTimeNow() {
        val nowSystemMs = System.currentTimeMillis()
        advanceStudyTimer(nowSystemMs)
        saveRealDailyStudyMap(commitNow = true)
    }

    private fun advanceStudyTimer(nowSystemMs: Long): String {
        val todayStr = getTodayDateKey(nowSystemMs)
        if (!isAppInForeground) {
            return todayStr
        }

        if (sessionDateKey.isEmpty()) {
            sessionDateKey = todayStr
            baseTodaySecondsAtSessionStart = dailyStudyMap[todayStr] ?: 0L
            sessionStartSystemMs = nowSystemMs
        } else if (todayStr != sessionDateKey) {
            // System clock crossed midnight into a new day: advance daily streak and start accumulating for the new day
            checkAndAdvanceDailyStreak(nowSystemMs)
            sessionDateKey = todayStr
            baseTodaySecondsAtSessionStart = dailyStudyMap[todayStr] ?: 0L
            sessionStartSystemMs = nowSystemMs
        }

        val elapsedSessionSec = if (nowSystemMs >= sessionStartSystemMs) {
            ((nowSystemMs - sessionStartSystemMs) / 1000L) + 1L
        } else {
            sessionStartSystemMs = nowSystemMs - (_currentSessionSeconds.value * 1000L)
            _currentSessionSeconds.value
        }

        _currentSessionSeconds.value = elapsedSessionSec.coerceAtLeast(1L)
        val newTodayTotal = maxOf(
            dailyStudyMap[todayStr] ?: 0L,
            baseTodaySecondsAtSessionStart + _currentSessionSeconds.value
        )
        dailyStudyMap[todayStr] = newTodayTotal
        refreshRealStudyAggregates(todayStr, nowSystemMs)
        return todayStr
    }

    private fun recordRealReviewCompleted() {
        val todayStr = getTodayDateKey()
        val updatedToday = (dailyReviewsMap[todayStr] ?: 0) + 1
        dailyReviewsMap[todayStr] = updatedToday
        _todayReviewsCompleted.value = updatedToday

        val updatedTotal = _totalReviewsCompleted.value + 1
        _totalReviewsCompleted.value = updatedTotal

        try {
            val json = JSONObject()
            for ((k, v) in dailyReviewsMap) {
                json.put(k, v)
            }
            sharedPrefs.edit()
                .putString("real_daily_reviews_log_v1", json.toString())
                .putInt("real_total_reviews_completed", updatedTotal)
                .apply()
        } catch (_: Exception) {}
    }

    private fun refreshRealStudyAggregates(todayStr: String, systemTimeMs: Long = System.currentTimeMillis()) {
        val todaySec = (dailyStudyMap[todayStr] ?: 0L).coerceAtLeast(_currentSessionSeconds.value)
        dailyStudyMap[todayStr] = todaySec

        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = systemTimeMs
        }

        var sum7Days = 0L
        val last7List = mutableListOf<Pair<String, Long>>()
        for (i in 6 downTo 0) {
            val c = cal.clone() as java.util.Calendar
            c.add(java.util.Calendar.DAY_OF_YEAR, -i)
            val dKey = formatDateKey(c)
            val dLabel = if (i == 0) "H.Nay" else formatDayMonthLabel(c)
            val sec = dailyStudyMap[dKey] ?: 0L
            sum7Days += sec
            last7List.add(dLabel to sec)
        }

        var sum30Days = 0L
        for (i in 0 until 30) {
            val c = cal.clone() as java.util.Calendar
            c.add(java.util.Calendar.DAY_OF_YEAR, -i)
            val dKey = formatDateKey(c)
            sum30Days += (dailyStudyMap[dKey] ?: 0L)
        }

        val allTime = dailyStudyMap.values.sum().coerceAtLeast(todaySec)
        val activeDays = dailyStudyMap.count { it.value > 0L }.coerceAtLeast(1)

        _todayStudySeconds.value = todaySec
        _weekStudySeconds.value = sum7Days.coerceAtLeast(todaySec)
        _monthStudySeconds.value = sum30Days.coerceAtLeast(todaySec)
        _allTimeStudySeconds.value = allTime
        _totalTrackedDays.value = activeDays
        _last7DaysStudyList.value = last7List
        _todayReviewsCompleted.value = dailyReviewsMap[todayStr] ?: 0
    }

    private fun initStudyTimeTracker() {
        loadRealDailyMaps()
        val nowSystemMs = System.currentTimeMillis()
        checkAndAdvanceDailyStreak(nowSystemMs)
        val initialTodayStr = getTodayDateKey(nowSystemMs)
        sessionDateKey = initialTodayStr
        baseTodaySecondsAtSessionStart = dailyStudyMap[initialTodayStr] ?: 0L
        sessionStartSystemMs = nowSystemMs
        _currentSessionSeconds.value = 1L
        dailyStudyMap[initialTodayStr] = baseTodaySecondsAtSessionStart + 1L
        refreshRealStudyAggregates(initialTodayStr, nowSystemMs)
        saveRealDailyStudyMap(commitNow = true)

        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000L)
                val tickNowMs = System.currentTimeMillis()
                advanceStudyTimer(tickNowMs)
                checkForegroundReminderTrigger(tickNowMs)
                withContext(Dispatchers.IO) {
                    saveRealDailyStudyMap(commitNow = true)
                }
            }
        }
    }

    private fun checkForegroundReminderTrigger(nowSystemMs: Long) {
        if (!_isReminderEnabled.value) return
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowSystemMs }
        val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val m = cal.get(java.util.Calendar.MINUTE)
        val s = cal.get(java.util.Calendar.SECOND)
        if (h == _reminderHour.value && m == _reminderMinute.value && s in 0..3) {
            val todayKey = getTodayDateKey(nowSystemMs)
            if (com.example.utils.ReminderAlertManager.shouldTriggerForMinute(todayKey, h, m)) {
                com.example.utils.ReminderAlertManager.triggerReminderAlert(
                    context = getApplication(),
                    type = _reminderType.value,
                    soundSource = _reminderSoundSource.value,
                    customMessage = _reminderCustomMessage.value
                )
            }
        }
    }

    fun formatStudyDuration(seconds: Long): String {
        if (seconds <= 0L) return "1 giây"
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val remainingSecs = seconds % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}p ${remainingSecs}s"
            minutes > 0 -> "${minutes} phút ${remainingSecs}s"
            else -> "${remainingSecs} giây"
        }
    }

    fun getDailyAverageStudyDuration(): String {
        val days = _totalTrackedDays.value.coerceAtLeast(1)
        val dailySec = _allTimeStudySeconds.value / days
        return formatStudyDuration(dailySec) + " / ngày"
    }

    fun getWeeklyAverageStudyDuration(): String {
        val trackedWeeks = ((_totalTrackedDays.value - 1) / 7 + 1).coerceAtLeast(1)
        val weeklySec = _allTimeStudySeconds.value / trackedWeeks
        return formatStudyDuration(weeklySec) + " / tuần"
    }

    fun getMonthlyAverageStudyDuration(): String {
        val trackedMonths = ((_totalTrackedDays.value - 1) / 30 + 1).coerceAtLeast(1)
        val monthlySec = _allTimeStudySeconds.value / trackedMonths
        return formatStudyDuration(monthlySec) + " / tháng"
    }

    // --- COINS SHOP & BOOSTER STATES ---
    private val _boosterActionsLeft = MutableStateFlow<Int>(sharedPrefs.getInt("booster_actions_left", 0))
    val boosterActionsLeft = _boosterActionsLeft.asStateFlow()

    private val _streakFreezeCount = MutableStateFlow<Int>(sharedPrefs.getInt("streak_freeze_count", 0))
    val streakFreezeCount = _streakFreezeCount.asStateFlow()

    private val _aiPassCount = MutableStateFlow<Int>(sharedPrefs.getInt("ai_pass_count", 0))
    val aiPassCount = _aiPassCount.asStateFlow()

    private val _unlockedThemes = MutableStateFlow<Set<String>>(
        sharedPrefs.getStringSet("unlocked_themes", setOf("blue", "green", "purple", "orange")) ?: setOf("blue", "green", "purple", "orange")
    )
    val unlockedThemes = _unlockedThemes.asStateFlow()

    init {
        try {
            initStudyTimeTracker()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    // --- STUDY REMINDER STATES ---
    private val _isReminderEnabled = MutableStateFlow<Boolean>(sharedPrefs.getBoolean("reminder_enabled", false))
    val isReminderEnabled = _isReminderEnabled.asStateFlow()

    private val _reminderType = MutableStateFlow<String>(sharedPrefs.getString("reminder_type", "popup") ?: "popup")
    val reminderType = _reminderType.asStateFlow()

    private val _reminderHour = MutableStateFlow<Int>(sharedPrefs.getInt("reminder_hour", 20))
    val reminderHour = _reminderHour.asStateFlow()

    private val _reminderMinute = MutableStateFlow<Int>(sharedPrefs.getInt("reminder_minute", 0))
    val reminderMinute = _reminderMinute.asStateFlow()

    private val _reminderSoundSource = MutableStateFlow<String>(
        sharedPrefs.getString("reminder_sound_source", com.example.utils.ReminderAlertManager.SOUND_SOURCE_ALARM)
            ?: com.example.utils.ReminderAlertManager.SOUND_SOURCE_ALARM
    )
    val reminderSoundSource = _reminderSoundSource.asStateFlow()

    private val _reminderMp3Name = MutableStateFlow<String>(
        sharedPrefs.getString("reminder_mp3_name", "") ?: ""
    )
    val reminderMp3Name = _reminderMp3Name.asStateFlow()

    private val _reminderHasRecording = MutableStateFlow<Boolean>(
        sharedPrefs.getBoolean("reminder_has_recording", false) ||
            com.example.utils.ReminderAlertManager.hasRecordedVoice(application)
    )
    val reminderHasRecording = _reminderHasRecording.asStateFlow()

    private val _reminderCustomMessage = MutableStateFlow<String>(
        sharedPrefs.getString(
            "reminder_custom_message",
            "Hãy dành 5-10 phút ôn luyện từ vựng hôm nay để duy trì chuỗi lửa Streak và nhớ từ vựng vĩnh viễn nhé! 🔥"
        ) ?: "Hãy dành 5-10 phút ôn luyện từ vựng hôm nay để duy trì chuỗi lửa Streak và nhớ từ vựng vĩnh viễn nhé! 🔥"
    )
    val reminderCustomMessage = _reminderCustomMessage.asStateFlow()

    fun updateReminderSettings(
        enabled: Boolean,
        type: String,
        hour: Int,
        minute: Int,
        soundSource: String = _reminderSoundSource.value,
        customMessage: String = _reminderCustomMessage.value
    ) {
        _isReminderEnabled.value = enabled
        _reminderType.value = type
        _reminderHour.value = hour
        _reminderMinute.value = minute
        _reminderSoundSource.value = soundSource
        _reminderCustomMessage.value = customMessage
        sharedPrefs.edit()
            .putBoolean("reminder_enabled", enabled)
            .putString("reminder_type", type)
            .putInt("reminder_hour", hour)
            .putInt("reminder_minute", minute)
            .putString("reminder_sound_source", soundSource)
            .putString("reminder_custom_message", customMessage)
            .apply()

        if (enabled) {
            com.example.utils.ReminderScheduler.scheduleReminder(
                context = getApplication(),
                hour = hour,
                minute = minute,
                type = type,
                soundSource = soundSource,
                customMessage = customMessage
            )
        } else {
            com.example.utils.ReminderScheduler.cancelReminder(getApplication())
        }
    }

    fun updateReminderMp3File(fileName: String) {
        _reminderMp3Name.value = fileName
        _reminderSoundSource.value = com.example.utils.ReminderAlertManager.SOUND_SOURCE_MP3
        sharedPrefs.edit()
            .putString("reminder_mp3_name", fileName)
            .putString("reminder_sound_source", com.example.utils.ReminderAlertManager.SOUND_SOURCE_MP3)
            .apply()
        if (_isReminderEnabled.value) {
            com.example.utils.ReminderScheduler.scheduleReminder(
                context = getApplication(),
                hour = _reminderHour.value,
                minute = _reminderMinute.value,
                type = _reminderType.value,
                soundSource = _reminderSoundSource.value,
                customMessage = _reminderCustomMessage.value
            )
        }
    }

    fun updateReminderHasRecording(hasRecording: Boolean) {
        _reminderHasRecording.value = hasRecording
        if (hasRecording) {
            _reminderSoundSource.value = com.example.utils.ReminderAlertManager.SOUND_SOURCE_RECORDED
            sharedPrefs.edit()
                .putBoolean("reminder_has_recording", true)
                .putString("reminder_sound_source", com.example.utils.ReminderAlertManager.SOUND_SOURCE_RECORDED)
                .apply()
        } else {
            sharedPrefs.edit()
                .putBoolean("reminder_has_recording", false)
                .apply()
        }
        if (_isReminderEnabled.value) {
            com.example.utils.ReminderScheduler.scheduleReminder(
                context = getApplication(),
                hour = _reminderHour.value,
                minute = _reminderMinute.value,
                type = _reminderType.value,
                soundSource = _reminderSoundSource.value,
                customMessage = _reminderCustomMessage.value
            )
        }
    }

    // --- GAME SOUND SETTINGS ---
    private val _isGameSoundEnabled = MutableStateFlow<Boolean>(
        sharedPrefs.getBoolean("game_sound_enabled", true).also {
            com.example.util.DuelSoundEffectManager.setSoundEnabled(application, it)
        }
    )
    val isGameSoundEnabled = _isGameSoundEnabled.asStateFlow()

    fun updateGameSoundEnabled(enabled: Boolean) {
        _isGameSoundEnabled.value = enabled
        com.example.util.DuelSoundEffectManager.setSoundEnabled(getApplication(), enabled)
    }

    fun buyDoubleXpBooster(): Boolean {
        val profile = userProfile.value
        val cost = 50
        if (profile.coins >= cost) {
            viewModelScope.launch {
                val dbProfile = repository.getUserProfileOnce()
                val newCoins = (dbProfile.coins - cost).coerceAtLeast(0)
                repository.saveUserProfile(dbProfile.copy(coins = newCoins, streak = maxOf(dbProfile.streak, _streakCount.value)))
                _boosterActionsLeft.value += 5 // Add 5 boosted learning sessions/words
                sharedPrefs.edit().putInt("booster_actions_left", _boosterActionsLeft.value).apply()
            }
            return true
        }
        return false
    }

    fun buyStreakFreeze(): Boolean {
        val profile = userProfile.value
        val cost = 100
        if (profile.coins >= cost) {
            viewModelScope.launch {
                val dbProfile = repository.getUserProfileOnce()
                val newCoins = (dbProfile.coins - cost).coerceAtLeast(0)
                repository.saveUserProfile(dbProfile.copy(coins = newCoins, streak = maxOf(dbProfile.streak, _streakCount.value)))
                _streakFreezeCount.value += 1
                sharedPrefs.edit().putInt("streak_freeze_count", _streakFreezeCount.value).apply()
            }
            return true
        }
        return false
    }

    fun buyAiPass(): Boolean {
        val profile = userProfile.value
        val cost = 80
        if (profile.coins >= cost) {
            viewModelScope.launch {
                val dbProfile = repository.getUserProfileOnce()
                val newCoins = (dbProfile.coins - cost).coerceAtLeast(0)
                repository.saveUserProfile(dbProfile.copy(coins = newCoins, streak = maxOf(dbProfile.streak, _streakCount.value)))
                _aiPassCount.value += 3 // Buy 3 free premium AI suggestions
                sharedPrefs.edit().putInt("ai_pass_count", _aiPassCount.value).apply()
            }
            return true
        }
        return false
    }

    fun buyTheme(themeId: String, cost: Int): Boolean {
        val profile = userProfile.value
        if (profile.coins >= cost && !_unlockedThemes.value.contains(themeId)) {
            viewModelScope.launch {
                val dbProfile = repository.getUserProfileOnce()
                val newCoins = (dbProfile.coins - cost).coerceAtLeast(0)
                repository.saveUserProfile(dbProfile.copy(coins = newCoins, streak = maxOf(dbProfile.streak, _streakCount.value)))
                val newSet = _unlockedThemes.value + themeId
                _unlockedThemes.value = newSet
                sharedPrefs.edit().putStringSet("unlocked_themes", newSet).apply()
            }
            return true
        }
        return false
    }

    fun useAiPass(): Boolean {
        if (_aiPassCount.value > 0) {
            _aiPassCount.value -= 1
            sharedPrefs.edit().putInt("ai_pass_count", _aiPassCount.value).apply()
            return true
        }
        return false
    }

    fun useStreakFreeze(): Boolean {
        if (_streakFreezeCount.value > 0) {
            _streakFreezeCount.value -= 1
            sharedPrefs.edit().putInt("streak_freeze_count", _streakFreezeCount.value).apply()
            return true
        }
        return false
    }

    private val _themeMode = MutableStateFlow(
        application.getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getString("theme_mode", "system") ?: "system"
    )
    val themeMode = _themeMode.asStateFlow()

    fun updateThemeMode(mode: String) {
        _themeMode.value = mode
        getApplication<Application>()
            .getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putString("theme_mode", mode)
            .apply()
    }

    // --- CHAT AI & CUSTOM API KEY INTEGRATION ---
    private val _userGeminiApiKey = MutableStateFlow(
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getString("user_gemini_api_key", "") ?: ""
    )
    val userGeminiApiKey = _userGeminiApiKey.asStateFlow()

    fun updateUserGeminiApiKey(key: String) {
        _userGeminiApiKey.value = key
        getApplication<Application>()
            .getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putString("user_gemini_api_key", key)
            .apply()
    }

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                content = "Xin chào! Tôi là Trợ lý AI học tiếng Anh. Bạn có thể hỏi bất kỳ điều gì về từ vựng, ngữ pháp, sửa lỗi câu hoặc dịch thuật. Tôi sẽ giải đáp nhanh, chính xác và vào đúng trọng tâm câu hỏi của bạn! 🎯",
                isUser = false
            )
        )
    )
    val chatMessages = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading = _isChatLoading.asStateFlow()

    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        
        val userMsg = ChatMessage(content = text, isUser = true)
        _chatMessages.value = _chatMessages.value + userMsg
        _isChatLoading.value = true

        viewModelScope.launch {
            var apiKey = _userGeminiApiKey.value
            var usingPass = false
            if (apiKey.isBlank()) {
                if (_aiPassCount.value > 0) {
                    usingPass = true
                    apiKey = com.example.BuildConfig.GEMINI_API_KEY
                } else {
                    val errorMsg = ChatMessage(
                        content = "⚠️ Bạn chưa cấu hình API Key và không có Vé AI Gemini. Vui lòng vào Cài đặt để thêm API Key Gemini cá nhân, hoặc đổi Xu Vàng lấy Vé AI Gemini tại Cửa Hàng (nhấp vào biểu tượng Xu trên trang chủ)! 🪙",
                        isUser = false
                    )
                    _chatMessages.value = _chatMessages.value + errorMsg
                    _isChatLoading.value = false
                    return@launch
                }
            }

            // System instruction forcing Gemini to answer directly, in deep detail, and strictly without * or # symbols
            val systemInstructionContent = com.example.api.Content(
                parts = listOf(
                    com.example.api.Part(
                        text = """
                            Bạn là Trợ lý AI chuyên gia tiếng Anh cao cấp, giải thích sâu sắc, cặn kẽ và chuẩn mực.
                            
                            YÊU CẦU CỐT LÕI: TRẢ LỜI NHANH CHÓNG, ĐÚNG TRỌNG TÂM VÀ GIẢI THÍCH THẬT CHI TIẾT, RÕ RÀNG.
                            
                            1. TUYỆT ĐỐI BỎ CÁC KÝ HIỆU * VÀ #:
                               - TUYỆT ĐỐI KHÔNG dùng dấu sao (*) hoặc hai dấu sao (**) để in đậm, in nghiêng hay liệt kê.
                               - TUYỆT ĐỐI KHÔNG dùng dấu thăng (#, ##, ###) để làm tiêu đề.
                               - Chỉ sử dụng văn bản thuần túy (plain text).
                               - Khi liệt kê các ý hoặc ví dụ: dùng dấu gạch ngang (-) hoặc số thứ tự (1, 2, 3...).
                               - Khi muốn làm nổi bật từ vựng hay cụm từ: đặt trong dấu ngoặc kép "..." hoặc viết hoa.
                            
                            2. TRẢ LỜI ĐẦY ĐỦ VÀ RẤT CHI TIẾT:
                               - Không chào hỏi xã giao, không mở bài lan man, không kết bài sáo rỗng. Bắt đầu ngay vào nội dung giải đáp.
                               - Tra từ / cụm từ:
                                 + Định nghĩa chi tiết các nét nghĩa phổ biến nhất.
                                 + Phiên âm IPA chuẩn Anh-Mỹ và từ loại cụ thể.
                                 + Các câu ví dụ sinh động, thực tế kèm dịch nghĩa tiếng Việt đầy đủ.
                                 + Các cụm từ hay đi kèm (collocations), từ đồng nghĩa (synonyms), từ trái nghĩa (antonyms).
                                 + Lưu ý ngữ cảnh sử dụng (văn phong trang trọng hay thân mật, văn viết hay văn nói).
                               - Phân biệt các từ hay nhầm lẫn:
                                 + Phân tích chi tiết bản chất khác biệt của từng từ.
                                 + Các mục đối chiếu rõ ràng kèm các cặp ví dụ so sánh trực quan.
                                 + Mẹo ghi nhớ dễ hiểu để không bị nhầm lẫn.
                               - Sửa lỗi câu:
                                 + Chỉ rõ từng vị trí bị lỗi (từ vựng, thì, cấu trúc, giới từ...).
                                 + Đưa ra câu đã sửa hoàn chỉnh, chuẩn ngữ pháp và văn phong tự nhiên.
                                 + Giải thích chi tiết quy tắc ngữ pháp và lý do tại sao phải sửa như vậy.
                               - Dịch thuật:
                                 + Bản dịch chính xác, tự nhiên và gãy gọn nhất.
                                 + Phân tích chi tiết các từ vựng đắt giá và cấu trúc hay trong câu.
                                 + Gợi ý thêm cách dịch tương đương nếu có ngữ cảnh khác.
                               - Ngữ pháp:
                                 + Trình bày chi tiết công thức, cách dùng, dấu hiệu nhận biết và các trường hợp ngoại lệ.
                                 + Ví dụ phong phú cho từng trường hợp.
                            
                            3. TRÌNH BÀY MẠCH LẠC:
                               - Sử dụng các dòng trống giữa các phần để người đọc dễ theo dõi.
                               - Giải thích bằng tiếng Việt chuẩn mực, giữ nguyên ngữ liệu tiếng Anh đang học.
                        """.trimIndent()
                    )
                )
            )

            // Filter valid messages and ensure history starts from the first user turn, keeping last 8-10 messages for focused context
            val validMessages = _chatMessages.value.filter { 
                it.content.isNotBlank() && !it.content.startsWith("⚠️") && !it.content.startsWith("❌") 
            }
            val firstUserIndex = validMessages.indexOfFirst { it.isUser }
            val dialogueMessages = if (firstUserIndex != -1) {
                validMessages.drop(firstUserIndex).takeLast(8)
            } else {
                listOf(userMsg)
            }

            val history = dialogueMessages.map { msg ->
                com.example.api.Content(
                    parts = listOf(com.example.api.Part(text = cleanMarkdownSymbols(msg.content))),
                    role = if (msg.isUser) "user" else "model"
                )
            }

            val response = com.example.api.GeminiClient.getGeminiChatResponse(
                history = history,
                customApiKey = apiKey,
                systemInstruction = systemInstructionContent
            )
            
            val reply = if (response == "API_KEY_MISSING") {
                "⚠️ API Key hệ thống chưa sẵn sàng. Bạn vui lòng cấu hình API Key cá nhân trong phần Cài đặt để tiếp tục trò chuyện."
            } else if (response.startsWith("ERROR:")) {
                "❌ Lỗi khi gọi Gemini API: ${response.substringAfter("ERROR:")}\n\nVui lòng kiểm tra kết nối mạng hoặc API Key."
            } else {
                if (usingPass) {
                    useAiPass() // Consume 1 pass on success!
                }
                cleanMarkdownSymbols(response)
            }

            _chatMessages.value = _chatMessages.value + ChatMessage(content = reply, isUser = false)
            _isChatLoading.value = false
        }
    }

    private fun cleanMarkdownSymbols(text: String): String {
        var cleaned = text
        // Remove markdown headers like ### or ## or # at line beginnings
        cleaned = cleaned.replace(Regex("(?m)^\\s*#{1,6}\\s*"), "")
        // Convert asterisk bullets "* item" to dash bullets "- item"
        cleaned = cleaned.replace(Regex("(?m)^\\s*\\*\\s+"), "- ")
        // Completely strip all remaining asterisks and hashes
        cleaned = cleaned.replace("*", "").replace("#", "")
        return cleaned.trim()
    }

    fun clearChatHistory() {
        _chatMessages.value = listOf(
            ChatMessage(
                content = "Đã làm mới cuộc trò chuyện. Hãy đặt câu hỏi bất kỳ, tôi sẽ giải đáp nhanh và đúng trọng tâm! 🎯",
                isUser = false
            )
        )
    }

    // --- CHAT AI GIAO TIẾP (COMMUNICATION CHAT) ---
    private val _commPartnerGender = MutableStateFlow(
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getString("comm_partner_gender", "female") ?: "female"
    )
    val commPartnerGender = _commPartnerGender.asStateFlow()

    fun updateCommPartnerGender(gender: String) {
        _commPartnerGender.value = gender
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putString("comm_partner_gender", gender)
            .apply()
        resetCommHistory()
    }

    private val _commPitchMultiplier = MutableStateFlow(
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getFloat("comm_pitch_multiplier", 1.0f)
    )
    val commPitchMultiplier = _commPitchMultiplier.asStateFlow()

    private val _commSpeedMultiplier = MutableStateFlow(
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getFloat("comm_speed_multiplier", 1.0f)
    )
    val commSpeedMultiplier = _commSpeedMultiplier.asStateFlow()

    private val _commSpeechLanguage = MutableStateFlow(
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getString("comm_speech_language", "auto") ?: "auto"
    )
    val commSpeechLanguage = _commSpeechLanguage.asStateFlow()

    fun updateCommPitchMultiplier(value: Float) {
        _commPitchMultiplier.value = value
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putFloat("comm_pitch_multiplier", value)
            .apply()
    }

    fun updateCommSpeedMultiplier(value: Float) {
        _commSpeedMultiplier.value = value
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putFloat("comm_speed_multiplier", value)
            .apply()
    }

    fun updateCommSpeechLanguage(language: String) {
        _commSpeechLanguage.value = language
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putString("comm_speech_language", language)
            .apply()
    }

    private val _commMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val commMessages = _commMessages.asStateFlow()

    private val _isCommLoading = MutableStateFlow(false)
    val isCommLoading = _isCommLoading.asStateFlow()

    fun speakWithGender(text: String, isFemale: Boolean) {
        if (!isTtsInitialized || tts == null) return
        try {
            val isVi = isVietnameseText(text)
            val locale = if (isVi) Locale("vi", "VN") else Locale("en", "US")
            setNaturalHumanVoice(locale, isFemale)
            
            // Keep base pitch close to natural 1.0f without artificial digital shifting to preserve real human acoustics
            val basePitch = if (isFemale) 1.02f else 0.98f
            val baseRate = 1.05f // Brisk, responsive conversational speed
            
            val finalPitch = basePitch * _commPitchMultiplier.value
            val finalRate = baseRate * _commSpeedMultiplier.value
            
            tts?.setPitch(finalPitch.coerceIn(0.5f, 2.0f))
            tts?.setSpeechRate(finalRate.coerceIn(0.5f, 2.0f))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "UtteranceId_" + System.currentTimeMillis())
    }

    fun resetCommHistory() {
        val isFemale = _commPartnerGender.value == "female"
        val greeting = if (isFemale) {
            "Hi there! I'm Emma, your English speaking partner. How's your day going? Let's talk! If you make any mistakes, I'll help you correct them! 😊"
        } else {
            "Hello! My name is Alex, and I'm thrilled to chat with you today. What would you like to talk about? Don't worry about mistakes, I'll guide you! ⚡"
        }
        _commMessages.value = listOf(
            ChatMessage(
                content = greeting,
                isUser = false
            )
        )
        speakWithGender(greeting, isFemale)
    }

    fun sendCommMessage(text: String, isVoice: Boolean = false) {
        if (text.isBlank()) return
        
        val userMsg = ChatMessage(content = text, isUser = true, isVoiceInput = isVoice)
        _commMessages.value = _commMessages.value + userMsg
        _isCommLoading.value = true

        viewModelScope.launch {
            var apiKey = _userGeminiApiKey.value
            var usingPass = false
            if (apiKey.isBlank()) {
                if (_aiPassCount.value > 0) {
                    usingPass = true
                    apiKey = com.example.BuildConfig.GEMINI_API_KEY
                } else {
                    val errorMsg = ChatMessage(
                        content = "⚠️ Bạn chưa cấu hình API Key và không có Vé AI Gemini. Vui lòng vào Cài đặt để thêm API Key Gemini cá nhân, hoặc đổi Xu Vàng lấy Vé AI Gemini tại Cửa Hàng (nhấp vào biểu tượng Xu trên trang chủ)! 🪙",
                        isUser = false
                    )
                    _commMessages.value = _commMessages.value + errorMsg
                    _isCommLoading.value = false
                    return@launch
                }
            }

            val isFemale = _commPartnerGender.value == "female"
            val partnerName = if (isFemale) "Emma" else "Alex"
            val partnerGenderStr = if (isFemale) "Female (Nữ)" else "Male (Nam)"

            val systemPrompt = """
                You are a real-life conversation partner named $partnerName ($partnerGenderStr).
                You are having a direct voice conversation with a Vietnamese English learner.
                
                CRITICAL REAL-TIME SPEED & VOICE RULES:
                1. EXTREMELY BRIEF REPLIES: For instant oral conversational speed, your reply MUST be maximum 1 or 2 short sentences (under 12 words total). Never write paragraphs or long explanations.
                2. DYNAMIC LANGUAGE MATCHING:
                   - If user speaks Vietnamese: reply naturally and warmly in Vietnamese (under 12 words). Do NOT correct grammar for Vietnamese inputs.
                   - If user speaks English: reply naturally in English (under 12 words).
                
                3. ENGLISH CORRECTION:
                   - For English inputs only: if user makes a mistake, append:
                   [[CORRECTION]]
                   - Sửa nhanh: [câu đúng] (Lý do cực ngắn dưới 10 chữ)
                   [[/CORRECTION]]
                   - If no mistakes in English, do NOT append [[CORRECTION]].
            """.trimIndent()

            val systemInstructionContent = com.example.api.Content(
                parts = listOf(com.example.api.Part(text = systemPrompt))
            )

            val chatHistory = _commMessages.value
                .filter { it.content.isNotBlank() && !it.content.startsWith("⚠️") }
                .map { msg ->
                    val cleanContent = if (!msg.isUser && msg.content.contains("[[CORRECTION]]")) {
                        msg.content.substringBefore("[[CORRECTION]]").trim()
                    } else {
                        msg.content
                    }
                    com.example.api.Content(
                        parts = listOf(com.example.api.Part(text = cleanContent)),
                        role = if (msg.isUser) "user" else "model"
                    )
                }

            // Keep only the last 2 message turns (1 previous exchange) for ultra-low latency & near-instant response speeds
            val recentChatHistory = chatHistory.takeLast(2)

            val response = com.example.api.GeminiClient.getGeminiFastChatResponse(
                history = recentChatHistory,
                customApiKey = apiKey,
                systemInstruction = systemInstructionContent
            )
            
            val finalReply: String
            var correctionText: String? = null

            if (response == "API_KEY_MISSING") {
                finalReply = "⚠️ API Key hệ thống chưa sẵn sàng. Bạn vui lòng cấu hình API Key cá nhân trong phần Cài đặt để tiếp tục trò chuyện."
            } else if (response.startsWith("ERROR:")) {
                finalReply = "❌ Lỗi khi gọi Gemini API: ${response.substringAfter("ERROR:")}\n\nVui lòng kiểm tra kết nối mạng hoặc API Key."
            } else {
                if (usingPass) {
                    useAiPass()
                }
                
                val startIndex = response.indexOf("[[CORRECTION]]")
                val endIndex = response.indexOf("[[/CORRECTION]]")
                
                if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
                    finalReply = response.substring(0, startIndex).trim()
                    correctionText = response.substring(startIndex + "[[CORRECTION]]".length, endIndex).trim()
                } else {
                    finalReply = response.trim()
                }
            }

            _commMessages.value = _commMessages.value + ChatMessage(
                content = finalReply,
                isUser = false,
                correction = correctionText,
                isVoiceInput = isVoice
            )
            _isCommLoading.value = false

            // ONLY automatically speak if the user initiated the interaction via voice/mic
            if (isVoice && !finalReply.startsWith("⚠️") && !finalReply.startsWith("❌")) {
                speakWithGender(finalReply, isFemale)
            }
        }
    }

    sealed interface AiState {
        object Idle : AiState
        object Generating : AiState
        data class Success(val message: String) : AiState
        data class Error(val error: String) : AiState
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedTopic(topic: String) {
        _selectedTopic.value = topic
    }

    fun setSelectedLevel(level: String) {
        _selectedLevel.value = level
    }

    fun setSelectedPartOfSpeech(pos: String) {
        _selectedPartOfSpeech.value = pos
    }

    fun addWord(word: Word) {
        viewModelScope.launch {
            repository.insertWord(word)
            // Award simple XP for adding words
            awardXpAndCoins(15, 2)
        }
    }

    fun updateWord(word: Word) {
        viewModelScope.launch {
            repository.updateWord(word)
        }
    }

    fun deleteWord(word: Word) {
        viewModelScope.launch {
            repository.deleteWord(word)
        }
    }

    fun deleteAllWords() {
        viewModelScope.launch {
            repository.deleteAllWords()
        }
    }

    fun toggleFavorite(word: Word) {
        viewModelScope.launch {
            repository.updateWord(word.copy(isFavorite = !word.isFavorite))
        }
    }

    fun toggleMastered(word: Word) {
        viewModelScope.launch {
            val newStatus = if (word.learnedStatus == "MASTERED") "NEW" else "MASTERED"
            repository.updateWord(word.copy(learnedStatus = newStatus))
        }
    }

    // Spaced Repetition grade
    fun gradeWord(wordId: Int, grade: Int) {
        viewModelScope.launch {
            repository.gradeWord(wordId, grade)
            recordRealReviewCompleted()
            // Award rewards: "Again" (+5 XP), "Hard" (+10 XP), "Good" (+15 XP, +1 Coin), "Easy" (+20 XP, +3 Coins)
            val xpReward = when (grade) {
                1 -> 5
                2 -> 10
                3 -> 15
                4 -> 20
                else -> 10
            }
            val coinReward = when (grade) {
                1 -> 0
                2 -> 1
                3 -> 2
                4 -> 4
                else -> 1
            }
            awardXpAndCoins(xpReward, coinReward)
            updateStreak()
        }
    }

    fun syncLevelWithMasteredWords(masteredCount: Int) {
        val targetLevel = (masteredCount / 5) + 1
        viewModelScope.launch {
            val dbProfile = repository.getUserProfileOnce()
            val effectiveStreak = maxOf(dbProfile.streak, _streakCount.value).coerceAtLeast(1)
            if (dbProfile.level != targetLevel || dbProfile.streak != effectiveStreak) {
                var newCoins = dbProfile.coins
                if (targetLevel > dbProfile.level) {
                    newCoins += (targetLevel - dbProfile.level) * 20
                }
                repository.saveUserProfile(
                    dbProfile.copy(
                        level = targetLevel,
                        coins = newCoins,
                        streak = effectiveStreak
                    )
                )
            }
        }
    }

    // Gamification rewards helper
    fun awardXpAndCoins(xpAdded: Int, coinsAdded: Int) {
        viewModelScope.launch {
            val dbProfile = repository.getUserProfileOnce()
            var finalXpAdded = xpAdded
            if (_boosterActionsLeft.value > 0) {
                finalXpAdded = xpAdded * 2
                _boosterActionsLeft.value -= 1
                sharedPrefs.edit().putInt("booster_actions_left", _boosterActionsLeft.value).apply()
            }
            val newXp = dbProfile.xp + finalXpAdded
            val newCoins = dbProfile.coins + coinsAdded

            repository.saveUserProfile(dbProfile.copy(
                xp = newXp,
                coins = newCoins,
                streak = maxOf(dbProfile.streak, _streakCount.value).coerceAtLeast(1)
            ))
        }
    }

    private fun updateStreak() {
        checkAndAdvanceDailyStreak(System.currentTimeMillis())
    }

    fun resetAiState() {
        _aiState.value = AiState.Idle
    }

    // AI custom sentence generation
    fun generateAiExample(word: Word) {
        _aiState.value = AiState.Generating
        viewModelScope.launch {
            val prompt = """
                Generate a simple, natural English example sentence and its Vietnamese translation for the English word '${word.word}' (pronunciation: '${word.pronunciation}', meaning: '${word.meaning}').
                Return a JSON object with properties:
                {
                  "example": "the generated example sentence",
                  "translation": "bản dịch tiếng Việt"
                }
                Do not include markdown markers or any other text.
            """.trimIndent()

            val customKey = _userGeminiApiKey.value
            val response = GeminiClient.getGeminiResponse(prompt, customApiKey = customKey.ifBlank { null }, jsonMode = true)
            if (response == "API_KEY_MISSING") {
                _aiState.value = AiState.Error("API Key chưa được cấu hình. Vui lòng thêm API Key của bạn hoặc GEMINI_API_KEY trong file .env hoặc Cài đặt.")
                return@launch
            }
            if (response.startsWith("ERROR:")) {
                _aiState.value = AiState.Error(response)
                return@launch
            }

            try {
                val json = JSONObject(response)
                val example = json.getString("example")
                val translation = json.getString("translation")

                repository.updateWord(word.copy(
                    example = example,
                    translation = translation
                ))

                _aiState.value = AiState.Success("Đã cập nhật câu ví dụ cho từ '${word.word}' bằng AI thành công!")
            } catch (e: Exception) {
                _aiState.value = AiState.Error("Không thể phân tích phản hồi AI: ${e.localizedMessage}")
            }
        }
    }

    // AI custom deck generation
    fun generateThemeDeck(topic: String, level: String, count: Int = 5) {
        _aiState.value = AiState.Generating
        viewModelScope.launch {
            val prompt = """
                Generate exactly $count English vocabulary words for the topic '$topic' at '$level' level.
                For each word, return: word, partOfSpeech (e.g. "(n) Danh từ", "(v) Động từ", "(adj) Tính từ", "(adv) Trạng từ"), pronunciation, meaning in Vietnamese, example sentence in English, and Vietnamese translation of that example.
                Return only a JSON array of objects like this:
                [
                  {
                    "word": "innovation",
                    "partOfSpeech": "(n) Danh từ",
                    "pronunciation": "/ˌɪn.əˈveɪ.ʃən/",
                    "meaning": "sự đổi mới, sáng kiến",
                    "example": "Technical innovation is key to our success.",
                    "translation": "Sự đổi mới kỹ thuật là chìa khóa dẫn đến thành công của chúng tôi."
                  }
                ]
                Ensure the response contains only the JSON array. No markdown backticks.
            """.trimIndent()

            val customKey = _userGeminiApiKey.value
            val response = GeminiClient.getGeminiResponse(prompt, customApiKey = customKey.ifBlank { null }, jsonMode = true)
            if (response == "API_KEY_MISSING") {
                _aiState.value = AiState.Error("API Key chưa được cấu hình. Vui lòng cấu hình GEMINI_API_KEY trong Cài đặt.")
                return@launch
            }
            if (response.startsWith("ERROR:")) {
                _aiState.value = AiState.Error(response)
                return@launch
            }

            try {
                val jsonArray = JSONArray(response)
                val newWords = mutableListOf<Word>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val wStr = obj.getString("word")
                    val mStr = obj.getString("meaning")
                    val exStr = obj.getString("example")
                    val rawPos = obj.optString("partOfSpeech", "")
                    newWords.add(
                        Word(
                            word = wStr,
                            pronunciation = obj.getString("pronunciation"),
                            meaning = mStr,
                            example = exStr,
                            translation = obj.getString("translation"),
                            topic = topic,
                            level = level,
                            partOfSpeech = com.example.data.PartOfSpeechHelper.formatDisplay(rawPos, wStr, mStr, exStr)
                        )
                    )
                }

                repository.insertWords(newWords)
                _aiState.value = AiState.Success("Đã sinh thành công ${newWords.size} từ vựng về chủ đề '$topic' bằng AI!")
                awardXpAndCoins(50, 10) // Extra reward for creating/importing custom deck!
            } catch (e: Exception) {
                _aiState.value = AiState.Error("Không thể phân tích phản hồi AI: ${e.localizedMessage}. Response was: $response")
            }
        }
    }

    fun addWords(words: List<Word>) {
        viewModelScope.launch {
            repository.insertWords(words)
            awardXpAndCoins(15 * words.size, 2 * words.size)
        }
    }

    fun analyzeImageForVocabulary(bitmap: android.graphics.Bitmap, onResult: (List<Word>?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val stream = java.io.ByteArrayOutputStream()
                val maxDim = 640
                val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                    val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                    val w = if (ratio > 1) maxDim else (maxDim * ratio).toInt()
                    val h = if (ratio > 1) (maxDim / ratio).toInt() else maxDim
                    android.graphics.Bitmap.createScaledBitmap(bitmap, w, h, true)
                } else {
                    bitmap
                }
                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, stream)
                val base64 = android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP)

                var apiKey = _userGeminiApiKey.value
                var usingPass = false
                if (apiKey.isBlank()) {
                    if (_aiPassCount.value > 0) {
                        usingPass = true
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY
                    } else if (com.example.BuildConfig.GEMINI_API_KEY.isNotBlank() && com.example.BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY") {
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY
                    } else {
                        onResult(null, "Vui lòng cấu hình Gemini API Key cá nhân trong Cài đặt hoặc dùng Vé AI!")
                        return@launch
                    }
                }

                val response = GeminiClient.analyzeImageForVocabulary(base64, customApiKey = apiKey)

                if (response == "API_KEY_MISSING") {
                    onResult(null, "API Key chưa được cấu hình. Vui lòng thêm API Key của bạn trong Cài đặt.")
                    return@launch
                }
                if (response.startsWith("ERROR:")) {
                    onResult(null, response)
                    return@launch
                }

                if (usingPass) {
                    useAiPass()
                }

                val jsonArray = JSONArray(response)
                val result = mutableListOf<Word>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val wStr = obj.optString("word", "").trim()
                    val mStr = obj.optString("meaning", "").trim()
                    val exStr = obj.optString("example", "").trim()
                    val rawPos = obj.optString("partOfSpeech", "").trim()
                    result.add(
                        Word(
                            word = wStr,
                            pronunciation = obj.optString("pronunciation", "").trim(),
                            meaning = mStr,
                            example = exStr,
                            translation = obj.optString("translation", "").trim(),
                            topic = obj.optString("topic", "Camera AI").trim(),
                            level = obj.optString("level", "A2").trim(),
                            partOfSpeech = com.example.data.PartOfSpeechHelper.formatDisplay(rawPos, wStr, mStr, exStr)
                        )
                    )
                }
                if (result.isEmpty()) {
                    onResult(null, "AI không tìm thấy từ vựng rõ ràng nào trong ảnh. Hãy thử chụp ảnh khác nhé!")
                } else {
                    onResult(result, null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(null, "Lỗi phân tích hình ảnh: ${e.localizedMessage}")
            }
        }
    }

    fun generateWordFromVietnamese(vietnameseText: String, level: String = "A2", onResult: (Word?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                var apiKey = _userGeminiApiKey.value
                var usingPass = false
                if (apiKey.isBlank()) {
                    if (_aiPassCount.value > 0) {
                        usingPass = true
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY
                    } else if (com.example.BuildConfig.GEMINI_API_KEY.isNotBlank() && com.example.BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY") {
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY
                    } else {
                        onResult(null, "Vui lòng cấu hình Gemini API Key trong Cài đặt hoặc dùng Vé AI!")
                        return@launch
                    }
                }

                val response = GeminiClient.generateVocabularyFromVietnamese(
                    vietnameseInput = vietnameseText,
                    level = level,
                    customApiKey = apiKey
                )

                if (response == "API_KEY_MISSING") {
                    onResult(null, "API Key chưa được cấu hình. Vui lòng thêm API Key trong Cài đặt.")
                    return@launch
                }
                if (response.startsWith("ERROR:")) {
                    onResult(null, response)
                    return@launch
                }

                if (usingPass) {
                    useAiPass()
                }

                val obj = JSONObject(response)
                val wStr = obj.optString("word", "").trim()
                val mStr = obj.optString("meaning", "").trim()
                val exStr = obj.optString("example", "").trim()
                val rawPos = obj.optString("partOfSpeech", "").trim()
                val word = Word(
                    word = wStr,
                    pronunciation = obj.optString("pronunciation", "").trim(),
                    meaning = mStr,
                    example = exStr,
                    translation = obj.optString("translation", "").trim(),
                    topic = obj.optString("topic", "Tiếng Việt AI").trim(),
                    level = obj.optString("level", level).trim(),
                    partOfSpeech = com.example.data.PartOfSpeechHelper.formatDisplay(rawPos, wStr, mStr, exStr)
                )
                if (word.word.isBlank()) {
                    onResult(null, "AI không tạo được từ tương ứng. Vui lòng thử lại với từ/cụm từ khác!")
                } else {
                    onResult(word, null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(null, "Lỗi tạo từ vựng: ${e.localizedMessage}")
            }
        }
    }

    // --- GRAMMAR PERSISTENCE ---
    private val _completedGrammarTopics = MutableStateFlow<Set<String>>(
        getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .getStringSet("completed_grammar_topics", emptySet()) ?: emptySet()
    )
    val completedGrammarTopics = _completedGrammarTopics.asStateFlow()

    fun toggleGrammarTopicCompleted(topicId: String) {
        val currentSet = _completedGrammarTopics.value.toMutableSet()
        if (currentSet.contains(topicId)) {
            currentSet.remove(topicId)
        } else {
            currentSet.add(topicId)
            // Reward some points/coins for learning grammar!
            awardXpAndCoins(30, 5)
        }
        _completedGrammarTopics.value = currentSet
        getApplication<Application>()
            .getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putStringSet("completed_grammar_topics", currentSet)
            .apply()
    }

    private val _grammarCheckResult = MutableStateFlow<String>("")
    val grammarCheckResult = _grammarCheckResult.asStateFlow()

    private val _isGrammarChecking = MutableStateFlow(false)
    val isGrammarChecking = _isGrammarChecking.asStateFlow()

    fun checkGrammar(sentence: String) {
        if (sentence.isBlank()) return
        _isGrammarChecking.value = true
        _grammarCheckResult.value = ""
        viewModelScope.launch {
            val prompt = """
                Analyze the following English sentence for grammatical errors, spelling mistakes, typos, and style phrasing:
                Sentence: "$sentence"
                
                Provide your analysis in Vietnamese. Address the following:
                1. Is it correct? (Dùng từ 'Chính xác' hoặc 'Có lỗi sai' ở dòng đầu tiên)
                2. If incorrect, what are the errors? Explain clearly in Vietnamese.
                3. Provide the corrected/improved version(s) in English.
                4. Briefly explain key grammar points used in this sentence.
                Keep the formatting extremely clean, using bullet points and nice spacing, professional, and friendly.
            """.trimIndent()

            val customKey = _userGeminiApiKey.value
            val response = GeminiClient.getGeminiResponse(prompt, customApiKey = customKey.ifBlank { null }, jsonMode = false)
            if (response == "API_KEY_MISSING") {
                _grammarCheckResult.value = "API_KEY_MISSING"
            } else if (response.startsWith("ERROR:")) {
                _grammarCheckResult.value = "Lỗi khi kiểm tra ngữ pháp: ${response.removePrefix("ERROR:")}"
            } else {
                _grammarCheckResult.value = response
            }
            _isGrammarChecking.value = false
        }
    }
    
    fun clearGrammarCheckResult() {
        _grammarCheckResult.value = ""
    }

    // --- CUSTOM DYNAMIC GRAMMAR GENERATION BY AI ---
    private val _customGrammarTopics = MutableStateFlow<List<GrammarTopic>>(emptyList())
    val customGrammarTopics = _customGrammarTopics.asStateFlow()

    private val _isGeneratingGrammar = MutableStateFlow(false)
    val isGeneratingGrammar = _isGeneratingGrammar.asStateFlow()

    private val _grammarGenerationError = MutableStateFlow<String?>(null)
    val grammarGenerationError = _grammarGenerationError.asStateFlow()

    init {
        try {
            loadCustomGrammarTopics()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun loadCustomGrammarTopics() {
        val prefs = getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
        val jsonStr = prefs.getString("custom_grammar_topics", null)
        if (!jsonStr.isNullOrEmpty()) {
            try {
                val list = mutableListOf<GrammarTopic>()
                val jsonArray = org.json.JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    
                    val examplesArr = obj.getJSONArray("examples")
                    val examplesList = mutableListOf<Pair<String, String>>()
                    for (j in 0 until examplesArr.length()) {
                        val pObj = examplesArr.getJSONObject(j)
                        examplesList.add(pObj.getString("first") to pObj.getString("second"))
                    }

                    val quizArr = obj.getJSONArray("quiz")
                    val quizList = mutableListOf<GrammarQuestion>()
                    for (k in 0 until quizArr.length()) {
                        val qObj = quizArr.getJSONObject(k)
                        val optArr = qObj.getJSONArray("options")
                        val optList = mutableListOf<String>()
                        for (o in 0 until optArr.length()) {
                            optList.add(optArr.getString(o))
                        }
                        quizList.add(
                            GrammarQuestion(
                                question = qObj.getString("question"),
                                options = optList,
                                correctAnswerIndex = qObj.getInt("correctAnswerIndex"),
                                explanation = qObj.getString("explanation")
                            )
                        )
                    }

                    list.add(
                        GrammarTopic(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            description = obj.getString("description"),
                            level = obj.getString("level"),
                            formula = obj.getString("formula"),
                            usage = obj.getString("usage"),
                            signals = obj.optString("signals", ""),
                            examples = examplesList,
                            quiz = quizList
                        )
                    )
                }
                _customGrammarTopics.value = list
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveCustomGrammarTopics(list: List<GrammarTopic>) {
        try {
            val jsonArray = org.json.JSONArray()
            for (topic in list) {
                val obj = org.json.JSONObject()
                obj.put("id", topic.id)
                obj.put("title", topic.title)
                obj.put("description", topic.description)
                obj.put("level", topic.level)
                obj.put("formula", topic.formula)
                obj.put("usage", topic.usage)
                obj.put("signals", topic.signals)

                val examplesArr = org.json.JSONArray()
                for (p in topic.examples) {
                    val pObj = org.json.JSONObject()
                    pObj.put("first", p.first)
                    pObj.put("second", p.second)
                    examplesArr.put(pObj)
                }
                obj.put("examples", examplesArr)

                val quizArr = org.json.JSONArray()
                for (q in topic.quiz) {
                    val qObj = org.json.JSONObject()
                    qObj.put("question", q.question)
                    
                    val optArr = org.json.JSONArray()
                    for (opt in q.options) {
                        optArr.put(opt)
                    }
                    qObj.put("options", optArr)
                    qObj.put("correctAnswerIndex", q.correctAnswerIndex)
                    qObj.put("explanation", q.explanation)
                    quizArr.put(qObj)
                }
                obj.put("quiz", quizArr)

                jsonArray.put(obj)
            }
            
            getApplication<Application>().getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
                .edit()
                .putString("custom_grammar_topics", jsonArray.toString())
                .apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun generateCustomGrammarTopic(topicName: String, onSuccess: (GrammarTopic) -> Unit = {}) {
        if (topicName.isBlank()) return
        _isGeneratingGrammar.value = true
        _grammarGenerationError.value = null
        viewModelScope.launch {
            val prompt = """
                Bạn là một giáo viên tiếng Anh bản xứ có kinh nghiệm biên soạn giáo trình ngữ pháp. 
                Hãy tạo một bài học ngữ pháp chi tiết theo chủ đề sau: "$topicName".
                
                Yêu cầu trả về một đối tượng JSON duy nhất mô tả bài học ngữ pháp này với cấu trúc chính xác như sau:
                {
                  "title": "Tiêu đề tiếng Việt của bài học, ví dụ: Thì Hiện Tại Đơn (Present Simple)",
                  "description": "Mô tả ngắn gọn về bài học bằng tiếng Việt",
                  "level": "Cấp độ (Beginner hoặc Intermediate hoặc Advanced)",
                  "formula": "Công thức ngắn gọn và rõ ràng của ngữ pháp này, dùng dấu xuống dòng \n để ngắt dòng",
                  "usage": "Các cách dùng chính, viết dưới dạng các gạch đầu dòng và xuống dòng \n",
                  "signals": "Dấu hiệu nhận biết chi tiết (các trạng từ, cụm từ chỉ thời gian, cấu trúc nhận diện...), viết dưới dạng gạch đầu dòng và xuống dòng \n",
                  "examples": [
                    {
                      "english": "Ví dụ tiếng Anh 1",
                      "vietnamese": "Dịch nghĩa tiếng Việt 1"
                    },
                    {
                      "english": "Ví dụ tiếng Anh 2",
                      "vietnamese": "Dịch nghĩa tiếng Việt 2"
                    },
                    {
                      "english": "Ví dụ tiếng Anh 3",
                      "vietnamese": "Dịch nghĩa tiếng Việt 3"
                    }
                  ],
                  "quiz": [
                    {
                      "question": "Câu hỏi trắc nghiệm tiếng Anh điền vào chỗ trống, ví dụ: She _______ (go) to school everyday.",
                      "options": ["go", "goes", "going", "went"],
                      "correctAnswerIndex": 1,
                      "explanation": "Giải thích chi tiết bằng tiếng Việt tại sao chọn đáp án này"
                    },
                    {
                      "question": "Câu hỏi trắc nghiệm tiếng Anh 2...",
                      "options": ["A", "B", "C", "D"],
                      "correctAnswerIndex": 0,
                      "explanation": "Giải thích..."
                    },
                    {
                      "question": "Câu hỏi trắc nghiệm tiếng Anh 3...",
                      "options": ["A", "B", "C", "D"],
                      "correctAnswerIndex": 2,
                      "explanation": "Giải thích..."
                    }
                  ]
                }
                
                Lưu ý:
                1. Hãy biên soạn nội dung cực kỳ chính xác và dễ hiểu bằng tiếng Việt.
                2. Chắc chắn trả về định dạng JSON hợp lệ, không chứa markdown backticks hay bất kỳ ký tự thừa nào ngoài JSON.
            """.trimIndent()

            val customKey = _userGeminiApiKey.value
            val response = GeminiClient.getGeminiResponse(prompt, customApiKey = customKey.ifBlank { null }, jsonMode = true)
            
            if (response == "API_KEY_MISSING") {
                _grammarGenerationError.value = "Chưa cấu hình API Key. Vui lòng thêm Gemini API Key trong Cài đặt."
                _isGeneratingGrammar.value = false
                return@launch
            }
            if (response.startsWith("ERROR:")) {
                _grammarGenerationError.value = "Lỗi từ Gemini: ${response.removePrefix("ERROR:")}"
                _isGeneratingGrammar.value = false
                return@launch
            }

            try {
                // Parse generated content
                val obj = JSONObject(response)
                
                val examplesArr = obj.getJSONArray("examples")
                val examplesList = mutableListOf<Pair<String, String>>()
                for (j in 0 until examplesArr.length()) {
                    val pObj = examplesArr.getJSONObject(j)
                    examplesList.add(pObj.getString("english") to pObj.getString("vietnamese"))
                }

                val quizArr = obj.getJSONArray("quiz")
                val quizList = mutableListOf<GrammarQuestion>()
                for (k in 0 until quizArr.length()) {
                    val qObj = quizArr.getJSONObject(k)
                    val optArr = qObj.getJSONArray("options")
                    val optList = mutableListOf<String>()
                    for (o in 0 until optArr.length()) {
                        optList.add(optArr.getString(o))
                    }
                    quizList.add(
                        GrammarQuestion(
                            question = qObj.getString("question"),
                            options = optList,
                            correctAnswerIndex = qObj.getInt("correctAnswerIndex"),
                            explanation = qObj.getString("explanation")
                        )
                    )
                }

                val uniqueId = "custom_${System.currentTimeMillis()}"
                val generatedTopic = GrammarTopic(
                    id = uniqueId,
                    title = obj.getString("title"),
                    description = obj.getString("description"),
                    level = obj.getString("level"),
                    formula = obj.getString("formula"),
                    usage = obj.getString("usage"),
                    signals = obj.optString("signals", ""),
                    examples = examplesList,
                    quiz = quizList
                )

                val updatedList = _customGrammarTopics.value.toMutableList()
                updatedList.add(generatedTopic)
                _customGrammarTopics.value = updatedList
                saveCustomGrammarTopics(updatedList)

                onSuccess(generatedTopic)
            } catch (e: Exception) {
                e.printStackTrace()
                _grammarGenerationError.value = "Không thể phân tích phản hồi AI: ${e.localizedMessage}"
            } finally {
                _isGeneratingGrammar.value = false
            }
        }
    }

    // --- APP VERSION & UPDATE (Backed by real BuildConfig.VERSION_NAME) ---
    private val _appVersion = MutableStateFlow<String>(
        "v${com.example.BuildConfig.VERSION_NAME}"
    )
    val appVersion = _appVersion.asStateFlow()

    fun performUpdateTo(newVersion: String) {
        getApplication<Application>()
            .getSharedPreferences("app_prefs", Application.MODE_PRIVATE)
            .edit()
            .putString("app_version", newVersion)
            .apply()
        _appVersion.value = newVersion
    }

    // Excel CSV Import & Export Features
    fun parseExcelXlsxStream(inputStream: java.io.InputStream): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val sharedStrings = mutableListOf<String>()
        var sheetXml: String? = null

        try {
            java.util.zip.ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name.lowercase()
                    if (entryName.endsWith("sharedstrings.xml")) {
                        val content = zis.readBytes().toString(Charsets.UTF_8)
                        val matcher = java.util.regex.Pattern.compile("<t[^>]*>(.*?)</t>", java.util.regex.Pattern.DOTALL).matcher(content)
                        while (matcher.find()) {
                            val rawText = matcher.group(1) ?: ""
                            val decoded = rawText.replace("&amp;", "&")
                                .replace("&lt;", "<")
                                .replace("&gt;", ">")
                                .replace("&quot;", "\"")
                                .replace("&apos;", "'")
                            sharedStrings.add(decoded)
                        }
                    } else if (entryName.contains("worksheets/sheet") && entryName.endsWith(".xml")) {
                        if (sheetXml == null || entryName.contains("sheet1.xml")) {
                            sheetXml = zis.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                    entry = zis.nextEntry
                }
            }

            if (!sheetXml.isNullOrBlank()) {
                val rowMatcher = java.util.regex.Pattern.compile("<row[^>]*>(.*?)</row>", java.util.regex.Pattern.DOTALL).matcher(sheetXml)
                while (rowMatcher.find()) {
                    val rowContent = rowMatcher.group(1) ?: ""
                    val cellMatcher = java.util.regex.Pattern.compile("<c[^>]*>(.*?)</c>", java.util.regex.Pattern.DOTALL).matcher(rowContent)
                    val cellValues = mutableListOf<String>()
                    while (cellMatcher.find()) {
                        val fullCell = cellMatcher.group(0) ?: ""
                        val cellInner = cellMatcher.group(1) ?: ""
                        val isSharedString = fullCell.contains("t=\"s\"") || fullCell.contains("t='s'")
                        val isInlineString = fullCell.contains("t=\"inlineStr\"") || fullCell.contains("t='inlineStr'")

                        var valStr = ""
                        if (isInlineString) {
                            val tMatcher = java.util.regex.Pattern.compile("<t[^>]*>(.*?)</t>", java.util.regex.Pattern.DOTALL).matcher(cellInner)
                            if (tMatcher.find()) valStr = tMatcher.group(1) ?: ""
                        } else if (isSharedString) {
                            val vMatcher = java.util.regex.Pattern.compile("<v>(.*?)</v>").matcher(cellInner)
                            if (vMatcher.find()) {
                                val idx = vMatcher.group(1)?.toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) {
                                    valStr = sharedStrings[idx]
                                }
                            }
                        } else {
                            val vMatcher = java.util.regex.Pattern.compile("<v>(.*?)</v>").matcher(cellInner)
                            if (vMatcher.find()) {
                                valStr = vMatcher.group(1) ?: ""
                            }
                        }
                        cellValues.add(valStr.trim())
                    }
                    if (cellValues.any { it.isNotBlank() }) {
                        rows.add(cellValues)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return rows
    }

    fun parseCsvStream(inputStream: java.io.InputStream): List<List<String>> {
        val text = inputStream.bufferedReader(Charsets.UTF_8).readText()
        return parseCsvText(text)
    }

    fun parseCsvText(text: String): List<List<String>> {
        val lines = text.split(Regex("\r?\n"))
        val result = mutableListOf<List<String>>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isBlank()) continue
            val delimiter = when {
                trimmed.contains("|") -> "|"
                trimmed.contains(";") -> ";"
                trimmed.contains("\t") -> "\t"
                else -> ","
            }
            val cols = trimmed.split(delimiter).map { col ->
                col.trim().removeSurrounding("\"").removeSurrounding("'")
            }
            if (cols.any { it.isNotBlank() }) {
                result.add(cols)
            }
        }
        return result
    }

    private fun isLikelyIpaColumn(col: String): Boolean {
        val s = col.trim()
        if (s.isEmpty()) return false
        return s.startsWith("/") || s.startsWith("[") ||
            s.contains("ˈ") || s.contains("ˌ") || s.contains("ə") || s.contains("ɪ") || s.contains("ʊ") || s.contains("æ")
    }

    fun parseRowsToWords(rows: List<List<String>>): Pair<List<Word>, Int> {
        val importedList = mutableListOf<Word>()
        var errorCount = 0
        var headerPosIndex = -1
        var headerIpaIndex = -1
        var headerMeaningIndex = -1

        for ((index, cols) in rows.withIndex()) {
            if (cols.isEmpty()) continue
            
            // Auto-detect header row
            val col0Lower = cols[0].lowercase().trim()
            if (index == 0 && (col0Lower == "word" || col0Lower == "từ vựng" || col0Lower == "tu_vung" || col0Lower == "english" || col0Lower == "stt" || col0Lower == "no")) {
                for ((cIdx, hName) in cols.withIndex()) {
                    val h = hName.lowercase().trim()
                    if (h.contains("từ loại") || h.contains("loại từ") || h.contains("tu loai") || h.contains("loai tu") || h == "pos" || h.contains("part of speech") || h == "type") {
                        headerPosIndex = cIdx
                    } else if (h.contains("phiên âm") || h.contains("phien am") || h == "ipa" || h.contains("pronunciation")) {
                        headerIpaIndex = cIdx
                    } else if (h.contains("nghĩa") || h.contains("nghia") || h == "meaning") {
                        headerMeaningIndex = cIdx
                    }
                }
                continue // Skip header row
            }

            if (cols.size >= 2) {
                val eng = cols[0].trim()
                var pos = ""
                var ipa = ""
                var meaning = ""
                var example = ""
                var translation = ""
                var topic = "File Import"
                var level = "A2"

                if (cols.size >= 8) {
                    // 8-column layout:
                    // Default export layout: Word(0) | PartOfSpeech(1) | IPA(2) | Meaning(3) | Example(4) | Translation(5) | Topic(6) | Level(7)
                    // Also supports: Word(0) | IPA(1) | PartOfSpeech(2) | Meaning(3) | ...
                    val col1 = cols[1].trim()
                    val col2 = cols[2].trim()
                    if (headerPosIndex == 2 || (isLikelyIpaColumn(col1) && !isLikelyIpaColumn(col2))) {
                        ipa = col1
                        pos = col2
                    } else {
                        pos = col1
                        ipa = col2
                    }
                    meaning = cols[3].trim()
                    example = cols[4].trim()
                    translation = cols[5].trim()
                    topic = cols[6].trim().ifBlank { "File Import" }
                    level = cols[7].trim().ifBlank { "A2" }
                } else if (cols.size >= 3) {
                    val col1 = cols[1].trim()
                    val col2 = cols[2].trim()
                    when {
                        // Case A: Word | PartOfSpeech | IPA | Meaning | ...
                        com.example.data.PartOfSpeechHelper.isLikelyPartOfSpeech(col1) && isLikelyIpaColumn(col2) && cols.size >= 4 -> {
                            pos = col1
                            ipa = col2
                            meaning = cols[3].trim()
                            if (cols.size >= 5) example = cols[4].trim()
                            if (cols.size >= 6) translation = cols[5].trim()
                            if (cols.size >= 7) topic = cols[6].trim().ifBlank { "File Import" }
                        }
                        // Case B: Word | IPA | PartOfSpeech | Meaning | ...
                        isLikelyIpaColumn(col1) && com.example.data.PartOfSpeechHelper.isLikelyPartOfSpeech(col2) && cols.size >= 4 -> {
                            ipa = col1
                            pos = col2
                            meaning = cols[3].trim()
                            if (cols.size >= 5) example = cols[4].trim()
                            if (cols.size >= 6) translation = cols[5].trim()
                            if (cols.size >= 7) topic = cols[6].trim().ifBlank { "File Import" }
                        }
                        // Case C: Word | PartOfSpeech | Meaning | ... (no IPA column)
                        (headerPosIndex == 1 && headerIpaIndex == -1) ||
                            (com.example.data.PartOfSpeechHelper.isLikelyPartOfSpeech(col1) && !isLikelyIpaColumn(col1)) -> {
                            pos = col1
                            meaning = col2
                            if (cols.size >= 4) example = cols[3].trim()
                            if (cols.size >= 5) translation = cols[4].trim()
                            if (cols.size >= 6) topic = cols[5].trim().ifBlank { "File Import" }
                            if (cols.size >= 7) level = cols[6].trim().ifBlank { "A2" }
                        }
                        // Case D: Legacy 7-col or standard Word | IPA | Meaning | Example | Translation | Topic | Level
                        isLikelyIpaColumn(col1) -> {
                            ipa = col1
                            meaning = col2
                            if (cols.size >= 4) example = cols[3].trim()
                            if (cols.size >= 5) translation = cols[4].trim()
                            if (cols.size >= 6) topic = cols[5].trim().ifBlank { "File Import" }
                            if (cols.size >= 7) level = cols[6].trim().ifBlank { "A2" }
                        }
                        // Case E: Word | Meaning | Example | Translation | Topic | Level
                        else -> {
                            meaning = col1
                            example = col2
                            if (cols.size >= 4) translation = cols[3].trim()
                            if (cols.size >= 5) topic = cols[4].trim().ifBlank { "File Import" }
                            if (cols.size >= 6) level = cols[5].trim().ifBlank { "A2" }
                        }
                    }
                } else {
                    meaning = cols[1].trim()
                }

                if (eng.isNotBlank() && meaning.isNotBlank()) {
                    val normalizedPos = com.example.data.PartOfSpeechHelper.formatDisplay(pos, eng, meaning, example)
                    importedList.add(
                        Word(
                            word = eng,
                            pronunciation = ipa,
                            meaning = meaning,
                            example = example,
                            translation = translation,
                            topic = topic,
                            level = level,
                            partOfSpeech = normalizedPos
                        )
                    )
                } else if (eng.isNotBlank()) {
                    errorCount++
                }
            } else {
                errorCount++
            }
        }
        return Pair(importedList, errorCount)
    }

    fun importWordsWithDuplicateOverwrite(wordsToImport: List<Word>): ImportResult {
        var newCount = 0
        var duplicateOverwriteCount = 0
        var errorCount = 0

        val existingWordsList = allWords.value
        val existingMap = existingWordsList.associateBy { it.word.lowercase().trim() }

        val newWordsToInsert = mutableListOf<Word>()
        val existingWordsToUpdate = mutableListOf<Word>()

        for (w in wordsToImport) {
            val key = w.word.lowercase().trim()
            if (key.isBlank()) {
                errorCount++
                continue
            }

            if (existingMap.containsKey(key)) {
                // DUPLICATE WORD FOUND: OVERWRITE / UPDATE existing word entry (keeping user non-duplicates intact)
                val oldWord = existingMap[key]!!
                val updated = oldWord.copy(
                    pronunciation = w.pronunciation.ifBlank { oldWord.pronunciation },
                    meaning = w.meaning.ifBlank { oldWord.meaning },
                    example = w.example.ifBlank { oldWord.example },
                    translation = w.translation.ifBlank { oldWord.translation },
                    topic = w.topic.ifBlank { oldWord.topic },
                    level = w.level.ifBlank { oldWord.level },
                    partOfSpeech = w.partOfSpeech.ifBlank { oldWord.partOfSpeech },
                    dateAdded = System.currentTimeMillis()
                )
                existingWordsToUpdate.add(updated)
                duplicateOverwriteCount++
            } else {
                // NEW WORD: Insert into DB
                newWordsToInsert.add(w)
                newCount++
            }
        }

        viewModelScope.launch {
            if (existingWordsToUpdate.isNotEmpty()) {
                for (u in existingWordsToUpdate) {
                    repository.updateWord(u)
                }
            }
            if (newWordsToInsert.isNotEmpty()) {
                repository.insertWords(newWordsToInsert)
            }
            if (newCount > 0 || duplicateOverwriteCount > 0) {
                awardXpAndCoins((newCount + duplicateOverwriteCount) * 5, newCount + duplicateOverwriteCount)
            }
        }

        return ImportResult(
            success = newCount,
            duplicates = duplicateOverwriteCount,
            errors = errorCount
        )
    }

    fun importFromCsvText(csvText: String): ImportResult = try {
        val rows = parseCsvText(csvText)
        val (parsedWords, parseErrors) = parseRowsToWords(rows)
        if (parsedWords.isEmpty()) {
            ImportResult(0, 0, parseErrors, errorMsg = "Không tìm thấy dòng từ vựng hợp lệ nào.")
        } else {
            val res = importWordsWithDuplicateOverwrite(parsedWords)
            ImportResult(res.success, res.duplicates, res.errors + parseErrors)
        }
    } catch (e: Exception) {
        ImportResult(0, 0, 1, errorMsg = e.localizedMessage)
    }

    fun processImportFromUri(context: android.content.Context, uri: android.net.Uri): ImportResult {
        return try {
            val rows = com.example.utils.VocabFileHelper.parseUploadedFile(context, uri)

            val (parsedWords, parseErrors) = parseRowsToWords(rows)
            if (parsedWords.isEmpty()) {
                return ImportResult(
                    0,
                    0,
                    parseErrors,
                    errorMsg = if (rows.isEmpty()) {
                        "File rỗng hoặc không đúng định dạng TXT / Word (.docx) / Excel (.xlsx)!"
                    } else {
                        "Không tìm thấy dữ liệu từ vựng hợp lệ trong file!"
                    }
                )
            }

            val result = importWordsWithDuplicateOverwrite(parsedWords)
            ImportResult(
                success = result.success,
                duplicates = result.duplicates,
                errors = result.errors + parseErrors
            )
        } catch (e: Exception) {
            e.printStackTrace()
            ImportResult(0, 0, 1, errorMsg = "Lỗi khi đọc file: ${e.localizedMessage}")
        }
    }

    fun generateVocabularyExportContent(wordsToExport: List<Word> = allWords.value): String {
        return com.example.utils.VocabFileHelper.buildTxtString(wordsToExport)
    }

    fun exportAndShareVocabulary(context: android.content.Context, format: String = com.example.utils.VocabFileHelper.FORMAT_EXCEL) {
        viewModelScope.launch {
            com.example.utils.VocabFileHelper.exportVocabularyFile(
                context = context,
                words = allWords.value,
                format = format
            )
        }
    }
}

data class ImportResult(
    val success: Int,
    val duplicates: Int,
    val errors: Int,
    val errorMsg: String? = null
)

