package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.glass.client.setting.DoubleSetting;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;

public class StepAssist extends Feature {
    private final DoubleSetting height = add(new DoubleSetting("Height", 1.0, 0.6, 2.5, 0.1));

    public StepAssist() { super("StepAssist", "Raises the step-height attribute.", Category.MOVEMENT); }

    @Override
    protected void onEnable() {
        listen(TickEvent.class, e -> {
            if (mc.player == null) return;
            EntityAttributeInstance inst = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (inst != null && inst.getBaseValue() != height.get()) inst.setBaseValue(height.get());
        });
    }

    @Override
    protected void onDisable() {
        if (mc.player == null) return;
        EntityAttributeInstance inst = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (inst != null) inst.setBaseValue(0.6);
    }

    @Override public String getHudSuffix() { return String.format("%.1f", height.get()); }
}
