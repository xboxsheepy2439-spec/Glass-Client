package com.glass.client;

import com.glass.client.config.ConfigManager;
import com.glass.client.event.EventBus;
import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.KeybindPoller;
import com.glass.client.feature.FeatureManager;
import com.glass.client.event.events.Render3DEvent;
import com.glass.client.gui.GlassHudRenderer;
import com.glass.client.util.CombatTracker;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GlassClient implements ClientModInitializer {
    public static final String NAME = "Glass";
    public static final String VERSION = "1.0.0";
    public static final Logger LOGGER = LoggerFactory.getLogger("glassclient");

    private static final FeatureManager FEATURES = new FeatureManager();
    private static final ConfigManager CONFIG = new ConfigManager();

    public static FeatureManager features() { return FEATURES; }
    public static ConfigManager config() { return CONFIG; }

    @Override
    public void onInitializeClient() {
        FEATURES.init();
        CONFIG.load();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KeybindPoller.poll(client);
            if (client.player != null && client.world != null) EventBus.INSTANCE.post(TickEvent.INSTANCE);
        });
        HudRenderCallback.EVENT.register(GlassHudRenderer::render);
        CombatTracker.init();
        WorldRenderEvents.END_MAIN.register(ctx -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null) return;
            float td = mc.getRenderTickCounter().getTickProgress(false);
            EventBus.INSTANCE.post(new Render3DEvent(ctx.matrices(), ctx.consumers(), td));
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CONFIG.save());
        LOGGER.info("{} {} initialised with {} features", NAME, VERSION, FEATURES.getAll().size());
    }
}
