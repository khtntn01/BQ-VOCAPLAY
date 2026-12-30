// Dịch vụ gọi Gemini REST API trực tiếp (tương thích hoàn toàn với GeminiService.kt)
window.BQ_Gemini = (() => {
  const MODELS = [
    'gemini-3.1-flash-lite-preview',
    'gemini-flash-latest',
    'gemini-2.5-flash',
    'gemini-2.5-flash-lite',
    'gemini-3.5-flash'
  ];

  let discoveredModelsCache = null;

  async function discoverAvailableModels(apiKey) {
    if (discoveredModelsCache && discoveredModelsCache.length) return discoveredModelsCache;
    try {
      const url = `https://generativelanguage.googleapis.com/v1beta/models?key=${encodeURIComponent(apiKey)}`;
      const res = await fetch(url);
      if (!res.ok) return [];
      const data = await res.json();
      const raw = Array.isArray(data?.models) ? data.models : [];
      const usable = raw
        .filter(m => Array.isArray(m.supportedGenerationMethods) && m.supportedGenerationMethods.includes('generateContent'))
        .map(m => String(m.name || '').replace(/^models\//, ''))
        .filter(name => {
          const lower = name.toLowerCase();
          return lower.includes('gemini') && !lower.includes('embedding') && !lower.includes('tts') && !lower.includes('image') && !lower.includes('audio');
        });
      usable.sort((a, b) => {
        const score = (n) => {
          const l = n.toLowerCase();
          let s = 0;
          if (l.includes('flash')) s += 20;
          if (l.includes('latest')) s += 10;
          if (l.includes('3.5') || l.includes('3.1') || l.includes('2.5')) s += 8;
          if (l.includes('lite')) s += 4;
          return s;
        };
        return score(b) - score(a);
      });
      discoveredModelsCache = usable;
      return usable;
    } catch {
      return [];
    }
  }

  async function callModel(model, apiKey, payload) {
    const url = `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${encodeURIComponent(apiKey)}`;
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    if (!res.ok) {
      let msg = '';
      try {
        const errJson = await res.json();
        msg = errJson?.error?.message || JSON.stringify(errJson);
      } catch {
        msg = await res.text().catch(() => '');
      }
      const err = new Error(`HTTP ${res.status}: ${String(msg).slice(0, 220)}`);
      err.status = res.status;
      throw err;
    }
    const data = await res.json();
    const parts = data?.candidates?.[0]?.content?.parts;
    if (Array.isArray(parts)) {
      const text = parts.map(p => p.text || '').join('\n').trim();
      if (text) return text;
    }
    throw new Error('Không nhận được nội dung phản hồi từ Gemini.');
  }

  async function callWithFallback(apiKey, payload, preferredOrder = MODELS) {
    if (!apiKey || !apiKey.trim()) {
      return { ok: false, code: 'API_KEY_MISSING', error: 'Chưa cấu hình API Key Gemini.' };
    }
    const cleanKey = apiKey.trim();
    const tried = new Set();
    let lastError = null;
    let firstImportantError = null;

    const tryList = async (list) => {
      for (const model of list) {
        if (!model || tried.has(model)) continue;
        tried.add(model);
        try {
          const text = await callModel(model, cleanKey, payload);
          return { ok: true, text, model };
        } catch (e) {
          lastError = e;
          if (e.status && e.status !== 404 && !firstImportantError) {
            firstImportantError = e;
          }
          // Invalid API key won't succeed on other models
          if (e.status === 400 && String(e.message).toLowerCase().includes('api key')) {
            return { ok: false, code: 'API_ERROR', error: 'API Key Gemini không hợp lệ. Vui lòng kiểm tra lại trong tab Cài đặt.' };
          }
        }
      }
      return null;
    };

    const res1 = await tryList(preferredOrder);
    if (res1) return res1;

    // Auto-discover available models from v1beta ListModels if static models failed
    const dynamicModels = await discoverAvailableModels(cleanKey);
    if (dynamicModels.length > 0) {
      const res2 = await tryList(dynamicModels);
      if (res2) return res2;
    }

    const chosenErr = firstImportantError || lastError;
    return {
      ok: false,
      code: 'API_ERROR',
      error: chosenErr ? chosenErr.message : 'Lỗi kết nối Gemini API'
    };
  }

  function cleanMarkdown(text) {
    return (text || '')
      .replace(/^\s*#{1,6}\s*/gm, '')
      .replace(/^\s*\*\s+/gm, '- ')
      .replace(/[*#]/g, '')
      .trim();
  }

  function extractJson(text) {
    const cleaned = (text || '').replace(/```json/gi, '').replace(/```/g, '').trim();
    return JSON.parse(cleaned);
  }

  async function chat(history, apiKey, systemText) {
    const payload = {
      contents: history,
      systemInstruction: systemText ? { parts: [{ text: systemText }] } : undefined,
      generationConfig: { temperature: 0.25, maxOutputTokens: 1600 }
    };
    const r = await callWithFallback(apiKey, payload);
    if (r.ok) r.text = cleanMarkdown(r.text);
    return r;
  }

  async function fastChat(history, apiKey, systemText) {
    const payload = {
      contents: history,
      systemInstruction: systemText ? { parts: [{ text: systemText }] } : undefined,
      generationConfig: { temperature: 0.4, maxOutputTokens: 600 }
    };
    return await callWithFallback(apiKey, payload);
  }

  async function generateThemeDeck(topic, level, count, apiKey) {
    const prompt = `Tạo danh sách đúng ${count} từ vựng tiếng Anh về chủ đề "${topic}" trình độ "${level}" cho người Việt học.
Trả về JSON array thuần túy (không markdown), mỗi phần tử có:
{"word":"...","partOfSpeech":"(n) Danh từ | (v) Động từ | (adj) Tính từ | (adv) Trạng từ","pronunciation":"/IPA/","meaning":"nghĩa tiếng Việt ngắn gọn","example":"1 câu ví dụ tiếng Anh","translation":"dịch câu ví dụ sang tiếng Việt","topic":"${topic}","level":"${level}"}`;
    const payload = {
      contents: [{ parts: [{ text: prompt }] }],
      generationConfig: { responseMimeType: 'application/json', temperature: 0.4 }
    };
    const r = await callWithFallback(apiKey, payload);
    if (!r.ok) return r;
    try {
      const items = extractJson(r.text);
      return { ok: true, items: Array.isArray(items) ? items : [] };
    } catch (e) {
      return { ok: false, error: 'Lỗi phân tích JSON từ AI: ' + e.message };
    }
  }

  async function generateWordFromVietnamese(viText, level, apiKey) {
    const prompt = `Người dùng nhập nghĩa tiếng Việt: "${viText}" (trình độ mục tiêu: ${level}).
Hãy gợi ý 1 từ/cụm từ tiếng Anh tự nhiên và chính xác nhất. Trả về JSON object thuần túy:
{"word":"...","partOfSpeech":"(n) Danh từ","pronunciation":"/IPA/","meaning":"${viText}","example":"...","translation":"...","topic":"General","level":"${level}"}`;
    const payload = {
      contents: [{ parts: [{ text: prompt }] }],
      generationConfig: { responseMimeType: 'application/json', temperature: 0.3 }
    };
    const r = await callWithFallback(apiKey, payload);
    if (!r.ok) return r;
    try {
      return { ok: true, item: extractJson(r.text) };
    } catch (e) {
      return { ok: false, error: 'Không thể đọc dữ liệu AI trả về.' };
    }
  }

  async function analyzeImageForVocabulary(base64Data, mimeType, apiKey) {
    const prompt = `Hãy nhận diện các đồ vật, hành động hoặc chữ tiếng Anh nổi bật trong hình ảnh này và trích xuất từ 4 đến 6 từ vựng tiếng Anh hữu ích cho người Việt.
Trả về JSON array thuần túy:
[{"word":"...","partOfSpeech":"(n) Danh từ","pronunciation":"/IPA/","meaning":"nghĩa tiếng Việt","example":"ví dụ tiếng Anh","translation":"dịch tiếng Việt","topic":"Visual AI","level":"Intermediate"}]`;
    const payload = {
      contents: [{
        parts: [
          { text: prompt },
          { inlineData: { mimeType: mimeType || 'image/jpeg', data: base64Data } }
        ]
      }],
      generationConfig: { responseMimeType: 'application/json', temperature: 0.3 }
    };
    const r = await callWithFallback(apiKey, payload, ['gemini-2.5-flash', 'gemini-flash-latest']);
    if (!r.ok) return r;
    try {
      const items = extractJson(r.text);
      return { ok: true, items: Array.isArray(items) ? items : [] };
    } catch (e) {
      return { ok: false, error: 'Lỗi đọc kết quả ảnh từ AI: ' + e.message };
    }
  }

  async function generateAiExample(word, apiKey) {
    const prompt = `Cho từ tiếng Anh "${word.word}" (${word.meaning}). Hãy viết 2 câu ví dụ giao tiếp thực tế kèm phiên âm IPA, nghĩa tiếng Việt và lưu ý cách dùng ngắn gọn. Không dùng ký tự * hoặc #.`;
    const payload = {
      contents: [{ parts: [{ text: prompt }] }],
      generationConfig: { temperature: 0.4, maxOutputTokens: 400 }
    };
    const r = await callWithFallback(apiKey, payload);
    if (r.ok) r.text = cleanMarkdown(r.text);
    return r;
  }

  async function checkGrammar(sentence, apiKey) {
    const prompt = `Kiểm tra và sửa lỗi ngữ pháp tiếng Anh cho câu sau:
"${sentence}"
Hãy trình bày bằng tiếng Việt rõ ràng, không dùng ký tự * hay #:
1. Đánh giá câu đúng hay sai.
2. Câu sửa chuẩn tự nhiên nhất.
3. Giải thích ngắn gọn quy tắc ngữ pháp.`;
    const payload = {
      contents: [{ parts: [{ text: prompt }] }],
      generationConfig: { temperature: 0.2, maxOutputTokens: 600 }
    };
    const r = await callWithFallback(apiKey, payload);
    if (r.ok) r.text = cleanMarkdown(r.text);
    return r;
  }

  async function generateCustomGrammarTopic(topicName, apiKey) {
    const prompt = `Tạo 1 bài học ngữ pháp tiếng Anh chuyên sâu về chủ đề "${topicName}" bằng tiếng Việt. Trả về JSON object thuần túy:
{
  "title": "Tên chủ đề",
  "description": "Mô tả ngắn",
  "level": "Beginner | Intermediate | Advanced",
  "formula": "Công thức chi tiết",
  "usage": "Cách dùng chi tiết",
  "signals": "Dấu hiệu nhận biết",
  "examples": [["English sentence 1", "Dịch tiếng Việt 1"], ["English sentence 2", "Dịch tiếng Việt 2"]],
  "quiz": [
    {"question":"Câu hỏi trắc nghiệm 1","options":["A","B","C","D"],"correctAnswerIndex":0,"explanation":"Giải thích"}
  ]
}`;
    const payload = {
      contents: [{ parts: [{ text: prompt }] }],
      generationConfig: { responseMimeType: 'application/json', temperature: 0.3 }
    };
    const r = await callWithFallback(apiKey, payload);
    if (!r.ok) return r;
    try {
      const t = extractJson(r.text);
      t.id = 'custom_' + Date.now();
      t.detailedSections = [];
      return { ok: true, topic: t };
    } catch (e) {
      return { ok: false, error: 'Lỗi phân tích bài ngữ pháp AI.' };
    }
  }

  async function transcribeAudio(base64Audio, mimeType, lang, apiKey) {
    const langHint = (lang || '').startsWith('vi')
      ? 'tiếng Việt (hoặc tiếng Anh nếu người nói nói tiếng Anh)'
      : 'English (or Vietnamese if the speaker spoke Vietnamese)';
    const prompt = `Listen carefully to this short voice recording and transcribe EXACTLY what the speaker said in ${langHint}.
Return ONLY the exact transcribed text with normal punctuation, no quotes and no explanation.
If there is only silence or background noise with no clear speech, return exact text: __EMPTY__`;
    const payload = {
      contents: [{
        parts: [
          { text: prompt },
          { inlineData: { mimeType: (mimeType || 'audio/webm').split(';')[0], data: base64Audio } }
        ]
      }],
      generationConfig: { temperature: 0.0, maxOutputTokens: 300 }
    };
    const r = await callWithFallback(apiKey, payload);
    if (!r.ok) return r;
    const cleaned = (r.text || '').trim().replace(/^["'`]+|["'`]+$/g, '');
    if (!cleaned || cleaned.toUpperCase() === '__EMPTY__' || cleaned.toUpperCase() === 'EMPTY') {
      return { ok: false, error: 'Chưa nghe rõ giọng nói. Hãy nói to và rõ hơn gần Micro!' };
    }
    return { ok: true, text: cleaned };
  }

  return {
    chat,
    fastChat,
    transcribeAudio,
    generateThemeDeck,
    generateWordFromVietnamese,
    analyzeImageForVocabulary,
    generateAiExample,
    checkGrammar,
    generateCustomGrammarTopic
  };
})();
