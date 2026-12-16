package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.glass.client.setting.DoubleSetting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

public class TotemReplenish extends Feature {
    private final DoubleSetting health = add(new DoubleSetting("Health Threshold", 10.0, 1.0, 20.0, 1.0));
    private final DoubleSetting delay = add(new DoubleSetting("Delay (ticks)", 2.0, 0.0, 20.0, 1.0));
    private int cooldown;

    public TotemReplenish() { super("TotemReplenish", "Moves a totem into the off-hand when needed.", Category.COMBAT); }

    @Override
    protected void onEnable() {
        cooldown = 0;
        listen(TickEvent.class, e -> {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.interactionManager == null) return;
            if (cooldown > 0) { cooldown--; return; }
            if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
            if (p.getHealth() + p.getAbsorptionAmount() > health.get()) return;

            PlayerScreenHandler h = p.playerScreenHandler;
            for (int i = 9; i <= 44; i++) {
                if (h.getSlot(i).getStack().isOf(Items.TOTEM_OF_UNDYING)) {
                    // SWAP with button 40 = off-hand
                    mc.interactionManager.clickSlot(h.syncId, i, 40, SlotActionType.SWAP, p);
                    cooldown = delay.asInt();
                    return;
                }
            }
        });
    }
}
