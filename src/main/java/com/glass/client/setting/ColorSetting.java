package com.glass.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.awt.Color;

/** Stores color as ARGB int. Provides HSB + alpha accessors for the picker. */
public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, int argb) { super(name, argb); }

    public static ColorSetting rgb(String name, int rgb, float alpha) {
        return new ColorSetting(name, ((int) (alpha * 255) & 0xFF) << 24 | (rgb & 0xFFFFFF));
    }

    public int alpha() { return value >>> 24; }
    public float[] hsb() {
        return Color.RGBtoHSB((value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF, null);
    }

    public void setHsba(float h, float s, float b, float a) {
        int rgb = Color.HSBtoRGB(h, s, b) & 0xFFFFFF;
        value = ((int) (Math.max(0, Math.min(1, a)) * 255) << 24) | rgb;
    }

    public float r() { return ((value >> 16) & 0xFF) / 255f; }
    public float g() { return ((value >> 8) & 0xFF) / 255f; }
    public float b() { return (value & 0xFF) / 255f; }
    public float a() { return (value >>> 24) / 255f; }

    @Override public JsonElement toJson() { return new JsonPrimitive(String.format("#%08X", value)); }
    @Override public void fromJson(JsonElement e) {
        if (!e.isJsonPrimitive()) return;
        try { value = (int) Long.parseLong(e.getAsString().replace("#", ""), 16); } catch (NumberFormatException ignored) {}
    }
}
