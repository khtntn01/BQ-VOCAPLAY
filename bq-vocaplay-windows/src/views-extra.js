// Các màn hình Ngữ pháp, 153 Động từ Bất quy tắc, 11 Trò chơi, Đấu trường 1vs1, Giao tiếp, Chat AI, Cài đặt & Modals
window.BQ_Views = (() => {
  function esc(s) {
    return String(s || '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  // =========================================================================
  // TAB: NGỮ PHÁP + 153 ĐỘNG TỪ BẤT QUY TẮC
  // =========================================================================
  let grammarSubTab = 'topics';
  let verbGroupFilter = 'ALL';
  let verbSearch = '';

  function renderGrammar(ctx) {
    const { container, storage, gemini, toast, openModal, closeModal } = ctx;
    const completed = new Set(storage.get('completed_grammar_topics', []));
    const customTopics = storage.get('custom_grammar_topics', []);
    const allTopics = [...window.BQ_DEFAULT_GRAMMAR_TOPICS, ...customTopics];

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Ngữ pháp &amp; Bất quy tắc 📝</h1>
          <p class="page-sub">Đã hoàn thành ${completed.size}/${allTopics.length} chuyên đề ngữ pháp • 153 động từ bất quy tắc theo 5 nhóm quy luật</p>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button class="btn ${grammarSubTab === 'topics' ? 'btn-primary' : 'btn-outline'}" id="btn-g-topics">📚 Chuyên đề (${allTopics.length})</button>
          <button class="btn ${grammarSubTab === 'verbs' ? 'btn-primary' : 'btn-outline'}" id="btn-g-verbs">⚡ 153 Động từ Bất quy tắc</button>
          <button class="btn ${grammarSubTab === 'ai' ? 'btn-primary' : 'btn-outline'}" id="btn-g-ai">🤖 AI Kiểm tra &amp; Tạo bài</button>
        </div>
      </div>
      <div id="grammar-body"></div>
    `;

    container.querySelector('#btn-g-topics').onclick = () => { grammarSubTab = 'topics'; renderGrammar(ctx); };
    container.querySelector('#btn-g-verbs').onclick = () => { grammarSubTab = 'verbs'; renderGrammar(ctx); };
    container.querySelector('#btn-g-ai').onclick = () => { grammarSubTab = 'ai'; renderGrammar(ctx); };

    const body = container.querySelector('#grammar-body');

    if (grammarSubTab === 'topics') {
      body.innerHTML = `<div class="grid-2">${allTopics.map(t => {
        const isDone = completed.has(t.id);
        return `
          <div class="card clickable" data-topic-id="${esc(t.id)}">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px;">
              <span class="badge">${esc(t.level)}</span>
              <span class="badge ${isDone ? 'green' : ''}">${isDone ? '✅ Đã hoàn thành' : 'Chưa học'}</span>
            </div>
            <h3 style="margin:0 0 6px;font-size:17px;">${esc(t.title)}</h3>
            <p style="margin:0 0 10px;font-size:13px;color:var(--text-muted);">${esc(t.description)}</p>
            <div style="display:flex;justify-content:space-between;align-items:center;font-size:12px;color:var(--primary);font-weight:700;">
              <span>📖 ${(t.quiz || []).length} câu trắc nghiệm</span>
              <span>Xem chi tiết ➔</span>
            </div>
          </div>
        `;
      }).join('')}</div>`;

      body.querySelectorAll('[data-topic-id]').forEach(el => {
        el.onclick = () => {
          const t = allTopics.find(x => x.id === el.dataset.topicId);
          if (t) openGrammarTopicModal(t, ctx);
        };
      });
    } else if (grammarSubTab === 'verbs') {
      const groups = window.BQ_IRREGULAR_GROUPS || [];
      const verbs = window.BQ_IRREGULAR_VERBS || [];
      const activeGroup = groups.find(g => g.key === verbGroupFilter) || groups[0];
      const q = verbSearch.trim().toLowerCase();
      const filtered = verbs.filter(v => {
        const matchGroup = verbGroupFilter === 'ALL' || v.group === verbGroupFilter;
        const matchQ = !q || v.v1.toLowerCase().includes(q) || v.v2.toLowerCase().includes(q) || v.v3.toLowerCase().includes(q) || v.meaning.toLowerCase().includes(q);
        return matchGroup && matchQ;
      });

      body.innerHTML = `
        <div class="chip-row">
          ${groups.map(g => `<button class="chip ${verbGroupFilter === g.key ? 'active' : ''}" data-vg="${g.key}">${g.badgeIcon} ${esc(g.shortName)}</button>`).join('')}
        </div>
        ${activeGroup ? `
          <div class="card" style="margin-bottom:14px;background:var(--primary-soft);border-color:var(--primary);">
            <strong>${activeGroup.badgeIcon} ${esc(activeGroup.title)}</strong> — ${esc(activeGroup.description)}<br/>
            <small style="color:var(--text-muted);">${esc(activeGroup.memoryTip)}</small>
          </div>
        ` : ''}
        <div style="display:flex;gap:10px;margin-bottom:12px;align-items:center;">
          <input class="input" id="verb-search-input" placeholder="Tìm động từ V1, V2, V3 hoặc nghĩa tiếng Việt..." value="${esc(verbSearch)}" />
          <span class="badge" style="white-space:nowrap;">${filtered.length}/${verbs.length} từ</span>
        </div>
        <div class="card" style="padding:0;overflow:auto;max-height:58vh;">
          <table class="verb-table">
            <thead>
              <tr>
                <th>#</th>
                <th>V1 (Nguyên thể)</th>
                <th>V2 (Quá khứ)</th>
                <th>V3 (Phân từ)</th>
                <th>Nghĩa tiếng Việt &amp; Mẹo</th>
                <th>Ví dụ</th>
              </tr>
            </thead>
            <tbody>
              ${filtered.map(v => `
                <tr>
                  <td>${v.id}</td>
                  <td>
                    <strong style="color:var(--primary);cursor:pointer;" data-speak="${esc(v.v1)}">🔊 ${esc(v.v1)}</strong>
                    <div style="font-size:11px;color:var(--text-muted);">${esc(v.v1Pronunciation)}</div>
                  </td>
                  <td>
                    <strong style="cursor:pointer;" data-speak="${esc(v.v2)}">🔊 ${esc(v.v2)}</strong>
                    <div style="font-size:11px;color:var(--text-muted);">${esc(v.v2Pronunciation)}</div>
                  </td>
                  <td>
                    <strong style="cursor:pointer;" data-speak="${esc(v.v3)}">🔊 ${esc(v.v3)}</strong>
                    <div style="font-size:11px;color:var(--text-muted);">${esc(v.v3Pronunciation)}</div>
                  </td>
                  <td>
                    <div style="font-weight:700;">${esc(v.meaning)}</div>
                    ${v.ruleTip ? `<div style="font-size:11px;color:var(--text-muted);margin-top:2px;">💡 ${esc(v.ruleTip)}</div>` : ''}
                  </td>
                  <td>
                    <button class="btn btn-sm btn-outline" data-verb-ex="${v.id}">Xem</button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;

      body.querySelectorAll('[data-vg]').forEach(b => {
        b.onclick = () => { verbGroupFilter = b.dataset.vg; renderGrammar(ctx); };
      });
      const vsInput = body.querySelector('#verb-search-input');
      vsInput.oninput = () => {
        verbSearch = vsInput.value;
        renderGrammar(ctx);
        const again = container.querySelector('#verb-search-input');
        if (again) { again.focus(); again.setSelectionRange(verbSearch.length, verbSearch.length); }
      };
      body.querySelectorAll('[data-speak]').forEach(el => {
        el.onclick = () => window.BQ_Audio.speak(el.dataset.speak);
      });
      body.querySelectorAll('[data-verb-ex]').forEach(btn => {
        btn.onclick = () => {
          const v = verbs.find(x => x.id === Number(btn.dataset.verbEx));
          if (!v) return;
          openModal(`
            <h2 style="margin-top:0;">${esc(v.v1)} ➔ ${esc(v.v2)} ➔ ${esc(v.v3)}</h2>
            <p><strong>Nghĩa:</strong> ${esc(v.meaning)}</p>
            ${v.ruleTip ? `<p><strong>💡 Mẹo nhớ:</strong> ${esc(v.ruleTip)}</p>` : ''}
            <div class="card" style="background:var(--surface-alt);white-space:pre-line;line-height:1.7;">${esc(v.exampleSentence || 'Chưa có câu ví dụ.')}</div>
            <div style="margin-top:14px;display:flex;gap:8px;justify-content:flex-end;">
              <button class="btn btn-secondary" id="m-speak-all">🔊 Đọc V1 - V2 - V3</button>
              <button class="btn btn-primary" id="m-close">Đóng</button>
            </div>
          `);
          document.querySelector('#m-speak-all').onclick = () => window.BQ_Audio.speak(`${v.v1}, ${v.v2}, ${v.v3}`);
          document.querySelector('#m-close').onclick = closeModal;
        };
      });
    } else {
      body.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <h3 style="margin-top:0;">🔍 Kiểm tra &amp; Sửa lỗi câu cùng AI</h3>
            <p style="font-size:13px;color:var(--text-muted);">Nhập một câu tiếng Anh bất kỳ để Gemini AI phân tích và sửa lỗi ngữ pháp.</p>
            <textarea class="textarea" id="ai-g-sentence" placeholder="Ví dụ: She don't likes apples yesterday..."></textarea>
            <div style="margin-top:10px;display:flex;gap:8px;">
              <button class="btn btn-primary" id="btn-ai-check-grammar">Kiểm tra ngay 🤖</button>
            </div>
            <div id="ai-g-result" style="margin-top:12px;white-space:pre-wrap;font-size:13px;line-height:1.6;"></div>
          </div>

          <div class="card">
            <h3 style="margin-top:0;">✨ Tạo chuyên đề Ngữ pháp mới bằng AI</h3>
            <p style="font-size:13px;color:var(--text-muted);">Nhập tên cấu trúc ngữ pháp muốn học (ví dụ: Câu điều kiện loại 2, Đảo ngữ, So sánh hơn...)</p>
            <input class="input" id="ai-g-topic" placeholder="Nhập tên chuyên đề ngữ pháp..." />
            <div style="margin-top:10px;">
              <button class="btn btn-secondary" id="btn-ai-gen-topic">Tạo bài học AI ✨</button>
            </div>
            <div id="ai-g-gen-status" style="margin-top:12px;font-size:13px;color:var(--text-muted);"></div>
          </div>
        </div>
      `;

      body.querySelector('#btn-ai-check-grammar').onclick = async () => {
        const sentence = body.querySelector('#ai-g-sentence').value.trim();
        if (!sentence) return toast('Vui lòng nhập câu tiếng Anh cần kiểm tra!');
        const apiKey = ctx.resolveApiKey();
        if (!apiKey) return toast('⚠️ Vui lòng cấu hình Gemini API Key trong tab Cài đặt!');
        const resBox = body.querySelector('#ai-g-result');
        resBox.textContent = '⏳ Đang phân tích ngữ pháp cùng Gemini AI...';
        const res = await gemini.checkGrammar(sentence, apiKey);
        if (res.ok) {
          ctx.consumePassIfNeeded();
          resBox.textContent = res.text;
        } else {
          resBox.textContent = '❌ ' + res.error;
        }
      };

      body.querySelector('#btn-ai-gen-topic').onclick = async () => {
        const name = body.querySelector('#ai-g-topic').value.trim();
        if (!name) return toast('Vui lòng nhập tên chủ đề!');
        const apiKey = ctx.resolveApiKey();
        if (!apiKey) return toast('⚠️ Vui lòng cấu hình Gemini API Key trong tab Cài đặt!');
        const st = body.querySelector('#ai-g-gen-status');
        st.textContent = '⏳ Đang biên soạn bài giảng & bài tập trắc nghiệm...';
        const res = await gemini.generateCustomGrammarTopic(name, apiKey);
        if (res.ok && res.topic) {
          ctx.consumePassIfNeeded();
          const list = storage.get('custom_grammar_topics', []);
          list.unshift(res.topic);
          storage.set('custom_grammar_topics', list);
          toast('✅ Đã tạo chuyên đề ngữ pháp mới thành công!');
          grammarSubTab = 'topics';
          renderGrammar(ctx);
        } else {
          st.textContent = '❌ ' + (res.error || 'Lỗi tạo chuyên đề.');
        }
      };
    }
  }

  function openGrammarTopicModal(topic, ctx) {
    const { storage, toast, openModal, closeModal } = ctx;
    const completed = new Set(storage.get('completed_grammar_topics', []));
    const isDone = completed.has(topic.id);
    const quizAnswers = {};

    function draw() {
      openModal(`
        <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:12px;">
          <div>
            <span class="badge">${esc(topic.level)}</span>
            <h2 style="margin:6px 0 4px;">${esc(topic.title)}</h2>
            <p style="margin:0;color:var(--text-muted);font-size:13px;">${esc(topic.description)}</p>
          </div>
          <button class="btn btn-sm ${isDone ? 'btn-success' : 'btn-outline'}" id="gm-toggle-done">
            ${isDone ? '✅ Đã hoàn thành' : 'Đánh dấu đã học'}
          </button>
        </div>
        <hr style="border:none;border-top:1px solid var(--border);margin:14px 0;"/>
        <div style="display:flex;flex-direction:column;gap:12px;">
          <div class="card" style="background:var(--primary-soft);">
            <strong>📐 Công thức:</strong>
            <pre style="white-space:pre-wrap;font-family:inherit;margin:6px 0 0;line-height:1.5;">${esc(topic.formula)}</pre>
          </div>
          <div class="card">
            <strong>💡 Cách dùng:</strong>
            <div style="white-space:pre-line;margin-top:6px;font-size:14px;line-height:1.6;">${esc(topic.usage)}</div>
          </div>
          ${topic.signals ? `
            <div class="card">
              <strong>🔎 Dấu hiệu nhận biết:</strong>
              <div style="white-space:pre-line;margin-top:6px;font-size:14px;line-height:1.6;">${esc(topic.signals)}</div>
            </div>
          ` : ''}
          ${(topic.detailedSections || []).map(sec => `
            <div class="card" style="background:var(--surface-alt);">
              <h4 style="margin:0 0 6px;color:var(--primary);">${esc(sec.title)}</h4>
              ${sec.content ? `<div style="white-space:pre-line;font-size:13px;line-height:1.6;">${esc(sec.content)}</div>` : ''}
              ${sec.formula ? `<pre style="white-space:pre-wrap;background:var(--surface);padding:10px;border-radius:8px;font-family:inherit;font-size:13px;">${esc(sec.formula)}</pre>` : ''}
              ${(sec.examples || []).map(ex => `<div style="font-size:13px;margin-top:6px;">• <strong>${esc(ex[0])}</strong><br/><span style="color:var(--text-muted);">➔ ${esc(ex[1])}</span></div>`).join('')}
            </div>
          `).join('')}
          <div class="card">
            <strong>🗣️ Ví dụ minh họa:</strong>
            ${(topic.examples || []).map(ex => `
              <div style="margin-top:8px;padding:8px;border-radius:8px;background:var(--surface-alt);display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <div>
                  <div style="font-weight:700;">${esc(ex[0])}</div>
                  <div style="font-size:12px;color:var(--text-muted);">${esc(ex[1])}</div>
                </div>
                <button class="btn btn-sm btn-outline" data-gm-speak="${esc(ex[0])}">🔊</button>
              </div>
            `).join('')}
          </div>
          ${(topic.quiz || []).length ? `
            <div class="card">
              <strong>🎯 Bài tập trắc nghiệm nhanh:</strong>
              ${topic.quiz.map((q, qi) => {
                const chosen = quizAnswers[qi];
                return `
                  <div style="margin-top:12px;padding-top:10px;border-top:1px solid var(--border);">
                    <div style="font-weight:700;margin-bottom:8px;">Câu ${qi + 1}: ${esc(q.question)}</div>
                    <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
                      ${q.options.map((opt, oi) => {
                        let cls = 'btn-outline';
                        if (chosen !== undefined) {
                          if (oi === q.correctAnswerIndex) cls = 'btn-success';
                          else if (oi === chosen) cls = 'btn-danger';
                        }
                        return `<button class="btn btn-sm ${cls}" data-qi="${qi}" data-oi="${oi}">${esc(opt)}</button>`;
                      }).join('')}
                    </div>
                    ${chosen !== undefined ? `<div style="margin-top:6px;font-size:12px;color:var(--primary);">💡 ${esc(q.explanation)}</div>` : ''}
                  </div>
                `;
              }).join('')}
            </div>
          ` : ''}
        </div>
        <div style="margin-top:16px;text-align:right;">
          <button class="btn btn-primary" id="gm-close">Đóng</button>
        </div>
      `);

      document.querySelector('#gm-close').onclick = closeModal;
      document.querySelector('#gm-toggle-done').onclick = () => {
        const set = new Set(storage.get('completed_grammar_topics', []));
        if (set.has(topic.id)) set.delete(topic.id);
        else {
          set.add(topic.id);
          storage.awardXpAndCoins(15, 5);
          toast('🎉 Hoàn thành chuyên đề! +15 XP, +5 Xu');
        }
        storage.set('completed_grammar_topics', Array.from(set));
        ctx.refreshTopbar();
        openGrammarTopicModal(topic, ctx);
        renderGrammar(ctx);
      };
      document.querySelectorAll('[data-gm-speak]').forEach(b => {
        b.onclick = () => window.BQ_Audio.speak(b.dataset.gmSpeak);
      });
      document.querySelectorAll('[data-qi]').forEach(b => {
        b.onclick = () => {
          const qi = Number(b.dataset.qi);
          const oi = Number(b.dataset.oi);
          if (quizAnswers[qi] !== undefined) return;
          quizAnswers[qi] = oi;
          if (oi === topic.quiz[qi].correctAnswerIndex) {
            window.BQ_Audio.playCorrect();
            storage.awardXpAndCoins(5, 2);
            ctx.refreshTopbar();
          } else {
            window.BQ_Audio.playWrong();
          }
          draw();
        };
      });
    }
    draw();
  }

  // =========================================================================
  // TAB: 11 TRÒ CHƠI + ĐẤU TRƯỜNG 1VS1
  // =========================================================================
  let activeGame = null;
  let gameTimer = null;
  let onlineRelay = new window.BQ_Duel.OnlineRelay();

  function clearGameTimers() {
    if (gameTimer) {
      clearInterval(gameTimer);
      gameTimer = null;
    }
  }

  function renderGames(ctx) {
    clearGameTimers();
    const { container, storage } = ctx;
    if (!activeGame) {
      const games = [
        { id: 'duel', title: 'Đấu trường 1vs1 (HOT 🔥)', desc: 'Đấu đối kháng AI 4 cấp độ hoặc Đấu Online 2 máy với 5 chế độ chơi!', emoji: '⚔️', hot: true },
        { id: 'pairing', title: '1. Ghép Cặp Từ Vựng', desc: 'Nối từ tiếng Anh với nghĩa tiếng Việt tương ứng.', emoji: '🔗' },
        { id: 'mc', title: '2. Trắc Nghiệm 4 Lựa Chọn', desc: 'Chọn đáp án đúng nhất dựa trên nghĩa từ vựng.', emoji: '🎯' },
        { id: 'listening', title: '3. Luyện Nghe Chọn Từ', desc: 'Nghe âm thanh phát âm mẫu (AI TTS) và tìm nghĩa phù hợp.', emoji: '🎧' },
        { id: 'fill', title: '4. Điền Chữ Còn Thiếu', desc: 'Thử thách viết từ còn trống (ví dụ: a_p_e cho apple).', emoji: '✏️' },
        { id: 'scramble', title: '5. Sắp Xếp Chữ Cái', desc: 'Sắp xếp lại các chữ cái bị xáo trộn để tạo từ hoàn chỉnh.', emoji: '🔠' },
        { id: 'speed', title: '6. Đấu Trường Tốc Độ (30s)', desc: 'Chạy đua với thời gian 30 giây trả lời nhiều câu nhất!', emoji: '⚡' },
        { id: 'memory', title: '7. Lật Thẻ Tìm Cặp (Memory)', desc: 'Lật các thẻ bài tiếng Anh - tiếng Việt trùng khớp để ghi điểm.', emoji: '🃏' },
        { id: 'hangman', title: '8. Giải Cứu Hangman', desc: 'Đoán từng chữ cái trước khi hết 6 lượt sai.', emoji: '🪢' },
        { id: 'challenge20', title: '9. Thử Thách 20 Câu (Quiz)', desc: 'Bộ đề trắc nghiệm 20 câu kiểm tra kiến thức toàn diện.', emoji: '🏆' },
        { id: 'race', title: '10. Vocabulary Race (Đường Đua)', desc: 'Đường đua tích lũy XP nhận thưởng Xu vàng & Huy hiệu!', emoji: '🏁' },
        { id: 'pronunciation', title: '11. Luyện Phát Âm (AI Speech)', desc: 'Đọc trực tiếp qua Micro hoặc kiểm tra phát âm từng từ.', emoji: '🗣️' }
      ];

      container.innerHTML = `
        <div class="page-header">
          <div>
            <h1 class="page-title">Trò chơi trí tuệ 🎮</h1>
            <p class="page-sub">Luyện tập từ vựng mỗi ngày giúp ghi nhớ nhanh gấp 10 lần (tất cả trò chơi hoạt động 100% Ngoại tuyến trừ Đấu Online 2 máy).</p>
          </div>
        </div>
        <div class="grid-3">
          ${games.map(g => `
            <div class="card clickable" data-game="${g.id}" style="${g.hot ? 'border:2px solid var(--amber);background:linear-gradient(135deg, var(--primary-soft), var(--surface));' : ''}">
              <div style="font-size:34px;margin-bottom:8px;">${g.emoji}</div>
              <h3 style="margin:0 0 6px;font-size:16px;">${esc(g.title)}</h3>
              <p style="margin:0;font-size:13px;color:var(--text-muted);line-height:1.45;">${esc(g.desc)}</p>
            </div>
          `).join('')}
        </div>
      `;

      container.querySelectorAll('[data-game]').forEach(card => {
        card.onclick = () => startGame(card.dataset.game, ctx);
      });
      return;
    }
  }

  function finishGame(title, score, xpMult, coinMult, ctx) {
    clearGameTimers();
    const xp = score * xpMult;
    const coins = score * coinMult;
    if (xp > 0 || coins > 0) {
      ctx.storage.awardXpAndCoins(xp, coins);
      ctx.refreshTopbar();
    }
    if (score > 0) window.BQ_Audio.playVictorySound();
    else window.BQ_Audio.playWrong();

    ctx.container.innerHTML = `
      <div class="card" style="max-width:560px;margin:40px auto;text-align:center;padding:34px;">
        <div style="font-size:64px;">${score > 0 ? '🎉' : '💪'}</div>
        <h2 style="margin:10px 0;">${esc(title)}</h2>
        <p style="color:var(--text-muted);font-size:15px;">
          ${score > 0 ? `Bạn đạt được <strong>${score} điểm</strong>! Nhận ngay <strong>+${xp} XP</strong> và <strong>+${coins} Xu</strong>!` : 'Bạn chưa vượt qua thử thách lần này. Hãy ôn lại từ vựng và thử lại nhé!'}
        </p>
        <div style="display:flex;gap:10px;justify-content:center;margin-top:20px;">
          <button class="btn btn-primary" id="g-replay">Chơi lại 🔄</button>
          <button class="btn btn-outline" id="g-menu">Về Menu 🎮</button>
        </div>
      </div>
    `;
    ctx.container.querySelector('#g-replay').onclick = () => startGame(activeGame, ctx);
    ctx.container.querySelector('#g-menu').onclick = () => { activeGame = null; renderGames(ctx); };
  }

  function startGame(gameId, ctx) {
    clearGameTimers();
    activeGame = gameId;
    const words = ctx.storage.getWords();
    const pool = words.length >= 4 ? words : window.BQ_INITIAL_WORDS;
    const shuffle = arr => [...arr].sort(() => Math.random() - 0.5);

    if (gameId === 'duel') {
      renderDuelLobby(ctx);
      return;
    }
    if (gameId === 'race') {
      renderRaceGame(ctx);
      return;
    }
    if (gameId === 'pairing') {
      const picked = shuffle(pool).slice(0, 4);
      const tiles = shuffle([
        ...picked.map(w => ({ id: w.id, text: w.word, isEn: true, matched: false })),
        ...picked.map(w => ({ id: w.id, text: w.meaning, isEn: false, matched: false }))
      ]);
      let selected = null;
      let score = 0;
      const draw = () => {
        ctx.container.innerHTML = `
          <div class="page-header">
            <button class="btn btn-outline" id="g-back">← Quay lại</button>
            <h2 style="margin:0;">🔗 Ghép Cặp Từ Vựng</h2>
            <span class="badge">Điểm: ${score}</span>
          </div>
          <div class="game-option-grid">
            ${tiles.map((t, idx) => `
              <button class="btn ${t.matched ? 'btn-success' : (selected === idx ? 'btn-primary' : 'btn-outline')}" ${t.matched ? 'disabled' : ''} data-tidx="${idx}" style="min-height:70px;font-size:16px;">
                ${esc(t.text)}
              </button>
            `).join('')}
          </div>
        `;
        ctx.container.querySelector('#g-back').onclick = () => { activeGame = null; renderGames(ctx); };
        ctx.container.querySelectorAll('[data-tidx]').forEach(b => {
          b.onclick = () => {
            const idx = Number(b.dataset.tidx);
            if (tiles[idx].matched) return;
            if (selected === null) { selected = idx; draw(); return; }
            if (selected === idx) { selected = null; draw(); return; }
            const first = tiles[selected];
            const second = tiles[idx];
            if (first.id === second.id && first.isEn !== second.isEn) {
              first.matched = true;
              second.matched = true;
              score += 10;
              selected = null;
              window.BQ_Audio.playCorrect();
              if (tiles.every(x => x.matched)) finishGame('Hoàn Thành Ghép Cặp', score, 1, 1, ctx);
              else draw();
            } else {
              window.BQ_Audio.playWrong();
              selected = idx;
              draw();
            }
          };
        });
      };
      draw();
      return;
    }

    if (gameId === 'mc' || gameId === 'listening' || gameId === 'challenge20') {
      const isListen = gameId === 'listening';
      const totalQ = gameId === 'challenge20' ? 20 : 5;
      const pts = gameId === 'challenge20' ? 5 : 20;
      const qs = Array.from({ length: totalQ }, () => {
        const w = pool[Math.floor(Math.random() * pool.length)];
        const wrong = shuffle(pool.filter(x => x.id !== w.id)).slice(0, 3).map(x => x.meaning);
        return { word: w, correct: w.meaning, options: shuffle([w.meaning, ...wrong]) };
      });
      let qi = 0;
      let score = 0;
      let chosen = null;

      const draw = () => {
        const q = qs[qi];
        if (isListen && chosen === null) window.BQ_Audio.speak(q.word.word);
        ctx.container.innerHTML = `
          <div class="page-header">
            <button class="btn btn-outline" id="g-back">← Quay lại</button>
            <h2 style="margin:0;">${isListen ? '🎧 Luyện Nghe Chọn Từ' : (gameId === 'challenge20' ? '🏆 Thử Thách 20 Câu' : '🎯 Trắc Nghiệm 4 Lựa Chọn')}</h2>
            <span class="badge">Câu ${qi + 1}/${totalQ} • Điểm: ${score}</span>
          </div>
          <div class="card" style="max-width:720px;margin:0 auto;text-align:center;">
            ${isListen ? `
              <p style="color:var(--text-muted);">Bấm loa để nghe phát âm và chọn nghĩa đúng:</p>
              <button class="btn btn-primary btn-lg" id="g-listen-btn" style="max-width:260px;margin:10px auto;">🔊 Nghe lại từ vựng</button>
            ` : `
              <div style="font-size:34px;font-weight:900;color:var(--primary);margin:10px 0;">${esc(q.word.word)}</div>
              <div style="color:var(--text-muted);margin-bottom:14px;">${esc(q.word.pronunciation)}</div>
            `}
            <div class="game-option-grid" style="margin-top:16px;">
              ${q.options.map((opt, oi) => {
                let cls = 'btn-outline';
                if (chosen !== null) {
                  if (opt === q.correct) cls = 'btn-success';
                  else if (opt === chosen) cls = 'btn-danger';
                }
                return `<button class="btn ${cls}" data-oi="${oi}" style="min-height:60px;">${esc(opt)}</button>`;
              }).join('')}
            </div>
            ${chosen !== null ? `<div style="margin-top:16px;"><button class="btn btn-primary" id="g-next">Câu tiếp theo ➔</button></div>` : ''}
          </div>
        `;
        ctx.container.querySelector('#g-back').onclick = () => { activeGame = null; renderGames(ctx); };
        const lb = ctx.container.querySelector('#g-listen-btn');
        if (lb) lb.onclick = () => window.BQ_Audio.speak(q.word.word);
        ctx.container.querySelectorAll('[data-oi]').forEach(b => {
          b.onclick = () => {
            if (chosen !== null) return;
            chosen = q.options[Number(b.dataset.oi)];
            if (chosen === q.correct) { score += pts; window.BQ_Audio.playCorrect(); }
            else window.BQ_Audio.playWrong();
            draw();
          };
        });
        const nb = ctx.container.querySelector('#g-next');
        if (nb) nb.onclick = () => {
          if (qi + 1 < totalQ) { qi++; chosen = null; draw(); }
          else finishGame(gameId === 'challenge20' ? 'Hoàn Thành Thử Thách 20 Câu' : (isListen ? 'Hoàn Thành Luyện Nghe' : 'Trắc Nghiệm Hoàn Thành'), score, gameId === 'challenge20' ? 2 : 1, gameId === 'challenge20' ? 2 : 1, ctx);
        };
      };
      draw();
      return;
    }

    if (gameId === 'fill' || gameId === 'scramble') {
      const isScramble = gameId === 'scramble';
      const w = pool[Math.floor(Math.random() * pool.length)];
      let hint = '';
      if (isScramble) {
        hint = shuffle(w.word.split('')).join(' ').toUpperCase();
      } else {
        const len = w.word.length;
        const mask = len <= 3 ? 1 : len <= 5 ? 2 : len <= 8 ? 3 : 4;
        const start = len > mask ? Math.floor(Math.random() * (len - mask)) : 0;
        hint = w.word.split('').map((c, idx) => (idx >= start && idx < start + mask && /[a-z]/i.test(c) ? '_' : c)).join('');
      }
      ctx.container.innerHTML = `
        <div class="page-header">
          <button class="btn btn-outline" id="g-back">← Quay lại</button>
          <h2 style="margin:0;">${isScramble ? '🔠 Sắp Xếp Chữ Cái' : '✏️ Điền Chữ Còn Thiếu'}</h2>
          <span></span>
        </div>
        <div class="card" style="max-width:600px;margin:20px auto;text-align:center;">
          <p style="color:var(--text-muted);">Nghĩa tiếng Việt: <strong>${esc(w.meaning)}</strong></p>
          <div style="font-size:34px;font-weight:900;letter-spacing:4px;color:var(--primary);margin:14px 0;">${esc(hint)}</div>
          <input class="input" id="g-txt-ans" placeholder="Nhập từ tiếng Anh hoàn chỉnh..." style="text-align:center;font-size:18px;" />
          <div style="margin-top:14px;">
            <button class="btn btn-primary btn-lg" id="g-txt-submit">Kiểm tra đáp án ✅</button>
          </div>
        </div>
      `;
      ctx.container.querySelector('#g-back').onclick = () => { activeGame = null; renderGames(ctx); };
      const inp = ctx.container.querySelector('#g-txt-ans');
      inp.focus();
      const submit = () => {
        const val = inp.value.trim().toLowerCase();
        if (val === w.word.toLowerCase()) finishGame('Chính Xác! (+50 điểm)', 50, 1, 1, ctx);
        else finishGame(`Rất Tiếc! Đáp án đúng là "${w.word}"`, 0, 0, 0, ctx);
      };
      ctx.container.querySelector('#g-txt-submit').onclick = submit;
      inp.onkeydown = e => { if (e.key === 'Enter') submit(); };
      return;
    }

    if (gameId === 'speed') {
      let timeLeft = 30;
      let score = 0;
      let currentQ = null;
      const genQ = () => {
        const w = pool[Math.floor(Math.random() * pool.length)];
        const wrong = shuffle(pool.filter(x => x.id !== w.id)).slice(0, 3).map(x => x.meaning);
        currentQ = { word: w, correct: w.meaning, options: shuffle([w.meaning, ...wrong]) };
      };
      const draw = () => {
        ctx.container.innerHTML = `
          <div class="page-header">
            <button class="btn btn-outline" id="g-back">← Quay lại</button>
            <h2 style="margin:0;">⚡ Đấu Trường Tốc Độ</h2>
            <div style="display:flex;gap:8px;">
              <span class="badge red" id="speed-timer">⏱️ ${timeLeft}s</span>
              <span class="badge">Điểm: ${score}</span>
            </div>
          </div>
          <div class="card" style="max-width:700px;margin:0 auto;text-align:center;">
            <div style="font-size:34px;font-weight:900;color:var(--primary);margin:12px 0;">${esc(currentQ.word.word)}</div>
            <div class="game-option-grid">
              ${currentQ.options.map((o, i) => `<button class="btn btn-outline" data-sp="${i}" style="min-height:60px;">${esc(o)}</button>`).join('')}
            </div>
          </div>
        `;
        ctx.container.querySelector('#g-back').onclick = () => { clearGameTimers(); activeGame = null; renderGames(ctx); };
        ctx.container.querySelectorAll('[data-sp]').forEach(b => {
          b.onclick = () => {
            if (currentQ.options[Number(b.dataset.sp)] === currentQ.correct) {
              score += 10;
              window.BQ_Audio.playCorrect();
            } else {
              window.BQ_Audio.playWrong();
            }
            genQ();
            draw();
          };
        });
      };
      genQ();
      draw();
      gameTimer = setInterval(() => {
        timeLeft--;
        const el = ctx.container.querySelector('#speed-timer');
        if (el) el.textContent = `⏱️ ${timeLeft}s`;
        if (timeLeft <= 0) finishGame('Hết Giờ! Tốc Độ Đột Phá', score, 1, 1, ctx);
      }, 1000);
      return;
    }

    if (gameId === 'memory') {
      const picked = shuffle(pool).slice(0, 4);
      const cards = shuffle([
        ...picked.map((w, i) => ({ cid: i * 2 + 1, matchId: w.id, text: w.word, isEn: true, up: false, matched: false })),
        ...picked.map((w, i) => ({ cid: i * 2 + 2, matchId: w.id, text: w.meaning, isEn: false, up: false, matched: false }))
      ]);
      let firstIdx = null;
      let lock = false;
      let score = 0;
      const draw = () => {
        ctx.container.innerHTML = `
          <div class="page-header">
            <button class="btn btn-outline" id="g-back">← Quay lại</button>
            <h2 style="margin:0;">🃏 Lật Thẻ Tìm Cặp (Memory)</h2>
            <span class="badge">Điểm: ${score}</span>
          </div>
          <div class="game-option-grid" style="grid-template-columns:repeat(4, minmax(0, 1fr));">
            ${cards.map((c, idx) => `
              <button class="btn ${c.matched ? 'btn-success' : (c.up ? 'btn-primary' : 'btn-outline')}" data-mc="${idx}" style="min-height:110px;font-size:15px;">
                ${c.up || c.matched ? esc(c.text) : '❓'}
              </button>
            `).join('')}
          </div>
        `;
        ctx.container.querySelector('#g-back').onclick = () => { activeGame = null; renderGames(ctx); };
        ctx.container.querySelectorAll('[data-mc]').forEach(b => {
          b.onclick = () => {
            if (lock) return;
            const idx = Number(b.dataset.mc);
            if (cards[idx].up || cards[idx].matched) return;
            cards[idx].up = true;
            if (firstIdx === null) {
              firstIdx = idx;
              draw();
            } else {
              const a = cards[firstIdx];
              const c = cards[idx];
              if (a.matchId === c.matchId && a.isEn !== c.isEn) {
                a.matched = true;
                c.matched = true;
                score += 25;
                firstIdx = null;
                window.BQ_Audio.playCorrect();
                if (cards.every(x => x.matched)) finishGame('Chiến Thắng Memory Cards', score, 1, 1, ctx);
                else draw();
              } else {
                lock = true;
                draw();
                window.BQ_Audio.playWrong();
                setTimeout(() => {
                  a.up = false;
                  c.up = false;
                  firstIdx = null;
                  lock = false;
                  draw();
                }, 800);
              }
            }
          };
        });
      };
      draw();
      return;
    }

    if (gameId === 'hangman') {
      const w = pool[Math.floor(Math.random() * pool.length)];
      const target = w.word.toLowerCase();
      const guessed = new Set();
      let wrong = 0;
      const letters = 'abcdefghijklmnopqrstuvwxyz'.split('');
      const draw = () => {
        const display = target.split('').map(c => (!/[a-z]/.test(c) || guessed.has(c) ? c.toUpperCase() : '_')).join(' ');
        ctx.container.innerHTML = `
          <div class="page-header">
            <button class="btn btn-outline" id="g-back">← Quay lại</button>
            <h2 style="margin:0;">🪢 Giải Cứu Hangman</h2>
            <span class="badge ${wrong >= 4 ? 'red' : ''}">Sai: ${wrong}/6</span>
          </div>
          <div class="card" style="max-width:720px;margin:0 auto;text-align:center;">
            <p style="color:var(--text-muted);">Gợi ý nghĩa: <strong>${esc(w.meaning)}</strong></p>
            <div style="font-size:36px;font-weight:900;letter-spacing:6px;margin:16px 0;color:var(--primary);">${esc(display)}</div>
            <div style="display:flex;flex-wrap:wrap;gap:6px;justify-content:center;">
              ${letters.map(ch => `
                <button class="btn btn-sm ${guessed.has(ch) ? (target.includes(ch) ? 'btn-success' : 'btn-danger') : 'btn-outline'}" ${guessed.has(ch) ? 'disabled' : ''} data-hm="${ch}" style="width:42px;">
                  ${ch.toUpperCase()}
                </button>
              `).join('')}
            </div>
          </div>
        `;
        ctx.container.querySelector('#g-back').onclick = () => { activeGame = null; renderGames(ctx); };
        ctx.container.querySelectorAll('[data-hm]').forEach(b => {
          b.onclick = () => {
            const ch = b.dataset.hm;
            if (guessed.has(ch)) return;
            guessed.add(ch);
            if (!target.includes(ch)) {
              wrong++;
              window.BQ_Audio.playWrong();
              if (wrong >= 6) return finishGame(`Rất Tiếc (Hangman) — Đáp án: "${w.word}"`, 0, 0, 0, ctx);
            } else {
              window.BQ_Audio.playCorrect();
              const won = target.split('').filter(c => /[a-z]/.test(c)).every(c => guessed.has(c));
              if (won) return finishGame('Giải Cứu Thành Công (Hangman)', 100, 2, 2, ctx);
            }
            draw();
          };
        });
      };
      draw();
      return;
    }

    if (gameId === 'pronunciation') {
      let w = pool[Math.floor(Math.random() * pool.length)];
      let resultHtml = '';
      const draw = () => {
        ctx.container.innerHTML = `
          <div class="page-header">
            <button class="btn btn-outline" id="g-back">← Quay lại</button>
            <h2 style="margin:0;">🗣️ Luyện Phát Âm (AI Speech)</h2>
            <span></span>
          </div>
          <div class="card" style="max-width:640px;margin:0 auto;text-align:center;">
            <div style="font-size:38px;font-weight:900;color:var(--primary);">${esc(w.word)}</div>
            <div style="color:var(--text-muted);margin:6px 0;">${esc(w.pronunciation)} — ${esc(w.meaning)}</div>
            <div style="display:flex;gap:10px;justify-content:center;margin:16px 0;flex-wrap:wrap;">
              <button class="btn btn-secondary" id="p-hear">🔊 Nghe mẫu</button>
              <button class="btn btn-primary" id="p-mic">🎙️ Nói qua Micro</button>
              <button class="btn btn-outline" id="p-next">Từ khác ➔</button>
            </div>
            <div style="display:flex;gap:8px;max-width:420px;margin:10px auto;">
              <input class="input" id="p-type" placeholder="Hoặc gõ từ bạn nghe được để tự kiểm tra..." />
              <button class="btn btn-outline" id="p-check-type">Kiểm tra</button>
            </div>
            <div id="p-res" style="margin-top:14px;">${resultHtml}</div>
          </div>
        `;
        ctx.container.querySelector('#g-back').onclick = () => { activeGame = null; renderGames(ctx); };
        ctx.container.querySelector('#p-hear').onclick = () => window.BQ_Audio.speak(w.word);
        ctx.container.querySelector('#p-next').onclick = () => {
          w = pool[Math.floor(Math.random() * pool.length)];
          resultHtml = '';
          draw();
        };
        const gradeSpoken = (spoken) => {
          const pct = window.BQ_Audio.pronunciationSimilarity(w.word, spoken);
          if (pct >= 75) {
            window.BQ_Audio.playCorrect();
            ctx.storage.awardXpAndCoins(15, 5);
            ctx.refreshTopbar();
            resultHtml = `<div class="badge green" style="font-size:14px;padding:8px 14px;">✅ Chuẩn ${pct}% ("${esc(spoken)}") • +15 XP, +5 Xu!</div>`;
          } else {
            window.BQ_Audio.playWrong();
            resultHtml = `<div class="badge amber" style="font-size:14px;padding:8px 14px;">Độ khớp ${pct}% ("${esc(spoken)}") — Hãy nghe lại mẫu và thử lần nữa!</div>`;
          }
          draw();
        };
        ctx.container.querySelector('#p-mic').onclick = async () => {
          ctx.container.querySelector('#p-res').innerHTML = '🎙️ Đang lắng nghe... Hãy nói từ tiếng Anh!';
          const r = await window.BQ_Audio.listenOnce('en-US');
          if (r.ok) gradeSpoken(r.text);
          else {
            resultHtml = `<div style="color:var(--danger);font-size:13px;">${esc(r.error)}</div>`;
            draw();
          }
        };
        ctx.container.querySelector('#p-check-type').onclick = () => {
          const val = ctx.container.querySelector('#p-type').value.trim();
          if (val) gradeSpoken(val);
        };
      };
      draw();
    }
  }

  function renderRaceGame(ctx) {
    const profile = ctx.storage.getProfile();
    const badges = new Set((profile.badges || '').split(',').filter(Boolean));
    const milestones = [
      { id: 1, name: 'Khởi Đầu Thần Tốc', xp: 50, coins: 10 },
      { id: 2, name: 'Anh Hùng Từ Vựng', xp: 150, coins: 15 },
      { id: 3, name: 'Chiến Binh Bền Bỉ', xp: 300, coins: 20 },
      { id: 4, name: 'Bậc Thầy Ngôn Ngữ', xp: 500, coins: 30 },
      { id: 5, name: 'Huyền Thoại English', xp: 1000, coins: 50 }
    ];
    ctx.container.innerHTML = `
      <div class="page-header">
        <button class="btn btn-outline" id="g-back">← Quay lại</button>
        <h2 style="margin:0;">🏁 Vocabulary Race (Đường Đua XP)</h2>
        <span class="badge">XP hiện tại: ${profile.xp}</span>
      </div>
      <div style="display:flex;flex-direction:column;gap:12px;">
        ${milestones.map(m => {
          const unlocked = profile.xp >= m.xp;
          const claimed = badges.has('milestone_' + m.id);
          return `
            <div class="card" style="display:flex;justify-content:space-between;align-items:center;gap:12px;">
              <div>
                <div style="font-weight:900;font-size:16px;">${unlocked ? '🏆' : '🔒'} ${esc(m.name)}</div>
                <div style="font-size:13px;color:var(--text-muted);">Mốc yêu cầu: ${m.xp} XP • Phần thưởng: +${m.coins} Xu Vàng</div>
              </div>
              <button class="btn ${claimed ? 'btn-success' : (unlocked ? 'btn-amber' : 'btn-outline')}" ${!unlocked || claimed ? 'disabled' : ''} data-claim="${m.id}">
                ${claimed ? 'Đã nhận ✅' : (unlocked ? `Nhận +${m.coins} 🪙` : `Cần ${m.xp - profile.xp} XP`)}
              </button>
            </div>
          `;
        }).join('')}
      </div>
    `;
    ctx.container.querySelector('#g-back').onclick = () => { activeGame = null; renderGames(ctx); };
    ctx.container.querySelectorAll('[data-claim]').forEach(b => {
      b.onclick = () => {
        const m = milestones.find(x => x.id === Number(b.dataset.claim));
        if (!m) return;
        const p = ctx.storage.getProfile();
        const set = new Set((p.badges || '').split(',').filter(Boolean));
        if (!set.has('milestone_' + m.id) && p.xp >= m.xp) {
          set.add('milestone_' + m.id);
          p.coins += m.coins;
          p.badges = Array.from(set).join(',');
          ctx.storage.saveProfile(p);
          window.BQ_Audio.playVictorySound();
          ctx.refreshTopbar();
          ctx.toast(`🎉 Đã nhận +${m.coins} Xu Vàng từ mốc ${m.name}!`);
          renderRaceGame(ctx);
        }
      };
    });
  }

  // =========================================================================
  // ĐẤU TRƯỜNG 1VS1 (AI 4 CẤP ĐỘ + ONLINE NTFY.SH)
  // =========================================================================
  let duelMode = 'FAST_CHOICE';
  let duelAi = 'NORMAL';

  function renderDuelLobby(ctx) {
    onlineRelay.disconnect();
    const modes = window.BQ_Duel.GAME_MODES;
    const ais = window.BQ_Duel.AI_LEVELS;
    ctx.container.innerHTML = `
      <div class="page-header">
        <button class="btn btn-outline" id="d-back">← Quay lại Trò chơi</button>
        <h2 style="margin:0;">⚔️ Đấu trường 1vs1 Kịch Tính</h2>
        <span></span>
      </div>
      <div class="grid-2">
        <div class="card">
          <h3 style="margin-top:0;">1. Chọn Thể loại Thi đấu</h3>
          <div style="display:flex;flex-direction:column;gap:8px;">
            ${modes.map(m => `
              <button class="btn ${duelMode === m.id ? 'btn-primary' : 'btn-outline'}" style="justify-content:flex-start;text-align:left;" data-dm="${m.id}">
                <span>${m.icon}</span>
                <span style="flex:1;">${esc(m.title)} <small style="opacity:0.8;display:block;font-weight:400;">${esc(m.subtitle)}</small></span>
                <span class="badge">${m.badge}</span>
              </button>
            `).join('')}
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:14px;">
          <div class="card">
            <h3 style="margin-top:0;">2. Đấu với AI Bot (100% Offline)</h3>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:12px;">
              ${ais.map(a => `
                <button class="btn btn-sm ${duelAi === a.id ? 'btn-primary' : 'btn-outline'}" data-da="${a.id}">${esc(a.title)}</button>
              `).join('')}
            </div>
            <button class="btn btn-amber btn-lg" id="d-start-ai">⚔️ Bắt đầu Đấu với AI ngay!</button>
          </div>

          <div class="card">
            <h3 style="margin-top:0;">3. Đấu Online 2 Máy (Internet / Wi-Fi)</h3>
            <p style="font-size:12px;color:var(--text-muted);margin-top:0;">Kết nối với điện thoại Android BQ VocaPlay hoặc máy tính khác qua mã phòng 4 số (ntfy.sh).</p>
            <div style="display:flex;gap:8px;margin-bottom:8px;">
              <button class="btn btn-secondary" style="flex:1;" id="d-host-online">🏠 Tạo phòng mới</button>
            </div>
            <div style="display:flex;gap:8px;">
              <input class="input" id="d-join-code" placeholder="Nhập mã phòng 4 số..." maxlength="6" />
              <button class="btn btn-primary" id="d-join-online">Vào phòng</button>
            </div>
          </div>
        </div>
      </div>
    `;
    ctx.container.querySelector('#d-back').onclick = () => { activeGame = null; renderGames(ctx); };
    ctx.container.querySelectorAll('[data-dm]').forEach(b => {
      b.onclick = () => { duelMode = b.dataset.dm; renderDuelLobby(ctx); };
    });
    ctx.container.querySelectorAll('[data-da]').forEach(b => {
      b.onclick = () => { duelAi = b.dataset.da; renderDuelLobby(ctx); };
    });
    ctx.container.querySelector('#d-start-ai').onclick = () => startAiDuel(ctx);
    ctx.container.querySelector('#d-host-online').onclick = () => {
      const code = String(Math.floor(1000 + Math.random() * 9000));
      startOnlineDuel(code, true, ctx);
    };
    ctx.container.querySelector('#d-join-online').onclick = () => {
      const code = ctx.container.querySelector('#d-join-code').value.trim();
      if (!code) return ctx.toast('Vui lòng nhập mã phòng!');
      startOnlineDuel(code, false, ctx);
    };
  }

  function startAiDuel(ctx) {
    const words = ctx.storage.getWords();
    const aiCfg = window.BQ_Duel.AI_LEVELS.find(a => a.id === duelAi) || window.BQ_Duel.AI_LEVELS[1];
    const questions = window.BQ_Duel.buildQuestions(words, duelMode, 8);
    let myHp = 100;
    let botHp = 100;
    let qi = 0;
    let botTimer = null;
    let roundDone = false;
    let logMsg = 'Trận đấu bắt đầu! Hãy trả lời thật nhanh!';

    const clearBot = () => { if (botTimer) { clearTimeout(botTimer); botTimer = null; } };

    const nextRoundOrEnd = () => {
      clearBot();
      if (myHp <= 0 || botHp <= 0 || qi + 1 >= questions.length) {
        const won = botHp <= 0 || (myHp > botHp);
        const pts = won ? 80 : 15;
        finishGame(won ? `🏆 Chiến Thắng ${aiCfg.botName}!` : `💀 Thất Bại trước ${aiCfg.botName}`, pts, 1, 1, ctx);
        return;
      }
      qi++;
      roundDone = false;
      draw();
      scheduleBot();
    };

    const scheduleBot = () => {
      clearBot();
      const delay = aiCfg.minDelayMs + Math.random() * (aiCfg.maxDelayMs - aiCfg.minDelayMs);
      botTimer = setTimeout(() => {
        if (roundDone) return;
        const botHit = Math.random() * 100 < aiCfg.accuracy;
        roundDone = true;
        if (botHit) {
          myHp = Math.max(0, myHp - aiCfg.baseDamage);
          window.BQ_Audio.playHit();
          logMsg = `${aiCfg.botName} ra đòn trước! Bạn mất ${aiCfg.baseDamage} HP!`;
        } else {
          logMsg = `${aiCfg.botName} trả lời sai! Không có sát thương.`;
        }
        draw();
        setTimeout(nextRoundOrEnd, 1100);
      }, delay);
    };

    const draw = () => {
      const q = questions[qi];
      ctx.container.innerHTML = `
        <div class="page-header">
          <button class="btn btn-outline" id="d-quit">← Rời trận</button>
          <h2 style="margin:0;">⚔️ Hiệp ${qi + 1}/${questions.length}</h2>
          <span class="badge">${esc(aiCfg.botName)}</span>
        </div>
        <div class="grid-2" style="margin-bottom:16px;">
          <div class="card">
            <div style="display:flex;justify-content:space-between;font-weight:800;margin-bottom:6px;">
              <span>🧑 Bạn</span><span>${myHp}/100 HP</span>
            </div>
            <div class="hp-bar-track"><div class="hp-bar-fill" style="width:${myHp}%"></div></div>
          </div>
          <div class="card">
            <div style="display:flex;justify-content:space-between;font-weight:800;margin-bottom:6px;">
              <span>${esc(aiCfg.botName)}</span><span>${botHp}/100 HP</span>
            </div>
            <div class="hp-bar-track"><div class="hp-bar-fill enemy" style="width:${botHp}%"></div></div>
          </div>
        </div>
        <div class="card" style="text-align:center;">
          <div style="font-size:13px;color:var(--primary);font-weight:700;margin-bottom:8px;">${esc(logMsg)}</div>
          <div style="font-size:30px;font-weight:900;margin:10px 0;">${esc(q.prompt)}</div>
          <div style="color:var(--text-muted);margin-bottom:16px;">${esc(q.subtitle)}</div>
          ${q.isTextInput ? `
            <div style="display:flex;gap:8px;max-width:440px;margin:0 auto;">
              <input class="input" id="d-word-inp" placeholder="Gõ từ gốc..." />
              <button class="btn btn-primary" id="d-word-go">Tấn công ⚔️</button>
            </div>
          ` : `
            <div class="game-option-grid">
              ${q.options.map((o, idx) => `<button class="btn btn-outline" ${roundDone ? 'disabled' : ''} data-do="${idx}" style="min-height:58px;">${esc(o)}</button>`).join('')}
            </div>
          `}
        </div>
      `;

      ctx.container.querySelector('#d-quit').onclick = () => { clearBot(); renderDuelLobby(ctx); };
      const handleAns = (ans) => {
        if (roundDone) return;
        roundDone = true;
        clearBot();
        if (ans.trim().toLowerCase() === q.correct.trim().toLowerCase()) {
          const dmg = 25;
          botHp = Math.max(0, botHp - dmg);
          window.BQ_Audio.playCorrect();
          logMsg = `⚡ Tuyệt vời! Bạn gây ${dmg} sát thương lên ${aiCfg.botName}!`;
        } else {
          myHp = Math.max(0, myHp - 15);
          window.BQ_Audio.playWrong();
          logMsg = `❌ Sai rồi! Đáp án đúng là "${q.correct}". Bạn mất 15 HP!`;
        }
        draw();
        setTimeout(nextRoundOrEnd, 1100);
      };
      ctx.container.querySelectorAll('[data-do]').forEach(b => {
        b.onclick = () => handleAns(q.options[Number(b.dataset.do)]);
      });
      const wi = ctx.container.querySelector('#d-word-inp');
      if (wi) {
        wi.focus();
        ctx.container.querySelector('#d-word-go').onclick = () => handleAns(wi.value);
        wi.onkeydown = e => { if (e.key === 'Enter') handleAns(wi.value); };
      }
    };

    draw();
    scheduleBot();
  }

  function startOnlineDuel(roomCode, isHost, ctx) {
    let opponent = 'Đang chờ đối thủ...';
    let connected = false;
    let questions = isHost ? window.BQ_Duel.buildQuestions(ctx.storage.getWords(), duelMode, 8) : [];
    let qi = 0;
    let myHp = 100;
    let enemyHp = 100;
    let answered = false;

    const drawLobbyWait = (statusText) => {
      ctx.container.innerHTML = `
        <div class="page-header">
          <button class="btn btn-outline" id="do-cancel">← Hủy phòng</button>
          <h2 style="margin:0;">🌐 Đấu Online 2 Máy</h2>
          <span class="badge">Mã phòng: ${esc(roomCode)}</span>
        </div>
        <div class="card" style="max-width:540px;margin:30px auto;text-align:center;">
          <div style="font-size:48px;">📡</div>
          <h3>Mã phòng của bạn: <span style="color:var(--primary);font-size:32px;">${esc(roomCode)}</span></h3>
          <p style="color:var(--text-muted);">${esc(statusText)}</p>
          ${isHost && connected ? `<button class="btn btn-amber btn-lg" id="do-start">⚔️ Bắt đầu trận đấu ngay!</button>` : ''}
        </div>
      `;
      ctx.container.querySelector('#do-cancel').onclick = () => { onlineRelay.disconnect(); renderDuelLobby(ctx); };
      const sb = ctx.container.querySelector('#do-start');
      if (sb) sb.onclick = () => {
        onlineRelay.send('START_MATCH', { questions });
        drawBattle();
      };
    };

    const drawBattle = () => {
      if (myHp <= 0 || enemyHp <= 0 || qi >= questions.length) {
        onlineRelay.disconnect();
        const won = enemyHp <= 0 || myHp >= enemyHp;
        return finishGame(won ? `🏆 Thắng ${opponent}!` : `Thất bại trước ${opponent}`, won ? 100 : 20, 1, 1, ctx);
      }
      const q = questions[qi];
      ctx.container.innerHTML = `
        <div class="page-header">
          <button class="btn btn-outline" id="do-quit">← Rời trận</button>
          <h2 style="margin:0;">🌐 Hiệp ${qi + 1}/${questions.length}</h2>
          <span class="badge">Phòng ${esc(roomCode)}</span>
        </div>
        <div class="grid-2" style="margin-bottom:14px;">
          <div class="card"><strong>🧑 Bạn (${myHp} HP)</strong><div class="hp-bar-track" style="margin-top:6px;"><div class="hp-bar-fill" style="width:${myHp}%"></div></div></div>
          <div class="card"><strong>⚔️ ${esc(opponent)} (${enemyHp} HP)</strong><div class="hp-bar-track" style="margin-top:6px;"><div class="hp-bar-fill enemy" style="width:${enemyHp}%"></div></div></div>
        </div>
        <div class="card" style="text-align:center;">
          <div style="font-size:28px;font-weight:900;margin-bottom:12px;">${esc(q.prompt)}</div>
          <div class="game-option-grid">
            ${(q.options || []).map((o, idx) => `<button class="btn btn-outline" ${answered ? 'disabled' : ''} data-oo="${idx}" style="min-height:58px;">${esc(o)}</button>`).join('')}
          </div>
        </div>
      `;
      ctx.container.querySelector('#do-quit').onclick = () => { onlineRelay.disconnect(); renderDuelLobby(ctx); };
      ctx.container.querySelectorAll('[data-oo]').forEach(b => {
        b.onclick = () => {
          if (answered) return;
          answered = true;
          const choice = q.options[Number(b.dataset.oo)];
          const ok = choice === q.correct;
          if (ok) {
            enemyHp = Math.max(0, enemyHp - 25);
            window.BQ_Audio.playCorrect();
            onlineRelay.send('ATTACK', { dmg: 25, nextQi: qi + 1 });
          } else {
            myHp = Math.max(0, myHp - 15);
            window.BQ_Audio.playWrong();
            onlineRelay.send('SELF_MISS', { dmg: 15, nextQi: qi + 1 });
          }
          setTimeout(() => { qi++; answered = false; drawBattle(); }, 800);
        };
      });
    };

    drawLobbyWait('Đang kết nối máy chủ relay ntfy.sh...');
    onlineRelay.connect(roomCode, isHost, 'Windows Player', (type, data) => {
      if (type === 'JOIN_HANDSHAKE') {
        opponent = data.name || 'Đối thủ Online';
        connected = true;
        if (isHost) {
          onlineRelay.send('HOST_ACK', { name: 'Windows Host' });
          drawLobbyWait(`Đã kết nối với ${opponent}! Nhấn Bắt đầu để thi đấu.`);
        }
      } else if (type === 'HOST_ACK') {
        opponent = data.name || 'Chủ phòng';
        connected = true;
        drawLobbyWait(`Đã vào phòng của ${opponent}! Đang chờ chủ phòng bắt đầu...`);
      } else if (type === 'START_MATCH' && Array.isArray(data.questions)) {
        questions = data.questions;
        drawBattle();
      } else if (type === 'ATTACK') {
        myHp = Math.max(0, myHp - (data.dmg || 25));
        window.BQ_Audio.playHit();
        qi = Math.max(qi, data.nextQi || qi + 1);
        answered = false;
        drawBattle();
      }
    }, (st) => {
      if (st === 'WAITING') drawLobbyWait('Đang chờ đối thủ nhập mã phòng ' + roomCode + '...');
      else if (st === 'ERROR') drawLobbyWait('❌ Không thể kết nối Internet tới relay ntfy.sh. Hãy kiểm tra mạng.');
    });
  }

  // =========================================================================
  // TAB: PHÒNG GIAO TIẾP AI TRỰC TIẾP & CHAT AI
  // =========================================================================
  function renderCommunication(ctx) {
    const { container, storage, gemini, toast } = ctx;
    const gender = storage.get('comm_gender', 'female');
    const partnerName = gender === 'female' ? 'Emma 👩‍🏫' : 'Alex 👨‍🏫';
    let rate = storage.get('comm_speed', 1.0);
    let pitch = storage.get('comm_pitch', 1.0);
    let msgs = storage.get('comm_messages', []);
    if (!msgs.length) {
      msgs = [{
        isUser: false,
        content: gender === 'female' ? "Hi! I'm Emma. How is your day going?" : "Hey there! I'm Alex. Ready to practice English?",
        correction: null
      }];
      storage.set('comm_messages', msgs);
    }

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Phòng Giao Tiếp AI Trực Tiếp 🗣️</h1>
          <p class="page-sub">Trò chuyện cùng giáo viên bản xứ ${partnerName} — phản hồi nhanh &amp; sửa lỗi ngữ pháp tức thì</p>
        </div>
        <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
          <button class="btn btn-sm ${gender === 'female' ? 'btn-primary' : 'btn-outline'}" id="c-emma">👩‍🏫 Emma (Nữ)</button>
          <button class="btn btn-sm ${gender === 'male' ? 'btn-primary' : 'btn-outline'}" id="c-alex">👨‍🏫 Alex (Nam)</button>
          <button class="btn btn-sm btn-outline" id="c-reset">🧹 Làm mới</button>
        </div>
      </div>

      <div class="card" style="margin-bottom:12px;display:flex;gap:20px;align-items:center;flex-wrap:wrap;padding:12px 16px;">
        <label style="font-size:12px;font-weight:700;">Tốc độ giọng: <span id="c-rate-v">${rate}x</span>
          <input type="range" id="c-rate" min="0.7" max="1.4" step="0.1" value="${rate}" />
        </label>
        <label style="font-size:12px;font-weight:700;">Cao độ: <span id="c-pitch-v">${pitch}</span>
          <input type="range" id="c-pitch" min="0.8" max="1.3" step="0.1" value="${pitch}" />
        </label>
      </div>

      <div class="chat-box" id="comm-box">
        ${msgs.map((m, idx) => `
          <div class="bubble ${m.isUser ? 'user' : 'ai'}">
            <div>${esc(m.content)}</div>
            ${m.correction ? `<div class="correction-box">${esc(m.correction)}</div>` : ''}
            ${!m.isUser ? `<button class="btn btn-sm btn-outline" style="margin-top:6px;" data-cspeak="${idx}">🔊 Nghe</button>` : ''}
          </div>
        `).join('')}
      </div>

      <div style="display:flex;gap:8px;margin-top:12px;">
        <button class="btn btn-secondary" id="c-mic">🎙️ Nói</button>
        <input class="input" id="c-input" placeholder="Nhập câu tiếng Anh hoặc tiếng Việt để trò chuyện..." />
        <button class="btn btn-primary" id="c-send">Gửi ➔</button>
      </div>
    `;

    const box = container.querySelector('#comm-box');
    box.scrollTop = box.scrollHeight;

    container.querySelector('#c-emma').onclick = () => { storage.set('comm_gender', 'female'); storage.set('comm_messages', []); renderCommunication(ctx); };
    container.querySelector('#c-alex').onclick = () => { storage.set('comm_gender', 'male'); storage.set('comm_messages', []); renderCommunication(ctx); };
    container.querySelector('#c-reset').onclick = () => { storage.set('comm_messages', []); renderCommunication(ctx); };
    container.querySelector('#c-rate').oninput = e => { rate = Number(e.target.value); storage.set('comm_speed', rate); container.querySelector('#c-rate-v').textContent = rate + 'x'; };
    container.querySelector('#c-pitch').oninput = e => { pitch = Number(e.target.value); storage.set('comm_pitch', pitch); container.querySelector('#c-pitch-v').textContent = pitch; };
    container.querySelectorAll('[data-cspeak]').forEach(b => {
      b.onclick = () => window.BQ_Audio.speak(msgs[Number(b.dataset.cspeak)].content, { isFemale: gender === 'female', rate, pitch });
    });

    const sendMsg = async (text, isVoice = false) => {
      if (!text.trim()) return;
      const apiKey = ctx.resolveApiKey();
      if (!apiKey) {
        toast('⚠️ Vui lòng nhập Gemini API Key trong tab Cài đặt hoặc đổi Vé AI ở Cửa hàng!');
        msgs.push({ isUser: true, content: text.trim(), correction: null });
        msgs.push({ isUser: false, content: '⚠️ Bạn chưa nhập Gemini API Key. Hãy vào tab Cài đặt (⚙️) ở thanh bên trái để nhập API Key nhé!', correction: null });
        storage.set('comm_messages', msgs);
        renderCommunication(ctx);
        return;
      }
      msgs.push({ isUser: true, content: text.trim(), correction: null });
      storage.set('comm_messages', msgs);
      renderCommunication(ctx);

      const sys = `You are a real-life conversation partner named ${gender === 'female' ? 'Emma' : 'Alex'}. Keep replies brief (1-2 short sentences, under 18 words). Match the user's language (English or Vietnamese). If user speaks English with a grammar mistake, append:\n[[CORRECTION]]\n- Sửa nhanh: [câu đúng] (Lý do ngắn)\n[[/CORRECTION]]`;
      let cleanHistory = msgs
        .filter(m => m.content && !m.content.startsWith('⚠️') && !m.content.startsWith('❌') && !m.content.startsWith('ERROR:'))
        .slice(-6)
        .map(m => ({ role: m.isUser ? 'user' : 'model', parts: [{ text: m.content }] }));
      while (cleanHistory.length > 1 && cleanHistory[0].role !== 'user') {
        cleanHistory.shift();
      }
      const r = await gemini.fastChat(cleanHistory, apiKey, sys);
      let reply = r.ok ? r.text : '❌ ' + r.error;
      let correction = null;
      if (r.ok && reply.includes('[[CORRECTION]]') && reply.includes('[[/CORRECTION]]')) {
        const s = reply.indexOf('[[CORRECTION]]');
        const e = reply.indexOf('[[/CORRECTION]]');
        correction = reply.slice(s + 14, e).trim();
        reply = reply.slice(0, s).trim();
      }
      if (r.ok) ctx.consumePassIfNeeded();
      msgs.push({ isUser: false, content: reply, correction });
      storage.set('comm_messages', msgs);
      renderCommunication(ctx);
      if (isVoice && r.ok) window.BQ_Audio.speak(reply, { isFemale: gender === 'female', rate, pitch });
    };

    const inp = container.querySelector('#c-input');
    container.querySelector('#c-send').onclick = () => sendMsg(inp.value, false);
    inp.onkeydown = e => { if (e.key === 'Enter') sendMsg(inp.value, false); };
    container.querySelector('#c-mic').onclick = async () => {
      toast('🎙️ Đang lắng nghe giọng nói...');
      const res = await window.BQ_Audio.listenOnce('en-US');
      if (res.ok && res.text) sendMsg(res.text, true);
      else toast(res.error || 'Không nghe rõ.');
    };
  }

  function renderChatAi(ctx) {
    const { container, storage, gemini, toast } = ctx;
    const msgs = storage.get('chat_messages', []);
    const hasKey = Boolean(ctx.resolveApiKey());

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Trợ lý học tập AI 🤖</h1>
          <p class="page-sub">${hasKey ? 'Đã sẵn sàng giải đáp từ vựng, ngữ pháp, dịch thuật ⚡' : 'Chưa cấu hình API Key trong Cài đặt'}</p>
        </div>
        <button class="btn btn-outline" id="ai-clear">🧹 Xóa lịch sử</button>
      </div>
      ${!hasKey ? `
        <div class="card" style="margin-bottom:12px;border-color:var(--danger);background:rgba(211,47,47,0.08);display:flex;justify-content:space-between;align-items:center;gap:12px;">
          <div><strong>⚠️ Yêu cầu API Key Gemini</strong> — Vào Cài đặt để nhập API Key miễn phí từ Google AI Studio.</div>
          <button class="btn btn-danger btn-sm" id="ai-goto-set">Đi đến Cài đặt ⚙️</button>
        </div>
      ` : ''}
      <div class="chat-box" id="ai-box">
        ${msgs.map(m => `<div class="bubble ${m.isUser ? 'user' : 'ai'}">${esc(m.content)}</div>`).join('')}
      </div>
      <div style="display:flex;gap:8px;margin-top:12px;">
        <input class="input" id="ai-input" placeholder="Hỏi AI về từ vựng, ngữ pháp, sửa lỗi câu, dịch thuật..." />
        <button class="btn btn-primary" id="ai-send">Gửi ➔</button>
      </div>
    `;
    const box = container.querySelector('#ai-box');
    box.scrollTop = box.scrollHeight;
    const gs = container.querySelector('#ai-goto-set');
    if (gs) gs.onclick = () => ctx.switchTab('settings');
    container.querySelector('#ai-clear').onclick = () => {
      storage.set('chat_messages', [{ id: 'w', content: 'Đã làm mới cuộc trò chuyện! Bạn muốn hỏi gì về tiếng Anh?', isUser: false }]);
      renderChatAi(ctx);
    };

    const send = async () => {
      const inp = container.querySelector('#ai-input');
      const text = inp.value.trim();
      if (!text) return;
      const apiKey = ctx.resolveApiKey();
      if (!apiKey) return toast('⚠️ Vui lòng nhập API Key Gemini trong Cài đặt!');
      msgs.push({ id: String(Date.now()), content: text, isUser: true });
      storage.set('chat_messages', msgs);
      renderChatAi(ctx);

      const sys = 'Bạn là Trợ lý AI chuyên gia tiếng Anh cho người Việt. Trả lời chi tiết, rõ ràng, kèm IPA và ví dụ. Tuyệt đối KHÔNG dùng ký tự * hoặc #.';
      const history = msgs
        .filter(m => m.content && !m.content.startsWith('⚠️') && !m.content.startsWith('❌') && !m.content.startsWith('ERROR:'))
        .slice(-8)
        .map(m => ({
          role: m.isUser ? 'user' : 'model',
          parts: [{ text: m.content }]
        }));
      while (history.length > 1 && history[0].role !== 'user') {
        history.shift();
      }
      const r = await gemini.chat(history, apiKey, sys);
      if (r.ok) {
        ctx.consumePassIfNeeded();
        msgs.push({ id: String(Date.now() + 1), content: r.text, isUser: false });
      } else {
        msgs.push({ id: String(Date.now() + 1), content: '❌ ' + r.error, isUser: false });
      }
      storage.set('chat_messages', msgs);
      renderChatAi(ctx);
    };
    container.querySelector('#ai-send').onclick = send;
    container.querySelector('#ai-input').onkeydown = e => { if (e.key === 'Enter') send(); };
  }

  // =========================================================================
  // TAB: CÀI ĐẶT HỆ THỐNG, NHẮC NHỞ, GIAO DIỆN & NHẬP/XUẤT FILE
  // =========================================================================
  function renderSettings(ctx) {
    const { container, storage, fileIO, toast } = ctx;
    const apiKey = storage.get('gemini_api_key', '');
    const soundOn = storage.get('game_sound_enabled', true) !== false;
    const themeMode = storage.get('theme_mode', 'light');
    const selectedTheme = storage.get('selected_theme', 'blue');
    const unlockedThemes = new Set(storage.get('unlocked_themes', []));
    const remEnabled = storage.get('reminder_enabled', false);
    const remType = storage.get('reminder_type', 'popup');
    const remTime = storage.get('reminder_time', '20:00');
    const remMsg = storage.get('reminder_message', 'Hãy dành 5-10 phút ôn luyện từ vựng hôm nay để duy trì chuỗi lửa Streak nhé!');

    const themes = [
      { id: 'blue', name: 'Xanh Đại Dương (Ocean Blue) 💙', color: '#1565C0', locked: false },
      { id: 'green', name: 'Ngọc Lục Bảo (Forest Green) 💚', color: '#2E7D32', locked: false },
      { id: 'purple', name: 'Tím Hoàng Gia (Sunset Amethyst) 💜', color: '#6A1B9A', locked: false },
      { id: 'orange', name: 'Cam Nhiệt Huyết (Solar Orange) 🧡', color: '#D84315', locked: false },
      { id: 'sakura', name: 'Hồng Anh Đào (Sakura) 🌸', color: '#EC407A', locked: !unlockedThemes.has('sakura') },
      { id: 'neon', name: 'Tương Lai Neon (Cyberpunk) ⚡', color: '#00E5FF', locked: !unlockedThemes.has('neon') },
      { id: 'midnight', name: 'Đêm Huyền Bí (Obsidian) 🖤', color: '#212121', locked: !unlockedThemes.has('midnight') }
    ];

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Cài đặt hệ thống ⚙️</h1>
          <p class="page-sub">Quản lý Gemini API Key, Giao diện trình chiếu, Nhắc nhở ôn tập và Nhập/Xuất dữ liệu từ vựng</p>
        </div>
      </div>

      <div class="grid-2">
        <div class="card">
          <h3 style="margin-top:0;">🤖 Cấu hình AI Gemini</h3>
          <p style="font-size:13px;color:var(--text-muted);">API Key chỉ lưu cục bộ trên máy tính của bạn. Các tính năng từ vựng, ngữ pháp, 11 trò chơi vẫn chạy 100% Ngoại tuyến không cần API Key.</p>
          <input type="password" class="input" id="s-apikey" value="${esc(apiKey)}" placeholder="Nhập mã bắt đầu bằng AIzaSy..." />
          <div style="display:flex;gap:8px;margin-top:10px;">
            <button class="btn btn-primary" id="s-save-key">Lưu API Key 💾</button>
            <button class="btn btn-outline" id="s-del-key">Xóa Key ❌</button>
            <button class="btn btn-secondary" id="s-open-aistudio">Lấy Key miễn phí 🔗</button>
          </div>
        </div>

        <div class="card">
          <h3 style="margin-top:0;">🔊 Âm thanh &amp; Nhắc nhở ôn luyện</h3>
          <label style="display:flex;align-items:center;gap:10px;cursor:pointer;margin-bottom:14px;">
            <input type="checkbox" id="s-sound" ${soundOn ? 'checked' : ''} />
            <span><strong>Bật âm thanh chiến thắng &amp; hiệu ứng trò chơi</strong></span>
          </label>
          <button class="btn btn-sm btn-outline" id="s-test-sound">🎵 Nghe thử nhạc chiến thắng</button>
          <hr style="border:none;border-top:1px solid var(--border);margin:14px 0;"/>
          <label style="display:flex;align-items:center;gap:10px;cursor:pointer;margin-bottom:10px;">
            <input type="checkbox" id="s-rem-on" ${remEnabled ? 'checked' : ''} />
            <span><strong>Bật nhắc nhở hàng ngày (khi app đang mở)</strong></span>
          </label>
          <div style="display:flex;gap:8px;align-items:center;margin-bottom:8px;">
            <input type="time" class="input" id="s-rem-time" value="${esc(remTime)}" style="max-width:140px;" />
            <select class="select" id="s-rem-type">
              <option value="popup" ${remType === 'popup' ? 'selected' : ''}>💬 Popup biểu ngữ</option>
              <option value="sound" ${remType === 'sound' ? 'selected' : ''}>🔔 Popup kèm chuông báo</option>
            </select>
          </div>
          <input class="input" id="s-rem-msg" value="${esc(remMsg)}" placeholder="Lời nhắc ôn tập..." />
          <div style="display:flex;gap:8px;margin-top:10px;">
            <button class="btn btn-sm btn-primary" id="s-rem-save">Lưu nhắc nhở</button>
            <button class="btn btn-sm btn-outline" id="s-rem-test">🔔 Thử Popup ngay</button>
          </div>
        </div>

        <div class="card">
          <h3 style="margin-top:0;">🎨 Giao diện &amp; Tông màu</h3>
          <div class="chip-row">
            <button class="chip ${themeMode === 'light' ? 'active' : ''}" data-mode="light">☀️ Sáng</button>
            <button class="chip ${themeMode === 'dark' ? 'active' : ''}" data-mode="dark">🌙 Tối</button>
          </div>
          <div style="display:flex;flex-direction:column;gap:8px;">
            ${themes.map(t => `
              <button class="btn btn-sm ${selectedTheme === t.id ? 'btn-primary' : 'btn-outline'}" ${t.locked ? 'disabled' : ''} data-th="${t.id}" style="justify-content:flex-start;">
                <span style="width:14px;height:14px;border-radius:50%;background:${t.color};display:inline-block;"></span>
                <span style="flex:1;text-align:left;">${esc(t.name)}</span>
                <span>${t.locked ? '🔒 Mở khóa tại Cửa hàng' : (selectedTheme === t.id ? '✓ Đang dùng' : '')}</span>
              </button>
            `).join('')}
          </div>
        </div>

        <div class="card">
          <h3 style="margin-top:0;">📂 Nhập &amp; Xuất Từ vựng hàng loạt</h3>
          <p style="font-size:12px;color:var(--text-muted);margin-top:0;">Hỗ trợ đọc trực tiếp file <code>.txt</code>, <code>.csv</code>, <code>.xlsx</code>, <code>.docx</code>, <code>.json</code> hoặc dán danh sách từ vựng.</p>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
            <input type="file" id="s-import-file" accept=".txt,.csv,.xlsx,.docx,.xls,.doc,.json" style="display:none;" />
            <button class="btn btn-primary btn-sm" id="s-import-btn">📥 Chọn file Nhập từ vựng</button>
            <button class="btn btn-outline btn-sm" id="s-exp-xlsx">📊 Xuất Excel (.xls)</button>
            <button class="btn btn-outline btn-sm" id="s-exp-docx">📘 Xuất Word (.doc)</button>
            <button class="btn btn-outline btn-sm" id="s-exp-txt">📄 Xuất TXT</button>
            <button class="btn btn-outline btn-sm" id="s-exp-json">💾 Backup JSON</button>
          </div>
          <textarea class="textarea" id="s-paste-txt" placeholder="Hoặc dán văn bản dạng: word | (n) Danh từ | /IPA/ | nghĩa | ví dụ | dịch | chủ đề | cấp độ"></textarea>
          <div style="display:flex;justify-content:space-between;margin-top:8px;">
            <button class="btn btn-secondary btn-sm" id="s-paste-go">Nhập từ văn bản đã dán</button>
            <button class="btn btn-danger btn-sm" id="s-wipe-all">🗑️ Xóa toàn bộ kho từ</button>
          </div>
        </div>
      </div>
    `;

    container.querySelector('#s-save-key').onclick = () => {
      storage.set('gemini_api_key', container.querySelector('#s-apikey').value.trim());
      toast('✅ Đã lưu Gemini API Key!');
    };
    container.querySelector('#s-del-key').onclick = () => {
      storage.set('gemini_api_key', '');
      container.querySelector('#s-apikey').value = '';
      toast('Đã xóa API Key.');
    };
    container.querySelector('#s-open-aistudio').onclick = () => {
      if (window.electronAPI) window.electronAPI.openExternal('https://aistudio.google.com/');
      else window.open('https://aistudio.google.com/', '_blank');
    };
    container.querySelector('#s-sound').onchange = e => storage.set('game_sound_enabled', e.target.checked);
    container.querySelector('#s-test-sound').onclick = () => window.BQ_Audio.playVictorySound();

    container.querySelector('#s-rem-save').onclick = () => {
      storage.set('reminder_enabled', container.querySelector('#s-rem-on').checked);
      storage.set('reminder_time', container.querySelector('#s-rem-time').value || '20:00');
      storage.set('reminder_type', container.querySelector('#s-rem-type').value);
      storage.set('reminder_message', container.querySelector('#s-rem-msg').value.trim());
      toast('✅ Đã lưu lịch nhắc nhở!');
    };
    container.querySelector('#s-rem-test').onclick = () => ctx.showReminderPopup();

    container.querySelectorAll('[data-mode]').forEach(b => {
      b.onclick = () => { storage.set('theme_mode', b.dataset.mode); ctx.applyTheme(); renderSettings(ctx); };
    });
    container.querySelectorAll('[data-th]').forEach(b => {
      b.onclick = () => { storage.set('selected_theme', b.dataset.th); ctx.applyTheme(); renderSettings(ctx); };
    });

    const fInp = container.querySelector('#s-import-file');
    container.querySelector('#s-import-btn').onclick = () => fInp.click();
    fInp.onchange = async () => {
      const file = fInp.files[0];
      if (!file) return;
      try {
        const list = await fileIO.importFile(file);
        if (!list.length) return toast('Không tìm thấy từ vựng hợp lệ trong file.');
        const res = storage.importWordsWithOverwrite(list);
        toast(`✅ Nhập thành công: +${res.added} từ mới, cập nhật ${res.updated} từ!`);
      } catch (err) {
        toast('❌ Lỗi đọc file: ' + err.message);
      }
    };
    container.querySelector('#s-paste-go').onclick = () => {
      const list = fileIO.importFromText(container.querySelector('#s-paste-txt').value);
      if (!list.length) return toast('Không đọc được từ vựng từ văn bản.');
      const res = storage.importWordsWithOverwrite(list);
      toast(`✅ Đã nhập +${res.added} từ mới, cập nhật ${res.updated} từ!`);
    };
    container.querySelector('#s-exp-xlsx').onclick = () => fileIO.exportExcelXml(storage.getWords());
    container.querySelector('#s-exp-docx').onclick = () => fileIO.exportWordDoc(storage.getWords());
    container.querySelector('#s-exp-txt').onclick = () => fileIO.exportTxt(storage.getWords());
    container.querySelector('#s-exp-json').onclick = () => fileIO.exportJson(storage.getWords());
    container.querySelector('#s-wipe-all').onclick = () => {
      if (confirm('Bạn có chắc muốn xóa TOÀN BỘ kho từ vựng không?')) {
        storage.deleteAllWords();
        toast('🗑️ Đã xóa toàn bộ từ vựng.');
      }
    };
  }

  return {
    renderGrammar,
    renderGames,
    renderCommunication,
    renderChatAi,
    renderSettings
  };
})();
