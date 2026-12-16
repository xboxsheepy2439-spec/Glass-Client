package com.glass.client.feature.impl;

import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/** Spawns a client-side clone of the local player in front of you (visible only to you). */
public class DummyEntity extends Feature {
    private OtherClientPlayerEntity dummy;

    public DummyEntity() { super("DummyEntity", "Spawns a client-side player clone for local testing.", Category.WORLD); }

    @Override
    protected void onEnable() {
        if (mc.world == null || mc.player == null) return;
        dummy = new OtherClientPlayerEntity(mc.world, new GameProfile(UUID.randomUUID(), mc.player.getGameProfile().name()));
        Vec3d look = mc.player.getRotationVec(1f);
        dummy.refreshPositionAndAngles(mc.player.getX() + look.x * 2.5, mc.player.getY(), mc.player.getZ() + look.z * 2.5,
                mc.player.getYaw() + 180f, 0f);
        dummy.setId(1_000_000 + (int) (Math.random() * 100_000));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
                dummy.equipStack(slot, mc.player.getEquippedStack(slot).copy());
            }
        }
        mc.world.addEntity(dummy);
    }

    @Override
    protected void onDisable() {
        if (dummy != null && mc.world != null) mc.world.removeEntity(dummy.getId(), Entity.RemovalReason.DISCARDED);
        dummy = null;
    }
}
