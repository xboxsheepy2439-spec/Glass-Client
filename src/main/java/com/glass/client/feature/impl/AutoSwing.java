package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.glass.client.setting.BooleanSetting;
import com.glass.client.setting.DoubleSetting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

/** Attacks the entity under the crosshair at a configurable interval (sandbox testing). */
public class AutoSwing extends Feature {
    private final DoubleSetting interval = add(new DoubleSetting("Interval (ticks)", 10.0, 1.0, 40.0, 1.0));
    private final BooleanSetting syncCooldown = add(new BooleanSetting("Sync Cooldown", true));
    private int timer;

    public AutoSwing() { super("AutoSwing", "Attacks the crosshair entity on an interval.", Category.COMBAT); }

    @Override
    protected void onEnable() {
        timer = 0;
        listen(TickEvent.class, e -> {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.interactionManager == null || mc.currentScreen != null) return;
            if (timer > 0) timer--;
            if (!(mc.crosshairTarget instanceof EntityHitResult hit)) return;
            Entity target = hit.getEntity();
            if (!(target instanceof LivingEntity) || !target.isAlive()) return;
            if (timer > 0) return;
            if (syncCooldown.get() && p.getAttackCooldownProgress(0.5f) < 1.0f) return;

            mc.interactionManager.attackEntity(p, target);
            p.swingHand(Hand.MAIN_HAND);
            timer = interval.asInt();
        });
    }
}
