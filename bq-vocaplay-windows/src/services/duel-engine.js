// Động cơ Đấu trường 1vs1 (AI Bot 4 cấp độ + Chơi Online qua WebSocket ntfy.sh)
window.BQ_Duel = (() => {
  const GAME_MODES = [
    { id: 'FAST_CHOICE', title: 'Đoán Nghĩa Siêu Tốc', subtitle: 'Từ tiếng Anh ➔ Chọn nghĩa tiếng Việt', icon: '⚡', badge: 'TỐC ĐỘ' },
    { id: 'REVERSE_MEANING', title: 'Nghịch Đảo Từ Vựng', subtitle: 'Nghĩa tiếng Việt ➔ Chọn từ tiếng Anh', icon: '🔄', badge: 'PHẢN XẠ' },
    { id: 'TRUE_FALSE', title: 'Đúng hay Sai Thần Tốc', subtitle: 'Cặp từ & nghĩa ➔ Phán đoán Đúng/Sai', icon: '🎯', badge: 'THẦN TỐC' },
    { id: 'WORD_SCRAMBLE', title: 'Giải Mã Xếp Chữ', subtitle: 'Ký tự xáo trộn ➔ Giải mã từ gốc', icon: '🧩', badge: 'TRÍ TUỆ' },
    { id: 'RANDOM_CHAOS', title: 'Đấu Trường Hỗn Chiến', subtitle: 'Biến hóa ngẫu nhiên từng hiệp đấu', icon: '🔥', badge: 'HỖN CHIẾN' }
  ];

  const AI_LEVELS = [
    { id: 'EASY', title: 'Tập Sự (Dễ)', botName: 'AI Tập Sự 🌱', minDelayMs: 4500, maxDelayMs: 7500, accuracy: 55, baseDamage: 15, desc: 'Phản xạ 4.5s - 7.5s, tỷ lệ đúng 55%.' },
    { id: 'NORMAL', title: 'Chiến Binh (Vừa)', botName: 'AI Chiến Binh ⚔️', minDelayMs: 3000, maxDelayMs: 5500, accuracy: 75, baseDamage: 20, desc: 'Phản xạ 3.0s - 5.5s, tỷ lệ đúng 75%.' },
    { id: 'HARD', title: 'Cao Thủ (Khó)', botName: 'AI Cao Thủ 🔥', minDelayMs: 2000, maxDelayMs: 4000, accuracy: 88, baseDamage: 25, desc: 'Phản xạ 2.0s - 4.0s, tỷ lệ đúng 88%.' },
    { id: 'NIGHTMARE', title: 'Siêu Trí Tuệ (Ác Mộng)', botName: 'AI Siêu Trí Tuệ 💀', minDelayMs: 1200, maxDelayMs: 2500, accuracy: 96, baseDamage: 30, desc: 'Phản xạ 1.2s - 2.5s, tỷ lệ đúng 96%.' }
  ];

  function shuffle(arr) {
    const a = [...arr];
    for (let i = a.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [a[i], a[j]] = [a[j], a[i]];
    }
    return a;
  }

  function buildQuestions(words, modeId, count = 8) {
    const pool = words.length >= 4 ? words : window.BQ_INITIAL_WORDS;
    const picked = [];
    for (let i = 0; i < count; i++) {
      const w = pool[Math.floor(Math.random() * pool.length)];
      let m = modeId;
      if (m === 'RANDOM_CHAOS') {
        const choices = ['FAST_CHOICE', 'REVERSE_MEANING', 'TRUE_FALSE', 'WORD_SCRAMBLE'];
        m = choices[Math.floor(Math.random() * choices.length)];
      }
      const others = shuffle(pool.filter(x => x.id !== w.id)).slice(0, 3);
      if (m === 'FAST_CHOICE') {
        picked.push({
          id: i + 1,
          mode: m,
          prompt: w.word,
          subtitle: w.pronunciation || 'Chọn nghĩa tiếng Việt đúng',
          correct: w.meaning,
          options: shuffle([w.meaning, ...others.map(o => o.meaning)])
        });
      } else if (m === 'REVERSE_MEANING') {
        picked.push({
          id: i + 1,
          mode: m,
          prompt: w.meaning,
          subtitle: 'Chọn từ tiếng Anh tương ứng',
          correct: w.word,
          options: shuffle([w.word, ...others.map(o => o.word)])
        });
      } else if (m === 'TRUE_FALSE') {
        const isTrue = Math.random() >= 0.5;
        const shownMeaning = isTrue ? w.meaning : (others[0]?.meaning || w.meaning);
        picked.push({
          id: i + 1,
          mode: m,
          prompt: `${w.word}  =  ${shownMeaning}`,
          subtitle: 'Cặp từ & nghĩa trên Đúng hay Sai?',
          correct: isTrue ? 'ĐÚNG ✅' : 'SAI ❌',
          options: ['ĐÚNG ✅', 'SAI ❌']
        });
      } else {
        const letters = shuffle(w.word.split('')).join(' ').toUpperCase();
        picked.push({
          id: i + 1,
          mode: 'WORD_SCRAMBLE',
          prompt: letters,
          subtitle: `Gợi ý nghĩa: "${w.meaning}"`,
          correct: w.word.toLowerCase(),
          isTextInput: true,
          options: []
        });
      }
    }
    return picked;
  }

  // Kết nối Online 1vs1 qua WebSocket ntfy.sh (tương thích kiến trúc InternetDuelManager.kt)
  class OnlineRelay {
    constructor() {
      this.ws = null;
      this.roomCode = '';
      this.clientId = 'win_' + Math.random().toString(36).slice(2, 10);
      this.onPacket = null;
      this.onStatus = null;
      this.seenIds = new Set();
    }

    connect(roomCode, isHost, playerName, onPacket, onStatus) {
      this.disconnect();
      this.roomCode = roomCode;
      this.onPacket = onPacket;
      this.onStatus = onStatus;
      this.seenIds.clear();
      const topic = `voca_duel_${roomCode}`;
      onStatus && onStatus('CONNECTING');
      try {
        this.ws = new WebSocket(`wss://ntfy.sh/${topic}/ws`);
        this.ws.onopen = () => {
          onStatus && onStatus('WAITING');
          this.send('JOIN_HANDSHAKE', { name: playerName, isHost });
        };
        this.ws.onmessage = (evt) => {
          try {
            const outer = JSON.parse(evt.data);
            if (!outer.message) return;
            const pkt = JSON.parse(outer.message);
            if (!pkt || pkt.senderId === this.clientId) return;
            if (pkt.packetId && this.seenIds.has(pkt.packetId)) return;
            if (pkt.packetId) this.seenIds.add(pkt.packetId);
            onPacket && onPacket(pkt.type, pkt.data || {});
          } catch {}
        };
        this.ws.onerror = () => {
          onStatus && onStatus('ERROR');
        };
      } catch {
        onStatus && onStatus('ERROR');
      }
    }

    async send(type, data = {}) {
      if (!this.roomCode) return;
      const topic = `voca_duel_${this.roomCode}`;
      const pkt = {
        packetId: Math.random().toString(36).slice(2),
        senderId: this.clientId,
        type,
        data
      };
      try {
        await fetch(`https://ntfy.sh/${topic}`, {
          method: 'POST',
          body: JSON.stringify(pkt)
        });
      } catch {}
    }

    disconnect() {
      if (this.ws) {
        try { this.ws.close(); } catch {}
        this.ws = null;
      }
      this.roomCode = '';
    }
  }

  return {
    GAME_MODES,
    AI_LEVELS,
    buildQuestions,
    OnlineRelay
  };
})();
