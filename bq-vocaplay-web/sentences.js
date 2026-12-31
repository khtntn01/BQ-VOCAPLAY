// ============================================================================
// BQ VOCAPLAY — MẪU CÂU TIẾNG ANH (SENTENCE PATTERNS), XUẤT/NHẬP & HIỂN THỊ NHANH
// Đồng bộ 100% với bản Android (SentencePattern.kt, SentenceFileHelper.kt, SentencePatternsScreen.kt)
// ============================================================================

window.BQ_INITIAL_SENTENCE_PATTERNS = [
  { id: 1, structure: "How have you been?", pronunciation: "/haʊ hæv juː biːn/", meaning: "Dạo này bạn thế nào rồi?", example: "Hi Minh! It's been a long time. How have you been?", exampleTranslation: "Chào Minh! Lâu rồi không gặp. Dạo này bạn thế nào rồi?", topic: "Giao tiếp hàng ngày", level: "A1", isFavorite: false },
  { id: 2, structure: "It's nice to meet you.", pronunciation: "/ɪts naɪs tə miːt juː/", meaning: "Rất vui được gặp bạn.", example: "Hello, I'm Lan. It's nice to meet you.", exampleTranslation: "Xin chào, tôi là Lan. Rất vui được gặp bạn.", topic: "Giao tiếp hàng ngày", level: "A1", isFavorite: false },
  { id: 3, structure: "Could you please repeat that?", pronunciation: "/kʊd juː pliːz rɪˈpiːt ðæt/", meaning: "Bạn có thể nhắc lại điều đó được không?", example: "Sorry, I didn't catch that. Could you please repeat that?", exampleTranslation: "Xin lỗi, tôi chưa nghe rõ. Bạn có thể nhắc lại được không?", topic: "Giao tiếp hàng ngày", level: "A2", isFavorite: false },
  { id: 4, structure: "Would you mind + V-ing?", pronunciation: "/wʊd juː maɪnd/", meaning: "Bạn có phiền nếu làm việc gì đó không?", example: "Would you mind opening the window?", exampleTranslation: "Bạn có phiền mở cửa sổ giúp tôi không?", topic: "Giao tiếp hàng ngày", level: "B1", isFavorite: false },
  { id: 5, structure: "I'm looking forward to + V-ing.", pronunciation: "/aɪm ˈlʊkɪŋ ˈfɔːrwərd tuː/", meaning: "Tôi rất mong chờ được làm gì đó.", example: "I'm looking forward to seeing you next week.", exampleTranslation: "Tôi rất mong chờ được gặp bạn vào tuần tới.", topic: "Giao tiếp hàng ngày", level: "B1", isFavorite: false },
  { id: 6, structure: "Let me know if you need anything.", pronunciation: "/let miː noʊ ɪf juː niːd ˈeniθɪŋ/", meaning: "Hãy cho tôi biết nếu bạn cần bất cứ điều gì nhé.", example: "I'm right here. Let me know if you need anything.", exampleTranslation: "Tôi ở ngay đây. Hãy báo cho tôi nếu bạn cần gì nhé.", topic: "Giao tiếp hàng ngày", level: "A2", isFavorite: false },
  { id: 7, structure: "Excuse me, how do I get to ...?", pronunciation: "/ɪkˈskjuːz miː, haʊ duː aɪ ɡet tuː/", meaning: "Xin lỗi, làm thế nào để tôi đi đến ...?", example: "Excuse me, how do I get to the train station?", exampleTranslation: "Xin lỗi, làm thế nào để tôi đi đến nhà ga xe lửa?", topic: "Du lịch & Hỏi đường", level: "A1", isFavorite: false },
  { id: 8, structure: "How long does it take to get to ...?", pronunciation: "/haʊ lɒŋ dʌz ɪt teɪk tə ɡet tuː/", meaning: "Mất bao lâu để đi đến ...?", example: "How long does it take to get to the airport?", exampleTranslation: "Mất bao lâu để đi đến sân bay?", topic: "Du lịch & Hỏi đường", level: "A2", isFavorite: false },
  { id: 9, structure: "I'd like to book a room for ... nights.", pronunciation: "/aɪd laɪk tə bʊk ə ruːm fɔːr ... naɪts/", meaning: "Tôi muốn đặt một phòng trong ... đêm.", example: "I'd like to book a room for two nights, please.", exampleTranslation: "Tôi muốn đặt một phòng trong hai đêm.", topic: "Du lịch & Hỏi đường", level: "A2", isFavorite: false },
  { id: 10, structure: "Could you take a photo for us?", pronunciation: "/kʊd juː teɪk ə ˈfoʊtoʊ fɔːr ʌs/", meaning: "Bạn có thể chụp giúp chúng tôi một tấm ảnh không?", example: "Excuse me, could you take a photo for us?", exampleTranslation: "Xin lỗi, bạn có thể chụp giúp chúng tôi một bức ảnh không?", topic: "Du lịch & Hỏi đường", level: "A1", isFavorite: false },
  { id: 11, structure: "Can I see the menu, please?", pronunciation: "/kæn aɪ siː ðə ˈmenjuː pliːz/", meaning: "Cho tôi xem thực đơn được không?", example: "Excuse me, can I see the menu, please?", exampleTranslation: "Xin lỗi, cho tôi xem thực đơn được không ạ?", topic: "Nhà hàng & Ăn uống", level: "A1", isFavorite: false },
  { id: 12, structure: "I'd like to order ...", pronunciation: "/aɪd laɪk tə ˈɔːrdər/", meaning: "Tôi muốn gọi món ...", example: "I'd like to order a bowl of pho and iced tea.", exampleTranslation: "Tôi muốn gọi một bát phở và trà đá.", topic: "Nhà hàng & Ăn uống", level: "A1", isFavorite: false },
  { id: 13, structure: "Could we have the bill, please?", pronunciation: "/kʊd wiː hæv ðə bɪl pliːz/", meaning: "Cho chúng tôi thanh toán hóa đơn nhé?", example: "The food was great. Could we have the bill, please?", exampleTranslation: "Đồ ăn rất ngon. Cho chúng tôi xin hóa đơn nhé?", topic: "Nhà hàng & Ăn uống", level: "A2", isFavorite: false },
  { id: 14, structure: "What do you recommend?", pronunciation: "/wɒt duː juː ˌrekəˈmend/", meaning: "Bạn gợi ý món nào ngon?", example: "It's my first time here. What do you recommend?", exampleTranslation: "Đây là lần đầu tôi đến đây. Bạn gợi ý món nào?", topic: "Nhà hàng & Ăn uống", level: "A2", isFavorite: false },
  { id: 15, structure: "How much does this cost?", pronunciation: "/haʊ mʌtʃ dʌz ðɪs kɒst/", meaning: "Cái này giá bao nhiêu tiền?", example: "How much does this blue jacket cost?", exampleTranslation: "Chiếc áo khoác xanh này giá bao nhiêu tiền?", topic: "Mua sắm", level: "A1", isFavorite: false },
  { id: 16, structure: "Do you have this in a larger size?", pronunciation: "/duː juː hæv ðɪs ɪn ə ˈlɑːrdʒər saɪz/", meaning: "Bạn có cái này cỡ lớn hơn không?", example: "I like this shirt. Do you have this in a larger size?", exampleTranslation: "Tôi thích chiếc áo này. Bạn có cỡ lớn hơn không?", topic: "Mua sắm", level: "A2", isFavorite: false },
  { id: 17, structure: "Can I pay by card?", pronunciation: "/kæn aɪ peɪ baɪ kɑːrd/", meaning: "Tôi có thể thanh toán bằng thẻ không?", example: "I don't have much cash. Can I pay by card?", exampleTranslation: "Tôi không có nhiều tiền mặt. Tôi trả bằng thẻ được không?", topic: "Mua sắm", level: "A1", isFavorite: false },
  { id: 18, structure: "I'm just looking around, thank you.", pronunciation: "/aɪm dʒʌst ˈlʊkɪŋ əˈraʊnd θæŋk juː/", meaning: "Tôi chỉ xem qua thôi, cảm ơn bạn.", example: "Thanks for asking. I'm just looking around, thank you.", exampleTranslation: "Cảm ơn bạn đã hỏi thăm. Tôi chỉ xem qua thôi.", topic: "Mua sắm", level: "A2", isFavorite: false },
  { id: 19, structure: "Could we schedule a meeting for ...?", pronunciation: "/kʊd wiː ˈskedʒuːl ə ˈmiːtɪŋ fɔːr/", meaning: "Chúng ta có thể sắp xếp một cuộc họp vào ... không?", example: "Could we schedule a meeting for Tuesday morning?", exampleTranslation: "Chúng ta có thể hẹn họp vào sáng thứ Ba không?", topic: "Công việc & Phỏng vấn", level: "B1", isFavorite: false },
  { id: 20, structure: "In my opinion, we should ...", pronunciation: "/ɪn maɪ əˈpɪnjən wiː ʃʊd/", meaning: "Theo ý kiến của tôi, chúng ta nên ...", example: "In my opinion, we should focus on quality first.", exampleTranslation: "Theo quan điểm của tôi, chúng ta nên ưu tiên chất lượng trước.", topic: "Công việc & Phỏng vấn", level: "B1", isFavorite: false },
  { id: 21, structure: "I'm responsible for + V-ing.", pronunciation: "/aɪm rɪˈspɒnsəbl fɔːr/", meaning: "Tôi chịu trách nhiệm về việc ...", example: "I'm responsible for managing the marketing team.", exampleTranslation: "Tôi chịu trách nhiệm quản lý đội ngũ tiếp thị.", topic: "Công việc & Phỏng vấn", level: "B1", isFavorite: false },
  { id: 22, structure: "Thank you for your time and support.", pronunciation: "/θæŋk juː fɔːr jɔːr taɪm ænd səˈpɔːrt/", meaning: "Cảm ơn bạn đã dành thời gian và sự hỗ trợ.", example: "We appreciate your help. Thank you for your time and support.", exampleTranslation: "Chúng tôi trân trọng sự giúp đỡ của bạn. Cảm ơn bạn đã dành thời gian hỗ trợ.", topic: "Công việc & Phỏng vấn", level: "A2", isFavorite: false },
  { id: 23, structure: "What does ... mean in Vietnamese?", pronunciation: "/wɒt dʌz ... miːn ɪn ˌviːetnəˈmiːz/", meaning: "Từ ... có nghĩa là gì trong tiếng Việt?", example: "Teacher, what does resilient mean in Vietnamese?", exampleTranslation: "Thưa cô, từ resilient có nghĩa là gì trong tiếng Việt ạ?", topic: "Học tập", level: "A1", isFavorite: false },
  { id: 24, structure: "How do you pronounce this word?", pronunciation: "/haʊ duː juː prəˈnaʊns ðɪs wɜːrd/", meaning: "Bạn phát âm từ này như thế nào?", example: "It's a new word. How do you pronounce this word?", exampleTranslation: "Đây là một từ mới. Từ này phát âm như thế nào ạ?", topic: "Học tập", level: "A1", isFavorite: false },
  { id: 25, structure: "It's important to practice every day.", pronunciation: "/ɪts ɪmˈpɔːrtnt tə ˈpræktɪs ˈevri deɪ/", meaning: "Điều quan trọng là phải luyện tập mỗi ngày.", example: "To speak fluently, it's important to practice every day.", exampleTranslation: "Để nói trôi chảy, điều quan trọng là phải luyện tập mỗi ngày.", topic: "Học tập", level: "A2", isFavorite: false },
  { id: 26, structure: "The more you ..., the better you ...", pronunciation: "/ðə mɔːr juː ... ðə ˈbetər juː/", meaning: "Bạn càng ..., bạn càng ...", example: "The more you read English, the better you write.", exampleTranslation: "Bạn càng đọc nhiều tiếng Anh, bạn càng viết tốt hơn.", topic: "Học tập", level: "B2", isFavorite: false },
  { id: 27, structure: "I don't feel well today.", pronunciation: "/aɪ doʊnt fiːl wel təˈdeɪ/", meaning: "Hôm nay tôi cảm thấy không khỏe.", example: "I have a headache. I don't feel well today.", exampleTranslation: "Tôi bị đau đầu. Hôm nay tôi thấy không khỏe.", topic: "Sức khỏe & Khẩn cấp", level: "A1", isFavorite: false },
  { id: 28, structure: "Could you call a doctor, please?", pronunciation: "/kʊd juː kɔːl ə ˈdɒktər pliːz/", meaning: "Bạn có thể gọi bác sĩ giúp tôi không?", example: "He fainted suddenly. Could you call a doctor, please?", exampleTranslation: "Anh ấy đột ngột ngất xỉu. Làm ơn gọi bác sĩ giúp tôi!", topic: "Sức khỏe & Khẩn cấp", level: "A2", isFavorite: false },
  { id: 29, structure: "Where is the nearest pharmacy?", pronunciation: "/wer ɪz ðə ˈnɪərɪst ˈfɑːrməsi/", meaning: "Hiệu thuốc gần nhất ở đâu?", example: "Excuse me, where is the nearest pharmacy?", exampleTranslation: "Xin lỗi, hiệu thuốc gần nhất ở đâu vậy ạ?", topic: "Sức khỏe & Khẩn cấp", level: "A2", isFavorite: false },
  { id: 30, structure: "Make sure to get enough rest.", pronunciation: "/meɪk ʃʊr tə ɡet ɪˈnʌf rest/", meaning: "Hãy đảm bảo bạn nghỉ ngơi đầy đủ nhé.", example: "Drink warm water and make sure to get enough rest.", exampleTranslation: "Hãy uống nước ấm và nhớ nghỉ ngơi đầy đủ nhé.", topic: "Sức khỏe & Khẩn cấp", level: "A2", isFavorite: false }
];

const SentenceFileHelper = {
  headerColumns: [
    "Tiếng Anh",
    "Phiên âm",
    "Nghĩa tiếng Việt",
    "Chủ đề",
    "Trình độ"
  ],

  samplePatterns: window.BQ_INITIAL_SENTENCE_PATTERNS.slice(0, 5),

  spokenStructure(structure) {
    return String(structure || "")
      .replace(/\+\s*V-ing/gi, "doing something")
      .replace(/\+\s*V\b/g, "do something")
      .replace(/\+\s*N\b/g, "something")
      .replace(/\+\s*Adj\b/gi, "something")
      .replace(/\.\.\./g, "something")
      .replace(/___/g, "something")
      .replace(/\s+/g, " ")
      .trim();
  },

  buildTxtString(items) {
    const lines = [this.headerColumns.join(" | ")];
    for (const s of items) {
      const cols = [s.structure, s.pronunciation || "", s.meaning, s.topic || "Giao tiếp hàng ngày", s.level || "A2"];
      lines.push(cols.map(v => String(v || "").replace(/[\r\n|]+/g, " ").trim()).join(" | "));
    }
    return lines.join("\n");
  },

  buildWordDocxBytes(items, title = "DANH SÁCH MẪU CÂU TIẾNG ANH - BQ VOCAPLAY") {
    const esc = (v) => VocabFileHelper.escapeXml(v);
    const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>`;
    const rels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>`;
    let doc = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>
<w:p><w:r><w:rPr><w:b/><w:sz w:val="28"/></w:rPr><w:t>${esc(title)}</w:t></w:r></w:p>
<w:p><w:r><w:t>Bạn có thể chỉnh sửa bảng 5 cột bên dưới (Tiếng Anh, Phiên âm, Nghĩa tiếng Việt, Chủ đề, Trình độ) hoặc thêm dòng mới rồi tải lên BQ VocaPlay.</w:t></w:r></w:p>
<w:tbl><w:tblPr><w:tblBorders>
<w:top w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:left w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:bottom w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:right w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:insideH w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>
<w:insideV w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>
</w:tblBorders></w:tblPr><w:tr>`;
    this.headerColumns.forEach(c => {
      doc += `<w:tc><w:p><w:r><w:rPr><w:b/></w:rPr><w:t>${esc(c)}</w:t></w:r></w:p></w:tc>`;
    });
    doc += `</w:tr>`;
    items.forEach(s => {
      const cells = [s.structure, s.pronunciation || "", s.meaning, s.topic || "", s.level || ""];
      doc += `<w:tr>`;
      cells.forEach(c => { doc += `<w:tc><w:p><w:r><w:t>${esc(c)}</w:t></w:r></w:p></w:tc>`; });
      doc += `</w:tr>`;
    });
    doc += `</w:tbl><w:sectPr/></w:body></w:document>`;
    return VocabFileHelper.createZipBytes([
      { name: "[Content_Types].xml", content: contentTypes },
      { name: "_rels/.rels", content: rels },
      { name: "word/document.xml", content: doc }
    ]);
  },

  buildExcelXlsxBytes(items) {
    const esc = (v) => VocabFileHelper.escapeXml(v);
    const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>`;
    const rootRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>`;
    const workbookXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="MauCau" sheetId="1" r:id="rId1"/></sheets>
</workbook>`;
    const wbRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>`;
    const colLetters = ["A", "B", "C", "D", "E"];
    let sheet = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row r="1">`;
    this.headerColumns.forEach((col, i) => {
      sheet += `<c r="${colLetters[i]}1" t="inlineStr"><is><t>${esc(col)}</t></is></c>`;
    });
    sheet += `</row>`;
    items.forEach((s, rIdx) => {
      const rowNum = rIdx + 2;
      const cells = [s.structure, s.pronunciation || "", s.meaning, s.topic || "", s.level || ""];
      sheet += `<row r="${rowNum}">`;
      cells.forEach((val, cIdx) => {
        sheet += `<c r="${colLetters[cIdx]}${rowNum}" t="inlineStr"><is><t>${esc(val)}</t></is></c>`;
      });
      sheet += `</row>`;
    });
    sheet += `</sheetData></worksheet>`;
    return VocabFileHelper.createZipBytes([
      { name: "[Content_Types].xml", content: contentTypes },
      { name: "_rels/.rels", content: rootRels },
      { name: "xl/workbook.xml", content: workbookXml },
      { name: "xl/_rels/workbook.xml.rels", content: wbRels },
      { name: "xl/worksheets/sheet1.xml", content: sheet }
    ]);
  },

  downloadSample(format) {
    if (format === "docx") {
      const bytes = this.buildWordDocxBytes(this.samplePatterns, "FILE MẪU CÂU TIẾNG ANH MẪU - BQ VOCAPLAY");
      VocabFileHelper.triggerDownload("mau_cau_mau_BQ_VocaPlay.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", bytes);
      App.toast("✅ Đã tải xuống file mẫu câu Word (.docx)!");
    } else if (format === "xlsx") {
      const bytes = this.buildExcelXlsxBytes(this.samplePatterns);
      VocabFileHelper.triggerDownload("mau_cau_mau_BQ_VocaPlay.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes);
      App.toast("✅ Đã tải xuống file mẫu câu Excel (.xlsx)!");
    } else {
      const txt = this.buildTxtString(this.samplePatterns);
      VocabFileHelper.triggerDownload("mau_cau_mau_BQ_VocaPlay.txt", "text/plain;charset=utf-8", txt);
      App.toast("✅ Đã tải xuống file mẫu câu Văn bản (.txt)!");
    }
  },

  exportSentences(items, format) {
    if (!items || items.length === 0) {
      App.toast("⚠️ Kho mẫu câu đang trống!");
      return;
    }
    const stamp = new Date().toISOString().replace(/[-:T]/g, "").slice(0, 14);
    if (format === "docx") {
      const bytes = this.buildWordDocxBytes(items, `KHO MẪU CÂU TIẾNG ANH (${items.length} CÂU) - BQ VOCAPLAY`);
      VocabFileHelper.triggerDownload(`BQ_VocaPlay_MauCau_${stamp}.docx`, "application/vnd.openxmlformats-officedocument.wordprocessingml.document", bytes);
      App.toast(`✅ Đã xuất ${items.length} mẫu câu ra file Word (.docx)!`);
    } else if (format === "xlsx") {
      const bytes = this.buildExcelXlsxBytes(items);
      VocabFileHelper.triggerDownload(`BQ_VocaPlay_MauCau_${stamp}.xlsx`, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes);
      App.toast(`✅ Đã xuất ${items.length} mẫu câu ra file Excel (.xlsx)!`);
    } else if (format === "json") {
      const cleanItems = items.map(s => ({
        structure: s.structure,
        pronunciation: s.pronunciation || "",
        meaning: s.meaning,
        topic: s.topic || "Giao tiếp hàng ngày",
        level: s.level || "A2"
      }));
      VocabFileHelper.triggerDownload(`BQ_VocaPlay_MauCau_${stamp}.json`, "application/json;charset=utf-8", JSON.stringify(cleanItems, null, 2));
      App.toast(`✅ Đã xuất ${items.length} mẫu câu ra file JSON (.json)!`);
    } else {
      const txt = this.buildTxtString(items);
      VocabFileHelper.triggerDownload(`BQ_VocaPlay_MauCau_${stamp}.txt`, "text/plain;charset=utf-8", txt);
      App.toast(`✅ Đã xuất ${items.length} mẫu câu ra file TXT (.txt)!`);
    }
  },

  copySampleToClipboard() {
    const txt = this.buildTxtString(this.samplePatterns);
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(txt).then(() => App.toast("📋 Đã sao chép mẫu câu chuẩn vào bộ nhớ tạm!")).catch(() => {});
    } else {
      App.toast("📋 Mẫu câu chuẩn đã sẵn sàng!");
    }
  },

  parseRowsToSentencePatterns(rows) {
    const imported = [];
    let errors = 0;
    const headerSet = new Set([
      "tiếng anh", "tieng anh", "english",
      "structure", "pattern", "sentence", "cấu trúc câu", "cau truc cau",
      "cấu trúc", "mẫu câu", "mau cau", "stt"
    ]);
    const isIpaOrBlank = (text) => {
      const s = String(text || "").trim();
      return !s || s.startsWith("/") || s.startsWith("[") ||
        s.includes("/") || s.includes("ˈ") || s.includes("ˌ") || s.includes("ə");
    };

    for (const rawCols of rows) {
      if (!Array.isArray(rawCols)) continue;
      const cols = rawCols.map(c => String(c || "").trim().replace(/^\uFEFF/, ""));
      // Strip leading/trailing empty cells produced by outer '|' pipes (e.g. Markdown tables)
      let start = 0;
      let end = cols.length;
      while (start < end && !cols[start]) start++;
      while (end > start && !cols[end - 1]) end--;
      const cleaned = cols.slice(start, end);
      if (cleaned.length === 0) continue;
      if (cleaned.every(c => /^[:\-=\s]+$/.test(c))) continue;

      const first = cleaned[0].toLowerCase();
      if (headerSet.has(first) ||
        first.startsWith("tiếng anh") ||
        first.startsWith("tieng anh") ||
        first.startsWith("english") ||
        first.startsWith("cấu trúc câu") ||
        first.startsWith("mẫu câu")) continue;

      const adjusted = (/^\d+$/.test(first) && cleaned.length >= 6) ? cleaned.slice(1) : cleaned;
      const structure = (adjusted[0] || "").trim();
      if (!structure) { errors++; continue; }

      let pronunciation = "", meaning = "", example = "", exampleTranslation = "", topic = "Mẫu câu nhập", level = "A2";
      if (adjusted.length >= 7) {
        // Legacy 7-column compatibility
        pronunciation = adjusted[1];
        meaning = adjusted[2];
        example = adjusted[3];
        exampleTranslation = adjusted[4];
        topic = adjusted[5] || "Mẫu câu nhập";
        level = adjusted[6] || "A2";
      } else if (adjusted.length >= 5) {
        // Standard 5-column format: Tiếng Anh | Phiên âm | Nghĩa tiếng Việt | Chủ đề | Trình độ
        pronunciation = adjusted[1];
        meaning = adjusted[2];
        topic = adjusted[3] || "Mẫu câu nhập";
        level = adjusted[4] || "A2";
      } else if (adjusted.length === 4) {
        const col1 = adjusted[1];
        if (isIpaOrBlank(col1)) {
          pronunciation = col1;
          meaning = adjusted[2];
          topic = adjusted[3] || "Mẫu câu nhập";
        } else {
          meaning = col1;
          topic = adjusted[2] || "Mẫu câu nhập";
          level = adjusted[3] || "A2";
        }
      } else if (adjusted.length === 3) {
        const col1 = adjusted[1];
        if (isIpaOrBlank(col1)) {
          pronunciation = col1;
          meaning = adjusted[2];
        } else {
          meaning = col1;
          topic = adjusted[2] || "Mẫu câu nhập";
        }
      } else if (adjusted.length === 2) {
        meaning = adjusted[1];
      } else {
        errors++;
        continue;
      }

      if (!meaning) { errors++; continue; }
      imported.push({ structure, pronunciation, meaning, example, exampleTranslation, topic, level });
    }
    return { imported, errors };
  },

  async importFromFile(file) {
    const name = (file.name || "").toLowerCase();
    if (name.endsWith(".json")) {
      const txt = await file.text();
      const arr = JSON.parse(txt);
      if (!Array.isArray(arr)) return { imported: [], errors: 1 };
      return {
        imported: arr.filter(x => x && x.structure && x.meaning).map(x => ({
          structure: String(x.structure).trim(),
          pronunciation: String(x.pronunciation || "").trim(),
          meaning: String(x.meaning).trim(),
          example: String(x.example || "").trim(),
          exampleTranslation: String(x.exampleTranslation || "").trim(),
          topic: String(x.topic || "Mẫu câu nhập").trim(),
          level: String(x.level || "A2").trim()
        })),
        errors: 0
      };
    }
    const rows = await VocabFileHelper.parseUploadedFile(file);
    return this.parseRowsToSentencePatterns(rows);
  },

  parseTxtOrCsvContent(raw) {
    const rows = VocabFileHelper.parsePlainTextRows(raw);
    return this.parseRowsToSentencePatterns(rows);
  }
};

// ============================================================================
// EXTEND APP WITH SENTENCE PATTERNS TAB, HOME QUICK CARD & SETTINGS CARDS
// ============================================================================
Object.assign(App, {
  speakEnglishWithRate(text, rate = 1.0) {
    if (!("speechSynthesis" in window) || !text) return;
    try {
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(text);
      utter.lang = "en-US";
      const isFemale = this.state.commPartnerGender === "female";
      const voices = window.speechSynthesis.getVoices().filter(v => (v.lang || "").toLowerCase().startsWith("en"));
      if (voices.length > 0) {
        const preferred = voices.find(v => {
          const n = v.name.toLowerCase();
          return isFemale
            ? (n.includes("aria") || n.includes("jenny") || n.includes("zira") || n.includes("female") || n.includes("google us english"))
            : (n.includes("guy") || n.includes("david") || n.includes("mark") || n.includes("male"));
        });
        utter.voice = preferred || voices[0];
      }
      utter.pitch = 1.0;
      utter.rate = Math.max(0.5, Math.min(1.8, rate));
      window.speechSynthesis.speak(utter);
    } catch (e) {}
  },

  getFilteredSentencePatterns() {
    const list = this.state.sentencePatterns || [];
    const q = (this.state.sentenceSearchQuery || "").trim().toLowerCase();
    const topic = this.state.sentenceTopicFilter || "ALL";
    const level = this.state.sentenceLevelFilter || "ALL";
    return list.filter(s => {
      const matchTopic = topic === "ALL" ? true : (topic === "FAV" ? s.isFavorite : s.topic === topic);
      const matchLevel = level === "ALL" || s.level === level;
      const matchQ = !q ||
        (s.structure || "").toLowerCase().includes(q) ||
        (s.pronunciation || "").toLowerCase().includes(q) ||
        (s.meaning || "").toLowerCase().includes(q) ||
        (s.example || "").toLowerCase().includes(q) ||
        (s.exampleTranslation || "").toLowerCase().includes(q) ||
        (s.topic || "").toLowerCase().includes(q);
      return matchTopic && matchLevel && matchQ;
    });
  },

  renderSentencesTab() {
    const all = this.state.sentencePatterns || [];
    const filtered = this.getFilteredSentencePatterns();
    const topics = Array.from(new Set(all.map(s => (s.topic || "").trim()).filter(Boolean))).sort();
    const favCount = all.filter(s => s.isFavorite).length;
    const levels = ["ALL", "A1", "A2", "B1", "B2", "C1"];
    const curTopic = this.state.sentenceTopicFilter || "ALL";
    const curLevel = this.state.sentenceLevelFilter || "ALL";

    return `
      <div class="container-max">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;flex-wrap:wrap;gap:12px;">
          <div>
            <h1 style="font-size:23px;font-weight:900;color:var(--primary);">💬 Mẫu Câu Tiếng Anh</h1>
            <div style="font-size:12.5px;color:var(--on-surface-variant);">
              Hiển thị <strong>${filtered.length}/${all.length}</strong> mẫu câu • Đầy đủ cấu trúc câu, phiên âm IPA, nghĩa tiếng Việt & âm thanh đọc chuẩn
            </div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button class="btn btn-tonal btn-sm" onclick="App.switchTab('settings')">📂 Xuất / Nhập file</button>
            <button class="btn btn-primary" onclick="App.openAddEditSentenceModal(null)">➕ Thêm Mẫu Câu</button>
          </div>
        </div>

        <div class="card" style="padding:14px 16px;margin-bottom:16px;">
          <div style="display:flex;gap:10px;align-items:center;margin-bottom:10px;flex-wrap:wrap;">
            <input type="text" id="sentence-search-input" class="input" style="flex:1;min-width:220px;"
              placeholder="🔍 Tìm cấu trúc câu, phiên âm, nghĩa tiếng Việt, chủ đề..."
              value="${this.escapeHtml(this.state.sentenceSearchQuery || "")}"
              oninput="App.state.sentenceSearchQuery=this.value; App.refreshSentenceListOnly();" />
            ${this.state.sentenceSearchQuery ? `<button class="btn btn-sm btn-tonal" onclick="App.state.sentenceSearchQuery=''; App.render();">✕ Xóa lọc</button>` : ""}
          </div>

          <div class="chip-row" style="margin-bottom:8px;">
            <button class="chip ${curTopic === "ALL" ? "active" : ""}" onclick="App.state.sentenceTopicFilter='ALL'; App.render();">Tất cả (${all.length})</button>
            <button class="chip ${curTopic === "FAV" ? "active" : ""}" onclick="App.state.sentenceTopicFilter='FAV'; App.render();">⭐ Yêu thích (${favCount})</button>
            ${topics.map(t => `
              <button class="chip ${curTopic === t ? "active" : ""}" onclick="App.state.sentenceTopicFilter=${JSON.stringify(t).replace(/"/g, '&quot;')}; App.render();">
                ${this.escapeHtml(t)}
              </button>
            `).join("")}
          </div>

          <div class="chip-row">
            ${levels.map(l => `
              <button class="chip ${curLevel === l ? "active" : ""}" style="font-size:11.5px;padding:4px 10px;"
                onclick="App.state.sentenceLevelFilter='${l}'; App.render();">
                ${l === "ALL" ? "Mọi trình độ" : `Cấp ${l}`}
              </button>
            `).join("")}
          </div>
        </div>

        <div id="sentence-list-container">
          ${this.renderSentenceCardsGridHtml(filtered)}
        </div>
      </div>
    `;
  },

  refreshSentenceListOnly() {
    const el = document.getElementById("sentence-list-container");
    if (el) el.innerHTML = this.renderSentenceCardsGridHtml(this.getFilteredSentencePatterns());
  },

  renderSentenceCardsGridHtml(items) {
    if (!items || items.length === 0) {
      return `
        <div class="card" style="text-align:center;padding:40px 20px;">
          <div style="font-size:48px;">💬</div>
          <div style="font-size:17px;font-weight:900;margin-top:8px;">Không tìm thấy mẫu câu phù hợp</div>
          <div style="font-size:13px;color:var(--on-surface-variant);margin:6px 0 14px;">Hãy thêm mẫu câu mới hoặc khôi phục bộ 30 mẫu câu mặc định!</div>
          <div style="display:flex;justify-content:center;gap:10px;">
            <button class="btn btn-primary" onclick="App.openAddEditSentenceModal(null)">➕ Thêm Mẫu Câu</button>
            <button class="btn btn-tonal" onclick="App.resetDefaultSentencePatterns()">♻️ Khôi phục 30 mẫu gốc</button>
          </div>
        </div>
      `;
    }

    return `
      <div class="grid-2" style="gap:14px;">
        ${items.map(s => {
          const spokenStruct = SentenceFileHelper.spokenStructure(s.structure);
          const spokenEx = s.example || spokenStruct;
          const escStruct = JSON.stringify(spokenStruct).replace(/"/g, "&quot;");
          const escEx = JSON.stringify(spokenEx).replace(/"/g, "&quot;");
          return `
            <div class="card" style="margin-bottom:0;display:flex;flex-direction:column;gap:8px;border:1.5px solid var(--outline-variant);">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                  <span class="badge" style="background:var(--primary-container);color:var(--on-primary-container);">${this.escapeHtml(s.topic || "Giao tiếp hàng ngày")}</span>
                  <span class="badge" style="background:var(--secondary-container);color:var(--on-secondary-container);">${this.escapeHtml(s.level || "A2")}</span>
                </div>
                <div style="display:flex;gap:2px;">
                  <button class="icon-btn" style="padding:4px 7px;" title="Yêu thích" onclick="App.toggleSentenceFavorite(${s.id})">${s.isFavorite ? "⭐" : "☆"}</button>
                  <button class="icon-btn" style="padding:4px 7px;" title="Sửa mẫu câu" onclick="App.openAddEditSentenceModal(${s.id})">✏️</button>
                  <button class="icon-btn" style="padding:4px 7px;" title="Xóa mẫu câu" onclick="App.deleteSentencePattern(${s.id})">🗑️</button>
                </div>
              </div>

              <div class="selectable-text" style="font-size:18px;font-weight:900;color:var(--primary);line-height:1.35;">
                ${this.escapeHtml(s.structure)}
              </div>

              ${s.pronunciation ? `
                <div class="selectable-text" style="font-size:13px;font-style:italic;color:#7C3AED;font-weight:600;">
                  ${this.escapeHtml(s.pronunciation)}
                </div>
              ` : ""}

              <div class="selectable-text" style="font-size:14.5px;font-weight:700;color:var(--on-surface);">
                🇻🇳 ${this.escapeHtml(s.meaning)}
              </div>

              ${s.example ? `
                <div style="padding:10px 12px;border-radius:12px;background:var(--surface-variant);border:1px solid var(--outline-variant);">
                  <div class="selectable-text" style="font-size:13px;font-weight:600;">Ví dụ: ${this.escapeHtml(s.example)}</div>
                  ${s.exampleTranslation ? `<div class="selectable-text" style="font-size:12px;color:var(--on-surface-variant);margin-top:2px;">➔ ${this.escapeHtml(s.exampleTranslation)}</div>` : ""}
                </div>
              ` : ""}

              <div style="display:flex;gap:8px;margin-top:auto;padding-top:4px;flex-wrap:wrap;">
                <button class="btn btn-primary btn-sm" style="flex:1;" onclick="App.speakEnglishWithRate(${escStruct}, 1.0)">
                  🔊 Đọc câu
                </button>
                <button class="btn btn-tonal btn-sm" style="flex:1;" onclick="App.speakEnglishWithRate(${escEx}, 0.72)">
                  🐢 Chậm 0.7x
                </button>
                ${s.example ? `
                  <button class="btn btn-outline btn-sm" style="flex:1;" onclick="App.speakEnglishWithRate(${escEx}, 1.0)">
                    ▶️ Đọc ví dụ
                  </button>
                ` : ""}
              </div>
            </div>
          `;
        }).join("")}
      </div>
    `;
  },

  toggleSentenceFavorite(id) {
    const item = (this.state.sentencePatterns || []).find(s => s.id === id);
    if (!item) return;
    item.isFavorite = !item.isFavorite;
    this.saveState();
    this.render();
  },

  deleteSentencePattern(id) {
    const item = (this.state.sentencePatterns || []).find(s => s.id === id);
    if (!item) return;
    if (!confirm(`Bạn có chắc muốn xóa mẫu câu "${item.structure}" không?`)) return;
    this.state.sentencePatterns = this.state.sentencePatterns.filter(s => s.id !== id);
    this.saveState();
    this.render();
    this.toast("🗑️ Đã xóa mẫu câu!");
  },

  openAddEditSentenceModal(id = null) {
    const existing = id !== null ? (this.state.sentencePatterns || []).find(s => s.id === id) : null;
    const mc = document.getElementById("modal-container");
    if (!mc) return;
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card" style="max-width:560px;">
          <div class="modal-header">
            <div class="modal-title" style="color:var(--primary);">${existing ? "✏️ Chỉnh Sửa Mẫu Câu" : "➕ Thêm Mẫu Câu Tiếng Anh Mới"}</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body" style="display:flex;flex-direction:column;gap:10px;">
            <div>
              <label class="field-label">Cấu trúc câu tiếng Anh *</label>
              <input id="sp-structure" class="input" placeholder="VD: Would you mind + V-ing?" value="${this.escapeHtml(existing?.structure || "")}" />
            </div>
            <div>
              <label class="field-label">Phiên âm (IPA)</label>
              <input id="sp-pron" class="input" placeholder="VD: /wʊd juː maɪnd/" value="${this.escapeHtml(existing?.pronunciation || "")}" />
            </div>
            <div>
              <label class="field-label">Nghĩa tiếng Việt *</label>
              <input id="sp-meaning" class="input" placeholder="VD: Bạn có phiền nếu làm việc gì đó không?" value="${this.escapeHtml(existing?.meaning || "")}" />
            </div>
            <div>
              <label class="field-label">Câu ví dụ tiếng Anh (dùng để đọc âm thanh)</label>
              <input id="sp-example" class="input" placeholder="VD: Would you mind opening the window?" value="${this.escapeHtml(existing?.example || "")}" />
            </div>
            <div>
              <label class="field-label">Dịch nghĩa câu ví dụ</label>
              <input id="sp-ex-trans" class="input" placeholder="VD: Bạn có phiền mở cửa sổ giúp tôi không?" value="${this.escapeHtml(existing?.exampleTranslation || "")}" />
            </div>
            <div class="grid-2" style="gap:10px;">
              <div>
                <label class="field-label">Chủ đề</label>
                <input id="sp-topic" class="input" placeholder="Giao tiếp hàng ngày" value="${this.escapeHtml(existing?.topic || "Giao tiếp hàng ngày")}" />
              </div>
              <div>
                <label class="field-label">Trình độ</label>
                <select id="sp-level" class="select">
                  ${["A1", "A2", "B1", "B2", "C1"].map(l => `<option value="${l}" ${(existing?.level || "A2") === l ? "selected" : ""}>${l}</option>`).join("")}
                </select>
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" onclick="App.submitAddEditSentenceModal(${existing ? existing.id : "null"})">💾 Lưu Mẫu Câu</button>
          </div>
        </div>
      </div>
    `;
  },

  submitAddEditSentenceModal(existingId) {
    const structure = (document.getElementById("sp-structure")?.value || "").trim();
    const pronunciation = (document.getElementById("sp-pron")?.value || "").trim();
    const meaning = (document.getElementById("sp-meaning")?.value || "").trim();
    const example = (document.getElementById("sp-example")?.value || "").trim();
    const exampleTranslation = (document.getElementById("sp-ex-trans")?.value || "").trim();
    const topic = (document.getElementById("sp-topic")?.value || "").trim() || "Giao tiếp hàng ngày";
    const level = document.getElementById("sp-level")?.value || "A2";

    if (!structure || !meaning) {
      this.toast("⚠️ Vui lòng nhập đầy đủ Cấu trúc câu và Nghĩa tiếng Việt!");
      return;
    }

    if (existingId !== null) {
      const idx = this.state.sentencePatterns.findIndex(s => s.id === existingId);
      if (idx >= 0) {
        this.state.sentencePatterns[idx] = { ...this.state.sentencePatterns[idx], structure, pronunciation, meaning, example, exampleTranslation, topic, level };
      }
      this.toast("✅ Đã cập nhật mẫu câu!");
    } else {
      const maxId = (this.state.sentencePatterns || []).reduce((m, s) => Math.max(m, s.id || 0), 0);
      this.state.sentencePatterns.unshift({ id: maxId + 1, structure, pronunciation, meaning, example, exampleTranslation, topic, level, isFavorite: false });
      this.awardXpAndCoins(5, 1);
      this.toast("✅ Đã thêm mẫu câu mới! (+5 XP)");
    }
    this.saveState();
    this.closeModal();
    this.render();
  },

  upsertImportedSentences(items) {
    if (!Array.isArray(this.state.sentencePatterns)) this.state.sentencePatterns = [];
    const map = new Map();
    this.state.sentencePatterns.forEach(s => map.set(String(s.structure || "").trim().toLowerCase(), s));
    let maxId = this.state.sentencePatterns.reduce((m, s) => Math.max(m, s.id || 0), 0);
    let addedCount = 0;
    let updatedCount = 0;

    for (const item of items) {
      const key = String(item.structure || "").trim().toLowerCase();
      if (!key || !item.meaning) continue;
      if (map.has(key)) {
        const old = map.get(key);
        map.set(key, {
          ...old,
          pronunciation: item.pronunciation || old.pronunciation,
          meaning: item.meaning || old.meaning,
          example: item.example || old.example,
          exampleTranslation: item.exampleTranslation || old.exampleTranslation,
          topic: item.topic || old.topic,
          level: item.level || old.level
        });
        updatedCount++;
      } else {
        maxId++;
        const created = { id: maxId, ...item, isFavorite: false };
        map.set(key, created);
        addedCount++;
      }
    }
    this.state.sentencePatterns = Array.from(map.values());
    if (addedCount > 0 || updatedCount > 0) {
      this.awardXpAndCoins((addedCount + updatedCount) * 5, addedCount + updatedCount);
    }
    this.saveState();
    return { addedCount, updatedCount };
  },

  resetDefaultSentencePatterns() {
    const res = this.upsertImportedSentences(window.BQ_INITIAL_SENTENCE_PATTERNS);
    this.render();
    this.toast(`♻️ Đã khôi phục bộ mẫu câu mặc định! (+${res.addedCount} mới, ${res.updatedCount} cập nhật)`);
  },

  openDeleteAllSentencesModal() {
    if (!confirm(`Bạn có chắc chắn muốn xóa toàn bộ ${(this.state.sentencePatterns || []).length} mẫu câu hiện có không?`)) return;
    this.state.sentencePatterns = [];
    this.saveState();
    this.render();
    this.toast("🗑️ Đã xóa toàn bộ mẫu câu!");
  },

  openPasteSentencesModal() {
    const mc = document.getElementById("modal-container");
    if (!mc) return;
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">📋 Dán Nhanh Danh Sách Mẫu Câu</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:12.5px;color:var(--on-surface-variant);margin-bottom:8px;">
              Mỗi dòng 1 mẫu câu (5 cột ngăn cách bằng <code>|</code> hoặc <code>,</code>):<br/>
              <code>Tiếng Anh | Phiên âm | Nghĩa tiếng Việt | Chủ đề | Trình độ</code>
            </p>
            <textarea id="paste-sentences-textarea" class="textarea" style="min-height:150px;"
              placeholder="How have you been? | /haʊ hæv juː biːn/ | Dạo này bạn thế nào rồi? | Giao tiếp hàng ngày | A1"></textarea>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" onclick="App.submitPasteSentencesModal()">📥 Nhập Mẫu Câu</button>
          </div>
        </div>
      </div>
    `;
  },

  submitPasteSentencesModal() {
    const raw = (document.getElementById("paste-sentences-textarea")?.value || "").trim();
    if (!raw) return;
    const { imported, errors } = SentenceFileHelper.parseTxtOrCsvContent(raw);
    if (imported.length === 0) {
      this.toast("⚠️ Không tìm thấy dòng mẫu câu hợp lệ nào!");
      return;
    }
    const { addedCount, updatedCount } = this.upsertImportedSentences(imported);
    this.lastSentenceImportStats = { addedCount, updatedCount, errors };
    this.closeModal();
    this.render();
    this.toast(`✅ Đã nhập mẫu câu: Thêm mới ${addedCount} câu, Cập nhật ${updatedCount} câu!`);
  },

  // --- QUICK DISPLAY HELPERS (1 Word, 1 Sentence Pattern, or Both) ---
  pickFeaturedWordAndSentence(seedOverride = null) {
    const seed = seedOverride !== null ? seedOverride : (this.state.featuredSeed || 0);
    const words = this.state.words || [];
    const sents = this.state.sentencePatterns || [];
    const word = words.length > 0 ? words[Math.abs(seed * 7 + 3) % words.length] : null;
    const sentence = sents.length > 0 ? sents[Math.abs(seed * 5 + 1) % sents.length] : null;
    return { word, sentence };
  },

  renderDailyQuickDisplayCard() {
    if (!this.state.quickDisplayEnabled) return "";
    const showW = Boolean(this.state.showWordItem);
    const showS = Boolean(this.state.showSentenceItem);
    if (!showW && !showS) return "";

    const { word, sentence } = this.pickFeaturedWordAndSentence();
    if ((!showW || !word) && (!showS || !sentence)) return "";

    const modeBadge = (showW && showS) ? "Từ vựng + Mẫu câu" : (showW ? "Chỉ Từ vựng" : "Chỉ Mẫu câu");
    const escWord = word ? JSON.stringify(word.word).replace(/"/g, "&quot;") : "";
    const escSent = sentence ? JSON.stringify(sentence.example || SentenceFileHelper.spokenStructure(sentence.structure)).replace(/"/g, "&quot;") : "";

    return `
      <div class="card" style="border:1.5px solid rgba(21,101,192,0.32);margin-bottom:16px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;align-items:center;gap:8px;">
            <span style="font-size:20px;">✨</span>
            <span style="font-size:15px;font-weight:900;color:var(--primary);">Hiển thị nhanh hôm nay</span>
            <span class="badge" style="background:var(--primary-container);color:var(--on-primary-container);">${modeBadge}</span>
          </div>
          <div style="display:flex;gap:6px;">
            <button class="btn btn-sm btn-tonal" onclick="App.state.featuredSeed=(App.state.featuredSeed||0)+1; App.render();">🔄 Đổi khác</button>
            <button class="btn btn-sm btn-tonal" onclick="App.switchTab('settings')">⚙️ Tùy chỉnh</button>
          </div>
        </div>

        <div class="${(showW && word && showS && sentence) ? "grid-2" : ""}" style="gap:12px;">
          ${showW && word ? `
            <div style="padding:14px;border-radius:14px;background:var(--secondary-container);color:var(--on-secondary-container);display:flex;align-items:center;justify-content:space-between;gap:12px;">
              <div>
                <div style="font-size:10.5px;font-weight:900;opacity:0.85;">📚 1 TỪ VỰNG TIẾNG ANH</div>
                <div style="font-size:20px;font-weight:900;margin-top:2px;">
                  ${this.escapeHtml(word.word)}
                  <span style="font-size:12px;font-weight:700;opacity:0.85;">${this.escapeHtml(PartOfSpeechHelper.formatDisplay(word.partOfSpeech, word.word, word.meaning))}</span>
                </div>
                ${word.pronunciation ? `<div style="font-size:12.5px;font-style:italic;opacity:0.88;">${this.escapeHtml(word.pronunciation)}</div>` : ""}
                <div style="font-size:14px;font-weight:700;margin-top:3px;">🇻🇳 ${this.escapeHtml(word.meaning)}</div>
              </div>
              <div style="display:flex;flex-direction:column;gap:6px;">
                <button class="btn btn-sm btn-primary" onclick="App.speakEnglishWithRate(${escWord}, 1.0)">🔊 Nghe</button>
                <button class="btn btn-sm btn-tonal" onclick="App.speakEnglishWithRate(${escWord}, 0.72)">🐢 Chậm</button>
              </div>
            </div>
          ` : ""}

          ${showS && sentence ? `
            <div style="padding:14px;border-radius:14px;background:var(--tertiary-container);color:var(--on-tertiary-container);display:flex;align-items:center;justify-content:space-between;gap:12px;">
              <div style="cursor:pointer;" onclick="App.switchTab('sentences')">
                <div style="font-size:10.5px;font-weight:900;opacity:0.85;">💬 1 MẪU CÂU TIẾNG ANH</div>
                <div style="font-size:16.5px;font-weight:900;margin-top:2px;">${this.escapeHtml(sentence.structure)}</div>
                ${sentence.pronunciation ? `<div style="font-size:12px;font-style:italic;opacity:0.88;">${this.escapeHtml(sentence.pronunciation)}</div>` : ""}
                <div style="font-size:13.5px;font-weight:700;margin-top:3px;">🇻🇳 ${this.escapeHtml(sentence.meaning)}</div>
              </div>
              <div style="display:flex;flex-direction:column;gap:6px;">
                <button class="btn btn-sm btn-primary" onclick="App.speakEnglishWithRate(${escSent}, 0.96)">🔊 Nghe</button>
                <button class="btn btn-sm btn-tonal" onclick="App.speakEnglishWithRate(${escSent}, 0.72)">🐢 Chậm</button>
              </div>
            </div>
          ` : ""}
        </div>
      </div>
    `;
  },

  renderQuickDisplaySettingsCard() {
    const en = Boolean(this.state.quickDisplayEnabled);
    const showW = Boolean(this.state.showWordItem);
    const showS = Boolean(this.state.showSentenceItem);
    return `
      <div class="card" style="border:1.5px solid rgba(21,101,192,0.28);">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:8px;">
          <div>
            <h3 style="font-size:16px;font-weight:900;color:var(--primary);">👁️ Bật / Tắt Hiển Thị Từ Vựng & Mẫu Câu</h3>
            <div style="font-size:12px;color:var(--on-surface-variant);">
              Tùy chọn hiển thị 1 từ vựng, 1 mẫu câu tiếng Anh hoặc cả 2 trên Trang chủ và Popup nhắc nhở
            </div>
          </div>
          <button class="btn btn-sm ${en ? "btn-primary" : "btn-tonal"}"
            onclick="App.state.quickDisplayEnabled=!App.state.quickDisplayEnabled; App.saveState(); App.render();">
            ${en ? "✅ Đang BẬT" : "☐ Đang TẮT"}
          </button>
        </div>

        ${en ? `
          <div style="margin:10px 0 6px;font-size:12px;font-weight:800;color:var(--on-surface-variant);">Chọn nhanh chế độ hiển thị:</div>
          <div class="chip-row" style="margin-bottom:12px;">
            <button class="chip ${showW && !showS ? "active" : ""}"
              onclick="App.state.showWordItem=true; App.state.showSentenceItem=false; App.saveState(); App.render();">📚 Chỉ Từ vựng</button>
            <button class="chip ${!showW && showS ? "active" : ""}"
              onclick="App.state.showWordItem=false; App.state.showSentenceItem=true; App.saveState(); App.render();">💬 Chỉ Mẫu câu</button>
            <button class="chip ${showW && showS ? "active" : ""}"
              onclick="App.state.showWordItem=true; App.state.showSentenceItem=true; App.saveState(); App.render();">✨ Cả 2 (Từ + Mẫu câu)</button>
          </div>

          <div style="display:flex;justify-content:space-between;align-items:center;padding:9px 12px;border-radius:10px;background:var(--surface-variant);margin-bottom:8px;">
            <div>
              <div style="font-weight:800;font-size:13px;">📚 Hiển thị Từ vựng tiếng Anh</div>
              <div style="font-size:11px;color:var(--on-surface-variant);">Từ vựng, phiên âm IPA, nghĩa tiếng Việt & nút nghe</div>
            </div>
            <button class="btn btn-sm ${showW ? "btn-success" : "btn-tonal"}"
              onclick="App.state.showWordItem=!App.state.showWordItem; App.saveState(); App.render();">
              ${showW ? "BẬT" : "TẮT"}
            </button>
          </div>

          <div style="display:flex;justify-content:space-between;align-items:center;padding:9px 12px;border-radius:10px;background:var(--surface-variant);margin-bottom:10px;">
            <div>
              <div style="font-weight:800;font-size:13px;">💬 Hiển thị Mẫu câu tiếng Anh</div>
              <div style="font-size:11px;color:var(--on-surface-variant);">Cấu trúc câu, phiên âm IPA, nghĩa tiếng Việt & nút nghe</div>
            </div>
            <button class="btn btn-sm ${showS ? "btn-success" : "btn-tonal"}"
              onclick="App.state.showSentenceItem=!App.state.showSentenceItem; App.saveState(); App.render();">
              ${showS ? "BẬT" : "TẮT"}
            </button>
          </div>

          ${(!showW && !showS) ? `
            <div style="font-size:12px;color:var(--error);font-weight:700;">⚠️ Bạn đang tắt cả hai mục. Hãy bật ít nhất Từ vựng hoặc Mẫu câu để hiển thị!</div>
          ` : `
            <button class="btn btn-sm btn-outline btn-block" onclick="App.triggerReminderPopup(App.state.reminderType, App.state.reminderSoundSource, App.state.reminderCustomMessage)">
              🔔 Xem thử hiển thị trên Popup nhắc nhở ngay
            </button>
          `}
        ` : ""}
      </div>
    `;
  },

  renderSentenceImportExportCard() {
    const count = (this.state.sentencePatterns || []).length;
    const stats = this.lastSentenceImportStats;
    return `
      <div class="card" style="border:1.5px solid rgba(124,58,237,0.3);">
        <h3 style="font-size:16px;font-weight:900;color:var(--primary);margin-bottom:6px;">💬 Nhập / Xuất Mẫu Câu Tiếng Anh (Word, Excel, TXT)</h3>
        <p style="font-size:12.5px;color:var(--on-surface-variant);margin-bottom:12px;">
          5 cột: <strong>Tiếng Anh | Phiên âm | Nghĩa tiếng Việt | Chủ đề | Trình độ</strong>. Không xóa mẫu câu cũ, tự động cập nhật khi trùng câu tiếng Anh!
        </p>

        <div style="padding:10px 12px;border-radius:12px;background:var(--surface-variant);margin-bottom:12px;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
            <span style="font-size:12px;font-weight:900;color:var(--primary);">📥 TẢI FILE MẪU CÂU MẪU CHUẨN:</span>
            <button class="btn btn-sm btn-tonal" style="padding:3px 8px;" onclick="SentenceFileHelper.copySampleToClipboard()">📋 Sao chép mẫu</button>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button class="btn btn-sm btn-primary" onclick="SentenceFileHelper.downloadSample('docx')">📄 Mẫu Word (.docx)</button>
            <button class="btn btn-sm btn-success" onclick="SentenceFileHelper.downloadSample('xlsx')">📊 Mẫu Excel (.xlsx)</button>
            <button class="btn btn-sm btn-tonal" onclick="SentenceFileHelper.downloadSample('txt')">📝 Mẫu Text (.txt)</button>
          </div>
        </div>

        <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);margin-bottom:6px;">📥 NHẬP MẪU CÂU TỪ FILE MÁY TÍNH:</div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
          <button class="btn btn-primary btn-sm" onclick="document.getElementById('hidden-import-sentences-input').click()">
            📥 Chọn File Word / Excel / TXT / JSON
          </button>
          <button class="btn btn-tonal btn-sm" onclick="App.openPasteSentencesModal()">
            📋 Dán Nhanh Văn Bản
          </button>
        </div>

        ${stats ? `
          <div style="padding:10px 12px;border-radius:12px;background:var(--primary-container);color:var(--on-primary-container);margin-bottom:12px;font-size:12.5px;">
            <div style="font-weight:900;margin-bottom:4px;">🎉 Kết quả nhập mẫu câu gần nhất:</div>
            <div>✅ Thêm mới: <strong>${stats.addedCount} mẫu câu</strong></div>
            <div>🔄 Cập nhật trùng lặp: <strong>${stats.updatedCount} mẫu câu</strong></div>
            ${stats.errors > 0 ? `<div style="color:var(--error);">❌ Dòng lỗi/bỏ qua: <strong>${stats.errors} dòng</strong></div>` : ""}
          </div>
        ` : ""}

        <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);margin-bottom:6px;">📤 XUẤT KHO MẪU CÂU HIỆN TẠI (${count} CÂU):</div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
          <button class="btn btn-secondary btn-sm" onclick="SentenceFileHelper.exportSentences(App.state.sentencePatterns, 'docx')">📘 Xuất Word (.docx)</button>
          <button class="btn btn-success btn-sm" onclick="SentenceFileHelper.exportSentences(App.state.sentencePatterns, 'xlsx')">📗 Xuất Excel (.xlsx)</button>
          <button class="btn btn-tonal btn-sm" onclick="SentenceFileHelper.exportSentences(App.state.sentencePatterns, 'txt')">📄 Xuất Text (.txt)</button>
          <button class="btn btn-tonal btn-sm" onclick="SentenceFileHelper.exportSentences(App.state.sentencePatterns, 'json')">🗄️ JSON</button>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button class="btn btn-tonal btn-sm" onclick="App.resetDefaultSentencePatterns()">♻️ Khôi phục 30 mẫu gốc</button>
          <button class="btn btn-danger btn-sm" onclick="App.openDeleteAllSentencesModal()">🗑️ Xóa hết mẫu câu</button>
        </div>
      </div>
    `;
  },

  bindSentenceFileInput() {
    const inp = document.getElementById("hidden-import-sentences-input");
    if (!inp) return;
    inp.addEventListener("change", async (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      try {
        const { imported, errors } = await SentenceFileHelper.importFromFile(file);
        if (imported.length > 0) {
          const { addedCount, updatedCount } = this.upsertImportedSentences(imported);
          this.lastSentenceImportStats = { addedCount, updatedCount, errors: errors || 0 };
          this.render();
          this.toast(`💬 Đã nhập mẫu câu từ "${file.name}": Thêm mới ${addedCount}, Cập nhật ${updatedCount}!`);
        } else {
          this.toast(`⚠️ Không tìm thấy mẫu câu hợp lệ trong file "${file.name}"!`);
        }
      } catch (err) {
        this.toast("⚠️ Lỗi đọc file mẫu câu: " + (err.message || err));
      }
      inp.value = "";
    });
  }
});
