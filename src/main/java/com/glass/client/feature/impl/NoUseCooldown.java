package com.glass.client.feature.impl;

import com.glass.client.event.events.TickEvent;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.glass.client.mixin.MinecraftClientAccessor;

public class NoUseCooldown extends Feature {
    public NoUseCooldown() { super("NoUseCooldown", "Removes the client-side item use / block placement delay.", Category.PLAYER); }

    @Override
    protected void onEnable() {
        listen(TickEvent.class, e -> ((MinecraftClientAccessor) mc).glass$setItemUseCooldown(0));
    }
}
