/**
 * ============================================================================
 * GOOGLE APPS SCRIPT — QUẢN LÝ BẢN QUYỀN & DÙNG THỬ 30 NGÀY BQ VOCAPLAY
 * ============================================================================
 * Tên file Google Sheet khuyến nghị: QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY
 *
 * Trang tính 1 (Keys — hoặc trang tính đầu tiên của file):
 *   A: Mã Key
 *   B: Tên khách hàng
 *   C: SĐT / Email
 *   D: Trạng thái            (Dropdown: Chưa kích hoạt | Đã kích hoạt | Bị khóa | Hết hạn)
 *   E: Số ngày (0=Vĩnh viễn)
 *   F: Ngày hết hạn
 *   G: Mã máy (HWID)
 *   H: Ngày kích hoạt
 *   I: Lần cuối kiểm tra
 *   J: Ghi chú
 *
 * Trang tính 2 (Trials — TỰ ĐỘNG TẠO khi có máy dùng thử lần đầu):
 *   A: Mã máy (HWID)         (chống gỡ app cài lại để reset 30 ngày dùng thử!)
 *   B: Ngày bắt đầu dùng thử
 *   C: Hết hạn dùng thử
 *   D: Số ngày còn lại
 *   E: Nền tảng
 *   F: Phiên bản
 *   G: Lần cuối kiểm tra
 *
 * CÁCH CẬP NHẬT KHI NÂNG CẤP TỪ BẢN CŨ:
 *   1. Dán toàn bộ mã này vào Code.gs -> Lưu (Ctrl+S).
 *   2. Bấm "Triển khai" -> "Quản lý bản triển khai" -> biểu tượng bút chì (Chỉnh sửa)
 *      -> Phiên bản: "Phiên bản mới" -> Bấm "Triển khai" (URL /exec giữ nguyên!).
 */

var SHEET_NAME_DEFAULT = 'Keys';
var TRIAL_SHEET_NAME = 'Trials';
var TRIAL_DAYS = 30;
var TZ = 'Asia/Ho_Chi_Minh';

var HEADERS = [
  'Mã Key',
  'Tên khách hàng',
  'SĐT / Email',
  'Trạng thái',
  'Số ngày (0=Vĩnh viễn)',
  'Ngày hết hạn',
  'Mã máy (HWID)',
  'Ngày kích hoạt',
  'Lần cuối kiểm tra',
  'Ghi chú'
];

var TRIAL_HEADERS = [
  'Mã máy (HWID)',
  'Ngày bắt đầu dùng thử',
  'Hết hạn dùng thử',
  'Số ngày còn lại',
  'Nền tảng',
  'Phiên bản',
  'Lần cuối kiểm tra'
];

var STATUS_UNUSED = 'Chưa kích hoạt';
var STATUS_ACTIVE = 'Đã kích hoạt';
var STATUS_BLOCKED = 'Bị khóa';
var STATUS_EXPIRED = 'Hết hạn';
var STATUS_LIST = [STATUS_UNUSED, STATUS_ACTIVE, STATUS_BLOCKED, STATUS_EXPIRED];

var COL_KEY = 1;
var COL_NAME = 2;
var COL_CONTACT = 3;
var COL_STATUS = 4;
var COL_DAYS = 5;
var COL_EXPIRE = 6;
var COL_HWID = 7;
var COL_ACTIVATED = 8;
var COL_LAST_CHECK = 9;
var COL_NOTE = 10;

function getLicenseSheet_() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(SHEET_NAME_DEFAULT);
  if (!sheet) {
    sheet = ss.getSheets()[0];
  }
  return sheet;
}

function getOrCreateTrialSheet_() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(TRIAL_SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(TRIAL_SHEET_NAME);
    var hr = sheet.getRange(1, 1, 1, TRIAL_HEADERS.length);
    hr.setValues([TRIAL_HEADERS]);
    hr.setBackground('#0F4C5C');
    hr.setFontColor('#FFFFFF');
    hr.setFontWeight('bold');
    hr.setHorizontalAlignment('center');
    hr.setVerticalAlignment('middle');
    sheet.setRowHeight(1, 30);
    sheet.setFrozenRows(1);
    var widths = [205, 165, 165, 130, 175, 110, 165];
    for (var i = 0; i < widths.length; i++) {
      sheet.setColumnWidth(i + 1, widths[i]);
    }
    sheet.getRange('A2:C5000').setNumberFormat('@');
    sheet.getRange('E2:G5000').setNumberFormat('@');
  }
  return sheet;
}

function formatNow_(dateObj) {
  return Utilities.formatDate(dateObj || new Date(), TZ, 'dd/MM/yyyy HH:mm:ss');
}

function parseSheetDate_(val) {
  if (!val) return null;
  if (val instanceof Date && !isNaN(val.getTime())) {
    return val;
  }
  var s = String(val).trim();
  if (!s || s.toLowerCase() === 'vĩnh viễn' || s.toLowerCase() === 'vinh vien') {
    return null;
  }
  var m = s.match(/^(\d{1,2})\/(\d{1,2})\/(\d{4})(?:\s+(\d{1,2}):(\d{1,2})(?::(\d{1,2}))?)?$/);
  if (m) {
    var d = parseInt(m[1], 10);
    var mo = parseInt(m[2], 10) - 1;
    var y = parseInt(m[3], 10);
    var hh = m[4] ? parseInt(m[4], 10) : 23;
    var mm = m[5] ? parseInt(m[5], 10) : 59;
    var ss = m[6] ? parseInt(m[6], 10) : 59;
    return new Date(Date.UTC(y, mo, d, hh - 7, mm, ss));
  }
  var iso = new Date(s);
  if (!isNaN(iso.getTime())) return iso;
  return null;
}

function jsonOut_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

// ============================================================================
// MENU QUẢN LÝ TRỰC TIẾP TRÊN GOOGLE SHEET
// ============================================================================

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('🔑 Bản quyền BQ VocaPlay')
    .addItem('🛠️ Thiết lập tiêu đề & Dropdown chuẩn (+ tab Trials)', 'setupLicenseSheet')
    .addItem('➕ Tạo nhanh Key bản quyền', 'promptGenerateKeys')
    .addSeparator()
    .addItem('🔓 Reset mã máy (HWID) dòng đang chọn', 'resetSelectedHwid')
    .addItem('⛔ Khóa / Mở khóa Key dòng đang chọn', 'toggleLockSelectedKey')
    .addItem('🔄 Reset dùng thử (trong tab Trials)', 'resetSelectedTrial')
    .addSeparator()
    .addItem('📊 Thống kê nhanh Key & Dùng thử', 'showQuickStats')
    .addToUi();
}

function setupLicenseSheet() {
  var sheet = getLicenseSheet_();
  var headerRange = sheet.getRange(1, 1, 1, HEADERS.length);
  headerRange.setValues([HEADERS]);
  headerRange.setBackground('#1B3A7A');
  headerRange.setFontColor('#FFFFFF');
  headerRange.setFontWeight('bold');
  headerRange.setHorizontalAlignment('center');
  headerRange.setVerticalAlignment('middle');
  sheet.setRowHeight(1, 32);
  sheet.setFrozenRows(1);

  sheet.getRange('A2:D5000').setNumberFormat('@');
  sheet.getRange('F2:J5000').setNumberFormat('@');
  sheet.getRange('E2:E5000').setNumberFormat('0');

  var rule = SpreadsheetApp.newDataValidation()
    .requireValueInList(STATUS_LIST, true)
    .setAllowInvalid(false)
    .build();
  sheet.getRange('D2:D5000').setDataValidation(rule);

  var statusRange = sheet.getRange('D2:D5000');
  var rules = [
    SpreadsheetApp.newConditionalFormatRule()
      .whenTextEqualTo(STATUS_ACTIVE)
      .setBackground('#E8F5E9').setFontColor('#1B5E20')
      .setRanges([statusRange]).build(),
    SpreadsheetApp.newConditionalFormatRule()
      .whenTextEqualTo(STATUS_UNUSED)
      .setBackground('#E3F2FD').setFontColor('#0D47A1')
      .setRanges([statusRange]).build(),
    SpreadsheetApp.newConditionalFormatRule()
      .whenTextEqualTo(STATUS_BLOCKED)
      .setBackground('#FFEBEE').setFontColor('#B71C1C')
      .setRanges([statusRange]).build(),
    SpreadsheetApp.newConditionalFormatRule()
      .whenTextEqualTo(STATUS_EXPIRED)
      .setBackground('#FFF3E0').setFontColor('#E65100')
      .setRanges([statusRange]).build()
  ];
  sheet.setConditionalFormatRules(rules);

  var widths = [195, 175, 165, 140, 145, 155, 195, 155, 155, 220];
  for (var i = 0; i < widths.length; i++) {
    sheet.setColumnWidth(i + 1, widths[i]);
  }

  getOrCreateTrialSheet_();

  SpreadsheetApp.getUi().alert('✅ Đã thiết lập chuẩn 10 cột Keys và tab Trials (dùng thử 30 ngày chống gỡ cài lại)!');
}

function generateKeyCode_() {
  var chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  function block(len) {
    var s = '';
    for (var i = 0; i < len; i++) {
      s += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return s;
  }
  return 'BQVP-' + block(4) + '-' + block(4) + '-' + block(4);
}

function promptGenerateKeys() {
  var ui = SpreadsheetApp.getUi();
  var rQty = ui.prompt('Tạo Key BQ VocaPlay', 'Nhập số lượng key cần tạo (1 - 100):', ui.ButtonSet.OK_CANCEL);
  if (rQty.getSelectedButton() !== ui.Button.OK) return;
  var qty = parseInt(rQty.getResponseText().trim(), 10);
  if (isNaN(qty) || qty < 1 || qty > 100) {
    ui.alert('⚠️ Vui lòng nhập số lượng từ 1 đến 100.');
    return;
  }

  var rDays = ui.prompt('Thời hạn sử dụng', 'Nhập số ngày (0 = Vĩnh viễn, 30, 90, 365...):', ui.ButtonSet.OK_CANCEL);
  if (rDays.getSelectedButton() !== ui.Button.OK) return;
  var days = parseInt(rDays.getResponseText().trim(), 10);
  if (isNaN(days) || days < 0) {
    ui.alert('⚠️ Số ngày không hợp lệ (nhập >= 0).');
    return;
  }

  var rNote = ui.prompt('Ghi chú (tùy chọn)', 'Ví dụ: Gói cá nhân / Gói trường học / Đợt 1:', ui.ButtonSet.OK_CANCEL);
  var note = (rNote.getSelectedButton() === ui.Button.OK) ? rNote.getResponseText().trim() : '';

  var sheet = getLicenseSheet_();
  var existingKeys = {};
  var lastRow = sheet.getLastRow();
  if (lastRow >= 2) {
    var vals = sheet.getRange(2, COL_KEY, lastRow - 1, 1).getValues();
    for (var i = 0; i < vals.length; i++) {
      var k = String(vals[i][0] || '').trim().toUpperCase();
      if (k) existingKeys[k] = true;
    }
  }

  var newRows = [];
  for (var n = 0; n < qty; n++) {
    var code = generateKeyCode_();
    var guard = 0;
    while (existingKeys[code] && guard < 20) {
      code = generateKeyCode_();
      guard++;
    }
    existingKeys[code] = true;
    newRows.push([code, '', '', STATUS_UNUSED, days, '', '', '', '', note]);
  }

  var startRow = Math.max(2, lastRow + 1);
  sheet.getRange(startRow, 1, newRows.length, HEADERS.length).setValues(newRows);
  sheet.getRange(startRow, 1, newRows.length, 4).setNumberFormat('@');
  sheet.getRange(startRow, 6, newRows.length, 5).setNumberFormat('@');
  ui.alert('✅ Đã tạo thành công ' + newRows.length + ' key mới (' + (days === 0 ? 'Vĩnh viễn' : days + ' ngày') + ') từ dòng ' + startRow + '!');
}

function resetSelectedHwid() {
  var sheet = getLicenseSheet_();
  var row = sheet.getActiveRange().getRow();
  if (row < 2) {
    SpreadsheetApp.getUi().alert('⚠️ Hãy chọn một dòng chứa mã key (từ dòng 2 trở xuống).');
    return;
  }
  var keyVal = String(sheet.getRange(row, COL_KEY).getValue() || '').trim();
  if (!keyVal) {
    SpreadsheetApp.getUi().alert('⚠️ Dòng ' + row + ' chưa có mã key.');
    return;
  }
  sheet.getRange(row, COL_HWID).setValue('');
  sheet.getRange(row, COL_STATUS).setValue(STATUS_UNUSED);
  var oldNote = String(sheet.getRange(row, COL_NOTE).getValue() || '').trim();
  var append = 'Reset HWID ' + formatNow_();
  sheet.getRange(row, COL_NOTE).setValue(oldNote ? (oldNote + ' | ' + append) : append);
  SpreadsheetApp.getUi().alert('🔓 Đã reset mã máy cho key ' + keyVal + '.');
}

function resetSelectedTrial() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var active = ss.getActiveSheet();
  if (active.getName() !== TRIAL_SHEET_NAME) {
    SpreadsheetApp.getUi().alert('⚠️ Hãy mở tab "' + TRIAL_SHEET_NAME + '" và chọn dòng thiết bị muốn cấp lại 30 ngày dùng thử.');
    return;
  }
  var row = active.getActiveRange().getRow();
  if (row < 2) {
    SpreadsheetApp.getUi().alert('⚠️ Hãy chọn dòng từ hàng 2 trở xuống.');
    return;
  }
  var hwid = String(active.getRange(row, 1).getValue() || '').trim();
  if (!hwid) return;
  active.deleteRow(row);
  SpreadsheetApp.getUi().alert('🔄 Đã xóa lịch sử dùng thử cho mã máy ' + hwid + '. Lần mở app tới máy này sẽ có 30 ngày mới.');
}

function toggleLockSelectedKey() {
  var sheet = getLicenseSheet_();
  var row = sheet.getActiveRange().getRow();
  if (row < 2) {
    SpreadsheetApp.getUi().alert('⚠️ Hãy chọn một dòng chứa mã key (từ dòng 2 trở xuống).');
    return;
  }
  var keyVal = String(sheet.getRange(row, COL_KEY).getValue() || '').trim();
  if (!keyVal) return;
  var curStatus = String(sheet.getRange(row, COL_STATUS).getValue() || '').trim();
  var hwid = String(sheet.getRange(row, COL_HWID).getValue() || '').trim();
  var nextStatus = (curStatus === STATUS_BLOCKED)
    ? (hwid ? STATUS_ACTIVE : STATUS_UNUSED)
    : STATUS_BLOCKED;
  sheet.getRange(row, COL_STATUS).setValue(nextStatus);
  SpreadsheetApp.getUi().alert('✅ Key ' + keyVal + ' đã chuyển sang trạng thái: ' + nextStatus);
}

function showQuickStats() {
  var sheet = getLicenseSheet_();
  var lastRow = sheet.getLastRow();
  var total = 0, unused = 0, active = 0, blocked = 0, expired = 0;
  if (lastRow >= 2) {
    var data = sheet.getRange(2, 1, lastRow - 1, COL_STATUS).getValues();
    for (var i = 0; i < data.length; i++) {
      var k = String(data[i][0] || '').trim();
      if (!k) continue;
      total++;
      var st = String(data[i][3] || '').trim();
      if (st === STATUS_ACTIVE) active++;
      else if (st === STATUS_BLOCKED) blocked++;
      else if (st === STATUS_EXPIRED) expired++;
      else unused++;
    }
  }
  var trialSheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName(TRIAL_SHEET_NAME);
  var trialCount = (trialSheet && trialSheet.getLastRow() >= 2) ? (trialSheet.getLastRow() - 1) : 0;
  SpreadsheetApp.getUi().alert(
    '📊 THỐNG KÊ BQ VOCAPLAY\n\n' +
    '• Tổng số key: ' + total + '\n' +
    '• Chưa kích hoạt: ' + unused + '\n' +
    '• Đã kích hoạt: ' + active + '\n' +
    '• Hết hạn: ' + expired + '\n' +
    '• Bị khóa: ' + blocked + '\n' +
    '• Thiết bị đã dùng thử (Trials): ' + trialCount
  );
}

// ============================================================================
// WEB APP API (GET & POST — HỖ TRỢ ANDROID, WINDOWS, WEB KHÔNG LỖI CORS)
// ============================================================================

function doGet(e) {
  return handleRequest_((e && e.parameter) ? e.parameter : {});
}

function doPost(e) {
  var params = (e && e.parameter) ? Object.assign({}, e.parameter) : {};
  if (e && e.postData && e.postData.contents) {
    try {
      var body = JSON.parse(e.postData.contents);
      if (body && typeof body === 'object') {
        Object.keys(body).forEach(function(k) { params[k] = body[k]; });
      }
    } catch (err) {}
  }
  return handleRequest_(params);
}

function handleTrial_(params) {
  var hwidInput = String(params.hwid || '').trim().toUpperCase();
  var platform = String(params.platform || '').trim();
  var appVersion = String(params.version || '').trim();

  if (!hwidInput) {
    return jsonOut_({ ok: false, status: 'invalid', message: 'Thiếu mã máy (HWID) để kiểm tra dùng thử.' });
  }

  var lock = LockService.getScriptLock();
  if (!lock.tryLock(10000)) {
    return jsonOut_({ ok: false, status: 'busy', message: 'Hệ thống đang bận, vui lòng thử lại sau vài giây.' });
  }

  try {
    var sheet = getOrCreateTrialSheet_();
    var now = new Date();
    var nowMs = now.getTime();
    var nowStr = formatNow_(now);
    var lastRow = sheet.getLastRow();

    if (lastRow >= 2) {
      var values = sheet.getRange(2, 1, lastRow - 1, TRIAL_HEADERS.length).getValues();
      for (var i = 0; i < values.length; i++) {
        var rowHwid = String(values[i][0] || '').trim().toUpperCase();
        if (rowHwid === hwidInput) {
          var rowIdx = i + 2;
          var startDate = parseSheetDate_(values[i][1]) || now;
          var expireDate = parseSheetDate_(values[i][2]) || new Date(startDate.getTime() + TRIAL_DAYS * 86400000);
          var remainMs = expireDate.getTime() - nowMs;
          var daysLeft = remainMs > 0 ? Math.ceil(remainMs / 86400000) : 0;

          sheet.getRange(rowIdx, 4).setValue(daysLeft);
          if (platform) sheet.getRange(rowIdx, 5).setNumberFormat('@').setValue(platform);
          if (appVersion) sheet.getRange(rowIdx, 6).setNumberFormat('@').setValue(appVersion);
          sheet.getRange(rowIdx, 7).setNumberFormat('@').setValue(nowStr);

          var isExpired = remainMs <= 0;
          return jsonOut_({
            ok: !isExpired,
            status: isExpired ? 'trial_expired' : 'trial',
            hwid: hwidInput,
            trialStartedAt: formatNow_(startDate),
            trialStartedAtMs: startDate.getTime(),
            trialExpiresAt: formatNow_(expireDate),
            trialExpiresAtMs: expireDate.getTime(),
            daysRemaining: daysLeft,
            serverNowMs: nowMs,
            checkedAt: nowStr,
            message: isExpired
              ? ('Đã hết ' + TRIAL_DAYS + ' ngày dùng thử (hết hạn: ' + formatNow_(expireDate) + '). Chỉ được dùng Ngữ pháp & Chat AI.')
              : ('Đang dùng thử miễn phí: còn ' + daysLeft + ' ngày (hết hạn: ' + formatNow_(expireDate) + ').')
          });
        }
      }
    }

    // First time this HWID uses the app — record immutable start & 30-day expiry
    var expireDateNew = new Date(nowMs + TRIAL_DAYS * 86400000);
    var expireStrNew = formatNow_(expireDateNew);
    var newRowIdx = Math.max(2, lastRow + 1);
    sheet.getRange(newRowIdx, 1, 1, TRIAL_HEADERS.length).setValues([[
      hwidInput, nowStr, expireStrNew, TRIAL_DAYS, platform, appVersion, nowStr
    ]]);
    sheet.getRange(newRowIdx, 1, 1, 3).setNumberFormat('@');
    sheet.getRange(newRowIdx, 5, 1, 3).setNumberFormat('@');

    return jsonOut_({
      ok: true,
      status: 'trial',
      hwid: hwidInput,
      trialStartedAt: nowStr,
      trialStartedAtMs: nowMs,
      trialExpiresAt: expireStrNew,
      trialExpiresAtMs: expireDateNew.getTime(),
      daysRemaining: TRIAL_DAYS,
      serverNowMs: nowMs,
      checkedAt: nowStr,
      message: 'Chào mừng! Bạn có ' + TRIAL_DAYS + ' ngày dùng thử miễn phí (hết hạn: ' + expireStrNew + ').'
    });
  } catch (err) {
    return jsonOut_({ ok: false, status: 'error', message: 'Lỗi máy chủ dùng thử: ' + String(err) });
  } finally {
    lock.releaseLock();
  }
}

function handleRequest_(params) {
  var action = String(params.action || 'ping').trim().toLowerCase();
  if (action === 'ping') {
    var s = getLicenseSheet_();
    return jsonOut_({
      ok: true,
      status: 'ok',
      sheetName: s.getName(),
      trialDays: TRIAL_DAYS,
      serverNowMs: new Date().getTime(),
      supportsTrial: true,
      message: 'Kết nối máy chủ Google Sheet BQ VocaPlay thành công!'
    });
  }

  if (action === 'trial') {
    return handleTrial_(params);
  }

  var keyInput = String(params.key || '').trim().toUpperCase();
  var hwidInput = String(params.hwid || '').trim().toUpperCase();
  var customerInput = String(params.customer || params.customerName || '').trim();
  var contactInput = String(params.contact || '').trim();
  var platform = String(params.platform || '').trim();
  var appVersion = String(params.version || '').trim();

  if (!keyInput) {
    return jsonOut_({ ok: false, status: 'invalid', message: 'Vui lòng nhập mã key bản quyền.' });
  }
  if (!hwidInput) {
    return jsonOut_({ ok: false, status: 'invalid', message: 'Thiếu mã máy (HWID) từ ứng dụng.' });
  }

  var lock = LockService.getScriptLock();
  if (!lock.tryLock(10000)) {
    return jsonOut_({ ok: false, status: 'busy', message: 'Hệ thống đang bận, vui lòng thử lại sau vài giây.' });
  }

  try {
    var sheet = getLicenseSheet_();
    var lastRow = sheet.getLastRow();
    if (lastRow < 2) {
      return jsonOut_({ ok: false, status: 'not_found', message: 'Mã key không tồn tại trong hệ thống.' });
    }

    var values = sheet.getRange(2, 1, lastRow - 1, HEADERS.length).getValues();
    var rowIndex = -1;
    var row = null;
    for (var i = 0; i < values.length; i++) {
      var k = String(values[i][COL_KEY - 1] || '').trim().toUpperCase();
      if (k === keyInput) {
        rowIndex = i + 2;
        row = values[i];
        break;
      }
    }

    if (rowIndex === -1 || !row) {
      return jsonOut_({ ok: false, status: 'not_found', message: 'Mã key không tồn tại. Vui lòng kiểm tra lại chính tả!' });
    }

    var now = new Date();
    var nowMs = now.getTime();
    var nowStr = formatNow_(now);
    var curName = String(row[COL_NAME - 1] || '').trim();
    var curContact = String(row[COL_CONTACT - 1] || '').trim();
    var curStatus = String(row[COL_STATUS - 1] || '').trim() || STATUS_UNUSED;
    var daysRaw = parseInt(row[COL_DAYS - 1], 10);
    var days = (!isNaN(daysRaw) && daysRaw >= 0) ? daysRaw : 0;
    var curExpireRaw = row[COL_EXPIRE - 1];
    var curExpireDate = parseSheetDate_(curExpireRaw);
    var curExpireStr = curExpireDate ? formatNow_(curExpireDate) : (String(curExpireRaw || '').trim());
    var curHwid = String(row[COL_HWID - 1] || '').trim().toUpperCase();
    var curActivatedRaw = row[COL_ACTIVATED - 1];
    var curActivatedStr = (curActivatedRaw instanceof Date) ? formatNow_(curActivatedRaw) : String(curActivatedRaw || '').trim();
    var curNote = String(row[COL_NOTE - 1] || '').trim();

    if (curStatus === STATUS_BLOCKED) {
      sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
      return jsonOut_({
        ok: false,
        status: 'blocked',
        key: keyInput,
        serverNowMs: nowMs,
        message: 'Mã key này đã bị khóa. Vui lòng liên hệ tác giả để được hỗ trợ.'
      });
    }

    if (curStatus === STATUS_EXPIRED || (curExpireDate && nowMs > curExpireDate.getTime())) {
      sheet.getRange(rowIndex, COL_STATUS).setValue(STATUS_EXPIRED);
      sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
      return jsonOut_({
        ok: false,
        status: 'expired',
        key: keyInput,
        customerName: curName,
        contact: curContact,
        days: days,
        expiresAt: curExpireStr || 'Đã hết hạn',
        expiresAtMs: curExpireDate ? curExpireDate.getTime() : 0,
        activatedAt: curActivatedStr,
        checkedAt: nowStr,
        serverNowMs: nowMs,
        hwid: curHwid,
        message: 'Mã key đã hết hạn sử dụng (' + (curExpireStr || '') + ').'
      });
    }

    if (action === 'check') {
      if (!curHwid || curStatus === STATUS_UNUSED) {
        return jsonOut_({
          ok: false,
          status: 'unactivated',
          key: keyInput,
          serverNowMs: nowMs,
          message: 'Mã key này chưa được kích hoạt.'
        });
      }
      if (curHwid !== hwidInput) {
        sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
        return jsonOut_({
          ok: false,
          status: 'wrong_device',
          key: keyInput,
          serverNowMs: nowMs,
          message: 'Mã key đang được gắn với thiết bị khác. Liên hệ tác giả để reset mã máy!'
        });
      }
      sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
      return jsonOut_({
        ok: true,
        status: 'active',
        key: keyInput,
        customerName: curName,
        contact: curContact,
        days: days,
        expiresAt: days === 0 ? 'Vĩnh viễn' : curExpireStr,
        expiresAtMs: (days === 0 || !curExpireDate) ? 0 : curExpireDate.getTime(),
        activatedAt: curActivatedStr,
        checkedAt: nowStr,
        serverNowMs: nowMs,
        hwid: curHwid,
        message: 'Bản quyền đang hoạt động hợp lệ!'
      });
    }

    if (curHwid && curHwid !== hwidInput) {
      sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
      return jsonOut_({
        ok: false,
        status: 'wrong_device',
        key: keyInput,
        serverNowMs: nowMs,
        message: 'Mã key đã được kích hoạt trên một thiết bị khác! Liên hệ tác giả để reset mã máy (HWID).'
      });
    }

    var isFirstTime = !curHwid || curStatus === STATUS_UNUSED;
    var finalName = curName || customerInput;
    var finalContact = curContact || contactInput;
    var finalActivatedStr = curActivatedStr || nowStr;
    var finalExpireDate = curExpireDate;
    var finalExpireStr = 'Vĩnh viễn';

    if (days > 0) {
      if (isFirstTime || !finalExpireDate) {
        finalExpireDate = new Date(nowMs + days * 24 * 60 * 60 * 1000);
      }
      finalExpireStr = formatNow_(finalExpireDate);
    }

    var finalNote = curNote;
    if (isFirstTime && (platform || appVersion)) {
      var tag = [platform, appVersion].filter(Boolean).join(' ');
      finalNote = curNote ? (curNote + ' | ' + tag) : tag;
    }

    sheet.getRange(rowIndex, COL_NAME).setNumberFormat('@').setValue(finalName);
    sheet.getRange(rowIndex, COL_CONTACT).setNumberFormat('@').setValue(finalContact);
    sheet.getRange(rowIndex, COL_STATUS).setValue(STATUS_ACTIVE);
    sheet.getRange(rowIndex, COL_DAYS).setValue(days);
    sheet.getRange(rowIndex, COL_EXPIRE).setNumberFormat('@').setValue(finalExpireStr);
    sheet.getRange(rowIndex, COL_HWID).setNumberFormat('@').setValue(hwidInput);
    sheet.getRange(rowIndex, COL_ACTIVATED).setNumberFormat('@').setValue(finalActivatedStr);
    sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
    sheet.getRange(rowIndex, COL_NOTE).setNumberFormat('@').setValue(finalNote);

    return jsonOut_({
      ok: true,
      status: 'active',
      key: keyInput,
      customerName: finalName,
      contact: finalContact,
      days: days,
      expiresAt: finalExpireStr,
      expiresAtMs: (days === 0 || !finalExpireDate) ? 0 : finalExpireDate.getTime(),
      activatedAt: finalActivatedStr,
      checkedAt: nowStr,
      serverNowMs: nowMs,
      hwid: hwidInput,
      message: isFirstTime
        ? ('Kích hoạt bản quyền thành công! Hạn dùng: ' + finalExpireStr)
        : ('Đã xác minh bản quyền hợp lệ! Hạn dùng: ' + finalExpireStr)
    });
  } catch (err) {
    return jsonOut_({
      ok: false,
      status: 'error',
      message: 'Lỗi máy chủ Apps Script: ' + String(err)
    });
  } finally {
    lock.releaseLock();
  }
}
