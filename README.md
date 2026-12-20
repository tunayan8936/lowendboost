# LowEnd Boost (Fabric 1.21.11, client)

Mod tự cân bằng chất lượng hình ảnh để giữ FPS ổn định trên máy yếu
(Pentium G6450, 4GB RAM). Hoạt động cùng VulkanMod + Beryl + FerriteCore và các mod tối ưu khác.

## Cách có file mod (chọn 1 trong 2)
**Cách A - trên máy bạn (Windows):**
1. Cài JDK 21 (https://adoptium.net), giải nén zip này.
2. Bấm đúp `BUILD.bat`, chờ vài phút (lần đầu tải khoảng vài trăm MB).
3. Lấy file `lowendboost-1.0.0.jar` xuất hiện cạnh `BUILD.bat`, bỏ vào thư mục `mods` của Minecraft.

**Cách B - không cần cài gì (GitHub):**
1. Tạo repo mới trên GitHub, upload toàn bộ thư mục này (giữ nguyên `.github`).
2. Vào tab Actions, đợi job `build` chạy xong, tải artifact `lowendboost-jar`, giải nén lấy file .jar.

Yêu cầu khi chơi: Fabric Loader, Fabric API cho 1.21.11. Chỉ cần bỏ jar vào `mods`, không cần cấu hình gì.
Nếu Gradle báo phiên bản không tồn tại, cập nhật `gradle.properties` theo https://fabricmc.net/develop.

## Mod làm gì
Mỗi giây đo FPS trung bình. Nếu thấp hơn mục tiêu (mặc định 40 trên máy ≤4 luồng) hoặc heap Java quá đầy,
mod hạ dần theo 6 mức: khoảng cách hiển thị, khoảng cách mô phỏng, khoảng cách thực thể, hạt (particles),
hòa trộn bioma. Khi FPS dư dả liên tục, mod nâng lại từng mức. Thoát thế giới/thoát game thì trả lại
đúng cài đặt gốc của bạn.

## Vì sao không xung đột
- Không dùng Mixin, không gọi class của mod khác, chỉ dùng cài đặt vanilla và sự kiện Fabric API.
- Mọi thứ chạy trên luồng client, không tạo luồng riêng.
- Nếu bạn hoặc mod khác đổi cài đặt, mod tôn trọng giá trị đó và bắt đầu lại từ mức 0.
- Mọi lỗi đều được bắt: mod tự tắt và trả cài đặt gốc, không làm crash game.
- Tạm dừng khi đang mở menu/chat hoặc cửa sổ mất focus.

## Giới hạn (nói thẳng)
- Mod KHÔNG tăng tốc tải chunk và KHÔNG có AI tạo khung hình: làm hai việc đó phải Mixin vào bên trong
  VulkanMod/Sodium, rất dễ xung đột và hỏng khi cập nhật.
- Nếu game crash đột ngột lúc đang hạ mức, `options.txt` có thể giữ giá trị đã hạ; chỉnh lại trong Video Settings.
- Mod chưa được biên dịch và chạy thử trong môi trường tạo ra nó. Nếu build lỗi, gửi log để sửa.
- Mod trùng chức năng (tự đổi render distance) có thể "giằng co" với mod này; tắt một trong hai.

## Tham số JVM gợi ý cho 4GB RAM (đặt trong launcher, không thuộc mod)
`-Xms1G -Xmx2G -XX:+UseG1GC -XX:MaxGCPauseMillis=50`

## Cấu hình
`.minecraft/config/lowendboost.json` (tạo tự động ở lần chạy đầu): targetFps, minViewDistance,
minSimulationDistance, maxLevel, enabled...
