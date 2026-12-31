// ============================================================================
// BQ VOCAPLAY 4.12.0 - WINDOWS DESKTOP & WEB EDITION (FULL ENGINE)
// Bảo toàn 100% tính năng, dữ liệu, thuật toán SM-2, 152 Động từ bất quy tắc,
// 10 Chuyên đề Ngữ pháp, 12 Trò chơi & Đấu trường 1vs1, Gemini AI, Nhắc nhở.
// ============================================================================

const PartOfSpeechHelper = {
  standardTypes: [
    "(n) Danh từ",
    "(v) Động từ",
    "(adj) Tính từ",
    "(adv) Trạng từ",
    "(prep) Giới từ",
    "(conj) Liên từ",
    "(pron) Đại từ",
    "(phr) Cụm từ"
  ],

  ALL_FILTER_OPTIONS: [
    "All",
    "(n) Danh từ",
    "(v) Động từ",
    "(adj) Tính từ",
    "(adv) Trạng từ",
    "(prep) Giới từ",
    "(conj) Liên từ",
    "(pron) Đại từ",
    "(phr) Cụm từ"
  ],

  SELECTABLE_OPTIONS: [
    "(n) Danh từ",
    "(v) Động từ",
    "(adj) Tính từ",
    "(adv) Trạng từ",
    "(prep) Giới từ",
    "(conj) Liên từ",
    "(pron) Đại từ",
    "(phr) Cụm từ"
  ],

  isLikelyPartOfSpeech(raw) {
    if (!raw) return false;
    const s = String(raw).trim().toLowerCase();
    if (!s || s.length > 35) return false;
    const exact = new Set([
      "n", "v", "adj", "adv", "prep", "conj", "pron", "interj", "phr", "idiom",
      "(n)", "(v)", "(adj)", "(adv)", "(prep)", "(conj)", "(pron)", "(interj)", "(phr)",
      "noun", "verb", "adjective", "adverb", "preposition", "conjunction", "pronoun", "phrase",
      "danh từ", "động từ", "tính từ", "trạng từ", "giới từ", "liên từ", "đại từ", "thán từ", "cụm từ", "thành ngữ",
      "danh tu", "dong tu", "tinh tu", "trang tu", "gioi tu", "lien tu", "dai tu", "cum tu"
    ]);
    if (exact.has(s)) return true;
    if (/^\((n|v|adj|adv|prep|conj|pron|phr)\)/.test(s)) return true;
    if (/(danh từ|động từ|tính từ|trạng từ|giới từ|liên từ|đại từ|cụm từ)/.test(s)) return true;
    return false;
  },

  normalize(raw) {
    const s = String(raw || "").trim();
    if (!s) return "";
    const lower = s.toLowerCase().replace(/^\(+|\)+$/g, "").trim();
    if (["n", "noun", "danh từ", "danh tu", "n) danh từ", "danh từ (n"].includes(lower)) return "(n) Danh từ";
    if (["v", "verb", "động từ", "dong tu", "v) động từ", "động từ (v"].includes(lower)) return "(v) Động từ";
    if (["adj", "adjective", "tính từ", "tinh tu", "a", "adj) tính từ", "tính từ (adj"].includes(lower)) return "(adj) Tính từ";
    if (["adv", "adverb", "trạng từ", "trang tu", "adv) trạng từ", "trạng từ (adv"].includes(lower)) return "(adv) Trạng từ";
    if (["prep", "preposition", "giới từ", "gioi tu", "prep) giới từ", "giới từ (prep"].includes(lower)) return "(prep) Giới từ";
    if (["conj", "conjunction", "liên từ", "lien tu", "conj) liên từ", "liên từ (conj"].includes(lower)) return "(conj) Liên từ";
    if (["pron", "pronoun", "đại từ", "dai tu", "pron) đại từ", "đại từ (pron"].includes(lower)) return "(pron) Đại từ";
    if (["phr", "phrase", "idiom", "cụm từ", "thành ngữ", "phr) cụm từ", "cụm từ (phr"].includes(lower)) return "(phr) Cụm từ";
    if (["interj", "interjection", "thán từ"].includes(lower)) return "(interj) Thán từ";
    if (s.toLowerCase().includes("danh từ") && !s.includes("(")) return `(n) ${s}`;
    if (s.toLowerCase().includes("động từ") && !s.includes("(")) return `(v) ${s}`;
    if (s.toLowerCase().includes("tính từ") && !s.includes("(")) return `(adj) ${s}`;
    if (s.toLowerCase().includes("trạng từ") && !s.includes("(")) return `(adv) ${s}`;
    return s;
  },

  inferPartOfSpeech(word, meaning) {
    const w = String(word || "").trim().toLowerCase();
    const m = String(meaning || "").trim().toLowerCase();
    if (m.startsWith("(n)") || m.startsWith("n.") || m.startsWith("danh từ")) return "(n) Danh từ";
    if (m.startsWith("(v)") || m.startsWith("v.") || m.startsWith("động từ")) return "(v) Động từ";
    if (m.startsWith("(adj)") || m.startsWith("adj.") || m.startsWith("tính từ")) return "(adj) Tính từ";
    if (m.startsWith("(adv)") || m.startsWith("adv.") || m.startsWith("trạng từ")) return "(adv) Trạng từ";
    if (w.includes(" ") && !w.startsWith("to ")) return "(phr) Cụm từ";
    if (w.startsWith("to ")) return "(v) Động từ";

    const nounPrefixes = ["sự ", "cuộc ", "niềm ", "lòng ", "tính ", "quả ", "trái ", "cây ", "con ", "người ", "nhà ", "ngôi ", "chiếc ", "cái ", "bức ", "tờ ", "quyển ", "cuốn ", "bài ", "món ", "nơi ", "vùng ", "khu ", "thành phố", "quốc gia", "môi trường", "công nghệ", "giả thuyết", "đồng nghiệp"];
    if (nounPrefixes.some(p => m.startsWith(p))) return "(n) Danh từ";
    if (m.startsWith("một cách ")) return "(adv) Trạng từ";

    const verbStarts = ["khám phá", "thám hiểm", "hợp tác", "cộng tác", "tạo ra", "phát triển", "thực hiện", "xây dựng", "bảo vệ", "giải quyết", "cải thiện", "thay đổi", "đạt được", "vượt qua", "tập trung", "chia sẻ", "học ", "chạy", "đi ", "ăn ", "uống"];
    if (verbStarts.some(p => m.startsWith(p))) return "(v) Động từ";

    const adjStarts = ["thơm ngon", "sáng tạo", "đổi mới", "kiên cường", "bền bỉ", "dũng cảm", "xuất sắc", "chăm chỉ", "lạc quan", "linh hoạt", "năng động", "chân thật", "tận tâm", "hào phóng", "khiêm tốn", "đẹp", "tốt", "nhanh", "chậm"];
    if (adjStarts.some(p => m.startsWith(p))) return "(adj) Tính từ";

    if (w.endsWith("ly") && w.length > 4) return "(adv) Trạng từ";
    if (/(tion|sion|ment|ness|ity|ance|ence|ship|hood|logy|sis|ture)$/.test(w)) return "(n) Danh từ";
    if (/(ous|ful|less|ive|able|ible|ic|al|ant|ent|ary)$/.test(w)) return "(adj) Tính từ";
    if (/(ize|ise|fy|ate|ect|ore)$/.test(w)) return "(v) Động từ";
    return "(n) Danh từ";
  },

  formatDisplay(partOfSpeech, word, meaning) {
    const norm = this.normalize(partOfSpeech);
    if (norm) return norm;
    return this.inferPartOfSpeech(word, meaning);
  },

  getBadgeClass(posDisplay) {
    const l = String(posDisplay || "").toLowerCase();
    if (l.includes("(n)") || l.includes("danh từ")) return "pos-badge-n";
    if (l.includes("(v)") || l.includes("động từ")) return "pos-badge-v";
    if (l.includes("(adj)") || l.includes("tính từ")) return "pos-badge-adj";
    if (l.includes("(adv)") || l.includes("trạng từ")) return "pos-badge-adv";
    return "pos-badge-other";
  }
};

// ============================================================================
// SOUND EFFECT & AUDIO ENGINE (DuelSoundEffectManager + Victory MP3 + Reminder)
// ============================================================================
const SoundEngine = {
  ctx: null,
  victoryAudio: null,
  reminderAudio: null,
  reminderLoopTimer: null,
  mediaRecorder: null,
  recordedChunks: [],
  recordingInterval: null,
  recordingSeconds: 0,

  initContext() {
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (AudioCtx) this.ctx = new AudioCtx();
    }
    if (this.ctx && this.ctx.state === "suspended") {
      this.ctx.resume();
    }
  },

  playTone(freq, durationMs, type = "sine", gainVal = 0.18, delayMs = 0) {
    if (!App.state.gameSoundEnabled) return;
    try {
      this.initContext();
      if (!this.ctx) return;
      setTimeout(() => {
        const osc = this.ctx.createOscillator();
        const gain = this.ctx.createGain();
        osc.type = type;
        osc.frequency.setValueAtTime(freq, this.ctx.currentTime);
        gain.gain.setValueAtTime(gainVal, this.ctx.currentTime);
        gain.gain.exponentialRampToValueAtTime(0.001, this.ctx.currentTime + durationMs / 1000);
        osc.connect(gain);
        gain.connect(this.ctx.destination);
        osc.start();
        osc.stop(this.ctx.currentTime + durationMs / 1000);
      }, delayMs);
    } catch (e) {}
  },

  playCorrectHit() {
    this.playTone(587.33, 90, "triangle", 0.2, 0);
    this.playTone(880, 180, "triangle", 0.22, 80);
  },

  playWrongMiss() {
    this.playTone(220, 140, "sawtooth", 0.15, 0);
    this.playTone(164.81, 220, "sawtooth", 0.15, 120);
  },

  playWrongAnswer() {
    this.playWrongMiss();
  },

  playCountdownTick(isGoOrNum = false) {
    if (isGoOrNum === true || isGoOrNum === 0) {
      this.playTone(880, 260, "square", 0.18, 0);
    } else {
      this.playTone(440, 120, "sine", 0.16, 0);
    }
  },

  playBattleStartHorn() {
    this.playTone(523.25, 120, "square", 0.18, 0);
    this.playTone(659.25, 120, "square", 0.18, 110);
    this.playTone(783.99, 260, "square", 0.22, 220);
  },

  playDefeatResult() {
    this.playTone(392.0, 160, "sawtooth", 0.15, 0);
    this.playTone(349.23, 160, "sawtooth", 0.15, 150);
    this.playTone(311.13, 280, "sawtooth", 0.16, 300);
  },

  playMatchChampion() {
    if (!App.state.gameSoundEnabled) return;
    try {
      if (!this.victoryAudio) {
        this.victoryAudio = new Audio("assets/match_victory_sound.mp3");
      }
      this.victoryAudio.currentTime = 0;
      this.victoryAudio.play().catch(() => {
        // Fallback fanfare
        [523.25, 659.25, 783.99, 1046.5].forEach((f, idx) => {
          this.playTone(f, 220, "triangle", 0.22, idx * 140);
        });
      });
    } catch (e) {}
  },

  playFinalVictoryCelebration() {
    this.playMatchChampion();
  },

  stopAllReminderSounds() {
    if (this.reminderLoopTimer) {
      clearInterval(this.reminderLoopTimer);
      this.reminderLoopTimer = null;
    }
    if (this.reminderAudio) {
      try {
        this.reminderAudio.pause();
        this.reminderAudio.currentTime = 0;
      } catch (e) {}
      this.reminderAudio = null;
    }
    App.state.isPlayingReminderPreview = false;
  },

  playAlarmBellPattern(loop = false) {
    this.stopAllReminderSounds();
    App.state.isPlayingReminderPreview = true;
    const ringOnce = () => {
      try {
        this.initContext();
        if (!this.ctx) return;
        [880, 987.77, 880, 1174.66].forEach((freq, i) => {
          setTimeout(() => {
            if (!App.state.isPlayingReminderPreview) return;
            const osc = this.ctx.createOscillator();
            const g = this.ctx.createGain();
            osc.type = "triangle";
            osc.frequency.setValueAtTime(freq, this.ctx.currentTime);
            g.gain.setValueAtTime(0.25, this.ctx.currentTime);
            g.gain.exponentialRampToValueAtTime(0.001, this.ctx.currentTime + 0.18);
            osc.connect(g);
            g.connect(this.ctx.destination);
            osc.start();
            osc.stop(this.ctx.currentTime + 0.18);
          }, i * 200);
        });
      } catch (e) {}
    };
    ringOnce();
    if (loop) {
      this.reminderLoopTimer = setInterval(ringOnce, 1400);
    } else {
      setTimeout(() => {
        App.state.isPlayingReminderPreview = false;
        if (App.state.currentTab === "settings") App.render();
      }, 1000);
    }
  },

  playReminderSource(source, loop = false) {
    this.stopAllReminderSounds();
    if (source === "mp3" && App.state.reminderMp3DataUrl) {
      App.state.isPlayingReminderPreview = true;
      this.reminderAudio = new Audio(App.state.reminderMp3DataUrl);
      this.reminderAudio.loop = loop;
      this.reminderAudio.onended = () => {
        App.state.isPlayingReminderPreview = false;
        if (App.state.currentTab === "settings") App.render();
      };
      this.reminderAudio.play().catch(() => this.playAlarmBellPattern(loop));
      return;
    }
    if (source === "recorded" && App.state.reminderRecordedDataUrl) {
      App.state.isPlayingReminderPreview = true;
      this.reminderAudio = new Audio(App.state.reminderRecordedDataUrl);
      this.reminderAudio.loop = loop;
      this.reminderAudio.onended = () => {
        App.state.isPlayingReminderPreview = false;
        if (App.state.currentTab === "settings") App.render();
      };
      this.reminderAudio.play().catch(() => this.playAlarmBellPattern(loop));
      return;
    }
    this.playAlarmBellPattern(loop);
  }
};

// ============================================================================
// OFFICE OPEN XML (.DOCX & .XLSX) + .TXT BUILDER & PARSER (VocabFileHelper)
// ============================================================================
const VocabFileHelper = {
  headerColumns: [
    "Từ vựng",
    "Từ loại",
    "Phiên âm",
    "Nghĩa tiếng Việt",
    "Ví dụ tiếng Anh",
    "Dịch ví dụ",
    "Chủ đề",
    "Trình độ"
  ],

  sampleWords: [
    { word: "apple", partOfSpeech: "(n) Danh từ", pronunciation: "/ˈæp.əl/", meaning: "quả táo", example: "An apple a day keeps the doctor away.", translation: "Mỗi ngày một quả táo giúp tránh xa bác sĩ.", topic: "Fruit", level: "A1" },
    { word: "explore", partOfSpeech: "(v) Động từ", pronunciation: "/ɪkˈsplɔːr/", meaning: "khám phá, thám hiểm", example: "We decided to explore the ancient forest.", translation: "Chúng tôi quyết định thám hiểm khu rừng cổ kính.", topic: "Travel", level: "B1" },
    { word: "innovative", partOfSpeech: "(adj) Tính từ", pronunciation: "/ˈɪn.ə.veɪ.tɪv/", meaning: "sáng tạo, đổi mới", example: "The company is known for its innovative designs.", translation: "Công ty nổi tiếng với các thiết kế đổi mới sáng tạo.", topic: "Technology", level: "B2" },
    { word: "fluently", partOfSpeech: "(adv) Trạng từ", pronunciation: "/ˈfluː.ənt.li/", meaning: "một cách trôi chảy, lưu loát", example: "She speaks English very fluently.", translation: "Cô ấy nói tiếng Anh rất trôi chảy.", topic: "Communication", level: "B1" },
    { word: "perseverance", partOfSpeech: "(n) Danh từ", pronunciation: "/ˌpɜː.sɪˈvɪə.rəns/", meaning: "sự kiên trì, bền bỉ", example: "Success requires hard work and perseverance.", translation: "Thành công đòi hỏi sự chăm chỉ và lòng kiên trì.", topic: "Mindset", level: "B2" }
  ],

  escapeXml(str) {
    return String(str || "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&apos;");
  },

  unescapeXml(str) {
    return String(str || "")
      .replace(/&lt;/g, "<")
      .replace(/&gt;/g, ">")
      .replace(/&quot;/g, '"')
      .replace(/&apos;/g, "'")
      .replace(/&#10;/g, "\n")
      .replace(/&#13;/g, "\r")
      .replace(/&nbsp;/g, " ")
      .replace(/&amp;/g, "&");
  },

  // CRC32 Table for ZIP creation
  crcTable: (() => {
    const table = new Uint32Array(256);
    for (let n = 0; n < 256; n++) {
      let c = n;
      for (let k = 0; k < 8; k++) {
        c = (c & 1) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
      }
      table[n] = c >>> 0;
    }
    return table;
  })(),

  crc32(bytes) {
    let crc = 0xFFFFFFFF;
    for (let i = 0; i < bytes.length; i++) {
      crc = (crc >>> 8) ^ this.crcTable[(crc ^ bytes[i]) & 0xFF];
    }
    return (crc ^ 0xFFFFFFFF) >>> 0;
  },

  // Creates a valid uncompressed ZIP Uint8Array from [{name, content}]
  createZipBytes(entries) {
    const encoder = new TextEncoder();
    const fileParts = [];
    const centralParts = [];
    let offset = 0;

    for (const entry of entries) {
      const nameBytes = encoder.encode(entry.name);
      const dataBytes = typeof entry.content === "string" ? encoder.encode(entry.content) : entry.content;
      const crc = this.crc32(dataBytes);
      const size = dataBytes.length;

      // Local file header (30 bytes + name)
      const localHeader = new Uint8Array(30 + nameBytes.length);
      const lv = new DataView(localHeader.buffer);
      lv.setUint32(0, 0x04034b50, true);
      lv.setUint16(4, 20, true);
      lv.setUint16(6, 0, true);
      lv.setUint16(8, 0, true); // STORED
      lv.setUint16(10, 0, true);
      lv.setUint16(12, 0, true);
      lv.setUint32(14, crc, true);
      lv.setUint32(18, size, true);
      lv.setUint32(22, size, true);
      lv.setUint16(26, nameBytes.length, true);
      lv.setUint16(28, 0, true);
      localHeader.set(nameBytes, 30);

      fileParts.push(localHeader, dataBytes);

      // Central directory header (46 bytes + name)
      const centralHeader = new Uint8Array(46 + nameBytes.length);
      const cv = new DataView(centralHeader.buffer);
      cv.setUint32(0, 0x02014b50, true);
      cv.setUint16(4, 20, true);
      cv.setUint16(6, 20, true);
      cv.setUint16(8, 0, true);
      cv.setUint16(10, 0, true);
      cv.setUint16(12, 0, true);
      cv.setUint16(14, 0, true);
      cv.setUint32(16, crc, true);
      cv.setUint32(20, size, true);
      cv.setUint32(24, size, true);
      cv.setUint16(28, nameBytes.length, true);
      cv.setUint16(30, 0, true);
      cv.setUint16(32, 0, true);
      cv.setUint16(34, 0, true);
      cv.setUint16(36, 0, true);
      cv.setUint32(38, 0, true);
      cv.setUint32(42, offset, true);
      centralHeader.set(nameBytes, 46);

      centralParts.push(centralHeader);
      offset += localHeader.length + dataBytes.length;
    }

    const centralSize = centralParts.reduce((acc, p) => acc + p.length, 0);
    const eocd = new Uint8Array(22);
    const ev = new DataView(eocd.buffer);
    ev.setUint32(0, 0x06054b50, true);
    ev.setUint16(4, 0, true);
    ev.setUint16(6, 0, true);
    ev.setUint16(8, entries.length, true);
    ev.setUint16(10, entries.length, true);
    ev.setUint32(12, centralSize, true);
    ev.setUint32(16, offset, true);
    ev.setUint16(20, 0, true);

    const totalLen = offset + centralSize + 22;
    const out = new Uint8Array(totalLen);
    let pos = 0;
    for (const part of fileParts) { out.set(part, pos); pos += part.length; }
    for (const part of centralParts) { out.set(part, pos); pos += part.length; }
    out.set(eocd, pos);
    return out;
  },

  buildTxtString(words) {
    const lines = [this.headerColumns.join(" | ")];
    for (const w of words) {
      const pos = PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
      lines.push(`${w.word} | ${pos} | ${w.pronunciation || ""} | ${w.meaning || ""} | ${w.example || ""} | ${w.translation || ""} | ${w.topic || "General"} | ${w.level || "A2"}`);
    }
    return lines.join("\n");
  },

  buildWordDocxBytes(words, title = "DANH SÁCH TỪ VỰNG TIẾNG ANH - BQ VOCAPLAY") {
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
<w:p><w:r><w:rPr><w:b/><w:sz w:val="28"/></w:rPr><w:t>${this.escapeXml(title)}</w:t></w:r></w:p>
<w:p><w:r><w:t>Bạn có thể chỉnh sửa trực tiếp bảng dưới đây hoặc thêm dòng mới rồi tải file Word (.docx) này lên ứng dụng BQ VocaPlay.</w:t></w:r></w:p>
<w:tbl><w:tblPr><w:tblBorders>
<w:top w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:left w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:bottom w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:right w:val="single" w:sz="4" w:space="0" w:color="1565C0"/>
<w:insideH w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>
<w:insideV w:val="single" w:sz="4" w:space="0" w:color="90CAF9"/>
</w:tblBorders></w:tblPr><w:tr>`;
    for (const col of this.headerColumns) {
      doc += `<w:tc><w:p><w:r><w:rPr><w:b/></w:rPr><w:t>${this.escapeXml(col)}</w:t></w:r></w:p></w:tc>`;
    }
    doc += `</w:tr>`;
    for (const w of words) {
      const pos = PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
      const cells = [w.word, pos, w.pronunciation || "", w.meaning || "", w.example || "", w.translation || "", w.topic || "", w.level || ""];
      doc += `<w:tr>`;
      for (const c of cells) {
        doc += `<w:tc><w:p><w:r><w:t>${this.escapeXml(c)}</w:t></w:r></w:p></w:tc>`;
      }
      doc += `</w:tr>`;
    }
    doc += `</w:tbl><w:sectPr/></w:body></w:document>`;
    return this.createZipBytes([
      { name: "[Content_Types].xml", content: contentTypes },
      { name: "_rels/.rels", content: rels },
      { name: "word/document.xml", content: doc }
    ]);
  },

  buildExcelXlsxBytes(words) {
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
  <sheets><sheet name="TuVung" sheetId="1" r:id="rId1"/></sheets>
</workbook>`;
    const wbRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>`;

    const colLetters = ["A", "B", "C", "D", "E", "F", "G", "H"];
    let sheet = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row r="1">`;
    this.headerColumns.forEach((col, idx) => {
      sheet += `<c r="${colLetters[idx]}1" t="inlineStr"><is><t>${this.escapeXml(col)}</t></is></c>`;
    });
    sheet += `</row>`;
    words.forEach((w, rIdx) => {
      const rowNum = rIdx + 2;
      const pos = PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
      const cells = [w.word, pos, w.pronunciation || "", w.meaning || "", w.example || "", w.translation || "", w.topic || "", w.level || ""];
      sheet += `<row r="${rowNum}">`;
      cells.forEach((val, cIdx) => {
        sheet += `<c r="${colLetters[cIdx]}${rowNum}" t="inlineStr"><is><t>${this.escapeXml(val)}</t></is></c>`;
      });
      sheet += `</row>`;
    });
    sheet += `</sheetData></worksheet>`;

    return this.createZipBytes([
      { name: "[Content_Types].xml", content: contentTypes },
      { name: "_rels/.rels", content: rootRels },
      { name: "xl/workbook.xml", content: workbookXml },
      { name: "xl/_rels/workbook.xml.rels", content: wbRels },
      { name: "xl/worksheets/sheet1.xml", content: sheet }
    ]);
  },

  triggerDownload(filename, mimeType, bytesOrString) {
    const blob = new Blob([bytesOrString], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    setTimeout(() => URL.revokeObjectURL(url), 1500);
  },

  downloadSample(format) {
    if (format === "docx") {
      const bytes = this.buildWordDocxBytes(this.sampleWords, "FILE TỪ VỰNG MẪU - BQ VOCAPLAY");
      this.triggerDownload("tu_vung_mau_BQ_VocaPlay.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", bytes);
      App.toast("✅ Đã tải xuống file mẫu Word (.docx)!");
    } else if (format === "xlsx") {
      const bytes = this.buildExcelXlsxBytes(this.sampleWords);
      this.triggerDownload("tu_vung_mau_BQ_VocaPlay.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes);
      App.toast("✅ Đã tải xuống file mẫu Excel (.xlsx)!");
    } else {
      const txt = this.buildTxtString(this.sampleWords);
      this.triggerDownload("tu_vung_mau_BQ_VocaPlay.txt", "text/plain;charset=utf-8", txt);
      App.toast("✅ Đã tải xuống file mẫu Văn bản (.txt)!");
    }
  },

  exportVocabulary(words, format) {
    if (!words || words.length === 0) {
      App.toast("⚠️ Kho từ vựng đang rỗng!");
      return;
    }
    const stamp = new Date().toISOString().replace(/[-:T]/g, "").slice(0, 14);
    if (format === "docx") {
      const bytes = this.buildWordDocxBytes(words, `KHO TỪ VỰNG TIẾNG ANH (${words.length} TỪ) - BQ VOCAPLAY`);
      this.triggerDownload(`BQ_VocaPlay_TuVung_${stamp}.docx`, "application/vnd.openxmlformats-officedocument.wordprocessingml.document", bytes);
      App.toast(`✅ Đã xuất ${words.length} từ vựng ra file Word (.docx)!`);
    } else if (format === "xlsx") {
      const bytes = this.buildExcelXlsxBytes(words);
      this.triggerDownload(`BQ_VocaPlay_TuVung_${stamp}.xlsx`, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes);
      App.toast(`✅ Đã xuất ${words.length} từ vựng ra file Excel (.xlsx)!`);
    } else {
      const txt = this.buildTxtString(words);
      this.triggerDownload(`BQ_VocaPlay_TuVung_${stamp}.txt`, "text/plain;charset=utf-8", txt);
      App.toast(`✅ Đã xuất ${words.length} từ vựng ra file TXT (.txt)!`);
    }
  },

  exportDocx(words) {
    this.exportVocabulary(words, "docx");
  },

  exportXlsx(words) {
    this.exportVocabulary(words, "xlsx");
  },

  exportTxt(words) {
    this.exportVocabulary(words, "txt");
  },

  copySampleToClipboard() {
    const sampleTxt = this.buildTxtString(this.sampleWords);
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(sampleTxt).then(() => {
        App.toast("📋 Đã sao chép nội dung mẫu vào bộ nhớ tạm!");
      }).catch(() => {
        App.toast("📋 Nội dung mẫu đã sẵn sàng!");
      });
    } else {
      App.toast("📋 Đã sao chép nội dung mẫu!");
    }
  },

  async importFromFile(file) {
    const rows = await this.parseUploadedFile(file);
    return this.parseRowsToWords(rows);
  },

  parseTxtOrCsvContent(raw) {
    const rows = this.parsePlainTextRows(raw);
    return this.parseRowsToWords(rows);
  },

  // Read ZIP entries (supports STORED=0 and DEFLATE=8 via DecompressionStream)
  async readZipEntriesText(arrayBuffer) {
    const bytes = new Uint8Array(arrayBuffer);
    const view = new DataView(arrayBuffer);
    const decoder = new TextDecoder("utf-8");
    const out = {};

    // Locate End of Central Directory (EOCD)
    let eocdOffset = -1;
    for (let i = bytes.length - 22; i >= Math.max(0, bytes.length - 65557); i--) {
      if (view.getUint32(i, true) === 0x06054b50) {
        eocdOffset = i;
        break;
      }
    }
    if (eocdOffset === -1) return out;

    const totalEntries = view.getUint16(eocdOffset + 10, true);
    let cdOffset = view.getUint32(eocdOffset + 16, true);

    for (let e = 0; e < totalEntries; e++) {
      if (cdOffset + 46 > bytes.length || view.getUint32(cdOffset, true) !== 0x02014b50) break;
      const compression = view.getUint16(cdOffset + 10, true);
      const compSize = view.getUint32(cdOffset + 20, true);
      const nameLen = view.getUint16(cdOffset + 28, true);
      const extraLen = view.getUint16(cdOffset + 30, true);
      const commentLen = view.getUint16(cdOffset + 32, true);
      const localHeaderOffset = view.getUint32(cdOffset + 42, true);

      const entryName = decoder.decode(bytes.subarray(cdOffset + 46, cdOffset + 46 + nameLen));
      cdOffset += 46 + nameLen + extraLen + commentLen;

      if (localHeaderOffset + 30 > bytes.length) continue;
      const localNameLen = view.getUint16(localHeaderOffset + 26, true);
      const localExtraLen = view.getUint16(localHeaderOffset + 28, true);
      const dataStart = localHeaderOffset + 30 + localNameLen + localExtraLen;
      const compData = bytes.subarray(dataStart, dataStart + compSize);

      try {
        if (compression === 0) {
          out[entryName.toLowerCase()] = decoder.decode(compData);
        } else if (compression === 8 && typeof DecompressionStream !== "undefined") {
          const ds = new DecompressionStream("deflate-raw");
          const writer = ds.writable.getWriter();
          writer.write(compData);
          writer.close();
          const resp = new Response(ds.readable);
          const ab = await resp.arrayBuffer();
          out[entryName.toLowerCase()] = decoder.decode(new Uint8Array(ab));
        }
      } catch (err) {}
    }
    return out;
  },

  splitDelimitedLine(line) {
    let delim = ",";
    if (line.includes("|")) delim = "|";
    else if (line.includes("\t")) delim = "\t";
    else if (line.includes(";")) delim = ";";
    else if (line.includes(" - ")) delim = " - ";
    return line.split(delim).map(c => c.trim().replace(/^["']+|["']+$/g, ""));
  },

  parsePlainTextRows(text) {
    const lines = String(text || "").split(/\r?\n/);
    const rows = [];
    for (const raw of lines) {
      const trimmed = raw.trim().replace(/^\uFEFF/, "");
      if (!trimmed) continue;
      const cols = this.splitDelimitedLine(trimmed);
      if (cols.some(c => c.length > 0)) rows.push(cols);
    }
    return rows;
  },

  parseWordDocxXml(xml) {
    const rows = [];
    const trRe = /<w:tr[\s>]([\s\S]*?)<\/w:tr>/g;
    let trMatch;
    while ((trMatch = trRe.exec(xml)) !== null) {
      const trContent = trMatch[1];
      const tcRe = /<w:tc[\s>]([\s\S]*?)<\/w:tc>/g;
      const cells = [];
      let tcMatch;
      while ((tcMatch = tcRe.exec(trContent)) !== null) {
        const tcContent = tcMatch[1];
        const wtRe = /<w:t(?:\s[^>]*)?>([\s\S]*?)<\/w:t>/g;
        let wtMatch;
        let cellTxt = "";
        while ((wtMatch = wtRe.exec(tcContent)) !== null) {
          cellTxt += this.unescapeXml(wtMatch[1]);
        }
        cells.push(cellTxt.trim());
      }
      if (cells.filter(c => c.length > 0).length >= 2) rows.push(cells);
    }
    return rows;
  },

  parseExcelSheetXml(sheetXml, sharedStringsXml) {
    const shared = [];
    if (sharedStringsXml) {
      const siRe = /<si[^>]*>([\s\S]*?)<\/si>/g;
      let m;
      while ((m = siRe.exec(sharedStringsXml)) !== null) {
        const tRe = /<t[^>]*>([\s\S]*?)<\/t>/g;
        let tm, s = "";
        while ((tm = tRe.exec(m[1])) !== null) s += this.unescapeXml(tm[1]);
        shared.push(s);
      }
    }
    const rows = [];
    const rowRe = /<row[^>]*>([\s\S]*?)<\/row>/g;
    let rm;
    while ((rm = rowRe.exec(sheetXml)) !== null) {
      const cRe = /<c([^>]*)>([\s\S]*?)<\/c>/g;
      let cm;
      const cells = [];
      while ((cm = cRe.exec(rm[1])) !== null) {
        const attrs = cm[1];
        const inner = cm[2];
        let val = "";
        if (attrs.includes('t="inlineStr"') || attrs.includes("t='inlineStr'")) {
          const tm = inner.match(/<t[^>]*>([\s\S]*?)<\/t>/);
          if (tm) val = this.unescapeXml(tm[1]);
        } else if (attrs.includes('t="s"') || attrs.includes("t='s'")) {
          const vm = inner.match(/<v>(.*?)<\/v>/);
          if (vm) {
            const idx = parseInt(vm[1], 10);
            if (!isNaN(idx) && shared[idx] !== undefined) val = shared[idx];
          }
        } else {
          const vm = inner.match(/<v>(.*?)<\/v>/);
          if (vm) val = this.unescapeXml(vm[1]);
        }
        cells.push(val.trim());
      }
      if (cells.filter(c => c.length > 0).length >= 2) rows.push(cells);
    }
    return rows;
  },

  async parseUploadedFile(file) {
    const ab = await file.arrayBuffer();
    const bytes = new Uint8Array(ab);
    if (bytes.length >= 4 && bytes[0] === 0x50 && bytes[1] === 0x4B) {
      const entries = await this.readZipEntriesText(ab);
      if (entries["word/document.xml"]) {
        const r = this.parseWordDocxXml(entries["word/document.xml"]);
        if (r.length > 0) return r;
      }
      const sheetKey = Object.keys(entries).find(k => k.includes("worksheets/sheet") && k.endsWith(".xml"));
      const ssKey = Object.keys(entries).find(k => k.endsWith("sharedstrings.xml"));
      if (sheetKey) {
        const r = this.parseExcelSheetXml(entries[sheetKey], ssKey ? entries[ssKey] : "");
        if (r.length > 0) return r;
      }
    }
    const text = new TextDecoder("utf-8").decode(bytes);
    return this.parsePlainTextRows(text);
  },

  isLikelyIpa(col) {
    const s = String(col || "").trim();
    return s.startsWith("/") || s.startsWith("[") || /[ˈˌəɪʊæɔɑɜʃʒθðŋ]/.test(s);
  },

  parseRowsToWords(rows) {
    const imported = [];
    let errors = 0;
    let headerPosIndex = -1;

    rows.forEach((cols, index) => {
      if (!cols || cols.length === 0) return;
      const col0 = String(cols[0] || "").trim().toLowerCase();
      if (index === 0 && ["word", "từ vựng", "tu_vung", "english", "stt", "no"].includes(col0)) {
        cols.forEach((h, cIdx) => {
          const hl = String(h || "").toLowerCase();
          if (hl.includes("từ loại") || hl.includes("loại từ") || hl === "pos") headerPosIndex = cIdx;
        });
        return;
      }

      if (cols.length >= 2) {
        const eng = String(cols[0] || "").trim();
        let pos = "", ipa = "", meaning = "", example = "", translation = "", topic = "File Import", level = "A2";
        if (cols.length >= 8) {
          const c1 = cols[1].trim(), c2 = cols[2].trim();
          if (headerPosIndex === 2 || (this.isLikelyIpa(c1) && !this.isLikelyIpa(c2))) {
            ipa = c1; pos = c2;
          } else {
            pos = c1; ipa = c2;
          }
          meaning = cols[3].trim();
          example = cols[4].trim();
          translation = cols[5].trim();
          topic = cols[6].trim() || "File Import";
          level = cols[7].trim() || "A2";
        } else if (cols.length >= 3) {
          const c1 = cols[1].trim(), c2 = cols[2].trim();
          if (PartOfSpeechHelper.isLikelyPartOfSpeech(c1) && this.isLikelyIpa(c2) && cols.length >= 4) {
            pos = c1; ipa = c2; meaning = cols[3].trim();
            if (cols.length >= 5) example = cols[4].trim();
            if (cols.length >= 6) translation = cols[5].trim();
            if (cols.length >= 7) topic = cols[6].trim() || "File Import";
          } else if (this.isLikelyIpa(c1)) {
            ipa = c1; meaning = c2;
            if (cols.length >= 4) example = cols[3].trim();
            if (cols.length >= 5) translation = cols[4].trim();
            if (cols.length >= 6) topic = cols[5].trim() || "File Import";
            if (cols.length >= 7) level = cols[6].trim() || "A2";
          } else if (PartOfSpeechHelper.isLikelyPartOfSpeech(c1)) {
            pos = c1; meaning = c2;
            if (cols.length >= 4) example = cols[3].trim();
            if (cols.length >= 5) translation = cols[4].trim();
          } else {
            meaning = c1; example = c2;
            if (cols.length >= 4) translation = cols[3].trim();
            if (cols.length >= 5) topic = cols[4].trim() || "File Import";
          }
        } else {
          meaning = cols[1].trim();
        }

        if (eng && meaning) {
          imported.push({
            id: Date.now() + Math.floor(Math.random() * 100000),
            word: eng,
            partOfSpeech: PartOfSpeechHelper.formatDisplay(pos, eng, meaning),
            pronunciation: ipa,
            meaning,
            example,
            translation,
            topic,
            level,
            isFavorite: false,
            learnedStatus: "NEW",
            spacedRepetitionInterval: 1,
            nextReviewTime: Date.now(),
            easeFactor: 2.5,
            repetitions: 0
          });
        } else {
          errors++;
        }
      } else {
        errors++;
      }
    });
    return { imported, errors };
  }
};

// ============================================================================
// GEMINI AI CLIENT (Multi-model failover + dynamic ListModels discovery)
// ============================================================================
const GeminiService = {
  models: [
    "gemini-3.1-flash-lite-preview",
    "gemini-flash-latest",
    "gemini-2.5-flash",
    "gemini-2.5-flash-lite",
    "gemini-3.5-flash"
  ],
  discoveredModelsCache: null,

  async discoverAvailableModels(apiKey) {
    if (this.discoveredModelsCache && this.discoveredModelsCache.length > 0) {
      return this.discoveredModelsCache;
    }
    try {
      const url = `https://generativelanguage.googleapis.com/v1beta/models?key=${encodeURIComponent(apiKey)}`;
      const resp = await fetch(url);
      if (!resp.ok) return [];
      const data = await resp.json();
      const raw = Array.isArray(data?.models) ? data.models : [];
      const usable = raw
        .filter(m => Array.isArray(m.supportedGenerationMethods) && m.supportedGenerationMethods.includes("generateContent"))
        .map(m => String(m.name || "").replace(/^models\//, ""))
        .filter(name => {
          const l = name.toLowerCase();
          return l.includes("gemini") && !l.includes("embedding") && !l.includes("tts") && !l.includes("image") && !l.includes("audio");
        });
      usable.sort((a, b) => {
        const score = (n) => {
          const l = n.toLowerCase();
          let s = 0;
          if (l.includes("flash")) s += 20;
          if (l.includes("latest")) s += 10;
          if (l.includes("3.5") || l.includes("3.1") || l.includes("2.5")) s += 8;
          if (l.includes("lite")) s += 4;
          return s;
        };
        return score(b) - score(a);
      });
      this.discoveredModelsCache = usable;
      return usable;
    } catch (e) {
      return [];
    }
  },

  async callGenerateContent(apiKey, contents, systemInstruction = null, jsonMode = false, maxOutputTokens = 1600, temperature = 0.25) {
    const cleanKey = String(apiKey || "").trim();
    if (!cleanKey || cleanKey === "MY_GEMINI_API_KEY") {
      return "API_KEY_MISSING";
    }
    const safeMaxTokens = Math.max(maxOutputTokens || 1600, 600);
    const body = {
      contents,
      generationConfig: {
        temperature,
        maxOutputTokens: safeMaxTokens
      }
    };
    if (jsonMode) body.generationConfig.responseMimeType = "application/json";
    if (systemInstruction) body.systemInstruction = systemInstruction;

    const tried = new Set();
    let lastErr = "Không thể kết nối máy chủ AI";
    let firstImportantErr = null;

    const tryModelList = async (list) => {
      for (const model of list) {
        if (!model || tried.has(model)) continue;
        tried.add(model);
        try {
          const url = `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${encodeURIComponent(cleanKey)}`;
          const resp = await fetch(url, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body)
          });
          const data = await resp.json();
          if (resp.ok && data.candidates && data.candidates.length > 0) {
            const parts = data.candidates[0]?.content?.parts || [];
            const text = parts.map(p => p.text || "").join("").trim();
            if (text) return { ok: true, text };
          } else if (data.error?.message) {
            const msg = String(data.error.message);
            lastErr = msg;
            if (resp.status !== 404 && !firstImportantErr) {
              firstImportantErr = msg;
            }
            if (resp.status === 400 && msg.toLowerCase().includes("api key")) {
              return { ok: false, fatal: "API Key Gemini không hợp lệ. Vui lòng kiểm tra lại trong tab Cài đặt (⚙️)!" };
            }
          }
        } catch (e) {
          lastErr = e.message || String(e);
        }
      }
      return null;
    };

    const firstPass = await tryModelList(this.models);
    if (firstPass?.ok) return firstPass.text;
    if (firstPass?.fatal) return `ERROR: ${firstPass.fatal}`;

    // Auto-discover active v1beta models via ListModels if static models failed
    const dynamicModels = await this.discoverAvailableModels(cleanKey);
    if (dynamicModels.length > 0) {
      const secondPass = await tryModelList(dynamicModels);
      if (secondPass?.ok) return secondPass.text;
      if (secondPass?.fatal) return `ERROR: ${secondPass.fatal}`;
    }

    return `ERROR: ${firstImportantErr || lastErr}`;
  }
};

// ============================================================================
// FIREWORKS CELEBRATION ENGINE (CelebrationFireworksEffect.kt)
// ============================================================================
const Fireworks = {
  particles: [],
  animId: null,

  launch() {
    const canvas = document.getElementById("fireworks-canvas");
    if (!canvas) return;
    canvas.width = window.innerWidth;
    canvas.height = window.innerHeight;
    const ctx = canvas.getContext("2d");
    this.particles = [];

    const colors = ["#FF1744", "#00E676", "#2979FF", "#FFD600", "#AA00FF", "#00E5FF", "#FF9100"];
    for (let burst = 0; burst < 5; burst++) {
      const cx = (0.2 + Math.random() * 0.6) * canvas.width;
      const cy = (0.18 + Math.random() * 0.45) * canvas.height;
      for (let i = 0; i < 42; i++) {
        const angle = (Math.PI * 2 * i) / 42 + (Math.random() - 0.5) * 0.2;
        const speed = 2 + Math.random() * 6.5;
        this.particles.push({
          x: cx,
          y: cy,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed,
          alpha: 1,
          color: colors[Math.floor(Math.random() * colors.length)],
          size: 3 + Math.random() * 3.5
        });
      }
    }

    if (this.animId) cancelAnimationFrame(this.animId);
    const step = () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      let alive = false;
      for (const p of this.particles) {
        if (p.alpha <= 0.02) continue;
        alive = true;
        p.x += p.vx;
        p.y += p.vy;
        p.vy += 0.12; // gravity
        p.alpha *= 0.96;
        ctx.save();
        ctx.globalAlpha = p.alpha;
        ctx.fillStyle = p.color;
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.size, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      }
      if (alive) {
        this.animId = requestAnimationFrame(step);
      } else {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
      }
    };
    this.animId = requestAnimationFrame(step);
  }
};

// ============================================================================
// MAIN APPLICATION CONTROLLER (App)
// ============================================================================
const App = {
  state: {
    currentTab: "home",
    words: [],
    userProfile: {
      xp: 0,
      coins: 50,
      level: 1,
      streak: 1,
      lastActiveDate: Date.now(),
      badges: ""
    },
    // Filters for Words tab
    searchQuery: "",
    selectedTopic: "All",
    selectedLevel: "All",
    selectedPartOfSpeech: "All",

    // Irregular Verbs tab state
    grammarSubTab: "theory", // "theory" | "irregular" | "ai_checker"
    grammarSearchQuery: "",
    grammarCheckInput: "",
    grammarCheckResult: "",
    isGrammarChecking: false,
    completedGrammarTopics: [],
    customGrammarTopics: [],
    verbSearchQuery: "",
    verbSearchScope: "ALL", // ALL, V1, V2, V3, MEANING
    verbSelectedGroup: "ALL",
    verbBookmarkedOnly: false,
    verbHideV2V3: false,
    verbBookmarks: [],
    expandedVerbId: null,

    // Shop & Boosters
    boosterActionsLeft: 0,
    streakFreezeCount: 0,
    aiPassCount: 0,
    unlockedThemes: ["blue", "green", "purple", "orange"],
    selectedTheme: "blue",
    themeMode: "light", // "light" | "dark" | "system"
    appVersion: "v4.12.0",

    // Gemini & Chat
    userGeminiApiKey: "",
    chatMessages: [
      {
        id: "init_chat",
        content: "Xin chào! Tôi là Trợ lý AI học tiếng Anh. Bạn có thể hỏi bất kỳ điều gì về từ vựng, ngữ pháp, sửa lỗi câu hoặc dịch thuật. Tôi sẽ giải đáp nhanh, chính xác và vào đúng trọng tâm câu hỏi của bạn! 🎯",
        isUser: false
      }
    ],
    isChatLoading: false,

    // Communication Room (Emma / Alex)
    commPartnerGender: "female", // "female" (Emma) | "male" (Alex)
    commPitchMultiplier: 1.0,
    commSpeedMultiplier: 1.0,
    commSpeechLanguage: "auto", // "auto" | "en-US" | "vi-VN"
    commMessages: [],
    isCommLoading: false,
    isListeningMic: false,

    // Study Time Tracking
    currentSessionSeconds: 1,
    todayStudySeconds: 1,
    weekStudySeconds: 1,
    monthStudySeconds: 1,
    allTimeStudySeconds: 1,
    totalTrackedDays: 1,
    todayReviewsCompleted: 0,
    totalReviewsCompleted: 0,
    dailyStudyMap: {},
    dailyReviewsMap: {},

    // Reminder Settings
    gameSoundEnabled: true,
    // Sentence Patterns & Quick Display
    sentencePatterns: [],
    sentenceSearchQuery: "",
    sentenceTopicFilter: "ALL",
    sentenceLevelFilter: "ALL",
    lastSentenceImportStats: null,
    quickDisplayEnabled: true,
    showWordItem: true,
    showSentenceItem: true,
    featuredSeed: 0,
    reminderEnabled: false,
    reminderType: "popup", // "popup" | "sound"
    reminderHour: 20,
    reminderMinute: 0,
    reminderSoundSource: "alarm", // "alarm" | "mp3" | "recorded"
    reminderMp3Name: "",
    reminderMp3DataUrl: "",
    reminderHasRecording: false,
    reminderRecordedDataUrl: "",
    reminderCustomMessage: "Hãy dành 5-10 phút ôn luyện từ vựng hôm nay để duy trì chuỗi lửa Streak và nhớ từ vựng vĩnh viễn nhé! 🔥",
    lastTriggeredMinuteKey: "",
    isPlayingReminderPreview: false,
    isRecordingVoice: false,
    recordingSeconds: 0,

    // Single-player Games state
    gameState: "MENU", // MENU, PAIRING, MULTIPLE_CHOICE, LISTENING, FILL_BLANKS, WORD_SCRAMBLE, SPEED_QUIZ, MEMORY, HANGMAN, QUIZ_CHALLENGE, RACE, PRONUNCIATION, DUEL_1V1, GAME_OVER
    lastGameType: "NONE",
    gameScore: 0,
    gameEarnedXp: 0,
    gameEarnedCoins: 0,
    gameTimeLeft: 0,
    gameTimerId: null,
    matchingPairs: [],
    selectedPairItem: null,
    quizQuestions: [],
    currentQuestionIndex: 0,
    selectedOption: null,
    currentGameWord: null,
    scrambledOrBlanks: "",
    gameUserInput: "",
    memoryCards: [],
    firstFlippedCard: null,
    hangmanGuessed: [],
    hangmanWrong: 0,
    gameOverTitle: "",
    gameOverMessage: "",
    pronunciationSpokenText: "",
    pronunciationAccuracy: null,

    // 1vs1 Duel Arena State (Full Android BluetoothDuelLayout + BluetoothDuelViewModel + InternetDuelManager Parity)
    duel: {
      screenState: "LOBBY", // LOBBY, WAITING_OPPONENT, COUNTDOWN, BATTLE, ROUND_RECAP, MATCH_OVER
      connectionMedium: "ONLINE", // ONLINE (Internet) | WIFI (Wi-Fi & Hotspot LAN) | BLUETOOTH (Bluetooth)
      connectionState: "DISCONNECTED", // DISCONNECTED | SCANNING | CONNECTING | CONNECTED
      connectionMode: "BOT", // BOT | ONLINE | WIFI | BLUETOOTH
      isBotMode: false,
      isHost: true,
      senderId: "win_" + Math.random().toString(36).slice(2, 10),
      playerName: "Chiến Binh Windows 💻",
      opponentName: "Đối thủ",
      statusMessage: "Sẵn sàng kết nối Đấu trường 1vs1",
      roomCode: "",
      internetRoomCode: "",
      localWifiIp: "192.168.1.100",
      wifiRoomCode: "0100",
      discoveredWifiRooms: [],
      discoveredBtDevices: [],
      incomingChallenge: null,
      outgoingChallengeTarget: null,
      guideTab: 0,
      aiDifficulty: "NORMAL", // EASY, NORMAL, HARD, NIGHTMARE
      gameMode: "FAST_CHOICE", // FAST_CHOICE, REVERSE_MEANING, TRUE_FALSE, WORD_SCRAMBLE, RANDOM_CHAOS
      roundsPerMatch: 5,
      questionsPerRound: 1,
      timePerQuestionSec: 10,
      distributionMode: "IDENTICAL", // IDENTICAL | SHUFFLED | DIFFERENT_EQUAL
      customRoundsInput: "",
      customQuestionsInput: "",
      customTimeInput: "",
      playerHp: 100,
      opponentHp: 100,
      currentRound: 1,
      currentQuestionInRound: 1,
      roundQuestions: [],
      currentQuestion: null,
      selectedOption: null,
      hasAnswered: false,
      opponentHasAnswered: false,
      isQuestionResolved: false,
      roundTimeRemaining: 10,
      countdownNumber: 3,
      roundNotification: "Hãy sẵn sàng!",
      playerRoundDamageDealt: 0,
      opponentRoundDamageDealt: 0,
      roundRecap: null,
      floatingEmote: null,
      isWinner: false,
      finalTitle: "",
      earnedXp: 0,
      earnedCoins: 0,
      ws: null,
      mqttSockets: [],
      bc: null,
      discoveryBc: null,
      discoveryIntervalId: null,
      scanTimeoutId: null,
      timerId: null,
      botTimerId: null,
      roundStartMs: 0,
      mySubmission: null,
      oppSubmission: null,
      processedPacketIds: new Set()
    }
  },

  init() {
    this.loadState();
    this.applyTheme();
    this.initStudyTimeTracker();
    this.initDuelNetworkEnvironment();
    this.resetCommGreeting(false);
    this.bindFileInputs();
    this.bindKeyboardShortcuts();
    if (window.electronAPI && typeof window.electronAPI.onSetZoom === "function") {
      window.electronAPI.onSetZoom((scale) => this.setZoom(scale));
    }
    this.render();
    this.updateTopToolbar();
  },

  getTodayDateKey(ms = Date.now()) {
    const d = new Date(ms);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  },

  getOffsetDateKey(ms, offsetDays) {
    const d = new Date(ms);
    d.setDate(d.getDate() + offsetDays);
    return this.getTodayDateKey(d.getTime());
  },

  loadState() {
    try {
      const savedWords = localStorage.getItem("bq_words_v1");
      if (savedWords) {
        this.state.words = JSON.parse(savedWords);
      } else {
        const legacyWords = localStorage.getItem("bq_vocaplay_win_v1_words");
        if (legacyWords) {
          this.state.words = JSON.parse(legacyWords);
          try { localStorage.setItem("bq_words_v1", legacyWords); } catch {}
        } else {
          this.state.words = JSON.parse(JSON.stringify(window.BQ_INITIAL_WORDS || []));
        }
      }
      // Ensure POS is populated
      this.state.words.forEach(w => {
        if (!w.partOfSpeech) {
          w.partOfSpeech = PartOfSpeechHelper.inferPartOfSpeech(w.word, w.meaning);
        }
      });

      const savedSentences = localStorage.getItem("bq_sentences_v1");
      if (savedSentences) {
        this.state.sentencePatterns = JSON.parse(savedSentences);
      } else {
        this.state.sentencePatterns = JSON.parse(JSON.stringify(window.BQ_INITIAL_SENTENCE_PATTERNS || []));
      }

      const savedProfile = localStorage.getItem("bq_profile_v1");
      if (savedProfile) {
        this.state.userProfile = { ...this.state.userProfile, ...JSON.parse(savedProfile) };
      } else {
        const legacyProfile = localStorage.getItem("bq_vocaplay_win_v1_profile");
        if (legacyProfile) {
          this.state.userProfile = { ...this.state.userProfile, ...JSON.parse(legacyProfile) };
          try { localStorage.setItem("bq_profile_v1", JSON.stringify(this.state.userProfile)); } catch {}
        }
      }

      const savedPrefs = localStorage.getItem("bq_prefs_v1");
      if (!savedPrefs) {
        const legacyKeyRaw = localStorage.getItem("bq_vocaplay_win_v1_gemini_api_key");
        if (legacyKeyRaw) {
          try { this.state.userGeminiApiKey = JSON.parse(legacyKeyRaw) || ""; } catch { this.state.userGeminiApiKey = legacyKeyRaw; }
        }
      }
      if (savedPrefs) {
        const p = JSON.parse(savedPrefs);
        Object.assign(this.state, {
          boosterActionsLeft: p.boosterActionsLeft ?? 0,
          streakFreezeCount: p.streakFreezeCount ?? 0,
          aiPassCount: p.aiPassCount ?? 0,
          unlockedThemes: p.unlockedThemes || ["blue", "green", "purple", "orange"],
          selectedTheme: p.selectedTheme || "blue",
          themeMode: p.themeMode || "light",
          appVersion: "v4.12.0",
          userGeminiApiKey: p.userGeminiApiKey || "",
          completedGrammarTopics: p.completedGrammarTopics || [],
          customGrammarTopics: p.customGrammarTopics || [],
          verbBookmarks: p.verbBookmarks || [],
          commPartnerGender: p.commPartnerGender || "female",
          commPitchMultiplier: p.commPitchMultiplier ?? 1.0,
          commSpeedMultiplier: p.commSpeedMultiplier ?? 1.0,
          commSpeechLanguage: p.commSpeechLanguage || "auto",
          gameSoundEnabled: p.gameSoundEnabled ?? true,
          quickDisplayEnabled: p.quickDisplayEnabled ?? true,
          showWordItem: p.showWordItem ?? true,
          showSentenceItem: p.showSentenceItem ?? true,
          reminderEnabled: p.reminderEnabled ?? false,
          reminderType: p.reminderType || "popup",
          reminderHour: p.reminderHour ?? 20,
          reminderMinute: p.reminderMinute ?? 0,
          reminderSoundSource: p.reminderSoundSource || "alarm",
          reminderMp3Name: p.reminderMp3Name || "",
          reminderMp3DataUrl: p.reminderMp3DataUrl || "",
          reminderHasRecording: p.reminderHasRecording ?? false,
          reminderRecordedDataUrl: p.reminderRecordedDataUrl || "",
          reminderCustomMessage: p.reminderCustomMessage || this.state.reminderCustomMessage,
          dailyStudyMap: p.dailyStudyMap || {},
          dailyReviewsMap: p.dailyReviewsMap || {},
          totalReviewsCompleted: p.totalReviewsCompleted ?? 0
        });
      }
      this.syncLevelWithMastered();
    } catch (e) {
      console.error("Load state error:", e);
    }
  },

  saveState() {
    try {
      localStorage.setItem("bq_words_v1", JSON.stringify(this.state.words));
      if (Array.isArray(this.state.sentencePatterns)) {
        localStorage.setItem("bq_sentences_v1", JSON.stringify(this.state.sentencePatterns));
      }
      localStorage.setItem("bq_profile_v1", JSON.stringify(this.state.userProfile));
      const prefs = {
        boosterActionsLeft: this.state.boosterActionsLeft,
        streakFreezeCount: this.state.streakFreezeCount,
        aiPassCount: this.state.aiPassCount,
        unlockedThemes: this.state.unlockedThemes,
        selectedTheme: this.state.selectedTheme,
        themeMode: this.state.themeMode,
        appVersion: this.state.appVersion,
        userGeminiApiKey: this.state.userGeminiApiKey,
        completedGrammarTopics: this.state.completedGrammarTopics,
        customGrammarTopics: this.state.customGrammarTopics,
        verbBookmarks: this.state.verbBookmarks,
        commPartnerGender: this.state.commPartnerGender,
        commPitchMultiplier: this.state.commPitchMultiplier,
        commSpeedMultiplier: this.state.commSpeedMultiplier,
        commSpeechLanguage: this.state.commSpeechLanguage,
        gameSoundEnabled: this.state.gameSoundEnabled,
        quickDisplayEnabled: this.state.quickDisplayEnabled,
        showWordItem: this.state.showWordItem,
        showSentenceItem: this.state.showSentenceItem,
        reminderEnabled: this.state.reminderEnabled,
        reminderType: this.state.reminderType,
        reminderHour: this.state.reminderHour,
        reminderMinute: this.state.reminderMinute,
        reminderSoundSource: this.state.reminderSoundSource,
        reminderMp3Name: this.state.reminderMp3Name,
        reminderMp3DataUrl: this.state.reminderMp3DataUrl,
        reminderHasRecording: this.state.reminderHasRecording,
        reminderRecordedDataUrl: this.state.reminderRecordedDataUrl,
        reminderCustomMessage: this.state.reminderCustomMessage,
        dailyStudyMap: this.state.dailyStudyMap,
        dailyReviewsMap: this.state.dailyReviewsMap,
        totalReviewsCompleted: this.state.totalReviewsCompleted
      };
      localStorage.setItem("bq_prefs_v1", JSON.stringify(prefs));
      this.updateTopToolbar();
    } catch (e) {}
  },

  syncLevelWithMastered() {
    const masteredCount = this.state.words.filter(w => w.learnedStatus === "MASTERED").length;
    const targetLevel = Math.floor(masteredCount / 5) + 1;
    if (targetLevel > this.state.userProfile.level) {
      const diff = targetLevel - this.state.userProfile.level;
      this.state.userProfile.coins += diff * 20;
    }
    this.state.userProfile.level = targetLevel;
  },

  awardXpAndCoins(xpAdded, coinsAdded) {
    let finalXp = xpAdded;
    if (this.state.boosterActionsLeft > 0 && xpAdded > 0) {
      finalXp = xpAdded * 2;
      this.state.boosterActionsLeft -= 1;
    }
    this.state.userProfile.xp += finalXp;
    this.state.userProfile.coins += coinsAdded;
    this.syncLevelWithMastered();
    this.saveState();
  },

  initStudyTimeTracker() {
    const now = Date.now();
    const todayKey = this.getTodayDateKey(now);
    const yesterdayKey = this.getOffsetDateKey(now, -1);
    const twoDaysAgoKey = this.getOffsetDateKey(now, -2);
    const lastDateKey = localStorage.getItem("bq_last_streak_date") || "";

    if (lastDateKey === todayKey) {
      this.state.userProfile.streak = Math.max(1, this.state.userProfile.streak);
    } else if (lastDateKey === yesterdayKey) {
      this.state.userProfile.streak = Math.max(1, this.state.userProfile.streak) + 1;
    } else if (lastDateKey === twoDaysAgoKey && this.state.streakFreezeCount > 0) {
      this.state.streakFreezeCount -= 1;
      this.state.userProfile.streak = Math.max(1, this.state.userProfile.streak) + 1;
      this.toast("❄️ Đã tự động dùng 1 Thẻ Đóng Băng để bảo vệ chuỗi Streak của bạn!");
    } else if (!lastDateKey) {
      this.state.userProfile.streak = Math.max(1, this.state.userProfile.streak);
    } else {
      this.state.userProfile.streak = 1;
    }
    localStorage.setItem("bq_last_streak_date", todayKey);

    this.refreshStudyAggregates();

    setInterval(() => {
      const tickNow = Date.now();
      const tKey = this.getTodayDateKey(tickNow);
      this.state.currentSessionSeconds += 1;
      this.state.dailyStudyMap[tKey] = (this.state.dailyStudyMap[tKey] || 0) + 1;
      this.refreshStudyAggregates(tickNow);
      this.checkReminderTrigger(tickNow);
      if (this.state.currentSessionSeconds % 5 === 0) {
        this.saveState();
      }
      // Update live timers in DOM without full re-render
      const sideTimer = document.getElementById("sidebar-session-timer");
      if (sideTimer) {
        sideTimer.textContent = `Hôm nay: ${this.formatStudyDuration(this.state.todayStudySeconds)}`;
      }
      const homeTodayEl = document.getElementById("home-today-study");
      if (homeTodayEl) homeTodayEl.textContent = this.formatStudyDuration(this.state.todayStudySeconds);
      const homeWeekEl = document.getElementById("home-week-study");
      if (homeWeekEl) homeWeekEl.textContent = this.formatStudyDuration(this.state.weekStudySeconds);
      const homeMonthEl = document.getElementById("home-month-study");
      if (homeMonthEl) homeMonthEl.textContent = this.formatStudyDuration(this.state.monthStudySeconds);
      const homeSessionEl = document.getElementById("home-session-study");
      if (homeSessionEl) homeSessionEl.textContent = `Phiên hiện tại: ${this.formatStudyDuration(this.state.currentSessionSeconds)}`;
      const homeAllTimeEl = document.getElementById("home-alltime-study");
      if (homeAllTimeEl) homeAllTimeEl.textContent = `Tổng tích lũy: ${this.formatStudyDuration(this.state.allTimeStudySeconds)}`;
    }, 1000);
  },

  refreshStudyAggregates(nowMs = Date.now()) {
    const todayKey = this.getTodayDateKey(nowMs);
    const todaySec = Math.max(this.state.dailyStudyMap[todayKey] || 0, this.state.currentSessionSeconds);
    this.state.dailyStudyMap[todayKey] = todaySec;

    let sum7 = 0;
    const list7 = [];
    for (let i = 6; i >= 0; i--) {
      const d = new Date(nowMs);
      d.setDate(d.getDate() - i);
      const k = this.getTodayDateKey(d.getTime());
      const label = i === 0 ? "H.Nay" : `${String(d.getDate()).padStart(2, "0")}/${String(d.getMonth() + 1).padStart(2, "0")}`;
      const sec = this.state.dailyStudyMap[k] || 0;
      sum7 += sec;
      list7.push([label, sec]);
    }

    let sum30 = 0;
    for (let i = 0; i < 30; i++) {
      const k = this.getOffsetDateKey(nowMs, -i);
      sum30 += (this.state.dailyStudyMap[k] || 0);
    }

    const values = Object.values(this.state.dailyStudyMap);
    const allTime = Math.max(todaySec, values.reduce((a, b) => a + b, 0));
    const activeDays = Math.max(1, values.filter(v => v > 0).length);

    this.state.todayStudySeconds = todaySec;
    this.state.weekStudySeconds = Math.max(todaySec, sum7);
    this.state.monthStudySeconds = Math.max(todaySec, sum30);
    this.state.allTimeStudySeconds = allTime;
    this.state.totalTrackedDays = activeDays;
    this.state.last7DaysStudyList = list7;
    this.state.todayReviewsCompleted = this.state.dailyReviewsMap[todayKey] || 0;
  },

  formatStudyDuration(seconds) {
    const s = Math.max(1, Math.floor(seconds || 0));
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const rem = s % 60;
    if (h > 0) return `${h}h ${m}p ${rem}s`;
    if (m > 0) return `${m} phút ${rem}s`;
    return `${rem} giây`;
  },

  // --- TEXT TO SPEECH & SPEECH RECOGNITION ---
  isVietnameseText(text) {
    const viRegex = /[ăâđêôơưàảãáạằẳẵắặầẩẫấậèẻẽéẹềểễếệìỉĩíịòỏõóọồổỗốộờởỡớợùủũúụừửữứựỳỷỹýỵ]/i;
    return viRegex.test(text);
  },

  detectSpeakLangTag(text) {
    const s = String(text || "");
    if (this.isVietnameseText(s)) return "vi-VN";
    if (/[\u3040-\u30ff]/.test(s)) return "ja-JP";
    if (/[\uac00-\ud7af]/.test(s)) return "ko-KR";
    if (/[\u4e00-\u9fff]/.test(s)) return "zh-CN";
    return "en-US";
  },

  speak(text, forceGender = null) {
    if (!("speechSynthesis" in window) || !text) return;
    try {
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(text);
      const langTag = this.detectSpeakLangTag(text);
      const isVi = langTag === "vi-VN";
      utter.lang = langTag;
      const isFemale = forceGender !== null ? (forceGender === "female") : (this.state.commPartnerGender === "female");
      const voices = window.speechSynthesis.getVoices();
      const langPrefix = langTag.split("-")[0].toLowerCase();
      const langVoices = voices.filter(v => v.lang.toLowerCase().startsWith(langPrefix));
      if (langVoices.length > 0) {
        const preferred = langVoices.find(v => {
          const n = v.name.toLowerCase();
          return isFemale
            ? (n.includes("hoaimy") || n.includes("linh") || n.includes("zira") || n.includes("aria") || n.includes("jenny") || n.includes("female") || n.includes("google us english"))
            : (n.includes("namminh") || n.includes("an") || n.includes("david") || n.includes("guy") || n.includes("mark") || n.includes("male"));
        });
        utter.voice = preferred || langVoices[0];
      }
      utter.pitch = Math.min(2.0, Math.max(0.5, (isFemale ? 1.04 : 0.96) * this.state.commPitchMultiplier));
      utter.rate = Math.min(2.0, Math.max(0.5, 1.0 * this.state.commSpeedMultiplier));
      window.speechSynthesis.speak(utter);
    } catch (e) {}
  },

  speechApiNetworkBroken: false,

  async transcribeAudioWithGemini(base64Audio, mimeType, lang) {
    const isAuto = !lang || lang === "auto";
    const prompt = isAuto
      ? `Listen carefully to this voice recording, automatically detect the language spoken by the speaker (e.g. Vietnamese, English, or any other language), and transcribe EXACTLY what the speaker said in its original spoken language with normal punctuation.
Return ONLY the exact transcribed text, with no language label, no quotes, and no explanation.
If there is only silence or background noise with no clear speech, return exact text: __EMPTY__`
      : `Listen carefully to this short voice recording and transcribe EXACTLY what the speaker said in ${
          String(lang || "").startsWith("vi")
            ? "tiếng Việt (hoặc tiếng Anh nếu người nói nói tiếng Anh)"
            : "English (or Vietnamese if the speaker spoke Vietnamese)"
        }.
Return ONLY the exact transcribed text with normal punctuation, no quotes and no explanation.
If there is only silence or background noise with no clear speech, return exact text: __EMPTY__`;
    const res = await GeminiService.callGenerateContent(
      this.state.userGeminiApiKey,
      [{
        role: "user",
        parts: [
          { text: prompt },
          { inlineData: { mimeType: String(mimeType || "audio/webm").split(";")[0], data: base64Audio } }
        ]
      }],
      null,
      false,
      300,
      0.0
    );
    if (res === "API_KEY_MISSING") {
      return { ok: false, error: "⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️) để dùng nhận diện giọng nói AI!" };
    }
    if (String(res).startsWith("ERROR:")) {
      return { ok: false, error: "❌ Lỗi AI nhận diện giọng nói: " + res.slice(6).trim() };
    }
    const cleaned = String(res || "").trim().replace(/^["'`]+|["'`]+$/g, "");
    if (!cleaned || cleaned.toUpperCase() === "__EMPTY__" || cleaned.toUpperCase() === "EMPTY") {
      return { ok: false, error: "⚠️ Chưa nghe rõ giọng nói. Hãy nói to và rõ hơn gần Micro!" };
    }
    return { ok: true, text: cleaned };
  },

  recordAndTranscribeSpeech(lang, onResultCallback) {
    const apiKey = String(this.state.userGeminiApiKey || "").trim();
    if (!apiKey || apiKey === "MY_GEMINI_API_KEY") {
      this.toast("⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️) để dùng nhận diện giọng nói Micro!");
      return;
    }
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || typeof MediaRecorder === "undefined") {
      this.toast("⚠️ Máy tính không hỗ trợ truy cập Micro trực tiếp!");
      return;
    }

    navigator.mediaDevices.getUserMedia({ audio: true }).then((stream) => {
      this.state.isListeningMic = true;
      const chunks = [];
      const mimeCandidates = ["audio/webm;codecs=opus", "audio/webm", "audio/ogg;codecs=opus", "audio/ogg"];
      const chosenMime = mimeCandidates.find(m => MediaRecorder.isTypeSupported && MediaRecorder.isTypeSupported(m)) || "";
      let recorder;
      try {
        recorder = chosenMime ? new MediaRecorder(stream, { mimeType: chosenMime }) : new MediaRecorder(stream);
      } catch {
        recorder = new MediaRecorder(stream);
      }

      const oldHud = document.getElementById("bq-mic-hud");
      if (oldHud) oldHud.remove();
      const hud = document.createElement("div");
      hud.id = "bq-mic-hud";
      hud.style.cssText = "position:fixed;left:50%;bottom:28px;transform:translateX(-50%);z-index:99999;background:#1E293B;color:#fff;padding:14px 18px;border-radius:16px;box-shadow:0 12px 32px rgba(0,0,0,0.35);display:flex;align-items:center;gap:14px;min-width:340px;max-width:92vw;border:2px solid #3B82F6;";
      const micLangLabel = lang === "auto"
        ? "Tự động nhận diện ngôn ngữ"
        : (lang === "vi-VN" ? "Tiếng Việt" : "Tiếng Anh");
      hud.innerHTML = `
        <div style="font-size:26px;line-height:1;">🎙️</div>
        <div style="flex:1;min-width:0;">
          <div id="bq-mic-hud-title" style="font-weight:800;font-size:13.5px;">Đang lắng nghe (${micLangLabel})...</div>
          <div style="font-size:11.5px;opacity:0.85;margin-top:2px;">Hãy nói vào Micro (tự gửi khi ngừng nói)</div>
          <div style="height:6px;background:rgba(255,255,255,0.18);border-radius:4px;margin-top:7px;overflow:hidden;">
            <div id="bq-mic-hud-bar" style="height:100%;width:8%;background:#22C55E;transition:width 80ms linear;"></div>
          </div>
        </div>
        <button id="bq-mic-stop" style="background:#22C55E;color:#fff;border:none;border-radius:10px;padding:8px 12px;font-weight:800;cursor:pointer;font-size:12.5px;">⏹️ Gửi ngay</button>
        <button id="bq-mic-cancel" style="background:rgba(255,255,255,0.16);color:#fff;border:none;border-radius:10px;padding:8px 10px;font-weight:700;cursor:pointer;font-size:12.5px;">✕</button>
      `;
      document.body.appendChild(hud);

      let audioCtxMonitor = null;
      let rafId = null;
      let maxTimer = null;
      let cancelled = false;
      let finished = false;

      const finishStop = () => {
        if (finished) return;
        finished = true;
        if (recorder && recorder.state === "recording") {
          try { recorder.stop(); } catch {}
        }
      };

      const fullCleanup = () => {
        if (rafId) cancelAnimationFrame(rafId);
        if (maxTimer) clearTimeout(maxTimer);
        if (audioCtxMonitor) { try { audioCtxMonitor.close(); } catch {} }
        try { stream.getTracks().forEach(t => t.stop()); } catch {}
        hud.remove();
        this.state.isListeningMic = false;
      };

      hud.querySelector("#bq-mic-stop").onclick = finishStop;
      hud.querySelector("#bq-mic-cancel").onclick = () => {
        cancelled = true;
        finishStop();
        fullCleanup();
        this.toast("ℹ️ Đã hủy thu âm Micro.");
      };

      recorder.ondataavailable = (e) => { if (e.data && e.data.size > 0) chunks.push(e.data); };
      recorder.onstop = () => {
        if (cancelled) return;
        if (rafId) cancelAnimationFrame(rafId);
        if (maxTimer) clearTimeout(maxTimer);
        if (audioCtxMonitor) { try { audioCtxMonitor.close(); } catch {} }
        try { stream.getTracks().forEach(t => t.stop()); } catch {}

        if (!chunks.length) {
          hud.remove();
          this.state.isListeningMic = false;
          this.toast("⚠️ Chưa thu được âm thanh từ Micro.");
          return;
        }
        const tEl = hud.querySelector("#bq-mic-hud-title");
        if (tEl) tEl.textContent = "🤖 Đang nhận diện giọng nói bằng AI...";
        const sBtn = hud.querySelector("#bq-mic-stop");
        if (sBtn) sBtn.style.display = "none";

        const blob = new Blob(chunks, { type: recorder.mimeType || chosenMime || "audio/webm" });
        const reader = new FileReader();
        reader.onload = async () => {
          const base64 = String(reader.result || "").split(",")[1] || "";
          const tr = await this.transcribeAudioWithGemini(base64, blob.type || "audio/webm", lang);
          hud.remove();
          this.state.isListeningMic = false;
          if (tr.ok && tr.text) {
            onResultCallback(tr.text);
          } else {
            this.toast(tr.error || "⚠️ Chưa nghe rõ giọng nói.");
          }
        };
        reader.readAsDataURL(blob);
      };

      try {
        const Ctx = window.AudioContext || window.webkitAudioContext;
        if (Ctx) {
          audioCtxMonitor = new Ctx();
          const source = audioCtxMonitor.createMediaStreamSource(stream);
          const analyser = audioCtxMonitor.createAnalyser();
          analyser.fftSize = 512;
          source.connect(analyser);
          const buf = new Uint8Array(analyser.frequencyBinCount);
          const startTime = Date.now();
          let hasSpoken = false;
          let lastSoundTime = startTime;
          const tick = () => {
            if (finished || cancelled) return;
            analyser.getByteTimeDomainData(buf);
            let peak = 0;
            for (let i = 0; i < buf.length; i++) {
              const v = Math.abs(buf[i] - 128);
              if (v > peak) peak = v;
            }
            const barEl = hud.querySelector("#bq-mic-hud-bar");
            if (barEl) barEl.style.width = Math.min(100, Math.max(8, Math.round((peak / 45) * 100))) + "%";
            const now = Date.now();
            if (peak >= 7) {
              hasSpoken = true;
              lastSoundTime = now;
            }
            if (hasSpoken && (now - lastSoundTime) > 1650 && (now - startTime) > 900) {
              finishStop();
              return;
            }
            if (!hasSpoken && (now - startTime) > 7000) {
              cancelled = true;
              finishStop();
              fullCleanup();
              this.toast("⚠️ Chưa nghe thấy giọng nói nào từ Micro. Hãy thử nói lại!");
              return;
            }
            rafId = requestAnimationFrame(tick);
          };
          rafId = requestAnimationFrame(tick);
        }
      } catch {}

      recorder.start(200);
      maxTimer = setTimeout(finishStop, 15000);
    }).catch((err) => {
      this.state.isListeningMic = false;
      this.toast("⚠️ Không truy cập được Micro: " + (err.message || "Permission denied"));
    });
  },

  startSpeechRecognition(lang, onResultCallback) {
    const isElectron = typeof navigator !== "undefined" && /electron/i.test(navigator.userAgent || "");
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    const isAuto = !lang || lang === "auto";
    const hasGeminiKey = Boolean(String(this.state.userGeminiApiKey || "").trim() && this.state.userGeminiApiKey !== "MY_GEMINI_API_KEY");
    // In Auto-detect mode, Web SpeechRecognition only accepts 1 fixed locale, so prefer Gemini multimodal audio auto-detection whenever API Key is available.
    if (isElectron || !SR || this.speechApiNetworkBroken || (isAuto && hasGeminiKey)) {
      this.recordAndTranscribeSpeech(lang || "auto", onResultCallback);
      return;
    }
    try {
      const rec = new SR();
      rec.lang = lang === "vi-VN" ? "vi-VN" : "en-US";
      rec.interimResults = false;
      rec.maxAlternatives = 1;
      this.state.isListeningMic = true;
      this.toast(`🎙️ Đang lắng nghe (${rec.lang === "vi-VN" ? "Tiếng Việt" : "Tiếng Anh"})... Hãy nói vào Micro!`);
      rec.onresult = (event) => {
        const transcript = event.results[0][0].transcript;
        this.state.isListeningMic = false;
        onResultCallback(transcript);
      };
      rec.onerror = (event) => {
        this.state.isListeningMic = false;
        const code = event?.error || "";
        if (code === "network" || code === "service-not-allowed" || code === "language-not-supported") {
          this.speechApiNetworkBroken = true;
          this.recordAndTranscribeSpeech(lang, onResultCallback);
          return;
        }
        this.toast("⚠️ Không nhận diện được giọng nói (" + (code || "no-speech") + "). Vui lòng kiểm tra Micro và thử lại!");
      };
      rec.onend = () => {
        this.state.isListeningMic = false;
      };
      rec.start();
    } catch (e) {
      this.state.isListeningMic = false;
      this.recordAndTranscribeSpeech(lang, onResultCallback);
    }
  },

  levenshtein(s, t) {
    if (s === t) return 0;
    if (!s.length) return t.length;
    if (!t.length) return s.length;
    const v0 = Array.from({ length: t.length + 1 }, (_, i) => i);
    const v1 = new Array(t.length + 1);
    for (let i = 0; i < s.length; i++) {
      v1[0] = i + 1;
      for (let j = 0; j < t.length; j++) {
        const cost = s[i].toLowerCase() === t[j].toLowerCase() ? 0 : 1;
        v1[j + 1] = Math.min(v1[j] + 1, v0[j + 1] + 1, v0[j] + cost);
      }
      for (let j = 0; j < v0.length; j++) v0[j] = v1[j];
    }
    return v1[t.length];
  },

  calculatePronunciationSimilarity(target, spoken) {
    const cleanTarget = String(target || "").toLowerCase().replace(/[^a-z0-9\s]/g, "").trim();
    const cleanSpoken = String(spoken || "").toLowerCase().replace(/[^a-z0-9\s]/g, "").trim();
    if (!cleanTarget || !cleanSpoken) return 0;
    if (cleanTarget === cleanSpoken) return 100;
    const dist = this.levenshtein(cleanTarget, cleanSpoken);
    const maxLen = Math.max(cleanTarget.length, cleanSpoken.length);
    return Math.max(0, Math.round(((maxLen - dist) / maxLen) * 100));
  },

  // --- SPACED REPETITION (SM-2) ALGORITHM ---
  gradeWord(wordId, grade) {
    const word = this.state.words.find(w => w.id === wordId);
    if (!word) return;

    let repetitions = word.repetitions || 0;
    let easeFactor = word.easeFactor || 2.5;
    let interval = word.spacedRepetitionInterval || 1;
    const currentTime = Date.now();

    if (grade >= 2) {
      if (repetitions === 0) interval = 1;
      else if (repetitions === 1) interval = 6;
      else interval = Math.round(interval * easeFactor);
      repetitions += 1;
    } else {
      repetitions = 0;
      interval = 1;
    }

    const quality = grade === 1 ? 0 : grade === 2 ? 2 : grade === 3 ? 4 : 5;
    easeFactor += (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02));
    if (easeFactor < 1.3) easeFactor = 1.3;

    word.repetitions = repetitions;
    word.easeFactor = Number(easeFactor.toFixed(2));
    word.spacedRepetitionInterval = Math.max(1, interval);
    word.nextReviewTime = currentTime + word.spacedRepetitionInterval * 24 * 60 * 60 * 1000;
    word.learnedStatus = (grade === 4 || interval > 7) ? "MASTERED" : (interval > 1 ? "REVIEW" : "LEARNING");

    const tKey = this.getTodayDateKey();
    this.state.dailyReviewsMap[tKey] = (this.state.dailyReviewsMap[tKey] || 0) + 1;
    this.state.todayReviewsCompleted = this.state.dailyReviewsMap[tKey];
    this.state.totalReviewsCompleted += 1;

    const xpReward = grade === 1 ? 5 : grade === 2 ? 10 : grade === 3 ? 15 : 20;
    const coinReward = grade === 1 ? 0 : grade === 2 ? 1 : grade === 3 ? 2 : 4;
    this.awardXpAndCoins(xpReward, coinReward);
    SoundEngine.playCorrectHit();
  },

  // --- THEME, ZOOM & FULLSCREEN ---
  applyTheme() {
    const html = document.documentElement;
    html.setAttribute("data-theme-color", this.state.selectedTheme || "blue");
    let isDark = false;
    if (this.state.themeMode === "dark") isDark = true;
    else if (this.state.themeMode === "system") {
      isDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
    }
    html.setAttribute("data-dark", isDark ? "true" : "false");
    const themeBtn = document.getElementById("toolbar-theme-btn");
    if (themeBtn) themeBtn.textContent = isDark ? "☀️" : "🌙";
    const soundBtn = document.getElementById("toolbar-sound-btn");
    if (soundBtn) soundBtn.textContent = this.state.gameSoundEnabled ? "🔊" : "🔇";
  },

  setZoom(scale) {
    document.documentElement.style.setProperty("--app-zoom", scale);
    ["100", "115", "130"].forEach(id => {
      const btn = document.getElementById(`zoom-${id}`);
      if (btn) btn.classList.toggle("active", Math.round(scale * 100) === parseInt(id, 10));
    });
    this.toast(`🔍 Đã chỉnh tỷ lệ hiển thị trình chiếu: ${Math.round(scale * 100)}%`);
  },

  toggleQuickDarkMode() {
    this.state.themeMode = this.state.themeMode === "dark" ? "light" : "dark";
    this.applyTheme();
    this.saveState();
    if (this.state.currentTab === "settings") this.render();
  },

  toggleQuickSound() {
    this.state.gameSoundEnabled = !this.state.gameSoundEnabled;
    this.applyTheme();
    this.saveState();
    this.toast(this.state.gameSoundEnabled ? "🔊 Đã bật âm thanh trò chơi!" : "🔇 Đã tắt âm thanh trò chơi!");
    if (this.state.currentTab === "settings") this.render();
  },

  toggleFullscreen() {
    if (window.electronAPI && typeof window.electronAPI.toggleFullscreen === "function") {
      window.electronAPI.toggleFullscreen();
      return;
    }
    if (!document.fullscreenElement) {
      document.documentElement.requestFullscreen().catch(() => {});
    } else {
      document.exitFullscreen().catch(() => {});
    }
  },

  bindKeyboardShortcuts() {
    window.addEventListener("keydown", (e) => {
      if (e.key === "F11") {
        e.preventDefault();
        this.toggleFullscreen();
      }
    });
  },

  updateTopToolbar() {
    const streakEl = document.getElementById("toolbar-streak-text");
    if (streakEl) streakEl.textContent = `${this.state.userProfile.streak} Ngày`;
    const levelEl = document.getElementById("toolbar-level-text");
    if (levelEl) levelEl.textContent = `Cấp ${this.state.userProfile.level} (${this.state.userProfile.xp} XP)`;
    const coinsEl = document.getElementById("toolbar-coins-text");
    if (coinsEl) coinsEl.textContent = `${this.state.userProfile.coins} Xu`;
    const verEl = document.getElementById("header-version-badge");
    if (verEl) verEl.textContent = this.state.appVersion;
  },

  toast(msg) {
    const container = document.getElementById("toast-container");
    if (!container) return;
    const item = document.createElement("div");
    item.className = "toast-item";
    item.textContent = msg;
    container.appendChild(item);
    setTimeout(() => {
      item.style.opacity = "0";
      item.style.transition = "opacity 0.25s";
      setTimeout(() => item.remove(), 260);
    }, 3200);
  },

  switchTab(tab) {
    if (this.state.currentTab === "games" && tab !== "games") {
      this.backToGameMenu();
      this.exitDuelLobby();
    }
    this.state.currentTab = tab;
    document.querySelectorAll(".nav-item").forEach(btn => {
      btn.classList.toggle("active", btn.getAttribute("data-tab") === tab);
    });
    this.render();
  },

  escapeHtml(str) {
    return String(str ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  },

  // --- REMINDER SYSTEM ---
  checkReminderTrigger(nowMs) {
    if (!this.state.reminderEnabled) return;
    const d = new Date(nowMs);
    const h = d.getHours();
    const m = d.getMinutes();
    const s = d.getSeconds();
    if (h === this.state.reminderHour && m === this.state.reminderMinute && s <= 2) {
      const key = `${this.getTodayDateKey(nowMs)}_${h}:${m}`;
      if (this.state.lastTriggeredMinuteKey !== key) {
        this.state.lastTriggeredMinuteKey = key;
        this.triggerReminderPopup(this.state.reminderType, this.state.reminderSoundSource, this.state.reminderCustomMessage);
      }
    }
  },

  triggerReminderPopup(type, soundSource, customMsg) {
    if (typeof LicenseManager !== "undefined" && !LicenseManager.hasFullAccess()) return;
    const container = document.getElementById("reminder-popup-container");
    if (!container) return;
    if (type === "sound") {
      SoundEngine.playReminderSource(soundSource, true);
    } else {
      SoundEngine.playCorrectHit();
    }
    const soundLabel = soundSource === "mp3"
      ? `Nhạc MP3 (${this.state.reminderMp3Name || "Tùy chỉnh"})`
      : soundSource === "recorded"
      ? "Bản ghi âm giọng nói của bạn"
      : "Chuông báo thức mặc định";

    let quickHtml = "";
    if (this.state.quickDisplayEnabled && (this.state.showWordItem || this.state.showSentenceItem)) {
      const randSeed = Math.floor(Math.random() * 997);
      const { word, sentence } = typeof this.pickFeaturedWordAndSentence === "function"
        ? this.pickFeaturedWordAndSentence(randSeed)
        : { word: null, sentence: null };
      if (this.state.showWordItem && word) {
        const ew = JSON.stringify(word.word).replace(/"/g, "&quot;");
        quickHtml += `
          <div style="margin-top:10px;padding:10px 12px;border-radius:12px;background:var(--secondary-container);color:var(--on-secondary-container);display:flex;justify-content:space-between;align-items:center;gap:10px;">
            <div>
              <div style="font-size:10px;font-weight:900;opacity:0.85;">📚 TỪ VỰNG HÔM NAY</div>
              <div style="font-weight:900;font-size:14.5px;">${this.escapeHtml(word.word)} <span style="font-size:11px;font-weight:600;opacity:0.8;">${this.escapeHtml(word.pronunciation || "")}</span></div>
              <div style="font-size:12.5px;font-weight:700;">${this.escapeHtml(word.meaning)}</div>
            </div>
            <button class="btn btn-sm btn-primary" onclick="App.speakEnglishWithRate(${ew}, 1.0)">🔊</button>
          </div>
        `;
      }
      if (this.state.showSentenceItem && sentence) {
        const es = JSON.stringify(sentence.example || SentenceFileHelper.spokenStructure(sentence.structure)).replace(/"/g, "&quot;");
        quickHtml += `
          <div style="margin-top:8px;padding:10px 12px;border-radius:12px;background:var(--tertiary-container);color:var(--on-tertiary-container);display:flex;justify-content:space-between;align-items:center;gap:10px;">
            <div>
              <div style="font-size:10px;font-weight:900;opacity:0.85;">💬 MẪU CÂU HÔM NAY</div>
              <div style="font-weight:900;font-size:13.5px;">${this.escapeHtml(sentence.structure)}</div>
              ${sentence.pronunciation ? `<div style="font-size:11px;font-style:italic;opacity:0.85;">${this.escapeHtml(sentence.pronunciation)}</div>` : ""}
              <div style="font-size:12.5px;font-weight:700;">${this.escapeHtml(sentence.meaning)}</div>
            </div>
            <button class="btn btn-sm btn-primary" onclick="App.speakEnglishWithRate(${es}, 0.96)">🔊</button>
          </div>
        `;
      }
    }

    container.innerHTML = `
      <div class="reminder-overlay-banner">
        <div style="display:flex;gap:14px;align-items:center;">
          <img src="assets/app_icon.png" alt="BQ VocaPlay" style="width:56px;height:56px;border-radius:14px;border:2px solid var(--primary);object-fit:cover;" />
          <div style="flex:1;">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span class="badge" style="background:var(--primary);color:#fff;">
                ${type === "sound" ? "🔔 NHẮC NHỞ KÈM CHUÔNG" : "💬 POPUP NHẮC ÔN TẬP"}
              </span>
              <span style="font-size:11px;font-weight:700;color:var(--on-surface-variant);">BQ VocaPlay</span>
            </div>
            <div style="font-weight:900;font-size:15px;margin-top:4px;color:var(--primary);">
              ⏰ Đã đến giờ ôn luyện tiếng Anh!
            </div>
            ${type === "sound" ? `<div style="font-size:11.5px;font-weight:700;color:#7C3AED;margin-top:2px;">🔊 Đang phát: ${this.escapeHtml(soundLabel)}</div>` : ""}
            <div style="font-size:13px;margin-top:4px;line-height:1.45;">
              ${this.escapeHtml(customMsg || this.state.reminderCustomMessage)}
            </div>
          </div>
        </div>
        ${quickHtml}
        <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:12px;">
          <button class="btn btn-sm btn-tonal" onclick="App.dismissReminderPopup()">Đóng / Tắt chuông</button>
          <button class="btn btn-sm btn-primary" onclick="App.dismissReminderPopup(); App.openFlashcardsSession();">🚀 Ôn Tập Ngay</button>
        </div>
      </div>
    `;
  },

  dismissReminderPopup() {
    SoundEngine.stopAllReminderSounds();
    const container = document.getElementById("reminder-popup-container");
    if (container) container.innerHTML = "";
  },

  // --- MAIN RENDER DISPATCHER ---
  render() {
    const main = document.getElementById("main-content");
    if (!main) return;
    this.updateTopToolbar();
    if (typeof this.updateNavLockBadges === "function") this.updateNavLockBadges();

    if (typeof LicenseManager !== "undefined" && !LicenseManager.isTabAllowed(this.state.currentTab)) {
      main.innerHTML = typeof this.renderTrialExpiredLockView === "function" ? this.renderTrialExpiredLockView() : "";
      return;
    }

    switch (this.state.currentTab) {
      case "home":
        main.innerHTML = this.renderHomeTab();
        break;
      case "words":
        main.innerHTML = this.renderWordsTab();
        break;
      case "sentences":
        main.innerHTML = typeof this.renderSentencesTab === "function" ? this.renderSentencesTab() : "";
        break;
      case "grammar":
        main.innerHTML = this.renderGrammarTab();
        break;
      case "games":
        main.innerHTML = this.renderGamesTab();
        break;
      case "communication":
        main.innerHTML = this.renderCommunicationTab();
        this.scrollChatToBottom("comm-messages-box");
        break;
      case "ai":
        main.innerHTML = this.renderChatAiTab();
        this.scrollChatToBottom("ai-messages-box");
        break;
      case "settings":
        main.innerHTML = this.renderSettingsTab();
        break;
    }
  },

  scrollChatToBottom(id) {
    setTimeout(() => {
      const el = document.getElementById(id);
      if (el) el.scrollTop = el.scrollHeight;
    }, 30);
  }
};

// ============================================================================
// TAB 1: HOME SCREEN + FLASHCARDS SM-2 + GAMIFICATION DIALOGS
// ============================================================================
Object.assign(App, {
  getReviewQueue() {
    const now = Date.now();
    return this.state.words.filter(w => (w.nextReviewTime || 0) <= now || w.learnedStatus === "NEW");
  },

  renderHomeTab() {
    const words = this.state.words;
    const totalWords = words.length;
    const learnedWords = words.filter(w => w.learnedStatus === "MASTERED").length;
    const starredWords = words.filter(w => w.isFavorite).length;
    const completionPercent = totalWords > 0 ? Math.round((learnedWords / totalWords) * 100) : 0;
    const calculatedLevel = Math.floor(learnedWords / 5) + 1;
    const reviewQueue = this.getReviewQueue();

    const radius = 62;
    const circumference = 2 * Math.PI * radius;
    const strokeDashoffset = circumference - (completionPercent / 100) * circumference;

    return `
      <div class="container-max">
        <!-- Header Row -->
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:18px;flex-wrap:wrap;gap:12px;">
          <div>
            <div style="font-size:12px;font-weight:900;color:var(--primary);letter-spacing:1.5px;">BQ VOCAPLAY 4.12.0 • DESKTOP & WEB EDITION</div>
            <h1 style="font-size:24px;font-weight:900;margin-top:2px;">Sẵn sàng chinh phục từ mới! 🚀</h1>
          </div>
          <div style="display:flex;gap:10px;align-items:center;">
            <button class="btn btn-tonal" onclick="App.openShopDialog()">
              🪙 Cửa Hàng Xu (${this.state.userProfile.coins})
            </button>
            <button class="btn btn-primary" onclick="App.openXpDialog()">
              ⭐ Cấp độ ${calculatedLevel}
            </button>
          </div>
        </div>

        <!-- Streak Banner Card -->
        <div class="card card-clickable" onclick="App.openStreakDialog()" style="background:linear-gradient(135deg, #D1E4FF, #E0F2FE);color:#001D36;border-color:#93C5FD;display:flex;align-items:center;justify-content:center;gap:16px;padding:18px;">
          <span style="font-size:36px;">🔥</span>
          <div>
            <div style="font-size:20px;font-weight:900;">${this.state.userProfile.streak} Ngày Học Liên Tục!</div>
            <div style="font-size:11.5px;font-weight:700;opacity:0.78;">STREAK HÀNG NGÀY • Nhấp để xem chi tiết & Đóng băng Streak (${this.state.streakFreezeCount} ❄️)</div>
          </div>
        </div>

        ${typeof this.renderDailyQuickDisplayCard === "function" ? this.renderDailyQuickDisplayCard() : ""}

        <!-- Progress & Study Time Grid -->
        <div class="grid-2">
          <!-- Circular Progress Card -->
          <div class="card card-clickable" onclick="App.openProgressReportDialog()">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
              <span style="font-size:12.5px;font-weight:800;color:var(--on-surface-variant);">TIẾN ĐỘ HỌC TẬP (NHẤP XEM BÁO CÁO)</span>
              <span class="badge" style="background:var(--primary);color:#fff;">${completionPercent}% Mục tiêu</span>
            </div>

            <div class="circular-progress-wrap">
              <svg class="circular-progress-svg" viewBox="0 0 150 150">
                <circle class="circular-progress-bg" cx="75" cy="75" r="${radius}" />
                <circle class="circular-progress-bar" cx="75" cy="75" r="${radius}"
                  stroke-dasharray="${circumference}"
                  stroke-dashoffset="${strokeDashoffset}" />
              </svg>
              <div class="circular-progress-label">
                <div style="font-size:22px;font-weight:900;">${learnedWords}/${totalWords}</div>
                <div style="font-size:12px;color:var(--on-surface-variant);">Từ đã nhớ</div>
              </div>
            </div>

            <hr style="border:none;border-top:1px solid var(--outline-variant);margin:16px 0 12px;" />

            <div style="display:flex;justify-content:space-around;text-align:center;">
              <div>
                <div style="font-size:11.5px;color:var(--on-surface-variant);">Đang học (⭐)</div>
                <div style="font-size:18px;font-weight:800;color:var(--primary);">${starredWords}</div>
              </div>
              <div style="width:1px;background:var(--outline-variant);"></div>
              <div>
                <div style="font-size:11.5px;color:var(--on-surface-variant);">Đã thuộc (✅)</div>
                <div style="font-size:18px;font-weight:800;color:var(--success);">${learnedWords}</div>
              </div>
              <div style="width:1px;background:var(--outline-variant);"></div>
              <div>
                <div style="font-size:11.5px;color:var(--on-surface-variant);">Tổng từ (📚)</div>
                <div style="font-size:18px;font-weight:800;">${totalWords}</div>
              </div>
            </div>

            <hr style="border:none;border-top:1px solid var(--outline-variant);margin:12px 0;" />

            <!-- Real-time study duration box -->
            <div style="background:var(--primary-container);color:var(--on-primary-container);padding:12px 14px;border-radius:14px;">
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                <span style="font-size:12px;font-weight:900;">⏱️ Thời gian học thực tế</span>
                <span style="font-size:12px;font-weight:800;">Chi tiết ➔</span>
              </div>
              <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px;margin-bottom:8px;">
                <div>
                  <div style="font-size:11px;opacity:0.8;">Trong ngày</div>
                  <div style="font-size:14px;font-weight:900;" id="home-today-study">${this.formatStudyDuration(this.state.todayStudySeconds)}</div>
                </div>
                <div style="text-align:center;">
                  <div style="font-size:11px;opacity:0.8;">7 ngày</div>
                  <div style="font-size:14px;font-weight:800;" id="home-week-study">${this.formatStudyDuration(this.state.weekStudySeconds)}</div>
                </div>
                <div style="text-align:right;">
                  <div style="font-size:11px;opacity:0.8;">30 ngày</div>
                  <div style="font-size:14px;font-weight:800;" id="home-month-study">${this.formatStudyDuration(this.state.monthStudySeconds)}</div>
                </div>
              </div>
              <div style="display:flex;justify-content:space-between;font-size:11px;font-weight:700;opacity:0.9;">
                <span id="home-session-study">Phiên hiện tại: ${this.formatStudyDuration(this.state.currentSessionSeconds)}</span>
                <span id="home-alltime-study">Tổng tích lũy: ${this.formatStudyDuration(this.state.allTimeStudySeconds)}</span>
              </div>
            </div>
          </div>

          <!-- Primary Call to Actions Column -->
          <div style="display:flex;flex-direction:column;gap:12px;">
            <button class="btn btn-primary btn-lg btn-block" onclick="App.openFlashcardsSession()" style="justify-content:space-between;padding:16px 20px;">
              <div style="text-align:left;">
                <div style="font-size:15.5px;font-weight:900;">Bắt đầu ôn tập (Spaced Repetition SM-2)</div>
                <div style="font-size:11.5px;opacity:0.88;font-weight:500;margin-top:2px;">
                  ${reviewQueue.length > 0 ? `Có ${reviewQueue.length} từ cần ôn tập hôm nay` : "Không có từ nào tồn đọng, hãy ôn tập mở rộng!"}
                </div>
              </div>
              <span style="font-size:20px;">➔</span>
            </button>

            <button class="btn btn-outline btn-lg btn-block" onclick="App.switchTab('games')">
              🎮 Luyện tập qua 12 Trò chơi Trí tuệ
            </button>

            <button class="btn btn-tertiary btn-lg btn-block" onclick="App.startDuelFromHome()">
              ⚔️🔥 Đấu trường 1vs1 (Online / AI 4 Cấp Độ)
            </button>

            <!-- Communication Room Card -->
            <div class="card card-clickable" onclick="App.switchTab('communication')" style="background:var(--tertiary-container);color:var(--on-tertiary-container);margin-bottom:0;display:flex;align-items:center;gap:16px;">
              <span style="font-size:36px;">🗣️</span>
              <div style="flex:1;">
                <div style="font-weight:900;font-size:15px;">Phòng Giao Tiếp AI Trực Tiếp</div>
                <div style="font-size:12.5px;opacity:0.9;margin-top:3px;line-height:1.4;">
                  Trò chuyện trực tiếp cùng giáo viên bản xứ Emma hoặc Alex. Nhắc nhở và sửa lỗi ngữ pháp tức thì!
                </div>
              </div>
              <span style="font-size:20px;font-weight:900;">➔</span>
            </div>

            <!-- Daily Challenge Box -->
            <div class="card" style="background:var(--surface-variant);margin-bottom:0;display:flex;align-items:center;gap:14px;">
              <span style="font-size:32px;">💡</span>
              <div>
                <div style="font-weight:800;font-size:14px;">Nhiệm vụ hàng ngày</div>
                <div style="font-size:12.5px;color:var(--on-surface-variant);margin-top:2px;">
                  Ôn tập 5 từ vựng hoặc chơi bất kỳ game nào để duy trì chuỗi ngày học liên tiếp của bạn!
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    `;
  },

  startDuelFromHome() {
    this.state.currentTab = "games";
    this.state.gameState = "DUEL_1V1";
    document.querySelectorAll(".nav-item").forEach(btn => {
      btn.classList.toggle("active", btn.getAttribute("data-tab") === "games");
    });
    this.render();
  },

  closeModal() {
    const mc = document.getElementById("modal-container");
    if (mc) mc.innerHTML = "";
  },

  // --- FLASHCARDS SESSION DIALOG (SM-2) ---
  openFlashcardsSession() {
    const queue = this.getReviewQueue();
    const sessionWords = (queue.length > 0 ? queue : this.state.words).slice(0, 20);
    if (sessionWords.length === 0) {
      this.toast("⚠️ Kho từ vựng đang trống! Hãy thêm từ vựng trước.");
      return;
    }
    this.flashcardState = {
      words: sessionWords,
      index: 0,
      flipped: false
    };
    this.renderFlashcardModal();
  },

  renderFlashcardModal() {
    const st = this.flashcardState;
    const mc = document.getElementById("modal-container");
    if (!mc || !st) return;

    if (st.index >= st.words.length) {
      Fireworks.launch();
      mc.innerHTML = `
        <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
          <div class="modal-card" style="text-align:center;padding:30px;">
            <div style="font-size:60px;">🎉</div>
            <h2 style="font-size:22px;font-weight:900;margin-top:10px;">Hoàn Thành Phiên Ôn Tập!</h2>
            <p style="color:var(--on-surface-variant);margin:10px 0 20px;">
              Bạn đã hoàn thành xuất sắc ${st.words.length} thẻ từ vựng theo thuật toán Spaced Repetition (SM-2)!
            </p>
            <button class="btn btn-primary btn-lg" onclick="App.closeModal(); App.render();">Hoàn tất & Về trang chủ</button>
          </div>
        </div>
      `;
      return;
    }

    const w = st.words[st.index];
    const pos = PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
    const badgeClass = PartOfSpeechHelper.getBadgeClass(pos);

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">📇 Ôn Tập Spaced Repetition (${st.index + 1}/${st.words.length})</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕ Đóng</button>
          </div>
          <div class="modal-body" style="text-align:center;">
            <div class="card card-clickable" onclick="App.flipFlashcard()" style="min-height:240px;display:flex;flex-direction:column;justify-content:center;align-items:center;padding:28px;background:var(--surface-variant);">
              <span class="badge ${badgeClass}" style="margin-bottom:10px;">${this.escapeHtml(pos)}</span>
              <div style="font-size:32px;font-weight:900;color:var(--primary);">${this.escapeHtml(w.word)}</div>
              ${w.pronunciation ? `<div style="font-size:15px;color:var(--on-surface-variant);margin-top:6px;">${this.escapeHtml(w.pronunciation)}</div>` : ""}
              <button class="btn btn-sm btn-tonal" style="margin-top:12px;" onclick="event.stopPropagation(); App.speak('${this.escapeHtml(w.word).replace(/'/g, "\\'")}')">🔊 Nghe phát âm</button>

              ${st.flipped ? `
                <hr style="width:80%;border:none;border-top:1px solid var(--outline);margin:18px 0;" />
                <div style="font-size:22px;font-weight:800;color:var(--success);">${this.escapeHtml(w.meaning)}</div>
                ${w.example ? `<div style="font-size:14px;font-style:italic;margin-top:10px;">"${this.escapeHtml(w.example)}"</div>` : ""}
                ${w.translation ? `<div style="font-size:13px;color:var(--on-surface-variant);margin-top:4px;">(${this.escapeHtml(w.translation)})</div>` : ""}
              ` : `
                <div style="margin-top:24px;font-size:12.5px;color:var(--on-surface-variant);font-weight:600;">
                  👆 Nhấp vào thẻ để lật xem nghĩa & ví dụ
                </div>
              `}
            </div>

            ${st.flipped ? `
              <div style="margin-top:14px;">
                <div style="font-size:12px;font-weight:700;color:var(--on-surface-variant);margin-bottom:10px;">
                  Đánh giá mức độ nhớ của bạn (Thuật toán SM-2):
                </div>
                <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px;">
                  <button class="btn btn-danger" onclick="App.submitFlashcardGrade(1)">
                    <div>
                      <div>1. Quên</div>
                      <div style="font-size:10px;opacity:0.85;">1 ngày (+5 XP)</div>
                    </div>
                  </button>
                  <button class="btn" style="background:#F59E0B;color:#fff;" onclick="App.submitFlashcardGrade(2)">
                    <div>
                      <div>2. Khó</div>
                      <div style="font-size:10px;opacity:0.85;">Ôn sớm (+10 XP)</div>
                    </div>
                  </button>
                  <button class="btn btn-primary" onclick="App.submitFlashcardGrade(3)">
                    <div>
                      <div>3. Tốt</div>
                      <div style="font-size:10px;opacity:0.85;">Chuẩn (+15 XP)</div>
                    </div>
                  </button>
                  <button class="btn btn-success" onclick="App.submitFlashcardGrade(4)">
                    <div>
                      <div>4. Dễ</div>
                      <div style="font-size:10px;opacity:0.85;">Đã thuộc (+20 XP)</div>
                    </div>
                  </button>
                </div>
              </div>
            ` : `
              <button class="btn btn-primary btn-block btn-lg" onclick="App.flipFlashcard()">Lật Thẻ Xem Đáp Án 🔄</button>
            `}
          </div>
        </div>
      </div>
    `;
  },

  flipFlashcard() {
    if (!this.flashcardState) return;
    this.flashcardState.flipped = !this.flashcardState.flipped;
    this.renderFlashcardModal();
  },

  submitFlashcardGrade(grade) {
    const st = this.flashcardState;
    if (!st) return;
    const w = st.words[st.index];
    this.gradeWord(w.id, grade);
    st.index += 1;
    st.flipped = false;
    this.renderFlashcardModal();
    this.render();
  },

  // --- STREAK, XP, SHOP & PROGRESS REPORT DIALOGS ---
  openStreakDialog() {
    const mc = document.getElementById("modal-container");
    const canBuy = this.state.userProfile.coins >= 100;
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">🔥 Chuỗi Ngày Học Liên Tiếp (Streak)</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body" style="text-align:center;">
            <div style="font-size:56px;">🔥</div>
            <div style="font-size:26px;font-weight:900;color:var(--primary);margin-top:6px;">
              ${this.state.userProfile.streak} Ngày Liên Tiếp!
            </div>
            <p style="font-size:13.5px;color:var(--on-surface-variant);margin:10px 0 18px;">
              Học từ vựng mỗi ngày giúp duy trì chuỗi lửa Streak. Nếu bạn bận 1 ngày, Thẻ Đóng Băng Streak sẽ tự động bảo vệ chuỗi ngày học của bạn!
            </p>
            <div class="card" style="background:var(--surface-variant);">
              <div style="font-weight:800;font-size:15px;">❄️ Thẻ Đóng Băng Streak hiện có: ${this.state.streakFreezeCount} thẻ</div>
              <p style="font-size:12px;color:var(--on-surface-variant);margin:6px 0 12px;">
                Giá: 100 Xu Vàng / thẻ (Số dư: ${this.state.userProfile.coins} 🪙)
              </p>
              <button class="btn btn-primary" ${canBuy ? "" : "disabled"} onclick="App.buyStreakFreeze()">
                ❄️ Mua Thẻ Đóng Băng (100 Xu)
              </button>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  buyStreakFreeze() {
    if (this.state.userProfile.coins < 100) {
      this.toast("⚠️ Không đủ Xu Vàng!");
      return;
    }
    this.state.userProfile.coins -= 100;
    this.state.streakFreezeCount += 1;
    this.saveState();
    this.toast("❄️ Đã mua Thẻ Đóng Băng Streak thành công!");
    this.openStreakDialog();
    this.render();
  },

  openXpDialog() {
    const mc = document.getElementById("modal-container");
    const mastered = this.state.words.filter(w => w.learnedStatus === "MASTERED").length;
    const level = Math.floor(mastered / 5) + 1;
    const inLevel = mastered % 5;
    const needed = 5 - inLevel;
    const canBuy = this.state.userProfile.coins >= 50;

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">⭐ Cấp Độ & Kinh Nghiệm</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body" style="text-align:center;">
            <div style="font-size:24px;font-weight:900;color:var(--primary);">Cấp độ hiện tại: Cấp ${level}</div>
            <div style="font-weight:700;margin-top:6px;">Số từ đã thuộc (Mastered): ${mastered} từ vựng</div>
            <div style="background:var(--outline-variant);height:10px;border-radius:6px;margin:12px 0;overflow:hidden;">
              <div style="background:var(--primary);height:100%;width:${(inLevel / 5) * 100}%;"></div>
            </div>
            <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--on-surface-variant);">
              <span>${inLevel}/5 từ</span>
              <span style="font-weight:700;color:var(--primary);">Còn ${needed} từ cần thuộc để lên Cấp ${level + 1} 🎉</span>
            </div>
            <div style="margin:14px 0;font-weight:800;color:var(--secondary);">Kinh nghiệm tích lũy: ${this.state.userProfile.xp} XP</div>
            <p style="font-size:12.5px;color:var(--on-surface-variant);margin-bottom:16px;">
              Công thức xếp cấp độ: Cấp độ = (Số từ đã thuộc / 5) + 1. Cứ mỗi 5 từ vựng chuyển sang trạng thái Đã thuộc (Mastered), bạn sẽ tăng 1 Cấp độ và được thưởng +20 Xu Vàng!
            </p>
            <div class="card" style="background:var(--surface-variant);">
              <div style="font-weight:900;color:var(--primary);">⚡ THẺ NHÂN ĐÔI XP (XP BOOSTER)</div>
              <div style="font-size:13px;font-weight:700;margin:6px 0;color:${this.state.boosterActionsLeft > 0 ? "var(--success)" : "var(--on-surface-variant)"};">
                ${this.state.boosterActionsLeft > 0 ? `Booster ĐANG HOẠT ĐỘNG: Còn ${this.state.boosterActionsLeft} lần học được x2 XP! 🔥` : "Chưa kích hoạt Booster."}
              </div>
              <button class="btn btn-primary" ${canBuy ? "" : "disabled"} onclick="App.buyXpBooster()">
                ⚡ Mua Booster (50 Xu)
              </button>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  buyXpBooster() {
    if (this.state.userProfile.coins < 50) {
      this.toast("⚠️ Không đủ Xu Vàng!");
      return;
    }
    this.state.userProfile.coins -= 50;
    this.state.boosterActionsLeft += 5;
    this.saveState();
    this.toast("⚡ Đã kích hoạt Thẻ Nhân Đôi XP (+5 lượt)!");
    this.openXpDialog();
    this.render();
  },

  openShopDialog() {
    const mc = document.getElementById("modal-container");
    const coins = this.state.userProfile.coins;
    const premiumThemes = [
      { id: "sakura", emoji: "🌸", title: "Hồng Anh Đào (Sakura Blossom)", color: "#EC407A", price: 120 },
      { id: "neon", emoji: "⚡", title: "Tương Lai Neon (Cyberpunk)", color: "#00E5FF", price: 120 },
      { id: "midnight", emoji: "🖤", title: "Đêm Huyền Bí (Obsidian)", color: "#212121", price: 120 }
    ];

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">🪙 Cửa Hàng Xu Vàng</div>
            <div class="stat-pill coins-pill">🪙 ${coins} Xu</div>
          </div>
          <div class="modal-body">
            <p style="font-size:13px;color:var(--on-surface-variant);margin-bottom:14px;">
              Sử dụng Xu vàng tích lũy từ học tập và trò chơi để mở khóa các vật phẩm bổ trợ và giao diện cao cấp!
            </p>
            <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:12px;">
              <div>
                <div style="font-weight:800;">⚡ Nhân Đôi XP (XP Booster)</div>
                <div style="font-size:12px;color:var(--on-surface-variant);">Nhận x2 XP cho 5 lượt học tiếp theo. Hiện còn: ${this.state.boosterActionsLeft} lượt.</div>
              </div>
              <button class="btn btn-sm btn-primary" ${coins >= 50 ? "" : "disabled"} onclick="App.buyXpBooster(); App.openShopDialog();">🪙 50</button>
            </div>

            <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:12px;">
              <div>
                <div style="font-weight:800;">❄️ Đóng Băng Streak</div>
                <div style="font-size:12px;color:var(--on-surface-variant);">Tự động bảo vệ Streak nếu nghỉ 1 ngày. Hiện có: ${this.state.streakFreezeCount} thẻ.</div>
              </div>
              <button class="btn btn-sm btn-primary" ${coins >= 100 ? "" : "disabled"} onclick="App.buyStreakFreeze(); App.openShopDialog();">🪙 100</button>
            </div>

            <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:12px;">
              <div>
                <div style="font-weight:800;">🧠 Vé AI Gemini Trí Tuệ</div>
                <div style="font-size:12px;color:var(--on-surface-variant);">Nhận 3 lượt dùng tính năng AI cao cấp. Hiện có: ${this.state.aiPassCount} vé.</div>
              </div>
              <button class="btn btn-sm btn-primary" ${coins >= 80 ? "" : "disabled"} onclick="App.buyAiPass()">🪙 80</button>
            </div>

            <div style="font-weight:900;font-size:13px;color:var(--primary);margin:14px 0 8px;">🎨 TÔNG MÀU CAO CẤP (PREMIUM THEMES)</div>
            ${premiumThemes.map(t => {
              const unlocked = this.state.unlockedThemes.includes(t.id);
              return `
                <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:12px;margin-bottom:10px;">
                  <div style="display:flex;align-items:center;gap:10px;">
                    <span style="font-size:22px;">${t.emoji}</span>
                    <span style="width:18px;height:18px;border-radius:50%;background:${t.color};display:inline-block;"></span>
                    <div>
                      <div style="font-weight:800;font-size:13.5px;">${t.title}</div>
                      <div style="font-size:11.5px;color:${unlocked ? "var(--success)" : "var(--on-surface-variant)"};">
                        ${unlocked ? "Đã sở hữu ✅" : "Chưa sở hữu 🔒"}
                      </div>
                    </div>
                  </div>
                  ${unlocked ? `
                    <button class="btn btn-sm btn-tonal" onclick="App.selectThemeColor('${t.id}'); App.openShopDialog();">Áp dụng</button>
                  ` : `
                    <button class="btn btn-sm btn-primary" ${coins >= t.price ? "" : "disabled"} onclick="App.buyTheme('${t.id}', ${t.price})">🪙 ${t.price}</button>
                  `}
                </div>
              `;
            }).join("")}
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  buyAiPass() {
    if (this.state.userProfile.coins < 80) return;
    this.state.userProfile.coins -= 80;
    this.state.aiPassCount += 3;
    this.saveState();
    this.toast("🧠 Đã mua 3 Vé AI Gemini thành công!");
    this.openShopDialog();
  },

  buyTheme(themeId, price) {
    if (this.state.userProfile.coins < price) return;
    this.state.userProfile.coins -= price;
    if (!this.state.unlockedThemes.includes(themeId)) {
      this.state.unlockedThemes.push(themeId);
    }
    this.state.selectedTheme = themeId;
    this.applyTheme();
    this.saveState();
    this.toast("🎨 Đã mở khóa và áp dụng tông màu mới!");
    this.openShopDialog();
    this.render();
  },

  selectThemeColor(themeId) {
    this.state.selectedTheme = themeId;
    this.applyTheme();
    this.saveState();
    this.toast("🎨 Đã đổi tông màu chủ đạo!");
    this.render();
  },

  openProgressReportDialog() {
    this.refreshStudyAggregates();
    const words = this.state.words;
    const total = words.length;
    const mastered = words.filter(w => w.learnedStatus === "MASTERED").length;
    const learning = words.filter(w => w.learnedStatus === "LEARNING" || w.learnedStatus === "REVIEW").length;
    const newWords = words.filter(w => !w.learnedStatus || w.learnedStatus === "NEW").length;
    const starred = words.filter(w => w.isFavorite).length;
    const reviewDue = this.getReviewQueue().length;
    const completion = total > 0 ? Math.round((mastered / total) * 100) : 0;

    const list7 = this.state.last7DaysStudyList || [];
    const maxSec = Math.max(60, ...list7.map(item => item[1]));

    const topicMap = {};
    words.forEach(w => {
      const t = w.topic || "General";
      if (!topicMap[t]) topicMap[t] = { total: 0, mastered: 0 };
      topicMap[t].total += 1;
      if (w.learnedStatus === "MASTERED") topicMap[t].mastered += 1;
    });

    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card modal-lg">
          <div class="modal-header">
            <div class="modal-title">📊 Báo Cáo Học Tập Thực Tế</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕ Đóng</button>
          </div>
          <div class="modal-body">
            <!-- Summary Banner -->
            <div class="card" style="background:var(--primary-container);color:var(--on-primary-container);display:flex;align-items:center;gap:18px;">
              <div style="font-size:28px;font-weight:900;background:var(--primary);color:#fff;width:68px;height:68px;border-radius:50%;display:flex;align-items:center;justify-content:center;">
                ${completion}%
              </div>
              <div>
                <div style="font-size:16px;font-weight:900;">Tiến độ thực tế: ${mastered}/${total} từ đã thuộc</div>
                <div style="font-size:12.5px;font-weight:700;margin-top:3px;">
                  Cấp ${this.state.userProfile.level} • ${this.state.userProfile.xp} XP • ${this.state.userProfile.coins} Xu • Streak ${this.state.userProfile.streak} ngày 🔥
                </div>
                <div style="font-size:12px;margin-top:2px;opacity:0.85;">
                  Lượt chấm thẻ ôn tập: Hôm nay ${this.state.todayReviewsCompleted} lượt (Tổng ${this.state.totalReviewsCompleted} lượt)
                </div>
              </div>
            </div>

            <div style="font-weight:900;font-size:13px;color:var(--primary);margin:12px 0 8px;">⏱️ THỜI GIAN HỌC TẬP THỰC TẾ (CỘNG DỒN THEO NGÀY)</div>
            <div class="grid-4" style="margin-bottom:14px;">
              <div class="card" style="margin-bottom:0;padding:12px;">
                <div style="font-size:11.5px;color:var(--on-surface-variant);">🕒 Phiên Hiện Tại</div>
                <div style="font-size:15px;font-weight:900;color:var(--primary);margin-top:4px;">${this.formatStudyDuration(this.state.currentSessionSeconds)}</div>
              </div>
              <div class="card" style="margin-bottom:0;padding:12px;">
                <div style="font-size:11.5px;color:var(--on-surface-variant);">☀️ Hôm Nay</div>
                <div style="font-size:15px;font-weight:900;color:var(--success);margin-top:4px;">${this.formatStudyDuration(this.state.todayStudySeconds)}</div>
              </div>
              <div class="card" style="margin-bottom:0;padding:12px;">
                <div style="font-size:11.5px;color:var(--on-surface-variant);">📆 7 Ngày Qua</div>
                <div style="font-size:15px;font-weight:900;margin-top:4px;">${this.formatStudyDuration(this.state.weekStudySeconds)}</div>
              </div>
              <div class="card" style="margin-bottom:0;padding:12px;">
                <div style="font-size:11.5px;color:var(--on-surface-variant);">🏆 Tổng Tích Lũy</div>
                <div style="font-size:15px;font-weight:900;color:var(--primary);margin-top:4px;">${this.formatStudyDuration(this.state.allTimeStudySeconds)}</div>
              </div>
            </div>

            <!-- 7-Day Bar Chart -->
            <div class="card" style="background:var(--surface-variant);">
              <div style="font-weight:800;font-size:13px;color:var(--primary);margin-bottom:12px;">📈 Lịch Sử Thời Gian Học 7 Ngày Qua (Thực Tế)</div>
              <div style="display:flex;align-items:flex-end;justify-content:space-around;height:110px;padding-top:16px;">
                ${list7.map(([label, sec]) => {
                  const ratio = Math.max(0.06, Math.min(1, sec / maxSec));
                  const barH = Math.round(ratio * 68);
                  const timeStr = sec >= 3600 ? `${Math.floor(sec / 3600)}h` : sec >= 60 ? `${Math.floor(sec / 60)}p` : `${sec}s`;
                  return `
                    <div style="display:flex;flex-direction:column;align-items:center;gap:4px;">
                      <span style="font-size:10.5px;font-weight:800;color:var(--primary);">${timeStr}</span>
                      <div style="width:26px;height:${barH}px;background:${sec > 0 ? "var(--primary)" : "var(--outline)"};border-radius:6px 6px 0 0;"></div>
                      <span style="font-size:11px;font-weight:${label === "H.Nay" ? "900" : "600"};">${label}</span>
                    </div>
                  `;
                }).join("")}
              </div>
            </div>

            <!-- Vocabulary Stats Breakdown -->
            <div style="font-weight:900;font-size:13px;color:var(--primary);margin:14px 0 8px;">📚 THỐNG KÊ KHO TỪ VỰNG & THEO CHỦ ĐỀ</div>
            <div class="grid-2">
              <div class="card" style="margin-bottom:0;">
                ${this.renderProgressBarRow("🎉 Đã thuộc làu (Mastered)", mastered, total, "#16A34A")}
                ${this.renderProgressBarRow("🔄 Đang trong chu kỳ ôn (Learning/Review)", learning, total, "#2563EB")}
                ${this.renderProgressBarRow("🆕 Từ mới chưa học (New)", newWords, total, "#9333EA")}
                ${this.renderProgressBarRow("⭐ Từ đánh dấu sao (Yêu thích)", starred, total, "#D97706")}
                ${this.renderProgressBarRow("⏳ Đến hạn cần ôn hôm nay", reviewDue, total, "#DC2626")}
              </div>
              <div class="card" style="margin-bottom:0;">
                ${Object.entries(topicMap).slice(0, 6).map(([tName, stat]) =>
                  this.renderProgressBarRow(`• Chủ đề ${tName} (${stat.mastered}/${stat.total})`, stat.mastered, stat.total, "var(--primary)")
                ).join("")}
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-primary" onclick="App.closeModal()">Đóng Báo Cáo</button>
          </div>
        </div>
      </div>
    `;
  },

  renderProgressBarRow(label, count, total, color) {
    const pct = total > 0 ? Math.round((count / total) * 100) : 0;
    return `
      <div style="margin-bottom:10px;">
        <div style="display:flex;justify-content:space-between;font-size:12.5px;margin-bottom:4px;">
          <span style="font-weight:600;">${this.escapeHtml(label)}</span>
          <span style="font-weight:800;">${count} từ (${pct}%)</span>
        </div>
        <div style="height:7px;background:var(--outline-variant);border-radius:4px;overflow:hidden;">
          <div style="height:100%;width:${pct}%;background:${color};"></div>
        </div>
      </div>
    `;
  }
});


// ============================================================================
// TAB 2: VOCABULARY LIBRARY (WORDS SCREEN)
// ============================================================================
Object.assign(App, {
  getFilteredWords() {
    const q = (this.state.searchQuery || "").trim().toLowerCase();
    const topic = this.state.selectedTopic || "All";
    const level = this.state.selectedLevel || "All";
    const pos = this.state.selectedPartOfSpeech || "All";

    return this.state.words.filter(w => {
      const matchQuery = !q ||
        (w.word || "").toLowerCase().includes(q) ||
        (w.meaning || "").toLowerCase().includes(q) ||
        (w.partOfSpeech || "").toLowerCase().includes(q) ||
        (w.topic || "").toLowerCase().includes(q);
      const matchTopic =
        topic === "All" ||
        (topic === "Starred" && w.isFavorite) ||
        (topic === "Mastered" && w.learnedStatus === "MASTERED") ||
        w.topic === topic;
      const matchLevel = level === "All" || w.level === level;
      const formattedPos = PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
      const matchPos = pos === "All" || formattedPos === pos || w.partOfSpeech === pos;
      return matchQuery && matchTopic && matchLevel && matchPos;
    });
  },

  renderWordsTab() {
    const words = this.state.words;
    const filtered = this.getFilteredWords();
    const dynamicTopics = Array.from(new Set(words.map(w => w.topic).filter(Boolean)));
    const topics = ["All", "Starred", "Mastered", ...dynamicTopics];
    const dynamicLevels = Array.from(new Set(["Beginner", "Intermediate", "Advanced", ...words.map(w => w.level).filter(Boolean)]));
    const levels = ["All", ...dynamicLevels];
    const posOptions = PartOfSpeechHelper.ALL_FILTER_OPTIONS;

    return `
      <div class="container-max">
        <!-- Header & Quick Action Bar (100% parity with MainActivity.kt WordsScreen) -->
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;flex-wrap:wrap;gap:10px;">
          <div>
            <h1 style="font-size:22px;font-weight:900;">📚 Kho Từ Vựng Thông Minh (${filtered.length}/${words.length})</h1>
            <div style="font-size:12.5px;color:var(--on-surface-variant);">Quản lý từ vựng, từ loại, phát âm, câu ví dụ AI và nhập/xuất file hàng loạt</div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button class="btn btn-sm" style="background:#5E35B1;color:#fff;" onclick="App.openCameraAiModal()" title="Chụp ảnh Webcam hoặc Chọn ảnh từ máy tính để AI nhận diện từ vựng">
              📸 Camera AI
            </button>
            <button class="btn btn-sm" style="background:#C62828;color:#fff;" onclick="App.openAddFromVietnameseModal()" title="Nhập nghĩa tiếng Việt để AI tạo từ tiếng Anh kèm phiên âm & ví dụ">
              🇻🇳 Nhập Tiếng Việt
            </button>
            <button class="btn btn-tonal btn-sm" onclick="App.openThemeDeckAiModal()" title="Tạo bộ từ vựng theo chủ đề & số lượng tùy chọn bằng AI">
              🤖 Bộ từ chủ đề
            </button>
            <button class="btn btn-primary btn-sm" onclick="App.openAddOrEditWordModal(null)">
              ➕ Thêm thủ công
            </button>
            <button class="btn btn-secondary btn-sm" onclick="App.openExportVocabModal()" title="Xuất danh sách từ vựng ra file Word (.docx), Excel (.xlsx), Văn bản (.txt)">
              📤 Xuất file từ vựng
            </button>
            <button class="btn btn-tonal btn-sm" onclick="App.openQuickImportVocabModal()" title="Nhập từ vựng từ file Word (.docx), Excel (.xlsx), TXT hoặc dán CSV">
              📥 Nhập file
            </button>
          </div>
        </div>

        <!-- Search & Filter Card -->
        <div class="card" style="padding:14px 16px;">
          <div style="display:flex;gap:10px;align-items:center;margin-bottom:12px;">
            <input type="text" class="input" placeholder="🔍 Tìm kiếm từ tiếng Anh, nghĩa tiếng Việt, từ loại hoặc chủ đề..."
              value="${this.escapeHtml(this.state.searchQuery)}"
              oninput="App.onWordSearchInput(this.value)" />
            ${this.state.searchQuery ? `<button class="btn btn-tonal btn-sm" onclick="App.onWordSearchInput('')">✕ Xóa</button>` : ""}
          </div>

          <!-- Topic Filter Chips -->
          <div style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);margin-bottom:4px;">CHỦ ĐỀ & TRẠNG THÁI:</div>
          <div class="chip-row">
            ${topics.map(t => {
              const label = t === "All" ? "Tất cả" : t === "Starred" ? "⭐ Đang học" : t === "Mastered" ? "✅ Đã thuộc" : t;
              return `<button class="chip ${this.state.selectedTopic === t ? "active" : ""}" onclick="App.setWordFilter('selectedTopic', '${this.escapeHtml(t).replace(/'/g, "\\'")}')">${this.escapeHtml(label)}</button>`;
            }).join("")}
          </div>

          <!-- Level Filter Chips -->
          <div style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);margin:8px 0 4px;">TRÌNH ĐỘ (LEVEL):</div>
          <div class="chip-row">
            ${levels.map(lv => {
              const label = lv === "All" ? "Tất cả trình độ" : `Level: ${lv}`;
              return `<button class="chip ${this.state.selectedLevel === lv ? "active" : ""}" onclick="App.setWordFilter('selectedLevel', '${this.escapeHtml(lv).replace(/'/g, "\\'")}')">${this.escapeHtml(label)}</button>`;
            }).join("")}
          </div>

          <!-- Part of Speech Filter Chips -->
          <div style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);margin:8px 0 4px;">LỌC THEO TỪ LOẠI (PART OF SPEECH):</div>
          <div class="chip-row">
            ${posOptions.map(p => {
              const label = p === "All" ? "📚 Tất cả loại từ" : p;
              return `<button class="chip ${this.state.selectedPartOfSpeech === p ? "active" : ""}" onclick="App.setWordFilter('selectedPartOfSpeech', '${this.escapeHtml(p).replace(/'/g, "\\'")}')">${this.escapeHtml(label)}</button>`;
            }).join("")}
          </div>
        </div>

        <!-- Word List -->
        <div id="words-list-container">
          ${this.renderWordsListHtml(filtered)}
        </div>
      </div>
    `;
  },

  renderWordsListHtml(filtered) {
    if (filtered.length === 0) {
      return `
        <div class="card" style="text-align:center;padding:40px 20px;">
          <div style="font-size:46px;">📭</div>
          <div style="font-size:16px;font-weight:800;margin-top:8px;">Không tìm thấy từ vựng nào phù hợp</div>
          <div style="font-size:13px;color:var(--on-surface-variant);margin-top:4px;">Hãy thử đổi bộ lọc hoặc nhấn "➕ Thêm thủ công" / "🇻🇳 Nhập Tiếng Việt" để bổ sung kho từ vựng.</div>
        </div>
      `;
    }

    return filtered.map(w => {
      const pos = PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
      const badgeClass = PartOfSpeechHelper.getBadgeClass(pos);
      const isMastered = w.learnedStatus === "MASTERED";
      return `
        <div class="word-card" onclick="App.openWordDetailModal(${w.id})">
          <div style="flex:1;min-width:0;">
            <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
              <span class="word-title" style="${isMastered ? "text-decoration:line-through;opacity:0.75;" : ""}">${this.escapeHtml(w.word)}</span>
              ${w.pronunciation ? `<span class="word-phonetic">${this.escapeHtml(w.pronunciation)}</span>` : ""}
              <span class="badge ${badgeClass}">${this.escapeHtml(pos)}</span>
              <span class="badge" style="background:var(--surface-variant);color:var(--on-surface-variant);">${this.escapeHtml(w.topic || "General")} • ${this.escapeHtml(w.level || "Beginner")}</span>
            </div>
            <div class="word-meaning">${this.escapeHtml(w.meaning)}</div>
            ${w.example ? `<div class="word-example">"${this.escapeHtml(w.example)}" ${w.translation ? `— ${this.escapeHtml(w.translation)}` : ""}</div>` : ""}
            <div style="font-size:11px;color:var(--on-surface-variant);margin-top:4px;font-weight:600;">
              ⏳ Chu kỳ ôn SM-2: ${w.spacedRepetitionInterval || 1} ngày • Trạng thái: ${isMastered ? "Đã thuộc ✅" : (w.learnedStatus || "NEW")}
            </div>
          </div>
          <div style="display:flex;align-items:center;gap:6px;flex-shrink:0;" onclick="event.stopPropagation()">
            <button class="btn btn-tonal btn-sm" title="Nghe phát âm chuẩn" onclick="App.speak('${this.escapeHtml(w.word).replace(/'/g, "\\'")}')">🔊</button>
            <button class="btn btn-tonal btn-sm" title="Luyện phát âm AI & xem chi tiết" onclick="App.openWordDetailModal(${w.id})">🎙️</button>
            <button class="btn btn-sm ${w.isFavorite ? "btn-primary" : "btn-tonal"}" title="Đánh dấu đang học" onclick="App.toggleWordFavorite(${w.id})">
              ${w.isFavorite ? "⭐" : "☆"}
            </button>
            <button class="btn btn-sm ${isMastered ? "btn-success" : "btn-tonal"}" title="Đánh dấu đã thuộc (Mastered)" onclick="App.toggleWordMastered(${w.id})">
              ${isMastered ? "✅ Đã thuộc" : "☐ Chưa thuộc"}
            </button>
            <button class="btn btn-tonal btn-sm" title="Chỉnh sửa từ" onclick="App.openAddOrEditWordModal(${w.id})">✏️</button>
            <button class="btn btn-danger btn-sm" title="Xóa từ" onclick="App.deleteWord(${w.id})">🗑️</button>
          </div>
        </div>
      `;
    }).join("");
  },

  openExportVocabModal() {
    const count = this.state.words.length;
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">📤 Xuất Danh Sách Từ Vựng (${count} từ)</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:13px;color:var(--on-surface-variant);margin-bottom:14px;">
              Chọn định dạng file bạn muốn xuất từ kho từ vựng hiện tại (đầy đủ 8 cột: Từ vựng, Từ loại, Phiên âm, Nghĩa, Ví dụ, Dịch ví dụ, Chủ đề, Trình độ):
            </p>
            <div style="display:flex;flex-direction:column;gap:10px;">
              <button class="btn btn-primary btn-lg" style="justify-content:flex-start;" onclick="VocabFileHelper.exportDocx(App.state.words); App.closeModal();">
                📄 Xuất ra file Word (.docx) — Bảng kẻ khung chuẩn đẹp
              </button>
              <button class="btn btn-success btn-lg" style="justify-content:flex-start;" onclick="VocabFileHelper.exportXlsx(App.state.words); App.closeModal();">
                📊 Xuất ra file Excel (.xlsx) — Bảng tính 8 cột
              </button>
              <button class="btn btn-tonal btn-lg" style="justify-content:flex-start;" onclick="VocabFileHelper.exportTxt(App.state.words); App.closeModal();">
                📝 Xuất ra file Văn bản (.txt) — Phân cách bằng dấu |
              </button>
              <hr style="border:none;border-top:1px solid var(--outline-variant);margin:4px 0;" />
              <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);">TẢI FILE MẪU CHUẨN ĐỂ SOẠN TỪ VỰNG:</div>
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.downloadSample('docx')">📥 Mẫu Word (.docx)</button>
                <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.downloadSample('xlsx')">📥 Mẫu Excel (.xlsx)</button>
                <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.downloadSample('txt')">📥 Mẫu TXT (.txt)</button>
                <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.copySampleToClipboard()">📋 Sao chép mẫu</button>
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  openQuickImportVocabModal() {
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">📥 Nhập Từ Vựng Hàng Loạt Vào Kho</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:13px;color:var(--on-surface-variant);margin-bottom:12px;">
              Hỗ trợ đọc trực tiếp file <strong>Word (.docx)</strong>, <strong>Excel (.xlsx)</strong>, <strong>CSV (.csv)</strong> và <strong>TXT (.txt)</strong>. Tự động nhận diện từ loại và ghi đè thông minh nếu từ đã tồn tại!
            </p>
            <div style="display:flex;gap:10px;flex-wrap:wrap;margin-bottom:14px;">
              <button class="btn btn-primary" onclick="App.closeModal(); document.getElementById('hidden-import-file-input').click();">
                📂 Chọn File Từ Máy Tính (.docx, .xlsx, .txt, .csv)
              </button>
              <button class="btn btn-tonal" onclick="App.openPasteCsvModal()">
                📋 Dán Văn Bản Trực Tiếp
              </button>
            </div>
            <div class="card" style="background:var(--surface-variant);margin-bottom:0;">
              <div style="font-size:12px;font-weight:800;margin-bottom:6px;">📥 Tải File Từ Vựng Mẫu (8 Cột Chuẩn):</div>
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.downloadSample('docx')">📄 Tải mẫu .docx</button>
                <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.downloadSample('xlsx')">📊 Tải mẫu .xlsx</button>
                <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.downloadSample('txt')">📝 Tải mẫu .txt</button>
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  onWordSearchInput(val) {
    this.state.searchQuery = val;
    const container = document.getElementById("words-list-container");
    if (container) {
      container.innerHTML = this.renderWordsListHtml(this.getFilteredWords());
    } else {
      this.render();
    }
  },

  setWordFilter(key, val) {
    this.state[key] = val;
    this.render();
  },

  toggleWordFavorite(id) {
    const w = this.state.words.find(item => item.id === id);
    if (!w) return;
    w.isFavorite = !w.isFavorite;
    this.saveState();
    this.render();
  },

  toggleWordMastered(id) {
    const w = this.state.words.find(item => item.id === id);
    if (!w) return;
    if (w.learnedStatus === "MASTERED") {
      w.learnedStatus = "LEARNING";
    } else {
      w.learnedStatus = "MASTERED";
      this.awardXpAndCoins(15, 3);
      SoundEngine.playCorrectHit();
    }
    this.syncLevelWithMastered();
    this.saveState();
    this.render();
  },

  deleteWord(id) {
    const w = this.state.words.find(item => item.id === id);
    if (!w) return;
    if (!confirm(`Bạn có chắc chắn muốn xóa từ "${w.word}" khỏi kho từ vựng?`)) return;
    this.state.words = this.state.words.filter(item => item.id !== id);
    this.syncLevelWithMastered();
    this.saveState();
    this.toast(`🗑️ Đã xóa từ "${w.word}"`);
    this.render();
  },

  // --- WORD DETAIL MODAL (with Pronunciation Checker & AI Example Generator) ---
  openWordDetailModal(id) {
    const w = this.state.words.find(item => item.id === id);
    if (!w) return;
    const pos = PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning);
    const badgeClass = PartOfSpeechHelper.getBadgeClass(pos);
    const mc = document.getElementById("modal-container");

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">📖 Chi Tiết Từ Vựng</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕ Đóng</button>
          </div>
          <div class="modal-body">
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:12px;">
              <div>
                <span class="badge ${badgeClass}" style="margin-bottom:8px;">${this.escapeHtml(pos)}</span>
                <div style="font-size:28px;font-weight:900;color:var(--primary);">${this.escapeHtml(w.word)}</div>
                ${w.pronunciation ? `<div style="font-size:15px;color:var(--on-surface-variant);margin-top:2px;">${this.escapeHtml(w.pronunciation)}</div>` : ""}
              </div>
              <div style="display:flex;gap:8px;">
                <button class="btn btn-primary btn-sm" onclick="App.speak('${this.escapeHtml(w.word).replace(/'/g, "\\'")}')">🔊 Phát âm</button>
                <button class="btn btn-tonal btn-sm" onclick="App.openAddOrEditWordModal(${w.id})">✏️ Sửa</button>
              </div>
            </div>

            <div class="card" style="background:var(--surface-variant);margin-top:14px;">
              <div style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);">NGHĨA TIẾNG VIỆT:</div>
              <div style="font-size:20px;font-weight:800;color:var(--success);margin-top:4px;">${this.escapeHtml(w.meaning)}</div>
              <hr style="border:none;border-top:1px solid var(--outline-variant);margin:12px 0;" />
              <div style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);">CÂU VÍ DỤ:</div>
              <div style="font-size:14.5px;font-style:italic;margin-top:4px;" id="detail-word-example">
                ${w.example ? `"${this.escapeHtml(w.example)}"` : "Chưa có câu ví dụ."}
              </div>
              <div style="font-size:13px;color:var(--on-surface-variant);margin-top:4px;" id="detail-word-translation">
                ${w.translation ? `Dịch: ${this.escapeHtml(w.translation)}` : ""}
              </div>
              ${w.example ? `<button class="btn btn-sm btn-tonal" style="margin-top:8px;" onclick="App.speak('${this.escapeHtml(w.example).replace(/'/g, "\\'")}')">🔊 Nghe câu ví dụ</button>` : ""}
            </div>

            <!-- Pronunciation Practice Box -->
            <div class="card" style="border-color:var(--primary);">
              <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                <div>
                  <div style="font-weight:800;font-size:14px;">🎙️ Luyện Phát Âm Chuẩn AI</div>
                  <div style="font-size:12px;color:var(--on-surface-variant);">Nhấn nút Micro và đọc to từ "${this.escapeHtml(w.word)}"</div>
                </div>
                <button class="btn btn-primary btn-sm" onclick="App.checkWordPronunciationInModal(${w.id})">🎙️ Đọc Thử Ngay</button>
              </div>
              <div id="modal-pronun-result" style="margin-top:10px;font-size:13px;"></div>
            </div>

            <!-- AI Example Sentence Generator -->
            <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-top:8px;">
              <button class="btn btn-tonal btn-block" id="btn-gen-ai-example" onclick="App.generateAiExampleForWord(${w.id})">
                ✨ Nhờ AI Tạo Câu Ví Dụ Mới Cho Từ Này
              </button>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  checkWordPronunciationInModal(id) {
    const w = this.state.words.find(item => item.id === id);
    if (!w) return;
    this.startSpeechRecognition("en-US", (spoken) => {
      const score = this.calculatePronunciationSimilarity(w.word, spoken);
      const box = document.getElementById("modal-pronun-result");
      if (box) {
        const color = score >= 80 ? "var(--success)" : score >= 50 ? "#D97706" : "var(--error)";
        box.innerHTML = `
          <div style="padding:10px;border-radius:10px;background:var(--surface-variant);">
            <div>Bạn vừa phát âm: <strong>"${this.escapeHtml(spoken)}"</strong></div>
            <div style="font-weight:900;color:${color};margin-top:4px;">
              Độ chính xác: ${score}% ${score >= 80 ? "🎉 Xuất sắc!" : score >= 50 ? "👍 Khá tốt, hãy thử lại!" : "💪 Hãy nghe mẫu và đọc lại nhé!"}
            </div>
          </div>
        `;
      }
      if (score >= 80) SoundEngine.playCorrectHit();
    });
  },

  async generateAiExampleForWord(id) {
    const w = this.state.words.find(item => item.id === id);
    if (!w) return;
    const btn = document.getElementById("btn-gen-ai-example");
    if (btn) {
      btn.disabled = true;
      btn.textContent = "⏳ AI đang sáng tạo câu ví dụ...";
    }
    const prompt = `Create a short, simple, natural English example sentence using the word '${w.word}' (meaning: ${w.meaning}). Provide the English sentence on line 1, and its Vietnamese translation on line 2. No extra text.`;
    const res = await GeminiService.callGenerateContent(this.state.userGeminiApiKey, [{ role: "user", parts: [{ text: prompt }] }]);
    if (res === "API_KEY_MISSING") {
      this.toast("⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️) để dùng tính năng AI!");
      if (btn) { btn.disabled = false; btn.textContent = "✨ Nhờ AI Tạo Câu Ví Dụ Mới Cho Từ Này"; }
      return;
    }
    if (res.startsWith("ERROR:")) {
      this.toast("⚠️ " + res);
      if (btn) { btn.disabled = false; btn.textContent = "✨ Nhờ AI Tạo Câu Ví Dụ Mới Cho Từ Này"; }
      return;
    }
    const lines = res.split(/\r?\n/).map(l => l.trim()).filter(Boolean);
    if (lines.length >= 1) {
      w.example = lines[0].replace(/^["*-]+|["]+$/g, "").trim();
      w.translation = (lines[1] || "").replace(/^["*-]+|["]+$/g, "").trim();
      this.saveState();
      this.openWordDetailModal(id);
      this.render();
      this.toast("✨ Đã cập nhật câu ví dụ mới từ AI!");
    }
  },

  // --- ADD OR EDIT WORD MODAL ---
  openAddOrEditWordModal(wordId = null) {
    const existing = wordId ? this.state.words.find(w => w.id === wordId) : null;
    const posList = PartOfSpeechHelper.SELECTABLE_OPTIONS;
    const currentPos = existing
      ? PartOfSpeechHelper.formatDisplay(existing.partOfSpeech, existing.word, existing.meaning)
      : "(n) Danh từ";

    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">${existing ? "✏️ Chỉnh Sửa Từ Vựng" : "➕ Thêm Từ Vựng Mới"}</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <div class="grid-2">
              <div>
                <label class="field-label">Từ tiếng Anh (*)</label>
                <input type="text" id="form-word" class="input" placeholder="VD: Resilience"
                  value="${this.escapeHtml(existing?.word || "")}"
                  oninput="App.autoInferPosInModal()" />
              </div>
              <div>
                <label class="field-label">Phiên âm IPA</label>
                <input type="text" id="form-pronun" class="input" placeholder="VD: /rɪˈzɪl.jəns/"
                  value="${this.escapeHtml(existing?.pronunciation || "")}" />
              </div>
            </div>

            <div style="margin-top:12px;">
              <label class="field-label">Nghĩa tiếng Việt (*)</label>
              <input type="text" id="form-meaning" class="input" placeholder="VD: Sự kiên cường, khả năng phục hồi"
                value="${this.escapeHtml(existing?.meaning || "")}"
                oninput="App.autoInferPosInModal()" />
            </div>

            <div style="margin-top:12px;">
              <div style="display:flex;justify-content:space-between;align-items:center;">
                <label class="field-label">Từ loại (Part of Speech)</label>
                <button type="button" class="btn btn-sm btn-tonal" onclick="App.autoInferPosInModal(true)">🪄 Tự động nhận diện từ loại</button>
              </div>
              <input type="text" id="form-pos" class="input" value="${this.escapeHtml(currentPos)}" style="margin-bottom:8px;" />
              <div class="chip-row">
                ${posList.map(p => `
                  <button type="button" class="chip" onclick="document.getElementById('form-pos').value='${this.escapeHtml(p)}'">${this.escapeHtml(p)}</button>
                `).join("")}
              </div>
            </div>

            <div class="grid-2" style="margin-top:10px;">
              <div>
                <label class="field-label">Chủ đề (Topic)</label>
                <input type="text" id="form-topic" class="input" placeholder="VD: General, IELTS, TOEIC..."
                  value="${this.escapeHtml(existing?.topic || "General")}" />
              </div>
              <div>
                <label class="field-label">Cấp độ (Level)</label>
                <select id="form-level" class="select">
                  ${["Beginner", "Intermediate", "Advanced"].map(lv => `
                    <option value="${lv}" ${(existing?.level || "Beginner") === lv ? "selected" : ""}>${lv}</option>
                  `).join("")}
                </select>
              </div>
            </div>

            <div style="margin-top:12px;">
              <label class="field-label">Câu ví dụ tiếng Anh</label>
              <input type="text" id="form-example" class="input" placeholder="VD: She showed great resilience during difficult times."
                value="${this.escapeHtml(existing?.example || "")}" />
            </div>

            <div style="margin-top:12px;">
              <label class="field-label">Dịch nghĩa câu ví dụ</label>
              <input type="text" id="form-translation" class="input" placeholder="VD: Cô ấy đã thể hiện sự kiên cường tuyệt vời..."
                value="${this.escapeHtml(existing?.translation || "")}" />
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" onclick="App.saveWordFromModal(${existing ? existing.id : "null"})">
              💾 Lưu Từ Vựng
            </button>
          </div>
        </div>
      </div>
    `;
  },

  autoInferPosInModal(force = false) {
    const wEl = document.getElementById("form-word");
    const mEl = document.getElementById("form-meaning");
    const posEl = document.getElementById("form-pos");
    if (!wEl || !mEl || !posEl) return;
    if (force || !posEl.value.trim()) {
      posEl.value = PartOfSpeechHelper.inferPartOfSpeech(wEl.value, mEl.value);
    }
  },

  saveWordFromModal(wordId) {
    const word = (document.getElementById("form-word")?.value || "").trim();
    const meaning = (document.getElementById("form-meaning")?.value || "").trim();
    const pronunciation = (document.getElementById("form-pronun")?.value || "").trim();
    const rawPos = (document.getElementById("form-pos")?.value || "").trim();
    const topic = (document.getElementById("form-topic")?.value || "General").trim() || "General";
    const level = document.getElementById("form-level")?.value || "Beginner";
    const example = (document.getElementById("form-example")?.value || "").trim();
    const translation = (document.getElementById("form-translation")?.value || "").trim();

    if (!word || !meaning) {
      this.toast("⚠️ Vui lòng nhập đầy đủ Từ tiếng Anh và Nghĩa tiếng Việt!");
      return;
    }

    const partOfSpeech = PartOfSpeechHelper.formatDisplay(rawPos, word, meaning);

    // Check duplicate by case-insensitive word
    const dupIndex = this.state.words.findIndex(w => w.word.toLowerCase() === word.toLowerCase() && w.id !== wordId);

    if (wordId) {
      const target = this.state.words.find(w => w.id === wordId);
      if (target) {
        Object.assign(target, { word, meaning, pronunciation, partOfSpeech, topic, level, example, translation });
      }
      this.toast(`✅ Đã cập nhật từ "${word}"!`);
    } else if (dupIndex !== -1) {
      // Overwrite duplicate word preserving ID & progress
      const existing = this.state.words[dupIndex];
      Object.assign(existing, { word, meaning, pronunciation, partOfSpeech, topic, level, example, translation });
      this.toast(`🔄 Từ "${word}" đã tồn tại — đã tự động cập nhật ghi đè dữ liệu mới!`);
    } else {
      const nextId = this.state.words.reduce((max, w) => Math.max(max, w.id || 0), 0) + 1;
      this.state.words.unshift({
        id: nextId,
        word,
        meaning,
        pronunciation,
        partOfSpeech,
        example,
        translation,
        topic,
        level,
        isFavorite: false,
        learnedStatus: "NEW",
        spacedRepetitionInterval: 1,
        nextReviewTime: Date.now(),
        easeFactor: 2.5,
        repetitions: 0
      });
      this.toast(`➕ Đã thêm từ mới "${word}" vào kho từ vựng!`);
    }

    this.saveState();
    this.closeModal();
    this.render();
  },

  // --- ADD WORD FROM VIETNAMESE MEANING (AI) - Full AddWordFromVietnameseDialog.kt Parity ---
  openAddFromVietnameseModal() {
    this.viAiState = {
      vietnameseInput: "",
      contextTopic: "",
      selectedLevel: "B1",
      hasGenerated: false,
      generated: null
    };
    this.renderAddFromVietnameseModalContent();
  },

  renderAddFromVietnameseModalContent() {
    const st = this.viAiState || { vietnameseInput: "", contextTopic: "", selectedLevel: "B1", hasGenerated: false, generated: null };
    const quickSuggestions = ["sự kiên trì", "sáng tạo", "ấm cúng", "khởi nghiệp", "tự lập", "thân thiện", "đáng tin cậy", "bền vững"];
    const levels = ["A1", "A2", "B1", "B2", "C1"];
    const posList = PartOfSpeechHelper.SELECTABLE_OPTIONS;
    const mc = document.getElementById("modal-container");

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card modal-lg">
          <div class="modal-header">
            <div>
              <div class="modal-title">🇻🇳 Thêm từ bằng Nghĩa Tiếng Việt (AI)</div>
              <div style="font-size:12px;color:var(--on-surface-variant);">Nhập từ hoặc cụm từ tiếng Việt, AI sẽ tạo từ tiếng Anh chuẩn kèm phiên âm & ví dụ</div>
            </div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕ Đóng</button>
          </div>
          <div class="modal-body">
            <div>
              <label class="field-label">Nhập nghĩa tiếng Việt (*)</label>
              <input type="text" id="vi-ai-input" class="input" placeholder="VD: sự kiên trì, lòng biết ơn, năng lượng tái tạo..."
                value="${this.escapeHtml(st.vietnameseInput)}"
                oninput="App.viAiState.vietnameseInput = this.value" />
            </div>

            <div style="margin-top:10px;">
              <div style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);margin-bottom:4px;">💡 Gợi ý nhanh:</div>
              <div class="chip-row">
                ${quickSuggestions.map(chip => `
                  <button type="button" class="chip" onclick="App.selectViAiQuickChip('${chip}')">${chip}</button>
                `).join("")}
              </div>
            </div>

            <div class="grid-2" style="margin-top:10px;">
              <div>
                <label class="field-label">Ngữ cảnh / Chủ đề gợi ý (Tùy chọn)</label>
                <input type="text" id="vi-ai-context" class="input" placeholder="VD: Công sở, Du lịch, IELTS..."
                  value="${this.escapeHtml(st.contextTopic)}"
                  oninput="App.viAiState.contextTopic = this.value" />
              </div>
              <div>
                <label class="field-label">Trình độ từ vựng mong muốn:</label>
                <div class="chip-row" style="margin-top:4px;">
                  ${levels.map(lvl => `
                    <button type="button" class="chip ${st.selectedLevel === lvl ? "active" : ""}"
                      onclick="App.viAiState.selectedLevel='${lvl}'; App.renderAddFromVietnameseModalContent();">
                      ${lvl}
                    </button>
                  `).join("")}
                </div>
              </div>
            </div>

            <div style="margin-top:14px;">
              <button class="btn btn-primary btn-block btn-lg" id="btn-vi-ai-submit" onclick="App.submitAddFromVietnameseAi()">
                ✨ ${st.hasGenerated ? "Tạo lại từ tiếng Anh khác" : "Tạo từ tiếng Anh bằng AI"}
              </button>
            </div>

            <div id="vi-ai-status" style="margin-top:10px;font-size:13px;color:var(--primary);font-weight:700;"></div>

            ${st.hasGenerated && st.generated ? `
              <div class="card" style="margin-top:14px;background:var(--surface-variant);border:2px solid var(--primary);">
                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
                  <div>
                    <div style="font-size:11px;font-weight:900;color:var(--primary);">🎯 KẾT QUẢ TỪ AI (CÓ THỂ CHỈNH SỬA TRƯỚC KHI LƯU)</div>
                    <div style="font-size:24px;font-weight:900;color:var(--primary);margin-top:2px;">
                      ${this.escapeHtml(st.generated.word)}
                      <span style="font-size:14px;font-weight:600;color:var(--on-surface-variant);">${this.escapeHtml(st.generated.pronunciation)}</span>
                    </div>
                  </div>
                  <button class="btn btn-sm btn-primary" onclick="App.speak('${this.escapeHtml(st.generated.word).replace(/'/g, "\\'")}')">🔊 Phát âm</button>
                </div>

                <div class="grid-2">
                  <div>
                    <label class="field-label">Từ tiếng Anh (*)</label>
                    <input type="text" id="vi-gen-word" class="input" value="${this.escapeHtml(st.generated.word)}" />
                  </div>
                  <div>
                    <label class="field-label">Phiên âm IPA</label>
                    <input type="text" id="vi-gen-pron" class="input" value="${this.escapeHtml(st.generated.pronunciation)}" />
                  </div>
                </div>

                <div style="margin-top:10px;">
                  <label class="field-label">Từ loại (Part of Speech)</label>
                  <input type="text" id="vi-gen-pos" class="input" value="${this.escapeHtml(st.generated.partOfSpeech)}" style="margin-bottom:6px;" />
                  <div class="chip-row">
                    ${posList.map(p => `
                      <button type="button" class="chip" onclick="document.getElementById('vi-gen-pos').value='${this.escapeHtml(p)}'">${this.escapeHtml(p)}</button>
                    `).join("")}
                  </div>
                </div>

                <div class="grid-2" style="margin-top:10px;">
                  <div>
                    <label class="field-label">Nghĩa tiếng Việt (*)</label>
                    <input type="text" id="vi-gen-meaning" class="input" value="${this.escapeHtml(st.generated.meaning)}" />
                  </div>
                  <div>
                    <label class="field-label">Chủ đề (Topic)</label>
                    <input type="text" id="vi-gen-topic" class="input" value="${this.escapeHtml(st.generated.topic)}" />
                  </div>
                </div>

                <div style="margin-top:10px;">
                  <label class="field-label">Câu ví dụ tiếng Anh</label>
                  <input type="text" id="vi-gen-example" class="input" value="${this.escapeHtml(st.generated.example)}" />
                </div>

                <div style="margin-top:10px;">
                  <label class="field-label">Dịch câu ví dụ</label>
                  <input type="text" id="vi-gen-trans" class="input" value="${this.escapeHtml(st.generated.translation)}" />
                </div>

                <button class="btn btn-success btn-block btn-lg" style="margin-top:14px;" onclick="App.saveGeneratedViWord()">
                  💾 Lưu Vào Kho Từ Vựng
                </button>
              </div>
            ` : ""}
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  selectViAiQuickChip(chip) {
    if (!this.viAiState) this.viAiState = { vietnameseInput: "", contextTopic: "", selectedLevel: "B1", hasGenerated: false, generated: null };
    this.viAiState.vietnameseInput = chip;
    const inp = document.getElementById("vi-ai-input");
    if (inp) inp.value = chip;
  },

  async submitAddFromVietnameseAi() {
    const vi = (document.getElementById("vi-ai-input")?.value || this.viAiState?.vietnameseInput || "").trim();
    const ctx = (document.getElementById("vi-ai-context")?.value || this.viAiState?.contextTopic || "").trim();
    const lvl = this.viAiState?.selectedLevel || "B1";

    if (!vi) {
      this.toast("⚠️ Vui lòng nhập nghĩa hoặc từ tiếng Việt!");
      return;
    }
    this.viAiState.vietnameseInput = vi;
    this.viAiState.contextTopic = ctx;

    const btn = document.getElementById("btn-vi-ai-submit");
    const st = document.getElementById("vi-ai-status");
    if (btn) btn.disabled = true;
    if (st) st.textContent = "⏳ AI đang tra cứu từ tiếng Anh chuẩn xác nhất...";

    const prompt = `Người dùng muốn học từ tiếng Anh tương ứng với nghĩa tiếng Việt: "${vi}"${ctx ? ` (Ngữ cảnh/Chủ đề: ${ctx})` : ""}, trình độ ưu tiên: ${lvl}.
Hãy tìm từ/cụm từ tiếng Anh phổ biến và tự nhiên nhất rồi trả về DUY NHẤT 1 đối tượng JSON (không dùng markdown):
{"word":"Từ tiếng Anh","pronunciation":"/phiên âm IPA/","partOfSpeech":"(n) Danh từ | (v) Động từ | (adj) Tính từ | (adv) Trạng từ | (phr) Cụm từ","meaning":"Nghĩa tiếng Việt chuẩn","example":"Câu ví dụ tiếng Anh","translation":"Dịch câu ví dụ","topic":"${ctx || "General"}","level":"${lvl}"}`;

    const res = await GeminiService.callGenerateContent(this.state.userGeminiApiKey, [{ role: "user", parts: [{ text: prompt }] }], null, true);
    if (res === "API_KEY_MISSING") {
      if (st) st.textContent = "⚠️ Bạn chưa cấu hình Gemini API Key trong phần Cài đặt (⚙️).";
      if (btn) btn.disabled = false;
      return;
    }
    if (res.startsWith("ERROR:")) {
      if (st) st.textContent = "⚠️ " + res;
      if (btn) btn.disabled = false;
      return;
    }
    try {
      const clean = res.replace(/```json|```/g, "").trim();
      const obj = JSON.parse(clean);
      if (obj && obj.word) {
        this.viAiState.hasGenerated = true;
        this.viAiState.generated = {
          word: obj.word,
          pronunciation: obj.pronunciation || "",
          partOfSpeech: PartOfSpeechHelper.formatDisplay(obj.partOfSpeech, obj.word, obj.meaning || vi),
          meaning: obj.meaning || vi,
          example: obj.example || "",
          translation: obj.translation || "",
          topic: obj.topic || ctx || "General",
          level: obj.level || lvl
        };
        this.renderAddFromVietnameseModalContent();
        this.speak(obj.word);
      }
    } catch (e) {
      if (st) st.textContent = "⚠️ Không đọc được dữ liệu từ AI. Vui lòng thử lại!";
      if (btn) btn.disabled = false;
    }
  },

  saveGeneratedViWord() {
    const word = (document.getElementById("vi-gen-word")?.value || "").trim();
    const meaning = (document.getElementById("vi-gen-meaning")?.value || "").trim();
    const pronunciation = (document.getElementById("vi-gen-pron")?.value || "").trim();
    const partOfSpeech = PartOfSpeechHelper.formatDisplay(document.getElementById("vi-gen-pos")?.value || "", word, meaning);
    const topic = (document.getElementById("vi-gen-topic")?.value || "General").trim() || "General";
    const example = (document.getElementById("vi-gen-example")?.value || "").trim();
    const translation = (document.getElementById("vi-gen-trans")?.value || "").trim();
    const level = this.viAiState?.selectedLevel || "B1";

    if (!word || !meaning) {
      this.toast("⚠️ Từ tiếng Anh và Nghĩa tiếng Việt không được để trống!");
      return;
    }
    const { addedCount, updatedCount } = this.upsertImportedWords([{
      word,
      pronunciation,
      partOfSpeech,
      meaning,
      example,
      translation,
      topic,
      level
    }]);
    this.closeModal();
    this.render();
    this.toast(updatedCount > 0
      ? `🔄 Đã cập nhật ghi đè từ "${word}" (${meaning})!`
      : `🎉 Đã lưu từ mới "${word}" (${meaning}) vào kho từ vựng!`);
  },

  // --- AI THEME DECK GENERATOR MODAL (Full MainActivity.kt parity: Topic + Level + 3,5,10,15,20 count chips) ---
  openThemeDeckAiModal() {
    this.themeDeckAiState = {
      topic: "",
      level: "Intermediate",
      count: 5
    };
    this.renderThemeDeckAiModalContent();
  },

  renderThemeDeckAiModalContent() {
    const st = this.themeDeckAiState || { topic: "", level: "Intermediate", count: 5 };
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">🤖 Tạo Bộ Từ Vựng Tự Động Bằng AI</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:13px;color:var(--on-surface-variant);margin-bottom:12px;">
              Nhập chủ đề bạn muốn học, chọn trình độ và số lượng từ. Gemini AI sẽ tự động biên soạn bộ từ vựng kèm từ loại, phiên âm và ví dụ!
            </p>
            <label class="field-label">Chủ đề (ví dụ: Travel, Technology, Food, IELTS, Kinh tế...) (*)</label>
            <input type="text" id="theme-ai-input" class="input" placeholder="VD: Job Interview, Travel, Medical, IELTS Academic..."
              value="${this.escapeHtml(st.topic)}"
              oninput="App.themeDeckAiState.topic = this.value" />

            <div style="margin-top:12px;">
              <label class="field-label">Chọn trình độ:</label>
              <div class="chip-row" style="margin-top:4px;">
                ${["Beginner", "Intermediate", "Advanced"].map(lvl => `
                  <button type="button" class="chip ${st.level === lvl ? "active" : ""}"
                    onclick="App.themeDeckAiState.level='${lvl}'; App.renderThemeDeckAiModalContent();">
                    ${lvl}
                  </button>
                `).join("")}
              </div>
            </div>

            <div style="margin-top:12px;">
              <label class="field-label">Số lượng từ muốn tạo:</label>
              <div class="chip-row" style="margin-top:4px;">
                ${[3, 5, 10, 15, 20].map(cnt => `
                  <button type="button" class="chip ${st.count === cnt ? "active" : ""}"
                    onclick="App.themeDeckAiState.count=${cnt}; App.renderThemeDeckAiModalContent();">
                    ${cnt} từ
                  </button>
                `).join("")}
              </div>
            </div>

            <div id="theme-ai-status" style="margin-top:12px;font-size:13px;color:var(--primary);font-weight:700;"></div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" id="btn-theme-ai-submit" onclick="App.submitThemeDeckAi()">
              ✨ Tạo ${st.count} Từ Ngay
            </button>
          </div>
        </div>
      </div>
    `;
  },

  async submitThemeDeckAi() {
    const st = this.themeDeckAiState || { topic: "", level: "Intermediate", count: 5 };
    const theme = (document.getElementById("theme-ai-input")?.value || st.topic || "").trim();
    if (!theme) {
      this.toast("⚠️ Vui lòng nhập chủ đề!");
      return;
    }
    st.topic = theme;
    const btn = document.getElementById("btn-theme-ai-submit");
    const statusEl = document.getElementById("theme-ai-status");
    if (btn) btn.disabled = true;
    if (statusEl) statusEl.textContent = `⏳ AI đang khởi tạo bộ ${st.count} từ vựng chủ đề "${theme}" (${st.level})...`;

    const prompt = `Generate ${st.count} useful English vocabulary words for the theme '${theme}' at '${st.level}' level for Vietnamese learners.
Return ONLY a valid JSON array (no markdown):
[{"word":"...","pronunciation":"/ipa/","partOfSpeech":"(n) Danh từ | (v) Động từ | (adj) Tính từ | (adv) Trạng từ | (phr) Cụm từ","meaning":"Nghĩa tiếng Việt","example":"English example sentence","translation":"Vietnamese translation","level":"${st.level}"}]`;

    const res = await GeminiService.callGenerateContent(this.state.userGeminiApiKey, [{ role: "user", parts: [{ text: prompt }] }], null, true, 3200);
    if (res === "API_KEY_MISSING") {
      if (statusEl) statusEl.textContent = "⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️)!";
      if (btn) btn.disabled = false;
      return;
    }
    if (res.startsWith("ERROR:")) {
      if (statusEl) statusEl.textContent = "⚠️ " + res;
      if (btn) btn.disabled = false;
      return;
    }
    try {
      const arr = JSON.parse(res.replace(/```json|```/g, "").trim());
      if (Array.isArray(arr) && arr.length > 0) {
        const mapped = arr.map(item => ({
          word: item.word,
          pronunciation: item.pronunciation || "",
          partOfSpeech: PartOfSpeechHelper.formatDisplay(item.partOfSpeech, item.word, item.meaning),
          meaning: item.meaning || "",
          example: item.example || "",
          translation: item.translation || "",
          topic: theme,
          level: item.level || st.level
        }));
        const { addedCount, updatedCount } = this.upsertImportedWords(mapped);
        this.closeModal();
        this.render();
        this.toast(`🎉 Đã tạo bộ từ "${theme}": Thêm mới ${addedCount} từ, Cập nhật ${updatedCount} từ!`);
      }
    } catch (e) {
      if (statusEl) statusEl.textContent = "⚠️ Lỗi phân tích phản hồi AI. Hãy thử lại!";
      if (btn) btn.disabled = false;
    }
  },

  // --- CAMERA / IMAGE AI ANALYSIS MODAL (Full CameraAiVocabularyDialog.kt parity: Webcam + Gallery + Multi-word checklist) ---
  openCameraAiModal() {
    this.stopWebcamStream();
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this){App.stopWebcamStream();App.closeModal();}">
        <div class="modal-card modal-lg">
          <div class="modal-header">
            <div>
              <div class="modal-title">📸 Camera AI Nhận Diện Từ Vựng</div>
              <div style="font-size:12px;color:var(--on-surface-variant);">Chụp ảnh hoặc tải ảnh đồ vật, trang sách, biển báo để AI tự động trích xuất từ vựng</div>
            </div>
            <button class="btn btn-sm btn-tonal" onclick="App.stopWebcamStream(); App.closeModal();">✕ Đóng</button>
          </div>
          <div class="modal-body" id="camera-ai-modal-body" style="text-align:center;">
            <div class="card" style="background:var(--surface-variant);padding:28px 20px;">
              <div style="font-size:52px;">📷✨</div>
              <h3 style="font-size:17px;font-weight:900;margin-top:8px;">Chọn nguồn hình ảnh để AI phân tích</h3>
              <p style="font-size:13px;color:var(--on-surface-variant);max-width:460px;margin:6px auto 18px;">
                AI sẽ nhận diện tất cả đồ vật, hành động hoặc chữ viết trong ảnh và tạo danh sách từ vựng kèm phiên âm IPA, từ loại & câu ví dụ!
              </p>
              <div style="display:flex;justify-content:center;gap:12px;flex-wrap:wrap;">
                <button class="btn btn-primary btn-lg" onclick="App.startWebcamCaptureInModal()">
                  📸 Chụp ảnh bằng Camera / Webcam
                </button>
                <button class="btn btn-secondary btn-lg" onclick="document.getElementById('hidden-camera-image-input').click()">
                  🖼️ Chọn ảnh từ Thư viện máy tính
                </button>
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.stopWebcamStream(); App.closeModal();">Đóng</button>
          </div>
        </div>
      </div>
    `;
  },

  async startWebcamCaptureInModal() {
    const body = document.getElementById("camera-ai-modal-body");
    if (!body) return;
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      this.toast("⚠️ Máy tính không có Webcam hoặc trình duyệt chặn quyền Camera. Hãy chọn ảnh từ thư viện!");
      document.getElementById("hidden-camera-image-input")?.click();
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ video: { width: 1280, height: 720 } });
      this.activeWebcamStream = stream;
      body.innerHTML = `
        <div class="card" style="background:#000;padding:12px;border-radius:16px;">
          <video id="webcam-live-video" autoplay playsinline style="width:100%;max-height:340px;border-radius:12px;object-fit:contain;"></video>
          <div style="display:flex;justify-content:center;gap:12px;margin-top:12px;">
            <button class="btn btn-tonal" onclick="App.openCameraAiModal()">⬅ Quay lại</button>
            <button class="btn btn-primary btn-lg" onclick="App.captureSnapshotFromWebcam()">📸 Chụp Ảnh & Quét AI Ngay</button>
          </div>
        </div>
      `;
      const videoEl = document.getElementById("webcam-live-video");
      if (videoEl) videoEl.srcObject = stream;
    } catch (err) {
      this.toast("⚠️ Không mở được Webcam (" + (err.message || "Không tìm thấy thiết bị") + "). Hãy chọn file ảnh từ máy tính!");
      document.getElementById("hidden-camera-image-input")?.click();
    }
  },

  stopWebcamStream() {
    if (this.activeWebcamStream) {
      try {
        this.activeWebcamStream.getTracks().forEach(t => t.stop());
      } catch (e) {}
      this.activeWebcamStream = null;
    }
  },

  captureSnapshotFromWebcam() {
    const videoEl = document.getElementById("webcam-live-video");
    if (!videoEl) return;
    const canvas = document.createElement("canvas");
    canvas.width = videoEl.videoWidth || 640;
    canvas.height = videoEl.videoHeight || 480;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(videoEl, 0, 0, canvas.width, canvas.height);
    const dataUrl = canvas.toDataURL("image/jpeg", 0.88);
    this.stopWebcamStream();
    this.analyzeImageDataUrlWithGemini(dataUrl, "image/jpeg");
  },

  async handleCameraImageSelected(file) {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = reader.result;
      const mimeType = file.type || "image/jpeg";
      this.analyzeImageDataUrlWithGemini(dataUrl, mimeType);
    };
    reader.readAsDataURL(file);
  },

  async analyzeImageDataUrlWithGemini(dataUrl, mimeType = "image/jpeg") {
    const base64 = dataUrl.split(",")[1];
    this.cameraAiDetectedWords = [];

    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this){App.stopWebcamStream();App.closeModal();}">
        <div class="modal-card modal-lg">
          <div class="modal-header">
            <div>
              <div class="modal-title">📸 Camera AI Nhận Diện Từ Vựng</div>
              <div style="font-size:12px;color:var(--on-surface-variant);">Phân tích hình ảnh bằng Gemini Vision AI</div>
            </div>
            <button class="btn btn-sm btn-tonal" onclick="App.stopWebcamStream(); App.closeModal();">✕ Đóng</button>
          </div>
          <div class="modal-body" style="text-align:center;">
            <div style="position:relative;display:inline-block;">
              <img src="${dataUrl}" style="max-height:210px;border-radius:14px;border:1px solid var(--outline-variant);margin-bottom:12px;" />
              <div style="margin-bottom:12px;">
                <button class="btn btn-sm btn-tonal" onclick="App.openCameraAiModal()">🔄 Chụp / Chọn ảnh khác 📷</button>
              </div>
            </div>
            <div id="vision-ai-result" style="font-size:14px;font-weight:700;color:var(--primary);">
              ⏳ AI đang phân tích hình ảnh & trích xuất danh sách từ vựng...
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.stopWebcamStream(); App.closeModal();">Đóng</button>
          </div>
        </div>
      </div>
    `;

    const prompt = `Analyze this image carefully and extract 3 to 6 useful English vocabulary words (objects, actions, scenes, or visible text) for a Vietnamese learner.
Return ONLY a valid JSON array (no markdown):
[{"word":"English word","pronunciation":"/IPA/","partOfSpeech":"(n) Danh từ | (v) Động từ | (adj) Tính từ | (adv) Trạng từ | (phr) Cụm từ","meaning":"Nghĩa tiếng Việt","example":"Short natural English sentence","translation":"Dịch câu ví dụ sang tiếng Việt","topic":"Camera AI","level":"B1"}]`;

    const contents = [{
      role: "user",
      parts: [
        { inlineData: { mimeType, data: base64 } },
        { text: prompt }
      ]
    }];

    const res = await GeminiService.callGenerateContent(this.state.userGeminiApiKey, contents, null, true, 2400);
    const box = document.getElementById("vision-ai-result");
    if (!box) return;
    if (res === "API_KEY_MISSING") {
      box.innerHTML = `<span style="color:var(--error);">⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️) để dùng tính năng nhận diện ảnh AI!</span>`;
      return;
    }
    if (res.startsWith("ERROR:")) {
      box.innerHTML = `<span style="color:var(--error);">⚠️ ${this.escapeHtml(res)}</span>`;
      return;
    }

    let items = [];
    try {
      const parsed = JSON.parse(res.replace(/```json|```/g, "").trim());
      if (Array.isArray(parsed)) items = parsed;
      else if (parsed && parsed.word) items = [parsed];
    } catch (e) {
      // Fallback pipe-separated parsing
      const lines = res.split(/\r?\n/).map(l => l.trim()).filter(l => l.includes("|"));
      items = lines.map(line => {
        const p = line.split("|").map(s => s.trim());
        return {
          word: p[0] || "Object",
          pronunciation: p[1] || "",
          partOfSpeech: p[2] || "(n) Danh từ",
          meaning: p[3] || "",
          example: p[4] || "",
          translation: p[5] || "",
          topic: "Camera AI",
          level: "B1"
        };
      });
    }

    if (items.length === 0) {
      box.innerHTML = `<span style="color:var(--error);">⚠️ Không nhận diện được từ vựng từ ảnh này. Hãy thử chụp ảnh khác rõ nét hơn!</span>`;
      return;
    }

    this.cameraAiDetectedWords = items.map(it => ({
      word: it.word || "Object",
      pronunciation: it.pronunciation || "",
      partOfSpeech: PartOfSpeechHelper.formatDisplay(it.partOfSpeech, it.word, it.meaning),
      meaning: it.meaning || "",
      example: it.example || "",
      translation: it.translation || "",
      topic: it.topic || "Camera AI",
      level: it.level || "B1",
      selected: true
    }));

    this.renderCameraAiDetectedList();
  },

  renderCameraAiDetectedList() {
    const box = document.getElementById("vision-ai-result");
    if (!box) return;
    const list = this.cameraAiDetectedWords || [];
    const selectedCount = list.filter(x => x.selected).length;
    const allSelected = selectedCount === list.length;

    box.innerHTML = `
      <div style="text-align:left;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
          <span style="font-weight:900;color:var(--primary);">✨ Phát hiện ${list.length} từ vựng trong ảnh:</span>
          <button class="btn btn-sm btn-tonal" onclick="App.toggleAllCameraAiWords(${!allSelected})">
            ${allSelected ? "Bỏ chọn tất cả" : "Chọn tất cả"}
          </button>
        </div>
        <div style="display:flex;flex-direction:column;gap:8px;max-height:300px;overflow-y:auto;padding-right:4px;">
          ${list.map((w, idx) => `
            <div class="card card-clickable" onclick="App.toggleSingleCameraAiWord(${idx})"
              style="margin-bottom:0;padding:12px;border:2px solid ${w.selected ? "var(--primary)" : "var(--outline-variant)"};background:${w.selected ? "var(--primary-container)" : "var(--surface)"};display:flex;gap:12px;align-items:flex-start;">
              <input type="checkbox" ${w.selected ? "checked" : ""} style="width:18px;height:18px;margin-top:4px;" onclick="event.stopPropagation(); App.toggleSingleCameraAiWord(${idx});" />
              <div style="flex:1;">
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                  <span style="font-size:17px;font-weight:900;color:var(--primary);">${this.escapeHtml(w.word)}</span>
                  <span style="font-size:13px;color:var(--on-surface-variant);">${this.escapeHtml(w.pronunciation)}</span>
                  <span class="badge ${PartOfSpeechHelper.getBadgeClass(w.partOfSpeech)}">${this.escapeHtml(w.partOfSpeech)}</span>
                  <span class="badge" style="background:var(--surface);">${this.escapeHtml(w.level)}</span>
                </div>
                <div style="font-size:14.5px;font-weight:800;color:var(--success);margin-top:3px;">🇻🇳 ${this.escapeHtml(w.meaning)}</div>
                ${w.example ? `<div style="font-size:12.5px;font-style:italic;margin-top:3px;">💬 "${this.escapeHtml(w.example)}" (${this.escapeHtml(w.translation)})</div>` : ""}
              </div>
              <button class="btn btn-sm btn-tonal" onclick="event.stopPropagation(); App.speak('${this.escapeHtml(w.word).replace(/'/g, "\\'")}')">🔊</button>
            </div>
          `).join("")}
        </div>
        <button class="btn btn-primary btn-block btn-lg" style="margin-top:14px;" ${selectedCount === 0 ? "disabled" : ""} onclick="App.saveSelectedCameraAiWords()">
          💾 Lưu ${selectedCount} từ đã chọn vào kho từ vựng
        </button>
      </div>
    `;
  },

  toggleSingleCameraAiWord(idx) {
    if (!this.cameraAiDetectedWords || !this.cameraAiDetectedWords[idx]) return;
    this.cameraAiDetectedWords[idx].selected = !this.cameraAiDetectedWords[idx].selected;
    this.renderCameraAiDetectedList();
  },

  toggleAllCameraAiWords(selectAll) {
    if (!this.cameraAiDetectedWords) return;
    this.cameraAiDetectedWords.forEach(w => { w.selected = selectAll; });
    this.renderCameraAiDetectedList();
  },

  saveSelectedCameraAiWords() {
    const selected = (this.cameraAiDetectedWords || []).filter(w => w.selected);
    if (selected.length === 0) return;
    const { addedCount, updatedCount } = this.upsertImportedWords(selected);
    this.closeModal();
    this.render();
    this.toast(`📸 Đã lưu ${selected.length} từ vựng từ Camera AI (Mới: ${addedCount}, Cập nhật: ${updatedCount})!`);
  },

  upsertImportedWords(newWordsList) {
    let addedCount = 0;
    let updatedCount = 0;
    let nextId = this.state.words.reduce((max, w) => Math.max(max, w.id || 0), 0) + 1;

    newWordsList.forEach(item => {
      const cleanWord = String(item.word || "").trim();
      const cleanMeaning = String(item.meaning || "").trim();
      if (!cleanWord || !cleanMeaning) return;

      const idx = this.state.words.findIndex(w => w.word.toLowerCase() === cleanWord.toLowerCase());
      const formattedPos = PartOfSpeechHelper.formatDisplay(item.partOfSpeech, cleanWord, cleanMeaning);

      if (idx !== -1) {
        const existing = this.state.words[idx];
        existing.word = cleanWord;
        existing.meaning = cleanMeaning;
        existing.pronunciation = item.pronunciation || existing.pronunciation || "";
        existing.partOfSpeech = formattedPos;
        existing.example = item.example || existing.example || "";
        existing.translation = item.translation || existing.translation || "";
        existing.topic = item.topic || existing.topic || "General";
        existing.level = item.level || existing.level || "Beginner";
        updatedCount++;
      } else {
        this.state.words.push({
          id: nextId++,
          word: cleanWord,
          meaning: cleanMeaning,
          pronunciation: item.pronunciation || "",
          partOfSpeech: formattedPos,
          example: item.example || "",
          translation: item.translation || "",
          topic: item.topic || "General",
          level: item.level || "Beginner",
          isFavorite: false,
          learnedStatus: "NEW",
          spacedRepetitionInterval: 1,
          nextReviewTime: Date.now(),
          easeFactor: 2.5,
          repetitions: 0
        });
        addedCount++;
      }
    });

    this.syncLevelWithMastered();
    this.saveState();
    return { addedCount, updatedCount };
  }
});

// ============================================================================
// TAB 3: GRAMMAR HANDBOOK + 152 IRREGULAR VERBS + AI GRAMMAR CHECKER
// ============================================================================
Object.assign(App, {
  getAllGrammarTopics() {
    const defaults = window.BQ_DEFAULT_GRAMMAR_TOPICS || [];
    const customs = this.state.customGrammarTopics || [];
    return [...customs, ...defaults];
  },

  renderGrammarTab() {
    const sub = this.state.grammarSubTab || "theory";
    return `
      <div class="container-max">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px;flex-wrap:wrap;gap:10px;">
          <div>
            <h1 style="font-size:22px;font-weight:900;">📖 Cẩm Nang Ngữ Pháp & Động Từ Bất Quy Tắc Toàn Diện</h1>
            <div style="font-size:12.5px;color:var(--on-surface-variant);">Lý thuyết chuyên sâu, bài tập trắc nghiệm có giải thích, 152 động từ bất quy tắc và AI kiểm tra câu</div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button class="btn ${sub === "theory" ? "btn-primary" : "btn-tonal"}" onclick="App.setGrammarSubTab('theory')">
              📘 Lý Thuyết & Bài Tập (${this.getAllGrammarTopics().length})
            </button>
            <button class="btn ${sub === "irregular" ? "btn-primary" : "btn-tonal"}" onclick="App.setGrammarSubTab('irregular')">
              🔤 152 Động Từ Bất Quy Tắc
            </button>
            <button class="btn ${sub === "ai_checker" ? "btn-primary" : "btn-tonal"}" onclick="App.setGrammarSubTab('ai_checker')">
              🪄 AI Kiểm Tra & Sửa Lỗi Ngữ Pháp
            </button>
          </div>
        </div>

        ${sub === "theory"
          ? this.renderGrammarTheorySubTab()
          : sub === "irregular"
          ? this.renderIrregularVerbsSubTab()
          : this.renderGrammarAiCheckerSubTab()}
      </div>
    `;
  },

  setGrammarSubTab(sub) {
    this.state.grammarSubTab = sub;
    this.render();
  },

  renderGrammarTheorySubTab() {
    const allTopics = this.getAllGrammarTopics();
    const q = (this.state.grammarSearchQuery || "").trim().toLowerCase();
    const filtered = allTopics.filter(t => {
      const desc = t.description || t.summary || "";
      return (
        !q ||
        (t.title || "").toLowerCase().includes(q) ||
        desc.toLowerCase().includes(q) ||
        (t.formula || "").toLowerCase().includes(q) ||
        (t.signals || "").toLowerCase().includes(q)
      );
    });
    const completedCount = this.state.completedGrammarTopics.length;

    return `
      <div>
        <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;">
          <div style="flex:1;min-width:260px;">
            <input type="text" class="input" placeholder="🔍 Tìm kiếm chủ đề ngữ pháp (VD: Hiện tại đơn, Câu bị động, Mệnh đề quan hệ...)"
              value="${this.escapeHtml(this.state.grammarSearchQuery)}"
              oninput="App.onGrammarSearchInput(this.value)" />
          </div>
          <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;">
            <span class="badge" style="background:var(--primary-container);color:var(--on-primary-container);padding:8px 12px;">
              ✅ Đã hoàn thành: ${completedCount}/${allTopics.length} chuyên đề
            </span>
            <button class="btn btn-primary btn-sm" onclick="App.openCreateCustomGrammarAiModal()">
              ✨ Tạo Chủ Đề Ngữ Pháp Bằng AI
            </button>
          </div>
        </div>

        <div id="grammar-topics-list" class="grid-2">
          ${this.renderGrammarTopicsGridHtml(filtered)}
        </div>
      </div>
    `;
  },

  renderGrammarTopicsGridHtml(filtered) {
    return filtered.map(t => {
      const done = this.state.completedGrammarTopics.includes(t.title);
      const desc = t.description || t.summary || "";
      const secCount = (t.detailedSections || []).length;
      const quizList = t.quiz || t.exercises || [];
      const exCount = quizList.length;
      return `
        <div class="card card-clickable" onclick="App.openGrammarTopicModal('${this.escapeHtml(t.title).replace(/'/g, "\\'")}')" style="display:flex;flex-direction:column;justify-content:space-between;">
          <div>
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
              <span class="badge" style="background:${done ? "var(--success-container)" : "var(--primary-container)"};color:${done ? "var(--success)" : "var(--on-primary-container)"};">
                ${done ? "✅ Đã nắm vững" : `📘 ${this.escapeHtml(t.level || "Chuyên đề Ngữ pháp")}`}
              </span>
              <span style="font-size:11.5px;font-weight:700;color:var(--on-surface-variant);">
                ${secCount > 0 ? `${secCount} phần chuyên sâu • ` : ""}${exCount} câu trắc nghiệm
              </span>
            </div>
            <h3 style="font-size:17px;font-weight:900;color:var(--primary);margin-top:8px;">${this.escapeHtml(t.title)}</h3>
            <p style="font-size:13px;color:var(--on-surface-variant);margin-top:4px;">${this.escapeHtml(desc)}</p>
            <div style="margin-top:10px;padding:10px 12px;border-radius:10px;background:var(--surface-variant);font-family:monospace;font-size:12.5px;font-weight:700;white-space:pre-line;">${this.escapeHtml(t.formula)}</div>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;margin-top:14px;padding-top:10px;border-top:1px solid var(--outline-variant);">
            <span style="font-size:12px;font-weight:800;color:var(--primary);">Xem lý thuyết & làm bài tập ➔</span>
            <button class="btn btn-sm ${done ? "btn-success" : "btn-tonal"}" onclick="event.stopPropagation(); App.toggleGrammarTopicCompleted('${this.escapeHtml(t.title).replace(/'/g, "\\'")}')">
              ${done ? "✓ Đã học" : "Đánh dấu đã học"}
            </button>
          </div>
        </div>
      `;
    }).join("");
  },

  onGrammarSearchInput(val) {
    this.state.grammarSearchQuery = val;
    const grid = document.getElementById("grammar-topics-list");
    if (grid) {
      const allTopics = this.getAllGrammarTopics();
      const q = (val || "").trim().toLowerCase();
      const filtered = allTopics.filter(t => {
        const desc = t.description || t.summary || "";
        return (
          !q ||
          (t.title || "").toLowerCase().includes(q) ||
          desc.toLowerCase().includes(q) ||
          (t.formula || "").toLowerCase().includes(q) ||
          (t.signals || "").toLowerCase().includes(q)
        );
      });
      grid.innerHTML = this.renderGrammarTopicsGridHtml(filtered);
    }
  },

  toggleGrammarTopicCompleted(title) {
    const idx = this.state.completedGrammarTopics.indexOf(title);
    if (idx === -1) {
      this.state.completedGrammarTopics.push(title);
      this.awardXpAndCoins(20, 5);
      SoundEngine.playCorrectHit();
      this.toast(`🎉 Đã hoàn thành chuyên đề "${title}" (+20 XP, +5 Xu)!`);
    } else {
      this.state.completedGrammarTopics.splice(idx, 1);
    }
    this.saveState();
    this.render();
  },

  openGrammarTopicModal(title) {
    const topic = this.getAllGrammarTopics().find(t => t.title === title);
    if (!topic) return;
    this.activeGrammarTopic = topic;
    this.grammarQuizAnswers = {};
    this.renderGrammarTopicModalContent();
  },

  formatGrammarExamplesList(examples) {
    if (!examples) return [];
    if (typeof examples === "string") {
      return examples.split(/\r?\n/).filter(Boolean).map(line => [line, ""]);
    }
    if (Array.isArray(examples)) {
      return examples.map(item => {
        if (Array.isArray(item)) return [item[0] || "", item[1] || ""];
        if (typeof item === "object" && item !== null) return [item.en || item.first || "", item.vi || item.second || ""];
        return [String(item), ""];
      });
    }
    return [];
  },

  renderGrammarTopicModalContent() {
    const t = this.activeGrammarTopic;
    if (!t) return;
    const mc = document.getElementById("modal-container");
    const desc = t.description || t.summary || "";
    const sections = t.detailedSections || [];
    const quizList = t.quiz || t.exercises || [];
    const topExamples = this.formatGrammarExamplesList(t.examples);

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card modal-lg">
          <div class="modal-header">
            <div>
              <span class="badge" style="background:var(--primary);color:#fff;">${this.escapeHtml(t.level || "Chuyên đề Ngữ pháp")}</span>
              <div class="modal-title" style="margin-top:4px;">📘 ${this.escapeHtml(t.title)}</div>
            </div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕ Đóng</button>
          </div>
          <div class="modal-body">
            <!-- Summary & Formula -->
            <div class="card" style="background:var(--primary-container);color:var(--on-primary-container);">
              <div style="font-weight:800;font-size:14px;">📌 Tổng quan: ${this.escapeHtml(desc)}</div>
              <div style="margin-top:8px;padding:10px 12px;background:var(--surface);color:var(--on-surface);border-radius:10px;font-weight:800;white-space:pre-line;font-family:monospace;">${this.escapeHtml(t.formula)}</div>
            </div>

            <!-- Usage & Signals -->
            <div class="grid-2">
              <div class="card">
                <div style="font-weight:900;color:var(--primary);margin-bottom:6px;">🎯 Cách dùng & Quy tắc trọng tâm</div>
                <div style="font-size:13.5px;white-space:pre-line;line-height:1.6;">${this.escapeHtml(t.usage || "")}</div>
                ${t.signals ? `
                  <hr style="border:none;border-top:1px solid var(--outline-variant);margin:10px 0;" />
                  <div style="font-weight:900;color:#D97706;margin-bottom:4px;">🔍 Dấu hiệu nhận biết:</div>
                  <div style="font-size:13px;white-space:pre-line;line-height:1.55;">${this.escapeHtml(t.signals)}</div>
                ` : ""}
              </div>

              <div class="card">
                <div style="font-weight:900;color:var(--success);margin-bottom:6px;">💬 Ví dụ minh họa</div>
                <div style="display:flex;flex-direction:column;gap:8px;">
                  ${topExamples.map(([en, vi]) => `
                    <div style="padding:8px 10px;border-radius:10px;background:var(--surface-variant);display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                      <div>
                        <div style="font-weight:800;font-size:13.5px;color:var(--primary);">• ${this.escapeHtml(en)}</div>
                        ${vi ? `<div style="font-size:12.5px;color:var(--on-surface-variant);margin-top:2px;">➔ ${this.escapeHtml(vi)}</div>` : ""}
                      </div>
                      <button class="btn btn-sm btn-tonal" style="padding:3px 8px;" onclick="App.speak('${this.escapeHtml(en).replace(/'/g, "\\'")}')">🔊</button>
                    </div>
                  `).join("")}
                </div>
              </div>
            </div>

            <!-- Detailed Sections -->
            ${sections.length > 0 ? `
              <div style="font-weight:900;font-size:15px;color:var(--primary);margin:14px 0 10px;">📚 LÝ THUYẾT CHUYÊN SÂU TỪNG PHẦN (${sections.length} PHẦN)</div>
              ${sections.map(sec => {
                const secTitle = sec.title || sec.heading || "";
                const secContent = sec.content || sec.subtitle || "";
                const secFormula = sec.formula || sec.formulaBox || "";
                const secExamples = this.formatGrammarExamplesList(sec.examples);
                return `
                  <div class="card" style="border-left:5px solid var(--primary);">
                    <div style="font-size:15.5px;font-weight:900;color:var(--primary);">${this.escapeHtml(secTitle)}</div>
                    ${secFormula ? `<div style="margin-top:8px;padding:10px 12px;background:var(--surface-variant);border-radius:10px;font-weight:800;font-size:13px;white-space:pre-line;font-family:monospace;">${this.escapeHtml(secFormula)}</div>` : ""}
                    ${secContent ? `<div style="font-size:13.5px;margin-top:8px;white-space:pre-line;line-height:1.65;">${this.escapeHtml(secContent)}</div>` : ""}
                    ${(sec.bulletPoints || []).length > 0 ? `
                      <ul style="margin:8px 0 0 18px;font-size:13.5px;line-height:1.6;">
                        ${sec.bulletPoints.map(bp => `<li>${this.escapeHtml(bp)}</li>`).join("")}
                      </ul>
                    ` : ""}
                    ${secExamples.length > 0 ? `
                      <div style="margin-top:10px;padding:10px 12px;background:var(--tertiary-container);color:var(--on-tertiary-container);border-radius:10px;font-size:13px;">
                        <div style="font-weight:800;margin-bottom:6px;">💡 Ví dụ thực tế:</div>
                        ${secExamples.map(([en, vi]) => `
                          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:5px;">
                            <div>• <strong>${this.escapeHtml(en)}</strong> ${vi ? `<span style="opacity:0.9;">(${this.escapeHtml(vi)})</span>` : ""}</div>
                            <button class="btn btn-sm btn-tonal" style="padding:2px 7px;" onclick="App.speak('${this.escapeHtml(en).replace(/'/g, "\\'")}')">🔊</button>
                          </div>
                        `).join("")}
                      </div>
                    ` : ""}
                  </div>
                `;
              }).join("")}
            ` : ""}

            <!-- Exercises / Quiz -->
            ${quizList.length > 0 ? `
              <div style="font-weight:900;font-size:15px;color:var(--primary);margin:16px 0 10px;">📝 BÀI TẬP TRẮC NGHIỆM THỰC HÀNH (${quizList.length} CÂU)</div>
              ${quizList.map((ex, idx) => {
                const chosenIdx = this.grammarQuizAnswers[idx];
                const options = ex.options || [];
                const correctIdx = typeof ex.correctAnswerIndex === "number"
                  ? ex.correctAnswerIndex
                  : options.indexOf(ex.correctAnswer);
                const correctText = options[correctIdx] || ex.correctAnswer || "";

                return `
                  <div class="card">
                    <div style="font-weight:800;font-size:14px;margin-bottom:10px;">Câu ${idx + 1}: ${this.escapeHtml(ex.question)}</div>
                    <div class="grid-2" style="gap:8px;">
                      ${options.map((opt, oIdx) => {
                        let cls = "btn-tonal";
                        if (chosenIdx !== undefined) {
                          if (oIdx === correctIdx) cls = "btn-success";
                          else if (oIdx === chosenIdx) cls = "btn-danger";
                        }
                        return `
                          <button class="btn ${cls}" style="justify-content:flex-start;text-align:left;"
                            onclick="App.answerGrammarExercise(${idx}, ${oIdx})">
                            ${this.escapeHtml(opt)}
                          </button>
                        `;
                      }).join("")}
                    </div>
                    ${chosenIdx !== undefined ? `
                      <div style="margin-top:10px;padding:10px 12px;border-radius:10px;background:var(--surface-variant);font-size:13px;">
                        <div style="font-weight:900;color:${chosenIdx === correctIdx ? "var(--success)" : "var(--error)"};">
                          ${chosenIdx === correctIdx ? "✅ Chính xác! (+5 XP, +1 Xu)" : `❌ Chưa đúng! Đáp án đúng là: ${this.escapeHtml(correctText)}`}
                        </div>
                        <div style="margin-top:4px;">💡 <strong>Giải thích:</strong> ${this.escapeHtml(ex.explanation || "")}</div>
                      </div>
                    ` : ""}
                  </div>
                `;
              }).join("")}
            ` : ""}
          </div>
          <div class="modal-footer">
            <button class="btn btn-primary" onclick="App.toggleGrammarTopicCompleted('${this.escapeHtml(t.title).replace(/'/g, "\\'")}'); App.closeModal();">
              ✅ Hoàn Thành Chuyên Đề & Đóng
            </button>
          </div>
        </div>
      </div>
    `;
  },

  answerGrammarExercise(idx, chosenOptionIndex) {
    if (!this.activeGrammarTopic) return;
    const quizList = this.activeGrammarTopic.quiz || this.activeGrammarTopic.exercises || [];
    const ex = quizList[idx];
    if (!ex) return;
    const options = ex.options || [];
    const correctIdx = typeof ex.correctAnswerIndex === "number"
      ? ex.correctAnswerIndex
      : options.indexOf(ex.correctAnswer);

    this.grammarQuizAnswers[idx] = chosenOptionIndex;
    if (chosenOptionIndex === correctIdx) {
      SoundEngine.playCorrectHit();
      this.awardXpAndCoins(5, 1);
    } else {
      SoundEngine.playWrongAnswer();
    }
    this.renderGrammarTopicModalContent();
  },

  openCreateCustomGrammarAiModal() {
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">✨ Tạo Chuyên Đề Ngữ Pháp Mới Bằng AI</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:13px;color:var(--on-surface-variant);margin-bottom:12px;">
              Nhập bất kỳ chủ điểm ngữ pháp nào bạn muốn học sâu (VD: Đảo ngữ Inversion, Câu giả định Subjunctive, Phân từ hiện tại...), AI sẽ biên soạn bài giảng kèm bài tập trắc nghiệm!
            </p>
            <label class="field-label">Tên chuyên đề ngữ pháp (*)</label>
            <input type="text" id="custom-grammar-input" class="input" placeholder="VD: Đảo ngữ (Inversion), Mệnh đề phân từ, Wish / If only..." />
            <div id="custom-grammar-status" style="margin-top:12px;font-size:13px;color:var(--primary);font-weight:700;"></div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" id="btn-custom-grammar" onclick="App.submitCreateCustomGrammarAi()">✨ Biên Soạn Ngay</button>
          </div>
        </div>
      </div>
    `;
  },

  async submitCreateCustomGrammarAi() {
    const name = (document.getElementById("custom-grammar-input")?.value || "").trim();
    if (!name) {
      this.toast("⚠️ Vui lòng nhập tên chuyên đề ngữ pháp!");
      return;
    }
    const btn = document.getElementById("btn-custom-grammar");
    const st = document.getElementById("custom-grammar-status");
    if (btn) btn.disabled = true;
    if (st) st.textContent = "⏳ AI đang biên soạn bài giảng và bài tập trắc nghiệm...";

    const prompt = `Biên soạn 1 chuyên đề ngữ pháp tiếng Anh chi tiết bằng tiếng Việt về: "${name}".
Trả về DUY NHẤT 1 đối tượng JSON hợp lệ (không markdown):
{"title":"${name}","description":"Tóm tắt ngắn gọn","level":"Intermediate","formula":"Công thức cấu trúc","usage":"Cách dùng chi tiết","signals":"Dấu hiệu nhận biết","examples":[["English example 1","Dịch nghĩa 1"],["English example 2","Dịch nghĩa 2"]],"quiz":[{"question":"Câu hỏi trắc nghiệm có chỗ trống ___","options":["A","B","C","D"],"correctAnswerIndex":0,"explanation":"Giải thích ngắn gọn bằng tiếng Việt"}]}`;

    const res = await GeminiService.callGenerateContent(this.state.userGeminiApiKey, [{ role: "user", parts: [{ text: prompt }] }], null, true);
    if (res === "API_KEY_MISSING") {
      if (st) st.textContent = "⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️)!";
      if (btn) btn.disabled = false;
      return;
    }
    if (res.startsWith("ERROR:")) {
      if (st) st.textContent = "⚠️ " + res;
      if (btn) btn.disabled = false;
      return;
    }
    try {
      const obj = JSON.parse(res.replace(/```json|```/g, "").trim());
      if (obj && obj.title) {
        this.state.customGrammarTopics.unshift(obj);
        this.saveState();
        this.closeModal();
        this.render();
        this.openGrammarTopicModal(obj.title);
        this.toast(`🎉 Đã tạo chuyên đề ngữ pháp "${obj.title}"!`);
      }
    } catch (e) {
      if (st) st.textContent = "⚠️ Không phân tích được phản hồi AI. Hãy thử lại!";
      if (btn) btn.disabled = false;
    }
  },

  // --- SUB-TAB 2: 152 IRREGULAR VERBS TABLE (100% Parity with IrregularVerbsContent.kt) ---
  getFilteredIrregularVerbs() {
    const verbs = window.BQ_IRREGULAR_VERBS || [];
    const q = (this.state.verbSearchQuery || "").trim().toLowerCase();
    const scope = this.state.verbSearchScope || "ALL";
    const group = this.state.verbSelectedGroup || "ALL";
    const subGroup = this.state.verbSelectedSubGroup || "ALL";
    const bookmarkedOnly = this.state.verbBookmarkedOnly;

    return verbs.filter(v => {
      if (group !== "ALL" && v.group !== group) return false;
      if (group === "GROUP_5" && subGroup !== "ALL") {
        if (!(v.ruleTip || "").toLowerCase().includes(subGroup.toLowerCase())) return false;
      }
      if (bookmarkedOnly && !this.state.verbBookmarks.includes(v.id)) return false;
      if (!q) return true;
      if (scope === "V1") return (v.v1 || "").toLowerCase().includes(q);
      if (scope === "V2") return (v.v2 || "").toLowerCase().includes(q);
      if (scope === "V3") return (v.v3 || "").toLowerCase().includes(q);
      if (scope === "MEANING") return (v.meaning || "").toLowerCase().includes(q);
      return (
        (v.v1 || "").toLowerCase().includes(q) ||
        (v.v2 || "").toLowerCase().includes(q) ||
        (v.v3 || "").toLowerCase().includes(q) ||
        (v.meaning || "").toLowerCase().includes(q) ||
        (v.ruleTip || "").toLowerCase().includes(q)
      );
    });
  },

  renderIrregularVerbsSubTab() {
    const rawGroups = window.BQ_IRREGULAR_GROUPS || [];
    const allVerbs = window.BQ_IRREGULAR_VERBS || [];
    const filtered = this.getFilteredIrregularVerbs();
    const total = allVerbs.length;
    const currentGroupObj = rawGroups.find(g => g.id === this.state.verbSelectedGroup);
    const group5SubPatterns = [
      ["ALL", "Tất cả nhóm 5"],
      ["Mẫu i ➔ a ➔ u", "🎵 i ➔ a ➔ u (sing-sang-sung)"],
      ["Mẫu ear ➔ ore ➔ orn", "🐻 ear ➔ ore ➔ orn (wear-wore-worn)"],
      ["Mẫu ew ➔ own", "🌬️ ew ➔ own (blow-blew-blown)"],
      ["Biến đổi đặc biệt", "⚡ Đặc biệt (go-went-gone)"]
    ];

    return `
      <div>
        <!-- Header Banner Card -->
        <div class="card" style="background:linear-gradient(135deg, #0D47A1, #1976D2);color:#fff;padding:16px 20px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
            <div>
              <div style="font-size:18px;font-weight:900;">🔤 Bảng ${total} Động Từ Bất Quy Tắc Toàn Diện</div>
              <div style="font-size:12.5px;opacity:0.9;margin-top:2px;">Phân nhóm theo quy tắc ghi nhớ siêu tốc • Phát âm V1-V2-V3 chuẩn bản xứ</div>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button class="btn btn-sm" style="background:${this.state.verbHideV2V3 ? "#FF6F00" : "rgba(255,255,255,0.2)"};color:#fff;" onclick="App.toggleVerbHideV2V3()">
                ${this.state.verbHideV2V3 ? "🙈 Đang ẩn V2/V3 (Chế độ tự kiểm tra)" : "👁️ Ẩn V2/V3 để tự kiểm tra"}
              </button>
              <button class="btn btn-sm" style="background:${this.state.verbBookmarkedOnly ? "#F59E0B" : "rgba(255,255,255,0.2)"};color:#fff;" onclick="App.toggleVerbBookmarkFilter()">
                ⭐ Từ đánh dấu (${this.state.verbBookmarks.length})
              </button>
              <span class="badge" style="background:rgba(255,255,255,0.2);color:#fff;padding:6px 10px;">
                Hiển thị: ${filtered.length}/${total} từ
              </span>
            </div>
          </div>
        </div>

        <!-- Filter & Search Card -->
        <div class="card">
          <div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap;margin-bottom:10px;">
            <input type="text" class="input" style="flex:1;min-width:240px;"
              placeholder="🔍 Tìm động từ V1, V2, V3 hoặc nghĩa tiếng Việt (VD: go, went, gone, đi, viết...)"
              value="${this.escapeHtml(this.state.verbSearchQuery)}"
              oninput="App.onVerbSearchInput(this.value)" />
            ${this.state.verbSearchQuery ? `<button class="btn btn-sm btn-tonal" onclick="App.onVerbSearchInput('')">✕ Xóa</button>` : ""}
          </div>

          <!-- Search Scopes -->
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
            <span style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);">PHẠM VI TÌM:</span>
            ${[
              ["ALL", "🔍 Tất cả (V1/V2/V3/Nghĩa)"],
              ["V1", "V1 (Nguyên thể)"],
              ["V2", "V2 (Quá khứ)"],
              ["V3", "V3 (Phân từ)"],
              ["MEANING", "🇻🇳 Nghĩa tiếng Việt"]
            ].map(([sc, label]) => `
              <button class="chip ${this.state.verbSearchScope === sc ? "active" : ""}" onclick="App.setVerbScope('${sc}')">${label}</button>
            `).join("")}
          </div>

          <!-- Group Chips -->
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
            <span style="font-size:11.5px;font-weight:800;color:var(--on-surface-variant);">NHÓM QUY TẮC GHI NHỚ:</span>
            <button class="chip ${this.state.verbSelectedGroup === "ALL" ? "active" : ""}" onclick="App.setVerbGroup('ALL')">
              📚 Tất cả (${total})
            </button>
            ${rawGroups.map(g => {
              const count = allVerbs.filter(v => v.group === g.id).length;
              const label = g.shortName || g.shortLabel || g.title;
              return `
                <button class="chip ${this.state.verbSelectedGroup === g.id ? "active" : ""}" onclick="App.setVerbGroup('${g.id}')">
                  ${this.escapeHtml(label)} (${count})
                </button>
              `;
            }).join("")}
          </div>

          <!-- Group 5 Sub-group Filter Chips -->
          ${this.state.verbSelectedGroup === "GROUP_5" ? `
            <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-top:10px;padding-top:10px;border-top:1px dashed var(--outline-variant);">
              <span style="font-size:11.5px;font-weight:800;color:var(--primary);">LỌC MẪU NHÓM 5:</span>
              ${group5SubPatterns.map(([key, label]) => `
                <button class="chip ${(this.state.verbSelectedSubGroup || "ALL") === key ? "active" : ""}"
                  onclick="App.setVerbSubGroup('${key}')">
                  ${this.escapeHtml(label)}
                </button>
              `).join("")}
            </div>
          ` : ""}

          <!-- Selected Group Memory Tip Banner -->
          ${currentGroupObj ? `
            <div style="margin-top:12px;padding:12px 16px;border-radius:12px;background:var(--primary-container);color:var(--on-primary-container);display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;">
              <div style="flex:1;">
                <div style="font-weight:900;font-size:14.5px;">${this.escapeHtml(currentGroupObj.title)}</div>
                <div style="font-size:12.5px;margin-top:2px;">${this.escapeHtml(currentGroupObj.description || currentGroupObj.subtitle || "")}</div>
              </div>
              <button class="btn btn-sm btn-primary" onclick="App.openIrregularGroupTipModal('${currentGroupObj.id}')">
                💡 Xem mẹo học nhanh
              </button>
            </div>
          ` : ""}
        </div>

        <!-- Verbs Table -->
        <div class="table-container" id="irregular-verbs-table-wrap">
          ${this.renderIrregularVerbsTableHtml(filtered)}
        </div>
      </div>
    `;
  },

  openIrregularGroupTipModal(groupId) {
    const g = (window.BQ_IRREGULAR_GROUPS || []).find(x => x.id === groupId);
    if (!g) return;
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">${this.escapeHtml(g.title)}</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <div style="font-weight:800;color:var(--primary);margin-bottom:8px;">${this.escapeHtml(g.description || "")}</div>
            <div class="card" style="background:#FFF8E1;color:#4E342E;border-color:#FFE082;margin-bottom:0;white-space:pre-line;line-height:1.6;">
              ${this.escapeHtml(g.memoryTip || "")}
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-primary" onclick="App.closeModal()">Đã hiểu 👍</button>
          </div>
        </div>
      </div>
    `;
  },

  renderIrregularVerbsTableHtml(filtered) {
    if (filtered.length === 0) {
      return `<div style="padding:32px;text-align:center;color:var(--on-surface-variant);font-weight:700;">Không tìm thấy động từ bất quy tắc nào khớp bộ lọc.</div>`;
    }
    const hide = this.state.verbHideV2V3;
    return `
      <table class="data-table">
        <thead>
          <tr>
            <th style="width:46px;">#</th>
            <th>Nguyên thể (V1)</th>
            <th>Quá khứ đơn (V2)</th>
            <th>Quá khứ phân từ (V3)</th>
            <th>Nghĩa tiếng Việt & Quy tắc</th>
            <th style="width:120px;text-align:center;">Thao tác</th>
          </tr>
        </thead>
        <tbody>
          ${filtered.map(v => {
            const starred = this.state.verbBookmarks.includes(v.id);
            const expanded = this.state.expandedVerbId === v.id;
            const ipa1 = v.v1Pronunciation || v.ipaV1 || "";
            const ipa2 = v.v2Pronunciation || v.ipaV2 || "";
            const ipa3 = v.v3Pronunciation || v.ipaV3 || "";
            const exSentence = v.exampleSentence || v.exampleV1 || "";
            const exEnglishOnly = exSentence.split("(")[0].trim();

            return `
              <tr style="cursor:pointer;" onclick="App.toggleExpandVerb(${v.id})">
                <td style="font-weight:700;color:var(--on-surface-variant);">${v.id}</td>
                <td>
                  <div class="verb-v1">${this.escapeHtml(v.v1)}</div>
                  <div style="font-size:11.5px;color:var(--on-surface-variant);">${this.escapeHtml(ipa1)}</div>
                </td>
                <td>
                  ${hide && !expanded ? `<span class="badge" style="background:var(--surface-variant);">🙈 Nhấp để hiện</span>` : `
                    <div class="verb-v2">${this.escapeHtml(v.v2)}</div>
                    <div style="font-size:11.5px;color:var(--on-surface-variant);">${this.escapeHtml(ipa2)}</div>
                  `}
                </td>
                <td>
                  ${hide && !expanded ? `<span class="badge" style="background:var(--surface-variant);">🙈 Nhấp để hiện</span>` : `
                    <div class="verb-v3">${this.escapeHtml(v.v3)}</div>
                    <div style="font-size:11.5px;color:var(--on-surface-variant);">${this.escapeHtml(ipa3)}</div>
                  `}
                </td>
                <td>
                  <div style="font-weight:800;">${this.escapeHtml(v.meaning)}</div>
                  <div style="font-size:11px;color:var(--primary);font-weight:700;">💡 ${this.escapeHtml(v.ruleTip)}</div>
                </td>
                <td style="text-align:center;" onclick="event.stopPropagation()">
                  <button class="btn btn-tonal btn-sm" title="Nghe phát âm 3 dạng V1 - V2 - V3" onclick="App.speak('${this.escapeHtml(`${v.v1}, ${v.v2.split("/")[0]}, ${v.v3.split("/")[0]}`).replace(/'/g, "\\'")}')">🔊</button>
                  <button class="btn btn-sm ${starred ? "btn-primary" : "btn-tonal"}" title="Đánh dấu động từ cần nhớ" onclick="App.toggleVerbBookmark(${v.id})">${starred ? "⭐" : "☆"}</button>
                </td>
              </tr>
              ${expanded ? `
                <tr style="background:var(--surface-variant);">
                  <td colspan="6" style="padding:14px 18px;">
                    <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-bottom:10px;">
                      <div class="card" style="margin-bottom:0;padding:10px 12px;display:flex;justify-content:space-between;align-items:center;">
                        <div>
                          <div style="font-size:11px;font-weight:800;color:var(--primary);">V1 - Nguyên thể</div>
                          <div style="font-size:16px;font-weight:900;">${this.escapeHtml(v.v1)}</div>
                          <div style="font-size:12px;color:var(--on-surface-variant);">${this.escapeHtml(ipa1)}</div>
                        </div>
                        <button class="btn btn-sm btn-tonal" onclick="App.speak('${this.escapeHtml(v.v1).replace(/'/g, "\\'")}')">🔊</button>
                      </div>
                      <div class="card" style="margin-bottom:0;padding:10px 12px;display:flex;justify-content:space-between;align-items:center;">
                        <div>
                          <div style="font-size:11px;font-weight:800;color:#EF6C00;">V2 - Quá khứ đơn</div>
                          <div style="font-size:16px;font-weight:900;color:#EF6C00;">${this.escapeHtml(v.v2)}</div>
                          <div style="font-size:12px;color:var(--on-surface-variant);">${this.escapeHtml(ipa2)}</div>
                        </div>
                        <button class="btn btn-sm btn-tonal" onclick="App.speak('${this.escapeHtml(v.v2.split("/")[0]).replace(/'/g, "\\'")}')">🔊</button>
                      </div>
                      <div class="card" style="margin-bottom:0;padding:10px 12px;display:flex;justify-content:space-between;align-items:center;">
                        <div>
                          <div style="font-size:11px;font-weight:800;color:#2E7D32;">V3 - Quá khứ phân từ</div>
                          <div style="font-size:16px;font-weight:900;color:#2E7D32;">${this.escapeHtml(v.v3)}</div>
                          <div style="font-size:12px;color:var(--on-surface-variant);">${this.escapeHtml(ipa3)}</div>
                        </div>
                        <button class="btn btn-sm btn-tonal" onclick="App.speak('${this.escapeHtml(v.v3.split("/")[0]).replace(/'/g, "\\'")}')">🔊</button>
                      </div>
                    </div>
                    <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
                      <div>
                        <span class="badge" style="background:var(--primary);color:#fff;margin-right:8px;">💡 Mẹo nhớ: ${this.escapeHtml(v.ruleTip)}</span>
                        ${exSentence ? `<span style="font-size:13.5px;font-weight:700;">📝 Ví dụ: ${this.escapeHtml(exSentence)}</span>` : ""}
                      </div>
                      ${exEnglishOnly ? `
                        <button class="btn btn-sm btn-primary" onclick="App.speak('${this.escapeHtml(exEnglishOnly).replace(/'/g, "\\'")}')">🔊 Nghe câu ví dụ</button>
                      ` : ""}
                    </div>
                  </td>
                </tr>
              ` : ""}
            `;
          }).join("")}
        </tbody>
      </table>
    `;
  },

  onVerbSearchInput(val) {
    this.state.verbSearchQuery = val;
    const wrap = document.getElementById("irregular-verbs-table-wrap");
    if (wrap) {
      wrap.innerHTML = this.renderIrregularVerbsTableHtml(this.getFilteredIrregularVerbs());
    } else {
      this.render();
    }
  },

  setVerbScope(sc) {
    this.state.verbSearchScope = sc;
    this.render();
  },

  setVerbGroup(gr) {
    this.state.verbSelectedGroup = gr;
    this.state.verbSelectedSubGroup = "ALL";
    this.render();
  },

  setVerbSubGroup(sub) {
    this.state.verbSelectedSubGroup = sub;
    this.render();
  },

  toggleVerbBookmarkFilter() {
    this.state.verbBookmarkedOnly = !this.state.verbBookmarkedOnly;
    this.render();
  },

  toggleVerbHideV2V3() {
    this.state.verbHideV2V3 = !this.state.verbHideV2V3;
    this.render();
  },

  toggleExpandVerb(id) {
    this.state.expandedVerbId = this.state.expandedVerbId === id ? null : id;
    const wrap = document.getElementById("irregular-verbs-table-wrap");
    if (wrap) {
      wrap.innerHTML = this.renderIrregularVerbsTableHtml(this.getFilteredIrregularVerbs());
    }
  },

  toggleVerbBookmark(id) {
    const idx = this.state.verbBookmarks.indexOf(id);
    if (idx === -1) this.state.verbBookmarks.push(id);
    else this.state.verbBookmarks.splice(idx, 1);
    this.saveState();
    this.render();
  },

  // --- SUB-TAB 3: AI GRAMMAR CHECKER ---
  renderGrammarAiCheckerSubTab() {
    return `
      <div class="card">
        <h3 style="font-size:17px;font-weight:900;color:var(--primary);">🪄 Kiểm Tra & Sửa Lỗi Ngữ Pháp Bằng AI</h3>
        <p style="font-size:13px;color:var(--on-surface-variant);margin:4px 0 12px;">
          Nhập câu hoặc đoạn văn tiếng Anh của bạn vào bên dưới. AI sẽ phát hiện lỗi ngữ pháp, giải thích nguyên nhân và gợi ý câu viết tự nhiên chuẩn bản xứ!
        </p>
        <textarea id="grammar-check-textarea" class="textarea" placeholder="VD: Yesterday I go to school with my friend and we has a great time..."
          oninput="App.state.grammarCheckInput = this.value">${this.escapeHtml(this.state.grammarCheckInput)}</textarea>
        <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:12px;">
          <button class="btn btn-tonal" onclick="App.state.grammarCheckInput=''; App.state.grammarCheckResult=''; App.render();">Xóa trắng</button>
          <button class="btn btn-primary" ${this.state.isGrammarChecking ? "disabled" : ""} onclick="App.runAiGrammarCheck()">
            ${this.state.isGrammarChecking ? "⏳ Đang phân tích..." : "🔍 Kiểm Tra Ngữ Pháp Ngay"}
          </button>
        </div>

        ${this.state.grammarCheckResult ? `
          <div class="card" style="margin-top:16px;background:var(--surface-variant);white-space:pre-line;font-size:14px;line-height:1.6;">
            <div style="font-weight:900;color:var(--primary);margin-bottom:6px;">📋 KẾT QUẢ PHÂN TÍCH TỪ AI:</div>
            ${this.escapeHtml(this.state.grammarCheckResult)}
          </div>
        ` : ""}
      </div>
    `;
  },

  async runAiGrammarCheck() {
    const sentence = (this.state.grammarCheckInput || "").trim();
    if (!sentence) {
      this.toast("⚠️ Vui lòng nhập câu tiếng Anh cần kiểm tra!");
      return;
    }
    this.state.isGrammarChecking = true;
    this.render();

    const prompt = `Kiểm tra ngữ pháp cho câu tiếng Anh sau và trả lời ngắn gọn, súc tích bằng tiếng Việt:
"${sentence}"
- Câu đã sửa chuẩn: ...
- Giải thích lỗi (nếu có): ...
- Gợi ý cách diễn đạt tự nhiên hơn: ...`;

    const res = await GeminiService.callGenerateContent(this.state.userGeminiApiKey, [{ role: "user", parts: [{ text: prompt }] }]);
    this.state.isGrammarChecking = false;
    if (res === "API_KEY_MISSING") {
      this.state.grammarCheckResult = "⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️) để sử dụng tính năng kiểm tra ngữ pháp AI!";
    } else {
      this.state.grammarCheckResult = res;
    }
    this.render();
  }
});


// ============================================================================
// TAB 4: 12 VOCABULARY GAMES + 1vs1 DUEL ARENA (BOT & ONLINE NTFY.SH)
// ============================================================================
Object.assign(App, {
  shuffleArray(arr) {
    const a = [...arr];
    for (let i = a.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [a[i], a[j]] = [a[j], a[i]];
    }
    return a;
  },

  backToGameMenu() {
    if (this.state.gameTimerId) {
      clearInterval(this.state.gameTimerId);
      this.state.gameTimerId = null;
    }
    this.state.gameState = "MENU";
  },

  renderGamesTab() {
    const gs = this.state.gameState || "MENU";
    if (gs === "DUEL_1V1") {
      return this.renderDuel1v1Screen();
    }
    if (gs === "MENU") {
      return this.renderGamesMenu();
    }
    if (gs === "GAME_OVER") {
      return this.renderGameOverScreen();
    }
    return `
      <div class="container-max">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
          <button class="btn btn-tonal btn-sm" onclick="App.backToGameMenu(); App.render();">⬅ Quay lại Menu Game</button>
          <div style="display:flex;gap:12px;align-items:center;">
            ${this.state.gameTimeLeft > 0 ? `<span class="badge" style="background:var(--error-container);color:var(--error);font-size:14px;padding:6px 12px;">⏱️ ${this.state.gameTimeLeft}s</span>` : ""}
            <span class="badge" style="background:var(--primary);color:#fff;font-size:14px;padding:6px 14px;">🏆 Điểm: ${this.state.gameScore}</span>
          </div>
        </div>
        ${this.renderActiveSingleGame(gs)}
      </div>
    `;
  },

  renderGamesMenu() {
    const games = [
      {
        num: "01",
        id: "PAIRING",
        icon: "🧩",
        title: "1. Ghép Cặp Từ - Nghĩa",
        subtitle: "Word Pairing • Luyện Phản Xạ",
        desc: "Nối nhanh thẻ từ tiếng Anh với thẻ nghĩa tiếng Việt tương ứng trên bàn cờ để xóa sạch các cặp thẻ.",
        badge: "+25 XP • +5 Xu",
        accent: "#1565C0",
        accentBg: "rgba(21, 101, 192, 0.12)",
        accentBorder: "rgba(21, 101, 192, 0.3)"
      },
      {
        num: "02",
        id: "MULTIPLE_CHOICE",
        icon: "✅",
        title: "2. Trắc Nghiệm 4 Đáp Án",
        subtitle: "Multiple Choice • Nhớ Nghĩa Nhanh",
        desc: "Vượt qua chuỗi 5 câu hỏi trắc nghiệm 4 lựa chọn giúp kiểm tra độ chính xác khi nhận diện nghĩa từ vựng.",
        badge: "+10 XP/câu",
        accent: "#16A34A",
        accentBg: "rgba(22, 163, 74, 0.12)",
        accentBorder: "rgba(22, 163, 74, 0.3)"
      },
      {
        num: "03",
        id: "LISTENING",
        icon: "🎧",
        title: "3. Luyện Nghe Chọn Nghĩa",
        subtitle: "Listening Quiz • Nghe Phát Âm",
        desc: "Nghe phát âm tiếng Anh chuẩn bản xứ (không nhìn mặt chữ) và chọn đúng nghĩa tiếng Việt tương ứng.",
        badge: "LUYỆN NGHE • +10 XP",
        accent: "#0891B2",
        accentBg: "rgba(8, 145, 178, 0.12)",
        accentBorder: "rgba(8, 145, 178, 0.3)"
      },
      {
        num: "04",
        id: "FILL_BLANKS",
        icon: "✍️",
        title: "4. Điền Chữ Cái Còn Thiếu",
        subtitle: "Fill in the Blanks • Luyện Chính Tả",
        desc: "Nhìn nghĩa tiếng Việt cùng chữ cái đầu/cuối gợi ý để gõ lại từ tiếng Anh hoàn chỉnh chuẩn chính tả.",
        badge: "+15 XP • +3 Xu",
        accent: "#EA580C",
        accentBg: "rgba(234, 88, 12, 0.12)",
        accentBorder: "rgba(234, 88, 12, 0.3)"
      },
      {
        num: "05",
        id: "WORD_SCRAMBLE",
        icon: "🔀",
        title: "5. Giải Mã Từ Xáo Trộn",
        subtitle: "Word Scramble • Sắp Xếp Chữ Cái",
        desc: "Quan sát các chữ cái bị đảo vị trí ngẫu nhiên và sắp xếp lại thành từ vựng tiếng Anh chính xác.",
        badge: "+15 XP • +3 Xu",
        accent: "#7C3AED",
        accentBg: "rgba(124, 58, 237, 0.12)",
        accentBorder: "rgba(124, 58, 237, 0.3)"
      },
      {
        num: "06",
        id: "SPEED_QUIZ",
        icon: "⚡",
        title: "6. Đấu Trường Tốc Độ 30 Giây",
        subtitle: "30s Speed Blitz • Phản Xạ Cực Nhanh",
        desc: "Chạy đua với đồng hồ đếm ngược 30 giây: trả lời đúng càng nhiều câu hỏi liên tiếp càng ghi điểm kỷ lục!",
        badge: "30 GIÂY • KỶ LỤC",
        accent: "#D97706",
        accentBg: "rgba(217, 119, 6, 0.12)",
        accentBorder: "rgba(217, 119, 6, 0.3)"
      },
      {
        num: "07",
        id: "MEMORY",
        icon: "🃏",
        title: "7. Lật Thẻ Luyện Trí Nhớ",
        subtitle: "Memory Flip Cards • Ghi Nhớ Vị Trí",
        desc: "Lật mở từng cặp thẻ úp trên bàn cờ để tìm đúng đôi thẻ Từ tiếng Anh và Nghĩa tiếng Việt trùng khớp.",
        badge: "+30 XP • +6 Xu",
        accent: "#DB2777",
        accentBg: "rgba(219, 39, 119, 0.12)",
        accentBorder: "rgba(219, 39, 119, 0.3)"
      },
      {
        num: "08",
        id: "HANGMAN",
        icon: "🎯",
        title: "8. Đoán Chữ Bí Ẩn (Hangman)",
        subtitle: "Hangman Word Guess • Giải Cứu Từ",
        desc: "Chọn từng chữ cái A–Z để mở khóa từ tiếng Anh bí ẩn dựa trên gợi ý nghĩa trước khi hết 6 lượt đoán sai.",
        badge: "+20 XP • +5 Xu",
        accent: "#DC2626",
        accentBg: "rgba(220, 38, 38, 0.12)",
        accentBorder: "rgba(220, 38, 38, 0.3)"
      },
      {
        num: "09",
        id: "QUIZ_CHALLENGE",
        icon: "🏅",
        title: "9. Đấu Trí 20 Câu Liên Hoàn",
        subtitle: "20-Question Challenge • Tổng Hợp",
        desc: "Bài thi thử thách 20 câu hỏi liên hoàn giúp kiểm tra toàn diện mức độ thuộc từ trong kho từ vựng của bạn.",
        badge: "20 CÂU • TỔNG DUYỆT",
        accent: "#0D9488",
        accentBg: "rgba(13, 148, 136, 0.12)",
        accentBorder: "rgba(13, 148, 136, 0.3)"
      },
      {
        num: "10",
        id: "RACE",
        icon: "🏎️",
        title: "10. Đường Đua Từ Vựng",
        subtitle: "Vocabulary Speed Race • 15 Chặng",
        desc: "Vượt qua 15 chặng đường đua tốc độ cao (giới hạn 15 giây mỗi chặng) để cán đích giành cúp vô địch!",
        badge: "15 CHẶNG • 15s/CÂU",
        accent: "#2563EB",
        accentBg: "rgba(37, 99, 235, 0.12)",
        accentBorder: "rgba(37, 99, 235, 0.3)"
      },
      {
        num: "11",
        id: "PRONUNCIATION",
        icon: "🎙️",
        title: "11. Luyện Phát Âm Chuẩn AI",
        subtitle: "AI Pronunciation Check • Luyện Nói",
        desc: "Đọc to từ tiếng Anh vào Micro để hệ thống nhận diện giọng nói AI chấm điểm độ chuẩn xác phát âm (%).",
        badge: "AI VOICE • +20 XP",
        accent: "#4F46E5",
        accentBg: "rgba(79, 70, 229, 0.12)",
        accentBorder: "rgba(79, 70, 229, 0.3)"
      },
      {
        num: "12",
        id: "DUEL_1V1",
        icon: "⚔️",
        title: "12. Đấu Trường 1vs1 Đối Kháng",
        subtitle: "1vs1 PvP & AI Arena • Đa Kết Nối",
        desc: "So tài đối kháng trực tiếp 2 máy qua Internet (Mã phòng), Wi-Fi Hotspot (LAN), Bluetooth hoặc đấu Bot AI 4 cấp độ!",
        badge: "HOT • 5 CHẾ ĐỘ ĐẤU",
        accent: "#E11D48",
        accentBg: "rgba(225, 29, 72, 0.12)",
        accentBorder: "rgba(225, 29, 72, 0.35)"
      }
    ];

    return `
      <div class="container-max">
        <!-- Top Page Header -->
        <div style="display:flex;justify-content:space-between;align-items:flex-end;flex-wrap:wrap;gap:12px;margin-bottom:18px;">
          <div>
            <div style="font-size:12px;font-weight:900;color:var(--primary);letter-spacing:1.2px;text-transform:uppercase;">TRUNG TÂM LUYỆN TẬP & THI ĐẤU TỪ VỰNG</div>
            <h1 style="font-size:24px;font-weight:900;margin-top:3px;">🎮 12 Trò Chơi Từ Vựng Trí Tuệ & Đấu Trường 1vs1</h1>
            <div style="font-size:13.5px;color:var(--on-surface-variant);margin-top:2px;">
              Mỗi trò chơi được thiết kế chuyên biệt cho một kỹ năng: Nhớ nghĩa, Nghe hiểu, Chính tả, Phản xạ tốc độ, Phát âm AI và Đối kháng 1vs1
            </div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <span class="badge" style="background:var(--primary-container);color:var(--on-primary-container);padding:7px 13px;font-size:12.5px;">
              📚 Kho từ hiện có: ${this.state.words.length} từ
            </span>
            <span class="badge" style="background:#FEF3C7;color:#B45309;border:1px solid #FCD34D;padding:7px 13px;font-size:12.5px;">
              🏆 Thưởng XP & Xu Vàng mỗi ván
            </span>
          </div>
        </div>

        <!-- Featured 1vs1 Duel Arena Hero Card (Matching MainActivity.kt GamesScreen) -->
        <div class="duel-featured-hero" onclick="App.startSingleGame('DUEL_1V1')">
          <div style="flex:1;min-width:280px;">
            <div style="display:inline-flex;align-items:center;gap:6px;background:rgba(251,191,36,0.2);color:#FDE047;border:1px solid rgba(251,191,36,0.5);padding:4px 12px;border-radius:99px;font-size:11.5px;font-weight:900;letter-spacing:0.6px;">
              🔥 CHẾ ĐỘ ĐỐI KHÁNG ĐẶC BIỆT • 2 MÁY & BOT AI
            </div>
            <div style="font-size:24px;font-weight:900;margin-top:10px;display:flex;align-items:center;gap:10px;flex-wrap:wrap;">
              <span>⚔️ ĐẤU TRƯỜNG TỪ VỰNG 1vs1</span>
              <span style="font-size:13px;background:#E11D48;color:#fff;padding:3px 10px;border-radius:8px;font-weight:800;">5 Chế Độ Thi Đấu</span>
            </div>
            <div style="font-size:13.5px;color:rgba(248,250,252,0.88);margin-top:6px;line-height:1.5;max-width:740px;">
              Thách đấu trực tiếp với bạn bè trên 2 thiết bị (Máy tính Windows ↔ Điện thoại Android / Máy tính khác) hoặc luyện phản xạ cùng 4 cấp độ Chiến Binh AI!
            </div>
            <div class="duel-featured-modes-row">
              <span class="duel-mode-pill">🌐 Internet (Mã phòng 4 số)</span>
              <span class="duel-mode-pill">📶 Wi-Fi & Hotspot (Mạng LAN)</span>
              <span class="duel-mode-pill">📡 Bluetooth (Quét máy gần)</span>
              <span class="duel-mode-pill">🤖 Đấu AI (4 cấp độ: Tập Sự ➔ Siêu Trí Tuệ)</span>
            </div>
          </div>
          <div style="display:flex;flex-direction:column;align-items:center;gap:8px;flex-shrink:0;">
            <button class="btn btn-lg" style="background:linear-gradient(135deg,#F59E0B,#EA580C);color:#fff;font-weight:900;padding:15px 26px;border-radius:16px;box-shadow:0 8px 20px rgba(234,88,12,0.45);font-size:15.5px;">
              ⚔️ VÀO ĐẤU TRƯỜNG 1vs1 ➔
            </button>
            <span style="font-size:11.5px;color:#FDE047;font-weight:700;">Thưởng tới +150 XP & +50 Xu Vàng</span>
          </div>
        </div>

        <!-- Section Header for the 12 Games -->
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
          <div style="font-size:15px;font-weight:900;color:var(--on-surface);display:flex;align-items:center;gap:8px;">
            <span>🎯 DANH SÁCH 12 TRÒ CHƠI TỪ VỰNG</span>
            <span style="font-size:12.5px;font-weight:600;color:var(--on-surface-variant);">(Nhấp vào bất kỳ trò chơi nào để bắt đầu)</span>
          </div>
        </div>

        <!-- 12 Clear, Prominent Game Cards -->
        <div class="games-grid">
          ${games.map(g => `
            <div class="game-tile"
              style="--tile-accent:${g.accent};--tile-accent-bg:${g.accentBg};--tile-accent-border:${g.accentBorder};"
              onclick="App.startSingleGame('${g.id}')">
              <div>
                <div class="game-tile-top">
                  <span class="game-number-badge">TRÒ CHƠI ${g.num}</span>
                  <span class="game-reward-badge">${this.escapeHtml(g.badge)}</span>
                </div>
                <div class="game-tile-header">
                  <div class="game-tile-icon">${g.icon}</div>
                  <div class="game-tile-title-group">
                    <div class="game-tile-title">${this.escapeHtml(g.title)}</div>
                    <div class="game-tile-subtitle">${this.escapeHtml(g.subtitle)}</div>
                  </div>
                </div>
                <div class="game-tile-desc">${this.escapeHtml(g.desc)}</div>
              </div>
              <div class="game-tile-footer">
                <span style="font-size:12px;font-weight:700;color:var(--on-surface-variant);">Sẵn sàng • Nhấp để mở</span>
                <span class="game-play-cta">▶ Chơi ngay ➔</span>
              </div>
            </div>
          `).join("")}
        </div>
      </div>
    `;
  },

  startSingleGame(gameId) {
    if (this.state.words.length < 4 && gameId !== "DUEL_1V1") {
      this.toast("⚠️ Cần tối thiểu 4 từ vựng trong kho để bắt đầu trò chơi!");
      return;
    }
    this.backToGameMenu();
    this.state.lastGameType = gameId;
    this.state.gameScore = 0;
    this.state.gameEarnedXp = 0;
    this.state.gameEarnedCoins = 0;
    this.state.selectedOption = null;

    if (gameId === "DUEL_1V1") {
      this.state.gameState = "DUEL_1V1";
      this.state.duel.screenState = "LOBBY";
      this.render();
      return;
    }

    const words = this.shuffleArray(this.state.words);

    if (gameId === "PAIRING") {
      const pick = words.slice(0, Math.min(6, words.length));
      const items = [];
      pick.forEach(w => {
        items.push({ id: `w_${w.id}`, wordId: w.id, text: w.word, isMatched: false });
        items.push({ id: `m_${w.id}`, wordId: w.id, text: w.meaning, isMatched: false });
      });
      this.state.matchingPairs = this.shuffleArray(items);
      this.state.selectedPairItem = null;
      this.state.gameState = "PAIRING";
    } else if (gameId === "MULTIPLE_CHOICE" || gameId === "LISTENING" || gameId === "QUIZ_CHALLENGE" || gameId === "RACE") {
      const count = gameId === "QUIZ_CHALLENGE" ? 20 : gameId === "RACE" ? 15 : 5;
      const qList = [];
      for (let i = 0; i < Math.min(count, words.length); i++) {
        const w = words[i];
        const distractors = this.shuffleArray(this.state.words.filter(x => x.id !== w.id)).slice(0, 3).map(x => x.meaning);
        const options = this.shuffleArray([w.meaning, ...distractors]);
        qList.push({ word: w, options, correctAnswer: w.meaning });
      }
      this.state.quizQuestions = qList;
      this.state.currentQuestionIndex = 0;
      this.state.gameState = gameId;
      if (gameId === "LISTENING" && qList[0]) {
        setTimeout(() => this.speak(qList[0].word.word), 250);
      }
      if (gameId === "RACE") {
        this.startGameCountdown(15, () => {
          this.finishSingleGame("🏎️ Hết giờ chặng đua!", `Bạn đã vượt qua ${this.state.currentQuestionIndex} chặng với ${this.state.gameScore} điểm.`);
        });
      }
    } else if (gameId === "SPEED_QUIZ") {
      const qList = [];
      for (let i = 0; i < 30; i++) {
        const w = words[i % words.length];
        const distractors = this.shuffleArray(this.state.words.filter(x => x.id !== w.id)).slice(0, 3).map(x => x.meaning);
        qList.push({ word: w, options: this.shuffleArray([w.meaning, ...distractors]), correctAnswer: w.meaning });
      }
      this.state.quizQuestions = qList;
      this.state.currentQuestionIndex = 0;
      this.state.gameState = "SPEED_QUIZ";
      this.startGameCountdown(30, () => {
        this.finishSingleGame("⚡ Hết 30 Giây Phản Xạ!", `Tổng điểm tốc độ của bạn: ${this.state.gameScore} điểm.`);
      });
    } else if (gameId === "FILL_BLANKS") {
      this.setupNextFillBlanks();
      this.state.gameState = "FILL_BLANKS";
    } else if (gameId === "WORD_SCRAMBLE") {
      this.setupNextScramble();
      this.state.gameState = "WORD_SCRAMBLE";
    } else if (gameId === "MEMORY") {
      const pick = words.slice(0, Math.min(4, words.length));
      const cards = [];
      pick.forEach(w => {
        cards.push({ id: `mc_w_${w.id}`, wordId: w.id, text: w.word, isFlipped: false, isMatched: false });
        cards.push({ id: `mc_m_${w.id}`, wordId: w.id, text: w.meaning, isFlipped: false, isMatched: false });
      });
      this.state.memoryCards = this.shuffleArray(cards);
      this.state.firstFlippedCard = null;
      this.state.gameState = "MEMORY";
    } else if (gameId === "HANGMAN") {
      this.state.currentGameWord = words[0];
      this.state.hangmanGuessed = [];
      this.state.hangmanWrong = 0;
      this.state.gameState = "HANGMAN";
    } else if (gameId === "PRONUNCIATION") {
      this.state.currentGameWord = words[0];
      this.state.pronunciationSpokenText = "";
      this.state.pronunciationAccuracy = null;
      this.state.gameState = "PRONUNCIATION";
    }

    this.render();
  },

  startGameCountdown(seconds, onExpire) {
    if (this.state.gameTimerId) clearInterval(this.state.gameTimerId);
    this.state.gameTimeLeft = seconds;
    this.state.gameTimerId = setInterval(() => {
      this.state.gameTimeLeft -= 1;
      if (this.state.gameTimeLeft <= 0) {
        clearInterval(this.state.gameTimerId);
        this.state.gameTimerId = null;
        onExpire();
      } else {
        this.render();
      }
    }, 1000);
  },

  finishSingleGame(title, message) {
    if (this.state.gameTimerId) {
      clearInterval(this.state.gameTimerId);
      this.state.gameTimerId = null;
    }
    this.state.gameTimeLeft = 0;
    this.state.gameOverTitle = title;
    this.state.gameOverMessage = message;
    this.state.gameState = "GAME_OVER";
    Fireworks.launch();
    SoundEngine.playFinalVictoryCelebration();
    this.render();
  },

  renderGameOverScreen() {
    return `
      <div class="container-max">
        <div class="card" style="text-align:center;padding:36px 24px;">
          <div style="font-size:64px;">🏆</div>
          <h2 style="font-size:24px;font-weight:900;color:var(--primary);margin-top:8px;">${this.escapeHtml(this.state.gameOverTitle)}</h2>
          <p style="font-size:15px;color:var(--on-surface-variant);margin:8px 0 18px;">${this.escapeHtml(this.state.gameOverMessage)}</p>
          <div style="display:flex;justify-content:center;gap:14px;margin-bottom:24px;flex-wrap:wrap;">
            <span class="stat-pill level-pill">⭐ +${this.state.gameEarnedXp} XP</span>
            <span class="stat-pill coins-pill">🪙 +${this.state.gameEarnedCoins} Xu Vàng</span>
          </div>
          <div style="display:flex;justify-content:center;gap:12px;">
            <button class="btn btn-tonal btn-lg" onclick="App.backToGameMenu(); App.render();">📋 Menu Trò Chơi</button>
            <button class="btn btn-primary btn-lg" onclick="App.startSingleGame('${this.state.lastGameType}')">🔄 Chơi Lại Ngay</button>
          </div>
        </div>
      </div>
    `;
  },

  renderActiveSingleGame(gs) {
    if (gs === "PAIRING") {
      return `
        <div class="card">
          <h3 style="font-size:18px;font-weight:900;margin-bottom:12px;">🧩 Ghép Cặp Từ Vựng Với Nghĩa Tương Ứng</h3>
          <div class="grid-3">
            ${this.state.matchingPairs.map(item => {
              const isSelected = this.state.selectedPairItem?.id === item.id;
              return `
                <button class="btn ${item.isMatched ? "btn-success" : isSelected ? "btn-primary" : "btn-tonal"}"
                  style="min-height:74px;font-size:15px;white-space:normal;"
                  ${item.isMatched ? "disabled" : ""}
                  onclick="App.onSelectPairItem('${item.id}')">
                  ${item.isMatched ? `✓ ${this.escapeHtml(item.text)}` : this.escapeHtml(item.text)}
                </button>
              `;
            }).join("")}
          </div>
        </div>
      `;
    }

    if (gs === "MULTIPLE_CHOICE" || gs === "LISTENING" || gs === "SPEED_QUIZ" || gs === "QUIZ_CHALLENGE" || gs === "RACE") {
      const q = this.state.quizQuestions[this.state.currentQuestionIndex];
      if (!q) return "";
      const total = this.state.quizQuestions.length;
      const pos = PartOfSpeechHelper.formatDisplay(q.word.partOfSpeech, q.word.word, q.word.meaning);
      return `
        <div class="card" style="text-align:center;padding:28px;">
          <div style="font-size:12.5px;font-weight:800;color:var(--on-surface-variant);">
            CÂU HỎI ${this.state.currentQuestionIndex + 1} / ${total}
          </div>
          ${gs === "LISTENING" ? `
            <div style="margin:20px 0;">
              <button class="btn btn-primary btn-lg" onclick="App.speak('${this.escapeHtml(q.word.word).replace(/'/g, "\\'")}')">🔊 Nghe Phát Âm Từ Này</button>
              <div style="font-size:13px;color:var(--on-surface-variant);margin-top:8px;">Nghe kỹ và chọn nghĩa tiếng Việt chính xác bên dưới</div>
            </div>
          ` : `
            <div style="margin:16px 0;">
              <span class="badge ${PartOfSpeechHelper.getBadgeClass(pos)}">${this.escapeHtml(pos)}</span>
              <div style="font-size:34px;font-weight:900;color:var(--primary);margin-top:8px;">${this.escapeHtml(q.word.word)}</div>
              ${q.word.pronunciation ? `<div style="font-size:15px;color:var(--on-surface-variant);">${this.escapeHtml(q.word.pronunciation)}</div>` : ""}
            </div>
          `}
          <div class="grid-2" style="margin-top:18px;">
            ${q.options.map(opt => `
              <button class="btn btn-tonal btn-lg" style="min-height:64px;white-space:normal;"
                onclick="App.onAnswerQuizOption('${this.escapeHtml(opt).replace(/'/g, "\\'")}')">
                ${this.escapeHtml(opt)}
              </button>
            `).join("")}
          </div>
        </div>
      `;
    }

    if (gs === "FILL_BLANKS" || gs === "WORD_SCRAMBLE") {
      const w = this.state.currentGameWord;
      if (!w) return "";
      return `
        <div class="card" style="text-align:center;padding:28px;">
          <div class="badge" style="background:var(--primary-container);color:var(--on-primary-container);">
            ${gs === "FILL_BLANKS" ? "✍️ ĐIỀN KHUYẾT CHỮ CÁI" : "🔀 SẮP XẾP CHỮ CÁI BỊ XÁO TRỘN"}
          </div>
          <div style="font-size:20px;font-weight:800;color:var(--success);margin-top:12px;">Nghĩa: ${this.escapeHtml(w.meaning)}</div>
          <div style="font-size:32px;font-weight:900;letter-spacing:5px;color:var(--primary);margin:16px 0;">
            ${this.escapeHtml(this.state.scrambledOrBlanks)}
          </div>
          <div style="max-width:420px;margin:0 auto;display:flex;gap:10px;">
            <input type="text" id="game-word-input" class="input" placeholder="Nhập từ tiếng Anh đầy đủ..."
              value="${this.escapeHtml(this.state.gameUserInput)}"
              oninput="App.state.gameUserInput = this.value"
              onkeydown="if(event.key==='Enter') App.submitWordInputGame()" />
            <button class="btn btn-primary" onclick="App.submitWordInputGame()">Kiểm tra</button>
          </div>
          <div style="margin-top:14px;">
            <button class="btn btn-sm btn-tonal" onclick="App.speak('${this.escapeHtml(w.word).replace(/'/g, "\\'")}')">🔊 Nghe gợi ý phát âm</button>
          </div>
        </div>
      `;
    }

    if (gs === "MEMORY") {
      return `
        <div class="card">
          <h3 style="font-size:18px;font-weight:900;margin-bottom:12px;">🃏 Lật Thẻ Trí Nhớ (Tìm cặp Từ - Nghĩa)</h3>
          <div class="grid-4">
            ${this.state.memoryCards.map(c => `
              <button class="btn ${c.isMatched ? "btn-success" : c.isFlipped ? "btn-primary" : "btn-tonal"}"
                style="min-height:95px;font-size:15px;white-space:normal;"
                ${c.isMatched ? "disabled" : ""}
                onclick="App.onFlipMemoryCard('${c.id}')">
                ${c.isFlipped || c.isMatched ? this.escapeHtml(c.text) : "❓ Lật thẻ"}
              </button>
            `).join("")}
          </div>
        </div>
      `;
    }

    if (gs === "HANGMAN") {
      const w = this.state.currentGameWord;
      if (!w) return "";
      const targetUpper = w.word.toUpperCase();
      const masked = targetUpper.split("").map(ch => (ch === " " || this.state.hangmanGuessed.includes(ch)) ? ch : "_").join(" ");
      const alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".split("");
      return `
        <div class="card" style="text-align:center;padding:26px;">
          <div class="badge" style="background:var(--error-container);color:var(--error);">❤️ Số lượt đoán sai: ${this.state.hangmanWrong} / 6</div>
          <div style="font-size:19px;font-weight:800;color:var(--success);margin-top:12px;">Gợi ý nghĩa: ${this.escapeHtml(w.meaning)}</div>
          <div style="font-size:34px;font-weight:900;letter-spacing:4px;color:var(--primary);margin:18px 0;">${this.escapeHtml(masked)}</div>
          <div style="display:flex;flex-wrap:wrap;justify-content:center;gap:6px;max-width:560px;margin:0 auto;">
            ${alphabet.map(ch => {
              const used = this.state.hangmanGuessed.includes(ch);
              return `
                <button class="btn btn-sm ${used ? "btn-tonal" : "btn-primary"}" style="width:40px;height:40px;"
                  ${used ? "disabled" : ""}
                  onclick="App.guessHangmanLetter('${ch}')">${ch}</button>
              `;
            }).join("")}
          </div>
        </div>
      `;
    }

    if (gs === "PRONUNCIATION") {
      const w = this.state.currentGameWord;
      if (!w) return "";
      const acc = this.state.pronunciationAccuracy;
      return `
        <div class="card" style="text-align:center;padding:28px;">
          <div class="badge" style="background:var(--primary);color:#fff;">🎙️ THỬ THÁCH PHÁT ÂM AI</div>
          <div style="font-size:34px;font-weight:900;color:var(--primary);margin-top:12px;">${this.escapeHtml(w.word)}</div>
          ${w.pronunciation ? `<div style="font-size:16px;color:var(--on-surface-variant);margin-top:4px;">${this.escapeHtml(w.pronunciation)}</div>` : ""}
          <div style="font-size:18px;font-weight:700;color:var(--success);margin-top:6px;">${this.escapeHtml(w.meaning)}</div>

          <div style="display:flex;justify-content:center;gap:12px;margin:20px 0;">
            <button class="btn btn-tonal btn-lg" onclick="App.speak('${this.escapeHtml(w.word).replace(/'/g, "\\'")}')">🔊 Nghe Mẫu</button>
            <button class="btn btn-primary btn-lg" onclick="App.recordPronunciationGame()">🎙️ Bấm Để Đọc Từ Này</button>
          </div>

          ${acc !== null ? `
            <div class="card" style="background:var(--surface-variant);max-width:440px;margin:0 auto;">
              <div>Bạn vừa phát âm: <strong>"${this.escapeHtml(this.state.pronunciationSpokenText)}"</strong></div>
              <div style="font-size:22px;font-weight:900;color:${acc >= 80 ? "var(--success)" : "#D97706"};margin-top:6px;">
                Độ chính xác: ${acc}% ${acc >= 80 ? "🎉 Tuyệt vời!" : "💪 Khá lắm!"}
              </div>
            </div>
          ` : ""}

          <div style="margin-top:16px;">
            <button class="btn btn-secondary" onclick="App.nextPronunciationGameWord()">Từ tiếp theo ➔</button>
          </div>
        </div>
      `;
    }

    return "";
  },

  onSelectPairItem(id) {
    const item = this.state.matchingPairs.find(x => x.id === id);
    if (!item || item.isMatched) return;
    const first = this.state.selectedPairItem;
    if (!first) {
      this.state.selectedPairItem = item;
      this.render();
      return;
    }
    if (first.id === item.id) {
      this.state.selectedPairItem = null;
      this.render();
      return;
    }
    if (first.wordId === item.wordId) {
      first.isMatched = true;
      item.isMatched = true;
      this.state.selectedPairItem = null;
      this.state.gameScore += 10;
      SoundEngine.playCorrectHit();
      if (this.state.matchingPairs.every(x => x.isMatched)) {
        this.state.gameEarnedXp = 25;
        this.state.gameEarnedCoins = 5;
        this.awardXpAndCoins(25, 5);
        this.finishSingleGame("🎉 Hoàn Thành Ghép Cặp!", `Bạn đã ghép đúng toàn bộ các cặp từ vựng với ${this.state.gameScore} điểm!`);
        return;
      }
    } else {
      SoundEngine.playWrongAnswer();
      this.state.selectedPairItem = null;
    }
    this.render();
  },

  onAnswerQuizOption(opt) {
    const gs = this.state.gameState;
    const q = this.state.quizQuestions[this.state.currentQuestionIndex];
    if (!q) return;

    if (opt === q.correctAnswer) {
      SoundEngine.playCorrectHit();
      this.state.gameScore += 10;
      this.state.gameEarnedXp += 10;
      this.state.gameEarnedCoins += 2;
      this.awardXpAndCoins(10, 2);
    } else {
      SoundEngine.playWrongAnswer();
      this.toast(`❌ Sai rồi! Đáp án đúng là: ${q.correctAnswer}`);
    }

    if (this.state.currentQuestionIndex + 1 < this.state.quizQuestions.length) {
      this.state.currentQuestionIndex += 1;
      const nextQ = this.state.quizQuestions[this.state.currentQuestionIndex];
      if (gs === "LISTENING" && nextQ) {
        setTimeout(() => this.speak(nextQ.word.word), 250);
      }
      if (gs === "RACE") {
        this.state.gameTimeLeft = 15;
      }
      this.render();
    } else {
      this.finishSingleGame("🏅 Hoàn Thành Xuất Sắc!", `Tổng điểm bạn đạt được: ${this.state.gameScore} điểm.`);
    }
  },

  setupNextFillBlanks() {
    const w = this.shuffleArray(this.state.words)[0];
    this.state.currentGameWord = w;
    this.state.gameUserInput = "";
    this.state.scrambledOrBlanks = w.word.split("").map((ch, idx) => (idx === 0 || idx === w.word.length - 1 || ch === " ") ? ch : "_").join("");
  },

  setupNextScramble() {
    const w = this.shuffleArray(this.state.words)[0];
    this.state.currentGameWord = w;
    this.state.gameUserInput = "";
    this.state.scrambledOrBlanks = this.shuffleArray(w.word.toUpperCase().split("")).join(" ");
  },

  submitWordInputGame() {
    const w = this.state.currentGameWord;
    if (!w) return;
    const ans = (this.state.gameUserInput || "").trim().toLowerCase();
    if (ans === w.word.trim().toLowerCase()) {
      SoundEngine.playCorrectHit();
      this.state.gameScore += 15;
      this.state.gameEarnedXp += 15;
      this.state.gameEarnedCoins += 3;
      this.awardXpAndCoins(15, 3);
      if (this.state.gameScore >= 45) {
        this.finishSingleGame("🎉 Chiến Thắng Tuyệt Đối!", `Bạn đã hoàn thành thử thách với ${this.state.gameScore} điểm!`);
      } else {
        this.toast("✅ Chính xác! Sang từ tiếp theo...");
        if (this.state.gameState === "FILL_BLANKS") this.setupNextFillBlanks();
        else this.setupNextScramble();
        this.render();
      }
    } else {
      SoundEngine.playWrongAnswer();
      this.toast("⚠️ Chưa chính xác, hãy thử lại!");
    }
  },

  onFlipMemoryCard(cardId) {
    const card = this.state.memoryCards.find(c => c.id === cardId);
    if (!card || card.isFlipped || card.isMatched) return;
    card.isFlipped = true;
    const first = this.state.firstFlippedCard;
    if (!first) {
      this.state.firstFlippedCard = card;
      this.render();
      return;
    }
    this.render();
    if (first.wordId === card.wordId) {
      first.isMatched = true;
      card.isMatched = true;
      this.state.firstFlippedCard = null;
      this.state.gameScore += 20;
      SoundEngine.playCorrectHit();
      if (this.state.memoryCards.every(c => c.isMatched)) {
        this.state.gameEarnedXp = 30;
        this.state.gameEarnedCoins = 6;
        this.awardXpAndCoins(30, 6);
        this.finishSingleGame("🃏 Phá Đảo Lật Thẻ Trí Nhớ!", `Bạn đã tìm ra tất cả các cặp thẻ với ${this.state.gameScore} điểm!`);
      } else {
        this.render();
      }
    } else {
      SoundEngine.playWrongAnswer();
      this.state.firstFlippedCard = null;
      setTimeout(() => {
        first.isFlipped = false;
        card.isFlipped = false;
        this.render();
      }, 650);
    }
  },

  guessHangmanLetter(ch) {
    const w = this.state.currentGameWord;
    if (!w || this.state.hangmanGuessed.includes(ch)) return;
    this.state.hangmanGuessed.push(ch);
    const upper = w.word.toUpperCase();
    if (upper.includes(ch)) {
      SoundEngine.playCorrectHit();
      const won = upper.split("").every(c => c === " " || this.state.hangmanGuessed.includes(c));
      if (won) {
        this.state.gameScore += 20;
        this.state.gameEarnedXp = 20;
        this.state.gameEarnedCoins = 5;
        this.awardXpAndCoins(20, 5);
        this.finishSingleGame("🎯 Giải Cứu Thành Công!", `Từ bí ẩn chính là "${w.word}" (${w.meaning})!`);
        return;
      }
    } else {
      this.state.hangmanWrong += 1;
      SoundEngine.playWrongAnswer();
      if (this.state.hangmanWrong >= 6) {
        this.finishSingleGame("💔 Hết Lượt Đoán!", `Từ bí ẩn là "${w.word}" (${w.meaning}). Hãy thử lại nhé!`);
        return;
      }
    }
    this.render();
  },

  recordPronunciationGame() {
    const w = this.state.currentGameWord;
    if (!w) return;
    this.startSpeechRecognition("en-US", (spoken) => {
      const acc = this.calculatePronunciationSimilarity(w.word, spoken);
      this.state.pronunciationSpokenText = spoken;
      this.state.pronunciationAccuracy = acc;
      if (acc >= 75) {
        SoundEngine.playCorrectHit();
        this.state.gameScore += 20;
        this.state.gameEarnedXp += 20;
        this.state.gameEarnedCoins += 4;
        this.awardXpAndCoins(20, 4);
      } else {
        SoundEngine.playWrongAnswer();
      }
      this.render();
    });
  },

  nextPronunciationGameWord() {
    this.state.currentGameWord = this.shuffleArray(this.state.words)[0];
    this.state.pronunciationSpokenText = "";
    this.state.pronunciationAccuracy = null;
    this.render();
  },

  // ==========================================================================
  // 1vs1 DUEL ARENA — FULL PARITY WITH ANDROID (BluetoothDuelLayout.kt,
  // BluetoothDuelViewModel.kt, BluetoothDuelManager.kt, InternetDuelManager.kt)
  // ==========================================================================
  DUEL_GAME_MODES: [
    { id: "FAST_CHOICE", title: "Đoán Nghĩa Siêu Tốc", emoji: "⚡", desc: "Nhìn từ tiếng Anh ➔ Chọn nhanh nghĩa tiếng Việt" },
    { id: "REVERSE_MEANING", title: "Nghịch Đảo Từ Vựng", emoji: "🔄", desc: "Nhìn nghĩa tiếng Việt ➔ Chọn đúng từ tiếng Anh" },
    { id: "TRUE_FALSE", title: "Đúng hay Sai Thần Tốc", emoji: "⚖️", desc: "Phán đoán cặp Từ - Nghĩa là ĐÚNG hay SAI trong tích tắc" },
    { id: "WORD_SCRAMBLE", title: "Giải Mã Xếp Chữ", emoji: "🧩", desc: "Nhìn các chữ cái bị xáo trộn ➔ Tìm từ vựng gốc" },
    { id: "RANDOM_CHAOS", title: "Đấu Trường Hỗn Chiến", emoji: "🎲", desc: "Ngẫu nhiên xoay tua cả 4 chế độ qua từng câu hỏi!" }
  ],

  DUEL_AI_DIFFICULTIES: [
    { id: "EASY", title: "Tập Sự", emoji: "🌱", botName: "Bot Tập Sự 🌱", desc: "Phản xạ chậm (4-7s) • Chính xác 65%", minMs: 4000, maxMs: 7000, acc: 0.65, color: "#4CAF50" },
    { id: "NORMAL", title: "Chiến Binh", emoji: "⚔️", botName: "Bot Chiến Binh ⚔️", desc: "Phản xạ vừa (2.5-5s) • Chính xác 80%", minMs: 2500, maxMs: 5000, acc: 0.80, color: "#2196F3" },
    { id: "HARD", title: "Cao Thủ", emoji: "🔥", botName: "Bot Cao Thủ 🔥", desc: "Phản xạ nhanh (1.5-3.2s) • Chính xác 90%", minMs: 1500, maxMs: 3200, acc: 0.90, color: "#FF9800" },
    { id: "NIGHTMARE", title: "Siêu Trí Tuệ", emoji: "💀", botName: "AI Siêu Trí Tuệ 💀", desc: "Phản xạ thần tốc (0.9-2s) • Chính xác 98%", minMs: 900, maxMs: 2000, acc: 0.98, color: "#E91E63" }
  ],

  DUEL_DISTRIBUTION_MODES: [
    { id: "IDENTICAL", title: "Thứ tự giống hệt nhau", emoji: "🎯", desc: "Cả 2 máy nhận cùng bộ câu hỏi theo đúng thứ tự từng câu" },
    { id: "SHUFFLED", title: "Đảo thứ tự câu hỏi", emoji: "🔀", desc: "Cùng bộ câu hỏi trong hiệp nhưng đảo vị trí xuất hiện giữa 2 máy" },
    { id: "DIFFERENT_EQUAL", title: "Câu hỏi khác nhau (cùng độ khó)", emoji: "🎲", desc: "Mỗi máy nhận bộ câu hỏi riêng biệt nhưng tương đương độ khó" }
  ],

  initDuelNetworkEnvironment() {
    const d = this.state.duel;
    d.nativeBridgeUrl = "http://127.0.0.1:18880/api/duel";
    d.nativeBridgeAvailable = false;
    d.usingNativeSocket = false;
    d.firewallReady = false;
    d.btRadioName = "";
    d.btRadioAddress = "";
    d.allLocalIps = [];

    // 1. Detect local Wi-Fi IP via WebRTC as fallback if Native Bridge is not running
    try {
      const pc = new RTCPeerConnection({ iceServers: [] });
      pc.createDataChannel("");
      pc.createOffer().then(offer => pc.setLocalDescription(offer)).catch(() => {});
      pc.onicecandidate = (ice) => {
        if (!ice || !ice.candidate || !ice.candidate.candidate) return;
        const m = ice.candidate.candidate.match(/([0-9]{1,3}(\.[0-9]{1,3}){3})/);
        if (m && m[1] && !m[1].startsWith("127.") && !d.nativeBridgeAvailable) {
          const ip = m[1];
          d.localWifiIp = ip;
          const parts = ip.split(".");
          if (parts.length === 4) {
            const p2 = parts[2].padStart(2, "0").slice(-2);
            const p3 = parts[3].padStart(2, "0").slice(-2);
            d.wifiRoomCode = `${p2}${p3}`;
          }
          pc.close();
        }
      };
    } catch (e) {}

    // 2. Initialize local BroadcastChannel for Wi-Fi / Bluetooth nearby discovery & challenge invites
    if ("BroadcastChannel" in window && !d.discoveryBc) {
      try {
        d.discoveryBc = new BroadcastChannel("voca_duel_discovery_v1");
        d.discoveryBc.onmessage = (ev) => this.handleDiscoveryMessage(ev.data);
      } catch (e) {}
    }

    // 3. Connect to Native Windows Bridge (TCP 8888 / UDP 8889 / Bluetooth Classic RFCOMM)
    this.pollNativeDuelBridge();
    if (!d.nativePollIntervalId) {
      d.nativePollIntervalId = setInterval(() => {
        if (this.state.currentTab === "games" && this.state.gameState === "DUEL_1V1") {
          this.pollNativeDuelBridge();
        }
      }, 320);
      // Lightweight keep-alive heartbeat when on other tabs so Launcher.cs stays active
      setInterval(() => {
        if (this.state.currentTab !== "games" || this.state.gameState !== "DUEL_1V1") {
          this.pollNativeDuelBridge(true);
        }
      }, 6000);
    }

    window.addEventListener("beforeunload", () => {
      try {
        fetch(`${d.nativeBridgeUrl}/disconnect`, { method: "POST", keepalive: true }).catch(() => {});
      } catch (e) {}
    });
  },

  async callNativeDuelApi(endpoint, payload = null) {
    const d = this.state.duel;
    try {
      const opts = payload !== null
        ? {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
          }
        : { method: "GET" };
      const res = await fetch(`${d.nativeBridgeUrl}/${endpoint}`, opts);
      if (!res.ok) return null;
      const st = await res.json();
      if (st && st.bridgeActive) {
        this.applyNativeBridgeState(st);
      }
      return st;
    } catch (e) {
      return null;
    }
  },

  async pollNativeDuelBridge(heartbeatOnly = false) {
    const d = this.state.duel;
    try {
      const res = await fetch(`${d.nativeBridgeUrl}/status`, { method: "GET" });
      if (!res.ok) return;
      const st = await res.json();
      if (st && st.bridgeActive && !heartbeatOnly) {
        this.applyNativeBridgeState(st);
      }
    } catch (e) {}
  },

  applyNativeBridgeState(st) {
    const d = this.state.duel;
    let shouldRender = false;

    if (!d.nativeBridgeAvailable) {
      d.nativeBridgeAvailable = true;
      shouldRender = true;
    }

    if (st.localIp && st.localIp !== "127.0.0.1" && d.localWifiIp !== st.localIp) {
      d.localWifiIp = st.localIp;
      shouldRender = true;
    }
    if (st.wifiRoomCode && d.wifiRoomCode !== st.wifiRoomCode) {
      d.wifiRoomCode = st.wifiRoomCode;
      shouldRender = true;
    }
    if (Array.isArray(st.allLocalIps)) {
      d.allLocalIps = st.allLocalIps;
    }
    if (typeof st.firewallReady === "boolean" && d.firewallReady !== st.firewallReady) {
      d.firewallReady = st.firewallReady;
      shouldRender = true;
    }
    if (st.btRadioName && d.btRadioName !== st.btRadioName) {
      d.btRadioName = st.btRadioName;
      d.btRadioAddress = st.btRadioAddress || "";
      if (d.playerName === "Chiến Binh Windows") {
        d.playerName = st.btRadioName;
      }
      shouldRender = true;
    }

    // Sync Native Discovered Wi-Fi Rooms (TCP 8888 / UDP 8889)
    if (Array.isArray(st.discoveredWifiRooms)) {
      st.discoveredWifiRooms.forEach(nr => {
        if (!nr || !nr.address) return;
        const exists = d.discoveredWifiRooms.some(r => r.address === nr.address || r.roomCode === nr.roomCode);
        if (!exists) {
          d.discoveredWifiRooms.unshift({
            name: nr.name || `Chủ phòng (${nr.address})`,
            address: nr.address,
            port: nr.port || 8888,
            roomCode: nr.roomCode || d.wifiRoomCode,
            isNativeWifi: true
          });
          shouldRender = true;
        }
      });
    }

    // Sync Native Discovered & Paired Bluetooth Devices (bthprops.cpl)
    if (Array.isArray(st.discoveredBtDevices)) {
      st.discoveredBtDevices.forEach(nb => {
        if (!nb || !nb.address) return;
        const idx = d.discoveredBtDevices.findIndex(x => x.address === nb.address);
        const mapped = {
          name: nb.name || nb.address,
          address: nb.address,
          roomCode: nb.roomCode || nb.address,
          isBonded: Boolean(nb.isBonded),
          isConnected: Boolean(nb.isConnected),
          deviceType: nb.deviceType || "OTHER",
          isNativeBt: true
        };
        if (idx === -1) {
          d.discoveredBtDevices.push(mapped);
          shouldRender = true;
        } else if (
          d.discoveredBtDevices[idx].name !== mapped.name ||
          d.discoveredBtDevices[idx].isBonded !== mapped.isBonded ||
          d.discoveredBtDevices[idx].isConnected !== mapped.isConnected
        ) {
          d.discoveredBtDevices[idx] = mapped;
          shouldRender = true;
        }
      });
    }

    // Sync Scanning Flags
    if (d.connectionMedium === "WIFI") {
      const nativeScanning = Boolean(st.isScanningWifi);
      if (nativeScanning && d.connectionState !== "SCANNING" && d.screenState === "LOBBY") {
        d.connectionState = "SCANNING";
        shouldRender = true;
      } else if (!nativeScanning && d.connectionState === "SCANNING" && !d.scanTimeoutId) {
        d.connectionState = "DISCONNECTED";
        if (st.statusMessage) d.statusMessage = st.statusMessage;
        shouldRender = true;
      }
    } else if (d.connectionMedium === "BLUETOOTH") {
      const nativeBtScanning = Boolean(st.isScanningBt);
      if (nativeBtScanning && d.connectionState !== "SCANNING" && d.screenState === "LOBBY") {
        d.connectionState = "SCANNING";
        shouldRender = true;
      } else if (!nativeBtScanning && d.connectionState === "SCANNING" && !d.scanTimeoutId) {
        d.connectionState = "DISCONNECTED";
        if (st.statusMessage) d.statusMessage = st.statusMessage;
        shouldRender = true;
      }
    }

    // Sync Incoming Bluetooth Challenge from Android / PC
    if (st.incomingChallenge) {
      if (!d.incomingChallenge || d.incomingChallenge.challengerName !== st.incomingChallenge.challengerName) {
        d.incomingChallenge = {
          challengerName: st.incomingChallenge.challengerName || "Đối thủ Bluetooth",
          mode: st.incomingChallenge.mode || "FAST_CHOICE",
          rounds: st.incomingChallenge.rounds || 5,
          deviceAddress: st.incomingChallenge.deviceAddress || "",
          mediumLabel: st.incomingChallenge.mediumLabel || "Bluetooth RFCOMM",
          isNativeBt: true
        };
        SoundEngine.playCountdownTick(2);
        shouldRender = true;
      }
    }

    // Sync Outgoing Bluetooth Challenge Status / Errors
    if (st.outgoingChallenge) {
      const oc = st.outgoingChallenge;
      if (
        !d.outgoingChallengeTarget ||
        d.outgoingChallengeTarget.statusText !== oc.statusText ||
        d.outgoingChallengeTarget.isConnecting !== oc.isConnecting ||
        d.outgoingChallengeTarget.errorMessage !== oc.errorMessage
      ) {
        d.outgoingChallengeTarget = {
          name: oc.name,
          address: oc.address,
          roomCode: oc.address,
          statusText: oc.statusText,
          isConnecting: Boolean(oc.isConnecting),
          errorMessage: oc.errorMessage || null
        };
        if (oc.statusText) d.statusMessage = oc.statusText;
        shouldRender = true;
      }
    }

    // Sync Native Connected State (Wi-Fi TCP 8888 or Bluetooth RFCOMM)
    if (st.status === "CONNECTED" && (st.medium === "WIFI" || st.medium === "BLUETOOTH")) {
      const wasConnected = d.connectionState === "CONNECTED" && d.usingNativeSocket;
      d.usingNativeSocket = true;
      d.isBotMode = false;
      d.isHost = Boolean(st.isHost);
      d.opponentName = st.opponentName || d.opponentName || "Đối thủ";
      d.connectionState = "CONNECTED";
      d.outgoingChallengeTarget = null;
      d.incomingChallenge = null;
      if (d.screenState === "LOBBY") {
        d.screenState = "WAITING_OPPONENT";
      }
      d.statusMessage = st.statusMessage || `Đã kết nối với: ${d.opponentName}!`;
      if (!wasConnected) {
        SoundEngine.playCorrectHit();
        this.toast(`⚔️ Đã kết nối trực tiếp với "${d.opponentName}"!`);
        if (d.isHost) {
          this.syncHostConfigToPeer();
        }
        shouldRender = true;
      }
    }

    // Process Drained Incoming Packets from Native TCP 8888 / Bluetooth RFCOMM
    if (Array.isArray(st.incomingPackets) && st.incomingPackets.length > 0) {
      st.incomingPackets.forEach(pkt => {
        if (!pkt) return;
        if (pkt.type === "PLAYER_DISCONNECTED") {
          d.usingNativeSocket = false;
          d.connectionState = "DISCONNECTED";
          this.toast("⚠️ Đối thủ đã ngắt kết nối!");
          if (d.screenState === "BATTLE" || d.screenState === "COUNTDOWN" || d.screenState === "ROUND_RECAP") {
            d.roundNotification = "⚠️ Đối thủ đã rời trận đấu!";
            this.finishDuelMatch(true, "Đối thủ đã ngắt kết nối giữa trận!");
          } else {
            d.screenState = "LOBBY";
            this.render();
          }
          return;
        }
        this.handleIncomingDuelRawMessage(pkt);
      });
    }

    if (st.errorMessage && st.errorMessage !== d.lastNativeError) {
      d.lastNativeError = st.errorMessage;
      d.statusMessage = st.errorMessage;
      if (d.screenState === "WAITING_OPPONENT" && d.connectionState !== "CONNECTED" && d.connectionMedium !== "ONLINE") {
        d.screenState = "LOBBY";
      }
      this.toast("⚠️ " + st.errorMessage.split("\n")[0]);
      shouldRender = true;
    } else if (!st.errorMessage) {
      d.lastNativeError = null;
    }

    if (shouldRender && this.state.currentTab === "games" && this.state.gameState === "DUEL_1V1") {
      this.render();
    }
  },

  exitDuelLobby() {
    const d = this.state.duel;
    if (d.timerId) { clearInterval(d.timerId); d.timerId = null; }
    if (d.botTimerId) { clearTimeout(d.botTimerId); d.botTimerId = null; }
    if (d.discoveryIntervalId) { clearInterval(d.discoveryIntervalId); d.discoveryIntervalId = null; }
    if (d.scanTimeoutId) { clearTimeout(d.scanTimeoutId); d.scanTimeoutId = null; }
    if (d.ws) {
      try { d.ws.close(); } catch (e) {}
      d.ws = null;
    }
    if (Array.isArray(d.mqttSockets)) {
      d.mqttSockets.forEach(s => { try { s.close(); } catch (e) {} });
      d.mqttSockets = [];
    }
    if (d.bc) {
      try { d.bc.close(); } catch (e) {}
      d.bc = null;
    }
    if (d.nativeBridgeAvailable) {
      this.callNativeDuelApi("disconnect", {});
    }
    d.usingNativeSocket = false;
    d.connectionState = "DISCONNECTED";
    d.isBotMode = false;
    d.incomingChallenge = null;
    d.outgoingChallengeTarget = null;
    d.screenState = "LOBBY";
    d.statusMessage = "Sẵn sàng kết nối Đấu trường 1vs1";
  },

  renderDuel1v1Screen() {
    const d = this.state.duel;
    return `
      <div class="container-max">
        <!-- Top Bar matching BluetoothDuelLayout.kt -->
        <div class="card" style="padding:14px 20px;margin-bottom:16px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
          <div style="display:flex;align-items:center;gap:12px;">
            <button class="btn btn-tonal btn-sm" onclick="App.onDuelBackPress()">
              ⬅ ${d.screenState === "LOBBY" ? "Menu Trò Chơi" : "Quay lại Sảnh"}
            </button>
            <div>
              <div style="font-size:20px;font-weight:900;color:var(--primary);display:flex;align-items:center;gap:8px;">
                <span>⚔️ Đấu trường 1vs1</span>
                <span class="badge" style="background:var(--primary-container);color:var(--on-primary-container);">
                  ${d.connectionMedium === "ONLINE" ? "🌐 Internet" : d.connectionMedium === "WIFI" ? "📶 Wi-Fi Hotspot" : "📡 Bluetooth"}
                </span>
              </div>
              <div style="font-size:12px;font-weight:700;color:var(--on-surface-variant);">
                Internet • Wi-Fi Hotspot • Bluetooth • Đấu AI
              </div>
            </div>
          </div>

          <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;">
            <div style="display:flex;align-items:center;gap:6px;background:var(--surface-variant);padding:4px 10px;border-radius:10px;border:1px solid var(--outline-variant);">
              <span style="font-size:12px;font-weight:800;color:var(--on-surface-variant);">👤 Tên bạn:</span>
              <input type="text" class="input" style="width:175px;padding:4px 8px;font-size:13px;font-weight:800;height:30px;"
                value="${this.escapeHtml(d.playerName)}"
                oninput="App.state.duel.playerName = this.value" />
            </div>
            <button class="btn btn-tonal btn-sm" onclick="App.openDuelConnectionGuideModal(0)" style="font-weight:800;">
              📖 Hướng Dẫn Kết Nối 2 Máy
            </button>
          </div>
        </div>

        ${d.incomingChallenge ? this.renderIncomingChallengeBanner() : ""}
        ${d.outgoingChallengeTarget ? this.renderOutgoingChallengeBanner() : ""}

        ${d.screenState === "LOBBY" ? this.renderDuelLobby()
          : d.screenState === "WAITING_OPPONENT" ? this.renderDuelWaiting()
          : d.screenState === "COUNTDOWN" ? this.renderDuelCountdown()
          : d.screenState === "ROUND_RECAP" ? this.renderDuelRoundRecap()
          : d.screenState === "BATTLE" ? this.renderDuelBattle()
          : this.renderDuelMatchOver()}
      </div>
    `;
  },

  onDuelBackPress() {
    const d = this.state.duel;
    if (d.screenState === "LOBBY") {
      this.exitDuelLobby();
      this.backToGameMenu();
      this.render();
    } else {
      this.exitDuelLobby();
      this.render();
    }
  },

  renderIncomingChallengeBanner() {
    const d = this.state.duel;
    const ch = d.incomingChallenge;
    if (!ch) return "";
    return `
      <div class="card" style="background:linear-gradient(135deg,#7C2D12,#9A3412);color:#fff;border:2px solid #FBBF24;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:14px;">
        <div style="display:flex;align-items:center;gap:14px;">
          <div style="font-size:40px;" class="pulse-anim">🔥</div>
          <div>
            <div style="font-size:16px;font-weight:900;color:#FDE047;">LỜI THÁCH ĐẤU 1vs1 MỚI!</div>
            <div style="font-size:13.5px;margin-top:2px;">
              Đối thủ <strong>${this.escapeHtml(ch.challengerName)}</strong> (${ch.mediumLabel || "Mạng nội bộ"}) muốn thách đấu từ vựng 1vs1 với bạn!
            </div>
          </div>
        </div>
        <div style="display:flex;gap:10px;">
          <button class="btn btn-danger btn-sm" onclick="App.respondIncomingChallenge(false)">✕ Từ chối</button>
          <button class="btn btn-success btn-sm" onclick="App.respondIncomingChallenge(true)">⚔️ Chấp nhận ngay</button>
        </div>
      </div>
    `;
  },

  renderOutgoingChallengeBanner() {
    const d = this.state.duel;
    const target = d.outgoingChallengeTarget;
    if (!target) return "";
    const hasErr = Boolean(target.errorMessage);
    return `
      <div class="card" style="background:${hasErr ? "var(--error-container)" : "var(--primary-container)"};color:${hasErr ? "var(--on-error-container)" : "var(--on-primary-container)"};border:2px solid ${hasErr ? "var(--error)" : "var(--primary)"};display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
        <div style="display:flex;align-items:flex-start;gap:12px;flex:1;">
          <div style="font-size:32px;" class="${hasErr ? "" : "pulse-anim"}">${hasErr ? "⚠️" : "⚔️"}</div>
          <div>
            <div style="font-weight:900;font-size:15px;">
              ${this.escapeHtml(target.statusText || `Đang gửi lời thách đấu tới "${target.name}"...`)}
            </div>
            <div style="font-size:12.5px;margin-top:4px;white-space:pre-line;opacity:0.92;">
              ${hasErr
                ? this.escapeHtml(target.errorMessage)
                : `Đang chờ "${this.escapeHtml(target.name)}" nhấn "Chấp nhận ⚔️" trên màn hình (Tự động vào phòng khi đồng ý)`}
            </div>
          </div>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          ${hasErr ? `
            <button class="btn btn-primary btn-sm" onclick="App.sendBluetoothChallenge('${this.escapeHtml(target.roomCode || target.address)}', '${this.escapeHtml(target.name).replace(/'/g, "\\'")}', '${this.escapeHtml(target.address)}')">
              🔄 Thử lại ngay
            </button>
          ` : ""}
          <button class="btn btn-danger btn-sm" onclick="App.cancelOutgoingChallenge()">✕ Đóng / Hủy</button>
        </div>
      </div>
    `;
  },

  setDuelConnectionMedium(medium) {
    const d = this.state.duel;
    if (d.discoveryIntervalId) { clearInterval(d.discoveryIntervalId); d.discoveryIntervalId = null; }
    if (d.scanTimeoutId) { clearTimeout(d.scanTimeoutId); d.scanTimeoutId = null; }
    d.connectionMedium = medium;
    d.connectionState = "DISCONNECTED";
    if (medium === "ONLINE") {
      d.statusMessage = "Đấu trường Online: Tạo mã phòng 4 số hoặc nhập mã để đấu mọi nơi qua Internet!";
    } else if (medium === "WIFI") {
      d.statusMessage = `Chế độ Wi-Fi / Hotspot sẵn sàng (Mã máy: ${d.wifiRoomCode} • IP: ${d.localWifiIp})`;
      this.pollNativeDuelBridge();
    } else {
      d.statusMessage = "Chế độ Bluetooth: Mở sảnh chờ hoặc bấm Quét máy để tìm đối thủ ở gần (< 10m)";
      this.callNativeDuelApi("bt/lobby", { playerName: d.playerName, isHosting: false });
    }
    this.render();
  },

  renderDuelLobby() {
    const d = this.state.duel;
    const medium = d.connectionMedium || "ONLINE";
    const isScanning = d.connectionState === "SCANNING";

    return `
      <div>
        <!-- 3 Connection Medium Selector Tabs (Matching BluetoothDuelLayout.kt) -->
        <div class="duel-medium-tabs">
          <button class="duel-medium-tab ${medium === "ONLINE" ? "active-online" : ""}"
            onclick="App.setDuelConnectionMedium('ONLINE')">
            <span>🌐 Internet (Online)</span>
          </button>
          <button class="duel-medium-tab ${medium === "WIFI" ? "active-wifi" : ""}"
            onclick="App.setDuelConnectionMedium('WIFI')">
            <span>📶 Wi-Fi & Hotspot</span>
          </button>
          <button class="duel-medium-tab ${medium === "BLUETOOTH" ? "active-bt" : ""}"
            onclick="App.setDuelConnectionMedium('BLUETOOTH')">
            <span>📡 Bluetooth</span>
          </button>
        </div>

        <!-- Status Bar -->
        <div style="margin-bottom:14px;padding:10px 16px;border-radius:12px;background:var(--surface);border:1px solid var(--outline-variant);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="font-size:13px;font-weight:700;color:var(--on-surface-variant);display:flex;align-items:center;gap:8px;">
            <span>📡 Trạng thái:</span>
            <strong style="color:var(--primary);">${this.escapeHtml(d.statusMessage)}</strong>
          </div>
          <span class="badge" style="background:var(--surface-variant);color:var(--on-surface-variant);">
            Chế độ câu hỏi: ${this.escapeHtml((this.DUEL_GAME_MODES.find(m => m.id === d.gameMode) || {}).title || "Đoán Nghĩa Siêu Tốc")}
          </span>
        </div>

        ${medium === "ONLINE" ? this.renderDuelLobbyOnlineTab()
          : medium === "WIFI" ? this.renderDuelLobbyWifiTab(isScanning)
          : this.renderDuelLobbyBluetoothTab(isScanning)}
      </div>
    `;
  },

  renderDuelLobbyOnlineTab() {
    return `
      <div>
        <!-- Banner -->
        <div class="card" style="background:linear-gradient(135deg,#0284C7,#1D4ED8);color:#fff;border:none;padding:22px 24px;">
          <div style="display:flex;align-items:center;gap:16px;flex-wrap:wrap;">
            <div style="font-size:44px;">🌐</div>
            <div style="flex:1;">
              <div style="font-size:19px;font-weight:900;letter-spacing:0.4px;">ĐẤU ONLINE QUA MÃ PHÒNG (INTERNET / 4G / 5G / WI-FI)</div>
              <div style="font-size:13.5px;opacity:0.92;margin-top:4px;">
                Kết nối siêu tốc 2 máy ở bất kỳ đâu qua hệ thống Đa Kênh (MQTT Cloud + ntfy.sh + Local Channel) tương thích 100% giữa Windows và Android!
              </div>
            </div>
          </div>
        </div>

        <!-- 3 Action Buttons matching BluetoothDuelLayout.kt -->
        <div class="duel-action-grid">
          <button class="duel-action-btn" style="background:linear-gradient(135deg,#0284C7,#0369A1);" onclick="App.startHostingInternetRoom()">
            <span style="font-size:28px;">👑</span>
            <span>Tạo Phòng Online</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">Nhận mã phòng 4 chữ số</span>
          </button>

          <button class="duel-action-btn" style="background:linear-gradient(135deg,#16A34A,#15803D);" onclick="App.openEnterInternetCodeModal()">
            <span style="font-size:28px;">⌨️</span>
            <span>Nhập Mã Phòng</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">Vào phòng của bạn bè</span>
          </button>

          <button class="duel-action-btn" style="background:linear-gradient(135deg,#E11D48,#BE123C);" onclick="App.openAiDuelConfigModal()">
            <span style="font-size:28px;">🤖</span>
            <span>Đấu Với AI</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">4 cấp độ: Tập Sự ➔ Siêu Trí Tuệ</span>
          </button>
        </div>

        <!-- Quick Guide Card matching BluetoothDuelLayout.kt -->
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:12px;">
            <div style="font-size:16px;font-weight:900;color:var(--primary);">💡 Cách chơi Đấu Trường 1vs1 Online (2 máy bất kỳ)</div>
            <button class="btn btn-tonal btn-sm" onclick="App.openDuelConnectionGuideModal(0)">📖 Xem hướng dẫn chi tiết</button>
          </div>
          <div class="grid-3">
            <div class="card" style="margin-bottom:0;background:var(--surface-variant);padding:14px;">
              <div style="font-weight:900;color:#0284C7;margin-bottom:4px;">1️⃣ Máy 1 (Chủ phòng)</div>
              <div style="font-size:13px;color:var(--on-surface-variant);line-height:1.5;">
                Bấm nút <strong>"👑 Tạo Phòng Online"</strong> để hệ thống cấp một <strong>Mã phòng 4 chữ số</strong> (VD: 4829).
              </div>
            </div>
            <div class="card" style="margin-bottom:0;background:var(--surface-variant);padding:14px;">
              <div style="font-weight:900;color:#16A34A;margin-bottom:4px;">2️⃣ Máy 2 (Khách)</div>
              <div style="font-size:13px;color:var(--on-surface-variant);line-height:1.5;">
                Bấm nút <strong>"⌨️ Nhập Mã Phòng"</strong> rồi gõ đúng 4 chữ số của Máy 1 để tự động ghép cặp.
              </div>
            </div>
            <div class="card" style="margin-bottom:0;background:var(--surface-variant);padding:14px;">
              <div style="font-weight:900;color:#7C3AED;margin-bottom:4px;">3️⃣ Tùy chỉnh & Chiến đấu</div>
              <div style="font-size:13px;color:var(--on-surface-variant);line-height:1.5;">
                Chủ phòng chọn chế độ chơi, số hiệp, số câu, thời gian suy nghĩ rồi bấm <strong>"BẮT ĐẦU TRẬN ĐẤU ⚔️"</strong>!
              </div>
            </div>
          </div>
        </div>
      </div>
    `;
  },

  renderDuelLobbyWifiTab(isScanning) {
    const d = this.state.duel;
    const rooms = d.discoveredWifiRooms || [];
    return `
      <div>
        <!-- Banner -->
        <div class="card" style="background:linear-gradient(135deg,#0D9488,#15803D);color:#fff;border:none;padding:22px 24px;">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:16px;flex-wrap:wrap;">
            <div style="display:flex;align-items:center;gap:16px;flex:1;">
              <div style="font-size:44px;">📶</div>
              <div style="flex:1;">
                <div style="font-size:19px;font-weight:900;letter-spacing:0.4px;">ĐẤU QUA WI-FI & ĐIỂM PHÁT SÓNG (HOTSPOT / LAN TCP 8888)</div>
                <div style="font-size:13.5px;opacity:0.95;margin-top:4px;">
                  Mã phòng máy bạn: <strong style="background:rgba(255,255,255,0.22);padding:2px 8px;border-radius:6px;">${this.escapeHtml(d.wifiRoomCode)}</strong>
                  • IP nội bộ: <strong style="background:rgba(255,255,255,0.22);padding:2px 8px;border-radius:6px;">${this.escapeHtml(d.localWifiIp)}</strong>
                  ${d.nativeBridgeAvailable ? `<span style="background:rgba(255,255,255,0.22);padding:2px 8px;border-radius:6px;margin-left:6px;font-size:12px;">⚡ Cầu nối LAN Cổng 8888/8889: Đang bật</span>` : ""}
                </div>
              </div>
            </div>
            ${d.nativeBridgeAvailable ? (d.firewallReady ? `
              <span class="badge" style="background:rgba(255,255,255,0.22);color:#fff;padding:7px 12px;font-size:12px;">
                🛡️ Tường lửa LAN 8888: Đã mở ✅
              </span>
            ` : `
              <button class="btn btn-sm" style="background:#FDE047;color:#1E1B4B;font-weight:900;" onclick="App.openNativeLanFirewall()">
                🛡️ Mở Cổng Tường Lửa LAN (1 chạm)
              </button>
            `) : ""}
          </div>
        </div>

        <!-- 3 Action Buttons matching BluetoothDuelLayout.kt -->
        <div class="duel-action-grid">
          <button class="duel-action-btn" style="background:linear-gradient(135deg,#0D9488,#0F766E);" onclick="App.startHostingWifiRoom()">
            <span style="font-size:28px;">👑</span>
            <span>Tạo Phòng Wi-Fi</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">Mã phòng: ${this.escapeHtml(d.wifiRoomCode)} (${this.escapeHtml(d.localWifiIp)})</span>
          </button>

          <button class="duel-action-btn" style="background:linear-gradient(135deg,${isScanning ? "#EF4444,#DC2626" : "#16A34A,#15803D"});" onclick="App.toggleWifiRoomScan()">
            <span style="font-size:28px;">${isScanning ? "📡" : "🔍"}</span>
            <span>${isScanning ? "Dừng Quét" : "Quét Phòng"}</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">${isScanning ? "Đang dò cổng 8888/8889..." : "Quét tự động toàn mạng LAN"}</span>
          </button>

          <button class="duel-action-btn" style="background:linear-gradient(135deg,#EA580C,#C2410C);" onclick="App.openEnterWifiIpOrCodeModal()">
            <span style="font-size:28px;">⌨️</span>
            <span>Nhập IP / Mã</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">Nhập mã 4 số hoặc địa chỉ IP</span>
          </button>
        </div>

        <!-- Discovered Wi-Fi Rooms Section -->
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:12px;">
            <div>
              <div style="font-size:16px;font-weight:900;color:var(--primary);">
                📶 Danh sách phòng Wi-Fi / Hotspot tìm thấy (${rooms.length})
              </div>
              <div style="font-size:12px;color:var(--on-surface-variant);">
                Tương thích 100% với Android &amp; PC (TCP cổng 8888 • UDP cổng 8889 • Hotspot 192.168.43.1 / 192.168.137.1)
              </div>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button class="btn btn-tonal btn-sm" onclick="App.openDuelConnectionGuideModal(1)">📖 Hướng dẫn Wi-Fi</button>
              <button class="btn btn-primary btn-sm" style="background:#E11D48;" onclick="App.openAiDuelConfigModal()">🤖 Đấu Tập Với AI</button>
            </div>
          </div>

          ${rooms.length === 0 ? `
            <div style="padding:28px 16px;text-align:center;background:var(--surface-variant);border-radius:14px;">
              <div style="font-size:38px;">${isScanning ? "📡" : "📶"}</div>
              <div style="font-weight:800;font-size:14.5px;margin-top:6px;">
                ${isScanning ? "Đang quét tìm phòng đấu trong mạng Wi-Fi / Hotspot (Cổng 8888)..." : "Chưa có phòng Wi-Fi nào được phát hiện"}
              </div>
              <div style="font-size:12.5px;color:var(--on-surface-variant);max-width:560px;margin:6px auto 14px;">
                Máy 1 bấm <strong>"👑 Tạo Phòng Wi-Fi"</strong>. Máy 2 bấm <strong>"🔍 Quét Phòng"</strong> hoặc bấm <strong>"⌨️ Nhập IP / Mã"</strong> để gõ mã 4 số (hoặc IP) hiển thị trên Máy 1!
              </div>
              <div style="display:flex;justify-content:center;gap:10px;flex-wrap:wrap;">
                <button class="btn btn-sm btn-primary" onclick="App.toggleWifiRoomScan()">🔍 Quét Phòng LAN Ngay</button>
                <button class="btn btn-sm btn-secondary" onclick="App.openEnterWifiIpOrCodeModal()">⌨️ Nhập Mã Phòng / IP</button>
              </div>
            </div>
          ` : `
            <div style="display:flex;flex-direction:column;gap:10px;">
              ${rooms.map(r => `
                <div class="card" style="margin-bottom:0;padding:14px 18px;display:flex;justify-content:space-between;align-items:center;gap:12px;border-left:5px solid #0D9488;">
                  <div style="display:flex;align-items:center;gap:12px;">
                    <div style="width:44px;height:44px;border-radius:12px;background:rgba(13,148,136,0.14);color:#0D9488;display:flex;align-items:center;justify-content:center;font-size:22px;">📶</div>
                    <div>
                      <div style="font-weight:900;font-size:15px;">${this.escapeHtml(r.name)}</div>
                      <div style="font-size:12px;color:var(--on-surface-variant);">
                        Mã phòng: <strong>${this.escapeHtml(r.roomCode)}</strong> • IP: <code>${this.escapeHtml(r.address)}:${r.port || 8888}</code>
                      </div>
                    </div>
                  </div>
                  <button class="btn btn-primary btn-sm" style="background:#0D9488;" onclick="App.connectToDiscoveredRoom('${this.escapeHtml(r.address || r.roomCode)}', '${this.escapeHtml(r.name).replace(/'/g, "\\'")}', 'WIFI')">
                    Kết nối ⚔️
                  </button>
                </div>
              `).join("")}
            </div>
          `}
        </div>
      </div>
    `;
  },

  renderDuelLobbyBluetoothTab(isScanning) {
    const d = this.state.duel;
    const devices = d.discoveredBtDevices || [];
    return `
      <div>
        <!-- Banner -->
        <div class="card" style="background:linear-gradient(135deg,#4F46E5,#7C3AED);color:#fff;border:none;padding:22px 24px;">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:16px;flex-wrap:wrap;">
            <div style="display:flex;align-items:center;gap:16px;flex:1;">
              <div style="font-size:44px;">📡</div>
              <div style="flex:1;">
                <div style="font-size:19px;font-weight:900;letter-spacing:0.4px;">ĐẤU TRỰC TIẾP QUA BLUETOOTH RFCOMM (ANDROID &amp; WINDOWS)</div>
                <div style="font-size:13.5px;opacity:0.95;margin-top:4px;">
                  ${d.btRadioName
                    ? `Bluetooth máy bạn: <strong style="background:rgba(255,255,255,0.22);padding:2px 8px;border-radius:6px;">${this.escapeHtml(d.btRadioName)} (${this.escapeHtml(d.btRadioAddress)})</strong> • Sẵn sàng nhận &amp; gửi lời thách đấu!`
                    : `Mở sảnh chờ Bluetooth hoặc quét tìm thiết bị ở gần để gửi lời mời thách đấu trực tiếp!`}
                </div>
              </div>
            </div>
            <button class="btn btn-sm" style="background:rgba(255,255,255,0.2);color:#fff;border:1px solid rgba(255,255,255,0.4);" onclick="App.openWindowsBluetoothSettings()">
              ⚙️ Cài đặt Bluetooth Windows
            </button>
          </div>
        </div>

        <!-- 3 Action Buttons matching BluetoothDuelLayout.kt -->
        <div class="duel-action-grid">
          <button class="duel-action-btn" style="background:linear-gradient(135deg,#4F46E5,#4338CA);" onclick="App.startHostingBluetoothLobby()">
            <span style="font-size:28px;">👑</span>
            <span>Mở Sảnh Chờ</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">Chờ điện thoại / máy tính thách đấu</span>
          </button>

          <button class="duel-action-btn" style="background:linear-gradient(135deg,${isScanning ? "#EF4444,#DC2626" : "#0D9488,#0F766E"});" onclick="App.toggleBluetoothDeviceScan()">
            <span style="font-size:28px;">${isScanning ? "📡" : "🔍"}</span>
            <span>${isScanning ? "Dừng Quét" : "Quét Máy"}</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">${isScanning ? "Đang dò sóng Bluetooth..." : "Tìm điện thoại & máy tính gần"}</span>
          </button>

          <button class="duel-action-btn" style="background:linear-gradient(135deg,#E11D48,#BE123C);" onclick="App.openAiDuelConfigModal()">
            <span style="font-size:28px;">🤖</span>
            <span>Đấu Với AI</span>
            <span style="font-size:11.5px;font-weight:600;opacity:0.9;">Luyện phản xạ 4 cấp độ</span>
          </button>
        </div>

        <!-- Discovered Bluetooth Devices Section -->
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:12px;">
            <div>
              <div style="font-size:16px;font-weight:900;color:var(--primary);">
                📡 Thiết bị Bluetooth đã ghép đôi &amp; phát hiện gần đây (${devices.length})
              </div>
              <div style="font-size:12px;color:var(--on-surface-variant);">
                Hãy mở mục "Đấu Trường 1vs1 ➔ tab 📡 Bluetooth" trên máy đối thủ rồi nhấn <strong>"Thách đấu ⚔️"</strong>!
              </div>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button class="btn btn-tonal btn-sm" onclick="App.openWindowsBluetoothSettings()">🔗 Ghép đôi thiết bị mới</button>
              <button class="btn btn-tonal btn-sm" onclick="App.openDuelConnectionGuideModal(2)">📖 Hướng dẫn Bluetooth</button>
            </div>
          </div>

          ${devices.length === 0 ? `
            <div style="padding:28px 16px;text-align:center;background:var(--surface-variant);border-radius:14px;">
              <div style="font-size:38px;">${isScanning ? "📡" : "📱"}</div>
              <div style="font-weight:800;font-size:14.5px;margin-top:6px;">
                ${isScanning ? "Đang phát sóng quét các thiết bị Bluetooth gần bạn..." : "Chưa tìm thấy thiết bị Bluetooth nào trong danh sách"}
              </div>
              <div style="font-size:12.5px;color:var(--on-surface-variant);max-width:540px;margin:6px auto 14px;">
                Hãy bật Bluetooth trên cả 2 máy, ghép đôi 1 lần trong Cài đặt Bluetooth Windows, sau đó bấm <strong>"🔍 Quét Máy"</strong> và nhấn <strong>"Thách đấu ⚔️"</strong>!
              </div>
              <div style="display:flex;justify-content:center;gap:10px;flex-wrap:wrap;">
                <button class="btn btn-sm btn-primary" onclick="App.toggleBluetoothDeviceScan()">🔍 Quét Thiết Bị Ngay</button>
                <button class="btn btn-sm btn-secondary" onclick="App.openWindowsBluetoothSettings()">⚙️ Mở Cài Đặt Bluetooth Windows</button>
              </div>
            </div>
          ` : `
            <div style="display:flex;flex-direction:column;gap:10px;">
              ${devices.map(dev => {
                const icon = dev.deviceType === "PHONE" ? "📱" : dev.deviceType === "PC" ? "💻" : dev.deviceType === "AUDIO" ? "🎧" : "📡";
                const typeBadge = dev.deviceType === "PHONE"
                  ? "Điện thoại / Máy tính bảng"
                  : dev.deviceType === "PC"
                  ? "Máy tính Windows"
                  : dev.deviceType === "AUDIO"
                  ? "Thiết bị âm thanh"
                  : "Thiết bị Bluetooth";
                return `
                  <div class="card" style="margin-bottom:0;padding:14px 18px;display:flex;justify-content:space-between;align-items:center;gap:12px;border-left:5px solid ${dev.deviceType === "PHONE" || dev.deviceType === "PC" ? "#4F46E5" : "#94A3B8"};">
                    <div style="display:flex;align-items:center;gap:12px;">
                      <div style="width:44px;height:44px;border-radius:12px;background:rgba(79,70,229,0.14);color:#4F46E5;display:flex;align-items:center;justify-content:center;font-size:22px;">${icon}</div>
                      <div>
                        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                          <span style="font-weight:900;font-size:15px;">${this.escapeHtml(dev.name)}</span>
                          <span class="badge" style="background:var(--surface-variant);color:var(--on-surface-variant);font-size:11px;">${typeBadge}</span>
                          ${dev.isBonded ? `<span class="badge" style="background:rgba(22,163,74,0.14);color:#15803D;font-size:11px;">🔗 Đã ghép đôi</span>` : `<span class="badge" style="background:rgba(2,132,199,0.14);color:#0284C7;font-size:11px;">📡 Thiết bị lân cận</span>`}
                        </div>
                        <div style="font-size:12px;color:var(--on-surface-variant);margin-top:2px;">
                          Địa chỉ MAC: <code>${this.escapeHtml(dev.address)}</code> • Giao thức: RFCOMM 1vs1
                        </div>
                      </div>
                    </div>
                    <button class="btn btn-primary btn-sm" style="background:#4F46E5;" onclick="App.sendBluetoothChallenge('${this.escapeHtml(dev.roomCode || dev.address)}', '${this.escapeHtml(dev.name).replace(/'/g, "\\'")}', '${this.escapeHtml(dev.address)}')">
                      Thách đấu ⚔️
                    </button>
                  </div>
                `;
              }).join("")}
            </div>
          `}
        </div>
      </div>
    `;
  },

  // --- WAITING SCREEN (100% Parity with DuelWaitingScreen in BluetoothDuelLayout.kt) ---
  renderDuelWaiting() {
    const d = this.state.duel;
    const isConnected = d.connectionState === "CONNECTED";
    const medium = d.connectionMedium || "ONLINE";
    const displayCode = medium === "ONLINE" ? (d.internetRoomCode || d.roomCode) : (d.wifiRoomCode || d.roomCode);

    return `
      <div>
        <!-- Top Status & Room Code Card -->
        <div class="card" style="text-align:center;padding:24px 20px;">
          <div style="width:84px;height:84px;border-radius:50%;margin:0 auto 10px;display:flex;align-items:center;justify-content:center;font-size:40px;background:${isConnected ? "rgba(22,163,74,0.15)" : "var(--primary-container)"};border:2.5px solid ${isConnected ? "var(--success)" : "var(--primary)"};" class="pulse-anim">
            ${isConnected ? "✅" : medium === "ONLINE" ? "🌐" : medium === "WIFI" ? "📶" : "📡"}
          </div>
          <h2 style="font-size:21px;font-weight:900;color:${isConnected ? "var(--success)" : "var(--on-surface)"};">
            ${isConnected ? `Đã kết nối với: ${this.escapeHtml(d.opponentName)}!` : this.escapeHtml(d.statusMessage)}
          </h2>
          <div style="font-size:13px;color:var(--on-surface-variant);margin-top:4px;">
            ${isConnected
              ? (d.isHost ? "Đối thủ đã sẵn sàng trong phòng! Hãy kiểm tra cài đặt bên dưới rồi bấm BẮT ĐẦU TRẬN ĐẤU ⚔️" : "Đang chờ Chủ phòng thiết lập cài đặt và bắt đầu trận đấu...")
              : "Hệ thống đang lắng nghe kết nối thời gian thực (MQTT Cloud + ntfy.sh + LAN/Bluetooth)..."}
          </div>

          ${displayCode ? `
            <div style="max-width:460px;margin:16px auto 0;padding:16px 22px;border-radius:18px;background:${medium === "ONLINE" ? "rgba(2,132,199,0.1)" : "rgba(13,148,136,0.1)"};border:2px solid ${medium === "ONLINE" ? "#0284C7" : "#0D9488"};">
              <div style="font-size:12px;font-weight:900;color:${medium === "ONLINE" ? "#0284C7" : "#0D9488"};letter-spacing:0.6px;">
                ${medium === "ONLINE" ? "🔑 MÃ PHÒNG ONLINE (4 SỐ)" : medium === "WIFI" ? "🔑 MÃ PHÒNG WI-FI (4 SỐ)" : "🔑 MÃ SẢNH BLUETOOTH"}
              </div>
              <div style="font-size:40px;font-weight:900;letter-spacing:8px;margin:6px 0;color:var(--on-surface);">
                ${this.escapeHtml(displayCode)}
              </div>
              ${medium === "WIFI" ? `<div style="font-size:12px;color:var(--on-surface-variant);margin-bottom:8px;">Hoặc nhập trực tiếp IP: <strong>${this.escapeHtml(d.localWifiIp)}</strong></div>` : ""}
              <div style="display:flex;justify-content:center;gap:8px;margin-top:6px;">
                <button class="btn btn-sm btn-tonal" onclick="navigator.clipboard?.writeText('${this.escapeHtml(displayCode)}'); App.toast('📋 Đã sao chép mã phòng: ${this.escapeHtml(displayCode)}');">
                  📋 Sao chép mã phòng
                </button>
              </div>
            </div>
          ` : ""}
        </div>

        <div class="grid-2">
          <!-- Left Column: 5 Game Modes Selection -->
          <div class="card">
            <div style="font-size:16px;font-weight:900;color:var(--primary);margin-bottom:10px;">
              🎮 Chọn chế độ thi đấu (5 Chế độ):
            </div>
            <div style="display:flex;flex-direction:column;gap:8px;">
              ${this.DUEL_GAME_MODES.map(m => {
                const selected = d.gameMode === m.id;
                return `
                  <div class="card card-clickable" style="margin-bottom:0;padding:12px 14px;border:2px solid ${selected ? "var(--primary)" : "var(--outline-variant)"};background:${selected ? "var(--primary-container)" : "var(--surface)"};display:flex;align-items:center;gap:12px;"
                    onclick="${d.isHost ? `App.selectDuelGameMode('${m.id}')` : ""}">
                    <span style="font-size:24px;">${m.emoji}</span>
                    <div style="flex:1;">
                      <div style="font-weight:900;font-size:14px;">${this.escapeHtml(m.title)}</div>
                      <div style="font-size:12px;color:var(--on-surface-variant);">${this.escapeHtml(m.desc)}</div>
                    </div>
                    ${selected ? `<span style="font-size:16px;">✅</span>` : ""}
                  </div>
                `;
              }).join("")}
            </div>
          </div>

          <!-- Right Column: Host Match Settings (Rounds, Questions/Round, Time/Question, Distribution Mode) -->
          <div class="card">
            <div style="font-size:16px;font-weight:900;color:var(--primary);margin-bottom:12px;">
              ⚙️ Cài đặt trận đấu ${d.isHost ? "(Chủ phòng tùy chỉnh)" : "(Đồng bộ từ Chủ phòng)"}
            </div>

            <!-- 1. Rounds per Match -->
            <div style="margin-bottom:14px;">
              <label class="field-label">1. Số hiệp đấu (Hiện tại: ${d.roundsPerMatch} hiệp):</label>
              <div class="chip-row">
                ${[1, 3, 5, 7, 10].map(r => `
                  <button class="chip ${d.roundsPerMatch === r ? "active" : ""}" ${d.isHost ? "" : "disabled"}
                    onclick="App.updateDuelHostConfig({ roundsPerMatch: ${r} })">${r} Hiệp</button>
                `).join("")}
              </div>
              ${d.isHost ? `
                <div style="display:flex;gap:8px;align-items:center;margin-top:6px;">
                  <input type="number" min="1" max="20" class="input" style="padding:6px 10px;font-size:13px;"
                    placeholder="Hoặc nhập số hiệp tùy chỉnh (1 - 20)..."
                    onchange="App.updateDuelHostConfig({ roundsPerMatch: Math.max(1, Math.min(20, parseInt(this.value,10)||5)) })" />
                </div>
              ` : ""}
            </div>

            <!-- 2. Questions per Round -->
            <div style="margin-bottom:14px;">
              <label class="field-label">2. Số câu hỏi mỗi hiệp (1 - 50 câu) • Hiện tại: ${d.questionsPerRound} câu/hiệp:</label>
              <div class="chip-row">
                ${[1, 2, 3, 5, 10].map(qCnt => `
                  <button class="chip ${d.questionsPerRound === qCnt ? "active" : ""}" ${d.isHost ? "" : "disabled"}
                    onclick="App.updateDuelHostConfig({ questionsPerRound: ${qCnt} })">${qCnt} câu</button>
                `).join("")}
              </div>
              ${d.isHost ? `
                <div style="display:flex;gap:8px;align-items:center;margin-top:6px;">
                  <button class="btn btn-sm btn-tonal" onclick="App.updateDuelHostConfig({ questionsPerRound: Math.max(1, App.state.duel.questionsPerRound - 1) })">➖</button>
                  <input type="number" min="1" max="50" class="input" style="text-align:center;font-weight:800;padding:6px 10px;"
                    value="${d.questionsPerRound}"
                    onchange="App.updateDuelHostConfig({ questionsPerRound: Math.max(1, Math.min(50, parseInt(this.value,10)||1)) })" />
                  <button class="btn btn-sm btn-tonal" onclick="App.updateDuelHostConfig({ questionsPerRound: Math.min(50, App.state.duel.questionsPerRound + 1) })">➕</button>
                </div>
              ` : ""}
            </div>

            <!-- 3. Time per Question -->
            <div style="margin-bottom:14px;">
              <label class="field-label">3. Thời gian suy nghĩ mỗi câu (3 - 120 giây) • Hiện tại: ${d.timePerQuestionSec}s/câu:</label>
              <div class="chip-row">
                ${[5, 8, 10, 15, 20, 30].map(sec => `
                  <button class="chip ${d.timePerQuestionSec === sec ? "active" : ""}" ${d.isHost ? "" : "disabled"}
                    onclick="App.updateDuelHostConfig({ timePerQuestionSec: ${sec} })">${sec}s</button>
                `).join("")}
              </div>
              ${d.isHost ? `
                <div style="display:flex;gap:8px;align-items:center;margin-top:6px;">
                  <button class="btn btn-sm btn-tonal" onclick="App.updateDuelHostConfig({ timePerQuestionSec: Math.max(3, App.state.duel.timePerQuestionSec - 1) })">➖</button>
                  <input type="number" min="3" max="120" class="input" style="text-align:center;font-weight:800;padding:6px 10px;"
                    value="${d.timePerQuestionSec}"
                    onchange="App.updateDuelHostConfig({ timePerQuestionSec: Math.max(3, Math.min(120, parseInt(this.value,10)||10)) })" />
                  <button class="btn btn-sm btn-tonal" onclick="App.updateDuelHostConfig({ timePerQuestionSec: Math.min(120, App.state.duel.timePerQuestionSec + 1) })">➕</button>
                </div>
              ` : ""}
            </div>

            <!-- 4. Question Distribution Mode -->
            <div style="margin-bottom:14px;">
              <label class="field-label">4. Phân phối câu hỏi giữa 2 máy:</label>
              <div style="display:flex;flex-direction:column;gap:6px;">
                ${this.DUEL_DISTRIBUTION_MODES.map(dm => {
                  const isSel = d.distributionMode === dm.id;
                  return `
                    <div class="card card-clickable" style="margin-bottom:0;padding:9px 12px;border:1.5px solid ${isSel ? "var(--primary)" : "var(--outline-variant)"};background:${isSel ? "var(--primary-container)" : "var(--surface)"};display:flex;align-items:center;gap:10px;"
                      onclick="${d.isHost ? `App.updateDuelHostConfig({ distributionMode: '${dm.id}' })` : ""}">
                      <span style="font-size:18px;">${dm.emoji}</span>
                      <div style="flex:1;">
                        <div style="font-weight:800;font-size:13px;">${this.escapeHtml(dm.title)}</div>
                        <div style="font-size:11px;color:var(--on-surface-variant);">${this.escapeHtml(dm.desc)}</div>
                      </div>
                      ${isSel ? `<span>✅</span>` : ""}
                    </div>
                  `;
                }).join("")}
              </div>
            </div>

            <!-- Summary Pill -->
            <div style="padding:10px 14px;border-radius:12px;background:var(--primary-container);color:var(--on-primary-container);font-weight:800;font-size:12.5px;text-align:center;">
              📋 Tổng kết: ${d.roundsPerMatch} hiệp × ${d.questionsPerRound} câu/hiệp = ${d.roundsPerMatch * d.questionsPerRound} câu • Thời gian: ${d.timePerQuestionSec}s/câu
            </div>
          </div>
        </div>

        <!-- Bottom Action Bar -->
        <div class="card" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
          <button class="btn btn-danger" onclick="App.exitDuelLobby(); App.render();">
            ✕ Hủy & Quay Lại Sảnh
          </button>

          <div style="display:flex;gap:10px;flex-wrap:wrap;">
            ${!isConnected ? `
              <button class="btn btn-tonal" onclick="App.startBotDuelWithCurrentSettings()">
                🤖 Đấu Ngay Với Bot AI (Dùng cài đặt này)
              </button>
            ` : ""}
            ${d.isHost ? `
              <button class="btn btn-success btn-lg" ${isConnected ? "" : "disabled"} onclick="App.hostStartConnectedMatch()">
                ⚔️ BẮT ĐẦU TRẬN ĐẤU NGAY!
              </button>
            ` : `
              <span class="badge" style="background:var(--primary-container);color:var(--on-primary-container);padding:10px 16px;font-size:13.5px;">
                ⏳ Đang chờ Chủ phòng bấm Bắt đầu trận đấu...
              </span>
            `}
          </div>
        </div>
      </div>
    `;
  },

  renderDuelCountdown() {
    const d = this.state.duel;
    const modeObj = this.DUEL_GAME_MODES.find(m => m.id === d.gameMode) || this.DUEL_GAME_MODES[0];
    return `
      <div class="duel-arena-banner" style="padding:54px 24px;">
        <div class="badge" style="background:rgba(255,255,255,0.16);color:#FDE047;font-size:13px;padding:6px 14px;margin-bottom:12px;">
          ${modeObj.emoji} CHẾ ĐỘ: ${this.escapeHtml(modeObj.title.toUpperCase())}
        </div>
        <div style="font-size:24px;font-weight:900;margin:8px 0;">
          🛡️ ${this.escapeHtml(d.playerName)} <span style="color:#FBBF24;margin:0 10px;">⚡ VS ⚡</span> ⚔️ ${this.escapeHtml(d.opponentName)}
        </div>
        <div style="font-size:88px;font-weight:900;color:#FBBF24;margin:14px 0;text-shadow:0 6px 24px rgba(251,191,36,0.45);">
          ${d.countdownNumber > 0 ? d.countdownNumber : "CHIẾN!"}
        </div>
        <div style="font-size:14.5px;font-weight:700;opacity:0.92;">
          ${this.escapeHtml(d.roundNotification || "Hãy sẵn sàng phản xạ nhanh nhất!")}
        </div>
      </div>
    `;
  },

  renderDuelRoundRecap() {
    const d = this.state.duel;
    const recap = d.roundRecap || {
      roundNumber: d.currentRound,
      playerRoundWon: d.playerRoundDamageDealt >= d.opponentRoundDamageDealt,
      playerDamageDealt: d.playerRoundDamageDealt,
      opponentDamageDealt: d.opponentRoundDamageDealt,
      message: d.roundNotification
    };
    const isWin = recap.playerRoundWon === true;
    const isLoss = recap.playerRoundWon === false;
    const badgeColor = isWin ? "#16A34A" : isLoss ? "#DC2626" : "#D97706";
    const headline = isWin
      ? `🏆 THẮNG HIỆP ${recap.roundNumber}!`
      : isLoss
      ? `💥 THUA HIỆP ${recap.roundNumber}`
      : `⚡ HIỆP ${recap.roundNumber} HÒA!`;

    return `
      <div class="card" style="text-align:center;padding:36px 24px;border:2.5px solid ${badgeColor};">
        <div style="font-size:64px;">${isWin ? "🎉" : isLoss ? "💪" : "🤝"}</div>
        <h2 style="font-size:28px;font-weight:900;color:${badgeColor};margin-top:8px;">${headline}</h2>
        <p style="font-size:15px;font-weight:700;color:var(--on-surface);margin:10px 0 20px;">
          ${this.escapeHtml(recap.message)}
        </p>

        <div class="grid-2" style="max-width:620px;margin:0 auto 20px;">
          <div class="card" style="margin-bottom:0;background:rgba(22,163,74,0.1);border-color:rgba(22,163,74,0.3);">
            <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);">Sát thương bạn gây ra</div>
            <div style="font-size:24px;font-weight:900;color:#16A34A;margin-top:4px;">-${recap.playerDamageDealt} HP</div>
          </div>
          <div class="card" style="margin-bottom:0;background:rgba(220,38,38,0.1);border-color:rgba(220,38,38,0.3);">
            <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);">Sát thương đối thủ gây ra</div>
            <div style="font-size:24px;font-weight:900;color:#DC2626;margin-top:4px;">-${recap.opponentDamageDealt} HP</div>
          </div>
        </div>

        <div style="font-size:14px;font-weight:800;color:var(--primary);">
          ❤️ Máu hiện tại: Bạn ${d.playerHp} HP • Đối thủ ${d.opponentHp} HP
        </div>
        <div style="font-size:12.5px;color:var(--on-surface-variant);margin-top:8px;">
          ⏳ Đang chuẩn bị bước sang hiệp tiếp theo...
        </div>
      </div>
    `;
  },

  renderDuelBattle() {
    const d = this.state.duel;
    const q = d.currentQuestion;
    if (!q) return "";
    const qMode = q.mode || d.gameMode || "FAST_CHOICE";
    const modeObj = this.DUEL_GAME_MODES.find(m => m.id === qMode) || this.DUEL_GAME_MODES[0];

    return `
      <div>
        <!-- Battle HUD Banner -->
        <div class="duel-arena-banner">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:18px;flex-wrap:wrap;">
            <!-- Player HP -->
            <div style="flex:1;min-width:220px;text-align:left;">
              <div style="display:flex;justify-content:space-between;font-weight:900;font-size:14.5px;">
                <span>🛡️ ${this.escapeHtml(d.playerName)} (Bạn)</span>
                <span style="color:#4ADE80;">${d.playerHp} / 100 HP</span>
              </div>
              <div class="hp-bar-track">
                <div class="hp-bar-fill" style="width:${d.playerHp}%;background:linear-gradient(90deg,#22C55E,#10B981);"></div>
              </div>
              <div style="font-size:11.5px;margin-top:4px;opacity:0.88;">
                ${d.hasAnswered ? "✅ Đã chốt đáp án" : "⏳ Đang suy nghĩ..."}
              </div>
            </div>

            <!-- Center Round & Countdown Timer -->
            <div style="text-align:center;padding:0 14px;">
              <div style="display:flex;gap:6px;justify-content:center;align-items:center;margin-bottom:4px;">
                <span class="badge" style="background:#FBBF24;color:#1E1B4B;font-size:12px;">
                  HIỆP ${d.currentRound}/${d.roundsPerMatch}
                </span>
                <span class="badge" style="background:rgba(255,255,255,0.2);color:#fff;font-size:12px;">
                  Câu ${d.currentQuestionInRound}/${d.questionsPerRound}
                </span>
              </div>
              <div style="font-size:30px;font-weight:900;color:${d.roundTimeRemaining <= 3 ? "#F87171" : "#FFFFFF"};">
                ⏱️ ${d.roundTimeRemaining}s
              </div>
            </div>

            <!-- Opponent HP -->
            <div style="flex:1;min-width:220px;text-align:right;">
              <div style="display:flex;justify-content:space-between;font-weight:900;font-size:14.5px;">
                <span style="color:#FCA5A5;">${d.opponentHp} / 100 HP</span>
                <span>⚔️ ${this.escapeHtml(d.opponentName)}</span>
              </div>
              <div class="hp-bar-track">
                <div class="hp-bar-fill" style="width:${d.opponentHp}%;background:linear-gradient(90deg,#EF4444,#F97316);"></div>
              </div>
              <div style="font-size:11.5px;margin-top:4px;opacity:0.88;">
                ${d.opponentHasAnswered ? "⚡ Đối thủ đã chốt đáp án!" : "⏳ Đối thủ đang chọn..."}
              </div>
            </div>
          </div>

          ${d.floatingEmote ? `
            <div style="margin-top:10px;display:inline-block;padding:5px 14px;border-radius:99px;background:rgba(251,191,36,0.22);border:1px solid #FBBF24;font-size:14px;font-weight:900;color:#FDE047;">
              💬 ${this.escapeHtml(d.floatingEmote)}
            </div>
          ` : ""}
        </div>

        <!-- Notification Banner -->
        <div style="margin-bottom:14px;padding:11px 16px;border-radius:12px;background:var(--primary-container);color:var(--on-primary-container);font-weight:800;font-size:14px;text-align:center;">
          ${this.escapeHtml(d.roundNotification || `${modeObj.emoji} ${modeObj.title}: Hãy chọn đáp án đúng và nhanh nhất!`)}
        </div>

        <!-- Question Card by Mode (StandardMultipleChoice, TrueFalse, WordScramble) -->
        <div class="card" style="text-align:center;padding:28px 24px;">
          <div style="display:flex;justify-content:center;gap:8px;margin-bottom:12px;">
            <span class="badge" style="background:var(--primary);color:#fff;font-size:12px;padding:5px 12px;">
              ${modeObj.emoji} ${this.escapeHtml(modeObj.title)}
            </span>
          </div>

          ${qMode === "WORD_SCRAMBLE" ? `
            <div style="font-size:13px;font-weight:800;color:var(--on-surface-variant);margin-bottom:8px;">
              🧩 GIẢI MÃ CÁC CHỮ CÁI BỊ XÁO TRỘN:
            </div>
            <div style="display:inline-block;padding:14px 24px;border-radius:16px;background:var(--surface-variant);border:2px dashed var(--primary);font-size:28px;font-weight:900;letter-spacing:4px;color:var(--primary);margin-bottom:10px;">
              ${this.escapeHtml(q.promptQuestion)}
            </div>
            <div style="font-size:16px;font-weight:800;color:var(--success);margin-bottom:18px;">
              💡 ${this.escapeHtml(q.promptSubtitle)}
            </div>
          ` : qMode === "TRUE_FALSE" ? `
            <div style="font-size:13px;font-weight:800;color:var(--on-surface-variant);margin-bottom:8px;">
              ⚖️ PHÁN ĐOÁN NHANH CẶP TỪ VỰNG - NGHĨA:
            </div>
            <div style="padding:18px 22px;border-radius:16px;background:var(--surface-variant);border:2px solid var(--outline);font-size:24px;font-weight:900;color:var(--primary);margin-bottom:8px;">
              ${this.escapeHtml(q.promptQuestion)}
            </div>
            <div style="font-size:14px;color:var(--on-surface-variant);margin-bottom:18px;">
              ${this.escapeHtml(q.promptSubtitle)}
            </div>
          ` : `
            <div style="font-size:34px;font-weight:900;color:var(--primary);margin:6px 0;">
              ${this.escapeHtml(q.promptQuestion)}
            </div>
            ${q.promptSubtitle ? `<div style="font-size:15px;color:var(--on-surface-variant);margin-bottom:18px;">${this.escapeHtml(q.promptSubtitle)}</div>` : ""}
          `}

          <!-- Options Grid -->
          <div class="grid-2" style="gap:14px;margin-top:8px;">
            ${(q.options || []).map((opt, idx) => {
              let btnCls = "btn-tonal";
              let extraStyle = "";
              if (d.isQuestionResolved) {
                if (opt === q.correctAnswer) btnCls = "btn-success";
                else if (opt === d.selectedOption) btnCls = "btn-danger";
              } else if (d.selectedOption === opt) {
                btnCls = "btn-primary";
              } else if (qMode === "TRUE_FALSE") {
                const isTrueBtn = opt === "ĐÚNG" || opt.startsWith("ĐÚNG");
                extraStyle = isTrueBtn
                  ? "background:rgba(22,163,74,0.14);color:#15803D;border:2px solid #22C55E;"
                  : "background:rgba(220,38,38,0.14);color:#B91C1C;border:2px solid #EF4444;";
              }
              const prefix = qMode === "TRUE_FALSE"
                ? (opt.startsWith("ĐÚNG") ? "⭕ " : "❌ ")
                : `${["A", "B", "C", "D"][idx] || "•"}. `;

              return `
                <button class="btn ${btnCls} btn-lg" style="min-height:68px;font-size:16px;white-space:normal;${extraStyle}"
                  ${d.hasAnswered ? "disabled" : ""}
                  onclick="App.submitDuelAnswer('${this.escapeHtml(opt).replace(/'/g, "\\'")}')">
                  ${prefix}${this.escapeHtml(opt)}
                </button>
              `;
            }).join("")}
          </div>

          ${d.isQuestionResolved && q.explanation ? `
            <div style="margin-top:14px;font-size:13.5px;font-weight:700;color:var(--on-surface-variant);">
              📘 Giải thích: ${this.escapeHtml(q.explanation)}
            </div>
          ` : ""}

          <!-- Emote Bar matching BluetoothDuelLayout.kt -->
          <div style="display:flex;justify-content:center;align-items:center;gap:8px;margin-top:20px;flex-wrap:wrap;">
            <span style="font-size:12px;font-weight:700;color:var(--on-surface-variant);">Thả biểu cảm:</span>
            ${["😎", "🔥", "😂", "😱", "👏", "💪"].map(em => `
              <button class="btn btn-sm btn-tonal" style="font-size:16px;padding:5px 11px;" onclick="App.sendDuelEmote('${em}')">${em}</button>
            `).join("")}
          </div>
        </div>
      </div>
    `;
  },

  renderDuelMatchOver() {
    const d = this.state.duel;
    return `
      <div class="card" style="text-align:center;padding:40px 24px;">
        <div style="font-size:74px;">${d.isWinner ? "🏆" : "💔"}</div>
        <h2 style="font-size:28px;font-weight:900;color:${d.isWinner ? "var(--success)" : "var(--error)"};margin-top:8px;">
          ${this.escapeHtml(d.finalTitle)}
        </h2>
        <p style="font-size:15px;font-weight:700;color:var(--on-surface-variant);margin:8px 0 18px;">
          ${this.escapeHtml(d.roundNotification)}
        </p>

        <div class="card" style="max-width:480px;margin:0 auto 20px;background:var(--surface-variant);display:flex;justify-content:space-around;align-items:center;">
          <div>
            <div style="font-size:12.5px;color:var(--on-surface-variant);">🛡️ ${this.escapeHtml(d.playerName)}</div>
            <div style="font-size:24px;font-weight:900;color:#16A34A;">${d.playerHp} HP</div>
          </div>
          <div style="font-size:20px;font-weight:900;color:var(--on-surface-variant);">VS</div>
          <div>
            <div style="font-size:12.5px;color:var(--on-surface-variant);">⚔️ ${this.escapeHtml(d.opponentName)}</div>
            <div style="font-size:24px;font-weight:900;color:#DC2626;">${d.opponentHp} HP</div>
          </div>
        </div>

        <div style="display:flex;justify-content:center;gap:14px;margin-bottom:26px;flex-wrap:wrap;">
          <span class="stat-pill level-pill">⭐ +${d.earnedXp} XP</span>
          <span class="stat-pill coins-pill">🪙 +${d.earnedCoins} Xu Vàng</span>
        </div>

        <div style="display:flex;justify-content:center;gap:12px;flex-wrap:wrap;">
          <button class="btn btn-tonal btn-lg" onclick="App.exitDuelLobby(); App.render();">🚪 Về Sảnh Đấu Trường</button>
          <button class="btn btn-primary btn-lg" onclick="App.rematchDuel()">🔄 Đấu Lại (Rematch) ⚔️</button>
        </div>
      </div>
    `;
  },

  // --- DIALOGS FOR 1VS1 DUEL ARENA (Guide, AI Config, Internet Code, Wi-Fi IP/Code) ---
  openDuelConnectionGuideModal(initialTab = 0) {
    this.state.duel.guideTab = initialTab;
    this.renderDuelConnectionGuideModalContent();
  },

  renderDuelConnectionGuideModalContent() {
    const tab = this.state.duel.guideTab || 0;
    const mc = document.getElementById("modal-container");
    if (!mc) return;

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card modal-lg">
          <div class="modal-header">
            <div style="display:flex;align-items:center;gap:10px;">
              <span style="font-size:26px;">📖</span>
              <div>
                <div class="modal-title" style="color:var(--primary);">Hướng Dẫn Kết Nối 2 Máy</div>
                <div style="font-size:12px;color:var(--on-surface-variant);">Đấu trường từ vựng 1vs1 trực tiếp (Windows ↔ Android / Windows)</div>
              </div>
            </div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕ Đóng</button>
          </div>

          <div class="modal-body">
            <!-- 3 Guide Tabs matching DuelConnectionGuideDialog in BluetoothDuelLayout.kt -->
            <div class="duel-medium-tabs" style="margin-bottom:16px;">
              <button class="duel-medium-tab ${tab === 0 ? "active-online" : ""}" onclick="App.state.duel.guideTab=0; App.renderDuelConnectionGuideModalContent();">
                🌐 Online Internet
              </button>
              <button class="duel-medium-tab ${tab === 1 ? "active-wifi" : ""}" onclick="App.state.duel.guideTab=1; App.renderDuelConnectionGuideModalContent();">
                📶 Wi-Fi Hotspot
              </button>
              <button class="duel-medium-tab ${tab === 2 ? "active-bt" : ""}" onclick="App.state.duel.guideTab=2; App.renderDuelConnectionGuideModalContent();">
                📡 Bluetooth
              </button>
            </div>

            ${tab === 0 ? `
              <div class="card" style="background:rgba(2,132,199,0.08);border-color:rgba(2,132,199,0.3);">
                <div style="font-weight:900;font-size:15px;color:#0284C7;margin-bottom:10px;">
                  🌐 Cách 1: Đấu Online qua Mã Phòng (Khuyên dùng - Nhanh & Dễ nhất!)
                </div>
                <div style="display:flex;flex-direction:column;gap:8px;font-size:13.5px;line-height:1.55;">
                  <div><strong>1️⃣ Điều kiện:</strong> Cả 2 máy chỉ cần có kết nối mạng (Wi-Fi, 4G, 5G hoặc cáp mạng) ở bất kỳ đâu.</div>
                  <div><strong>2️⃣ Máy 1 (Chủ phòng):</strong> Chọn tab <strong>🌐 Internet</strong> ➔ Bấm nút <strong>"👑 Tạo Phòng Online"</strong>. Màn hình sẽ hiện <strong>Mã phòng 4 chữ số</strong> (ví dụ: <code>4829</code>).</div>
                  <div><strong>3️⃣ Máy 2 (Khách):</strong> Chọn tab <strong>🌐 Internet</strong> ➔ Bấm nút <strong>"⌨️ Nhập Mã Phòng"</strong> ➔ Nhập đúng 4 chữ số của Máy 1 rồi bấm <strong>"Vào Phòng ⚔️"</strong>.</div>
                  <div><strong>4️⃣ Chiến đấu:</strong> Hai máy tự động kết nối trong 1 giây! Chủ phòng chọn chế độ chơi, số hiệp, thời gian rồi bấm <strong>"BẮT ĐẦU TRẬN ĐẤU ⚔️"</strong>.</div>
                </div>
              </div>
            ` : tab === 1 ? `
              <div class="card" style="background:rgba(13,148,136,0.08);border-color:rgba(13,148,136,0.3);">
                <div style="font-weight:900;font-size:15px;color:#0D9488;margin-bottom:10px;">
                  📶 Cách 2: Đấu qua Wi-Fi hoặc Điểm phát sóng di động (Chơi Offline không cần 4G)
                </div>
                <div style="display:flex;flex-direction:column;gap:8px;font-size:13.5px;line-height:1.55;">
                  <div><strong>1️⃣ Bước 1 (Kết nối chung mạng):</strong> Cho 2 máy bắt chung 1 mạng Wi-Fi, <em>HOẶC</em> lấy 1 máy bật <strong>Điểm truy cập cá nhân (Hotspot)</strong> và máy kia kết nối vào Wi-Fi đó.</div>
                  <div><strong>2️⃣ Bước 2 (Máy 1 - Chủ phòng):</strong> Chọn tab <strong>📶 Wi-Fi Hotspot</strong> ➔ Bấm <strong>"👑 Tạo Phòng Wi-Fi"</strong>. Màn hình sẽ hiện <strong>Mã phòng 4 số</strong> (ví dụ: <code>4301</code> hoặc <code>0125</code>).</div>
                  <div><strong>3️⃣ Bước 3 (Máy 2 - Khách):</strong> Chọn tab <strong>📶 Wi-Fi Hotspot</strong> ➔ Bấm <strong>"🔍 Quét Phòng"</strong> để tự động tìm và bấm <strong>"Kết nối"</strong>, <em>HOẶC</em> bấm <strong>"⌨️ Nhập IP / Mã"</strong> rồi gõ 4 số mã phòng của Máy 1.</div>
                  <div><strong>4️⃣ Bước 4 (Vào trận):</strong> Khi báo đã kết nối, Chủ phòng bấm <strong>"BẮT ĐẦU TRẬN ĐẤU ⚔️"</strong>!</div>
                </div>
              </div>
            ` : `
              <div class="card" style="background:rgba(79,70,229,0.08);border-color:rgba(79,70,229,0.3);">
                <div style="font-weight:900;font-size:15px;color:#4F46E5;margin-bottom:10px;">
                  📡 Cách 3: Đấu trực tiếp qua Bluetooth (Khoảng cách gần &lt; 10m)
                </div>
                <div style="display:flex;flex-direction:column;gap:8px;font-size:13.5px;line-height:1.55;">
                  <div><strong>1️⃣ Bước 1 (Bật Bluetooth):</strong> Bật Bluetooth trên cả 2 thiết bị và đặt 2 máy gần nhau.</div>
                  <div><strong>2️⃣ Bước 2 (Máy 1 - Mở sảnh):</strong> Chọn tab <strong>📡 Bluetooth</strong> ➔ Bấm nút <strong>"👑 Mở Sảnh Chờ"</strong>.</div>
                  <div><strong>3️⃣ Bước 3 (Máy 2 - Quét &amp; Thách đấu):</strong> Chọn tab <strong>📡 Bluetooth</strong> ➔ Bấm <strong>"🔍 Quét Máy"</strong>. Khi tên Máy 1 hiện ra trong danh sách bên dưới, bấm nút <strong>"Thách đấu ⚔️"</strong>.</div>
                  <div><strong>4️⃣ Bước 4 (Chấp nhận):</strong> Máy 1 bấm <strong>"Chấp nhận ⚔️"</strong> trên hộp thoại lời mời rồi bấm <strong>"BẮT ĐẦU TRẬN ĐẤU ⚔️"</strong>!</div>
                </div>
              </div>
            `}

            <div class="card" style="margin-bottom:0;background:var(--warning-container);color:#92400E;border-color:#FCD34D;font-size:13px;">
              💡 <strong>Mẹo nhỏ:</strong> Nếu bạn đang học một mình hoặc muốn luyện phản xạ trước khi đấu với bạn bè, hãy bấm nút <strong>"🤖 Đấu Với AI"</strong> (có 4 cấp độ từ Tập Sự đến Siêu Trí Tuệ)!
            </div>
          </div>

          <div class="modal-footer">
            <button class="btn btn-primary" onclick="App.closeModal()">Đã Hiểu, Vào Sảnh Đấu! 🚀</button>
          </div>
        </div>
      </div>
    `;
  },

  openAiDuelConfigModal() {
    this.renderAiDuelConfigModalContent();
  },

  renderAiDuelConfigModalContent() {
    const d = this.state.duel;
    const mc = document.getElementById("modal-container");
    if (!mc) return;

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card modal-lg">
          <div class="modal-header">
            <div style="display:flex;align-items:center;gap:10px;">
              <span style="font-size:28px;">🤖</span>
              <div>
                <div class="modal-title" style="color:#E11D48;">Cấu Hình Trận Đấu Với AI</div>
                <div style="font-size:12px;color:var(--on-surface-variant);">Chọn cấp độ trí tuệ nhân tạo & chế độ câu hỏi thi đấu</div>
              </div>
            </div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕ Đóng</button>
          </div>

          <div class="modal-body">
            <div class="grid-2">
              <!-- AI Difficulty Column -->
              <div>
                <div style="font-weight:900;font-size:14.5px;margin-bottom:8px;">1. Chọn cấp độ đối thủ AI (4 Cấp độ):</div>
                <div style="display:flex;flex-direction:column;gap:8px;">
                  ${this.DUEL_AI_DIFFICULTIES.map(diff => {
                    const isSel = d.aiDifficulty === diff.id;
                    return `
                      <div class="card card-clickable" style="margin-bottom:0;padding:12px 14px;border:2px solid ${isSel ? diff.color : "var(--outline-variant)"};background:${isSel ? "var(--primary-container)" : "var(--surface)"};display:flex;align-items:center;gap:12px;"
                        onclick="App.state.duel.aiDifficulty='${diff.id}'; App.renderAiDuelConfigModalContent();">
                        <span style="font-size:28px;">${diff.emoji}</span>
                        <div style="flex:1;">
                          <div style="font-weight:900;font-size:14.5px;color:${isSel ? diff.color : "var(--on-surface)"};">${this.escapeHtml(diff.title)} (${this.escapeHtml(diff.botName)})</div>
                          <div style="font-size:12px;color:var(--on-surface-variant);margin-top:2px;">${this.escapeHtml(diff.desc)}</div>
                        </div>
                        ${isSel ? `<span style="font-size:18px;">✅</span>` : ""}
                      </div>
                    `;
                  }).join("")}
                </div>
              </div>

              <!-- Game Mode & Match Settings Column -->
              <div>
                <div style="font-weight:900;font-size:14.5px;margin-bottom:8px;">2. Chọn chế độ thi đấu (5 Chế độ):</div>
                <div style="display:flex;flex-direction:column;gap:8px;margin-bottom:14px;">
                  ${this.DUEL_GAME_MODES.map(mode => {
                    const isSel = d.gameMode === mode.id;
                    return `
                      <div class="card card-clickable" style="margin-bottom:0;padding:10px 12px;border:2px solid ${isSel ? "var(--primary)" : "var(--outline-variant)"};background:${isSel ? "var(--primary-container)" : "var(--surface)"};display:flex;align-items:center;gap:10px;"
                        onclick="App.state.duel.gameMode='${mode.id}'; App.renderAiDuelConfigModalContent();">
                        <span style="font-size:22px;">${mode.emoji}</span>
                        <div style="flex:1;">
                          <div style="font-weight:900;font-size:13.5px;">${this.escapeHtml(mode.title)}</div>
                          <div style="font-size:11.5px;color:var(--on-surface-variant);">${this.escapeHtml(mode.desc)}</div>
                        </div>
                        ${isSel ? `<span>✅</span>` : ""}
                      </div>
                    `;
                  }).join("")}
                </div>

                <div class="grid-3" style="gap:8px;">
                  <div>
                    <label class="field-label">Số hiệp</label>
                    <select class="select" onchange="App.state.duel.roundsPerMatch=parseInt(this.value,10)">
                      ${[1, 3, 5, 7, 10].map(n => `<option value="${n}" ${d.roundsPerMatch === n ? "selected" : ""}>${n} Hiệp</option>`).join("")}
                    </select>
                  </div>
                  <div>
                    <label class="field-label">Số câu/hiệp</label>
                    <select class="select" onchange="App.state.duel.questionsPerRound=parseInt(this.value,10)">
                      ${[1, 2, 3, 5, 10].map(n => `<option value="${n}" ${d.questionsPerRound === n ? "selected" : ""}>${n} Câu</option>`).join("")}
                    </select>
                  </div>
                  <div>
                    <label class="field-label">Thời gian/câu</label>
                    <select class="select" onchange="App.state.duel.timePerQuestionSec=parseInt(this.value,10)">
                      ${[5, 8, 10, 15, 20, 30].map(n => `<option value="${n}" ${d.timePerQuestionSec === n ? "selected" : ""}>${n} Giây</option>`).join("")}
                    </select>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary btn-lg" style="background:#E11D48;" onclick="App.closeModal(); App.startBotDuelMatch();">
              ⚔️ BẮT ĐẦU ĐẤU VỚI AI NGAY!
            </button>
          </div>
        </div>
      </div>
    `;
  },

  openEnterInternetCodeModal() {
    const d = this.state.duel;
    const mc = document.getElementById("modal-container");
    if (!mc) return;

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card" style="max-width:480px;">
          <div class="modal-header">
            <div class="modal-title" style="color:#0284C7;">🌐 Nhập Mã Phòng Online</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body" style="text-align:center;">
            <p style="font-size:13.5px;color:var(--on-surface-variant);margin-bottom:14px;">
              Nhập mã phòng 4 chữ số hiển thị trên màn hình của Chủ phòng (Windows hoặc Android) để kết nối trực tiếp qua Internet:
            </p>
            <input type="text" id="modal-internet-code-input" class="input" maxlength="6"
              style="text-align:center;font-size:28px;font-weight:900;letter-spacing:8px;padding:14px;"
              placeholder="VD: 4829"
              value="${this.escapeHtml(d.roomCode)}"
              oninput="this.value = this.value.replace(/[^0-9]/g, '')"
              onkeydown="if(event.key==='Enter') App.submitJoinInternetCodeModal()" />
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" style="background:#16A34A;" onclick="App.submitJoinInternetCodeModal()">
              Vào Phòng ⚔️
            </button>
          </div>
        </div>
      </div>
    `;
    setTimeout(() => document.getElementById("modal-internet-code-input")?.focus(), 60);
  },

  submitJoinInternetCodeModal() {
    const val = (document.getElementById("modal-internet-code-input")?.value || "").replace(/[^0-9]/g, "").trim();
    if (val.length < 4) {
      this.toast("⚠️ Vui lòng nhập mã phòng gồm ít nhất 4 chữ số!");
      return;
    }
    this.closeModal();
    this.joinInternetRoomByCode(val);
  },

  openEnterWifiIpOrCodeModal() {
    const d = this.state.duel;
    const mc = document.getElementById("modal-container");
    if (!mc) return;

    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card" style="max-width:520px;">
          <div class="modal-header">
            <div class="modal-title" style="color:#0D9488;">📶 Kết Nối Qua Mã Phòng / IP Wi-Fi</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:13px;color:var(--on-surface-variant);margin-bottom:10px;">
              Nhập <strong>Mã phòng 4 số</strong> (ví dụ: <code>4301</code>, <code>0125</code>) hoặc địa chỉ IP đầy đủ hiển thị trên máy Chủ phòng:
            </p>
            <div style="font-size:11.5px;font-weight:800;color:#0D9488;margin-bottom:6px;">💡 Gợi ý chọn nhanh:</div>
            <div class="chip-row" style="margin-bottom:12px;">
              <button class="chip" onclick="document.getElementById('modal-wifi-code-input').value='192.168.43.1'">📱 Hotspot (192.168.43.1)</button>
              <button class="chip" onclick="document.getElementById('modal-wifi-code-input').value='192.168.1.'">📶 Mạng LAN (192.168.1.)</button>
              <button class="chip" onclick="document.getElementById('modal-wifi-code-input').value='4301'">🔑 Mã Hotspot (4301)</button>
            </div>
            <input type="text" id="modal-wifi-code-input" class="input"
              style="font-size:18px;font-weight:900;padding:12px 14px;"
              placeholder="VD: 4301 hoặc 192.168.1.25"
              value="${this.escapeHtml(d.roomCode)}"
              onkeydown="if(event.key==='Enter') App.submitEnterWifiIpOrCodeModal()" />
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" style="background:#0D9488;" onclick="App.submitEnterWifiIpOrCodeModal()">
              Kết Nối Ngay 🚀
            </button>
          </div>
        </div>
      </div>
    `;
    setTimeout(() => document.getElementById("modal-wifi-code-input")?.focus(), 60);
  },

  submitEnterWifiIpOrCodeModal() {
    const raw = (document.getElementById("modal-wifi-code-input")?.value || "").trim();
    if (!raw) {
      this.toast("⚠️ Vui lòng nhập Mã phòng 4 số hoặc địa chỉ IP!");
      return;
    }
    this.closeModal();
    this.connectToWifiByIpOrCode(raw);
  },

  // --- CONNECTION MEDIUM 1: INTERNET ROOM CODE (MQTT over WSS + ntfy.sh voca_duel_<code> + BroadcastChannel) ---
  startHostingInternetRoom() {
    const d = this.state.duel;
    this.exitDuelLobby();
    d.connectionMedium = "ONLINE";
    d.connectionMode = "ONLINE";
    d.isBotMode = false;
    d.isHost = true;
    const code = String(Math.floor(1000 + Math.random() * 9000));
    d.roomCode = code;
    d.internetRoomCode = code;
    d.connectionState = "CONNECTING";
    d.screenState = "WAITING_OPPONENT";
    d.statusMessage = `🌐 Đang mở phòng Online [Mã: ${code}] — Chờ đối thủ nhập mã...`;
    this.connectMultiRelayDuelRoom(code, true);
    this.render();
  },

  joinInternetRoomByCode(codeInput) {
    const d = this.state.duel;
    const cleanCode = String(codeInput || "").replace(/[^0-9]/g, "").trim();
    if (cleanCode.length < 4) {
      this.toast("⚠️ Mã phòng không hợp lệ (cần ít nhất 4 chữ số)!");
      return;
    }
    this.exitDuelLobby();
    d.connectionMedium = "ONLINE";
    d.connectionMode = "ONLINE";
    d.isBotMode = false;
    d.isHost = false;
    d.roomCode = cleanCode;
    d.internetRoomCode = cleanCode;
    d.connectionState = "CONNECTING";
    d.screenState = "WAITING_OPPONENT";
    d.statusMessage = `🌐 Đang kết nối vào phòng Online [${cleanCode}]...`;
    this.render();

    this.connectMultiRelayDuelRoom(cleanCode, false, () => {
      this.sendDuelHandshake();
      this.sendDuelPacket("GUEST_JOINED", { name: d.playerName });
      this.toast(`🚀 Đã gửi tín hiệu kết nối tới phòng ${cleanCode}!`);
    });
  },

  // --- CONNECTION MEDIUM 2: WI-FI HOTSPOT / LAN (Native TCP 8888 + UDP 8889 + Multi-Relay) ---
  async startHostingWifiRoom() {
    const d = this.state.duel;
    this.exitDuelLobby();
    d.connectionMedium = "WIFI";
    d.connectionMode = "WIFI";
    d.isBotMode = false;
    d.isHost = true;
    const code = d.wifiRoomCode || "0100";
    d.roomCode = code;
    d.connectionState = "CONNECTING";
    d.screenState = "WAITING_OPPONENT";
    d.statusMessage = `📶 Đang mở phòng Wi-Fi (Mã: ${code} • IP: ${d.localWifiIp}) — Chờ điện thoại/máy tính kết nối...`;
    this.render();

    // 1. Open real TCP Server 8888 & UDP 8889 responder via Native Bridge (for Android & LAN PCs)
    if (d.nativeBridgeAvailable) {
      d.usingNativeSocket = true;
      await this.callNativeDuelApi("wifi/host", { playerName: d.playerName });
    }

    // 2. Also open Multi-Relay room for browser-to-browser fallback
    this.connectMultiRelayDuelRoom(d.roomCode, true);
    this.startBroadcastingPresence("WIFI", d.roomCode, `📶 Phòng Wi-Fi (${d.playerName})`);
    this.render();
  },

  async toggleWifiRoomScan() {
    const d = this.state.duel;
    if (d.connectionState === "SCANNING") {
      d.connectionState = "DISCONNECTED";
      d.statusMessage = "Đã dừng quét phòng Wi-Fi.";
      if (d.scanTimeoutId) { clearTimeout(d.scanTimeoutId); d.scanTimeoutId = null; }
      if (d.nativeBridgeAvailable) {
        await this.callNativeDuelApi("wifi/scan", { stop: true });
      }
      this.render();
      return;
    }
    d.connectionMedium = "WIFI";
    d.connectionState = "SCANNING";
    d.statusMessage = "🔍 Đang quét phòng đấu Wi-Fi / Hotspot qua UDP 8889 & TCP 8888...";
    this.broadcastDiscoveryPing("WIFI");
    this.render();

    if (d.nativeBridgeAvailable) {
      await this.callNativeDuelApi("wifi/scan", { stop: false });
    }

    if (d.scanTimeoutId) clearTimeout(d.scanTimeoutId);
    d.scanTimeoutId = setTimeout(() => {
      d.scanTimeoutId = null;
      if (d.connectionState === "SCANNING") {
        d.connectionState = "DISCONNECTED";
        d.statusMessage = d.discoveredWifiRooms.length > 0
          ? `Đã tìm thấy ${d.discoveredWifiRooms.length} phòng Wi-Fi trong mạng LAN!`
          : "Hoàn tất quét tự động. Bạn có thể bấm '⌨️ Nhập IP / Mã' để nhập mã 4 số hiển thị trên máy Chủ phòng!";
        this.render();
      }
    }, 6500);
  },

  async connectToWifiByIpOrCode(rawInput) {
    const d = this.state.duel;
    const trimmed = String(rawInput || "").trim();
    if (!trimmed) {
      this.toast("⚠️ Vui lòng nhập Mã phòng 4 số hoặc địa chỉ IP!");
      return;
    }
    let code = trimmed;
    if (/^\d{1,3}(\.\d{1,3}){3}$/.test(trimmed)) {
      code = this.ipToRoomCode4Digits(trimmed);
    } else {
      code = trimmed.replace(/[^0-9]/g, "");
    }
    if (!code) {
      this.toast("⚠️ Mã phòng hoặc địa chỉ IP không hợp lệ!");
      return;
    }

    this.exitDuelLobby();
    d.connectionMedium = "WIFI";
    d.connectionMode = "WIFI";
    d.isBotMode = false;
    d.isHost = false;
    d.roomCode = code;
    d.connectionState = "CONNECTING";
    d.screenState = "WAITING_OPPONENT";
    d.statusMessage = `📶 Đang kết nối TCP 8888 tới phòng Wi-Fi [${trimmed}]...`;
    this.render();

    // 1. Connect via Native TCP 8888 Client (connects directly to Android or Windows Host on LAN/Hotspot)
    if (d.nativeBridgeAvailable) {
      d.usingNativeSocket = true;
      await this.callNativeDuelApi("wifi/connect", {
        target: trimmed,
        playerName: d.playerName
      });
    }

    // 2. Also connect via Multi-Relay as parallel channel
    this.connectMultiRelayDuelRoom(code, false, () => {
      this.sendDuelHandshake();
      this.sendDuelPacket("GUEST_JOINED", { name: d.playerName, playerName: d.playerName, isHost: false });
    });
  },

  // --- CONNECTION MEDIUM 3: BLUETOOTH CLASSIC RFCOMM (UUID fa87c0d0-afac-11de-8a39-0800200c9a66) ---
  async startHostingBluetoothLobby() {
    const d = this.state.duel;
    this.exitDuelLobby();
    d.connectionMedium = "BLUETOOTH";
    d.connectionMode = "BLUETOOTH";
    d.isBotMode = false;
    d.isHost = true;
    const btCode = "BT" + (d.wifiRoomCode || String(Math.floor(1000 + Math.random() * 9000)));
    d.roomCode = btCode;
    d.connectionState = "CONNECTING";
    d.screenState = "WAITING_OPPONENT";
    d.statusMessage = "📡 Đang mở Sảnh chờ Bluetooth RFCOMM — Sẵn sàng nhận lời thách đấu từ Android / PC...";
    this.render();

    if (d.nativeBridgeAvailable) {
      d.usingNativeSocket = true;
      await this.callNativeDuelApi("bt/lobby", {
        playerName: d.playerName,
        isHosting: true
      });
    }

    this.connectMultiRelayDuelRoom(btCode, true);
    this.startBroadcastingPresence("BLUETOOTH", btCode, `${d.playerName} (Windows Bluetooth)`);
    this.render();
  },

  async toggleBluetoothDeviceScan() {
    const d = this.state.duel;
    if (d.connectionState === "SCANNING") {
      d.connectionState = "DISCONNECTED";
      d.statusMessage = "Đã dừng quét thiết bị Bluetooth.";
      if (d.scanTimeoutId) { clearTimeout(d.scanTimeoutId); d.scanTimeoutId = null; }
      if (d.nativeBridgeAvailable) {
        await this.callNativeDuelApi("bt/scan", { stop: true });
      }
      this.render();
      return;
    }
    d.connectionMedium = "BLUETOOTH";
    d.connectionState = "SCANNING";
    d.statusMessage = "🔍 Đang quét thiết bị Bluetooth đã ghép đôi & ở gần (< 10m)...";
    this.broadcastDiscoveryPing("BLUETOOTH");
    this.render();

    if (d.nativeBridgeAvailable) {
      await this.callNativeDuelApi("bt/scan", { stop: false });
    }

    if (d.scanTimeoutId) clearTimeout(d.scanTimeoutId);
    d.scanTimeoutId = setTimeout(() => {
      d.scanTimeoutId = null;
      if (d.connectionState === "SCANNING") {
        d.connectionState = "DISCONNECTED";
        d.statusMessage = d.discoveredBtDevices.length > 0
          ? `Đã sẵn sàng ${d.discoveredBtDevices.length} thiết bị Bluetooth! Hãy mở Đấu Trường trên máy kia rồi bấm 'Thách đấu ⚔️'.`
          : "Chưa thấy thiết bị Bluetooth. Hãy bấm '⚙️ Cài đặt Bluetooth Windows' để ghép đôi điện thoại/máy tính trước.";
        this.render();
      }
    }, 8500);
  },

  async openWindowsBluetoothSettings() {
    if (this.state.duel.nativeBridgeAvailable) {
      await this.callNativeDuelApi("bt/settings", {});
      this.toast("⚙️ Đã mở Cài đặt Bluetooth của Windows! Sau khi ghép đôi xong, hãy bấm 'Quét thiết bị'.");
    } else {
      this.pairSystemWebBluetoothDevice();
    }
  },

  async openNativeLanFirewall() {
    if (!this.state.duel.nativeBridgeAvailable) {
      this.toast("ℹ️ Hãy chạy ứng dụng qua file BQ_VocaPlay.exe để mở tường lửa tự động.");
      return;
    }
    this.toast("🛡️ Đang yêu cầu Windows mở cổng Tường lửa TCP 8888 & UDP 8889...");
    const res = await this.callNativeDuelApi("firewall/open", {});
    if (res && res.firewallReady) {
      this.toast("✅ Đã mở cổng Tường lửa LAN (TCP 8888 & UDP 8889) thành công!");
    } else {
      this.toast("ℹ️ Đã gửi yêu cầu mở cổng Tường lửa LAN (TCP 8888 & UDP 8889).");
    }
  },

  async pairSystemWebBluetoothDevice() {
    const d = this.state.duel;
    if (!navigator.bluetooth || !navigator.bluetooth.requestDevice) {
      this.toast("ℹ️ Đang kích hoạt bộ thu phát Bluetooth gần và tìm thiết bị...");
      this.simulateNearbyDemoDevice("BLUETOOTH");
      return;
    }
    try {
      const dev = await navigator.bluetooth.requestDevice({ acceptAllDevices: true });
      if (dev) {
        const name = dev.name || "Thiết bị Bluetooth ghép đôi";
        const addr = dev.id ? dev.id.slice(0, 17).toUpperCase() : "BT:88:4A:2F:91";
        const code = "BT" + (d.wifiRoomCode || "4301");
        if (!d.discoveredBtDevices.some(x => x.address === addr)) {
          d.discoveredBtDevices.unshift({ name, address: addr, roomCode: code });
        }
        d.statusMessage = `✅ Đã ghép đôi Bluetooth với "${name}"! Bấm "Thách đấu ⚔️" để bắt đầu.`;
        this.render();
      }
    } catch (e) {
      this.toast("ℹ️ Đã hủy hộp thoại Bluetooth hệ thống hoặc chưa chọn thiết bị.");
    }
  },

  simulateNearbyDemoDevice(medium) {
    const d = this.state.duel;
    if (medium === "WIFI") {
      const demoCode = "4301";
      if (!d.discoveredWifiRooms.some(r => r.roomCode === demoCode)) {
        d.discoveredWifiRooms.unshift({
          name: "📶 Phòng Wi-Fi: Chiến Binh Android 📱",
          address: "192.168.43.1",
          roomCode: demoCode,
          isSimulatedPeer: true
        });
      }
      d.connectionState = "DISCONNECTED";
      d.statusMessage = "Đã tìm thấy phòng Wi-Fi mẫu! Nhấn 'Kết nối ⚔️' để kiểm thử ngay.";
      this.toast("📶 Đã thêm phòng Wi-Fi mẫu: Chiến Binh Android (Mã: 4301)!");
      this.render();
    } else {
      const demoCode = "BT4301";
      const demoAddr = "A4:5E:60:C8:19:F2";
      if (!d.discoveredBtDevices.some(x => x.address === demoAddr)) {
        d.discoveredBtDevices.unshift({
          name: "Galaxy S24 Ultra • VocaPlay ⚔️",
          address: demoAddr,
          roomCode: demoCode,
          isSimulatedPeer: true
        });
      }
      d.connectionState = "DISCONNECTED";
      d.statusMessage = "Đã thêm thiết bị Bluetooth mẫu! Nhấn 'Thách đấu ⚔️' để kiểm thử.";
      this.toast("📡 Đã thêm thiết bị Bluetooth mẫu: Galaxy S24 Ultra!");
      this.render();
    }
  },

  connectToDiscoveredRoom(roomCode, roomName, medium, address = "") {
    const d = this.state.duel;
    const found = (d.discoveredWifiRooms || []).find(r => r.roomCode === roomCode || (address && r.address === address));
    if (found && found.isSimulatedPeer) {
      this.exitDuelLobby();
      d.connectionMedium = "WIFI";
      d.connectionMode = "WIFI";
      d.isBotMode = true;
      d.isHost = true;
      d.roomCode = roomCode;
      d.opponentName = roomName.replace(/^📶\s*Phòng( Wi-Fi)?:\s*/i, "");
      d.connectionState = "CONNECTED";
      d.screenState = "WAITING_OPPONENT";
      d.statusMessage = `Đã kết nối Wi-Fi thành công với ${d.opponentName}!`;
      SoundEngine.playCorrectHit();
      this.render();
      return;
    }
    // Prefer exact IP address when connecting to a discovered LAN room!
    const target = (address && /^\d{1,3}(\.\d{1,3}){3}$/.test(address))
      ? address
      : (found && found.address && /^\d{1,3}(\.\d{1,3}){3}$/.test(found.address) ? found.address : roomCode);
    this.connectToWifiByIpOrCode(target);
  },

  async sendBluetoothChallenge(roomCode, targetName, address) {
    const d = this.state.duel;
    const found = (d.discoveredBtDevices || []).find(x => x.address === address);
    d.outgoingChallengeTarget = {
      name: targetName,
      address,
      roomCode,
      isConnecting: true,
      statusText: `Đang mở kênh Bluetooth RFCOMM tới ${targetName} (${address})...`
    };
    d.statusMessage = `⚔️ Đang kết nối Bluetooth RFCOMM & gửi lời thách đấu tới "${targetName}" [${address}]...`;
    this.render();

    if (found && found.isSimulatedPeer) {
      setTimeout(() => {
        if (!d.outgoingChallengeTarget) return;
        d.outgoingChallengeTarget = null;
        d.isBotMode = true;
        d.isHost = true;
        d.roomCode = roomCode;
        d.opponentName = targetName;
        d.connectionState = "CONNECTED";
        d.screenState = "WAITING_OPPONENT";
        d.statusMessage = `✅ ${targetName} đã chấp nhận lời thách đấu Bluetooth!`;
        SoundEngine.playCorrectHit();
        this.toast(`⚔️ "${targetName}" đã chấp nhận lời thách đấu của bạn!`);
        this.render();
      }, 1200);
      return;
    }

    // 1. Real Windows RFCOMM socket challenge to Android / Windows PC
    if (d.nativeBridgeAvailable && address && /^([0-9A-F]{2}:){5}[0-9A-F]{2}$/i.test(address)) {
      d.usingNativeSocket = true;
      await this.callNativeDuelApi("bt/challenge", {
        address,
        name: targetName,
        playerName: d.playerName,
        mode: d.gameMode || "FAST_CHOICE",
        rounds: d.roundsPerMatch || 5
      });
      return;
    }

    // 2. Also send challenge over discovery channel & Multi-Relay fallback
    this.postDiscoveryPacket({
      type: "CHALLENGE_REQUEST",
      targetRoomCode: roomCode,
      challengerName: d.playerName,
      challengerSenderId: d.senderId,
      mediumLabel: "Bluetooth"
    });
    this.connectMultiRelayDuelRoom(roomCode, false, () => {
      this.sendDuelHandshake();
    });
  },

  async cancelOutgoingChallenge() {
    const d = this.state.duel;
    d.outgoingChallengeTarget = null;
    d.statusMessage = "Đã hủy lời mời thách đấu.";
    if (d.nativeBridgeAvailable) {
      await this.callNativeDuelApi("bt/cancel-challenge", {});
    }
    this.render();
  },

  async respondIncomingChallenge(accepted) {
    const d = this.state.duel;
    const ch = d.incomingChallenge;
    if (!ch) return;
    d.incomingChallenge = null;

    if ((ch.isNativeBt || ch.isNativeBridge) && d.nativeBridgeAvailable) {
      if (accepted) {
        d.usingNativeSocket = true;
        d.isHost = false; // Challenger is Host in BluetoothDuelViewModel.kt
        d.isBotMode = false;
        if (ch.mode && this.DUEL_GAME_MODES.some(m => m.id === ch.mode)) {
          d.gameMode = ch.mode;
        }
        if (ch.rounds) d.roundsPerMatch = ch.rounds;
        d.opponentName = ch.challengerName || "Đối thủ Bluetooth";
        d.connectionState = "CONNECTED";
        d.screenState = "WAITING_OPPONENT";
        d.statusMessage = `Đã kết nối Bluetooth với: ${d.opponentName}!`;
        SoundEngine.playCorrectHit();
      }
      await this.callNativeDuelApi("bt/respond-challenge", {
        accept: Boolean(accepted),
        playerName: d.playerName
      });
      if (!accepted) {
        this.toast("Đã từ chối lời thách đấu Bluetooth.");
      }
      this.render();
      return;
    }

    if (!accepted) {
      this.postDiscoveryPacket({
        type: "CHALLENGE_DECLINE",
        targetSenderId: ch.challengerSenderId,
        responderName: d.playerName
      });
      this.toast("Đã từ chối lời thách đấu.");
      this.render();
      return;
    }

    const roomCode = ch.targetRoomCode || d.roomCode || d.wifiRoomCode || "4301";
    this.postDiscoveryPacket({
      type: "CHALLENGE_ACCEPT",
      targetSenderId: ch.challengerSenderId,
      responderName: d.playerName,
      roomCode
    });

    d.isHost = true;
    d.isBotMode = false;
    d.roomCode = roomCode;
    d.opponentName = ch.challengerName || "Đối thủ";
    d.connectionState = "CONNECTED";
    d.screenState = "WAITING_OPPONENT";
    d.statusMessage = `Đã kết nối với: ${d.opponentName}!`;
    this.connectMultiRelayDuelRoom(roomCode, true);
    SoundEngine.playCorrectHit();
    this.render();
  },

  startBroadcastingPresence(medium, roomCode, displayTitle) {
    const d = this.state.duel;
    if (d.discoveryIntervalId) clearInterval(d.discoveryIntervalId);
    const sendAnnounce = () => {
      if (d.screenState !== "WAITING_OPPONENT" || d.connectionState === "CONNECTED") return;
      this.postDiscoveryPacket({
        type: "ROOM_ANNOUNCE",
        medium,
        roomCode,
        name: displayTitle,
        address: d.localWifiIp || "192.168.1.100",
        senderId: d.senderId
      });
    };
    sendAnnounce();
    d.discoveryIntervalId = setInterval(sendAnnounce, 2500);
  },

  broadcastDiscoveryPing(medium) {
    const d = this.state.duel;
    this.postDiscoveryPacket({
      type: "DISCOVERY_PING",
      medium,
      senderId: d.senderId
    });
  },

  postDiscoveryPacket(pkt) {
    const d = this.state.duel;
    if (d.discoveryBc) {
      try { d.discoveryBc.postMessage(pkt); } catch (e) {}
    }
    fetch("https://ntfy.sh/voca_duel_lan_discovery_v1", {
      method: "POST",
      body: JSON.stringify(pkt)
    }).catch(() => {});
  },

  handleDiscoveryMessage(pkt) {
    const d = this.state.duel;
    if (!pkt || pkt.senderId === d.senderId) return;

    if (pkt.type === "DISCOVERY_PING") {
      if (d.screenState === "WAITING_OPPONENT" && d.isHost && d.connectionState !== "CONNECTED") {
        this.postDiscoveryPacket({
          type: "ROOM_ANNOUNCE",
          medium: d.connectionMedium,
          roomCode: d.roomCode,
          name: `${d.playerName}`,
          address: d.localWifiIp,
          senderId: d.senderId
        });
      }
      return;
    }

    if (pkt.type === "ROOM_ANNOUNCE") {
      if (pkt.medium === "WIFI") {
        if (!d.discoveredWifiRooms.some(r => r.roomCode === pkt.roomCode)) {
          d.discoveredWifiRooms.unshift({
            name: `📶 Phòng Wi-Fi (${pkt.name})`,
            address: pkt.address || "192.168.1.x",
            roomCode: pkt.roomCode
          });
          this.render();
        }
      } else if (pkt.medium === "BLUETOOTH") {
        if (!d.discoveredBtDevices.some(x => x.roomCode === pkt.roomCode)) {
          d.discoveredBtDevices.unshift({
            name: pkt.name,
            address: pkt.address || "BT-NEARBY",
            roomCode: pkt.roomCode
          });
          this.render();
        }
      }
      return;
    }

    if (pkt.type === "CHALLENGE_REQUEST") {
      if (!pkt.targetRoomCode || pkt.targetRoomCode === d.roomCode || d.screenState === "LOBBY" || d.screenState === "WAITING_OPPONENT") {
        d.incomingChallenge = pkt;
        SoundEngine.playCountdownTick(2);
        this.render();
      }
      return;
    }

    if (pkt.type === "CHALLENGE_ACCEPT" && pkt.targetSenderId === d.senderId) {
      d.outgoingChallengeTarget = null;
      d.isHost = false;
      d.isBotMode = false;
      d.roomCode = pkt.roomCode;
      d.opponentName = pkt.responderName || "Chủ Phòng";
      d.connectionState = "CONNECTED";
      d.screenState = "WAITING_OPPONENT";
      d.statusMessage = `Đã kết nối với: ${d.opponentName}!`;
      this.connectMultiRelayDuelRoom(pkt.roomCode, false, () => {
        this.sendDuelHandshake();
      });
      SoundEngine.playCorrectHit();
      this.render();
      return;
    }

    if (pkt.type === "CHALLENGE_DECLINE" && pkt.targetSenderId === d.senderId) {
      d.outgoingChallengeTarget = null;
      d.statusMessage = `Đối thủ "${pkt.responderName || ""}" đã từ chối lời thách đấu.`;
      this.toast(`⚠️ Đối thủ đã từ chối lời thách đấu.`);
      this.render();
    }
  },

  // --- MULTI-RELAY REAL-TIME ENGINE (MQTT over WebSocket + ntfy.sh voca_duel_<code> + BroadcastChannel) ---
  // Matches InternetDuelManager.kt & BluetoothDuelManager.kt 100%
  encodeMqttRemainingLength(len) {
    const bytes = [];
    let x = len;
    do {
      let encodedByte = x % 128;
      x = Math.floor(x / 128);
      if (x > 0) encodedByte = encodedByte | 128;
      bytes.push(encodedByte);
    } while (x > 0);
    return bytes;
  },

  encodeMqttUtf8(str) {
    const u8 = new TextEncoder().encode(str);
    return [((u8.length >> 8) & 0xff), (u8.length & 0xff), ...u8];
  },

  buildMqttConnectPacket(clientId) {
    const varHeader = [0x00, 0x04, 0x4d, 0x51, 0x54, 0x54, 0x04, 0x02, 0x00, 0x3c]; // MQTT v3.1.1, CleanSession, KeepAlive 60s
    const payload = this.encodeMqttUtf8(clientId);
    const rem = this.encodeMqttRemainingLength(varHeader.length + payload.length);
    return new Uint8Array([0x10, ...rem, ...varHeader, ...payload]);
  },

  buildMqttSubscribePacket(topic, packetId = 1) {
    const varHeader = [(packetId >> 8) & 0xff, packetId & 0xff];
    const payload = [...this.encodeMqttUtf8(topic), 0x00]; // QoS 0
    const rem = this.encodeMqttRemainingLength(varHeader.length + payload.length);
    return new Uint8Array([0x82, ...rem, ...varHeader, ...payload]);
  },

  buildMqttPublishPacket(topic, messageStr, retain = false) {
    const topicBytes = this.encodeMqttUtf8(topic);
    const msgBytes = new TextEncoder().encode(messageStr);
    const rem = this.encodeMqttRemainingLength(topicBytes.length + msgBytes.length);
    const headerByte = retain ? 0x31 : 0x30;
    return new Uint8Array([headerByte, ...rem, ...topicBytes, ...msgBytes]);
  },

  parseMqttIncomingPublish(u8) {
    if (!u8 || u8.length < 4) return null;
    const packetType = (u8[0] & 0xf0) >> 4;
    if (packetType !== 3) return null; // Not PUBLISH
    let idx = 1;
    let multiplier = 1;
    let remLen = 0;
    let encodedByte = 0;
    do {
      if (idx >= u8.length) return null;
      encodedByte = u8[idx++];
      remLen += (encodedByte & 127) * multiplier;
      multiplier *= 128;
    } while ((encodedByte & 128) !== 0);

    if (idx + 2 > u8.length) return null;
    const topicLen = (u8[idx] << 8) | u8[idx + 1];
    idx += 2 + topicLen;
    const qos = (u8[0] & 0x06) >> 1;
    if (qos > 0) idx += 2; // Packet Identifier for QoS 1/2
    if (idx > u8.length) return null;
    const payloadBytes = u8.slice(idx);
    return new TextDecoder("utf-8").decode(payloadBytes);
  },

  connectMultiRelayDuelRoom(roomCode, isHost, onReadyCallback = null) {
    const d = this.state.duel;
    if (d.ws) { try { d.ws.close(); } catch (e) {} d.ws = null; }
    if (Array.isArray(d.mqttSockets)) {
      d.mqttSockets.forEach(s => { try { s.close(); } catch (e) {} });
    }
    d.mqttSockets = [];
    if (d.bc) { try { d.bc.close(); } catch (e) {} d.bc = null; }

    const cleanCode = String(roomCode).trim();
    const ntfyTopic = `voca_duel_${cleanCode}`; // Exact topic in InternetDuelManager.kt!
    const mqttTopic = `vocaplay/duel/room/${cleanCode}`; // Exact MQTT topic in InternetDuelManager.kt!
    let callbackFired = false;
    const fireReady = () => {
      if (!callbackFired) {
        callbackFired = true;
        if (isHost) {
          this.sendDuelHandshake();
        }
        if (onReadyCallback) onReadyCallback();
      }
    };

    // Relay 1: Local BroadcastChannel (0ms latency for 2 windows on the same PC)
    if ("BroadcastChannel" in window) {
      try {
        d.bc = new BroadcastChannel(ntfyTopic);
        d.bc.onmessage = (ev) => this.handleIncomingDuelRawMessage(ev.data);
      } catch (e) {}
    }

    // Relay 1.5: Native UDP 8891 LAN Relay (matches InternetDuelManager.kt UDP_RELAY_PORT)
    if (d.nativeBridgeAvailable && d.connectionMedium === "ONLINE") {
      this.callNativeDuelApi("internet/join", { roomCode: cleanCode });
    }

    // Relay 2: Global MQTT over WebSocket (EMQX & HiveMQ — matching InternetDuelManager.kt)
    const mqttBrokers = [
      "wss://broker.emqx.io:8084/mqtt",
      "wss://broker.hivemq.com:8884/mqtt"
    ];
    mqttBrokers.forEach((brokerUrl, bIdx) => {
      try {
        const mws = new WebSocket(brokerUrl, "mqtt");
        mws.binaryType = "arraybuffer";
        mws.onopen = () => {
          try {
            const clientId = `vocaplay_win_${d.senderId}_${bIdx}`;
            mws.send(this.buildMqttConnectPacket(clientId));
            setTimeout(() => {
              try {
                if (mws.readyState === WebSocket.OPEN) {
                  mws.send(this.buildMqttSubscribePacket(mqttTopic, bIdx + 1));
                  fireReady();
                }
              } catch (e) {}
            }, 160);
          } catch (e) {}
        };
        mws.onmessage = (ev) => {
          try {
            if (ev.data instanceof ArrayBuffer) {
              const txt = this.parseMqttIncomingPublish(new Uint8Array(ev.data));
              if (txt) this.handleIncomingDuelRawMessage(txt);
            }
          } catch (e) {}
        };
        d.mqttSockets.push(mws);
      } catch (e) {}
    });

    // Relay 3: Global ntfy.sh WebSocket (`wss://ntfy.sh/voca_duel_<code>/ws`)
    try {
      const ws = new WebSocket(`wss://ntfy.sh/${ntfyTopic}/ws`);
      d.ws = ws;
      ws.onopen = () => fireReady();
      ws.onmessage = (event) => {
        try {
          const outer = JSON.parse(event.data);
          if (outer.event === "message" && outer.message) {
            this.handleIncomingDuelRawMessage(outer.message);
          }
        } catch (e) {}
      };
      ws.onerror = () => fireReady();
    } catch (e) {
      fireReady();
    }

    setTimeout(fireReady, 450);
  },

  sendDuelHandshake() {
    const d = this.state.duel;
    // CRITICAL: Must include both `playerName` and `isHost` to match InternetDuelManager.kt & BluetoothDuelManager.kt!
    this.sendDuelPacket("HANDSHAKE", {
      playerName: d.playerName,
      name: d.playerName,
      isHost: Boolean(d.isHost),
      roomCode: d.roomCode || "",
      appVersion: "4.12.0"
    });
  },

  sendDuelPacket(type, dataObj = {}) {
    const d = this.state.duel;
    if (d.isBotMode) return;
    const cleanCode = String(d.roomCode || "0000").trim();
    const ntfyTopic = `voca_duel_${cleanCode}`;
    const mqttTopic = `vocaplay/duel/room/${cleanCode}`;
    const packetId = `${d.senderId}_${Date.now()}_${Math.floor(Math.random() * 100000)}`;

    const envelope = {
      packetId,
      senderId: d.senderId,
      roomCode: cleanCode,
      type,
      data: dataObj,
      sender: d.playerName,
      timestamp: Date.now()
    };

    d.processedPacketIds.add(packetId);
    const rawJson = JSON.stringify(envelope);

    // 0. Send via Native Windows TCP 8888 / Bluetooth RFCOMM socket if active!
    if (d.nativeBridgeAvailable && (d.usingNativeSocket || d.connectionMedium === "WIFI" || d.connectionMedium === "BLUETOOTH")) {
      this.callNativeDuelApi("send", { type, data: dataObj });
    } else if (d.nativeBridgeAvailable && d.connectionMedium === "ONLINE") {
      this.callNativeDuelApi("internet/relay", { rawJson });
    }

    // 1. Send via BroadcastChannel
    if (d.bc) {
      try { d.bc.postMessage(rawJson); } catch (e) {}
    }

    // 2. Send via MQTT over WebSocket (retain host HANDSHAKE so joining Android guests get it immediately)
    if (Array.isArray(d.mqttSockets)) {
      const retain = (type === "HANDSHAKE" && Boolean(d.isHost));
      const pubBytes = this.buildMqttPublishPacket(mqttTopic, rawJson, retain);
      d.mqttSockets.forEach(s => {
        try {
          if (s.readyState === WebSocket.OPEN) s.send(pubBytes);
        } catch (e) {}
      });
    }

    // 3. Send via ntfy.sh HTTPS POST
    fetch(`https://ntfy.sh/${ntfyTopic}`, {
      method: "POST",
      body: rawJson
    }).catch(() => {});
  },

  handleIncomingDuelRawMessage(raw) {
    const d = this.state.duel;
    try {
      const env = typeof raw === "string" ? JSON.parse(raw) : raw;
      if (!env) return;

      const pktId = env.packetId || env.id;
      if (pktId) {
        if (d.processedPacketIds.has(pktId)) return;
        d.processedPacketIds.add(pktId);
      }
      if (env.senderId && env.senderId === d.senderId) return;

      const type = env.type || "";
      const data = env.data || (typeof env.payload === "string" ? JSON.parse(env.payload) : env.payload) || {};

      // Handle Handshake & Connection Lifecycle (100% compatible with InternetDuelManager.kt & BluetoothDuelManager.kt)
      if (type === "HANDSHAKE" || type === "GUEST_JOINED" || type === "JOIN_ROOM") {
        const oppName = data.playerName || data.name || env.sender || "Chiến Binh";
        const incomingIsHost = (data.isHost !== undefined) ? Boolean(data.isHost) : !d.isHost;

        // Ignore reflected handshake from same role on retained MQTT topic unless native socket
        if (!d.usingNativeSocket && type === "HANDSHAKE" && data.isHost !== undefined && incomingIsHost === Boolean(d.isHost)) {
          return;
        }

        d.opponentName = oppName;
        const wasConnected = d.connectionState === "CONNECTED";
        d.connectionState = "CONNECTED";
        d.screenState = "WAITING_OPPONENT";
        d.statusMessage = `Đã kết nối với: ${oppName}!`;

        if (!wasConnected) {
          // Echo HANDSHAKE back so Android peer transitions to CONNECTED (InternetDuelManager.kt line 582)
          this.sendDuelHandshake();
          this.sendDuelPacket("HANDSHAKE_ACK", {
            playerName: d.playerName,
            name: d.playerName,
            isHost: Boolean(d.isHost)
          });
          if (d.isHost) {
            setTimeout(() => this.syncHostConfigToPeer(), 250);
          }
          SoundEngine.playCorrectHit();
          this.toast(`⚔️ Đã kết nối với đối thủ "${oppName}"!`);
        }
        this.render();
        return;
      }

      if (type === "HANDSHAKE_ACK" || type === "WELCOME_START") {
        const oppName = data.playerName || data.name || env.sender || "Chủ Phòng";
        d.opponentName = oppName;
        if (d.connectionState !== "CONNECTED") {
          d.connectionState = "CONNECTED";
          d.screenState = "WAITING_OPPONENT";
          d.statusMessage = `Đã kết nối với chủ phòng: ${oppName}!`;
          SoundEngine.playCorrectHit();
          this.toast(`✅ Đã vào phòng của "${oppName}" thành công!`);
        }
        this.render();
        return;
      }

      if (type === "CONFIG_SYNC") {
        if (data.mode && this.DUEL_GAME_MODES.some(m => m.id === data.mode)) {
          d.gameMode = data.mode;
        }
        if (data.roundsPerMatch) d.roundsPerMatch = data.roundsPerMatch;
        if (data.questionsPerRound) d.questionsPerRound = data.questionsPerRound;
        if (data.timePerQuestion) d.timePerQuestionSec = data.timePerQuestion;
        if (data.distributionMode) d.distributionMode = data.distributionMode;
        d.roundNotification = `📢 Chủ phòng cập nhật cài đặt: ${d.roundsPerMatch} Hiệp • ${d.questionsPerRound} câu/hiệp • ${d.timePerQuestionSec}s/câu`;
        this.render();
        return;
      }

      if (type === "MODE_CHANGE") {
        if (data.mode && this.DUEL_GAME_MODES.some(m => m.id === data.mode)) {
          d.gameMode = data.mode;
          const mObj = this.DUEL_GAME_MODES.find(m => m.id === data.mode);
          d.roundNotification = `📢 Chủ phòng chọn chế độ: ${mObj ? mObj.title : data.mode}`;
          this.render();
        }
        return;
      }

      if (type === "INIT_MATCH") {
        if (data.mode && this.DUEL_GAME_MODES.some(m => m.id === data.mode)) {
          d.gameMode = data.mode;
        }
        if (data.roundsPerMatch) d.roundsPerMatch = data.roundsPerMatch;
        if (data.questionsPerRound) d.questionsPerRound = data.questionsPerRound;
        if (data.timePerQuestion) d.timePerQuestionSec = data.timePerQuestion;

        const qArr = Array.isArray(data.questions) ? data.questions : [];
        d.roundQuestions = qArr.map((qObj, idx) => ({
          id: qObj.id || idx + 1,
          mode: qObj.mode || d.gameMode,
          promptQuestion: qObj.promptQuestion || qObj.word || "",
          promptSubtitle: qObj.promptSubtitle || qObj.phonetics || "",
          correctAnswer: qObj.correctAnswer || qObj.meaning || "",
          options: Array.isArray(qObj.options) ? qObj.options : [],
          explanation: qObj.explanation || ""
        }));
        this.beginDuelCountdown();
        return;
      }

      if (type === "PLAYER_ACTION" || type === "SUBMIT_ANSWER") {
        const pktRound = data.round ?? d.currentRound;
        const pktQ = data.questionIndex ?? d.currentQuestionInRound;
        if (pktRound !== d.currentRound || pktQ !== d.currentQuestionInRound || d.isQuestionResolved) {
          return;
        }
        const isCorrect = Boolean(data.isCorrect);
        const elapsedMs = Number(data.elapsedMs ?? data.timeMs ?? (d.timePerQuestionSec * 1000));
        const timedOut = Boolean(data.timedOut);

        d.oppSubmission = { isCorrect, elapsedMs, timedOut };
        d.opponentHasAnswered = true;

        if (d.mySubmission) {
          this.resolveCurrentDuelQuestion();
        } else {
          d.roundNotification = timedOut
            ? "⏰ Đối thủ đã hết giờ! Hãy chọn đáp án ngay!"
            : "⚡ Đối thủ đã trả lời xong! Hãy chọn đáp án của bạn trước khi hết giờ!";
          this.render();
        }
        return;
      }

      if (type === "EMOTE") {
        const emoji = data.emoji || env.payload || "🔥";
        d.floatingEmote = `${d.opponentName}: ${emoji}`;
        this.render();
        setTimeout(() => {
          d.floatingEmote = null;
          this.render();
        }, 2500);
        return;
      }

      if (type === "REMATCH") {
        if (d.screenState === "MATCH_OVER") {
          d.roundNotification = "🔄 Đối thủ yêu cầu đấu lại!";
          if (d.isHost) {
            this.hostStartConnectedMatch();
          } else {
            this.beginDuelCountdown();
          }
        }
      }
    } catch (e) {}
  },

  selectDuelGameMode(modeId) {
    const d = this.state.duel;
    d.gameMode = modeId;
    if (d.isHost && !d.isBotMode && d.connectionState === "CONNECTED") {
      this.sendDuelPacket("MODE_CHANGE", { mode: modeId });
      this.syncHostConfigToPeer();
    }
    this.render();
  },

  updateDuelHostConfig(patch) {
    const d = this.state.duel;
    Object.assign(d, patch);
    if (d.isHost && !d.isBotMode && d.connectionState === "CONNECTED") {
      this.syncHostConfigToPeer();
    }
    this.render();
  },

  syncHostConfigToPeer() {
    const d = this.state.duel;
    if (!d.isHost || d.isBotMode) return;
    this.sendDuelPacket("CONFIG_SYNC", {
      mode: d.gameMode,
      roundsPerMatch: d.roundsPerMatch,
      questionsPerRound: d.questionsPerRound,
      timePerQuestion: d.timePerQuestionSec,
      distributionMode: d.distributionMode
    });
  },

  // --- QUESTION GENERATOR (Matching generateDuelQuestions in BluetoothDuelViewModel.kt) ---
  scrambleDuelWord(word) {
    const clean = String(word || "").trim().toUpperCase();
    if (clean.length <= 3) return clean.split("").join(" ");
    const chars = clean.split("");
    let shuffled = this.shuffleArray(chars);
    let attempts = 0;
    while (shuffled.join("") === chars.join("") && attempts < 10) {
      shuffled = this.shuffleArray(chars);
      attempts++;
    }
    return shuffled.join(" ");
  },

  generateDuelQuestionsList(count, rootMode, customPool = null) {
    const rawPool = customPool || (this.state.words.length >= 6 ? this.state.words : (window.BQ_INITIAL_WORDS || []));
    const effectivePool = rawPool.length >= 4 ? rawPool : [
      { id: 1, word: "Resilient", meaning: "Kiên cường, bền bỉ", pronunciation: "/rɪˈzɪl.jənt/" },
      { id: 2, word: "Collaborate", meaning: "Hợp tác, cộng tác", pronunciation: "/kəˈlæb.ə.reɪt/" },
      { id: 3, word: "Innovative", meaning: "Sáng tạo, đổi mới", pronunciation: "/ˈɪn.ə.veɪ.tɪv/" },
      { id: 4, word: "Perseverance", meaning: "Sự kiên trì, bền chí", pronunciation: "/ˌpɜː.sɪˈvɪə.rəns/" },
      { id: 5, word: "Triumph", meaning: "Chiến thắng vẻ vang", pronunciation: "/ˈtraɪ.əmf/" },
      { id: 6, word: "Eloquent", meaning: "Hùng biện, lưu loát", pronunciation: "/ˈel.ə.kwənt/" }
    ];

    const pickedWords = [];
    while (pickedWords.length < count) {
      pickedWords.push(...this.shuffleArray(effectivePool));
    }
    const targetWords = pickedWords.slice(0, count);
    const concreteModes = ["FAST_CHOICE", "REVERSE_MEANING", "TRUE_FALSE", "WORD_SCRAMBLE"];

    return targetWords.map((word, index) => {
      const modeForQ = rootMode === "RANDOM_CHAOS"
        ? concreteModes[index % concreteModes.length]
        : rootMode;

      if (modeForQ === "REVERSE_MEANING") {
        const correct = word.word;
        const distractors = this.shuffleArray(effectivePool.filter(x => x.id !== word.id)).slice(0, 3).map(x => x.word);
        return {
          id: word.id || index + 1,
          mode: "REVERSE_MEANING",
          promptQuestion: word.meaning,
          promptSubtitle: "Chọn từ tiếng Anh chính xác",
          correctAnswer: correct,
          options: this.shuffleArray([correct, ...distractors]),
          explanation: `${word.word} [${word.pronunciation || ""}]: ${word.meaning}`
        };
      }

      if (modeForQ === "TRUE_FALSE") {
        const isTrue = (index % 2 === 0);
        const otherWord = effectivePool.find(x => x.id !== word.id) || { meaning: "Nghĩa không chính xác" };
        const displayedMeaning = isTrue ? word.meaning : otherWord.meaning;
        const correct = isTrue ? "ĐÚNG" : "SAI";
        return {
          id: word.id || index + 1,
          mode: "TRUE_FALSE",
          promptQuestion: `${word.word} = ${displayedMeaning}`,
          promptSubtitle: "Cặp từ và nghĩa này Đúng hay Sai?",
          correctAnswer: correct,
          options: ["ĐÚNG", "SAI"],
          explanation: `${word.word} có nghĩa là: ${word.meaning}`
        };
      }

      if (modeForQ === "WORD_SCRAMBLE") {
        const correct = word.word;
        const scrambled = this.scrambleDuelWord(word.word);
        const distractors = this.shuffleArray(effectivePool.filter(x => x.id !== word.id)).slice(0, 3).map(x => x.word);
        return {
          id: word.id || index + 1,
          mode: "WORD_SCRAMBLE",
          promptQuestion: scrambled,
          promptSubtitle: `Gợi ý nghĩa: ${word.meaning}`,
          correctAnswer: correct,
          options: this.shuffleArray([correct, ...distractors]),
          explanation: `Từ gốc: ${word.word} (${word.meaning})`
        };
      }

      // Default FAST_CHOICE
      const correct = word.meaning;
      const distractors = this.shuffleArray(effectivePool.filter(x => x.id !== word.id)).slice(0, 3).map(x => x.meaning);
      return {
        id: word.id || index + 1,
        mode: "FAST_CHOICE",
        promptQuestion: word.word,
        promptSubtitle: word.pronunciation || "/.../",
        correctAnswer: correct,
        options: this.shuffleArray([correct, ...distractors]),
        explanation: `Nghĩa: ${word.meaning}`
      };
    });
  },

  startBotDuelMatch() {
    const d = this.state.duel;
    d.isBotMode = true;
    d.connectionMode = "BOT";
    d.isHost = true;
    const diffObj = this.DUEL_AI_DIFFICULTIES.find(x => x.id === d.aiDifficulty) || this.DUEL_AI_DIFFICULTIES[1];
    d.opponentName = diffObj.botName;
    const totalQ = Math.max(1, d.roundsPerMatch * d.questionsPerRound);
    d.roundQuestions = this.generateDuelQuestionsList(totalQ, d.gameMode);
    this.beginDuelCountdown();
  },

  startBotDuelWithCurrentSettings() {
    this.startBotDuelMatch();
  },

  hostStartConnectedMatch() {
    const d = this.state.duel;
    if (d.isBotMode) {
      this.startBotDuelMatch();
      return;
    }
    const totalQ = Math.max(1, d.roundsPerMatch * d.questionsPerRound);
    const hostQuestions = this.generateDuelQuestionsList(totalQ, d.gameMode);
    d.roundQuestions = hostQuestions;

    if (d.isHost) {
      let clientQuestions = hostQuestions;
      if (d.distributionMode === "SHUFFLED") {
        const qPerR = d.questionsPerRound;
        const chunked = [];
        for (let i = 0; i < hostQuestions.length; i += qPerR) {
          chunked.push(...this.shuffleArray(hostQuestions.slice(i, i + qPerR)));
        }
        clientQuestions = chunked;
      } else if (d.distributionMode === "DIFFERENT_EQUAL") {
        clientQuestions = this.generateDuelQuestionsList(totalQ, d.gameMode);
      }

      this.sendDuelPacket("INIT_MATCH", {
        mode: d.gameMode,
        roundsPerMatch: d.roundsPerMatch,
        questionsPerRound: d.questionsPerRound,
        timePerQuestion: d.timePerQuestionSec,
        distributionMode: d.distributionMode,
        questions: clientQuestions.map(q => ({
          id: q.id,
          mode: q.mode,
          promptQuestion: q.promptQuestion,
          promptSubtitle: q.promptSubtitle,
          correctAnswer: q.correctAnswer,
          word: q.promptQuestion,
          phonetics: q.promptSubtitle,
          meaning: q.correctAnswer,
          explanation: q.explanation,
          options: q.options
        }))
      });
    }

    this.beginDuelCountdown();
  },

  beginDuelCountdown() {
    const d = this.state.duel;
    if (d.timerId) clearInterval(d.timerId);
    if (d.botTimerId) clearTimeout(d.botTimerId);
    d.playerHp = 100;
    d.opponentHp = 100;
    d.currentRound = 1;
    d.currentQuestionInRound = 1;
    d.countdownNumber = 3;
    d.roundRecap = null;
    d.screenState = "COUNTDOWN";
    const modeObj = this.DUEL_GAME_MODES.find(m => m.id === d.gameMode) || this.DUEL_GAME_MODES[0];
    d.roundNotification = `${modeObj.emoji} Chế độ: ${modeObj.title}`;
    SoundEngine.playCountdownTick(3);
    this.render();

    d.timerId = setInterval(() => {
      d.countdownNumber -= 1;
      if (d.countdownNumber > 0) {
        SoundEngine.playCountdownTick(d.countdownNumber);
        this.render();
      } else {
        clearInterval(d.timerId);
        d.timerId = null;
        SoundEngine.playBattleStartHorn();
        this.startDuelRound(1);
      }
    }, 900);
  },

  startDuelRound(roundNum) {
    const d = this.state.duel;
    d.currentRound = roundNum;
    d.currentQuestionInRound = 1;
    d.playerRoundDamageDealt = 0;
    d.opponentRoundDamageDealt = 0;
    d.roundRecap = null;
    this.presentCurrentDuelQuestion();
  },

  presentCurrentDuelQuestion() {
    const d = this.state.duel;
    if (d.timerId) clearInterval(d.timerId);
    if (d.botTimerId) clearTimeout(d.botTimerId);

    const flatIdx = (d.currentRound - 1) * d.questionsPerRound + (d.currentQuestionInRound - 1);
    if (!d.roundQuestions || d.roundQuestions.length === 0) {
      d.roundQuestions = this.generateDuelQuestionsList(Math.max(1, d.roundsPerMatch * d.questionsPerRound), d.gameMode);
    }
    d.currentQuestion = d.roundQuestions[flatIdx] || d.roundQuestions[0];
    d.selectedOption = null;
    d.hasAnswered = false;
    d.opponentHasAnswered = false;
    d.isQuestionResolved = false;
    d.mySubmission = null;
    d.oppSubmission = null;
    d.roundTimeRemaining = d.timePerQuestionSec;
    d.roundStartMs = Date.now();
    d.screenState = "BATTLE";

    const qMode = d.currentQuestion?.mode || d.gameMode;
    const mObj = this.DUEL_GAME_MODES.find(m => m.id === qMode) || this.DUEL_GAME_MODES[0];
    d.roundNotification = `Hiệp ${d.currentRound}/${d.roundsPerMatch} • Câu ${d.currentQuestionInRound}/${d.questionsPerRound} (${mObj.emoji} ${mObj.title})`;
    this.render();

    // Schedule Bot AI response if in Bot/Simulated mode
    if (d.isBotMode) {
      const diffObj = this.DUEL_AI_DIFFICULTIES.find(x => x.id === d.aiDifficulty) || this.DUEL_AI_DIFFICULTIES[1];
      const maxAllowed = Math.max(900, d.timePerQuestionSec * 1000 - 400);
      const rawDelay = diffObj.minMs + Math.random() * (diffObj.maxMs - diffObj.minMs);
      const botDelayMs = Math.min(maxAllowed, Math.round(rawDelay));

      d.botTimerId = setTimeout(() => {
        if (d.screenState !== "BATTLE" || d.isQuestionResolved) return;
        const isBotCorrect = Math.random() <= diffObj.acc;
        d.oppSubmission = {
          isCorrect: isBotCorrect,
          elapsedMs: botDelayMs,
          timedOut: false
        };
        d.opponentHasAnswered = true;
        if (d.mySubmission) {
          this.resolveCurrentDuelQuestion();
        } else {
          d.roundNotification = `⚡ ${d.opponentName} đã chốt đáp án! Hãy trả lời trước khi hết giờ!`;
          this.render();
        }
      }, botDelayMs);
    }

    // Question countdown timer
    d.timerId = setInterval(() => {
      d.roundTimeRemaining -= 1;
      if (d.roundTimeRemaining <= 0) {
        clearInterval(d.timerId);
        d.timerId = null;
        this.handleDuelQuestionTimeout();
      } else {
        this.render();
      }
    }, 1000);
  },

  submitDuelAnswer(option) {
    const d = this.state.duel;
    if (d.hasAnswered || d.isQuestionResolved || d.screenState !== "BATTLE") return;
    const elapsedMs = Math.max(100, Date.now() - d.roundStartMs);
    const isCorrect = option === d.currentQuestion.correctAnswer;

    d.selectedOption = option;
    d.hasAnswered = true;
    d.mySubmission = {
      isCorrect,
      elapsedMs,
      timedOut: false
    };

    if (isCorrect) SoundEngine.playCorrectHit();
    else SoundEngine.playWrongAnswer();

    if (!d.isBotMode) {
      this.sendDuelPacket("PLAYER_ACTION", {
        round: d.currentRound,
        questionIndex: d.currentQuestionInRound,
        isCorrect,
        elapsedMs,
        timedOut: false
      });
    } else if (!d.oppSubmission) {
      // If player answered faster than Bot AI, let Bot finish shortly after while preserving Bot's scheduled speed for fair comparison
      const diffObj = this.DUEL_AI_DIFFICULTIES.find(x => x.id === d.aiDifficulty) || this.DUEL_AI_DIFFICULTIES[1];
      const botSimulatedMs = Math.round(diffObj.minMs + Math.random() * (diffObj.maxMs - diffObj.minMs));
      if (d.botTimerId) clearTimeout(d.botTimerId);
      d.botTimerId = setTimeout(() => {
        if (d.isQuestionResolved) return;
        d.oppSubmission = {
          isCorrect: Math.random() <= diffObj.acc,
          elapsedMs: Math.max(elapsedMs + 250, botSimulatedMs),
          timedOut: false
        };
        d.opponentHasAnswered = true;
        this.resolveCurrentDuelQuestion();
      }, 450);
    }

    if (d.oppSubmission) {
      this.resolveCurrentDuelQuestion();
    } else {
      d.roundNotification = isCorrect
        ? "✅ Bạn đã chốt đáp án! Đang chờ đối thủ trả lời..."
        : "❌ Bạn chọn sai rồi! Đang chờ đối thủ trả lời...";
      this.render();
    }
  },

  handleDuelQuestionTimeout() {
    const d = this.state.duel;
    if (d.isQuestionResolved) return;
    const timeoutMs = d.timePerQuestionSec * 1000;

    if (!d.mySubmission) {
      d.hasAnswered = true;
      d.mySubmission = { isCorrect: false, elapsedMs: timeoutMs, timedOut: true };
      if (!d.isBotMode) {
        this.sendDuelPacket("PLAYER_ACTION", {
          round: d.currentRound,
          questionIndex: d.currentQuestionInRound,
          isCorrect: false,
          elapsedMs: timeoutMs,
          timedOut: true
        });
      }
    }

    if (!d.oppSubmission) {
      d.opponentHasAnswered = true;
      d.oppSubmission = { isCorrect: false, elapsedMs: timeoutMs, timedOut: true };
    }

    this.resolveCurrentDuelQuestion();
  },

  calcDuelDamageForSpeed(elapsedMs) {
    if (elapsedMs <= 3000) return 30;
    if (elapsedMs <= 6500) return 20;
    return 15;
  },

  resolveCurrentDuelQuestion() {
    const d = this.state.duel;
    if (d.isQuestionResolved) return;
    const my = d.mySubmission;
    const opp = d.oppSubmission;
    if (!my || !opp) return;

    d.isQuestionResolved = true;
    if (d.timerId) { clearInterval(d.timerId); d.timerId = null; }
    if (d.botTimerId) { clearTimeout(d.botTimerId); d.botTimerId = null; }

    const fmtSec = (ms) => (ms / 1000).toFixed(1);

    // Exact combat resolution from BluetoothDuelViewModel.kt lines 842-902
    if (my.isCorrect && opp.isCorrect) {
      if (my.elapsedMs < opp.elapsedMs) {
        const dmg = this.calcDuelDamageForSpeed(my.elapsedMs);
        d.playerRoundDamageDealt += dmg;
        d.opponentHp = Math.max(0, d.opponentHp - dmg);
        d.roundNotification = `⚡ Cả 2 cùng ĐÚNG! Bạn nhanh hơn (${fmtSec(my.elapsedMs)}s vs ${fmtSec(opp.elapsedMs)}s) ➔ Thắng câu này (-${dmg} HP đối thủ)!`;
      } else if (opp.elapsedMs < my.elapsedMs) {
        const dmg = this.calcDuelDamageForSpeed(opp.elapsedMs);
        d.opponentRoundDamageDealt += dmg;
        d.playerHp = Math.max(0, d.playerHp - dmg);
        d.roundNotification = `💥 Cả 2 cùng ĐÚNG nhưng đối thủ nhanh hơn (${fmtSec(opp.elapsedMs)}s vs ${fmtSec(my.elapsedMs)}s) ➔ Bạn mất -${dmg} HP!`;
      } else {
        d.roundNotification = `🤝 Cả 2 trả lời ĐÚNG cùng lúc (${fmtSec(my.elapsedMs)}s) ➔ Câu hỏi HÒA!`;
      }
    } else if (my.isCorrect && !opp.isCorrect) {
      const dmg = this.calcDuelDamageForSpeed(my.elapsedMs);
      d.playerRoundDamageDealt += dmg;
      d.opponentHp = Math.max(0, d.opponentHp - dmg);
      const oppReason = opp.timedOut ? "đối thủ hết giờ" : "đối thủ trả lời sai";
      d.roundNotification = `🎯 Bạn ĐÚNG (${fmtSec(my.elapsedMs)}s), ${oppReason} ➔ Thắng câu này (-${dmg} HP đối thủ)!`;
    } else if (!my.isCorrect && opp.isCorrect) {
      const dmg = this.calcDuelDamageForSpeed(opp.elapsedMs);
      d.opponentRoundDamageDealt += dmg;
      d.playerHp = Math.max(0, d.playerHp - dmg);
      const myReason = my.timedOut ? "Bạn hết giờ" : "Bạn trả lời sai";
      d.roundNotification = `💥 ${myReason}, đối thủ ĐÚNG (${fmtSec(opp.elapsedMs)}s) ➔ Bạn mất -${dmg} HP!`;
    } else {
      const drawDetail = (my.timedOut && opp.timedOut)
        ? "⏰ Cả 2 cùng hết giờ!"
        : (my.timedOut || opp.timedOut)
        ? "🤝 Không ai trả lời đúng!"
        : "🤝 Cả 2 cùng trả lời SAI!";
      d.roundNotification = `${drawDetail} Câu hỏi này tính HÒA (0 sát thương)!`;
    }

    this.render();

    setTimeout(() => {
      this.proceedAfterDuelQuestion();
    }, 1800);
  },

  proceedAfterDuelQuestion() {
    const d = this.state.duel;
    if (d.playerHp <= 0) {
      this.endDuelMatch(false, "Hết máu!");
      return;
    }
    if (d.opponentHp <= 0) {
      this.endDuelMatch(true, "Đối thủ đã hết máu!");
      return;
    }

    if (d.currentQuestionInRound < d.questionsPerRound) {
      d.currentQuestionInRound += 1;
      this.presentCurrentDuelQuestion();
    } else {
      this.finishCurrentDuelRound();
    }
  },

  finishCurrentDuelRound() {
    const d = this.state.duel;
    if (d.playerHp <= 0) {
      this.endDuelMatch(false, "Hết máu!");
      return;
    }
    if (d.opponentHp <= 0) {
      this.endDuelMatch(true, "Đối thủ đã hết máu!");
      return;
    }

    let roundWon = null;
    if (d.playerRoundDamageDealt > d.opponentRoundDamageDealt) roundWon = true;
    else if (d.playerRoundDamageDealt < d.opponentRoundDamageDealt) roundWon = false;

    const recapMsg = roundWon === true
      ? `🎉 CHÚC MỪNG BẠN THẮNG HIỆP ${d.currentRound}! Đòn đánh xuất sắc! ⚔️`
      : roundWon === false
      ? `💪 ĐỪNG NẢN LÒNG! Cố gắng bứt phá ở hiệp sau nhé! 🛡️`
      : `🤝 HIỆP ĐẤU HÒA ĐIỂM CÂN NÃO!`;

    d.roundRecap = {
      roundNumber: d.currentRound,
      playerRoundWon: roundWon,
      playerDamageDealt: d.playerRoundDamageDealt,
      opponentDamageDealt: d.opponentRoundDamageDealt,
      message: recapMsg
    };
    d.screenState = "ROUND_RECAP";
    if (roundWon === true) SoundEngine.playCorrectHit();
    else if (roundWon === false) SoundEngine.playWrongAnswer();
    this.render();

    setTimeout(() => {
      if (d.screenState !== "ROUND_RECAP") return;
      const nextRound = d.currentRound + 1;
      if (nextRound <= d.roundsPerMatch) {
        this.startDuelRound(nextRound);
      } else {
        this.determineFinalDuelMatchResult();
      }
    }, 2300);
  },

  determineFinalDuelMatchResult() {
    const d = this.state.duel;
    if (d.playerHp > d.opponentHp) {
      this.endDuelMatch(true, `Chiến thắng với lượng máu áp đảo (${d.playerHp} HP vs ${d.opponentHp} HP)!`);
    } else if (d.playerHp < d.opponentHp) {
      this.endDuelMatch(false, `Đối thủ còn nhiều máu hơn (${d.opponentHp} HP vs ${d.playerHp} HP)!`);
    } else {
      this.endDuelMatch(true, `Hòa điểm cân não (${d.playerHp} HP vs ${d.opponentHp} HP)!`);
    }
  },

  endDuelMatch(won, reason) {
    const d = this.state.duel;
    if (d.timerId) { clearInterval(d.timerId); d.timerId = null; }
    if (d.botTimerId) { clearTimeout(d.botTimerId); d.botTimerId = null; }

    d.isWinner = won;
    d.finalTitle = won ? "🏆 CHIẾN THẮNG CHUNG CUỘC!" : "💀 BẠN ĐÃ THUA TRẬN CHUNG CUỘC";
    d.roundNotification = reason;
    d.earnedXp = won ? 150 : 50;
    d.earnedCoins = won ? 50 : 15;
    d.screenState = "MATCH_OVER";

    this.awardXpAndCoins(d.earnedXp, d.earnedCoins);
    if (won) {
      Fireworks.launch();
      SoundEngine.playFinalVictoryCelebration();
    } else {
      SoundEngine.playDefeatResult();
    }
    this.render();
  },

  rematchDuel() {
    const d = this.state.duel;
    if (d.isBotMode) {
      this.startBotDuelMatch();
    } else {
      this.sendDuelPacket("REMATCH", { request: true });
      if (d.isHost) {
        this.hostStartConnectedMatch();
      } else {
        this.beginDuelCountdown();
      }
    }
  },

  sendDuelEmote(emote) {
    const d = this.state.duel;
    d.floatingEmote = `${d.playerName}: ${emote}`;
    if (!d.isBotMode) {
      this.sendDuelPacket("EMOTE", { emoji: emote });
    }
    this.render();
    setTimeout(() => {
      d.floatingEmote = null;
      this.render();
    }, 2500);
  }
});

// ============================================================================
// TAB 5: DIRECT AI COMMUNICATION ROOM (EMMA & ALEX)
// ============================================================================
Object.assign(App, {
  resetCommGreeting(speakNow = false) {
    const isFemale = this.state.commPartnerGender === "female";
    const name = isFemale ? "Emma" : "Alex";
    const greeting = `Hi there! I'm ${name}, your personal English speaking partner. What topic would you like to talk about today? Feel free to speak or type in English (or Vietnamese if you need help)! 😊`;
    this.state.commMessages = [
      { id: "comm_init", content: greeting, correction: null, isUser: false }
    ];
    if (speakNow) this.speak(greeting, this.state.commPartnerGender);
  },

  renderCommunicationTab() {
    const isFemale = this.state.commPartnerGender === "female";
    const partnerName = isFemale ? "Emma (Giọng Nữ Bản Xứ)" : "Alex (Giọng Nam Bản Xứ)";

    return `
      <div class="container-max">
        <div class="card" style="padding:14px 18px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
            <div style="display:flex;align-items:center;gap:12px;">
              <div style="font-size:38px;">${isFemale ? "👩‍🏫" : "👨‍🏫"}</div>
              <div>
                <h2 style="font-size:18px;font-weight:900;color:var(--primary);">🗣️ Phòng Giao Tiếp AI Trực Tiếp: ${partnerName}</h2>
                <div style="font-size:12px;color:var(--on-surface-variant);">Tự động phát âm phản hồi & nhắc sửa lỗi ngữ pháp tức thì (Instant Correction)</div>
              </div>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button class="btn btn-sm ${isFemale ? "btn-primary" : "btn-tonal"}" onclick="App.switchCommPartner('female')">👩‍🏫 Cô Emma (Nữ)</button>
              <button class="btn btn-sm ${!isFemale ? "btn-primary" : "btn-tonal"}" onclick="App.switchCommPartner('male')">👨‍🏫 Thầy Alex (Nam)</button>
              <button class="btn btn-sm btn-tonal" onclick="App.resetCommGreeting(true); App.render();">🔄 Làm mới hội thoại</button>
            </div>
          </div>

          <!-- Voice Pitch / Speed / Mic Lang Controls -->
          <div style="display:flex;gap:18px;align-items:center;flex-wrap:wrap;margin-top:12px;padding-top:10px;border-top:1px solid var(--outline-variant);font-size:12.5px;">
            <div style="display:flex;align-items:center;gap:6px;">
              <span style="font-weight:700;">🎵 Độ cao giọng (${this.state.commPitchMultiplier.toFixed(1)}x):</span>
              <input type="range" min="0.7" max="1.4" step="0.1" value="${this.state.commPitchMultiplier}"
                onchange="App.state.commPitchMultiplier = parseFloat(this.value); App.saveState(); App.render();" />
            </div>
            <div style="display:flex;align-items:center;gap:6px;">
              <span style="font-weight:700;">⏩ Tốc độ nói (${this.state.commSpeedMultiplier.toFixed(1)}x):</span>
              <input type="range" min="0.7" max="1.4" step="0.1" value="${this.state.commSpeedMultiplier}"
                onchange="App.state.commSpeedMultiplier = parseFloat(this.value); App.saveState(); App.render();" />
            </div>
            <div style="display:flex;align-items:center;gap:6px;">
              <span style="font-weight:700;">🎙️ Ngôn ngữ Mic:</span>
              <select class="select" style="width:auto;padding:4px 10px;" onchange="App.state.commSpeechLanguage = this.value; App.saveState(); App.render();">
                <option value="auto" ${!this.state.commSpeechLanguage || this.state.commSpeechLanguage === "auto" ? "selected" : ""}>🌐 Tự động (Auto - Cùng ngôn ngữ)</option>
                <option value="en-US" ${this.state.commSpeechLanguage === "en-US" ? "selected" : ""}>🇺🇸 Tiếng Anh (en-US)</option>
                <option value="vi-VN" ${this.state.commSpeechLanguage === "vi-VN" ? "selected" : ""}>🇻🇳 Tiếng Việt (vi-VN)</option>
              </select>
            </div>
          </div>
        </div>

        <div class="chat-container">
          <div class="chat-messages" id="comm-messages-box">
            ${this.state.commMessages.map(m => `
              <div class="chat-bubble ${m.isUser ? "user" : "ai"}">
                <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:10px;">
                  <div style="white-space:pre-line;">${this.escapeHtml(m.content)}</div>
                  <button class="btn btn-sm btn-tonal" style="padding:4px 8px;flex-shrink:0;" onclick="App.speak('${this.escapeHtml(m.content).replace(/'/g, "\\'")}', '${this.state.commPartnerGender}')">🔊</button>
                </div>
                ${m.correction ? `
                  <div class="correction-card">
                    <strong>💡 Gợi ý sửa lỗi & diễn đạt tự nhiên hơn:</strong><br/>
                    ${this.escapeHtml(m.correction)}
                  </div>
                ` : ""}
              </div>
            `).join("")}
            ${this.state.isCommLoading ? `<div class="chat-bubble ai">⏳ ${isFemale ? "Emma" : "Alex"} đang suy nghĩ và trả lời...</div>` : ""}
          </div>

          <div class="chat-input-bar">
            <button class="btn btn-secondary" title="Nói qua Micro" onclick="App.startCommVoiceInput()">
              🎙️ Nói
            </button>
            <input type="text" id="comm-text-input" class="input" placeholder="${!this.state.commSpeechLanguage || this.state.commSpeechLanguage === "auto" ? "Tự động nhận diện: nói hoặc nhập tiếng Việt / tiếng Anh, AI sẽ trả lời cùng ngôn ngữ..." : "Nhập câu giao tiếp tiếng Anh hoặc tiếng Việt..."}"
              onkeydown="if(event.key==='Enter') App.sendCommMessage()" />
            <button class="btn btn-primary" onclick="App.sendCommMessage()">Gửi ➤</button>
          </div>
        </div>
      </div>
    `;
  },

  switchCommPartner(gender) {
    this.state.commPartnerGender = gender;
    this.saveState();
    this.resetCommGreeting(true);
    this.render();
  },

  startCommVoiceInput() {
    const lang = this.state.commSpeechLanguage || "auto";
    this.startSpeechRecognition(lang, (transcript) => {
      const inp = document.getElementById("comm-text-input");
      if (inp) inp.value = transcript;
      this.sendCommMessage(transcript);
    });
  },

  async sendCommMessage(overrideText = null) {
    const inp = document.getElementById("comm-text-input");
    const text = (overrideText !== null ? overrideText : (inp?.value || "")).trim();
    if (!text || this.state.isCommLoading) return;
    if (inp) inp.value = "";

    this.state.commMessages.push({
      id: `u_${Date.now()}`,
      content: text,
      correction: null,
      isUser: true
    });
    this.state.isCommLoading = true;
    this.render();
    this.scrollChatToBottom("comm-messages-box");

    const partnerName = this.state.commPartnerGender === "female" ? "Emma" : "Alex";
    const micMode = this.state.commSpeechLanguage || "auto";
    const sysPrompt = micMode === "auto"
      ? `You are ${partnerName}, a friendly bilingual speaking & language partner.
CRITICAL LANGUAGE RULE: Automatically detect the language of the user's latest message (for example: Vietnamese, English, or any other language) and you MUST write your conversational reply in THAT EXACT SAME LANGUAGE as the user!
- If the user spoke or wrote in Vietnamese, reply naturally and concisely (1-3 sentences) in Vietnamese, ending with a follow-up question in Vietnamese.
- If the user spoke or wrote in English, reply naturally and concisely (1-3 sentences) in English, ending with a follow-up question in English. And ONLY if they made a clear English grammar/vocabulary mistake, append a correction block at the very end in exact format:
[[CORRECTION]]
• Câu chuẩn hơn: "<natural English sentence>"
• Giải thích ngắn: <brief explanation in Vietnamese>
[[/CORRECTION]]
- If the user used any other language, reply naturally in that exact same language without adding a correction block.`
      : `You are ${partnerName}, a friendly native English speaking partner.
1. Reply naturally and concisely (1-3 sentences) to keep the conversation flowing, ending with an engaging follow-up question.
2. If the user made any English grammar/vocabulary mistake or spoke in Vietnamese, append a correction block at the very end in exact format:
[[CORRECTION]]
• Câu chuẩn hơn: "<natural English sentence>"
• Giải thích ngắn: <brief explanation in Vietnamese>
[[/CORRECTION]]`;

    const historyContents = this.state.commMessages
      .filter(m => m.content && !m.content.startsWith("⚠️") && !m.content.startsWith("❌") && !m.content.startsWith("ERROR:"))
      .slice(-8)
      .map(m => ({
        role: m.isUser ? "user" : "model",
        parts: [{ text: String(m.content).split("[[CORRECTION]]")[0].trim() }]
      }));
    while (historyContents.length > 1 && historyContents[0].role !== "user") {
      historyContents.shift();
    }

    const raw = await GeminiService.callGenerateContent(
      this.state.userGeminiApiKey,
      historyContents,
      { parts: [{ text: sysPrompt }] },
      false,
      800,
      0.4
    );

    this.state.isCommLoading = false;
    let reply = raw;
    let correction = null;

    if (raw === "API_KEY_MISSING") {
      reply = "⚠️ Bạn chưa nhập Gemini API Key! Hãy vào mục Cài đặt (⚙️) ở thanh bên trái và dán Gemini API Key để trò chuyện trực tiếp cùng mình nhé!";
    } else if (raw.startsWith("ERROR:")) {
      reply = `❌ Lỗi kết nối AI: ${raw.slice(6).trim()}\n\n💡 Hãy kiểm tra lại kết nối mạng hoặc Gemini API Key trong tab Cài đặt (⚙️).`;
    } else if (raw.includes("[[CORRECTION]]")) {
      const parts = raw.split("[[CORRECTION]]");
      reply = parts[0].trim();
      correction = (parts[1] || "").replace("[[/CORRECTION]]", "").trim();
    }

    this.state.commMessages.push({
      id: `ai_${Date.now()}`,
      content: reply,
      correction,
      isUser: false
    });

    this.render();
    this.scrollChatToBottom("comm-messages-box");
    if (raw !== "API_KEY_MISSING" && !raw.startsWith("ERROR:")) {
      this.speak(reply, this.state.commPartnerGender);
    }
  }
});

// ============================================================================
// TAB 6: AI CHAT ASSISTANT (TRỢ LÝ AI HỌC TIẾNG ANH)
// ============================================================================
Object.assign(App, {
  renderChatAiTab() {
    const quickPrompts = [
      "Phân biệt Make và Do kèm ví dụ dễ nhớ",
      "Cách dùng thì Hiện tại hoàn thành ngắn gọn",
      "Cho 5 cụm từ (Collocations) ăn điểm IELTS Speaking",
      "Dịch và giải thích câu: 'It's a blessing in disguise'"
    ];

    return `
      <div class="container-max">
        <div class="card" style="padding:14px 18px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
            <div>
              <h2 style="font-size:18px;font-weight:900;color:var(--primary);">🤖 Trợ Lý AI Học Tiếng Anh Chuyên Sâu</h2>
              <div style="font-size:12px;color:var(--on-surface-variant);">Hỏi đáp ngữ pháp, giải nghĩa từ vựng, sửa bài viết và dịch thuật chuẩn xác</div>
            </div>
            <button class="btn btn-sm btn-tonal" onclick="App.clearChatAiHistory()">🗑️ Xóa lịch sử chat</button>
          </div>
          <div class="chip-row" style="margin-top:10px;">
            ${quickPrompts.map(p => `
              <button class="chip" onclick="App.sendChatAiMessage('${this.escapeHtml(p).replace(/'/g, "\\'")}')">✨ ${this.escapeHtml(p)}</button>
            `).join("")}
          </div>
        </div>

        <div class="chat-container">
          <div class="chat-messages" id="ai-messages-box">
            ${this.state.chatMessages.map(m => `
              <div class="chat-bubble ${m.isUser ? "user" : "ai"}">
                <div style="white-space:pre-line;">${this.escapeHtml(m.content)}</div>
              </div>
            `).join("")}
            ${this.state.isChatLoading ? `<div class="chat-bubble ai">⏳ Trợ lý AI đang soạn câu trả lời...</div>` : ""}
          </div>

          <div class="chat-input-bar">
            <input type="text" id="ai-chat-input" class="input" placeholder="Đặt câu hỏi bất kỳ về tiếng Anh cho Trợ lý AI..."
              onkeydown="if(event.key==='Enter') App.sendChatAiMessage()" />
            <button class="btn btn-primary" onclick="App.sendChatAiMessage()">Gửi câu hỏi ➤</button>
          </div>
        </div>
      </div>
    `;
  },

  clearChatAiHistory() {
    this.state.chatMessages = [
      {
        id: "init_chat",
        content: "Xin chào! Tôi là Trợ lý AI học tiếng Anh. Bạn có thể hỏi bất kỳ điều gì về từ vựng, ngữ pháp, sửa lỗi câu hoặc dịch thuật! 🎯",
        isUser: false
      }
    ];
    this.render();
  },

  async sendChatAiMessage(overrideText = null) {
    const inp = document.getElementById("ai-chat-input");
    const text = (overrideText !== null ? overrideText : (inp?.value || "")).trim();
    if (!text || this.state.isChatLoading) return;
    if (inp) inp.value = "";

    this.state.chatMessages.push({
      id: `cu_${Date.now()}`,
      content: text,
      isUser: true
    });
    this.state.isChatLoading = true;
    this.render();
    this.scrollChatToBottom("ai-messages-box");

    const sys = "Bạn là trợ lý chuyên gia dạy tiếng Anh cho người Việt. Hãy trả lời đúng trọng tâm, trình bày rõ ràng, dễ hiểu, có ví dụ minh họa tiếng Anh kèm dịch nghĩa tiếng Việt.";
    const contents = this.state.chatMessages
      .filter(m => m.content && !m.content.startsWith("⚠️") && !m.content.startsWith("❌") && !m.content.startsWith("ERROR:"))
      .slice(-8)
      .map(m => ({
        role: m.isUser ? "user" : "model",
        parts: [{ text: m.content }]
      }));
    while (contents.length > 1 && contents[0].role !== "user") {
      contents.shift();
    }

    const res = await GeminiService.callGenerateContent(
      this.state.userGeminiApiKey,
      contents,
      { parts: [{ text: sys }] }
    );

    this.state.isChatLoading = false;
    const reply = res === "API_KEY_MISSING"
      ? "⚠️ Bạn chưa cấu hình Gemini API Key! Hãy mở mục Cài đặt (⚙️) và nhập Gemini API Key miễn phí từ Google AI Studio để kích hoạt Trợ lý AI nhé."
      : res;

    this.state.chatMessages.push({
      id: `cai_${Date.now()}`,
      content: reply,
      isUser: false
    });
    this.render();
    this.scrollChatToBottom("ai-messages-box");
  }
});

// ============================================================================
// TAB 7: SETTINGS SCREEN (API KEY, REMINDER, IMPORT/EXPORT, THEME, VERSION)
// ============================================================================
Object.assign(App, {
  renderSettingsTab() {
    const themes = [
      { id: "blue", label: "💙 Xanh Dương", color: "#0061A4" },
      { id: "green", label: "💚 Xanh Lá", color: "#006D3B" },
      { id: "purple", label: "💜 Tím Mộng Mơ", color: "#6750A4" },
      { id: "orange", label: "🧡 Cam Năng Động", color: "#9C4100" },
      { id: "sakura", label: "🌸 Hồng Anh Đào", color: "#B90063" },
      { id: "neon", label: "⚡ Tương Lai Neon", color: "#006874" },
      { id: "midnight", label: "🖤 Đêm Huyền Bí", color: "#37474F" }
    ];

    const timeStr = `${String(this.state.reminderHour).padStart(2, "0")}:${String(this.state.reminderMinute).padStart(2, "0")}`;
    const impStats = this.lastImportStats;

    return `
      <div class="container-max">
        <div style="margin-bottom:16px;">
          <h1 style="font-size:22px;font-weight:900;">⚙️ Cài Đặt Hệ Thống & Quản Lý Dữ Liệu</h1>
          <div style="font-size:12.5px;color:var(--on-surface-variant);">Cấu hình Gemini AI, Nhắc nhở học tập thông minh, Giao diện và Nhập/Xuất file Word (.docx) / Excel (.xlsx) / TXT</div>
        </div>

        <div class="grid-2">
          <!-- Column 1: AI Key & Reminder -->
          <div>
            <!-- Gemini API Key Card -->
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:center;">
                <h3 style="font-size:16px;font-weight:900;color:var(--primary);">🔑 Cấu Hình Trí Tuệ Nhân Tạo (Gemini API Key)</h3>
                <span class="badge" style="background:${this.state.userGeminiApiKey ? "var(--success-container)" : "var(--error-container)"};color:${this.state.userGeminiApiKey ? "var(--success)" : "var(--error)"};">
                  ${this.state.userGeminiApiKey ? "Đã kết nối ✓" : "Chưa nhập Key"}
                </span>
              </div>
              <p style="font-size:12.5px;color:var(--on-surface-variant);margin:6px 0 12px;">
                Dùng cho các tính năng AI (Phòng Giao tiếp Emma/Alex, Trợ lý Chat AI, Kiểm tra ngữ pháp AI, Tạo bộ từ AI, Camera AI). Lấy mã miễn phí tại <strong>aistudio.google.com</strong>.
              </p>
              <div style="display:flex;gap:8px;">
                <input type="password" id="settings-api-key-input" class="input" placeholder="Dán mã AIzaSy... của bạn vào đây"
                  value="${this.escapeHtml(this.state.userGeminiApiKey)}" />
                <button class="btn btn-primary" onclick="App.saveApiKeyFromSettings()">💾 Lưu Key</button>
                ${this.state.userGeminiApiKey ? `<button class="btn btn-tonal" onclick="document.getElementById('settings-api-key-input').value=''; App.saveApiKeyFromSettings();">Xóa</button>` : ""}
              </div>
            </div>

            <!-- Quick Display Toggle Card (1 Word / 1 Sentence Pattern / Both) -->
            ${typeof this.renderQuickDisplaySettingsCard === "function" ? this.renderQuickDisplaySettingsCard() : ""}

            <!-- Sound & Reminder Settings Card -->
            <div class="card">
              <h3 style="font-size:16px;font-weight:900;color:var(--primary);margin-bottom:10px;">🔔 Âm Thanh & Nhắc Nhở Ôn Tập Hàng Ngày</h3>

              <div style="display:flex;justify-content:space-between;align-items:center;padding:10px 12px;border-radius:12px;background:var(--surface-variant);margin-bottom:12px;">
                <div>
                  <div style="font-weight:800;font-size:13.5px;">🔊 Hiệu ứng âm thanh Trò chơi & Đấu 1vs1</div>
                  <div style="font-size:11.5px;color:var(--on-surface-variant);">Âm thanh chiến thắng, đếm ngược và trả lời câu hỏi</div>
                </div>
                <div style="display:flex;gap:8px;">
                  <button class="btn btn-sm btn-tonal" onclick="SoundEngine.playFinalVictoryCelebration()">🎵 Nghe thử</button>
                  <button class="btn btn-sm ${this.state.gameSoundEnabled ? "btn-success" : "btn-tonal"}" onclick="App.toggleQuickSound()">
                    ${this.state.gameSoundEnabled ? "Đang BẬT" : "Đang TẮT"}
                  </button>
                </div>
              </div>

              <!-- Enable Reminder Switch -->
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;">
                <div>
                  <div style="font-weight:800;font-size:14px;">⏰ Bật nhắc nhở học từ vựng hàng ngày</div>
                  <div style="font-size:12px;color:var(--on-surface-variant);">Tự động hiển thị thông báo kèm chuông đúng giờ (${timeStr})</div>
                </div>
                <button class="btn btn-sm ${this.state.reminderEnabled ? "btn-primary" : "btn-tonal"}"
                  onclick="App.state.reminderEnabled = !App.state.reminderEnabled; App.saveState(); App.render();">
                  ${this.state.reminderEnabled ? "✅ Đang BẬT" : "☐ Đang TẮT"}
                </button>
              </div>

              <div class="grid-2" style="gap:10px;margin-bottom:12px;">
                <div>
                  <label class="field-label">Khung giờ nhắc hàng ngày</label>
                  <div style="display:flex;gap:6px;">
                    <input type="time" class="input" value="${timeStr}" onchange="App.onChangeReminderTime(this.value)" />
                    <button class="btn btn-tonal btn-sm" onclick="App.openReminderTimePickerModal()" title="Chỉnh giờ chi tiết">⚙️ Chọn</button>
                  </div>
                </div>
                <div>
                  <label class="field-label">Kiểu nhắc nhở</label>
                  <select class="select" onchange="App.state.reminderType = this.value; App.saveState(); App.render();">
                    <option value="popup" ${this.state.reminderType === "popup" ? "selected" : ""}>💬 Popup biểu ngữ</option>
                    <option value="sound" ${this.state.reminderType === "sound" ? "selected" : ""}>🔔 Thông báo kèm Chuông</option>
                  </select>
                </div>
              </div>

              <label class="field-label">Nguồn âm thanh chuông báo</label>
              <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
                <button class="btn btn-sm ${this.state.reminderSoundSource === "alarm" ? "btn-primary" : "btn-tonal"}"
                  onclick="App.state.reminderSoundSource='alarm'; App.saveState(); App.render();">⏰ Chuông mặc định</button>
                <button class="btn btn-sm ${this.state.reminderSoundSource === "mp3" ? "btn-primary" : "btn-tonal"}"
                  onclick="document.getElementById('hidden-mp3-input').click()">
                  🎵 Chọn file MP3 ${this.state.reminderMp3Name ? `(${this.escapeHtml(this.state.reminderMp3Name)})` : ""}
                </button>
                <button class="btn btn-sm ${this.state.reminderSoundSource === "recorded" ? "btn-primary" : "btn-tonal"}"
                  onclick="App.toggleVoiceRecordingReminder()">
                  🎙️ ${this.state.isRecordingVoice ? "⏹️ Dừng thu âm" : (this.state.reminderHasRecording ? "Đã thu âm giọng nói ✓" : "Thu âm giọng nói")}
                </button>
              </div>

              <label class="field-label">Lời nhắn khích lệ hiển thị trên Popup</label>
              <input type="text" class="input" value="${this.escapeHtml(this.state.reminderCustomMessage)}"
                oninput="App.state.reminderCustomMessage = this.value; App.saveState();" />

              <div style="display:flex;gap:8px;margin-top:12px;flex-wrap:wrap;">
                <button class="btn btn-tonal btn-sm" onclick="SoundEngine.playReminderSource(App.state.reminderSoundSource, false)">🔊 Nghe thử chuông</button>
                <button class="btn btn-tonal btn-sm" onclick="SoundEngine.stopAllReminderSounds()">⏹️ Dừng chuông</button>
                <button class="btn btn-primary btn-sm" onclick="App.triggerReminderPopup(App.state.reminderType, App.state.reminderSoundSource, App.state.reminderCustomMessage)">
                  🚀 Thử Popup Nhắc Nhở Ngay
                </button>
              </div>
            </div>
          </div>

          <!-- Column 2: Batch Import/Export, Sample Files, Themes, Version & Danger Zone -->
          <div>
            <!-- Batch Import / Export Card -->
            <div class="card">
              <h3 style="font-size:16px;font-weight:900;color:var(--primary);margin-bottom:6px;">📂 Nhập / Xuất Từ Vựng Hàng Loạt (Word, Excel, TXT)</h3>
              <p style="font-size:12.5px;color:var(--on-surface-variant);margin-bottom:12px;">
                Hỗ trợ đầy đủ 8 cột (Từ vựng, Từ loại, Phiên âm, Nghĩa, Ví dụ, Dịch ví dụ, Chủ đề, Trình độ). Tự động nhận diện từ loại và ghi đè thông minh nếu trùng từ!
              </p>

              <!-- Sample Download Box -->
              <div style="padding:10px 12px;border-radius:12px;background:var(--surface-variant);margin-bottom:12px;">
                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
                  <span style="font-size:12px;font-weight:900;color:var(--primary);">📥 XUẤT / TẢI FILE TỪ VỰNG MẪU CHUẨN:</span>
                  <button class="btn btn-sm btn-tonal" style="padding:3px 8px;" onclick="VocabFileHelper.copySampleToClipboard()">📋 Sao chép mẫu</button>
                </div>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                  <button class="btn btn-sm btn-primary" onclick="VocabFileHelper.downloadSample('docx')">📄 Mẫu Word (.docx)</button>
                  <button class="btn btn-sm btn-success" onclick="VocabFileHelper.downloadSample('xlsx')">📊 Mẫu Excel (.xlsx)</button>
                  <button class="btn btn-sm btn-tonal" onclick="VocabFileHelper.downloadSample('txt')">📝 Mẫu Text (.txt)</button>
                </div>
              </div>

              <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);margin-bottom:6px;">📥 NHẬP TỪ VỰNG TỪ FILE MÁY TÍNH:</div>
              <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
                <button class="btn btn-primary btn-sm" onclick="document.getElementById('hidden-import-file-input').click()">
                  📥 Chọn File Word (.docx) / Excel (.xlsx) / TXT
                </button>
                <button class="btn btn-tonal btn-sm" onclick="App.openPasteCsvModal()">
                  📋 Dán Nhanh Văn Bản CSV
                </button>
              </div>

              ${impStats ? `
                <div style="padding:10px 12px;border-radius:12px;background:var(--primary-container);color:var(--on-primary-container);margin-bottom:12px;font-size:12.5px;">
                  <div style="font-weight:900;margin-bottom:4px;">🎉 Kết quả nhập từ vựng gần nhất:</div>
                  <div>✅ Thêm mới thành công: <strong>${impStats.addedCount} từ</strong></div>
                  <div>🔄 Trùng lặp & đã cập nhật (ghi đè): <strong>${impStats.updatedCount} từ</strong></div>
                  ${impStats.errors > 0 ? `<div style="color:var(--error);">❌ Dòng bị lỗi/bỏ qua: <strong>${impStats.errors} dòng</strong></div>` : ""}
                </div>
              ` : ""}

              <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);margin-bottom:6px;">📤 XUẤT KHO TỪ VỰNG HIỆN TẠI RA FILE (${this.state.words.length} TỪ):</div>
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                <button class="btn btn-secondary btn-sm" onclick="VocabFileHelper.exportDocx(App.state.words)">
                  📘 Xuất File Word (.docx)
                </button>
                <button class="btn btn-success btn-sm" onclick="VocabFileHelper.exportXlsx(App.state.words)">
                  📗 Xuất File Excel (.xlsx)
                </button>
                <button class="btn btn-tonal btn-sm" onclick="VocabFileHelper.exportTxt(App.state.words)">
                  📄 Xuất File Văn Bản (.txt)
                </button>
              </div>
            </div>

            <!-- Sentence Patterns Import / Export Card -->
            ${typeof this.renderSentenceImportExportCard === "function" ? this.renderSentenceImportExportCard() : ""}

            <!-- Theme & Appearance Card -->
            <div class="card">
              <h3 style="font-size:16px;font-weight:900;color:var(--primary);margin-bottom:10px;">🎨 Giao Diện Sáng / Tối & Tông Màu Chủ Đạo</h3>
              <div style="display:flex;gap:8px;margin-bottom:14px;">
                ${[
                  ["light", "☀️ Chế độ Sáng"],
                  ["dark", "🌙 Chế độ Tối"],
                  ["system", "💻 Theo Hệ thống"]
                ].map(([m, label]) => `
                  <button class="btn btn-sm btn-block ${this.state.themeMode === m ? "btn-primary" : "btn-tonal"}"
                    onclick="App.state.themeMode='${m}'; App.applyTheme(); App.saveState(); App.render();">
                    ${label}
                  </button>
                `).join("")}
              </div>

              <div style="display:flex;flex-wrap:wrap;gap:8px;">
                ${themes.map(t => {
                  const unlocked = this.state.unlockedThemes.includes(t.id);
                  const active = this.state.selectedTheme === t.id;
                  return `
                    <button class="chip ${active ? "active" : ""}" onclick="${unlocked ? `App.selectThemeColor('${t.id}')` : `App.openShopDialog()`}">
                      <span style="width:10px;height:10px;border-radius:50%;background:${t.color};display:inline-block;"></span>
                      ${t.label} ${unlocked ? "" : "🔒"}
                    </button>
                  `;
                }).join("")}
              </div>
            </div>

            <!-- License Information & Activation Card -->
            ${typeof this.renderLicenseSettingsCard === "function" ? this.renderLicenseSettingsCard() : ""}

            <!-- Version & Dangerous Zone Card -->
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
                <div>
                  <div style="font-weight:900;font-size:14.5px;">🚀 Phiên bản ứng dụng: ${this.escapeHtml(this.state.appVersion)}</div>
                  <div style="font-size:12px;color:var(--on-surface-variant);">BQ VocaPlay 4.12.0 • Desktop & Web Edition</div>
                </div>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                  <button class="btn btn-primary btn-sm" onclick="App.checkAppUpdate()">🔄 Kiểm tra cập nhật</button>
                  <button class="btn btn-tonal btn-sm" onclick="App.resetDefaultWords()">♻️ Khôi phục từ gốc</button>
                </div>
              </div>
              <hr style="border:none;border-top:1px solid var(--outline-variant);margin:12px 0;" />
              <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
                <div>
                  <div style="font-weight:800;font-size:13px;color:var(--error);">⚠️ Vùng Nguy Hiểm (Quản lý kho từ)</div>
                  <div style="font-size:11.5px;color:var(--on-surface-variant);">Xóa toàn bộ ${this.state.words.length} từ vựng hiện có để tạo danh sách mới từ đầu</div>
                </div>
                <button class="btn btn-danger btn-sm" onclick="App.openDeleteAllWordsModal()">🗑️ Xóa Toàn Bộ Kho Từ Vựng</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    `;
  },

  saveApiKeyFromSettings() {
    const val = (document.getElementById("settings-api-key-input")?.value || "").trim();
    this.state.userGeminiApiKey = val;
    this.saveState();
    this.render();
    this.toast(val ? "✅ Đã lưu Gemini API Key thành công!" : "ℹ️ Đã xóa Gemini API Key.");
  },

  onChangeReminderTime(val) {
    if (!val || !val.includes(":")) return;
    const [h, m] = val.split(":").map(x => parseInt(x, 10));
    if (!isNaN(h) && !isNaN(m)) {
      this.state.reminderHour = Math.max(0, Math.min(23, h));
      this.state.reminderMinute = Math.max(0, Math.min(59, m));
      this.saveState();
      this.render();
      this.toast(`⏰ Đã đặt giờ nhắc nhở hàng ngày: ${String(this.state.reminderHour).padStart(2, "0")}:${String(this.state.reminderMinute).padStart(2, "0")}`);
    }
  },

  openReminderTimePickerModal() {
    this.tempPickerHour = this.state.reminderHour ?? 20;
    this.tempPickerMinute = this.state.reminderMinute ?? 0;
    this.renderReminderTimePickerModalContent();
  },

  renderReminderTimePickerModalContent() {
    const h = this.tempPickerHour ?? 20;
    const m = this.tempPickerMinute ?? 0;
    const hStr = String(h).padStart(2, "0");
    const mStr = String(m).padStart(2, "0");
    const presets = [
      ["🌅 07:00", 7, 0],
      ["☀️ 12:00", 12, 0],
      ["🌇 19:30", 19, 30],
      ["🌙 21:00", 21, 0]
    ];
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">⏰ Chọn Khung Giờ Nhắc Nhở</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body" style="text-align:center;">
            <p style="font-size:12.5px;color:var(--on-surface-variant);margin-bottom:12px;">
              Nhập trực tiếp số giờ, số phút hoặc dùng nút cộng/trừ và thanh trượt bên dưới:
            </p>
            <div style="padding:16px;border-radius:18px;background:var(--primary-container);color:var(--on-primary-container);font-size:38px;font-weight:900;letter-spacing:3px;margin-bottom:14px;">
              ${hStr} : ${mStr}
            </div>

            <div class="grid-2" style="gap:10px;text-align:left;margin-bottom:12px;">
              <div class="card" style="margin-bottom:0;padding:12px;">
                <div style="font-weight:800;font-size:13px;margin-bottom:6px;">Giờ (00 - 23)</div>
                <div style="display:flex;gap:6px;align-items:center;">
                  <button class="btn btn-sm btn-tonal" onclick="App.stepPickerTime(-1, 0)">−</button>
                  <input type="number" min="0" max="23" class="input" style="text-align:center;font-weight:900;" value="${h}"
                    onchange="App.setPickerHourDirect(this.value)" />
                  <button class="btn btn-sm btn-tonal" onclick="App.stepPickerTime(1, 0)">+</button>
                </div>
                <div style="display:flex;gap:6px;margin-top:6px;">
                  <button class="chip" onclick="App.stepPickerTime(-1, 0)">-1h</button>
                  <button class="chip" onclick="App.stepPickerTime(1, 0)">+1h</button>
                </div>
              </div>

              <div class="card" style="margin-bottom:0;padding:12px;">
                <div style="font-weight:800;font-size:13px;margin-bottom:6px;">Phút (00 - 59)</div>
                <div style="display:flex;gap:6px;align-items:center;">
                  <button class="btn btn-sm btn-tonal" onclick="App.stepPickerTime(0, -1)">−</button>
                  <input type="number" min="0" max="59" class="input" style="text-align:center;font-weight:900;" value="${m}"
                    onchange="App.setPickerMinuteDirect(this.value)" />
                  <button class="btn btn-sm btn-tonal" onclick="App.stepPickerTime(0, 1)">+</button>
                </div>
                <div style="display:flex;gap:6px;margin-top:6px;">
                  <button class="chip" onclick="App.stepPickerTime(0, -15)">-15m</button>
                  <button class="chip" onclick="App.stepPickerTime(0, 15)">+15m</button>
                </div>
              </div>
            </div>

            <div style="text-align:left;margin-bottom:12px;">
              <div style="display:flex;justify-content:space-between;font-size:12px;font-weight:700;margin-bottom:4px;">
                <span>Thanh trượt chỉnh nhanh Phút (00 - 59):</span>
                <span style="color:var(--primary);">${mStr} phút</span>
              </div>
              <input type="range" min="0" max="59" step="1" value="${m}" style="width:100%;"
                oninput="App.setPickerMinuteDirect(this.value)" />
            </div>

            <div style="text-align:left;">
              <div style="font-size:12px;font-weight:800;color:var(--on-surface-variant);margin-bottom:6px;">Chọn nhanh khung giờ phổ biến:</div>
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                ${presets.map(([label, ph, pm]) => `
                  <button class="chip ${h === ph && m === pm ? "active" : ""}"
                    onclick="App.tempPickerHour=${ph}; App.tempPickerMinute=${pm}; App.renderReminderTimePickerModalContent();">
                    ${label}
                  </button>
                `).join("")}
              </div>
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" onclick="App.savePickerTimeModal()">💾 Lưu Giờ Nhắc ⏰</button>
          </div>
        </div>
      </div>
    `;
  },

  stepPickerTime(dh, dm) {
    this.tempPickerHour = ((this.tempPickerHour ?? 20) + dh + 24) % 24;
    this.tempPickerMinute = ((this.tempPickerMinute ?? 0) + dm + 60) % 60;
    this.renderReminderTimePickerModalContent();
  },

  setPickerHourDirect(val) {
    const n = parseInt(val, 10);
    if (!isNaN(n)) this.tempPickerHour = Math.max(0, Math.min(23, n));
    this.renderReminderTimePickerModalContent();
  },

  setPickerMinuteDirect(val) {
    const n = parseInt(val, 10);
    if (!isNaN(n)) this.tempPickerMinute = Math.max(0, Math.min(59, n));
    this.renderReminderTimePickerModalContent();
  },

  savePickerTimeModal() {
    this.state.reminderHour = this.tempPickerHour ?? 20;
    this.state.reminderMinute = this.tempPickerMinute ?? 0;
    this.saveState();
    this.closeModal();
    this.render();
    this.toast(`⏰ Đã lưu giờ nhắc nhở: ${String(this.state.reminderHour).padStart(2, "0")}:${String(this.state.reminderMinute).padStart(2, "0")}`);
  },

  async toggleVoiceRecordingReminder() {
    if (this.state.isRecordingVoice && this.mediaRecorder) {
      this.mediaRecorder.stop();
      this.state.isRecordingVoice = false;
      this.render();
      return;
    }
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      this.toast("⚠️ Thiết bị không hỗ trợ thu âm trực tiếp!");
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const chunks = [];
      this.mediaRecorder = new MediaRecorder(stream);
      this.mediaRecorder.ondataavailable = (e) => { if (e.data.size > 0) chunks.push(e.data); };
      this.mediaRecorder.onstop = () => {
        stream.getTracks().forEach(t => t.stop());
        const blob = new Blob(chunks, { type: "audio/webm" });
        const reader = new FileReader();
        reader.onload = () => {
          this.state.reminderRecordedDataUrl = reader.result;
          this.state.reminderHasRecording = true;
          this.state.reminderSoundSource = "recorded";
          this.saveState();
          this.render();
          this.toast("🎙️ Đã lưu bản ghi âm giọng nói làm chuông nhắc nhở!");
        };
        reader.readAsDataURL(blob);
      };
      this.state.isRecordingVoice = true;
      this.mediaRecorder.start();
      this.render();
      this.toast("🎙️ Đang thu âm... Nhấn lại nút để dừng lưu!");
    } catch (e) {
      this.toast("⚠️ Không thể truy cập Micro để thu âm!");
    }
  },

  openPasteCsvModal() {
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">📋 Nhập Nhanh Từ Vựng Qua Văn Bản (CSV / Dòng)</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:12.5px;color:var(--on-surface-variant);margin-bottom:10px;">
              Mỗi từ 1 dòng theo cấu trúc: <code>Từ vựng | Từ loại | /Phiên âm/ | Nghĩa tiếng Việt | Câu ví dụ | Dịch ví dụ | Chủ đề | Trình độ</code> (hoặc ngăn cách bằng dấu phẩy <code>,</code>).
            </p>
            <textarea id="paste-csv-textarea" class="textarea" style="min-height:160px;"
              placeholder="Resilience | (n) Danh từ | /rɪˈzɪl.jəns/ | Sự kiên cường | She showed great resilience. | Cô ấy thể hiện sự kiên cường. | General | Advanced"></textarea>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-primary" onclick="App.submitPasteCsvModal()">📥 Nhập Vào Kho Từ Vựng</button>
          </div>
        </div>
      </div>
    `;
  },

  submitPasteCsvModal() {
    const raw = (document.getElementById("paste-csv-textarea")?.value || "").trim();
    if (!raw) return;
    const { imported, errors } = VocabFileHelper.parseTxtOrCsvContent(raw);
    if (imported.length === 0) {
      this.toast("⚠️ Không tìm thấy dòng từ vựng hợp lệ nào!");
      return;
    }
    const { addedCount, updatedCount } = this.upsertImportedWords(imported);
    this.lastImportStats = { addedCount, updatedCount, errors: errors || 0 };
    this.closeModal();
    this.render();
    this.toast(`✅ Đã nhập thành công: Thêm mới ${addedCount} từ, Cập nhật ghi đè ${updatedCount} từ!`);
  },

  checkAppUpdate() {
    window.open("https://github.com/khtntn01/BQ-VOCAPLAY/releases/latest", "_blank", "noopener");
    this.toast("🔄 Đang mở trang cập nhật GitHub: BQ-VOCAPLAY (v4.12.0)!");
    return;
    if (this.state.appVersion === "v2.5.0") {
      this.toast("🎉 Bạn đang sử dụng phiên bản mới nhất (v2.5.0)!");
      return;
    }
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title">🎉 Phát hiện bản cập nhật v2.5.0!</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <div style="font-weight:800;margin-bottom:8px;">Những tính năng mới trong bản v2.5.0:</div>
            <div style="font-size:13px;line-height:1.65;color:var(--on-surface-variant);">
              • Cải tiến thuật toán lặp lại ngắt quãng (SM-2) thông minh hơn<br/>
              • Bổ sung bộ đề luyện phát âm chuẩn IELTS / TOEIC<br/>
              • Tối ưu hóa tốc độ phản hồi của Trợ lý AI Gemini<br/>
              • Thêm hiệu ứng âm thanh và giao diện mới mượt mà hơn
            </div>
            <div style="margin-top:12px;padding:10px 12px;border-radius:10px;background:var(--primary-container);color:var(--on-primary-container);font-weight:800;font-size:13px;">
              🎁 Phần thưởng khi cập nhật ngay: +100 XP & +20 Xu Vàng!
            </div>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Để sau</button>
            <button class="btn btn-primary" onclick="App.applyAppUpdateV250()">🚀 Cập Nhật Ngay</button>
          </div>
        </div>
      </div>
    `;
  },

  applyAppUpdateV250() {
    this.state.appVersion = "v2.5.0";
    this.awardXpAndCoins(100, 20);
    this.saveState();
    this.closeModal();
    this.render();
    Fireworks.launch();
    SoundEngine.playFinalVictoryCelebration();
    this.toast("🎉 Đã nâng cấp lên v2.5.0 thành công! (+100 XP, +20 Xu Vàng)");
  },

  resetDefaultWords() {
    if (!confirm("Khôi phục bộ 10 từ vựng mẫu ban đầu? (Các từ mẫu nếu bị xóa sẽ được khôi phục lại)")) return;
    const initWords = JSON.parse(JSON.stringify(window.BQ_INITIAL_WORDS || []));
    this.upsertImportedWords(initWords);
    this.render();
    this.toast("♻️ Đã khôi phục đầy đủ các từ vựng mặc định!");
  },

  openDeleteAllWordsModal() {
    const mc = document.getElementById("modal-container");
    mc.innerHTML = `
      <div class="modal-backdrop" onclick="if(event.target===this)App.closeModal()">
        <div class="modal-card">
          <div class="modal-header">
            <div class="modal-title" style="color:var(--error);">⚠️ Xác Nhận Xóa Toàn Bộ Từ Vựng</div>
            <button class="btn btn-sm btn-tonal" onclick="App.closeModal()">✕</button>
          </div>
          <div class="modal-body">
            <p style="font-size:13.5px;line-height:1.55;">
              Bạn có chắc chắn muốn xóa toàn bộ <strong>${this.state.words.length} từ vựng</strong> trong kho hiện tại không?
              Bạn có thể xuất file sao lưu (.docx / .xlsx) trước khi xóa hoặc khôi phục lại từ gốc bất kỳ lúc nào.
            </p>
          </div>
          <div class="modal-footer">
            <button class="btn btn-tonal" onclick="App.closeModal()">Hủy</button>
            <button class="btn btn-danger" onclick="App.confirmDeleteAllWords()">🗑️ Xóa Hết Ngay</button>
          </div>
        </div>
      </div>
    `;
  },

  confirmDeleteAllWords() {
    this.state.words = [];
    this.syncLevelWithMastered();
    this.saveState();
    this.closeModal();
    this.render();
    this.toast("🗑️ Đã xóa toàn bộ kho từ vựng!");
  },

  bindFileInputs() {
    const importInput = document.getElementById("hidden-import-file-input");
    if (importInput) {
      importInput.addEventListener("change", async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        try {
          const { imported, errors } = await VocabFileHelper.importFromFile(file);
          if (imported.length > 0) {
            const { addedCount, updatedCount } = this.upsertImportedWords(imported);
            this.lastImportStats = { addedCount, updatedCount, errors: errors || 0 };
            this.render();
            this.toast(`📂 Đã nhập từ "${file.name}": Thêm mới ${addedCount} từ, Ghi đè ${updatedCount} từ${errors > 0 ? ` (Bỏ qua ${errors} dòng lỗi)` : ""}!`);
          } else {
            this.toast(`⚠️ Không tìm thấy dữ liệu từ vựng hợp lệ trong file "${file.name}"!`);
          }
        } catch (err) {
          this.toast("⚠️ Lỗi đọc file: " + (err.message || err));
        }
        importInput.value = "";
      });
    }

    const camInput = document.getElementById("hidden-camera-image-input");
    if (camInput) {
      camInput.addEventListener("change", (e) => {
        const file = e.target.files?.[0];
        if (file) this.handleCameraImageSelected(file);
        camInput.value = "";
      });
    }

    const mp3Input = document.getElementById("hidden-mp3-input");
    if (mp3Input) {
      mp3Input.addEventListener("change", (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        const reader = new FileReader();
        reader.onload = () => {
          this.state.reminderMp3Name = file.name;
          this.state.reminderMp3DataUrl = reader.result;
          this.state.reminderSoundSource = "mp3";
          this.saveState();
          this.render();
          this.toast(`🎵 Đã chọn nhạc chuông MP3: ${file.name}`);
        };
        reader.readAsDataURL(file);
        mp3Input.value = "";
      });
    }

    if (typeof this.bindSentenceFileInput === "function") {
      this.bindSentenceFileInput();
    }
  }
});

// ============================================================================
// BOOTSTRAP APPLICATION ON DOM READY
// ============================================================================
window.addEventListener("DOMContentLoaded", () => {
  App.init();
  if (typeof LicenseManager !== "undefined") {
    LicenseManager.loadState();
    LicenseManager.syncAccessOnline();
  }
});
