# <img src="docs/logo.svg" width="32" alt="logo"> miWatt

Một nút trong Cài đặt nhanh hiện **công suất sạc** (W) của máy Xiaomi / Redmi / POCO.

<img src="docs/quick-settings.png" width="420" alt="Nút miWatt trong Cài đặt nhanh (ô cuối cùng hiện số W)">

## Tính năng

- Đang sạc: biểu tượng là số W, ví dụ sạc 33W thì hiện **33**. Cập nhật mỗi giây khi bảng đang mở.
- Không sạc: hiện tia sét, ô tắt.
- Không chạy nền, không cần quyền nào.

## Đã thử trên

Redmi K70, HyperOS 4 bản nội địa Trung Quốc, cắm cổng USB máy tính. **Chưa thử với củ sạc nhanh và các máy khác.**

## Cài đặt (Windows)

**1. Chuẩn bị điện thoại**

- Vào *Settings → About phone*, bấm 7 lần vào *OS version*.
- Vào *Additional settings → Developer options*, bật **USB debugging** và **Install via USB**.

**2. Tải app**

Tải file `miWatt-v1.0.zip` ở trang [Releases](https://github.com/phanan04/mi-watt/releases/latest) rồi giải nén.

**3. Cắm điện thoại vào máy tính và nhấp đúp `Cai-dat.bat`**

Trên điện thoại, bấm **Allow** nếu được hỏi. Script tự tải `adb` (nếu máy chưa có), cài app và thêm nút vào Cài đặt nhanh.

Nếu Windows cảnh báo file lạ, chọn *More info → Run anyway*. Nội dung script xem được trong [installer/install.ps1](installer/install.ps1).

Cài xong thì rút cáp, mở Cài đặt nhanh một lần khi **chưa cắm sạc** để app nhận biết cách máy báo dòng điện.

## Đọc số thế nào

- Đây là công suất **thực vào pin**, thấp hơn số ghi trên củ sạc.
- Pin càng gần đầy thì số càng thấp.
- Hiện **0** khi dòng vào pin dưới 0,5W, ví dụ cắm cổng USB máy tính.
- Máy dùng pin hai cell có thể báo thấp hơn thực tế.

## Tự build (dành cho lập trình viên)

Cần JDK 17+ và Android SDK:

```powershell
.\build.ps1 -Jdk "đường-dẫn-JDK" -Sdk "đường-dẫn-Android-SDK"
```

## Gỡ app

*Settings → Apps → miWatt → Uninstall*.