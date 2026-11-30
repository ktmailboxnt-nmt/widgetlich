# Lịch Việt 🌙

App lịch âm – dương cho Android, giao diện Material 3 hiện đại, kèm widget màn hình chính.

## Tính năng

- **Lịch tháng hai lớp**: ngày dương và ngày âm trong cùng một ô; mùng 1 và Rằm được tô đỏ; vuốt ngang để chuyển tháng.
- **Chi tiết ngày**: Can Chi ngày, tháng, năm; ngày hoàng đạo hoặc hắc đạo (12 trực thần); tiết khí; pha mặt trăng; giờ hoàng đạo.
- **Đổi ngày âm ↔ dương**, có hỗ trợ tháng nhuận (từ năm 1900 đến 2100).
- **Ngày lễ Việt Nam**: lễ dương và lễ âm; ngày nghỉ lễ chính thức được đánh dấu.
- **Đếm ngược đến Tết**.
- **Sự kiện cá nhân lặp lại theo lịch âm**: ngày giỗ, sinh nhật âm… App tự đổi sang ngày dương mỗi năm.
- **Thông báo nhắc**: nhắc đúng ngày hoặc trước 1, 3, 7 ngày. Có tuỳ chọn nhắc mùng 1 và Rằm (cả hôm trước để chuẩn bị).
- **2 widget màn hình chính**: *Lịch hôm nay* (3×2) và *Lịch tháng* (4×4).
- Chế độ sáng và tối; chạy **hoàn toàn offline**.

Lịch âm được tính bằng thuật toán thiên văn của Hồ Ngọc Đức theo múi giờ UTC+7. Vì vậy lịch ra đúng theo Việt Nam: ví dụ Tết 1985 và Tết 2030 ở Việt Nam khác ngày với Trung Quốc.

## Cài lên điện thoại

1. Mở tab **Releases** của repo, chọn bản `latest-…` và tải **LichViet.apk**. Cách khác: vào tab **Actions**, chọn lần build gần nhất, tải mục *LichViet-apk*.
2. Mở file APK trên điện thoại. Nếu máy hỏi, cho phép "Cài ứng dụng không rõ nguồn gốc".
3. Thêm widget: nhấn giữ màn hình chính → **Tiện ích (Widgets)** → **Lịch Việt**.

## Cấu trúc mã nguồn

| Thư mục | Nội dung |
| --- | --- |
| `lunar/` | Thư viện Kotlin thuần: đổi âm/dương, Can Chi, tiết khí, giờ hoàng đạo, ngày lễ (có unit test) |
| `app/` | Ứng dụng Android (Jetpack Compose, Glance widget, WorkManager) |

Build trên máy có Android SDK:

```bash
./gradlew :lunar:test :app:assembleDebug
```

> `app/debug.keystore` là khoá debug dùng chung, để các bản build từ CI cài đè lên nhau được. Nếu muốn phát hành lên Google Play, hãy tạo khoá ký riêng và giữ bí mật.
