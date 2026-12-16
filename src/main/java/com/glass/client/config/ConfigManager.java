package com.glass.client.config;

import com.glass.client.GlassClient;
import com.glass.client.feature.Feature;
import com.glass.client.setting.Setting;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("glassclient.json");

    /** HUD element positions, keyed by element id: [x, y]. */
    public final JsonObject hudPositions = new JsonObject();

    public void save() {
        JsonObject root = new JsonObject();
        JsonObject feats = new JsonObject();
        for (Feature f : GlassClient.features().getAll()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", f.isActive());
            o.addProperty("keybind", f.getKeybind());
            o.addProperty("hud", f.isHudVisible());
            JsonObject s = new JsonObject();
            for (Setting<?> st : f.getSettings()) s.add(st.getName(), st.toJson());
            o.add("settings", s);
            feats.add(f.getName(), o);
        }
        root.add("features", feats);
        root.add("hud", hudPositions);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(root));
        } catch (IOException e) {
            GlassClient.LOGGER.error("Failed to save config", e);
        }
    }

    public void load() {
        if (!Files.exists(file)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject feats = root.has("features") ? root.getAsJsonObject("features") : new JsonObject();
            for (Feature f : GlassClient.features().getAll()) {
                if (!feats.has(f.getName())) continue;
                JsonObject o = feats.getAsJsonObject(f.getName());
                if (o.has("keybind")) f.setKeybind(o.get("keybind").getAsInt());
                if (o.has("hud")) f.setHudVisible(o.get("hud").getAsBoolean());
                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting<?> st : f.getSettings()) if (s.has(st.getName())) st.fromJson(s.get(st.getName()));
                }
                if (o.has("enabled")) f.setActive(o.get("enabled").getAsBoolean());
            }
            if (root.has("hud")) root.getAsJsonObject("hud").entrySet().forEach(e -> hudPositions.add(e.getKey(), e.getValue()));
        } catch (Exception e) {
            GlassClient.LOGGER.error("Failed to load config", e);
        }
    }

    public int[] getPos(String id, int dx, int dy) {
        if (hudPositions.has(id)) {
            try {
                JsonArray a = hudPositions.getAsJsonArray(id);
                return new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()};
            } catch (Exception ignored) {}
        }
        return new int[]{dx, dy};
    }

    public void setPos(String id, int x, int y) {
        JsonArray a = new JsonArray();
        a.add(x);
        a.add(y);
        hudPositions.add(id, a);
    }
}
