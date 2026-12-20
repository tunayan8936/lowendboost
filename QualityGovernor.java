package com.lowendboost;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.ParticlesMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bộ điều chỉnh chất lượng tự động.
 *
 * Mọi thứ chạy trên luồng client (END_CLIENT_TICK), không có luồng riêng nên
 * không có race condition. Mọi ngoại lệ đều bị bắt: nếu có lỗi, mod tự tắt và
 * trả lại cài đặt gốc thay vì làm crash game.
 */
final class QualityGovernor {
    private static final Logger LOG = LoggerFactory.getLogger("LowEndBoost");

    /** Ảnh chụp các cài đặt mà mod có thể thay đổi. */
    private record Snapshot(int view, int sim, double entity, ParticlesMode particles, int blend) {
        static Snapshot read(GameOptions o) {
            return new Snapshot(
                    o.getViewDistance().getValue(),
                    o.getSimulationDistance().getValue(),
                    o.getEntityDistanceScaling().getValue(),
                    o.getParticles().getValue(),
                    o.getBiomeBlendRadius().getValue());
        }

        /** Giữ giá trị của người dùng ở những mục họ vừa tự đổi, các mục khác giữ nguyên gốc. */
        static Snapshot merge(Snapshot base, Snapshot applied, Snapshot now) {
            return new Snapshot(
                    now.view() != applied.view() ? now.view() : base.view(),
                    now.sim() != applied.sim() ? now.sim() : base.sim(),
                    Double.compare(now.entity(), applied.entity()) != 0 ? now.entity() : base.entity(),
                    now.particles() != applied.particles() ? now.particles() : base.particles(),
                    now.blend() != applied.blend() ? now.blend() : base.blend());
        }
    }

    private final BoostConfig cfg;
    private boolean failed;

    private Snapshot base;     // cài đặt gốc của người dùng
    private Snapshot applied;  // giá trị mod đã ghi lần cuối (null khi đang ở mức 0)
    private int level;

    private int tickInSecond;
    private int secondsSinceJoin;
    private int cooldown;
    private int heapHighSeconds;
    private int calmSeconds;
    private int restoreBackoff = 1;
    private boolean lastWasRaise;
    private int secondsSinceRaise = 1000;

    private final int[] ring = new int[60];
    private int ringCount;
    private int ringPos;

    QualityGovernor(BoostConfig cfg) {
        this.cfg = cfg;
    }

    // ---------------------------------------------------------------- sự kiện

    void onJoin() {
        reset();
    }

    void onDisconnect(MinecraftClient client) {
        if (cfg.restoreOnLeave) {
            restore(client);
        }
        reset();
    }

    void onStopping(MinecraftClient client) {
        restore(client);
        reset();
    }

    void tick(MinecraftClient client) {
        if (failed || !cfg.enabled) {
            return;
        }
        try {
            doTick(client);
        } catch (Throwable t) {
            failed = true;
            LOG.error("LowEnd Boost gặp lỗi và đã tự tắt để bảo vệ game.", t);
            restore(client);
        }
    }

    // ---------------------------------------------------------------- logic chính

    private void doTick(MinecraftClient client) {
        if (client.world == null || client.player == null || client.options == null) {
            return;
        }
        // Không đụng vào cài đặt khi đang mở menu/chat hoặc cửa sổ không được focus.
        if (client.currentScreen != null || !client.isWindowFocused()) {
            return;
        }
        GameOptions o = client.options;
        Snapshot now = Snapshot.read(o);

        if (level == 0 || applied == null) {
            base = now;
            applied = null;
        } else if (!now.equals(applied)) {
            // Người dùng hoặc một mod khác vừa đổi cài đặt: tôn trọng và bắt đầu lại từ mức 0.
            base = Snapshot.merge(base, applied, now);
            level = 0;
            write(o, base);
            applied = null;
            clearWindow();
            cooldown = cfg.cooldownSeconds;
            calmSeconds = 0;
            return;
        }

        if (++tickInSecond < 20) {
            return;
        }
        tickInSecond = 0;
        onSecond(client, o);
    }

    private void onSecond(MinecraftClient client, GameOptions o) {
        secondsSinceJoin++;
        if (secondsSinceRaise < 1000) {
            secondsSinceRaise++;
        }

        Runtime rt = Runtime.getRuntime();
        double heap = (double) (rt.totalMemory() - rt.freeMemory()) / (double) rt.maxMemory();
        heapHighSeconds = heap > cfg.heapPressure ? heapHighSeconds + 1 : 0;

        if (secondsSinceJoin <= cfg.warmupSeconds) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        ring[ringPos] = client.getCurrentFps();
        ringPos = (ringPos + 1) % ring.length;
        if (ringCount < ring.length) {
            ringCount++;
        }
        if (ringCount < cfg.windowSeconds) {
            return;
        }

        double avg = average(cfg.windowSeconds);
        double target = effectiveTarget(o);
        boolean heapBad = heapHighSeconds >= cfg.heapPressureSeconds;

        if ((avg < target || heapBad) && level < cfg.maxLevel) {
            if (lastWasRaise && secondsSinceRaise < 180) {
                // Vừa nâng lên đã tụt lại: lần sau chờ lâu hơn để khỏi dao động.
                restoreBackoff = Math.min(restoreBackoff * 2, 8);
            }
            lastWasRaise = false;
            setLevel(o, level + 1);
            return;
        }

        boolean calm = level > 0 && avg > target * 1.4 && heap < 0.80;
        calmSeconds = calm ? calmSeconds + 1 : 0;
        if (calm && calmSeconds >= cfg.restoreSeconds * restoreBackoff) {
            lastWasRaise = true;
            secondsSinceRaise = 0;
            setLevel(o, level - 1);
        }
    }

    /** Nếu người dùng giới hạn FPS thấp (vd 30) thì không coi việc chạm trần là "FPS thấp". */
    private double effectiveTarget(GameOptions o) {
        double t = cfg.targetFps;
        int cap = o.getMaxFps().getValue();
        if (cap > 0 && cap < 260) {
            t = Math.min(t, cap * 0.85);
        }
        return t;
    }

    private double average(int n) {
        int count = Math.min(n, ringCount);
        long sum = 0;
        for (int i = 0; i < count; i++) {
            int idx = (ringPos - 1 - i + ring.length * 2) % ring.length;
            sum += ring[idx];
        }
        return count == 0 ? 0.0 : (double) sum / count;
    }

    private void setLevel(GameOptions o, int newLevel) {
        level = Math.max(0, Math.min(cfg.maxLevel, newLevel));
        Snapshot target = targetFor(base, level);
        write(o, target);
        applied = level == 0 ? null : Snapshot.read(o);
        cooldown = cfg.cooldownSeconds;
        calmSeconds = 0;
        heapHighSeconds = 0;
        clearWindow();
        LOG.info("Mức chất lượng: {} (view={}, sim={})", level, target.view(), target.sim());
    }

    private Snapshot targetFor(Snapshot b, int lvl) {
        if (lvl <= 0) {
            return b;
        }
        int view = Math.min(b.view(), Math.max(cfg.minViewDistance, b.view() - 2 * lvl));
        int sim = Math.min(b.sim(), Math.max(cfg.minSimulationDistance, b.sim() - lvl));

        double entity = b.entity();
        if (cfg.adjustEntityDistance) {
            entity = Math.min(b.entity(), Math.max(0.5, b.entity() - 0.15 * lvl));
        }

        ParticlesMode particles = b.particles();
        if (cfg.adjustParticles) {
            int want = lvl >= 4 ? 2 : (lvl >= 2 ? 1 : 0);
            int idx = Math.min(Math.max(particles.ordinal(), want), ParticlesMode.values().length - 1);
            particles = ParticlesMode.values()[idx];
        }

        int blend = b.blend();
        if (cfg.adjustBiomeBlend) {
            blend = lvl >= 5 ? 0 : (lvl >= 3 ? Math.min(blend, 1) : blend);
        }
        return new Snapshot(view, sim, entity, particles, blend);
    }

    /** Chỉ ghi khi giá trị thật sự khác, để không kích hoạt việc dựng lại chunk vô ích. */
    private void write(GameOptions o, Snapshot t) {
        if (o.getViewDistance().getValue() != t.view()) {
            o.getViewDistance().setValue(t.view());
        }
        if (o.getSimulationDistance().getValue() != t.sim()) {
            o.getSimulationDistance().setValue(t.sim());
        }
        if (Double.compare(o.getEntityDistanceScaling().getValue(), t.entity()) != 0) {
            o.getEntityDistanceScaling().setValue(t.entity());
        }
        if (o.getParticles().getValue() != t.particles()) {
            o.getParticles().setValue(t.particles());
        }
        if (o.getBiomeBlendRadius().getValue() != t.blend()) {
            o.getBiomeBlendRadius().setValue(t.blend());
        }
    }

    // ---------------------------------------------------------------- trạng thái

    private void restore(MinecraftClient client) {
        try {
            if (level > 0 && base != null && client != null && client.options != null) {
                write(client.options, base);
                client.options.write();
            }
        } catch (Throwable t) {
            LOG.warn("Không trả lại được cài đặt gốc.", t);
        }
        level = 0;
        applied = null;
    }

    private void clearWindow() {
        ringCount = 0;
        ringPos = 0;
    }

    private void reset() {
        base = null;
        applied = null;
        level = 0;
        tickInSecond = 0;
        secondsSinceJoin = 0;
        cooldown = 0;
        heapHighSeconds = 0;
        calmSeconds = 0;
        restoreBackoff = 1;
        lastWasRaise = false;
        secondsSinceRaise = 1000;
        clearWindow();
    }
}
