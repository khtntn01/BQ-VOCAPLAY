// Dữ liệu từ vựng khởi tạo và mẫu (chuyển thể 100% từ WordRepository.kt & VocabFileHelper.kt)
window.BQ_INITIAL_WORDS = [
  {
    id: 1,
    word: "apple",
    pronunciation: "/ˈæpəl/",
    meaning: "quả táo",
    example: "I eat an apple every morning.",
    translation: "Tôi ăn một quả táo mỗi sáng.",
    topic: "Food",
    level: "Beginner",
    partOfSpeech: "(n) Danh từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 2,
    word: "explore",
    pronunciation: "/ɪkˈsplɔːr/",
    meaning: "khám phá, thám hiểm",
    example: "We decided to explore the ancient forest.",
    translation: "Chúng tôi quyết định thám hiểm khu rừng cổ kính.",
    topic: "Travel",
    level: "Intermediate",
    partOfSpeech: "(v) Động từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 3,
    word: "technology",
    pronunciation: "/tekˈnɒl.ə.dʒi/",
    meaning: "công nghệ",
    example: "Modern technology has changed how we communicate.",
    translation: "Công nghệ hiện đại đã thay đổi cách chúng ta giao tiếp.",
    topic: "Technology",
    level: "Intermediate",
    partOfSpeech: "(n) Danh từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 4,
    word: "serendipity",
    pronunciation: "/ˌser.ənˈdɪp.ə.ti/",
    meaning: "sự tình cờ may mắn",
    example: "Finding her old diary was a happy serendipity.",
    translation: "Tìm lại cuốn nhật ký cũ của cô ấy là một sự tình cờ may mắn.",
    topic: "Daily Conversation",
    level: "Advanced",
    partOfSpeech: "(n) Danh từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 5,
    word: "adventure",
    pronunciation: "/ədˈventʃər/",
    meaning: "cuộc phiêu lưu",
    example: "Life is a great adventure.",
    translation: "Cuộc sống là một cuộc phiêu lưu vĩ đại.",
    topic: "Travel",
    level: "Beginner",
    partOfSpeech: "(n) Danh từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 6,
    word: "delicious",
    pronunciation: "/dɪˈlɪʃəs/",
    meaning: "thơm ngon",
    example: "This pho smells absolutely delicious.",
    translation: "Món phở này có mùi thơm phức ngon tuyệt vời.",
    topic: "Food",
    level: "Beginner",
    partOfSpeech: "(adj) Tính từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 7,
    word: "innovative",
    pronunciation: "/ˈɪn.ə.və.tɪv/",
    meaning: "sáng tạo, đổi mới",
    example: "The company is known for its innovative designs.",
    translation: "Công ty nổi tiếng với các thiết kế đổi mới sáng tạo.",
    topic: "Business",
    level: "Advanced",
    partOfSpeech: "(adj) Tính từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 8,
    word: "colleague",
    pronunciation: "/ˈkɒl.iːɡ/",
    meaning: "đồng nghiệp",
    example: "She discussed the project with a colleague.",
    translation: "Cô ấy đã thảo luận dự án với một người đồng nghiệp.",
    topic: "Business",
    level: "Intermediate",
    partOfSpeech: "(n) Danh từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 9,
    word: "environment",
    pronunciation: "/ɪnˈvaɪ.rən.mənt/",
    meaning: "môi trường",
    example: "We must work together to protect the environment.",
    translation: "Chúng ta phải cùng nhau bảo vệ môi trường.",
    topic: "Science",
    level: "Intermediate",
    partOfSpeech: "(n) Danh từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  },
  {
    id: 10,
    word: "hypothesis",
    pronunciation: "/haɪˈpɒθ.ə.sɪs/",
    meaning: "giả thuyết",
    example: "The scientist proposed a new hypothesis.",
    translation: "Nhà khoa học đã đề xuất một giả thuyết mới.",
    topic: "Science",
    level: "Advanced",
    partOfSpeech: "(n) Danh từ",
    isFavorite: false,
    learnedStatus: "NEW",
    spacedRepetitionInterval: 1,
    nextReviewTime: Date.now(),
    easeFactor: 2.5,
    repetitions: 0
  }
];

window.BQ_POS_STANDARD_TYPES = [
  "(n) Danh từ",
  "(v) Động từ",
  "(adj) Tính từ",
  "(adv) Trạng từ",
  "(prep) Giới từ",
  "(conj) Liên từ",
  "(pron) Đại từ",
  "(phr) Cụm từ"
];

window.BQ_PartOfSpeechHelper = {
  normalize(raw) {
    const s = (raw || "").trim();
    if (!s) return "";
    const lower = s.toLowerCase().replace(/^\(/, "").replace(/\)$/, "").trim();
    if (["n", "noun", "danh từ", "danh tu", "n) danh từ", "danh từ (n"].includes(lower)) return "(n) Danh từ";
    if (["v", "verb", "động từ", "dong tu", "v) động từ", "động từ (v"].includes(lower)) return "(v) Động từ";
    if (["adj", "adjective", "tính từ", "tinh tu", "a", "adj) tính từ", "tính từ (adj"].includes(lower)) return "(adj) Tính từ";
    if (["adv", "adverb", "trạng từ", "trang tu", "adv) trạng từ", "trạng từ (adv"].includes(lower)) return "(adv) Trạng từ";
    if (["prep", "preposition", "giới từ", "gioi tu", "prep) giới từ", "giới từ (prep"].includes(lower)) return "(prep) Giới từ";
    if (["conj", "conjunction", "liên từ", "lien tu", "conj) liên từ", "liên từ (conj"].includes(lower)) return "(conj) Liên từ";
    if (["pron", "pronoun", "đại từ", "dai tu", "pron) đại từ", "đại từ (pron"].includes(lower)) return "(pron) Đại từ";
    if (["phr", "phrase", "idiom", "cụm từ", "thành ngữ", "phr) cụm từ", "cụm từ (phr"].includes(lower)) return "(phr) Cụm từ";
    if (["interj", "interjection", "thán từ"].includes(lower)) return "(interj) Thán từ";
    return s;
  },
  infer(word, meaning) {
    const w = (word || "").trim().toLowerCase();
    const m = (meaning || "").trim().toLowerCase();
    if (m.startsWith("(n)") || m.startsWith("n.") || m.startsWith("danh từ")) return "(n) Danh từ";
    if (m.startsWith("(v)") || m.startsWith("v.") || m.startsWith("động từ")) return "(v) Động từ";
    if (m.startsWith("(adj)") || m.startsWith("adj.") || m.startsWith("tính từ")) return "(adj) Tính từ";
    if (m.startsWith("(adv)") || m.startsWith("adv.") || m.startsWith("trạng từ")) return "(adv) Trạng từ";
    if (w.includes(" ") && !w.startsWith("to ")) return "(phr) Cụm từ";
    if (w.startsWith("to ")) return "(v) Động từ";
    const nounPrefixes = ["sự ", "cuộc ", "niềm ", "lòng ", "tính ", "quả ", "trái ", "cây ", "con ", "người ", "nhà ", "ngôi ", "chiếc ", "cái ", "bức ", "tờ ", "quyển ", "cuốn ", "bài ", "món ", "nơi ", "vùng ", "khu ", "thành phố", "quốc gia", "môi trường", "công nghệ", "giả thuyết", "đồng nghiệp", "xe ", "máy "];
    if (nounPrefixes.some(p => m.startsWith(p))) return "(n) Danh từ";
    if (m.startsWith("một cách ")) return "(adv) Trạng từ";
    if (w.endsWith("ly") && w.length > 4) return "(adv) Trạng từ";
    if (/(tion|sion|ment|ness|ity|ance|ence|ship|hood|logy|sis|ture)$/.test(w)) return "(n) Danh từ";
    if (/(ous|ful|less|ive|able|ible|ic|al|ant|ent|ary)$/.test(w)) return "(adj) Tính từ";
    if (/(ize|ise|fy|ate|ect|ore)$/.test(w)) return "(v) Động từ";
    return "(n) Danh từ";
  },
  formatDisplay(partOfSpeech, word, meaning) {
    const n = this.normalize(partOfSpeech);
    return n || this.infer(word, meaning);
  },
  getShortSymbol(displayPos) {
    const lower = (displayPos || "").toLowerCase();
    if (lower.includes("(n)") || lower.includes("danh từ")) return "(n)";
    if (lower.includes("(v)") || lower.includes("động từ")) return "(v)";
    if (lower.includes("(adj)") || lower.includes("tính từ")) return "(adj)";
    if (lower.includes("(adv)") || lower.includes("trạng từ")) return "(adv)";
    if (lower.includes("(prep)") || lower.includes("giới từ")) return "(prep)";
    if (lower.includes("(conj)") || lower.includes("liên từ")) return "(conj)";
    if (lower.includes("(pron)") || lower.includes("đại từ")) return "(pron)";
    if (lower.includes("(phr)") || lower.includes("cụm từ")) return "(phr)";
    return "(n)";
  }
};
