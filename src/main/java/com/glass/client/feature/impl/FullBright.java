package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/** Client-side night vision. */
public class FullBright extends Feature {
    private boolean added;

    public FullBright() { super("FullBright", "Maximum brightness via client-side night vision.", Category.VISUALS); }

    @Override
    protected void onEnable() {
        added = false;
        listen(TickEvent.class, e -> {
            if (mc.player == null) return;
            if (!mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 100000, 0, false, false, false));
                added = true;
            }
        });
    }

    @Override
    protected void onDisable() {
        if (mc.player != null && added) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        added = false;
    }
}
