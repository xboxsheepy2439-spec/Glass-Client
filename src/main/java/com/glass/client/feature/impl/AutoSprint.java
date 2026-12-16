package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.glass.client.setting.BooleanSetting;
import net.minecraft.client.network.ClientPlayerEntity;

public class AutoSprint extends Feature {
    private final BooleanSetting omni = add(new BooleanSetting("Omni-Directional", false));

    public AutoSprint() { super("AutoSprint", "Automatically sprints while moving.", Category.MOVEMENT); }

    @Override
    protected void onEnable() {
        listen(TickEvent.class, e -> {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            boolean moving = omni.get()
                    ? (p.input.getMovementInput().length() > 0)
                    : p.input.playerInput.forward() && !p.input.playerInput.backward();
            if (moving && !p.isSneaking() && !p.horizontalCollision && p.getHungerManager().getFoodLevel() > 6) {
                p.setSprinting(true);
            }
        });
    }
}
