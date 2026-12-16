package com.glass.client.util;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Tracks the local player's attacks (including automated ones) for HUD and timing modules. */
public final class CombatTracker {
    private static final List<Consumer<LivingEntity>> LISTENERS = new CopyOnWriteArrayList<>();
    public static volatile LivingEntity lastTarget;
    public static volatile long lastAttackMs;

    private CombatTracker() {}

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player && entity instanceof LivingEntity le) {
                lastTarget = le;
                lastAttackMs = System.currentTimeMillis();
                for (Consumer<LivingEntity> c : LISTENERS) c.accept(le);
            }
            return ActionResult.PASS;
        });
    }

    public static void addListener(Consumer<LivingEntity> c) { LISTENERS.add(c); }
    public static void removeListener(Consumer<LivingEntity> c) { LISTENERS.remove(c); }
}
