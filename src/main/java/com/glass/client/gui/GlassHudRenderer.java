package com.glass.client.gui;

import com.glass.client.GlassClient;
import com.glass.client.event.EventBus;
import com.glass.client.event.events.Render2DEvent;
import com.glass.client.feature.Feature;
import com.glass.client.render.AnimationUtil;
import com.glass.client.render.AnimationUtil.Anim;
import com.glass.client.render.Render2DUtil;
import com.glass.client.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class GlassHudRenderer {
    /** Last-frame bounds {x, y, w, h}, used for drag editing from the ClickGUI. */
    public static final int[] WM = new int[4];
    public static final int[] LIST = new int[4];

    private static final Map<Feature, Anim> SLIDE = new IdentityHashMap<>();
    private record Entry(Feature f, String name, String suffix, int w, Anim a) {}

    private GlassHudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tc) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null || mc.world == null) return;
        boolean editing = mc.currentScreen instanceof GlassClickGuiScreen;
        if (!editing) AnimationUtil.update();
        float dt = AnimationUtil.dt;
        Render2DUtil.alphaMul = 1f;

        drawWatermark(ctx, mc, editing);
        drawList(ctx, mc, dt, editing);

        Render2DUtil.alphaMul = 1f;
        EventBus.INSTANCE.post(new Render2DEvent(ctx, tc));
    }

    private static void drawWatermark(DrawContext ctx, MinecraftClient mc, boolean editing) {
        int ping = 0;
        if (mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) ping = e.getLatency();
        }
        String name = GlassClient.NAME;
        String rest = " " + GlassClient.VERSION + "  |  " + mc.getCurrentFps() + " fps  |  " + ping + " ms";
        int w = Render2DUtil.width(name) + Render2DUtil.width(rest) + 16;
        int h = 16;
        int[] p = GlassClient.config().getPos("watermark", 6, 6);
        WM[0] = p[0]; WM[1] = p[1]; WM[2] = w; WM[3] = h;
        Render2DUtil.glassPill(ctx, p[0], p[1], w, h, 6);
        Render2DUtil.text(ctx, name, p[0] + 8, p[1] + 4, Theme.ACCENT);
        Render2DUtil.text(ctx, rest, p[0] + 8 + Render2DUtil.width(name), p[1] + 4, Theme.DIM);
        if (editing) editOutline(ctx, p[0] - 2, p[1] - 2, w + 4, h + 4);
    }

    private static void drawList(DrawContext ctx, MinecraftClient mc, float dt, boolean editing) {
        int W = mc.getWindow().getScaledWidth();
        int[] p = GlassClient.config().getPos("featurelist", 6, 6); // {right margin, y}
        List<Entry> entries = new ArrayList<>();
        for (Feature f : GlassClient.features().getAll()) {
            Anim a = SLIDE.computeIfAbsent(f, k -> new Anim(0, 12f));
            a.target = (f.isActive() && f.isHudVisible()) ? 1 : 0;
            a.tick(dt);
            if (a.value < 0.01f) continue;
            String suf = f.getHudSuffix();
            int w = Render2DUtil.width(f.getName()) + (suf.isEmpty() ? 0 : Render2DUtil.width(suf) + 4) + 14;
            entries.add(new Entry(f, f.getName(), suf, w, a));
        }
        entries.sort((x, y) -> Integer.compare(y.w(), x.w()));

        int rowH = 15, gap = 2;
        int maxW = entries.isEmpty() ? 90 : entries.get(0).w();
        int right = W - p[0];
        int totalH = Math.max(rowH, entries.size() * (rowH + gap));
        LIST[0] = right - maxW; LIST[1] = p[1]; LIST[2] = maxW; LIST[3] = totalH;

        int y = p[1];
        for (Entry e : entries) {
            float av = e.a().value;
            int off = (int) ((1f - av) * (e.w() + p[0] + 6));
            int px = right - e.w() + off;
            Render2DUtil.alphaMul = av;
            Render2DUtil.glassPill(ctx, px, y, e.w(), rowH, 5);
            Render2DUtil.text(ctx, e.name(), px + 6, y + 4, Theme.TEXT);
            if (!e.suffix().isEmpty()) {
                Render2DUtil.text(ctx, e.suffix(), px + 6 + Render2DUtil.width(e.name()) + 4, y + 4, Theme.DIM);
            }
            // glowing right-edge accent bar
            for (int i = 3; i >= 1; i--) {
                Render2DUtil.fill(ctx, px + e.w() - 2 - i, y + 2, px + e.w(), y + rowH - 2, Render2DUtil.withAlpha(0x7DD3FC, 0.07f));
            }
            Render2DUtil.fill(ctx, px + e.w() - 2, y + 1, px + e.w(), y + rowH - 1, Theme.ACCENT);
            y += rowH + gap;
        }
        Render2DUtil.alphaMul = 1f;
        if (editing) {
            editOutline(ctx, LIST[0] - 2, LIST[1] - 2, LIST[2] + 4, LIST[3] + 4);
            if (entries.isEmpty()) Render2DUtil.text(ctx, "Feature list", LIST[0] + 14, LIST[1] + 4, Theme.DIM);
        }
    }

    private static void editOutline(DrawContext ctx, int x, int y, int w, int h) {
        int c = Render2DUtil.withAlpha(0x7DD3FC, 0.55f);
        Render2DUtil.roundedOutline(ctx, x, y, w, h, 7, c, c);
    }
}
