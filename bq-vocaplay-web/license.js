// ============================================================================
// BQ VOCAPLAY — BẢN QUYỀN, DÙNG THỬ 30 NGÀY CHỐNG GỠ CÀI LẠI & KHÓA TÍNH NĂNG
// Đồng bộ 100% với bản Android (LicenseManager.kt, LicenseSettingsCard.kt)
// Khi hết 30 ngày chưa kích hoạt: chỉ cho phép menu Ngữ pháp, Chat AI & Cài đặt
// ============================================================================

window.BQ_LICENSE_DEFAULT_API_URL = "https://script.google.com/macros/s/AKfycbwTL9ukHIYXQ313hpHxwJLFqLw8E5nIHdZF0Ql2mUEAegxr1DnfimwneZHUD1shsH4s/exec";

const LicenseManager = {
  STORAGE_KEY: "bq_vocaplay_license_v1",
  DEVICE_TOKEN_KEY: "bq_vocaplay_device_token_v1",
  TRIAL_DAYS: 30,
  ALLOWED_EXPIRED_TABS: ["grammar", "ai", "settings"],
  PAYMENT_OWNER: "BUI HOANG THUAN",
  PAYMENT_ACCOUNT: "8856390841",
  PAYMENT_BANK: "BIDV - PGD Sông Công",

  isElectron() {
    return typeof navigator !== "undefined" && /electron/i.test(navigator.userAgent || "");
  },

  readCookie(name) {
    try {
      if (typeof document === "undefined" || !document.cookie) return "";
      const match = document.cookie.match(new RegExp("(?:^|; )" + name + "=([^;]*)"));
      return match ? decodeURIComponent(match[1]) : "";
    } catch (e) {
      return "";
    }
  },

  writeCookie(name, value) {
    try {
      if (typeof document === "undefined") return;
      document.cookie = `${name}=${encodeURIComponent(value)}; max-age=315360000; path=/; SameSite=Lax`;
    } catch (e) {}
  },

  getOrCreateDeviceToken() {
    try {
      let tok = localStorage.getItem(this.DEVICE_TOKEN_KEY) || this.readCookie(this.DEVICE_TOKEN_KEY);
      if (!tok) {
        tok = (typeof crypto !== "undefined" && crypto.randomUUID)
          ? crypto.randomUUID()
          : (Date.now().toString(36) + "-" + Math.random().toString(36).slice(2) + "-" + Math.random().toString(36).slice(2));
      }
      localStorage.setItem(this.DEVICE_TOKEN_KEY, tok);
      this.writeCookie(this.DEVICE_TOKEN_KEY, tok);
      return tok;
    } catch (e) {
      return "VOLATILE-SESSION-TOKEN";
    }
  },

  getHwidSync() {
    const st = this.loadStateRaw();
    if (st.hwid) return st.hwid;
    const prefix = this.isElectron() ? "WIN" : "WEB";
    const tok = this.getOrCreateDeviceToken();
    let h1 = 0x811c9dc5;
    let h2 = 0x9e3779b1;
    for (let i = 0; i < tok.length; i++) {
      const c = tok.charCodeAt(i);
      h1 = Math.imul(h1 ^ c, 0x01000193) >>> 0;
      h2 = Math.imul(h2 ^ (c + i * 17), 0x85ebca6b) >>> 0;
    }
    const hex = (h1.toString(16).padStart(8, "0") + h2.toString(16).padStart(8, "0")).toUpperCase().slice(0, 12);
    const hwid = `BQ-${prefix}-${hex.slice(0, 4)}-${hex.slice(4, 8)}-${hex.slice(8, 12)}`;
    st.hwid = hwid;
    this.saveState(st);
    return hwid;
  },

  fmtDate(ms) {
    const d = new Date(ms);
    const p = n => String(n).padStart(2, "0");
    return `${p(d.getDate())}/${p(d.getMonth() + 1)}/${d.getFullYear()} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
  },

  defaultState() {
    return {
      status: "trial",
      licenseKey: "",
      customerName: "",
      contact: "",
      days: 0,
      expiresAt: "",
      expiresAtMs: 0,
      activatedAt: "",
      lastCheckedAt: "",
      hwid: "",
      lastMessage: "",
      trialStartedAt: "",
      trialStartedAtMs: 0,
      trialExpiresAt: "",
      trialExpiresAtMs: 0,
      maxSeenNowMs: 0,
      trialSyncedWithServer: false,
      lastOnlineSyncMs: 0
    };
  },

  loadStateRaw() {
    try {
      const raw = localStorage.getItem(this.STORAGE_KEY);
      const base = this.defaultState();
      if (!raw) return base;
      return Object.assign(base, JSON.parse(raw) || {});
    } catch (e) {
      return this.defaultState();
    }
  },

  loadState() {
    const st = this.loadStateRaw();
    const now = Date.now();
    let dirty = false;
    if (now > (st.maxSeenNowMs || 0)) {
      st.maxSeenNowMs = now;
      dirty = true;
    }
    if (!st.trialExpiresAtMs || st.trialExpiresAtMs <= 0) {
      const exp = now + this.TRIAL_DAYS * 86400000;
      st.trialStartedAtMs = now;
      st.trialStartedAt = this.fmtDate(now);
      st.trialExpiresAtMs = exp;
      st.trialExpiresAt = this.fmtDate(exp);
      if (!st.status || st.status === "unactivated") st.status = "trial";
      dirty = true;
    }
    if (dirty) this.saveState(st);
    return st;
  },

  saveState(state) {
    try {
      localStorage.setItem(this.STORAGE_KEY, JSON.stringify(state));
    } catch (e) {}
  },

  getServerUrl() {
    return String(window.BQ_LICENSE_DEFAULT_API_URL || "").trim();
  },

  getEffectiveStatus(state) {
    const st = state || this.loadState();
    const now = Math.max(Date.now(), st.maxSeenNowMs || 0);
    if (st.status === "active") {
      return (st.expiresAtMs > 0 && now > st.expiresAtMs) ? "expired" : "active";
    }
    if (["blocked", "expired", "wrong_device", "trial_expired"].includes(st.status)) {
      return st.status;
    }
    if (st.trialExpiresAtMs > 0 && now > st.trialExpiresAtMs) {
      return "trial_expired";
    }
    return "trial";
  },

  getTrialDaysRemaining(state) {
    const st = state || this.loadState();
    if (this.getEffectiveStatus(st) !== "trial" || !st.trialExpiresAtMs) return 0;
    const now = Math.max(Date.now(), st.maxSeenNowMs || 0);
    const diff = st.trialExpiresAtMs - now;
    return diff > 0 ? Math.min(this.TRIAL_DAYS, Math.ceil(diff / 86400000)) : 0;
  },

  hasFullAccess(state) {
    const eff = this.getEffectiveStatus(state);
    return eff === "active" || eff === "trial";
  },

  isTabAllowed(tab) {
    return this.ALLOWED_EXPIRED_TABS.includes(tab) || this.hasFullAccess();
  },

  buildUrl(base, params) {
    const sep = base.includes("?") ? "&" : "?";
    const qs = Object.entries(params)
      .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(String(v ?? ""))}`)
      .join("&");
    return `${base}${sep}${qs}`;
  },

  async callApi(params) {
    const base = this.getServerUrl();
    if (!base.startsWith("https://")) {
      throw new Error("Không tìm thấy địa chỉ máy chủ bản quyền.");
    }
    const resp = await fetch(this.buildUrl(base, params), { method: "GET", redirect: "follow" });
    if (!resp.ok) throw new Error(`Lỗi máy chủ HTTP ${resp.status}`);
    const txt = (await resp.text()).trim();
    if (!txt.startsWith("{")) throw new Error("Máy chủ phản hồi dữ liệu không hợp lệ.");
    return JSON.parse(txt);
  },

  applyLicenseJson(json, fallbackKey) {
    const st = this.loadState();
    st.status = json.status || (json.ok ? "active" : "trial");
    st.licenseKey = String(json.key || fallbackKey || st.licenseKey || "").trim().toUpperCase();
    if (json.customerName !== undefined) st.customerName = String(json.customerName || "");
    if (json.contact !== undefined) st.contact = String(json.contact || "");
    if (json.days !== undefined) st.days = parseInt(json.days, 10) || 0;
    if (json.expiresAt !== undefined) st.expiresAt = String(json.expiresAt || "");
    if (json.expiresAtMs !== undefined) st.expiresAtMs = Number(json.expiresAtMs) || 0;
    if (json.activatedAt !== undefined) st.activatedAt = String(json.activatedAt || "");
    if (json.checkedAt !== undefined) st.lastCheckedAt = String(json.checkedAt || "");
    if (json.serverNowMs) st.maxSeenNowMs = Math.max(st.maxSeenNowMs || 0, Number(json.serverNowMs), Date.now());
    st.lastMessage = String(json.message || "");
    st.hwid = this.getHwidSync();
    this.saveState(st);
    return st;
  },

  applyTrialJson(json) {
    const st = this.loadState();
    const serverNow = Number(json.serverNowMs) || Date.now();
    const startMs = Number(json.trialStartedAtMs) || st.trialStartedAtMs || serverNow;
    const expMs = Number(json.trialExpiresAtMs) || st.trialExpiresAtMs || (serverNow + this.TRIAL_DAYS * 86400000);
    st.trialStartedAtMs = startMs;
    st.trialStartedAt = String(json.trialStartedAt || this.fmtDate(startMs));
    st.trialExpiresAtMs = expMs;
    st.trialExpiresAt = String(json.trialExpiresAt || this.fmtDate(expMs));
    st.maxSeenNowMs = Math.max(st.maxSeenNowMs || 0, serverNow, Date.now());
    st.trialSyncedWithServer = true;
    st.lastOnlineSyncMs = Date.now();
    if (st.status !== "active") {
      const expired = json.status === "trial_expired" || serverNow > expMs;
      st.status = expired ? "trial_expired" : "trial";
      st.lastMessage = String(json.message || "");
    }
    st.hwid = this.getHwidSync();
    this.saveState(st);
    return st;
  },

  async syncAccessOnline(force = false) {
    try {
      const st = this.loadState();
      if (!force && st.trialSyncedWithServer && (Date.now() - (st.lastOnlineSyncMs || 0)) < 5 * 60000) {
        return st;
      }
      if (st.licenseKey) {
        try {
          await this.checkOnline();
        } catch (e) {}
        const updated = this.loadState();
        updated.lastOnlineSyncMs = Date.now();
        this.saveState(updated);
        if (typeof App !== "undefined" && typeof App.render === "function") App.render();
        return updated;
      }
      const platform = this.isElectron() ? "Windows Desktop" : "Web Browser";
      const version = (typeof App !== "undefined" && App.state && App.state.appVersion) ? `v${App.state.appVersion}` : "v4.23.0";
      const json = await this.callApi({
        action: "trial",
        hwid: this.getHwidSync(),
        platform,
        version
      });
      if (json.status === "trial" || json.status === "trial_expired") {
        const res = this.applyTrialJson(json);
        if (typeof App !== "undefined" && typeof App.render === "function") App.render();
        return res;
      }
    } catch (e) {}
    return this.loadState();
  },

  async activateOnline(rawKey, customerName = "", contact = "") {
    const key = String(rawKey || "").trim().toUpperCase();
    if (key.length < 4) throw new Error("Vui lòng nhập mã key bản quyền hợp lệ.");
    const hwid = this.getHwidSync();
    const platform = this.isElectron() ? "Windows Desktop" : "Web Browser";
    const version = (typeof App !== "undefined" && App.state && App.state.appVersion) ? `v${App.state.appVersion}` : "v4.23.0";
    const json = await this.callApi({
      action: "activate",
      key,
      hwid,
      customer: String(customerName || "").trim(),
      contact: String(contact || "").trim(),
      platform,
      version
    });
    if (json.ok) return this.applyLicenseJson(json, key);
    if (["blocked", "expired", "wrong_device"].includes(json.status)) this.applyLicenseJson(json, key);
    throw new Error(json.message || "Kích hoạt thất bại.");
  },

  async checkOnline() {
    const cur = this.loadState();
    if (!cur.licenseKey) {
      await this.syncAccessOnline(true);
      const refreshed = this.loadState();
      if (this.hasFullAccess(refreshed)) return refreshed;
      throw new Error("Đã hết 30 ngày dùng thử. Vui lòng nhập mã key để mở khóa!");
    }
    const platform = this.isElectron() ? "Windows Desktop" : "Web Browser";
    const version = (typeof App !== "undefined" && App.state && App.state.appVersion) ? `v${App.state.appVersion}` : "v4.23.0";
    const json = await this.callApi({
      action: "check",
      key: cur.licenseKey,
      hwid: this.getHwidSync(),
      platform,
      version
    });
    const st = this.applyLicenseJson(json, cur.licenseKey);
    if (!json.ok) throw new Error(json.message || "Bản quyền không hợp lệ.");
    return st;
  },

  deactivateLocal() {
    const cur = this.loadState();
    const hwid = this.getHwidSync();
    const fresh = this.defaultState();
    fresh.hwid = hwid;
    fresh.trialStartedAt = cur.trialStartedAt;
    fresh.trialStartedAtMs = cur.trialStartedAtMs;
    fresh.trialExpiresAt = cur.trialExpiresAt;
    fresh.trialExpiresAtMs = cur.trialExpiresAtMs;
    fresh.maxSeenNowMs = Math.max(cur.maxSeenNowMs || 0, Date.now());
    fresh.trialSyncedWithServer = cur.trialSyncedWithServer;
    fresh.status = (fresh.trialExpiresAtMs > 0 && fresh.maxSeenNowMs > fresh.trialExpiresAtMs) ? "trial_expired" : "trial";
    this.saveState(fresh);
  }
};

// ============================================================================
// EXTEND APP WITH LOCKOUT VIEW & LICENSE SETTINGS CARD
// ============================================================================
if (typeof App !== "undefined") {
  Object.assign(App, {
    _licenseUi: {
      busy: false,
      feedback: "",
      feedbackError: false
    },

    renderTrialExpiredLockView() {
      const st = LicenseManager.loadState();
      const eff = LicenseManager.getEffectiveStatus(st);
      const isTrialOver = eff === "trial_expired";
      const title = isTrialOver ? "🔒 Đã hết 30 ngày dùng thử" : "🔒 Tính năng đang bị khóa bản quyền";
      const desc = isTrialOver
        ? `Thiết bị này đã sử dụng hết 30 ngày dùng thử miễn phí${st.trialExpiresAt ? ` (hết hạn: ${this.escapeHtml(st.trialExpiresAt)})` : ""}. Khi chưa kích hoạt bản quyền, ứng dụng chỉ cho phép dùng <strong>Ngữ pháp</strong> và <strong>Chat AI</strong>.`
        : "Bản quyền trên thiết bị này hiện không còn hiệu lực. Bạn vẫn có thể sử dụng <strong>Ngữ pháp</strong> và <strong>Chat AI</strong>.";

      return `
        <div class="container-max" style="display:flex;justify-content:center;align-items:center;min-height:70vh;">
          <div class="card" style="max-width:540px;width:100%;text-align:center;padding:30px 24px;border:2px solid rgba(211,47,47,0.35);">
            <div style="font-size:52px;margin-bottom:8px;">🔒</div>
            <h2 style="font-size:21px;font-weight:900;color:#B71C1C;margin-bottom:8px;">${title}</h2>
            <p style="font-size:13.5px;color:var(--on-surface-variant);line-height:1.6;margin-bottom:18px;">${desc}</p>
            <div style="display:flex;flex-direction:column;gap:10px;">
              <button class="btn btn-primary btn-lg" onclick="App.switchTab('settings')">🔑 Kích hoạt bản quyền (Mở Cài đặt)</button>
              <div class="grid-2" style="gap:10px;">
                <button class="btn btn-tonal" onclick="App.switchTab('grammar')">📝 Mở Ngữ pháp</button>
                <button class="btn btn-tonal" onclick="App.switchTab('ai')">🤖 Mở Chat AI</button>
              </div>
            </div>
          </div>
        </div>
      `;
    },

    updateNavLockBadges() {
      const unlocked = LicenseManager.hasFullAccess();
      document.querySelectorAll(".nav-item").forEach(btn => {
        const tab = btn.getAttribute("data-tab");
        const locked = !unlocked && !LicenseManager.ALLOWED_EXPIRED_TABS.includes(tab);
        btn.style.opacity = locked ? "0.62" : "1";
        let badge = btn.querySelector(".nav-lock-badge");
        if (locked) {
          if (!badge) {
            badge = document.createElement("span");
            badge.className = "nav-lock-badge";
            badge.style.marginLeft = "auto";
            badge.style.fontSize = "12px";
            badge.textContent = "🔒";
            btn.appendChild(badge);
          }
        } else if (badge) {
          badge.remove();
        }
      });
    },

    renderLicenseSettingsCard() {
      const st = LicenseManager.loadState();
      const hwid = LicenseManager.getHwidSync();
      const effective = LicenseManager.getEffectiveStatus(st);
      const trialDaysLeft = LicenseManager.getTrialDaysRemaining(st);
      const ui = this._licenseUi;

      const badges = {
        active: { label: "✅ Đã kích hoạt", bg: "#E8F5E9", fg: "#1B5E20" },
        trial: { label: `🎁 Dùng thử (${trialDaysLeft} ngày)`, bg: "#E3F2FD", fg: "#0D47A1" },
        trial_expired: { label: "🔒 Hết 30 ngày dùng thử", bg: "#FFEBEE", fg: "#B71C1C" },
        expired: { label: "⏰ Đã hết hạn", bg: "#FFF3E0", fg: "#E65100" },
        blocked: { label: "⛔ Bị khóa", bg: "#FFEBEE", fg: "#B71C1C" },
        wrong_device: { label: "⚠️ Sai thiết bị", bg: "#FFF8E1", fg: "#E65100" }
      };
      const badge = badges[effective] || badges.trial;
      const planText = st.days === 0 ? "Vĩnh viễn" : `${st.days} ngày`;
      const transferNote = `BQVP ${hwid}`;
      const escHwid = JSON.stringify(hwid).replace(/"/g, "&quot;");
      const escBank = JSON.stringify(LicenseManager.PAYMENT_BANK).replace(/"/g, "&quot;");
      const escAcc = JSON.stringify(LicenseManager.PAYMENT_ACCOUNT).replace(/"/g, "&quot;");
      const escNote = JSON.stringify(transferNote).replace(/"/g, "&quot;");

      return `
        <div class="card" style="border:1.5px solid ${LicenseManager.hasFullAccess(st) ? "rgba(21,101,192,0.35)" : "rgba(183,28,28,0.45)"};">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:10px;">
            <div>
              <h3 style="font-size:16px;font-weight:900;color:var(--primary);">🔐 Thông Tin & Kích Hoạt Bản Quyền</h3>
              <div style="font-size:12px;color:var(--on-surface-variant);">Dùng thử 30 ngày miễn phí • Hết hạn chỉ mở Ngữ pháp & Chat AI</div>
            </div>
            <span class="badge" style="background:${badge.bg};color:${badge.fg};font-weight:800;padding:5px 10px;">
              ${badge.label}
            </span>
          </div>

          <div style="padding:12px 14px;border-radius:12px;background:var(--surface-variant);border:1px solid var(--outline-variant);margin-bottom:12px;font-size:13px;line-height:1.6;">
            <div>• Ứng dụng: <strong>BQ VocaPlay</strong> (${LicenseManager.isElectron() ? "Windows Desktop" : "Web Edition"})</div>
            <div>• Tác giả / Chủ bản quyền: <strong>${this.escapeHtml(LicenseManager.PAYMENT_OWNER)}</strong></div>
            <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-top:4px;">
              <div>
                <span style="font-size:11.5px;color:var(--on-surface-variant);">Mã máy của bạn (HWID): </span>
                <code style="font-weight:900;color:var(--primary);font-size:13px;">${this.escapeHtml(hwid)}</code>
              </div>
              <button class="btn btn-sm btn-tonal" onclick="App.copyLicenseText('mã máy (HWID)', ${escHwid})">📋 Sao chép mã máy</button>
            </div>
            ${!st.licenseKey && st.trialExpiresAt ? `
              <hr style="border:none;border-top:1px solid var(--outline-variant);margin:8px 0;" />
              <div>• Thời hạn dùng thử: <strong style="color:${badge.fg};">${effective === "trial" ? `Còn ${trialDaysLeft}/30 ngày (đến ${this.escapeHtml(st.trialExpiresAt)})` : `Đã hết hạn ngày ${this.escapeHtml(st.trialExpiresAt)}`}</strong></div>
              ${st.trialStartedAt ? `<div style="font-size:12px;color:var(--on-surface-variant);">• Bắt đầu dùng thử: ${this.escapeHtml(st.trialStartedAt)}</div>` : ""}
              <div style="font-size:11.5px;color:var(--on-surface-variant);">• Khi hết 30 ngày chưa kích hoạt: chỉ sử dụng được <strong>Ngữ pháp</strong> và <strong>Chat AI</strong>.</div>
            ` : ""}
            ${st.licenseKey ? `
              <hr style="border:none;border-top:1px solid var(--outline-variant);margin:8px 0;" />
              <div>• Mã Key: <code><strong>${this.escapeHtml(st.licenseKey)}</strong></code></div>
              ${st.customerName ? `<div>• Khách hàng: ${this.escapeHtml(st.customerName)}</div>` : ""}
              ${st.contact ? `<div>• SĐT / Email: ${this.escapeHtml(st.contact)}</div>` : ""}
              <div>• Gói bản quyền: <strong>${planText}</strong></div>
              ${st.expiresAt ? `<div>• Ngày hết hạn: <strong style="color:${badge.fg};">${this.escapeHtml(st.expiresAt)}</strong></div>` : ""}
              ${st.activatedAt ? `<div style="font-size:12px;color:var(--on-surface-variant);">• Ngày kích hoạt: ${this.escapeHtml(st.activatedAt)}</div>` : ""}
              ${st.lastCheckedAt ? `<div style="font-size:12px;color:var(--on-surface-variant);">• Lần cuối kiểm tra: ${this.escapeHtml(st.lastCheckedAt)}</div>` : ""}
            ` : ""}
          </div>

          <div style="display:flex;flex-direction:column;gap:8px;margin-bottom:10px;">
            <div>
              <label class="field-label">Mã Key bản quyền</label>
              <input id="lic-key-input" class="input" style="font-family:monospace;font-weight:700;text-transform:uppercase;"
                placeholder="VD: BQVP-ABCD-EFGH-IJKL" value="${this.escapeHtml(st.licenseKey)}" />
            </div>
            <div class="grid-2" style="gap:10px;">
              <div>
                <label class="field-label">Tên khách hàng</label>
                <input id="lic-name-input" class="input" placeholder="Nhập họ tên (tùy chọn)" value="${this.escapeHtml(st.customerName)}" />
              </div>
              <div>
                <label class="field-label">SĐT / Email</label>
                <input id="lic-contact-input" class="input" placeholder="Nhập SĐT hoặc email" value="${this.escapeHtml(st.contact)}" />
              </div>
            </div>
          </div>

          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
            <button class="btn btn-primary btn-sm" style="flex:1.4;min-width:160px;" ${ui.busy ? "disabled" : ""}
              onclick="App.activateLicenseFromUI()">
              ${ui.busy ? "⏳ Đang xử lý..." : "🔑 Kích Hoạt Bản Quyền"}
            </button>
            <button class="btn btn-tonal btn-sm" style="flex:1;min-width:120px;" ${ui.busy ? "disabled" : ""}
              onclick="App.verifyLicenseFromUI()">🔄 Kiểm Tra Lại</button>
            ${st.licenseKey ? `<button class="btn btn-danger btn-sm" onclick="App.deactivateLicenseFromUI()">🗑️ Gỡ Key Khỏi Máy</button>` : ""}
          </div>

          ${ui.feedback ? `
            <div style="padding:10px 12px;border-radius:10px;margin-bottom:12px;font-size:12.5px;font-weight:700;
              background:${ui.feedbackError ? "#FFEBEE" : "#E8F5E9"};color:${ui.feedbackError ? "#B71C1C" : "#1B5E20"};">
              ${this.escapeHtml(ui.feedback)}
            </div>
          ` : ""}

          <!-- Always-Visible VietQR Payment Card -->
          <div style="border:1.5px solid rgba(21,101,192,0.28);border-radius:14px;padding:14px;background:var(--surface);text-align:center;">
            <div style="font-weight:900;font-size:14.5px;color:var(--primary);margin-bottom:2px;">💳 Thanh toán & Nhận key bản quyền</div>
            <div style="font-size:12px;color:var(--on-surface-variant);margin-bottom:10px;">
              Quét mã VietQR hoặc sao chép thông tin chuyển khoản bên dưới:
            </div>
            <img src="assets/license_qr_bidv.jpg" alt="Mã VietQR BIDV"
              style="max-width:250px;width:100%;border-radius:14px;background:#fff;padding:6px;border:1px solid var(--outline-variant);margin-bottom:10px;" />
            <div style="font-weight:900;font-size:14px;margin-bottom:10px;">Chủ tài khoản: ${this.escapeHtml(LicenseManager.PAYMENT_OWNER)}</div>

            <div style="display:flex;flex-direction:column;gap:8px;text-align:left;max-width:460px;margin:0 auto;">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;padding:9px 12px;border-radius:10px;background:var(--surface-variant);">
                <div>
                  <div style="font-size:11px;color:var(--on-surface-variant);">Ngân hàng:</div>
                  <div style="font-weight:800;font-size:13px;">${this.escapeHtml(LicenseManager.PAYMENT_BANK)}</div>
                </div>
                <button class="btn btn-sm btn-tonal" onclick="App.copyLicenseText('tên ngân hàng', ${escBank})">📋 Sao chép NH</button>
              </div>

              <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;padding:9px 12px;border-radius:10px;background:var(--surface-variant);">
                <div>
                  <div style="font-size:11px;color:var(--on-surface-variant);">Số tài khoản:</div>
                  <div style="font-weight:900;font-size:14.5px;font-family:monospace;color:var(--primary);">${this.escapeHtml(LicenseManager.PAYMENT_ACCOUNT)}</div>
                </div>
                <button class="btn btn-sm btn-tonal" onclick="App.copyLicenseText('số tài khoản', ${escAcc})">📋 Sao chép STK</button>
              </div>

              <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;padding:9px 12px;border-radius:10px;background:var(--surface-variant);">
                <div>
                  <div style="font-size:11px;color:var(--on-surface-variant);">Nội dung chuyển khoản gợi ý:</div>
                  <code style="font-weight:800;font-size:12.5px;">${this.escapeHtml(transferNote)}</code>
                </div>
                <button class="btn btn-sm btn-outline" onclick="App.copyLicenseText('nội dung chuyển khoản', ${escNote})">📋 Chép ND</button>
              </div>
            </div>
          </div>
        </div>
      `;
    },

    copyLicenseText(label, text) {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(() => this.toast(`📋 Đã sao chép ${label}!`)).catch(() => {});
      } else {
        this.toast(`📋 ${label}: ${text}`);
      }
    },

    async activateLicenseFromUI() {
      const key = (document.getElementById("lic-key-input")?.value || "").trim().toUpperCase();
      const name = (document.getElementById("lic-name-input")?.value || "").trim();
      const contact = (document.getElementById("lic-contact-input")?.value || "").trim();
      this._licenseUi.busy = true;
      this._licenseUi.feedback = "";
      this.render();
      try {
        const st = await LicenseManager.activateOnline(key, name, contact);
        this._licenseUi.feedback = "✅ " + (st.lastMessage || "Kích hoạt bản quyền thành công!");
        this._licenseUi.feedbackError = false;
        this.toast("✅ Kích hoạt bản quyền thành công!");
      } catch (err) {
        this._licenseUi.feedback = "❌ " + (err.message || err);
        this._licenseUi.feedbackError = true;
      } finally {
        this._licenseUi.busy = false;
        this.render();
      }
    },

    async verifyLicenseFromUI() {
      this._licenseUi.busy = true;
      this._licenseUi.feedback = "";
      this.render();
      try {
        const st = await LicenseManager.checkOnline();
        this._licenseUi.feedback = "✅ " + (st.lastMessage || "Trạng thái hợp lệ!");
        this._licenseUi.feedbackError = false;
      } catch (err) {
        this._licenseUi.feedback = "⚠️ " + (err.message || err);
        this._licenseUi.feedbackError = true;
      } finally {
        this._licenseUi.busy = false;
        this.render();
      }
    },

    deactivateLicenseFromUI() {
      if (!confirm("Gỡ key khỏi thiết bị này?\n\nLưu ý: thao tác này không đặt lại 30 ngày dùng thử. Muốn chuyển key sang máy khác, vui lòng liên hệ tác giả để Reset mã máy (HWID).")) return;
      LicenseManager.deactivateLocal();
      this._licenseUi.feedback = "ℹ️ Đã gỡ mã key khỏi thiết bị này.";
      this._licenseUi.feedbackError = false;
      this.render();
    }
  });
}
