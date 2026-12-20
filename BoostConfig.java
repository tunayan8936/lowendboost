package com.lowendboost;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Cấu hình lưu tại .minecraft/config/lowendboost.json */
public final class BoostConfig {
    private static final Logger LOG = LoggerFactory.getLogger("LowEndBoost");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Bật/tắt toàn bộ mod. */
    public boolean enabled = true;
    /** FPS mong muốn tối thiểu. 0 = tự chọn theo cấu hình máy. */
    public int targetFps = 0;
    /** Số giây đo FPS trung bình trước khi quyết định. */
    public int windowSeconds = 8;
    /** Số giây chờ sau khi vào thế giới (để chunk tải xong mới đo). */
    public int warmupSeconds = 20;
    /** Số giây nghỉ sau mỗi lần đổi mức, tránh đổi liên tục gây giật. */
    public int cooldownSeconds = 12;
    /** Số giây FPS phải dư dả liên tục thì mới nâng chất lượng lại. */
    public int restoreSeconds = 45;
    /** Số mức giảm tối đa (0-8). */
    public int maxLevel = 6;
    /** Khoảng cách hiển thị tối thiểu. 0 = tự chọn. */
    public int minViewDistance = 0;
    /** Khoảng cách mô phỏng tối thiểu. 0 = tự chọn. */
    public int minSimulationDistance = 0;
    public boolean adjustParticles = true;
    public boolean adjustEntityDistance = true;
    public boolean adjustBiomeBlend = true;
    /** Tỷ lệ heap Java được coi là áp lực RAM (0.80 - 0.98). */
    public double heapPressure = 0.93;
    /** Heap phải cao liên tục bao nhiêu giây mới tính là thiếu RAM. */
    public int heapPressureSeconds = 15;
    /** Trả lại cài đặt gốc của bạn khi thoát thế giới / thoát game. */
    public boolean restoreOnLeave = true;

    BoostConfig() {}

    static BoostConfig load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("lowendboost.json");
        BoostConfig cfg = null;
        if (Files.isRegularFile(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                cfg = GSON.fromJson(r, BoostConfig.class);
            } catch (Exception e) {
                LOG.warn("Không đọc được lowendboost.json, dùng cấu hình mặc định.", e);
            }
        }
        if (cfg == null) {
            cfg = new BoostConfig();
        }
        cfg.sanitize();
        save(file, cfg);
        return cfg;
    }

    private void sanitize() {
        boolean lowEnd = Runtime.getRuntime().availableProcessors() <= 4;
        if (targetFps <= 0) targetFps = lowEnd ? 40 : 60;
        if (minViewDistance <= 0) minViewDistance = lowEnd ? 6 : 8;
        if (minSimulationDistance <= 0) minSimulationDistance = lowEnd ? 5 : 6;
        targetFps = clamp(targetFps, 20, 240);
        windowSeconds = clamp(windowSeconds, 3, 60);
        warmupSeconds = clamp(warmupSeconds, 0, 300);
        cooldownSeconds = clamp(cooldownSeconds, 3, 120);
        restoreSeconds = clamp(restoreSeconds, 10, 600);
        maxLevel = clamp(maxLevel, 0, 8);
        minViewDistance = clamp(minViewDistance, 2, 32);
        minSimulationDistance = clamp(minSimulationDistance, 5, 32);
        heapPressure = Math.max(0.80, Math.min(0.98, heapPressure));
        heapPressureSeconds = clamp(heapPressureSeconds, 5, 120);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void save(Path file, BoostConfig cfg) {
        try {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(cfg, w);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOG.warn("Không ghi được lowendboost.json", e);
        }
    }
}
