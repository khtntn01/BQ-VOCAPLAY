# Hướng Dẫn Tạo & Quản Lý Key Bản Quyền Trên Google Sheet

**Tên Google Sheet:** `QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY`  
**Tệp mã nguồn Apps Script đi kèm:** [`google-apps-script/Code.gs`](google-apps-script/Code.gs)

---

## 1. Cấu trúc 10 cột (đúng theo bảng mẫu)

Đổi tên trang tính (tab phía dưới) thành **`Keys`** (hoặc giữ nguyên trang đầu tiên đều được). Hàng 1 (`A1:J1`, nền xanh đậm `#1B3A7A`, chữ trắng in đậm):

| Cột | Tiêu đề | Ý nghĩa & cách dùng |
| :---: | :--- | :--- |
| **A** | `Mã Key` | Duy nhất, gợi ý dạng `BQVP-XXXX-XXXX-XXXX` |
| **B** | `Tên khách hàng` | Tự điền khi khách kích hoạt hoặc nhập sẵn |
| **C** | `SĐT / Email` | Tự điền khi khách kích hoạt hoặc nhập sẵn |
| **D** | `Trạng thái` | Dropdown: `Chưa kích hoạt`, `Đã kích hoạt`, `Bị khóa`, `Hết hạn` |
| **E** | `Số ngày (0=Vĩnh viễn)` | `0` = Vĩnh viễn; `30`, `90`, `365`... = theo số ngày |
| **F** | `Ngày hết hạn` | Apps Script tự tính khi kích hoạt lần đầu |
| **G** | `Mã máy (HWID)` | Apps Script tự khóa vào máy đầu tiên (`BQ-AND-...` / `BQ-WIN-...` / `BQ-WEB-...`) |
| **H** | `Ngày kích hoạt` | Tự ghi khi kích hoạt lần đầu |
| **I** | `Lần cuối kiểm tra` | Tự cập nhật mỗi lần app kiểm tra online |
| **J** | `Ghi chú` | Ghi thông tin gói, chuyển khoản, lịch sử reset HWID... |

---

## 2. Tạo Google Sheet & gắn Google Apps Script (5 phút)

1. Mở [Google Sheets](https://sheets.google.com) → tạo bảng tính mới → đặt tên đúng là:
   **`QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY`**
2. Vào menu **`Tiện ích mở rộng` → `Apps Script`**.
3. Xóa mã mặc định trong `Code.gs`, dán toàn bộ nội dung từ file **`google-apps-script/Code.gs`** rồi bấm **Lưu (Ctrl + S)**.
4. Quay lại tab Google Sheet và **tải lại trang (F5)** → sẽ xuất hiện menu mới **`🔑 Bản quyền BQ VocaPlay`** trên thanh công cụ.
5. Bấm **`🔑 Bản quyền BQ VocaPlay` → `🛠️ Thiết lập tiêu đề & Dropdown chuẩn`** (lần đầu Google hỏi quyền truy cập → bấm *Xem xét quyền* → chọn tài khoản → *Nâng cao* → *Đi tới... (không an toàn)* → *Cho phép*).
   - Tự động tạo đủ 10 cột `A1:J1` nền xanh đậm chữ trắng, đóng băng hàng 1, định dạng giữ số `0` đầu SĐT, thêm Dropdown ở cột `D2:D5000` và tô màu tự động theo trạng thái!

---

## 3. Triển khai Web App API để nối với BQ VocaPlay

1. Trong trang **Apps Script**, bấm **`Triển khai` → `Tùy chọn triển khai mới`**.
2. Chọn loại: **`Ứng dụng web` (Web app)**.
3. Cấu hình đúng 2 dòng:
   - **Thực thi dưới tư cách (Execute as):** `Tôi` *(Me)*
   - **Người có quyền truy cập (Who has access):** `Bất kỳ ai` *(Anyone)*
4. Bấm **`Triển khai`**, sao chép **URL ứng dụng web** có dạng:
   `https://script.google.com/macros/s/AKfycb.../exec`
5. **Giữ file Google Sheet ở chế độ RIÊNG TƯ (Restricted)** — không cần chia sẻ file sheet ra ngoài!

> Mỗi lần chỉnh sửa lại mã `Code.gs`, hãy vào **`Triển khai` → `Quản lý bản triển khai` → sửa (biểu tượng bút chì) → `Phiên bản mới` → `Triển khai`** để URL `/exec` cập nhật logic mới.

---

## 4. Kết nối vào ứng dụng BQ VocaPlay

### Cách 1: Dán trực tiếp trong ứng dụng (không cần build lại)
1. Mở **BQ VocaPlay** (Android hoặc Web/Windows) → vào **`⚙️ Cài đặt`**.
2. Cuộn đến mục **`🔐 Thông tin bản quyền & Kích hoạt` → `⚙️ Cấu hình máy chủ Google Sheet`**.
3. Dán URL Web App (`/exec`) → bấm **`💾 Lưu URL`** → bấm **`📡 Kiểm tra kết nối`**.

### Cách 2: Gắn mặc định vào mã nguồn (cho bản phát hành cho khách)
Dán URL `/exec` của bạn vào:
- **Android:** `DEFAULT_LICENSE_API_URL` trong `app/src/main/java/com/example/license/LicenseManager.kt`
- **Web / Windows:** `window.BQ_LICENSE_DEFAULT_API_URL` trong `bq-vocaplay-windows/src/license.js` (và đồng bộ sang `bq-vocaplay-web/license.js`, `docs/license.js`)

---

## 5. Quy trình tạo & quản lý Key hằng ngày

Tất cả thao tác nằm ngay trong menu **`🔑 Bản quyền BQ VocaPlay`**:

- **Tạo key mới:** Chọn **`➕ Tạo nhanh Key bản quyền`** → nhập số lượng (`1–100`), số ngày (`0` = vĩnh viễn, `30`/`90`/`365`), ghi chú → hệ thống tự sinh mã `BQVP-XXXX-XXXX-XXXX` không trùng lặp ở trạng thái **`Chưa kích hoạt`**.
- **Gửi key cho khách:** Khi khách chuyển khoản VietQR (`BUI HOANG THUAN` — `8856390841` — `BIDV - PGD Sông Công`) kèm nội dung `BQVP BQ-AND-...`, copy 1 mã `Chưa kích hoạt` gửi cho khách.
- **Tự động khóa máy (HWID):** Lần đầu khách nhập key và bấm **`🔑 Kích hoạt bản quyền`**, Sheet tự ghi `Tên`, `SĐT/Email`, `Trạng thái = Đã kích hoạt`, `Ngày kích hoạt`, `Ngày hết hạn`, và khóa vào `Mã máy (HWID)`. Nếu người khác dùng chung key trên máy thứ 2, hệ thống sẽ từ chối.
- **Khách đổi điện thoại / máy tính:** Chọn dòng key → **`🔓 Reset mã máy (HWID) dòng đang chọn`** → gửi khách kích hoạt lại trên máy mới.
- **Khóa / mở khóa khẩn cấp:** Chọn dòng key → **`⛔ Khóa / Mở khóa Key dòng đang chọn`** (hoặc chọn thẳng `Bị khóa` trong dropdown cột D).
- **Xem thống kê:** Chọn **`📊 Thống kê nhanh Key`**.

---

## 7. Dùng thử 30 ngày chống gỡ cài lại (Tab `Trials` — Mới từ v4.23.0)

Phiên bản `v4.23.0` bổ sung cơ chế **dùng thử 30 ngày gắn theo mã máy `HWID`** trên trang tính thứ 2 tự động tạo tên là **`Trials`**:

| Cột | Tiêu đề | Ý nghĩa |
| :---: | :--- | :--- |
| **A** | `Mã máy (HWID)` | Định danh ổn định của thiết bị (`BQ-AND-...` giữ nguyên ngay cả khi gỡ app cài lại trên Android 8+) |
| **B** | `Ngày bắt đầu dùng thử` | Ghi 1 lần duy nhất ở lần mở đầu tiên |
| **C** | `Hết hạn dùng thử` | Tự tính `+30 ngày` theo giờ máy chủ Google (`Asia/Ho_Chi_Minh`) |
| **D** | `Số ngày còn lại` | Tự cập nhật mỗi lần kiểm tra |
| **E** | `Nền tảng` | Thiết bị Android / Windows / Web |
| **F** | `Phiên bản` | Phiên bản ứng dụng |
| **G** | `Lần cuối kiểm tra` | Mốc kiểm tra gần nhất |

### Cách cập nhật Google Apps Script đang chạy (BẮT BUỘC 1 lần!)
1. Mở Google Sheet **`QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY`** → **`Tiện ích mở rộng` → `Apps Script`**.
2. Thay toàn bộ nội dung `Code.gs` bằng bản mới nhất từ [`google-apps-script/Code.gs`](google-apps-script/Code.gs) → **Lưu (`Ctrl+S`)**.
3. Bấm **`Triển khai` → `Quản lý bản triển khai` → biểu tượng bút chì (Chỉnh sửa) → mục `Phiên bản` chọn `Phiên bản mới` → bấm `Triển khai`**.
   - **URL `/exec` cũ giữ nguyên không thay đổi!**
4. Hết 30 ngày chưa kích hoạt bản quyền, app sẽ tự khóa toàn bộ chức năng khác và **chỉ cho phép dùng menu `Ngữ pháp` và `Chat AI`** (kèm `Cài đặt` để nhập key kích hoạt).
5. Muốn cấp lại 30 ngày dùng thử cho 1 máy cụ thể: mở tab **`Trials`**, chọn dòng chứa HWID đó → menu **`🔑 Bản quyền BQ VocaPlay` → `🔄 Reset dùng thử (trong tab Trials)`**.

---

## 6. Lưu ý bảo mật & giới hạn

- **Không chia sẻ công khai link Google Sheet**, chỉ dùng URL Web App `/exec`.
- Vì ứng dụng lưu cache trạng thái cục bộ để dùng offline, giải pháp Google Sheet + Apps Script phù hợp nhất cho quản lý bản quyền nhỏ/vừa (miễn phí, linh hoạt, dễ reset/khóa từ xa); khi khách online và bấm **Kiểm tra**, trạng thái luôn được đồng bộ lại trực tiếp từ Sheet.
