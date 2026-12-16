package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.glass.client.setting.DoubleSetting;
import net.minecraft.client.network.ClientPlayerEntity;

/** Client-side flight capability toggle (intended for single-player sandbox testing). */
public class CreativeFlight extends Feature {
    private final DoubleSetting speed = add(new DoubleSetting("Speed", 1.0, 0.5, 5.0, 0.1));
    private boolean hadFlight;

    public CreativeFlight() { super("CreativeFlight", "Enables client-side flight with a speed multiplier.", Category.MOVEMENT); }

    @Override
    protected void onEnable() {
        if (mc.player != null) hadFlight = mc.player.getAbilities().allowFlying;
        listen(TickEvent.class, e -> {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            p.getAbilities().allowFlying = true;
            p.getAbilities().setFlySpeed(0.05f * speed.asFloat());
        });
    }

    @Override
    protected void onDisable() {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        p.getAbilities().setFlySpeed(0.05f);
        if (!hadFlight && !p.isCreative() && !p.isSpectator()) {
            p.getAbilities().allowFlying = false;
            p.getAbilities().flying = false;
        }
    }

    @Override public String getHudSuffix() { return String.format("%.1fx", speed.get()); }
}
