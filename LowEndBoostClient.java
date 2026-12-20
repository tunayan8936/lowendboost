package com.lowendboost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/**
 * Điểm vào của mod. Chỉ dùng sự kiện công khai của Fabric API,
 * hoàn toàn không dùng Mixin nên không thể xung đột mã với VulkanMod, Beryl,
 * Sodium, FerriteCore, Lithium, ModernFix, ImmediatelyFast...
 */
public final class LowEndBoostClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BoostConfig cfg = BoostConfig.load();
        QualityGovernor governor = new QualityGovernor(cfg);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> governor.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> governor.onDisconnect(client));
        ClientTickEvents.END_CLIENT_TICK.register(governor::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(governor::onStopping);
    }
}
