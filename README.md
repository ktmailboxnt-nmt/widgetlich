# Lịch Việt 🌙

App lịch âm – dương cho Android, giao diện Material 3 hiện đại, kèm widget màn hình chính.

## Tính năng

**Lịch**
- Lịch tháng hai lớp (dương + âm), vuốt chuyển tháng, chọn tuần bắt đầu Thứ Hai hoặc Chủ nhật.
- Chi tiết ngày: Can Chi, tiết khí, pha trăng vẽ theo đúng pha, giờ hoàng đạo / hắc đạo.
- **Xem ngày tốt xấu**: 12 Trực, Nhị thập bát tú (28 sao), ngày kỵ, ngũ hành nạp âm, hướng Hỷ thần / Tài thần, tuổi xung hợp, cảnh báo ngày xung tuổi.
- Ghi chú / nhật ký theo ngày, thời tiết 10 ngày (Open-Meteo), lời hay ý đẹp mỗi ngày.
- Hiệu ứng động theo mùa: hoa đào / mai rơi (xuân, Tết), đom đóm (hạ), lá rơi (thu), tuyết (đông), pháo hoa ngày Tết.

**Tiện ích**
- Chọn ngày tốt theo việc (cưới hỏi, khai trương, xuất hành, động thổ, nhập trạch, ký kết).
- Đổi ngày âm ↔ dương (1900–2100, có tháng nhuận).
- Xem tuổi vợ chồng, hợp tác làm ăn; tuổi làm nhà (Kim Lâu, Hoang Ốc, Tam Tai).
- La bàn phong thủy chỉ hướng Hỷ thần, Tài thần hôm nay.

**Sự kiện**
- Lặp hằng năm / hằng tháng / một lần, theo âm hoặc dương lịch; nhắc đúng giờ, trước 1–7 ngày.
- Ngày giỗ dòng họ: quan hệ, năm mất, tự tính giỗ lần thứ mấy; chia sẻ mã cho người thân (Zalo, Messenger…).
- Nhắc mùng 1, Rằm; đếm ngược Tết; ngày lễ Việt Nam.
- **Đồng bộ Google Lịch 2 chiều**: hiện sự kiện Google Lịch trên lịch âm (đọc lịch trên máy, không cần đăng nhập thêm); tự động ghi ngày giỗ / sự kiện âm lịch (đã đổi sang dương, 3 năm tới) vào Google Lịch mỗi khi thay đổi.
- Sao lưu / khôi phục ra file (chọn Google Drive được), xuất file .ics.

**Giao diện & widget**
- **Ngày âm trên thanh trạng thái** (biểu tượng là số ngày âm) và ô **Lịch âm** trong bảng cài đặt nhanh.
- **Hình nền động "Bầu trời"**: trời đổi theo giờ thật, mặt trời, mây, sao, trăng đúng pha, hoa đào dịp Tết, kèm ngày âm.
- **Thêm sự kiện bằng một câu** (gõ hoặc nói): "Giỗ ông nội 10/3 âm, nhắc trước 3 ngày", "Họp phụ huynh 8h sáng thứ 6".
- **Bầu trời theo giờ**: thẻ hôm nay đổi màu theo bình minh, ban ngày (mặt trời, mây trôi), hoàng hôn, đêm sao.
- **Lật trang như lịch bloc**: vuốt thẻ ngày sang trái/phải, tờ lịch lật lên quanh mép trên.
- **Lịch để bàn**: đồng hồ to toàn màn hình, giữ màn hình sáng; có thể đặt làm trình bảo vệ màn hình khi sạc pin.
- **Chủ đề Tết** (tự bật 23 tháng Chạp – Rằm tháng Giêng): câu đối, bao lì xì rơi, hái lộc đầu năm, nhạc xuân ngũ cung tự sáng tác.
- **Widget Ảnh & lịch**: ảnh của bạn làm nền, kèm đồng hồ và ngày âm.
- 6 bộ màu + màu theo hình nền (Android 12+), chế độ sáng / tối.
- 7 widget: **Đồng hồ lịch** (đồng hồ chạy trực tiếp + thời tiết), **Lịch xoay vòng** (tự lật 5 thẻ có hiệu ứng), Lịch hôm nay, Ngày gọn, Lịch tuần, Lịch tháng, Đếm ngược. Nền widget: màu / kính mờ / trong suốt.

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
