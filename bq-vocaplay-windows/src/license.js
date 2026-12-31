// ============================================================================
// BQ VOCAPLAY — THÔNG TIN BẢN QUYỀN & KÍCH HOẠT QUA GOOGLE SHEET (APPS SCRIPT)
// Đồng bộ 100% với bản Android (LicenseManager.kt, LicenseSettingsCard.kt)
// và Google Sheet "QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY" (google-apps-script/Code.gs)
// ============================================================================

window.BQ_LICENSE_DEFAULT_API_URL = "https://script.google.com/macros/s/AKfycbwTL9ukHIYXQ313hpHxwJLFqLw8E5nIHdZF0Ql2mUEAegxr1DnfimwneZHUD1shsH4s/exec";

const LicenseManager = {
  STORAGE_KEY: "bq_vocaplay_license_v1",
  DEVICE_TOKEN_KEY: "bq_vocaplay_device_token_v1",
  SHEET_NAME: "QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY",
  PAYMENT_OWNER: "BUI HOANG THUAN",
  PAYMENT_ACCOUNT: "8856390841",
  PAYMENT_BANK: "BIDV - PGD Sông Công",

  isElectron() {
    return typeof navigator !== "undefined" && /electron/i.test(navigator.userAgent || "");
  },

  async hashHex(input) {
    try {
      if (typeof crypto !== "undefined" && crypto.subtle && typeof TextEncoder !== "undefined") {
        const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(input));
        return Array.from(new Uint8Array(buf)).map(b => b.toString(16).padStart(2, "0")).join("").toUpperCase();
      }
    } catch (e) {}
    // Simple deterministic fallback hash (32-bit FNV-1a expanded)
    let h1 = 0x811c9dc5;
    let h2 = 0x01000193;
    for (let i = 0; i < input.length; i++) {
      const c = input.charCodeAt(i);
      h1 = Math.imul(h1 ^ c, 0x01000193) >>> 0;
      h2 = Math.imul(h2 ^ (c + i), 0x85ebca6b) >>> 0;
    }
    return (h1.toString(16).padStart(8, "0") + h2.toString(16).padStart(8, "0")).toUpperCase();
  },

  getOrCreateDeviceToken() {
    try {
      let tok = localStorage.getItem(this.DEVICE_TOKEN_KEY);
      if (!tok) {
        tok = (typeof crypto !== "undefined" && crypto.randomUUID)
          ? crypto.randomUUID()
          : (Date.now().toString(36) + "-" + Math.random().toString(36).slice(2) + "-" + Math.random().toString(36).slice(2));
        localStorage.setItem(this.DEVICE_TOKEN_KEY, tok);
      }
      return tok;
    } catch (e) {
      return "VOLATILE-SESSION-TOKEN";
    }
  },

  getHwidSync() {
    const cached = this.loadState().hwid;
    if (cached) return cached;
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
    const st = this.loadState();
    st.hwid = hwid;
    this.saveState(st);
    return hwid;
  },

  defaultState() {
    return {
      status: "unactivated",
      licenseKey: "",
      customerName: "",
      contact: "",
      days: 0,
      expiresAt: "",
      expiresAtMs: 0,
      activatedAt: "",
      lastCheckedAt: "",
      hwid: "",
      serverUrl: (window.BQ_LICENSE_DEFAULT_API_URL || "").trim(),
      lastMessage: ""
    };
  },

  loadState() {
    try {
      const raw = localStorage.getItem(this.STORAGE_KEY);
      const base = this.defaultState();
      if (!raw) return base;
      const parsed = JSON.parse(raw);
      return Object.assign(base, parsed || {});
    } catch (e) {
      return this.defaultState();
    }
  },

  saveState(state) {
    try {
      localStorage.setItem(this.STORAGE_KEY, JSON.stringify(state));
    } catch (e) {}
  },

  getServerUrl() {
    const st = this.loadState();
    const u = String(st.serverUrl || "").trim();
    return u || String(window.BQ_LICENSE_DEFAULT_API_URL || "").trim();
  },

  saveServerUrl(url) {
    const st = this.loadState();
    st.serverUrl = String(url || "").trim();
    this.saveState(st);
  },

  getEffectiveStatus(state) {
    const st = state || this.loadState();
    if (st.status === "active" && st.expiresAtMs > 0 && Date.now() > st.expiresAtMs) {
      return "expired";
    }
    return st.status || "unactivated";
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
      throw new Error("Chưa cấu hình URL Google Apps Script. Hãy mở mục 'Cấu hình máy chủ Google Sheet' và dán link Web App (/exec).");
    }
    const url = this.buildUrl(base, params);
    const resp = await fetch(url, { method: "GET", redirect: "follow" });
    if (!resp.ok) {
      throw new Error(`Lỗi máy chủ HTTP ${resp.status}`);
    }
    const txt = (await resp.text()).trim();
    if (!txt.startsWith("{")) {
      throw new Error("Phản hồi không phải JSON. Kiểm tra quyền Web App ('Bất kỳ ai') và URL kết thúc bằng '/exec'.");
    }
    return JSON.parse(txt);
  },

  applyResponse(json, fallbackKey) {
    const st = this.loadState();
    st.status = json.status || (json.ok ? "active" : "unactivated");
    st.licenseKey = String(json.key || fallbackKey || st.licenseKey || "").trim().toUpperCase();
    if (json.customerName !== undefined) st.customerName = String(json.customerName || "");
    if (json.contact !== undefined) st.contact = String(json.contact || "");
    if (json.days !== undefined) st.days = parseInt(json.days, 10) || 0;
    if (json.expiresAt !== undefined) st.expiresAt = String(json.expiresAt || "");
    if (json.expiresAtMs !== undefined) st.expiresAtMs = Number(json.expiresAtMs) || 0;
    if (json.activatedAt !== undefined) st.activatedAt = String(json.activatedAt || "");
    if (json.checkedAt !== undefined) st.lastCheckedAt = String(json.checkedAt || "");
    st.lastMessage = String(json.message || "");
    st.hwid = this.getHwidSync();
    this.saveState(st);
    return st;
  },

  async pingServer() {
    const json = await this.callApi({ action: "ping" });
    if (!json.ok) throw new Error(json.message || "Không thể kết nối máy chủ bản quyền.");
    return json.sheetName ? `${json.message} (Trang tính: ${json.sheetName})` : (json.message || "Kết nối thành công!");
  },

  async activateOnline(rawKey, customerName = "", contact = "") {
    const key = String(rawKey || "").trim().toUpperCase();
    if (key.length < 4) throw new Error("Vui lòng nhập mã key bản quyền hợp lệ.");
    const hwid = this.getHwidSync();
    const platform = this.isElectron() ? "Windows Desktop" : "Web Browser";
    const version = (typeof App !== "undefined" && App.state && App.state.appVersion) ? `v${App.state.appVersion}` : "v4.21.0";
    const json = await this.callApi({
      action: "activate",
      key,
      hwid,
      customer: String(customerName || "").trim(),
      contact: String(contact || "").trim(),
      platform,
      version
    });
    if (json.ok) {
      return this.applyResponse(json, key);
    }
    if (["blocked", "expired", "wrong_device"].includes(json.status)) {
      this.applyResponse(json, key);
    }
    throw new Error(json.message || "Kích hoạt thất bại.");
  },

  async checkOnline() {
    const cur = this.loadState();
    if (!cur.licenseKey) throw new Error("Chưa có mã key nào được kích hoạt trên thiết bị này.");
    const platform = this.isElectron() ? "Windows Desktop" : "Web Browser";
    const version = (typeof App !== "undefined" && App.state && App.state.appVersion) ? `v${App.state.appVersion}` : "v4.21.0";
    const json = await this.callApi({
      action: "check",
      key: cur.licenseKey,
      hwid: this.getHwidSync(),
      platform,
      version
    });
    const st = this.applyResponse(json, cur.licenseKey);
    if (!json.ok) throw new Error(json.message || "Bản quyền không hợp lệ.");
    return st;
  },

  deactivateLocal() {
    const serverUrl = this.getServerUrl();
    const hwid = this.getHwidSync();
    const fresh = this.defaultState();
    fresh.serverUrl = serverUrl;
    fresh.hwid = hwid;
    this.saveState(fresh);
  }
};

// ============================================================================
// EXTEND APP WITH LICENSE SETTINGS CARD
// ============================================================================
if (typeof App !== "undefined") {
  Object.assign(App, {
    _licenseUi: {
      showQr: false,
      showServerConfig: null,
      busy: false,
      feedback: "",
      feedbackError: false
    },

    renderLicenseSettingsCard() {
      const st = LicenseManager.loadState();
      const hwid = LicenseManager.getHwidSync();
      const effective = LicenseManager.getEffectiveStatus(st);
      const ui = this._licenseUi;
      if (ui.showServerConfig === null) {
        ui.showServerConfig = !LicenseManager.getServerUrl();
      }

      const badges = {
        active: { label: "✅ Đã kích hoạt", bg: "#E8F5E9", fg: "#1B5E20" },
        expired: { label: "⏰ Đã hết hạn", bg: "#FFF3E0", fg: "#E65100" },
        blocked: { label: "⛔ Bị khóa", bg: "#FFEBEE", fg: "#B71C1C" },
        wrong_device: { label: "⚠️ Sai thiết bị", bg: "#FFF8E1", fg: "#E65100" },
        unactivated: { label: "Chưa kích hoạt", bg: "var(--secondary-container)", fg: "var(--on-secondary-container)" }
      };
      const badge = badges[effective] || badges.unactivated;
      const planText = st.days === 0 ? "Vĩnh viễn" : `${st.days} ngày`;
      const transferNote = `BQVP ${hwid}`;
      const escHwid = JSON.stringify(hwid).replace(/"/g, "&quot;");
      const escAcc = JSON.stringify(LicenseManager.PAYMENT_ACCOUNT).replace(/"/g, "&quot;");
      const escNote = JSON.stringify(transferNote).replace(/"/g, "&quot;");

      return `
        <div class="card" style="border:1.5px solid rgba(21,101,192,0.35);">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:10px;">
            <div>
              <h3 style="font-size:16px;font-weight:900;color:var(--primary);">🔐 Thông Tin Bản Quyền & Kích Hoạt</h3>
              <div style="font-size:12px;color:var(--on-surface-variant);">Quản lý key qua Google Sheet • Gắn theo mã máy (HWID)</div>
            </div>
            <span class="badge" style="background:${badge.bg};color:${badge.fg};font-weight:800;padding:5px 10px;">
              ${badge.label}
            </span>
          </div>

          <div style="padding:12px 14px;border-radius:12px;background:var(--surface-variant);border:1px solid var(--outline-variant);margin-bottom:12px;font-size:13px;line-height:1.6;">
            <div>• Ứng dụng: <strong>BQ VocaPlay</strong> (${LicenseManager.isElectron() ? "Windows Desktop" : "Web Edition"})</div>
            <div>• Tác giả / Chủ tài khoản: <strong>${this.escapeHtml(LicenseManager.PAYMENT_OWNER)}</strong></div>
            <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-top:4px;">
              <div>
                <span style="font-size:11.5px;color:var(--on-surface-variant);">Mã máy của bạn (HWID): </span>
                <code style="font-weight:900;color:var(--primary);font-size:13px;">${this.escapeHtml(hwid)}</code>
              </div>
              <button class="btn btn-sm btn-tonal" onclick="App.copyLicenseText('mã máy (HWID)', ${escHwid})">📋 Sao chép mã máy</button>
            </div>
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
            ${st.licenseKey ? `
              <button class="btn btn-tonal btn-sm" style="flex:1;min-width:120px;" ${ui.busy ? "disabled" : ""}
                onclick="App.verifyLicenseFromUI()">🔄 Kiểm Tra Lại</button>
              <button class="btn btn-danger btn-sm" onclick="App.deactivateLicenseFromUI()">🗑️ Gỡ Key Khỏi Máy</button>
            ` : ""}
          </div>

          ${ui.feedback ? `
            <div style="padding:10px 12px;border-radius:10px;margin-bottom:10px;font-size:12.5px;font-weight:700;
              background:${ui.feedbackError ? "#FFEBEE" : "#E8F5E9"};color:${ui.feedbackError ? "#B71C1C" : "#1B5E20"};">
              ${this.escapeHtml(ui.feedback)}
            </div>
          ` : ""}

          <!-- VietQR Payment Card -->
          <div style="border:1px solid var(--outline-variant);border-radius:12px;margin-bottom:10px;overflow:hidden;">
            <button style="width:100%;display:flex;justify-content:space-between;align-items:center;padding:11px 14px;background:var(--surface);border:none;cursor:pointer;font-weight:800;font-size:13.5px;color:var(--on-surface);"
              onclick="App._licenseUi.showQr=!App._licenseUi.showQr; App.render();">
              <span>💳 Thanh toán & Nhận key (VietQR BIDV)</span>
              <span style="color:var(--primary);font-size:12px;">${ui.showQr ? "▲ Ẩn" : "▼ Xem mã QR"}</span>
            </button>
            ${ui.showQr ? `
              <div style="padding:12px 14px;text-align:center;border-top:1px solid var(--outline-variant);background:var(--surface);">
                <img src="assets/license_qr_bidv.jpg" alt="Mã VietQR BIDV" style="max-width:260px;width:100%;border-radius:14px;background:#fff;padding:6px;border:1px solid var(--outline-variant);" />
                <div style="font-weight:900;font-size:15px;margin-top:8px;">${this.escapeHtml(LicenseManager.PAYMENT_OWNER)}</div>
                <div style="font-size:13px;font-weight:700;">STK: ${this.escapeHtml(LicenseManager.PAYMENT_ACCOUNT)} • ${this.escapeHtml(LicenseManager.PAYMENT_BANK)}</div>
                <div style="font-size:12px;color:var(--on-surface-variant);margin:4px 0 10px;">Nội dung CK gợi ý: <code>${this.escapeHtml(transferNote)}</code></div>
                <div style="display:flex;justify-content:center;gap:8px;flex-wrap:wrap;">
                  <button class="btn btn-sm btn-tonal" onclick="App.copyLicenseText('số tài khoản BIDV', ${escAcc})">📋 Sao chép STK</button>
                  <button class="btn btn-sm btn-outline" onclick="App.copyLicenseText('nội dung chuyển khoản', ${escNote})">📋 Chép nội dung CK</button>
                </div>
              </div>
            ` : ""}
          </div>

          <!-- Google Apps Script URL Config -->
          <div style="border:1px solid var(--outline-variant);border-radius:12px;overflow:hidden;">
            <button style="width:100%;display:flex;justify-content:space-between;align-items:center;padding:11px 14px;background:var(--surface);border:none;cursor:pointer;font-weight:800;font-size:13.5px;color:var(--on-surface);"
              onclick="App._licenseUi.showServerConfig=!App._licenseUi.showServerConfig; App.render();">
              <span>⚙️ Cấu hình máy chủ Google Sheet</span>
              <span style="color:var(--primary);font-size:12px;">${ui.showServerConfig ? "▲ Ẩn" : "▼ Mở"}</span>
            </button>
            ${ui.showServerConfig ? `
              <div style="padding:12px 14px;border-top:1px solid var(--outline-variant);background:var(--surface);display:flex;flex-direction:column;gap:8px;">
                <div style="font-size:12px;color:var(--on-surface-variant);">
                  Dán URL Web App (đuôi <code>/exec</code>) đã triển khai từ Google Sheet <strong>"${this.escapeHtml(LicenseManager.SHEET_NAME)}"</strong>:
                </div>
                <input id="lic-server-url-input" class="input" placeholder="https://script.google.com/macros/s/.../exec"
                  value="${this.escapeHtml(LicenseManager.getServerUrl())}" />
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                  <button class="btn btn-primary btn-sm" style="flex:1;" onclick="App.saveLicenseServerUrl()">💾 Lưu URL</button>
                  <button class="btn btn-tonal btn-sm" style="flex:1;" onclick="App.pingLicenseServer()">📡 Kiểm tra kết nối</button>
                </div>
              </div>
            ` : ""}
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

    saveLicenseServerUrl() {
      const url = (document.getElementById("lic-server-url-input")?.value || "").trim();
      LicenseManager.saveServerUrl(url);
      this._licenseUi.feedback = url ? "✅ Đã lưu URL máy chủ Google Sheet!" : "ℹ️ Đã xóa URL máy chủ.";
      this._licenseUi.feedbackError = false;
      this.render();
    },

    async pingLicenseServer() {
      const url = (document.getElementById("lic-server-url-input")?.value || "").trim();
      if (url) LicenseManager.saveServerUrl(url);
      this._licenseUi.busy = true;
      this._licenseUi.feedback = "";
      this.render();
      try {
        const msg = await LicenseManager.pingServer();
        this._licenseUi.feedback = "✅ " + msg;
        this._licenseUi.feedbackError = false;
      } catch (err) {
        this._licenseUi.feedback = "❌ " + (err.message || err);
        this._licenseUi.feedbackError = true;
      } finally {
        this._licenseUi.busy = false;
        this.render();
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
        this._licenseUi.feedback = "✅ " + (st.lastMessage || "Bản quyền hợp lệ!");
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
      if (!confirm(`Gỡ key khỏi thiết bị này?\n\nLưu ý: thao tác này chỉ xóa thông tin lưu trên máy này. Muốn kích hoạt trên máy khác, cần Reset mã máy (HWID) trên Google Sheet "${LicenseManager.SHEET_NAME}".`)) return;
      LicenseManager.deactivateLocal();
      this._licenseUi.feedback = "ℹ️ Đã gỡ mã key khỏi thiết bị này.";
      this._licenseUi.feedbackError = false;
      this.render();
    }
  });
}
