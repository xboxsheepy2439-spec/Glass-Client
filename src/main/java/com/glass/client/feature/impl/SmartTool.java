package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import net.minecraft.block.BlockState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public class SmartTool extends Feature {
    public SmartTool() { super("SmartTool", "Selects the fastest hotbar tool for the targeted block.", Category.PLAYER); }

    @Override
    protected void onEnable() {
        listen(TickEvent.class, e -> {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.world == null || !mc.options.attackKey.isPressed()) return;
            if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

            BlockState state = mc.world.getBlockState(hit.getBlockPos());
            if (state.isAir()) return;

            int best = p.getInventory().getSelectedSlot();
            float bestSpeed = p.getInventory().getStack(best).getMiningSpeedMultiplier(state);
            for (int i = 0; i < 9; i++) {
                ItemStack s = p.getInventory().getStack(i);
                float sp = s.getMiningSpeedMultiplier(state);
                if (sp > bestSpeed) { bestSpeed = sp; best = i; }
            }
            if (best != p.getInventory().getSelectedSlot()) p.getInventory().setSelectedSlot(best);
        });
    }
}
