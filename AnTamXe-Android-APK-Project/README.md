# An Tâm Xe — Ứng dụng giảm say xe cho Android (Vehicle Motion Cues)

Ứng dụng sử dụng cảm biến gia tốc tuyến tính + con quay hồi chuyển để vẽ các chấm tham chiếu chuyển động **đè lên trên tất cả các ứng dụng khác** (`SYSTEM_ALERT_WINDOW` + `FLAG_NOT_TOUCHABLE`), giúp mắt và tai trong đồng bộ tín hiệu khi đi ô tô hoặc xe khách.

## Cách 1: Tự động tạo file .APK bằng GitHub Actions (Không cần cài Android Studio)

1. Giải nén file `.zip` này thành một thư mục.
2. Tạo một Repository mới trên GitHub (miễn phí) và tải toàn bộ các tệp (bao gồm cả thư mục ẩn `.github/workflows/build-apk.yml`) lên nhánh `main`.
3. Vào tab **Actions** trên GitHub -> chọn workflow **Build Android APK** -> chờ khoảng 2 phút.
4. Tải file **AnTamXe-debug-apk.zip** ở mục **Artifacts**, giải nén lấy `app-debug.apk`, chép sang điện thoại Android và cài đặt.

## Cách 2: Biên dịch trực tiếp bằng Android Studio

1. Mở Android Studio -> chọn **Open** -> trỏ tới thư mục dự án đã giải nén.
2. Chờ Gradle Sync hoàn tất.
3. Chọn menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. File cài đặt nằm tại: `app/build/outputs/apk/debug/app-debug.apk`.

## Cấp quyền lần đầu trên điện thoại Android

- Mở app **An Tâm Xe** -> bấm **Mở cài đặt cấp quyền** -> bật **"Hiển thị trên ứng dụng khác"** (Display over other apps).
- Quay lại app và bật công tắc **Lớp phủ chống say xe**, hoặc kéo thanh thông báo Android xuống và thêm ô **Giảm say xe** vào Quick Settings để bật/tắt nhanh bất kỳ lúc nào.
