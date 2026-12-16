package com.glass.client.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
    @Accessor("itemUseCooldown")
    int glass$getItemUseCooldown();

    @Accessor("itemUseCooldown")
    void glass$setItemUseCooldown(int value);
}
