// Quản lý lưu trữ cục bộ bền bỉ (localStorage) & Thuật toán Spaced Repetition SM-2
window.BQ_Storage = (() => {
  const PREFIX = 'bq_vocaplay_win_v1_';

  function get(key, fallback) {
    try {
      const raw = localStorage.getItem(PREFIX + key);
      if (raw === null || raw === undefined) return fallback;
      return JSON.parse(raw);
    } catch {
      return fallback;
    }
  }

  function set(key, value) {
    try {
      localStorage.setItem(PREFIX + key, JSON.stringify(value));
    } catch (e) {
      console.error('Storage write failed:', e);
    }
  }

  function todayKey(offsetDays = 0) {
    const d = new Date();
    d.setDate(d.getDate() + offsetDays);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function formatStudyDuration(seconds) {
    const s = Math.max(0, Math.floor(seconds || 0));
    if (s < 60) return `${s} giây`;
    const mins = Math.floor(s / 60);
    const remS = s % 60;
    if (mins < 60) return remS > 0 ? `${mins} phút ${remS}s` : `${mins} phút`;
    const hrs = Math.floor(mins / 60);
    const remM = mins % 60;
    return remM > 0 ? `${hrs} giờ ${remM} phút` : `${hrs} giờ`;
  }

  function init() {
    const existingWords = get('words', null);
    if (!Array.isArray(existingWords) || existingWords.length === 0) {
      set('words', window.BQ_INITIAL_WORDS.map(w => ({ ...w, dateAdded: Date.now(), nextReviewTime: Date.now() })));
    }
    if (!get('profile', null)) {
      set('profile', {
        id: 1,
        xp: 0,
        coins: 50,
        level: 1,
        streak: 1,
        lastActiveDate: Date.now(),
        badges: ''
      });
    }
    // Kiểm tra và cập nhật Streak hàng ngày
    const lastDay = get('last_streak_day', '');
    const today = todayKey(0);
    const yesterday = todayKey(-1);
    const profile = get('profile', { xp: 0, coins: 50, level: 1, streak: 1, badges: '' });
    if (lastDay && lastDay !== today) {
      if (lastDay === yesterday) {
        profile.streak = (profile.streak || 1) + 1;
      } else {
        const freezes = get('streak_freeze_count', 0);
        if (freezes > 0) {
          set('streak_freeze_count', freezes - 1);
        } else {
          profile.streak = 1;
        }
      }
      profile.lastActiveDate = Date.now();
      set('profile', profile);
    }
    set('last_streak_day', today);

    if (!get('chat_messages', null)) {
      set('chat_messages', [
        {
          id: 'welcome-ai',
          content: 'Xin chào! Tôi là Trợ lý AI học tiếng Anh. Bạn có thể hỏi bất kỳ điều gì về từ vựng, ngữ pháp, sửa lỗi câu hoặc dịch thuật. Tôi sẽ giải đáp nhanh, chính xác và vào đúng trọng tâm câu hỏi của bạn! 🎯',
          isUser: false,
          timestamp: Date.now()
        }
      ]);
    }
  }

  function getWords() {
    const words = get('words', []);
    return words.map(w => ({
      ...w,
      displayPartOfSpeech: window.BQ_PartOfSpeechHelper.formatDisplay(w.partOfSpeech, w.word, w.meaning)
    }));
  }

  function saveWords(words) {
    set('words', words);
  }

  function addWord(wordObj) {
    const words = getWords();
    const maxId = words.reduce((m, w) => Math.max(m, w.id || 0), 0);
    const newWord = {
      id: maxId + 1,
      word: (wordObj.word || '').trim(),
      pronunciation: (wordObj.pronunciation || '').trim(),
      meaning: (wordObj.meaning || '').trim(),
      example: (wordObj.example || '').trim(),
      translation: (wordObj.translation || '').trim(),
      topic: (wordObj.topic || 'General').trim() || 'General',
      level: wordObj.level || 'Beginner',
      partOfSpeech: window.BQ_PartOfSpeechHelper.formatDisplay(wordObj.partOfSpeech, wordObj.word, wordObj.meaning),
      dateAdded: Date.now(),
      isFavorite: Boolean(wordObj.isFavorite),
      learnedStatus: wordObj.learnedStatus || 'NEW',
      spacedRepetitionInterval: wordObj.spacedRepetitionInterval || 1,
      nextReviewTime: wordObj.nextReviewTime || Date.now(),
      easeFactor: wordObj.easeFactor || 2.5,
      repetitions: wordObj.repetitions || 0
    };
    words.unshift(newWord);
    saveWords(words);
    return newWord;
  }

  function updateWord(updated) {
    const words = getWords().map(w => (w.id === updated.id ? { ...w, ...updated } : w));
    saveWords(words);
  }

  function deleteWord(wordId) {
    saveWords(getWords().filter(w => w.id !== wordId));
  }

  function deleteAllWords() {
    saveWords([]);
  }

  function importWordsWithOverwrite(newWords) {
    const existing = getWords();
    const map = new Map();
    existing.forEach(w => map.set(w.word.trim().toLowerCase(), w));
    let added = 0;
    let updated = 0;
    let maxId = existing.reduce((m, w) => Math.max(m, w.id || 0), 0);

    for (const item of newWords) {
      const key = (item.word || '').trim().toLowerCase();
      if (!key) continue;
      if (map.has(key)) {
        const old = map.get(key);
        map.set(key, {
          ...old,
          pronunciation: item.pronunciation || old.pronunciation,
          meaning: item.meaning || old.meaning,
          example: item.example || old.example,
          translation: item.translation || old.translation,
          topic: item.topic || old.topic,
          level: item.level || old.level,
          partOfSpeech: window.BQ_PartOfSpeechHelper.formatDisplay(item.partOfSpeech, item.word, item.meaning)
        });
        updated++;
      } else {
        maxId++;
        map.set(key, {
          id: maxId,
          word: item.word.trim(),
          pronunciation: item.pronunciation || '',
          meaning: item.meaning || '',
          example: item.example || '',
          translation: item.translation || '',
          topic: item.topic || 'General',
          level: item.level || 'Beginner',
          partOfSpeech: window.BQ_PartOfSpeechHelper.formatDisplay(item.partOfSpeech, item.word, item.meaning),
          dateAdded: Date.now(),
          isFavorite: false,
          learnedStatus: 'NEW',
          spacedRepetitionInterval: 1,
          nextReviewTime: Date.now(),
          easeFactor: 2.5,
          repetitions: 0
        });
        added++;
      }
    }
    const merged = Array.from(map.values());
    saveWords(merged);
    return { added, updated, total: merged.length };
  }

  // Thuật toán Spaced Repetition SM-2 chuẩn từ WordRepository.kt
  function gradeWord(wordId, grade) {
    const words = getWords();
    const idx = words.findIndex(w => w.id === wordId);
    if (idx === -1) return null;
    const word = words[idx];
    let repetitions = word.repetitions || 0;
    let easeFactor = word.easeFactor || 2.5;
    let interval = word.spacedRepetitionInterval || 1;
    const now = Date.now();

    if (grade >= 2) {
      if (repetitions === 0) interval = 1;
      else if (repetitions === 1) interval = 6;
      else interval = Math.round(interval * easeFactor);
      repetitions += 1;
    } else {
      repetitions = 0;
      interval = 1;
    }

    const qualityMap = { 1: 0, 2: 2, 3: 4, 4: 5 };
    const quality = qualityMap[grade] !== undefined ? qualityMap[grade] : 3;
    easeFactor += 0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02);
    if (easeFactor < 1.3) easeFactor = 1.3;

    const nextReviewTime = now + Math.max(1, interval) * 24 * 60 * 60 * 1000;
    let learnedStatus = 'LEARNING';
    if (grade === 4 || interval > 7) learnedStatus = 'MASTERED';
    else if (interval > 1) learnedStatus = 'REVIEW';

    words[idx] = {
      ...word,
      repetitions,
      easeFactor,
      spacedRepetitionInterval: Math.max(1, interval),
      nextReviewTime,
      learnedStatus
    };
    saveWords(words);

    // Cập nhật số lượt ôn tập & thưởng XP/Coins
    set('total_reviews_completed', get('total_reviews_completed', 0) + 1);
    const revMap = get('daily_reviews_map', {});
    const tk = todayKey(0);
    revMap[tk] = (revMap[tk] || 0) + 1;
    set('daily_reviews_map', revMap);

    const xpMap = { 1: 2, 2: 5, 3: 10, 4: 15 };
    const coinMap = { 1: 0, 2: 1, 3: 2, 4: 3 };
    awardXpAndCoins(xpMap[grade] || 5, coinMap[grade] || 1);
    syncLevel();
    return words[idx];
  }

  function getProfile() {
    return get('profile', { id: 1, xp: 0, coins: 50, level: 1, streak: 1, badges: '' });
  }

  function saveProfile(p) {
    set('profile', p);
  }

  function syncLevel() {
    const words = getWords();
    const mastered = words.filter(w => w.learnedStatus === 'MASTERED').length;
    const p = getProfile();
    const calc = Math.floor(mastered / 5) + 1;
    if (p.level !== calc) {
      p.level = calc;
      saveProfile(p);
    }
    return calc;
  }

  function awardXpAndCoins(xpAdded, coinsAdded) {
    const p = getProfile();
    let boosters = get('booster_actions_left', 0);
    let finalXp = xpAdded;
    if (boosters > 0 && xpAdded > 0) {
      finalXp = xpAdded * 2;
      boosters -= 1;
      set('booster_actions_left', boosters);
    }
    p.xp = (p.xp || 0) + finalXp;
    p.coins = (p.coins || 0) + coinsAdded;
    saveProfile(p);
    return { finalXp, coinsAdded };
  }

  // Shop actions
  function buyDoubleXpBooster() {
    const p = getProfile();
    if (p.coins < 50) return false;
    p.coins -= 50;
    saveProfile(p);
    set('booster_actions_left', get('booster_actions_left', 0) + 5);
    return true;
  }

  function buyStreakFreeze() {
    const p = getProfile();
    if (p.coins < 100) return false;
    p.coins -= 100;
    saveProfile(p);
    set('streak_freeze_count', get('streak_freeze_count', 0) + 1);
    return true;
  }

  function buyAiPass() {
    const p = getProfile();
    if (p.coins < 80) return false;
    p.coins -= 80;
    saveProfile(p);
    set('ai_pass_count', get('ai_pass_count', 0) + 3);
    return true;
  }

  function buyTheme(themeId, cost) {
    const p = getProfile();
    const unlocked = get('unlocked_themes', []);
    if (p.coins < cost || unlocked.includes(themeId)) return false;
    p.coins -= cost;
    saveProfile(p);
    unlocked.push(themeId);
    set('unlocked_themes', unlocked);
    return true;
  }

  // Study Time Tracker
  function addStudySeconds(deltaSec) {
    const map = get('daily_study_seconds', {});
    const tk = todayKey(0);
    map[tk] = (map[tk] || 0) + deltaSec;
    set('daily_study_seconds', map);
  }

  function getStudyStats() {
    const map = get('daily_study_seconds', {});
    const tk = todayKey(0);
    const todaySec = map[tk] || 0;
    let weekSec = 0;
    const last7 = [];
    for (let i = 6; i >= 0; i--) {
      const k = todayKey(-i);
      const val = map[k] || 0;
      weekSec += val;
      last7.push({ date: k, label: k.slice(5), seconds: val });
    }
    let monthSec = 0;
    for (let i = 0; i < 30; i++) {
      monthSec += map[todayKey(-i)] || 0;
    }
    const allSec = Object.values(map).reduce((a, b) => a + (Number(b) || 0), 0);
    const trackedDays = Math.max(1, Object.keys(map).length);
    const revMap = get('daily_reviews_map', {});
    return {
      todaySec,
      weekSec,
      monthSec,
      allSec,
      trackedDays,
      last7,
      totalReviews: get('total_reviews_completed', 0),
      todayReviews: revMap[tk] || 0
    };
  }

  return {
    get,
    set,
    init,
    todayKey,
    formatStudyDuration,
    getWords,
    saveWords,
    addWord,
    updateWord,
    deleteWord,
    deleteAllWords,
    importWordsWithOverwrite,
    gradeWord,
    getProfile,
    saveProfile,
    syncLevel,
    awardXpAndCoins,
    buyDoubleXpBooster,
    buyStreakFreeze,
    buyAiPass,
    buyTheme,
    addStudySeconds,
    getStudyStats
  };
})();
