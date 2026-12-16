package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

/** Middle-click: swap to an ender pearl in the hotbar, throw it, swap back next tick. */
public class QuickPearl extends Feature {
    private boolean wasDown;
    private int restoreSlot = -1;

    public QuickPearl() { super("QuickPearl", "Middle-click to throw an ender pearl from the hotbar.", Category.WORLD); }

    @Override
    protected void onEnable() {
        wasDown = false;
        restoreSlot = -1;
        listen(TickEvent.class, e -> {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.interactionManager == null) return;
            if (restoreSlot >= 0) {
                p.getInventory().setSelectedSlot(restoreSlot);
                restoreSlot = -1;
            }
            boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
            if (down && !wasDown && mc.currentScreen == null) {
                for (int i = 0; i < 9; i++) {
                    if (p.getInventory().getStack(i).isOf(Items.ENDER_PEARL)) {
                        restoreSlot = p.getInventory().getSelectedSlot();
                        p.getInventory().setSelectedSlot(i);
                        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
                        break;
                    }
                }
            }
            wasDown = down;
        });
    }
}
