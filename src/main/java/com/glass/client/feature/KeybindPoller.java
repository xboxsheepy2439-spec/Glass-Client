package com.glass.client.feature;

import com.glass.client.GlassClient;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/** Edge-detected GLFW polling for feature keybinds (avoids fragile Keyboard mixins across versions). */
public final class KeybindPoller {
    private static final Set<Integer> down = new HashSet<>();

    private KeybindPoller() {}

    public static void poll(MinecraftClient mc) {
        long window = mc.getWindow().getHandle();
        for (Feature f : GlassClient.features().getAll()) {
            int key = f.getKeybind();
            if (key <= 0) continue;
            boolean pressed = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
            if (pressed && down.add(key)) {
                if (mc.currentScreen == null && mc.player != null) f.toggle();
            } else if (!pressed) {
                down.remove(key);
            }
        }
    }
}
