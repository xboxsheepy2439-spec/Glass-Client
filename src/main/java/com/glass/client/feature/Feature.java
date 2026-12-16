package com.glass.client.feature;

import com.glass.client.event.Event;
import com.glass.client.event.EventBus;
import com.glass.client.setting.Setting;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class Feature {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private int keybind = GLFW.GLFW_KEY_UNKNOWN;
    private boolean active;
    private boolean hudVisible = true;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<EventBus.Subscription> subscriptions = new ArrayList<>();

    protected Feature(String name, String description, Category category) {
        this.name = name; this.description = description; this.category = category;
    }

    protected <S extends Setting<?>> S add(S s) { settings.add(s); return s; }

    /** Subscribe to an event; automatically removed when the feature is disabled. */
    protected <T extends Event> void listen(Class<T> type, Consumer<T> handler) {
        subscriptions.add(EventBus.INSTANCE.subscribe(type, handler));
    }

    /** Register listeners here; called on every enable. */
    protected void onEnable() {}
    protected void onDisable() {}

    public final void setActive(boolean on) {
        if (on == active) return;
        active = on;
        if (on) onEnable();
        else {
            subscriptions.forEach(EventBus.INSTANCE::unsubscribe);
            subscriptions.clear();
            onDisable();
        }
    }

    public final void toggle() { setActive(!active); }

    /** Extra text shown after the name in the HUD list (e.g. current mode). */
    public String getHudSuffix() { return ""; }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public int getKeybind() { return keybind; }
    public void setKeybind(int k) { this.keybind = k; }
    public boolean isActive() { return active; }
    public boolean isHudVisible() { return hudVisible; }
    public void setHudVisible(boolean v) { this.hudVisible = v; }
    public List<Setting<?>> getSettings() { return settings; }
}
