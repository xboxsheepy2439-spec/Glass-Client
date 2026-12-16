package com.glass.client.util;

import net.minecraft.client.MinecraftClient;

/** Automation-heavy combat modules only run in single-player worlds (their purpose is local testing). */
public final class Sandbox {
    private Sandbox() {}
    public static boolean allowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.isInSingleplayer();
    }
}
