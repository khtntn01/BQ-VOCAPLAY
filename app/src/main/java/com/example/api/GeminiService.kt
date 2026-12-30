package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// Models for Gemini REST API
data class GeminiRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null,
    val generationConfig: GenerationConfig? = null
)

data class Content(
    val parts: List<Part>,
    val role: String? = null
)

data class InlineData(
    val mimeType: String,
    val data: String
)

data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null,
    val maxOutputTokens: Int? = null
)

object GeminiClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    interface GeminiApi {
        @POST("v1beta/models/gemini-3.1-flash-lite-preview:generateContent")
        suspend fun generateLiteContent(
            @Query("key") apiKey: String,
            @Body request: GeminiRequest
        ): ResponseBody

        @POST("v1beta/models/gemini-flash-latest:generateContent")
        suspend fun generateFlashLatestContent(
            @Query("key") apiKey: String,
            @Body request: GeminiRequest
        ): ResponseBody

        @POST("v1beta/models/gemini-3.5-flash:generateContent")
        suspend fun generateContent(
            @Query("key") apiKey: String,
            @Body request: GeminiRequest
        ): ResponseBody
    }

    val service: GeminiApi by lazy {
        retrofit.create(GeminiApi::class.java)
    }

    // Helper to call Gemini API
    suspend fun getGeminiResponse(prompt: String, customApiKey: String? = null, jsonMode: Boolean = false): String = withContext(Dispatchers.IO) {
        val apiKey = if (!customApiKey.isNullOrEmpty()) customApiKey else BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API_KEY_MISSING"
        }

        val request = GeminiRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            generationConfig = if (jsonMode) GenerationConfig(responseMimeType = "application/json") else null
        )

        try {
            val responseBody = service.generateContent(apiKey, request)
            val jsonString = responseBody.string()
            
            // Parse candidate text from raw response
            // Gemini response looks like: {"candidates": [{"content": {"parts": [{"text": "..."}]}}]}
            val candidateText = parseCandidateText(jsonString)
            candidateText ?: "No response from Gemini"
        } catch (e: Exception) {
            e.printStackTrace()
            "ERROR: ${e.localizedMessage ?: "Unknown error occurred"}"
        }
    }

    // Helper for custom API Key Chat conversations with message history (accelerated & detailed)
    suspend fun getGeminiChatResponse(
        history: List<Content>,
        customApiKey: String,
        systemInstruction: Content? = null
    ): String = withContext(Dispatchers.IO) {
        if (customApiKey.isEmpty()) {
            return@withContext "API_KEY_MISSING"
        }

        val request = GeminiRequest(
            contents = history,
            systemInstruction = systemInstruction,
            generationConfig = GenerationConfig(
                temperature = 0.2f,
                maxOutputTokens = 1600
            )
        )

        // 1. First prioritize gemini-3.1-flash-lite-preview for ultra-fast response speed
        try {
            val responseBody = service.generateLiteContent(customApiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (candidateText != null) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Second try gemini-flash-latest if lite is busy
        try {
            val responseBody = service.generateFlashLatestContent(customApiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (candidateText != null) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3. Fallback to standard 3.5-flash
        try {
            val responseBody = service.generateContent(customApiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            candidateText ?: "No response from Gemini"
        } catch (e: Exception) {
            e.printStackTrace()
            "ERROR: ${e.localizedMessage ?: "Unknown error occurred"}"
        }
    }

    // Ultra-fast helper optimized specifically for real-time voice & oral communication room
    suspend fun getGeminiFastChatResponse(
        history: List<Content>,
        customApiKey: String,
        systemInstruction: Content? = null
    ): String = withContext(Dispatchers.IO) {
        if (customApiKey.isEmpty()) {
            return@withContext "API_KEY_MISSING"
        }

        val request = GeminiRequest(
            contents = history,
            systemInstruction = systemInstruction,
            generationConfig = GenerationConfig(
                temperature = 0.4f,
                maxOutputTokens = 85
            )
        )

        try {
            // First try the ultra-fast lite model for near-instant conversational latency
            val responseBody = service.generateLiteContent(customApiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (candidateText != null) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            // Second try gemini-flash-latest if lite is temporarily unavailable
            val responseBody = service.generateFlashLatestContent(customApiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (candidateText != null) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Fallback to standard 3.5-flash
        try {
            val responseBody = service.generateContent(customApiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            candidateText ?: "No response from Gemini"
        } catch (e: Exception) {
            e.printStackTrace()
            "ERROR: ${e.localizedMessage ?: "Unknown error occurred"}"
        }
    }

    suspend fun analyzeImageForVocabulary(
        imageBase64: String,
        mimeType: String = "image/jpeg",
        customApiKey: String? = null
    ): String = withContext(Dispatchers.IO) {
        val apiKey = if (!customApiKey.isNullOrEmpty()) customApiKey else BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API_KEY_MISSING"
        }

        val prompt = """
            Analyze this image carefully. Identify 3 to 6 key objects, actions, or concepts visible in the image that are useful for learning English vocabulary.
            For each detected item, return a JSON array of objects with the following structure:
            [
              {
                "word": "English word or short phrase",
                "partOfSpeech": "(n) Danh từ, (v) Động từ, (adj) Tính từ, (adv) Trạng từ, hoặc (phr) Cụm từ",
                "pronunciation": "/IPA pronunciation/",
                "meaning": "Tất cả các nét nghĩa tiếng Việt thông dụng, đầy đủ và rõ ràng",
                "topic": "Chủ đề (ví dụ: Cuộc sống, Động vật, Đồ vật, Đồ ăn, Thiên nhiên, Công sở)",
                "level": "A1, A2, B1 hoặc B2",
                "example": "A clear, natural English example sentence using this word",
                "translation": "Bản dịch tiếng Việt của câu ví dụ"
              }
            ]
            Return strictly valid JSON array. No markdown markers, no extra text.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = mimeType, data = imageBase64))
                    )
                )
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.3f
            )
        )

        // Multi-model failover to prevent HTTP 503 overload:
        // 1. First attempt with gemini-flash-latest (highly available)
        try {
            val responseBody = service.generateFlashLatestContent(apiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (!candidateText.isNullOrBlank()) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        kotlinx.coroutines.delay(400)

        // 2. Second attempt with gemini-3.1-flash-lite-preview
        try {
            val responseBody = service.generateLiteContent(apiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (!candidateText.isNullOrBlank()) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        kotlinx.coroutines.delay(400)

        // 3. Third attempt with gemini-3.5-flash
        try {
            val responseBody = service.generateContent(apiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            candidateText ?: "[]"
        } catch (e: Exception) {
            e.printStackTrace()
            val errorMsg = e.localizedMessage ?: "Unknown error occurred"
            if (errorMsg.contains("503") || errorMsg.contains("overloaded")) {
                "ERROR: Máy chủ AI tạm thời bận do lưu lượng cao (HTTP 503). Vui lòng thử lại sau vài giây!"
            } else {
                "ERROR: $errorMsg"
            }
        }
    }

    suspend fun generateVocabularyFromVietnamese(
        vietnameseInput: String,
        level: String? = null,
        customApiKey: String? = null
    ): String = withContext(Dispatchers.IO) {
        val apiKey = if (!customApiKey.isNullOrEmpty()) customApiKey else BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API_KEY_MISSING"
        }

        val levelPrompt = if (!level.isNullOrBlank() && level != "All") "Độ khó mục tiêu: $level." else ""
        val prompt = """
            Người dùng nhập từ vựng/khái niệm/cụm từ tiếng Việt: "$vietnameseInput".
            Hãy tạo thông tin học từ vựng tiếng Anh tương ứng chuẩn xác và tự nhiên nhất.
            $levelPrompt
            Trả về duy nhất một JSON object có cấu trúc sau:
            {
              "word": "Từ hoặc cụm từ tiếng Anh chuẩn",
              "partOfSpeech": "(n) Danh từ, (v) Động từ, (adj) Tính từ, (adv) Trạng từ, hoặc (phr) Cụm từ",
              "pronunciation": "/phiên âm IPA quốc tế/",
              "meaning": "Tất cả các nét nghĩa tiếng Việt thông dụng, đầy đủ và chuẩn ngữ cảnh",
              "topic": "Chủ đề phù hợp (ví dụ: Giao tiếp, Công việc, Cảm xúc, Học tập, Đời sống, Công nghệ)",
              "level": "A1, A2, B1, B2 hoặc C1",
              "example": "Một câu ví dụ tiếng Anh tự nhiên, thực tế chứa từ này",
              "translation": "Bản dịch tiếng Việt chuẩn xác của câu ví dụ trên"
            }
            Chỉ trả về JSON hợp lệ, không kèm dấu nháy markdown hay bất kỳ văn bản nào khác.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.3f
            )
        )

        // 1. First attempt with gemini-flash-latest
        try {
            val responseBody = service.generateFlashLatestContent(apiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (!candidateText.isNullOrBlank()) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        kotlinx.coroutines.delay(300)

        // 2. Second attempt with gemini-3.1-flash-lite-preview
        try {
            val responseBody = service.generateLiteContent(apiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            if (!candidateText.isNullOrBlank()) return@withContext candidateText
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3. Third attempt with gemini-3.5-flash
        try {
            val responseBody = service.generateContent(apiKey, request)
            val jsonString = responseBody.string()
            val candidateText = parseCandidateText(jsonString)
            candidateText ?: "{}"
        } catch (e: Exception) {
            e.printStackTrace()
            val errorMsg = e.localizedMessage ?: "Unknown error"
            if (errorMsg.contains("503") || errorMsg.contains("overloaded")) {
                "ERROR: Máy chủ AI tạm thời bận (HTTP 503). Vui lòng thử lại sau vài giây!"
            } else {
                "ERROR: $errorMsg"
            }
        }
    }

    private fun parseCandidateText(json: String): String? {
        // First try standard JSONObject parsing for complete unicode, escape, and multi-part support
        try {
            val jsonObject = org.json.JSONObject(json)
            val candidates = jsonObject.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                if (parts != null && parts.length() > 0) {
                    val sb = StringBuilder()
                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        sb.append(part.optString("text", ""))
                    }
                    val res = sb.toString().trim()
                    if (res.isNotEmpty()) return res
                }
            }
        } catch (e: Exception) {
            // Fallback to manual string scanning if needed
        }

        try {
            // Fallback manual scanning
            val textToken = "\"text\":"
            var index = json.indexOf(textToken)
            if (index == -1) return null
            
            index += textToken.length
            // find first quotation mark
            val startQuote = json.indexOf("\"", index)
            if (startQuote == -1) return null
            
            // find closing quotation mark, accounting for escaped quotes
            var endQuote = startQuote + 1
            while (endQuote < json.length) {
                val char = json[endQuote]
                if (char == '\\') {
                    endQuote += 2 // Skip escaped char
                    continue
                }
                if (char == '\"') {
                    break
                }
                endQuote++
            }
            
            if (endQuote >= json.length) return null
            val escapedText = json.substring(startQuote + 1, endQuote)
            
            // Unescape common JSON characters
            return escapedText
                .replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}
