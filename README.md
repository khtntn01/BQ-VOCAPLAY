# BQ VocaPlay v4.25.0 🚀

Ứng dụng học **Từ vựng**, **Mẫu câu**, **Ngữ pháp**, **152 Động từ bất quy tắc**, **Trò chơi trí tuệ**, **Đấu trường 1vs1** (Internet / Wi-Fi Hotspot / Bluetooth / Bot AI) và **Giao tiếp AI (Gemini)** đa nền tảng (**Android**, **Windows**, **Web**).

---

## 📥 Tải bản cập nhật mới nhất (v4.25.0)

Truy cập trang **[GitHub Releases](https://github.com/khtntn01/BQ-VOCAPLAY/releases/latest)** để tải trực tiếp:

| Nền tảng | File tải về | Ghi chú |
| :--- | :--- | :--- |
| **🤖 Android (v4.25.0)** | `BQ-VocaPlay-4.25.0.apk` | Bản APK `versionCode 16`, `versionName 4.25.0` — **Cho phép chọn riêng Từ vựng & Mẫu câu ghim lên màn hình khóa để tập trung học (xoay vòng lần lượt).** |
| **💻 Windows (Cài đặt)** | `BQ-VocaPlay-Setup-4.12.0.exe` *(trong Release v4.12.0)* | Bộ cài đặt NSIS x64 tự động tạo shortcut Desktop & Start Menu. |
| **💻 Windows (Portable)** | `BQ-VocaPlay-Portable-4.12.0.exe` *(trong Release v4.12.0)* | Chạy ngay không cần cài đặt. |
| **🌐 Web (Offline/Online)** | `BQ-VocaPlay-Web-4.12.0.zip` *(trong Release v4.12.0)* | Mở `index.html` trực tiếp hoặc chạy trên GitHub Pages / host tĩnh (mã nguồn sẵn trong thư mục `docs/`). |

> **Mẹo dùng Web trực tuyến:** Trong mục **Settings → Pages** của repo, chọn branch `main` và thư mục `/docs` để kích hoạt địa chỉ Web chính thức tại `https://khtntn01.github.io/BQ-VOCAPLAY/`.

---

## ✨ Cải tiến trong phiên bản v4.25.0 (Android)

- **🎯 Chọn riêng Từ vựng & Mẫu câu để tập trung học trên màn hình khóa:**
  - Trong **Cài đặt → Ảnh nền màn hình khóa**, thêm chế độ **`🎲 Ngẫu nhiên tất cả`** và **`🎯 Chỉ mục đã chọn`**.
  - Hai nút **`📚 Chọn từ`** và **`💬 Chọn câu`** mở danh sách có ô tìm kiếm, lọc theo chủ đề / ⭐ yêu thích, nút chọn nhanh đang lọc hoặc bỏ chọn hết.
  - Khi lưu, ảnh nền màn hình khóa (và âm thanh đọc khi sáng màn hình nếu đang bật) tự **xoay vòng lần lượt** đúng những từ vựng và mẫu câu bạn đã chọn; có chip gỡ nhanh từng mục và khung xem trước trực tiếp mục đầu tiên.

## ✨ Cải tiến trong phiên bản v4.24.0 (Android & Web)

- **🔗 Cập nhật URL Google Apps Script mới (`supportsTrial: true`, `trialDays: 30`)** cho cả Android và Web/Windows (`docs/`), kích hoạt chính thức cơ chế **dùng thử 30 ngày chống gỡ cài lại** trực tiếp với tab `Trials` trên Google Sheet.

## ✨ Cải tiến trong phiên bản v4.23.0 (Android & Web)

- **🎁 Dùng thử 30 ngày chống gỡ cài lại & Khóa tự động (Android & Web/Windows):**
  - Thiết bị chưa kích hoạt bản quyền được **dùng thử miễn phí 30 ngày**, ngày bắt đầu & hết hạn được ghi nhận trên **Google Sheet tab `Trials`** theo mã máy **HWID** (gỡ app cài lại trên cùng điện thoại Android vẫn giữ nguyên thời hạn cũ, không được dùng thử lại; có chống lùi đồng hồ máy).
  - Sau **30 ngày** chưa kích hoạt bản quyền: **tự động khóa toàn bộ tính năng khác** (Trang chủ, Từ vựng, Mẫu câu, Trò chơi, Đấu trường 1vs1, Giao tiếp, Ảnh nền màn hình khóa, Nhắc nhở), **chỉ cho phép dùng menu `📝 Ngữ pháp`, `🤖 Chat AI`** (và `⚙️ Cài đặt` để xem QR / nhập key kích hoạt).
  - Cập nhật [google-apps-script/Code.gs](google-apps-script/Code.gs) để bổ sung `action=trial` và menu **`🔄 Reset dùng thử (trong tab Trials)`**.

## ✨ Cải tiến trong phiên bản v4.22.0 (Android & Web)

- **💳 Giao diện bản quyền & thanh toán gọn gàng hơn (Android & Web/Windows):**
  - Hiển thị **trực tiếp mã VietQR BIDV** trong mục **Cài đặt → Thông tin & Kích hoạt bản quyền** (không cần bấm mở).
  - Thêm nút **Sao chép tên ngân hàng** (`BIDV - PGD Sông Công`), **Sao chép số tài khoản** (`8856390841`) và **Sao chép nội dung chuyển khoản** (`BQVP <HWID>`).
  - Loại bỏ hoàn toàn phần **Cấu hình máy chủ Google Sheet** khỏi giao diện người dùng (máy chủ đã gắn sẵn mặc định).
- **🔊 Âm thanh học trên màn hình khóa (Android):**
  - Bổ sung công tắc **`🔊 Âm thanh đọc trên màn hình khóa`** + nút **`Nghe thử âm thanh đang đặt trên nền khóa`** trong **Cài đặt → Ảnh nền màn hình khóa**.
  - Khi bật, mỗi lần bấm sáng màn hình khóa (`ACTION_SCREEN_ON`), ứng dụng tự động đọc tiếng Anh đúng **Từ vựng / Mẫu câu** đang hiển thị trên ảnh nền khóa (tôn trọng âm lượng đa phương tiện, tự dừng khi tắt màn hình).

## ✨ Cải tiến trong phiên bản v4.21.0 (Android & Web)

- **⚡ Tích hợp sẵn URL máy chủ Google Sheet (`QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY`)** làm mặc định cho cả **Android** và **Web/Windows (`docs/`)**: người dùng mở **Cài đặt → Thông tin bản quyền & Kích hoạt**, nhập key là kích hoạt ngay, không cần cấu hình URL thủ công. (Quản trị viên vẫn có thể mở mục cấu hình khi cần đổi URL.)

## ✨ Cải tiến trong phiên bản v4.20.0 (Android & Web)

- **🔐 Thông tin bản quyền & Kích hoạt bản quyền trong `⚙️ Cài đặt`:**
  - Hiển thị trạng thái bản quyền (`Chưa kích hoạt` / `Đã kích hoạt` / `Hết hạn` / `Bị khóa` / `Sai thiết bị`), mã máy **HWID** (có nút sao chép), thông tin gói & hạn dùng.
  - Kích hoạt & kiểm tra trực tuyến qua **Google Sheet `QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY`** bằng **Google Apps Script Web App** ([`google-apps-script/Code.gs`](google-apps-script/Code.gs)).
  - Tích hợp sẵn thông tin thanh toán & mã **VietQR BIDV** (`BUI HOANG THUAN` — `8856390841` — `BIDV - PGD Sông Công`) kèm nút sao chép STK & nội dung chuyển khoản gợi ý.
  - Xem hướng dẫn đầy đủ tại [`HUONG_DAN_QUAN_LY_BAN_QUYEN_GOOGLE_SHEET.md`](HUONG_DAN_QUAN_LY_BAN_QUYEN_GOOGLE_SHEET.md).

## ✨ Cải tiến trong phiên bản v4.19.0 (Android & Web)

- **📋 Chuẩn hóa bảng cấu trúc mẫu câu tiếng Anh về đúng 5 cột:** `Tiếng Anh | Phiên âm | Nghĩa tiếng Việt | Chủ đề | Trình độ`.
  - Áp dụng đồng bộ cho xuất/nhập **Word (`.docx`)**, **Excel (`.xlsx`)**, **TXT/CSV (`|`)**, **JSON** (Web), file mẫu tải về, khung dán nhanh văn bản và mô tả trong **Cài đặt**.
  - Bộ đọc nhập thông minh hỗ trợ cả bảng dán có dấu `|` ở đầu/cuối (dạng Markdown), dòng phân cách `|---|---|`, và vẫn tương thích ngược khi nhập lại file 7 cột cũ.

## ✨ Cải tiến đột phá trong phiên bản v4.18.0 (Android)

- **🖼️ Hiển thị trực tiếp lên ẢNH NỀN MÀN HÌNH KHÓA (`WallpaperManager.FLAG_LOCK`):**
  - **Không còn bất kỳ pop-up hay thông báo nào phải bấm vào!**
  - Tự động vẽ nét chữ sắc nét gồm **Từ vựng / Mẫu câu + Phiên âm IPA + Nghĩa tiếng Việt** trực tiếp lên chính ảnh nền màn hình khóa (giữ nguyên 100% ảnh nền màn hình chính!).
  - Hiện ngay **0ms** khi sáng màn hình trên mọi máy Android (không cần quyền *Hiển thị trên ứng dụng khác* hay *Quyền toàn màn hình*!).
  - Tự động đổi sang từ vựng/mẫu câu mới mỗi lần tắt màn hình (`ACTION_SCREEN_OFF`), có nút **`🔄 Đổi từ/câu nền khóa`** và **`♻️ Khôi phục nền`** ngay trong Cài đặt.

## ✨ Cải tiến trong phiên bản v4.17.0 (Android)

- **🖥️ Màn hình khóa toàn màn hình thật sự (edge-to-edge), không phải dạng pop-up:**
  - Thiết kế tối giản, sang trọng tràn viền ngay khi bật sáng màn hình — **chỉ hiển thị Từ vựng / Mẫu câu, Phiên âm IPA và Nghĩa tiếng Việt** (cùng đồng hồ nhẹ phía trên, icon loa nhỏ `🔊`, vuốt lên hoặc chạm để mở khóa).
  - Loại bỏ hoàn toàn thông báo pop-up nổi chen ngang màn hình khóa: mở trực tiếp toàn màn hình (chuẩn bị sẵn khi tắt màn hình + tự hủy thông báo tạm ngay khi hiện).

## ✨ Tính năng & sửa lỗi trong phiên bản v4.16.0 (Android)

- **⚡ Khắc phục triệt để lỗi không tự hiện khi bấm sáng màn hình khóa:**
  - Chuyển sang tải sẵn ngẫu nhiên từ bộ nhớ đệm tức thì (`<1ms`, không chờ luồng SQLite khi CPU vừa thức dậy) kèm `PARTIAL_WAKE_LOCK` ngắn 2.5 giây.
  - Kết hợp đồng thời **`startActivity`** (`MODE_BACKGROUND_ACTIVITY_START_ALLOWED`), fallback **`PendingIntent.send()`**, thử lại sau `+280ms` và **hủy/đăng lại thông báo `VISIBILITY_PUBLIC` + `fullScreenIntent`** mới (sửa lỗi Android bỏ qua fullScreenIntent khi cập nhật thông báo im lặng cũ).
  - Chuyển `LockScreenWordActivity` sang `launchMode="singleInstance"` + thêm `stopWithTask="false"` và tự khởi động lại dịch vụ trong `onTaskRemoved()`.
  - Thêm **khung trạng thái & nhật ký chẩn đoán trực tiếp** + nút **`⚙️ Mở cài đặt ứng dụng BQ VocaPlay (Quyền OEM)`** ngay trong **Cài đặt → Hiển thị trên màn hình khóa**.

## ✨ Tính năng mới trong phiên bản v4.15.0 (Android)

- **🔒 Nâng cấp toàn diện Thẻ học trên Màn hình khóa (đầy đủ 100% thông tin & hiện tức thì):**
  - Đọc trực tiếp toàn bộ kho **Từ vựng** & **Mẫu câu** từ cơ sở dữ liệu Room (không giới hạn 120 mục).
  - Hiển thị đầy đủ: **Từ/Cấu trúc, Từ loại, Chủ đề, Trình độ, Trạng thái học, Phiên âm IPA, Nghĩa tiếng Việt, Câu ví dụ, Dịch ví dụ**, bộ đếm (`1/10`, `1/30`).
  - 3 nút nghe riêng: **`🔊 Đọc từ/câu`**, **`🐢 Chậm 0.7x`**, **`▶️ Ví dụ`** + thanh duyệt **`⬅️ Trước / 🔄 Đổi khác / Tiếp ➡️`** và nút chuyển nhanh **`✨ Cả 2 / 📚 Từ / 💬 Câu`** ngay trên màn hình khóa.
  - Chuẩn bị sẵn thẻ ngay khi tắt màn hình (`ACTION_SCREEN_OFF`) kết hợp lắng nghe `ACTION_SCREEN_ON` giúp thẻ học hiện tức thì ngay khi bật sáng màn hình trước khi mở khóa!
  - Bổ sung hướng dẫn & nút cấp nhanh **Quyền Toàn màn hình (Android 14+)** và **Không giới hạn pin** trong **Cài đặt → Hiển thị trên màn hình khóa**.

## ✨ Tính năng mới trong phiên bản v4.14.0 (Android)

- **🔄 Kiểm tra & tải cập nhật thật trực tiếp từ GitHub Releases:**
  - Sửa lỗi bản cũ báo cứng `v2.5.0 là bản mới nhất`!
  - Nay đọc đúng phiên bản thực tế (`BuildConfig.VERSION_NAME`, VD: `v4.14.0`), gọi trực tiếp `https://api.github.com/repos/khtntn01/BQ-VOCAPLAY/releases/latest`, hiển thị ghi chú phát hành thật, tải file `.apk` kèm thanh tiến độ (%) và tự mở trình cài đặt Android (`FileProvider` + `REQUEST_INSTALL_PACKAGES`). Có kèm nút mở trình duyệt dự phòng.

## ✨ Tính năng mới trong phiên bản v4.13.0 (Android)

- **🔒 Hiển thị Từ vựng / Mẫu câu trên Màn hình khóa (trước khi mở khóa điện thoại):**
  - Tự động hiện thẻ học đẹp mắt ngay khi bật sáng màn hình (`ACTION_SCREEN_ON`) kèm đồng hồ, ngày tháng, từ vựng/mẫu câu, phiên âm IPA, nghĩa tiếng Việt, ví dụ, nút đọc **`🔊 Nghe`**, **`🐢 Chậm 0.7x`**, **`🔄 Đổi khác`**, **`📱 Mở app`** và **`🔓 Đóng để mở khóa điện thoại`** (không vượt qua bảo mật màn hình khóa của máy).
  - Trong **Cài đặt → Hiển thị trên màn hình khóa**: công tắc tổng **BẬT/TẮT**, chọn nhanh **`Chỉ Từ vựng` / `Chỉ Mẫu câu` / `Cả 2`**, công tắc bật/tắt riêng từng mục, nút **cấp quyền Hiển thị trên ứng dụng khác & Thông báo**, nút **`👁️ Xem thử màn hình khóa ngay`**.
  - Tự động đồng bộ thông báo công khai (`VISIBILITY_PUBLIC`) trên màn hình khóa để hoạt động tốt ngay cả trên các máy Xiaomi/Oppo/Vivo giới hạn chạy nền.
  - Tự động khởi động lại dịch vụ sau khi reboot điện thoại (`BOOT_COMPLETED`) nếu người dùng đang bật tính năng.

## ✨ Tính năng nổi bật từ v4.12.0

- **Menu `💬 Mẫu câu` hoàn toàn mới (đồng bộ cả Android, Windows & Web):**
  - Tích hợp sẵn **30 mẫu câu tiếng Anh thông dụng** thuộc 7 chủ đề (`Giao tiếp hàng ngày`, `Du lịch & Hỏi đường`, `Nhà hàng & Ăn uống`, `Mua sắm`, `Công việc & Phỏng vấn`, `Học tập`, `Sức khỏe & Khẩn cấp`).
  - Mỗi thẻ gồm: **cấu trúc câu tiếng Anh**, **phiên âm IPA**, **nghĩa tiếng Việt**, **câu ví dụ + dịch nghĩa**, nhãn chủ đề & trình độ (`A1`–`C1`).
  - Âm thanh TTS đọc câu tiếng Anh: **`🔊 Đọc câu`**, **`🐢 Chậm 0.7x`**, **`▶️ Đọc ví dụ`**.
  - Tìm kiếm, lọc theo chủ đề / yêu thích / trình độ, thêm / sửa / xóa mẫu câu cá nhân.
- **Xuất / Nhập Mẫu câu tiếng Anh trong `⚙️ Cài đặt`:**
  - Hỗ trợ đúng 5 cột: `Tiếng Anh | Phiên âm | Nghĩa tiếng Việt | Chủ đề | Trình độ` (vẫn đọc tương thích ngược file 7 cột cũ).
  - Xuất/tải file mẫu và nhập hàng loạt từ **Word (`.docx`/`.doc`)**, **Excel (`.xlsx`/`.xls`)**, **TXT/CSV/TSV**, **JSON** (bản Web/Windows) hoặc dán văn bản trực tiếp. Không xóa dữ liệu cũ, tự động cập nhật khi trùng cấu trúc câu.
- **Bật / Tắt hiển thị 1 Từ vựng / 1 Mẫu câu / Cả 2 trong `⚙️ Cài đặt`:**
  - Cho phép chọn **Chỉ Từ vựng**, **Chỉ Mẫu câu**, hoặc **Cả 2** (kèm công tắc tổng và công tắc riêng từng mục).
  - Áp dụng cho cả **Thẻ hiển thị nhanh trên Trang chủ** và **Popup / Thông báo nhắc nhở ôn tập** (có nút nghe đọc tiếng Anh trực tiếp).
- **Cập nhật phiên bản:** Nút *Kiểm tra cập nhật* trên bản Web/Windows mở thẳng trang GitHub Releases mới nhất.

---

## 🛠️ Tự biên dịch từ mã nguồn

### Android (Gradle)
1. Mở thư mục gốc bằng **Android Studio** (hoặc cấu hình `local.properties` trỏ tới Android SDK).
2. Chạy `gradle :app:assembleDebug` để xuất APK tại `app/build/outputs/apk/debug/app-debug.apk`.

### Windows (Electron + Native Duel Bridge)
```bat
cd bq-vocaplay-windows
npm install
npm run dist
```
File cài đặt & portable sẽ xuất ra `bq-vocaplay-windows\dist\`. Ngoài ra có thể chạy `TAO_FILE_EXE_TRUC_TIEP.bat` để biên dịch nhanh launcher nhẹ `BQ_VocaPlay_Launcher.exe`.
