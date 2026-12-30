// Dịch vụ Âm thanh, Phát âm (TTS), Nhận diện giọng nói & Hiệu ứng âm thanh Game
window.BQ_Audio = (() => {
  let victoryAudio = null;
  let audioCtx = null;

  function getAudioCtx() {
    if (!audioCtx) {
      const Ctx = window.AudioContext || window.webkitAudioContext;
      if (Ctx) audioCtx = new Ctx();
    }
    if (audioCtx && audioCtx.state === 'suspended') {
      audioCtx.resume().catch(() => {});
    }
    return audioCtx;
  }

  function isVietnameseText(text) {
    const viRegex = /[ăâđêôơưàảãáạằẳẵắặầẩẫấậèẻẽéẹềểễếệìỉĩíịòỏõóọồổỗốộờởỡớợùủũúụừửữứựỳỷỹýỵ]/i;
    return viRegex.test(text || '');
  }

  function pickVoice(voices, langPrefix, preferFemale) {
    const pool = voices.filter(v => (v.lang || '').toLowerCase().startsWith(langPrefix.toLowerCase()));
    if (!pool.length) return null;
    const femaleHints = ['female', 'zira', 'hazel', 'aria', 'jenny', 'emma', 'samantha', 'victoria', 'hoaimy', 'linh', 'natural'];
    const maleHints = ['male', 'david', 'mark', 'george', 'guy', 'alex', 'daniel', 'namminh'];
    const hints = preferFemale ? femaleHints : maleHints;
    const matched = pool.find(v => hints.some(h => v.name.toLowerCase().includes(h)));
    return matched || pool[0];
  }

  function speak(text, opts = {}) {
    if (!text || !('speechSynthesis' in window)) return;
    try {
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(text);
      const isVi = opts.lang ? opts.lang.startsWith('vi') : isVietnameseText(text);
      utter.lang = isVi ? 'vi-VN' : 'en-US';
      utter.rate = opts.rate || (isVi ? 1.0 : 0.94);
      utter.pitch = opts.pitch || 1.0;
      const voices = window.speechSynthesis.getVoices();
      const chosen = pickVoice(voices, isVi ? 'vi' : 'en', opts.isFemale !== false);
      if (chosen) utter.voice = chosen;
      if (typeof opts.onStart === 'function') utter.onstart = opts.onStart;
      if (typeof opts.onEnd === 'function') utter.onend = opts.onEnd;
      window.speechSynthesis.speak(utter);
    } catch (e) {
      console.warn('TTS error:', e);
    }
  }

  function stopSpeak() {
    if ('speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
  }

  function isSoundEnabled() {
    return window.BQ_Storage.get('game_sound_enabled', true) !== false;
  }

  function playTone(freq, duration = 0.14, type = 'sine', gainVal = 0.15) {
    if (!isSoundEnabled()) return;
    const ctx = getAudioCtx();
    if (!ctx) return;
    try {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = type;
      osc.frequency.setValueAtTime(freq, ctx.currentTime);
      gain.gain.setValueAtTime(gainVal, ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + duration);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start();
      osc.stop(ctx.currentTime + duration);
    } catch {}
  }

  function playCorrect() {
    playTone(523.25, 0.1, 'triangle', 0.16);
    setTimeout(() => playTone(659.25, 0.12, 'triangle', 0.16), 80);
    setTimeout(() => playTone(783.99, 0.2, 'triangle', 0.18), 160);
  }

  function playWrong() {
    playTone(220, 0.16, 'sawtooth', 0.12);
    setTimeout(() => playTone(165, 0.22, 'sawtooth', 0.12), 110);
  }

  function playHit() {
    playTone(180, 0.1, 'square', 0.14);
    setTimeout(() => playTone(110, 0.12, 'sawtooth', 0.12), 50);
  }

  function playAlarm() {
    const ctx = getAudioCtx();
    if (!ctx) return;
    [880, 1046, 880, 1046].forEach((f, idx) => {
      setTimeout(() => {
        try {
          const osc = ctx.createOscillator();
          const gain = ctx.createGain();
          osc.type = 'sine';
          osc.frequency.setValueAtTime(f, ctx.currentTime);
          gain.gain.setValueAtTime(0.18, ctx.currentTime);
          gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.22);
          osc.connect(gain);
          gain.connect(ctx.destination);
          osc.start();
          osc.stop(ctx.currentTime + 0.22);
        } catch {}
      }, idx * 260);
    });
  }

  function playVictorySound() {
    if (!isSoundEnabled()) return;
    try {
      if (!victoryAudio) {
        victoryAudio = new Audio('./assets/match_victory_sound.mp3');
      }
      victoryAudio.currentTime = 0;
      victoryAudio.volume = 0.75;
      victoryAudio.play().catch(() => {
        playCorrect();
      });
    } catch {
      playCorrect();
    }
  }

  function stopVictorySound() {
    if (victoryAudio) {
      victoryAudio.pause();
      victoryAudio.currentTime = 0;
    }
  }

  function levenshtein(a, b) {
    const s = (a || '').toLowerCase().trim();
    const t = (b || '').toLowerCase().trim();
    const m = s.length;
    const n = t.length;
    if (m === 0) return n;
    if (n === 0) return m;
    const dp = Array.from({ length: m + 1 }, () => new Array(n + 1).fill(0));
    for (let i = 0; i <= m; i++) dp[i][0] = i;
    for (let j = 0; j <= n; j++) dp[0][j] = j;
    for (let i = 1; i <= m; i++) {
      for (let j = 1; j <= n; j++) {
        const cost = s[i - 1] === t[j - 1] ? 0 : 1;
        dp[i][j] = Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost);
      }
    }
    return dp[m][n];
  }

  function pronunciationSimilarity(target, spoken) {
    const a = (target || '').toLowerCase().replace(/[^a-z\s]/g, '').trim();
    const b = (spoken || '').toLowerCase().replace(/[^a-z\s]/g, '').trim();
    if (!a || !b) return 0;
    const maxLen = Math.max(a.length, b.length);
    const dist = levenshtein(a, b);
    return Math.max(0, Math.round(((maxLen - dist) / maxLen) * 100));
  }

  let speechApiNetworkBroken = false;
  let activeMicCleanup = null;

  function removeMicHud() {
    const old = document.getElementById('bq-mic-hud');
    if (old) old.remove();
  }

  function createMicHud(langLabel, onStopNow, onCancel) {
    removeMicHud();
    const hud = document.createElement('div');
    hud.id = 'bq-mic-hud';
    hud.style.cssText = [
      'position:fixed', 'left:50%', 'bottom:28px', 'transform:translateX(-50%)',
      'z-index:99999', 'background:#1E293B', 'color:#fff', 'padding:14px 18px',
      'border-radius:16px', 'box-shadow:0 12px 32px rgba(0,0,0,0.35)',
      'display:flex', 'align-items:center', 'gap:14px', 'min-width:340px',
      'max-width:92vw', 'border:2px solid #3B82F6', 'font-family:inherit'
    ].join(';');
    hud.innerHTML = `
      <div style="font-size:26px;line-height:1;">🎙️</div>
      <div style="flex:1;min-width:0;">
        <div id="bq-mic-hud-title" style="font-weight:800;font-size:13.5px;">Đang lắng nghe (${langLabel})...</div>
        <div style="font-size:11.5px;opacity:0.85;margin-top:2px;">Hãy nói vào Micro (tự gửi khi ngừng nói)</div>
        <div style="height:6px;background:rgba(255,255,255,0.18);border-radius:4px;margin-top:7px;overflow:hidden;">
          <div id="bq-mic-hud-bar" style="height:100%;width:8%;background:#22C55E;transition:width 80ms linear;"></div>
        </div>
      </div>
      <button id="bq-mic-stop" style="background:#22C55E;color:#fff;border:none;border-radius:10px;padding:8px 12px;font-weight:800;cursor:pointer;font-size:12.5px;">⏹️ Gửi ngay</button>
      <button id="bq-mic-cancel" style="background:rgba(255,255,255,0.16);color:#fff;border:none;border-radius:10px;padding:8px 10px;font-weight:700;cursor:pointer;font-size:12.5px;">✕</button>
    `;
    document.body.appendChild(hud);
    hud.querySelector('#bq-mic-stop').onclick = onStopNow;
    hud.querySelector('#bq-mic-cancel').onclick = onCancel;
    return hud;
  }

  function recordAndTranscribeWithGemini(lang = 'en-US') {
    return new Promise(async (resolve) => {
      if (activeMicCleanup) {
        try { activeMicCleanup(); } catch {}
      }

      const apiKey = window.BQ_Storage ? String(window.BQ_Storage.get('gemini_api_key', '') || '').trim() : '';
      if (!apiKey || !window.BQ_Gemini || typeof window.BQ_Gemini.transcribeAudio !== 'function') {
        resolve({
          ok: false,
          error: 'Vui lòng nhập Gemini API Key trong tab Cài đặt (⚙️) để kích hoạt nhận diện giọng nói Micro trên Windows!'
        });
        return;
      }

      if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || typeof MediaRecorder === 'undefined') {
        resolve({
          ok: false,
          error: 'Máy tính không tìm thấy Micro hoặc chưa hỗ trợ thu âm trực tiếp.'
        });
        return;
      }

      let stream = null;
      let recorder = null;
      let audioCtxMonitor = null;
      let rafId = null;
      let maxTimer = null;
      let cancelled = false;
      let finished = false;
      const chunks = [];

      const cleanup = () => {
        if (rafId) cancelAnimationFrame(rafId);
        if (maxTimer) clearTimeout(maxTimer);
        if (audioCtxMonitor) {
          try { audioCtxMonitor.close(); } catch {}
        }
        if (stream) {
          try { stream.getTracks().forEach(t => t.stop()); } catch {}
        }
        removeMicHud();
        if (activeMicCleanup === cleanup) activeMicCleanup = null;
      };
      activeMicCleanup = cleanup;

      const finishStop = () => {
        if (finished) return;
        finished = true;
        if (recorder && recorder.state === 'recording') {
          try { recorder.stop(); } catch {}
        }
      };

      const cancelRecording = () => {
        cancelled = true;
        finishStop();
        cleanup();
        resolve({ ok: false, error: 'Đã hủy thu âm Micro.' });
      };

      try {
        stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      } catch (err) {
        cleanup();
        resolve({
          ok: false,
          error: 'Không truy cập được Micro (' + (err.message || 'Permission denied') + '). Hãy kiểm tra quyền Micro trong Windows!'
        });
        return;
      }

      const mimeCandidates = ['audio/webm;codecs=opus', 'audio/webm', 'audio/ogg;codecs=opus', 'audio/ogg'];
      const chosenMime = mimeCandidates.find(m => MediaRecorder.isTypeSupported && MediaRecorder.isTypeSupported(m)) || '';
      try {
        recorder = chosenMime ? new MediaRecorder(stream, { mimeType: chosenMime }) : new MediaRecorder(stream);
      } catch {
        recorder = new MediaRecorder(stream);
      }

      const langLabel = lang.startsWith('vi') ? 'Tiếng Việt / Anh' : 'Tiếng Anh / Việt';
      const hud = createMicHud(langLabel, finishStop, cancelRecording);

      recorder.ondataavailable = (e) => {
        if (e.data && e.data.size > 0) chunks.push(e.data);
      };

      recorder.onstop = () => {
        if (cancelled) return;
        if (rafId) cancelAnimationFrame(rafId);
        if (maxTimer) clearTimeout(maxTimer);
        if (audioCtxMonitor) {
          try { audioCtxMonitor.close(); } catch {}
        }
        if (stream) {
          try { stream.getTracks().forEach(t => t.stop()); } catch {}
        }

        if (!chunks.length) {
          removeMicHud();
          resolve({ ok: false, error: 'Chưa thu được âm thanh từ Micro.' });
          return;
        }

        const titleEl = hud.querySelector('#bq-mic-hud-title');
        if (titleEl) titleEl.textContent = '🤖 Đang nhận diện giọng nói bằng AI...';
        const stopBtn = hud.querySelector('#bq-mic-stop');
        if (stopBtn) stopBtn.style.display = 'none';

        const blob = new Blob(chunks, { type: recorder.mimeType || chosenMime || 'audio/webm' });
        const reader = new FileReader();
        reader.onload = async () => {
          try {
            const dataUrl = String(reader.result || '');
            const base64 = dataUrl.split(',')[1] || '';
            const res = await window.BQ_Gemini.transcribeAudio(base64, blob.type || 'audio/webm', lang, apiKey);
            removeMicHud();
            resolve(res);
          } catch (err) {
            removeMicHud();
            resolve({ ok: false, error: 'Lỗi xử lý giọng nói: ' + (err.message || err) });
          }
        };
        reader.onerror = () => {
          removeMicHud();
          resolve({ ok: false, error: 'Không đọc được dữ liệu thu âm từ Micro.' });
        };
        reader.readAsDataURL(blob);
      };

      // Voice Activity Detection (auto-stop ~1.6s after user stops speaking)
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
            const barEl = hud.querySelector('#bq-mic-hud-bar');
            if (barEl) barEl.style.width = Math.min(100, Math.max(8, Math.round((peak / 45) * 100))) + '%';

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
              cleanup();
              resolve({ ok: false, error: 'Chưa nghe thấy giọng nói nào từ Micro. Vui lòng nói gần Micro và thử lại!' });
              return;
            }
            rafId = requestAnimationFrame(tick);
          };
          rafId = requestAnimationFrame(tick);
        }
      } catch {}

      recorder.start(200);
      maxTimer = setTimeout(finishStop, 15000);
    });
  }

  function listenOnce(lang = 'en-US') {
    const isElectron = typeof navigator !== 'undefined' && /electron/i.test(navigator.userAgent || '');
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;

    // Electron Chromium lacks Google's Speech API key and always errors with "network";
    // go straight to real Micro recording + Gemini Audio transcription!
    if (isElectron || !SR || speechApiNetworkBroken) {
      return recordAndTranscribeWithGemini(lang);
    }

    return new Promise((resolve) => {
      try {
        const rec = new SR();
        rec.lang = lang;
        rec.interimResults = false;
        rec.maxAlternatives = 1;
        let done = false;
        rec.onresult = (e) => {
          if (done) return;
          done = true;
          const text = e.results?.[0]?.[0]?.transcript || '';
          resolve({ ok: true, text });
        };
        rec.onerror = (e) => {
          if (done) return;
          done = true;
          const code = e.error || '';
          if (code === 'network' || code === 'service-not-allowed' || code === 'language-not-supported') {
            speechApiNetworkBroken = true;
            recordAndTranscribeWithGemini(lang).then(resolve);
            return;
          }
          resolve({ ok: false, error: 'Không nhận diện được giọng nói (' + (code || 'no-speech') + '). Hãy kiểm tra Micro!' });
        };
        rec.onend = () => {
          if (!done) {
            done = true;
            resolve({ ok: false, error: 'Chưa thu được âm thanh từ Micro.' });
          }
        };
        rec.start();
      } catch (e) {
        recordAndTranscribeWithGemini(lang).then(resolve);
      }
    });
  }

  return {
    speak,
    stopSpeak,
    playCorrect,
    playWrong,
    playHit,
    playAlarm,
    playVictorySound,
    stopVictorySound,
    levenshtein,
    pronunciationSimilarity,
    listenOnce
  };
})();
