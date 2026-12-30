# BQ VocaPlay v4.12.0 🚀

Ứng dụng học **Từ vựng**, **Mẫu câu**, **Ngữ pháp**, **152 Động từ bất quy tắc**, **Trò chơi trí tuệ**, **Đấu trường 1vs1** (Internet / Wi-Fi Hotspot / Bluetooth / Bot AI) và **Giao tiếp AI (Gemini)** đa nền tảng (**Android**, **Windows**, **Web**).

---

## 📥 Tải bản cập nhật mới nhất (v4.12.0)

Truy cập trang **[GitHub Releases](https://github.com/khtntn01/BQ-VOCAPLAY/releases/latest)** để tải trực tiếp:

| Nền tảng | File tải về | Ghi chú |
| :--- | :--- | :--- |
| **🤖 Android** | `BQ-VocaPlay-4.12.0.apk` | Bản APK `versionCode 3`, `versionName 4.12.0` *(ký debug — nếu máy đã cài bản cũ ký khác keystore, gỡ bản cũ 1 lần trước khi cài)*. |
| **💻 Windows (Cài đặt)** | `BQ-VocaPlay-Setup-4.12.0.exe` | Bộ cài đặt NSIS x64 tự động tạo shortcut Desktop & Start Menu. |
| **💻 Windows (Portable)** | `BQ-VocaPlay-Portable-4.12.0.exe` | Chạy ngay không cần cài đặt. |
| **🌐 Web (Offline/Online)** | `BQ-VocaPlay-Web-4.12.0.zip` | Mở `index.html` trực tiếp hoặc chạy trên GitHub Pages / host tĩnh (mã nguồn sẵn trong thư mục `docs/`). |

> **Mẹo dùng Web trực tuyến:** Trong mục **Settings → Pages** của repo, chọn branch `main` và thư mục `/docs` để kích hoạt địa chỉ Web chính thức tại `https://khtntn01.github.io/BQ-VOCAPLAY/`.

---

## ✨ Tính năng mới trong phiên bản v4.12.0

- **Menu `💬 Mẫu câu` hoàn toàn mới (đồng bộ cả Android, Windows & Web):**
  - Tích hợp sẵn **30 mẫu câu tiếng Anh thông dụng** thuộc 7 chủ đề (`Giao tiếp hàng ngày`, `Du lịch & Hỏi đường`, `Nhà hàng & Ăn uống`, `Mua sắm`, `Công việc & Phỏng vấn`, `Học tập`, `Sức khỏe & Khẩn cấp`).
  - Mỗi thẻ gồm: **cấu trúc câu tiếng Anh**, **phiên âm IPA**, **nghĩa tiếng Việt**, **câu ví dụ + dịch nghĩa**, nhãn chủ đề & trình độ (`A1`–`C1`).
  - Âm thanh TTS đọc câu tiếng Anh: **`🔊 Đọc câu`**, **`🐢 Chậm 0.7x`**, **`▶️ Đọc ví dụ`**.
  - Tìm kiếm, lọc theo chủ đề / yêu thích / trình độ, thêm / sửa / xóa mẫu câu cá nhân.
- **Xuất / Nhập Mẫu câu tiếng Anh trong `⚙️ Cài đặt`:**
  - Hỗ trợ 7 cột: `Cấu trúc câu | Phiên âm | Nghĩa tiếng Việt | Ví dụ tiếng Anh | Dịch ví dụ | Chủ đề | Trình độ`.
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
