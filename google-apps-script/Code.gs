/**
 * ============================================================================
 * GOOGLE APPS SCRIPT — QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY
 * ============================================================================
 * Tên file Google Sheet khuyến nghị: QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY
 * Cấu trúc hàng 1 (chính xác theo bảng quản lý):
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
 * CÁCH TRIỂN KHAI (Web App):
 *   1. Tiện ích mở rộng -> Apps Script -> Dán toàn bộ mã này vào Code.gs -> Lưu.
 *   2. Tải lại trang Google Sheet -> xuất hiện menu "🔑 Bản quyền BQ VocaPlay".
 *   3. Bấm "Triển khai" -> "Tùy chọn triển khai mới" -> Loại: "Ứng dụng web".
 *      - Thực thi dưới tư cách (Execute as): Tôi (Me)
 *      - Người có quyền truy cập (Who has access): Bất kỳ ai (Anyone)
 *   4. Sao chép URL Web App có đuôi "/exec" dán vào mục
 *      "Cài đặt -> Thông tin bản quyền & Kích hoạt -> Cấu hình máy chủ Google Sheet".
 *
 * LƯU Ý BẢO MẬT:
 *   - Giữ Google Sheet ở chế độ RIÊNG TƯ (Restricted), KHÔNG bật chia sẻ công khai.
 *   - Chỉ có URL Web App (/exec) nhận yêu cầu kiểm tra/kích hoạt từng mã key cụ thể.
 */

var SHEET_NAME_DEFAULT = 'Keys'; // Nếu không tìm thấy sẽ dùng trang tính đầu tiên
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
  // Format dd/MM/yyyy HH:mm:ss or dd/MM/yyyy
  var m = s.match(/^(\d{1,2})\/(\d{1,2})\/(\d{4})(?:\s+(\d{1,2}):(\d{1,2})(?::(\d{1,2}))?)?$/);
  if (m) {
    var d = parseInt(m[1], 10);
    var mo = parseInt(m[2], 10) - 1;
    var y = parseInt(m[3], 10);
    var hh = m[4] ? parseInt(m[4], 10) : 23;
    var mm = m[5] ? parseInt(m[5], 10) : 59;
    var ss = m[6] ? parseInt(m[6], 10) : 59;
    return new Date(Date.UTC(y, mo, d, hh - 7, mm, ss)); // UTC+7
  }
  // ISO yyyy-MM-dd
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
    .addItem('🛠️ Thiết lập tiêu đề & Dropdown chuẩn', 'setupLicenseSheet')
    .addItem('➕ Tạo nhanh Key bản quyền', 'promptGenerateKeys')
    .addSeparator()
    .addItem('🔓 Reset mã máy (HWID) dòng đang chọn', 'resetSelectedHwid')
    .addItem('⛔ Khóa / Mở khóa Key dòng đang chọn', 'toggleLockSelectedKey')
    .addSeparator()
    .addItem('📊 Thống kê nhanh Key', 'showQuickStats')
    .addToUi();
}

function setupLicenseSheet() {
  var sheet = getLicenseSheet_();
  // Header row A1:J1
  var headerRange = sheet.getRange(1, 1, 1, HEADERS.length);
  headerRange.setValues([HEADERS]);
  headerRange.setBackground('#1B3A7A');
  headerRange.setFontColor('#FFFFFF');
  headerRange.setFontWeight('bold');
  headerRange.setHorizontalAlignment('center');
  headerRange.setVerticalAlignment('middle');
  sheet.setRowHeight(1, 32);
  sheet.setFrozenRows(1);

  // Format text columns to keep leading zeros (SĐT) and exact date strings
  sheet.getRange('A2:D5000').setNumberFormat('@');
  sheet.getRange('F2:J5000').setNumberFormat('@');
  sheet.getRange('E2:E5000').setNumberFormat('0');

  // Dropdown validation for column D (Trạng thái)
  var rule = SpreadsheetApp.newDataValidation()
    .requireValueInList(STATUS_LIST, true)
    .setAllowInvalid(false)
    .build();
  sheet.getRange('D2:D5000').setDataValidation(rule);

  // Conditional formatting for visual clarity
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

  // Column widths
  var widths = [195, 175, 165, 140, 145, 155, 195, 155, 155, 220];
  for (var i = 0; i < widths.length; i++) {
    sheet.setColumnWidth(i + 1, widths[i]);
  }

  SpreadsheetApp.getUi().alert('✅ Đã thiết lập chuẩn 10 cột và Dropdown trạng thái cho sheet "' + sheet.getName() + '"!');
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
  SpreadsheetApp.getUi().alert('🔓 Đã reset mã máy cho key ' + keyVal + '. Khách hàng có thể kích hoạt trên thiết bị mới!');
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
  SpreadsheetApp.getUi().alert(
    '📊 THỐNG KÊ KEY BQ VOCAPLAY\n\n' +
    '• Tổng số key: ' + total + '\n' +
    '• Chưa kích hoạt: ' + unused + '\n' +
    '• Đã kích hoạt: ' + active + '\n' +
    '• Hết hạn: ' + expired + '\n' +
    '• Bị khóa: ' + blocked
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
    } catch (err) {
      // ignore non-JSON body
    }
  }
  return handleRequest_(params);
}

function handleRequest_(params) {
  var action = String(params.action || 'ping').trim().toLowerCase();
  if (action === 'ping') {
    var s = getLicenseSheet_();
    return jsonOut_({
      ok: true,
      status: 'ok',
      sheetName: s.getName(),
      message: 'Kết nối máy chủ Google Sheet BQ VocaPlay thành công!'
    });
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
        message: 'Mã key này đã bị khóa. Vui lòng liên hệ tác giả để được hỗ trợ.'
      });
    }

    // Check if already expired
    if (curStatus === STATUS_EXPIRED || (curExpireDate && now.getTime() > curExpireDate.getTime())) {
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
        hwid: curHwid,
        message: 'Mã key đã hết hạn sử dụng (' + (curExpireStr || '') + ').'
      });
    }

    // Handle CHECK action
    if (action === 'check') {
      if (!curHwid || curStatus === STATUS_UNUSED) {
        return jsonOut_({
          ok: false,
          status: 'unactivated',
          key: keyInput,
          message: 'Mã key này chưa được kích hoạt.'
        });
      }
      if (curHwid !== hwidInput) {
        sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
        return jsonOut_({
          ok: false,
          status: 'wrong_device',
          key: keyInput,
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
        hwid: curHwid,
        message: 'Bản quyền đang hoạt động hợp lệ!'
      });
    }

    // Handle ACTIVATE action
    if (curHwid && curHwid !== hwidInput) {
      sheet.getRange(rowIndex, COL_LAST_CHECK).setNumberFormat('@').setValue(nowStr);
      return jsonOut_({
        ok: false,
        status: 'wrong_device',
        key: keyInput,
        message: 'Mã key đã được kích hoạt trên một thiết bị khác! Liên hệ tác giả để reset mã máy (HWID).'
      });
    }

    // First-time activation (or re-activating after reset)
    var isFirstTime = !curHwid || curStatus === STATUS_UNUSED;
    var finalName = curName || customerInput;
    var finalContact = curContact || contactInput;
    var finalActivatedStr = curActivatedStr || nowStr;
    var finalExpireDate = curExpireDate;
    var finalExpireStr = 'Vĩnh viễn';

    if (days > 0) {
      if (isFirstTime || !finalExpireDate) {
        finalExpireDate = new Date(now.getTime() + days * 24 * 60 * 60 * 1000);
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
