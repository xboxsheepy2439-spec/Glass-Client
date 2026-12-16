package com.glass.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * 2D glass drawing helpers built on DrawContext only (no custom GL state), so they are stable
 * across versions. The frosted look relies on vanilla's menu background blur plus a dark acrylic fill.
 */
public final class Render2DUtil {
    /** Global alpha multiplier applied to every draw call (used for fade animations). */
    public static float alphaMul = 1f;

    private Render2DUtil() {}

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    public static int a(int argb) {
        if (alphaMul >= 0.999f) return argb;
        int al = Math.round(((argb >>> 24) & 0xFF) * alphaMul);
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int withAlpha(int rgb, float alpha) {
        return ((int) (AnimationUtil.clamp(alpha, 0, 1) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = AnimationUtil.clamp(t, 0, 1);
        int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
        int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
        int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void fill(DrawContext c, int x1, int y1, int x2, int y2, int color) {
        if (x2 <= x1 || y2 <= y1) return;
        int col = a(color);
        if ((col >>> 24) == 0) return;
        c.fill(x1, y1, x2, y2, col);
    }

    /** Filled rounded rectangle with anti-aliased corner edge pixels. */
    public static void roundedRect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { fill(c, x, y, x + w, y + h, color); return; }
        fill(c, x, y + r, x + w, y + h - r, color);
        int baseA = color >>> 24;
        int rgb = color & 0xFFFFFF;
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double dx = Math.sqrt(r * (double) r - dy * dy);
            int full = (int) Math.floor(dx);
            int inset = r - full;
            fill(c, x + inset, y + i, x + w - inset, y + i + 1, color);
            fill(c, x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
            double frac = dx - full;
            if (inset >= 1 && frac > 0.05) {
                int edge = (Math.round((float) (baseA * frac)) << 24) | rgb;
                fill(c, x + inset - 1, y + i, x + inset, y + i + 1, edge);
                fill(c, x + w - inset, y + i, x + w - inset + 1, y + i + 1, edge);
                fill(c, x + inset - 1, y + h - 1 - i, x + inset, y + h - i, edge);
                fill(c, x + w - inset, y + h - 1 - i, x + w - inset + 1, y + h - i, edge);
            }
        }
    }

    private static int grad(int c1, int c2, float t) { return lerpColor(c1, c2, t); }

    /** 1px rounded hairline whose colour fades from c1 (top-left) to c2 (bottom-right). */
    public static void roundedOutline(DrawContext c, int x, int y, int w, int h, int r, int c1, int c2) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        float d = Math.max(1, w + h);
        for (int px = x + r; px < x + w - r; px += 4) {
            int px2 = Math.min(px + 4, x + w - r);
            fill(c, px, y, px2, y + 1, grad(c1, c2, (px - x) / d));
            fill(c, px, y + h - 1, px2, y + h, grad(c1, c2, (px - x + h) / d));
        }
        for (int py = y + r; py < y + h - r; py += 4) {
            int py2 = Math.min(py + 4, y + h - r);
            fill(c, x, py, x + 1, py2, grad(c1, c2, (py - y) / d));
            fill(c, x + w - 1, py, x + w, py2, grad(c1, c2, (w + py - y) / d));
        }
        int prev = r;
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double dx = Math.sqrt(r * (double) r - dy * dy);
            int inset = r - (int) Math.round(dx);
            int end = Math.max(prev, inset + 1);
            fill(c, x + inset, y + i, x + end, y + i + 1, grad(c1, c2, (inset + i) / d));
            fill(c, x + w - end, y + i, x + w - inset, y + i + 1, grad(c1, c2, (w - inset + i) / d));
            fill(c, x + inset, y + h - 1 - i, x + end, y + h - i, grad(c1, c2, (inset + h - 1 - i) / d));
            fill(c, x + w - end, y + h - 1 - i, x + w - inset, y + h - i, grad(c1, c2, (w - inset + h - 1 - i) / d));
            prev = inset;
        }
    }

    /** Soft drop shadow made of fading outline rings drawn outside the shape. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int r, int rings) {
        for (int i = 1; i <= rings; i++) {
            float al = 0.12f * (1f - (i - 1f) / rings);
            int col = withAlpha(0x000000, al);
            roundedOutline(c, x - i, y - i, w + 2 * i, h + 2 * i, r + i, col, col);
        }
    }

    public static void glassPanel(DrawContext c, int x, int y, int w, int h, int r) {
        shadow(c, x, y, w, h, r, 5);
        roundedRect(c, x, y, w, h, r, Theme.BASE);
        int sheen = a(0x12FFFFFF);
        if ((sheen >>> 24) > 0) c.fillGradient(x + r, y + 1, x + w - r, y + 1 + Math.max(2, h / 5), sheen, a(0x00FFFFFF));
        roundedOutline(c, x, y, w, h, r, Theme.BORDER_TL, Theme.BORDER_BR);
    }

    public static void glassPill(DrawContext c, int x, int y, int w, int h, int r) {
        shadow(c, x, y, w, h, r, 2);
        roundedRect(c, x, y, w, h, r, Theme.BASE);
        roundedOutline(c, x, y, w, h, r, Theme.BORDER_TL, Theme.BORDER_BR);
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        int col = a(color);
        if ((col >>> 24) == 0) return;
        c.drawText(mc().textRenderer, s, x, y, col, false);
    }

    public static int width(String s) { return mc().textRenderer.getWidth(s); }
}
