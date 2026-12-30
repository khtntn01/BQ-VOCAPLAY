package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sentence_patterns")
data class SentencePattern(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val structure: String,
    val pronunciation: String,
    val meaning: String,
    val example: String = "",
    val exampleTranslation: String = "",
    val topic: String = "Giao tiếp hàng ngày",
    val level: String = "A1",
    val isFavorite: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis()
) {
    /** Text read aloud by default TTS button: prefer clean example if structure has placeholders like ..., else structure. */
    val spokenStructure: String
        get() = structure
            .replace(Regex("\\+\\s*V-ing", RegexOption.IGNORE_CASE), "doing something")
            .replace(Regex("\\+\\s*V\\b"), "do something")
            .replace(Regex("\\+\\s*N\\b"), "something")
            .replace(Regex("\\+\\s*Adj\\b", RegexOption.IGNORE_CASE), "something")
            .replace("...", "something")
            .replace("___", "something")
            .replace(Regex("\\s+"), " ")
            .trim()
}

@Dao
interface SentencePatternDao {
    @Query("SELECT * FROM sentence_patterns ORDER BY dateAdded DESC, id DESC")
    fun getAllSentencePatterns(): Flow<List<SentencePattern>>

    @Query("SELECT * FROM sentence_patterns WHERE id = :id")
    suspend fun getSentencePatternById(id: Int): SentencePattern?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSentencePattern(item: SentencePattern): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSentencePatterns(items: List<SentencePattern>)

    @Update
    suspend fun updateSentencePattern(item: SentencePattern)

    @Delete
    suspend fun deleteSentencePattern(item: SentencePattern)

    @Query("DELETE FROM sentence_patterns")
    suspend fun deleteAllSentencePatterns()
}

object InitialSentencePatterns {
    val defaultList: List<SentencePattern> = listOf(
        // Giao tiếp hàng ngày
        SentencePattern(
            structure = "How have you been?",
            pronunciation = "/haʊ hæv juː biːn/",
            meaning = "Dạo này bạn thế nào rồi?",
            example = "Hi Minh! It's been a long time. How have you been?",
            exampleTranslation = "Chào Minh! Lâu rồi không gặp. Dạo này bạn thế nào rồi?",
            topic = "Giao tiếp hàng ngày",
            level = "A1"
        ),
        SentencePattern(
            structure = "It's nice to meet you.",
            pronunciation = "/ɪts naɪs tə miːt juː/",
            meaning = "Rất vui được gặp bạn.",
            example = "Hello, I'm Lan. It's nice to meet you.",
            exampleTranslation = "Xin chào, tôi là Lan. Rất vui được gặp bạn.",
            topic = "Giao tiếp hàng ngày",
            level = "A1"
        ),
        SentencePattern(
            structure = "Could you please repeat that?",
            pronunciation = "/kʊd juː pliːz rɪˈpiːt ðæt/",
            meaning = "Bạn có thể nhắc lại điều đó được không?",
            example = "Sorry, I didn't catch that. Could you please repeat that?",
            exampleTranslation = "Xin lỗi, tôi chưa nghe rõ. Bạn có thể nhắc lại được không?",
            topic = "Giao tiếp hàng ngày",
            level = "A2"
        ),
        SentencePattern(
            structure = "Would you mind + V-ing?",
            pronunciation = "/wʊd juː maɪnd/",
            meaning = "Bạn có phiền nếu làm việc gì đó không?",
            example = "Would you mind opening the window?",
            exampleTranslation = "Bạn có phiền mở cửa sổ giúp tôi không?",
            topic = "Giao tiếp hàng ngày",
            level = "B1"
        ),
        SentencePattern(
            structure = "I'm looking forward to + V-ing.",
            pronunciation = "/aɪm ˈlʊkɪŋ ˈfɔːrwərd tuː/",
            meaning = "Tôi rất mong chờ được làm gì đó.",
            example = "I'm looking forward to seeing you next week.",
            exampleTranslation = "Tôi rất mong chờ được gặp bạn vào tuần tới.",
            topic = "Giao tiếp hàng ngày",
            level = "B1"
        ),
        SentencePattern(
            structure = "Let me know if you need anything.",
            pronunciation = "/let miː noʊ ɪf juː niːd ˈeniθɪŋ/",
            meaning = "Hãy cho tôi biết nếu bạn cần bất cứ điều gì nhé.",
            example = "I'm right here. Let me know if you need anything.",
            exampleTranslation = "Tôi ở ngay đây. Hãy báo cho tôi nếu bạn cần gì nhé.",
            topic = "Giao tiếp hàng ngày",
            level = "A2"
        ),
        // Du lịch & Hỏi đường
        SentencePattern(
            structure = "Excuse me, how do I get to ...?",
            pronunciation = "/ɪkˈskjuːz miː, haʊ duː aɪ ɡet tuː/",
            meaning = "Xin lỗi, làm thế nào để tôi đi đến ...?",
            example = "Excuse me, how do I get to the train station?",
            exampleTranslation = "Xin lỗi, làm thế nào để tôi đi đến nhà ga xe lửa?",
            topic = "Du lịch & Hỏi đường",
            level = "A1"
        ),
        SentencePattern(
            structure = "How long does it take to get to ...?",
            pronunciation = "/haʊ lɒŋ dʌz ɪt teɪk tə ɡet tuː/",
            meaning = "Mất bao lâu để đi đến ...?",
            example = "How long does it take to get to the airport?",
            exampleTranslation = "Mất bao lâu để đi đến sân bay?",
            topic = "Du lịch & Hỏi đường",
            level = "A2"
        ),
        SentencePattern(
            structure = "I'd like to book a room for ... nights.",
            pronunciation = "/aɪd laɪk tə bʊk ə ruːm fɔːr ... naɪts/",
            meaning = "Tôi muốn đặt một phòng trong ... đêm.",
            example = "I'd like to book a room for two nights, please.",
            exampleTranslation = "Tôi muốn đặt một phòng trong hai đêm.",
            topic = "Du lịch & Hỏi đường",
            level = "A2"
        ),
        SentencePattern(
            structure = "Could you take a photo for us?",
            pronunciation = "/kʊd juː teɪk ə ˈfoʊtoʊ fɔːr ʌs/",
            meaning = "Bạn có thể chụp giúp chúng tôi một tấm ảnh không?",
            example = "Excuse me, could you take a photo for us?",
            exampleTranslation = "Xin lỗi, bạn có thể chụp giúp chúng tôi một bức ảnh không?",
            topic = "Du lịch & Hỏi đường",
            level = "A1"
        ),
        // Nhà hàng & Ăn uống
        SentencePattern(
            structure = "Can I see the menu, please?",
            pronunciation = "/kæn aɪ siː ðə ˈmenjuː pliːz/",
            meaning = "Cho tôi xem thực đơn được không?",
            example = "Excuse me, can I see the menu, please?",
            exampleTranslation = "Xin lỗi, cho tôi xem thực đơn được không ạ?",
            topic = "Nhà hàng & Ăn uống",
            level = "A1"
        ),
        SentencePattern(
            structure = "I'd like to order ...",
            pronunciation = "/aɪd laɪk tə ˈɔːrdər/",
            meaning = "Tôi muốn gọi món ...",
            example = "I'd like to order a bowl of pho and iced tea.",
            exampleTranslation = "Tôi muốn gọi một bát phở và trà đá.",
            topic = "Nhà hàng & Ăn uống",
            level = "A1"
        ),
        SentencePattern(
            structure = "Could we have the bill, please?",
            pronunciation = "/kʊd wiː hæv ðə bɪl pliːz/",
            meaning = "Cho chúng tôi thanh toán hóa đơn nhé?",
            example = "The food was great. Could we have the bill, please?",
            exampleTranslation = "Đồ ăn rất ngon. Cho chúng tôi xin hóa đơn nhé?",
            topic = "Nhà hàng & Ăn uống",
            level = "A2"
        ),
        SentencePattern(
            structure = "What do you recommend?",
            pronunciation = "/wɒt duː juː ˌrekəˈmend/",
            meaning = "Bạn gợi ý món nào ngon?",
            example = "It's my first time here. What do you recommend?",
            exampleTranslation = "Đây là lần đầu tôi đến đây. Bạn gợi ý món nào?",
            topic = "Nhà hàng & Ăn uống",
            level = "A2"
        ),
        // Mua sắm
        SentencePattern(
            structure = "How much does this cost?",
            pronunciation = "/haʊ mʌtʃ dʌz ðɪs kɒst/",
            meaning = "Cái này giá bao nhiêu tiền?",
            example = "How much does this blue jacket cost?",
            exampleTranslation = "Chiếc áo khoác xanh này giá bao nhiêu tiền?",
            topic = "Mua sắm",
            level = "A1"
        ),
        SentencePattern(
            structure = "Do you have this in a larger size?",
            pronunciation = "/duː juː hæv ðɪs ɪn ə ˈlɑːrdʒər saɪz/",
            meaning = "Bạn có cái này cỡ lớn hơn không?",
            example = "I like this shirt. Do you have this in a larger size?",
            exampleTranslation = "Tôi thích chiếc áo này. Bạn có cỡ lớn hơn không?",
            topic = "Mua sắm",
            level = "A2"
        ),
        SentencePattern(
            structure = "Can I pay by card?",
            pronunciation = "/kæn aɪ peɪ baɪ kɑːrd/",
            meaning = "Tôi có thể thanh toán bằng thẻ không?",
            example = "I don't have much cash. Can I pay by card?",
            exampleTranslation = "Tôi không có nhiều tiền mặt. Tôi trả bằng thẻ được không?",
            topic = "Mua sắm",
            level = "A1"
        ),
        SentencePattern(
            structure = "I'm just looking around, thank you.",
            pronunciation = "/aɪm dʒʌst ˈlʊkɪŋ əˈraʊnd θæŋk juː/",
            meaning = "Tôi chỉ xem qua thôi, cảm ơn bạn.",
            example = "Thanks for asking. I'm just looking around, thank you.",
            exampleTranslation = "Cảm ơn bạn đã hỏi thăm. Tôi chỉ xem qua thôi.",
            topic = "Mua sắm",
            level = "A2"
        ),
        // Công việc & Phỏng vấn
        SentencePattern(
            structure = "Could we schedule a meeting for ...?",
            pronunciation = "/kʊd wiː ˈskedʒuːl ə ˈmiːtɪŋ fɔːr/",
            meaning = "Chúng ta có thể sắp xếp một cuộc họp vào ... không?",
            example = "Could we schedule a meeting for Tuesday morning?",
            exampleTranslation = "Chúng ta có thể hẹn họp vào sáng thứ Ba không?",
            topic = "Công việc & Phỏng vấn",
            level = "B1"
        ),
        SentencePattern(
            structure = "In my opinion, we should ...",
            pronunciation = "/ɪn maɪ əˈpɪnjən wiː ʃʊd/",
            meaning = "Theo ý kiến của tôi, chúng ta nên ...",
            example = "In my opinion, we should focus on quality first.",
            exampleTranslation = "Theo quan điểm của tôi, chúng ta nên ưu tiên chất lượng trước.",
            topic = "Công việc & Phỏng vấn",
            level = "B1"
        ),
        SentencePattern(
            structure = "I'm responsible for + V-ing.",
            pronunciation = "/aɪm rɪˈspɒnsəbl fɔːr/",
            meaning = "Tôi chịu trách nhiệm về việc ...",
            example = "I'm responsible for managing the marketing team.",
            exampleTranslation = "Tôi chịu trách nhiệm quản lý đội ngũ tiếp thị.",
            topic = "Công việc & Phỏng vấn",
            level = "B1"
        ),
        SentencePattern(
            structure = "Thank you for your time and support.",
            pronunciation = "/θæŋk juː fɔːr jɔːr taɪm ænd səˈpɔːrt/",
            meaning = "Cảm ơn bạn đã dành thời gian và sự hỗ trợ.",
            example = "We appreciate your help. Thank you for your time and support.",
            exampleTranslation = "Chúng tôi trân trọng sự giúp đỡ của bạn. Cảm ơn bạn đã dành thời gian hỗ trợ.",
            topic = "Công việc & Phỏng vấn",
            level = "A2"
        ),
        // Học tập
        SentencePattern(
            structure = "What does ... mean in Vietnamese?",
            pronunciation = "/wɒt dʌz ... miːn ɪn ˌviːetnəˈmiːz/",
            meaning = "Từ ... có nghĩa là gì trong tiếng Việt?",
            example = "Teacher, what does resilient mean in Vietnamese?",
            exampleTranslation = "Thưa cô, từ resilient có nghĩa là gì trong tiếng Việt ạ?",
            topic = "Học tập",
            level = "A1"
        ),
        SentencePattern(
            structure = "How do you pronounce this word?",
            pronunciation = "/haʊ duː juː prəˈnaʊns ðɪs wɜːrd/",
            meaning = "Bạn phát âm từ này như thế nào?",
            example = "It's a new word. How do you pronounce this word?",
            exampleTranslation = "Đây là một từ mới. Từ này phát âm như thế nào ạ?",
            topic = "Học tập",
            level = "A1"
        ),
        SentencePattern(
            structure = "It's important to practice every day.",
            pronunciation = "/ɪts ɪmˈpɔːrtnt tə ˈpræktɪs ˈevri deɪ/",
            meaning = "Điều quan trọng là phải luyện tập mỗi ngày.",
            example = "To speak fluently, it's important to practice every day.",
            exampleTranslation = "Để nói trôi chảy, điều quan trọng là phải luyện tập mỗi ngày.",
            topic = "Học tập",
            level = "A2"
        ),
        SentencePattern(
            structure = "The more you ..., the better you ...",
            pronunciation = "/ðə mɔːr juː ... ðə ˈbetər juː/",
            meaning = "Bạn càng ..., bạn càng ...",
            example = "The more you read English, the better you write.",
            exampleTranslation = "Bạn càng đọc nhiều tiếng Anh, bạn càng viết tốt hơn.",
            topic = "Học tập",
            level = "B2"
        ),
        // Sức khỏe & Khẩn cấp
        SentencePattern(
            structure = "I don't feel well today.",
            pronunciation = "/aɪ doʊnt fiːl wel təˈdeɪ/",
            meaning = "Hôm nay tôi cảm thấy không khỏe.",
            example = "I have a headache. I don't feel well today.",
            exampleTranslation = "Tôi bị đau đầu. Hôm nay tôi thấy không khỏe.",
            topic = "Sức khỏe & Khẩn cấp",
            level = "A1"
        ),
        SentencePattern(
            structure = "Could you call a doctor, please?",
            pronunciation = "/kʊd juː kɔːl ə ˈdɒktər pliːz/",
            meaning = "Bạn có thể gọi bác sĩ giúp tôi không?",
            example = "He fainted suddenly. Could you call a doctor, please?",
            exampleTranslation = "Anh ấy đột ngột ngất xỉu. Làm ơn gọi bác sĩ giúp tôi!",
            topic = "Sức khỏe & Khẩn cấp",
            level = "A2"
        ),
        SentencePattern(
            structure = "Where is the nearest pharmacy?",
            pronunciation = "/wer ɪz ðə ˈnɪərɪst ˈfɑːrməsi/",
            meaning = "Hiệu thuốc gần nhất ở đâu?",
            example = "Excuse me, where is the nearest pharmacy?",
            exampleTranslation = "Xin lỗi, hiệu thuốc gần nhất ở đâu vậy ạ?",
            topic = "Sức khỏe & Khẩn cấp",
            level = "A2"
        ),
        SentencePattern(
            structure = "Make sure to get enough rest.",
            pronunciation = "/meɪk ʃʊr tə ɡet ɪˈnʌf rest/",
            meaning = "Hãy đảm bảo bạn nghỉ ngơi đầy đủ nhé.",
            example = "Drink warm water and make sure to get enough rest.",
            exampleTranslation = "Hãy uống nước ấm và nhớ nghỉ ngơi đầy đủ nhé.",
            topic = "Sức khỏe & Khẩn cấp",
            level = "A2"
        )
    )
}
