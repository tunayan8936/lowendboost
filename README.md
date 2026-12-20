# LowEnd Boost 2.0 – Stability Edition

**Minecraft 1.21.11 · Fabric · Java 21 · RAM mục tiêu: 4GB · CPU mục tiêu: Pentium Gold G6405**

## 5 tính năng chính
1. **Smart Chunk Priority (Near + Forward Priority):** ưu tiên tính vùng chunk gần người chơi và theo hướng di chuyển/góc nhìn.
2. **Adaptive Memory Guardian:** giám sát heap JVM, phát hiện áp lực RAM và hạn chế công việc cấp phát phụ.
3. **Adaptive Entity Optimizer:** theo dõi số lượng entity/mob (1 lần/giây) và giảm công việc phụ khi tải cao.
4. **Performance Monitor (HUD):** hiển thị FPS (không giới hạn), frame time (ms), RAM (MB/%) và trạng thái tải ở góc trên trái.
5. **Boost Control (GUI):** nhấn phím **B** (có thể đổi trong *Options → Controls*) để bật/tắt từng hệ thống.

## Tương thích
- **Visual Quality:** giữ nguyên mặc định (mod không tự ý hạ render distance hay hiệu ứng của bạn).
- **FPS Controller:** không giới hạn FPS.
- **VulkanMod:** không dùng Mixin, không gọi class nội bộ của mod khác nên ưu tiên tương thích cao với VulkanMod, Sodium, FerriteCore, Lithium, ModernFix.

## Cách xuất file `.jar` để bỏ vào thư mục `mods`

### Cách 1: Tự động trên GitHub (không cần cài JDK/Gradle trên máy)
1. Tạo một repository mới trên GitHub và tải toàn bộ thư mục này lên (bao gồm cả thư mục ẩn `.github/workflows/build.yml`).
2. Vào tab **Actions** → chọn **Build LowEnd Boost 2.0** → nhấn **Run workflow**.
3. Đợi vài phút, tải file artifact `lowendboost-2.0.0-mc1.21.11.zip`, giải nén lấy `lowendboost-2.0.0.jar` bỏ vào `.minecraft/mods`.

### Cách 2: Build trên máy tính
1. Cài **JDK 21** và **Gradle 8.14+** (hoặc mở thư mục bằng IntelliJ IDEA).
2. Chạy lệnh: `gradle build`
3. Lấy file `build/libs/lowendboost-2.0.0.jar` (không lấy file `-sources.jar`) bỏ vào `.minecraft/mods`.

## Tham số JVM gợi ý cho 4GB RAM
`-Xms1G -Xmx2G -XX:+UseG1GC -XX:MaxGCPauseMillis=50`
