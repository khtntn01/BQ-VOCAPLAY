package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val pronunciation: String,
    val meaning: String,
    val example: String,
    val translation: String,
    val topic: String,
    val level: String = "Beginner",
    val dateAdded: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val learnedStatus: String = "NEW", // "NEW", "LEARNING", "REVIEW", "MASTERED"
    val spacedRepetitionInterval: Int = 1, // in days
    val nextReviewTime: Long = System.currentTimeMillis(),
    val easeFactor: Float = 2.5f,
    val repetitions: Int = 0,
    val partOfSpeech: String = "" // e.g., "(n) Danh từ", "(v) Động từ", "(adj) Tính từ", "(adv) Trạng từ"
) {
    val displayPartOfSpeech: String
        get() = PartOfSpeechHelper.formatDisplay(partOfSpeech, word, meaning, example)

    val shortPartOfSpeechSymbol: String
        get() = PartOfSpeechHelper.getShortSymbol(displayPartOfSpeech)
}

object PartOfSpeechHelper {
    val standardTypes = listOf(
        "(n) Danh từ",
        "(v) Động từ",
        "(adj) Tính từ",
        "(adv) Trạng từ",
        "(prep) Giới từ",
        "(conj) Liên từ",
        "(pron) Đại từ",
        "(phr) Cụm từ"
    )

    fun isLikelyPartOfSpeech(raw: String): Boolean {
        val s = raw.trim().lowercase()
        if (s.isEmpty() || s.length > 35) return false
        val exactTokens = setOf(
            "n", "v", "adj", "adv", "prep", "conj", "pron", "interj", "phr", "idiom",
            "(n)", "(v)", "(adj)", "(adv)", "(prep)", "(conj)", "(pron)", "(interj)", "(phr)",
            "noun", "verb", "adjective", "adverb", "preposition", "conjunction", "pronoun", "phrase", "idiom",
            "danh từ", "động từ", "tính từ", "trạng từ", "giới từ", "liên từ", "đại từ", "thán từ", "cụm từ", "thành ngữ",
            "danh tu", "dong tu", "tinh tu", "trang tu", "gioi tu", "lien tu", "dai tu", "cum tu"
        )
        if (s in exactTokens) return true
        if (s.startsWith("(n)") || s.startsWith("(v)") || s.startsWith("(adj)") ||
            s.startsWith("(adv)") || s.startsWith("(prep)") || s.startsWith("(conj)") ||
            s.startsWith("(pron)") || s.startsWith("(phr)")
        ) return true
        if (s.contains("danh từ") || s.contains("động từ") || s.contains("tính từ") ||
            s.contains("trạng từ") || s.contains("giới từ") || s.contains("liên từ") ||
            s.contains("đại từ") || s.contains("cụm từ")
        ) return true
        return false
    }

    fun normalize(raw: String): String {
        val s = raw.trim()
        if (s.isBlank()) return ""
        val lower = s.lowercase().removeSurrounding("(").removeSurrounding(")").trim()
        return when {
            lower == "n" || lower == "noun" || lower == "danh từ" || lower == "danh tu" ||
                lower == "n) danh từ" || lower == "danh từ (n" -> "(n) Danh từ"
            lower == "v" || lower == "verb" || lower == "động từ" || lower == "dong tu" ||
                lower == "v) động từ" || lower == "động từ (v" -> "(v) Động từ"
            lower == "adj" || lower == "adjective" || lower == "tính từ" || lower == "tinh tu" ||
                lower == "a" || lower == "adj) tính từ" || lower == "tính từ (adj" -> "(adj) Tính từ"
            lower == "adv" || lower == "adverb" || lower == "trạng từ" || lower == "trang tu" ||
                lower == "adv) trạng từ" || lower == "trạng từ (adv" -> "(adv) Trạng từ"
            lower == "prep" || lower == "preposition" || lower == "giới từ" || lower == "gioi tu" ||
                lower == "prep) giới từ" || lower == "giới từ (prep" -> "(prep) Giới từ"
            lower == "conj" || lower == "conjunction" || lower == "liên từ" || lower == "lien tu" ||
                lower == "conj) liên từ" || lower == "liên từ (conj" -> "(conj) Liên từ"
            lower == "pron" || lower == "pronoun" || lower == "đại từ" || lower == "dai tu" ||
                lower == "pron) đại từ" || lower == "đại từ (pron" -> "(pron) Đại từ"
            lower == "phr" || lower == "phrase" || lower == "idiom" || lower == "cụm từ" ||
                lower == "thành ngữ" || lower == "phr) cụm từ" || lower == "cụm từ (phr" -> "(phr) Cụm từ"
            lower == "interj" || lower == "interjection" || lower == "thán từ" -> "(interj) Thán từ"
            else -> {
                when {
                    s.contains("danh từ", ignoreCase = true) && !s.contains("(") -> "(n) $s"
                    s.contains("động từ", ignoreCase = true) && !s.contains("(") -> "(v) $s"
                    s.contains("tính từ", ignoreCase = true) && !s.contains("(") -> "(adj) $s"
                    s.contains("trạng từ", ignoreCase = true) && !s.contains("(") -> "(adv) $s"
                    s.contains("giới từ", ignoreCase = true) && !s.contains("(") -> "(prep) $s"
                    s.contains("liên từ", ignoreCase = true) && !s.contains("(") -> "(conj) $s"
                    s.contains("đại từ", ignoreCase = true) && !s.contains("(") -> "(pron) $s"
                    s.contains("cụm từ", ignoreCase = true) && !s.contains("(") -> "(phr) $s"
                    else -> s
                }
            }
        }
    }

    fun formatDisplay(partOfSpeech: String, word: String, meaning: String, example: String = ""): String {
        val normalized = normalize(partOfSpeech)
        if (normalized.isNotBlank()) return normalized
        return inferPartOfSpeech(word, meaning, example)
    }

    fun getShortSymbol(displayPos: String): String {
        val lower = displayPos.lowercase()
        return when {
            lower.contains("(n)") || lower.contains("danh từ") -> "(n)"
            lower.contains("(v)") || lower.contains("động từ") -> "(v)"
            lower.contains("(adj)") || lower.contains("tính từ") -> "(adj)"
            lower.contains("(adv)") || lower.contains("trạng từ") -> "(adv)"
            lower.contains("(prep)") || lower.contains("giới từ") -> "(prep)"
            lower.contains("(conj)") || lower.contains("liên từ") -> "(conj)"
            lower.contains("(pron)") || lower.contains("đại từ") -> "(pron)"
            lower.contains("(phr)") || lower.contains("cụm từ") -> "(phr)"
            displayPos.startsWith("(") && displayPos.contains(")") ->
                displayPos.substring(0, displayPos.indexOf(")") + 1)
            else -> "(n)"
        }
    }

    fun inferPartOfSpeech(word: String, meaning: String, example: String = ""): String {
        val w = word.trim().lowercase()
        val m = meaning.trim().lowercase()

        // Explicit POS prefix in meaning if any, e.g. "(n) quả táo"
        if (m.startsWith("(n)") || m.startsWith("n.") || m.startsWith("danh từ")) return "(n) Danh từ"
        if (m.startsWith("(v)") || m.startsWith("v.") || m.startsWith("động từ")) return "(v) Động từ"
        if (m.startsWith("(adj)") || m.startsWith("adj.") || m.startsWith("tính từ")) return "(adj) Tính từ"
        if (m.startsWith("(adv)") || m.startsWith("adv.") || m.startsWith("trạng từ")) return "(adv) Trạng từ"

        // Multi-word phrase check
        if (w.contains(" ") && !w.startsWith("to ")) {
            return "(phr) Cụm từ"
        }
        if (w.startsWith("to ")) {
            return "(v) Động từ"
        }

        // Vietnamese meaning indicators
        val nounPrefixes = listOf(
            "sự ", "cuộc ", "niềm ", "lòng ", "tính ", "quả ", "trái ", "cây ", "con ",
            "người ", "nhà ", "ngôi ", "chiếc ", "cái ", "bức ", "tờ ", "quyển ", "cuốn ",
            "bài ", "món ", "nơi ", "vùng ", "khu ", "thành phố", "quốc gia", "môi trường",
            "công nghệ", "giả thuyết", "đồng nghiệp", "xe ", "máy "
        )
        if (nounPrefixes.any { m.startsWith(it) }) return "(n) Danh từ"

        if (m.startsWith("một cách ")) return "(adv) Trạng từ"

        val verbStarts = listOf(
            "khám phá", "thám hiểm", "hợp tác", "cộng tác", "tạo ra", "phát triển",
            "thực hiện", "xây dựng", "bảo vệ", "giải quyết", "cải thiện", "thay đổi",
            "đạt được", "vượt qua", "tập trung", "chia sẻ", "học ", "chạy", "đi ", "ăn ", "uống"
        )
        if (verbStarts.any { m.startsWith(it) }) return "(v) Động từ"

        val adjStarts = listOf(
            "thơm ngon", "sáng tạo", "đổi mới", "kiên cường", "bền bỉ", "hùng biện",
            "dũng cảm", "xuất sắc", "chăm chỉ", "lạc quan", "linh hoạt", "năng động",
            "chân thật", "tận tâm", "hào phóng", "khiêm tốn", "truyền cảm hứng",
            "đam mê", "tháo vát", "chân thành", "tầm nhìn", "nhiệt huyết", "ấm cúng",
            "thân thiện", "đáng tin cậy", "bền vững", "tự lập", "đẹp", "tốt", "nhanh", "chậm"
        )
        if (adjStarts.any { m.startsWith(it) }) return "(adj) Tính từ"

        // English morphology rules
        return when {
            w.endsWith("ly") && w.length > 4 && !w.endsWith("ally") -> "(adv) Trạng từ"
            w.endsWith("ally") -> "(adv) Trạng từ"
            w.endsWith("tion") || w.endsWith("sion") || w.endsWith("ment") ||
                w.endsWith("ness") || w.endsWith("ity") || w.endsWith("ance") ||
                w.endsWith("ence") || w.endsWith("ship") || w.endsWith("hood") ||
                w.endsWith("logy") || w.endsWith("sis") || w.endsWith("ture") -> "(n) Danh từ"
            w.endsWith("ous") || w.endsWith("ful") || w.endsWith("less") ||
                w.endsWith("ive") || w.endsWith("able") || w.endsWith("ible") ||
                w.endsWith("ic") || w.endsWith("al") || w.endsWith("ant") ||
                w.endsWith("ent") || w.endsWith("ary") -> "(adj) Tính từ"
            w.endsWith("ize") || w.endsWith("ise") || w.endsWith("fy") ||
                w.endsWith("ate") || w.endsWith("ect") || w.endsWith("ore") -> "(v) Động từ"
            else -> "(n) Danh từ"
        }
    }
}

