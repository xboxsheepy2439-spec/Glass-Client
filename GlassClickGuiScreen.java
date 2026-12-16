package com.glass.client.gui;

import com.glass.client.GlassClient;
import com.glass.client.feature.Category;
import com.glass.client.feature.Feature;
import com.glass.client.feature.impl.TargetHudOverlay;
import com.glass.client.render.AnimationUtil;
import com.glass.client.render.AnimationUtil.Anim;
import com.glass.client.render.Render2DUtil;
import com.glass.client.render.Theme;
import com.glass.client.setting.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

public class GlassClickGuiScreen extends Screen {
    private static final int PW = 150, HEADER = 24, ROW = 20;

    private record Key(Object o, int i) {}
    private record Hit(int x, int y, int w, int h, IntConsumer press, BiConsumer<Double, Double> drag) {
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final Map<Key, Anim> anims = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    private final Map<Category, int[]> pos = new EnumMap<>(Category.class);
    private final Map<Category, float[]> scroll = new EnumMap<>(Category.class);
    private final Map<Category, Float> contentH = new EnumMap<>(Category.class);
    private final Map<Category, int[]> rects = new EnumMap<>(Category.class);
    private final Set<Feature> expanded = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Setting<?>> openSettings = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Anim open = new Anim(0, 14f);
    private final StringBuilder buf = new StringBuilder();

    private Hit dragging;
    private double clickX, clickY, dragOffX, dragOffY;
    private Feature listening, hoverFeature;
    private Setting<?> typing;
    private String query = "";
    private int clipT = -10000, clipB = 10000;

    public GlassClickGuiScreen() { super(Text.literal("Glass")); }

    @Override
    protected void init() {
        int i = 0;
        for (Category c : Category.values()) {
            int[] p = GlassClient.config().getPos("panel_" + c.name(), 20 + i * (PW + 12), 36);
            pos.put(c, p);
            i++;
        }
        open.target = 1f;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void removed() {
        for (Map.Entry<Category, int[]> e : pos.entrySet()) {
            GlassClient.config().setPos("panel_" + e.getKey().name(), e.getValue()[0], e.getValue()[1]);
        }
        GlassClient.config().save();
    }

    // ------------------------------------------------------------------ helpers

    private Anim anim(Object o, int i, float speed, float init) {
        return anims.computeIfAbsent(new Key(o, i), k -> new Anim(init, speed));
    }

    private void addHit(int x, int y, int w, int h, IntConsumer press, BiConsumer<Double, Double> drag) {
        int y1 = Math.max(y, clipT), y2 = Math.min(y + h, clipB);
        if (y2 <= y1) return;
        hits.add(new Hit(x, y1, w, y2 - y1, press, drag));
    }

    private static <T> void toggleSet(Set<T> s, T o) { if (!s.remove(o)) s.add(o); }

    private List<Feature> filtered(Category cat) {
        List<Feature> out = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT);
        for (Feature f : GlassClient.features().byCategory(cat)) {
            if (q.isEmpty() || f.getName().toLowerCase(Locale.ROOT).contains(q)
                    || f.getDescription().toLowerCase(Locale.ROOT).contains(q)) out.add(f);
        }
        return out;
    }

    private static String fmt(double v, double step) {
        return step >= 1 ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.2f", v);
    }

    private static String keyName(int key) {
        return switch (key) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            default -> {
                String n = GLFW.glfwGetKeyName(key, 0);
                yield n != null ? n.toUpperCase(Locale.ROOT) : "K" + key;
            }
        };
    }

    private static String pretty(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        AnimationUtil.update();
        float dt = AnimationUtil.dt;
        open.tick(dt);
        super.render(ctx, mx, my, delta);

        Render2DUtil.alphaMul = open.value;
        hits.clear();
        hoverFeature = null;
        clipT = -10000; clipB = 10000;

        addHudHits();

        int yOff = (int) ((1f - open.value) * 14f);
        for (Category c : Category.values()) renderPanel(ctx, c, mx, my, dt, yOff);
        renderSearch(ctx);

        if (hoverFeature != null && dragging == null) {
            String d = hoverFeature.getDescription();
            int tw = Render2DUtil.width(d) + 12;
            int tx = Math.min(mx + 10, width - tw - 4), ty = my + 14;
            Render2DUtil.glassPill(ctx, tx, ty, tw, 16, 6);
            Render2DUtil.text(ctx, d, tx + 6, ty + 4, Theme.TEXT);
        }
        Render2DUtil.alphaMul = 1f;
    }

    private void renderSearch(DrawContext ctx) {
        int w = 200, h = 20, x = width / 2 - w / 2, y = 6;
        Render2DUtil.glassPanel(ctx, x, y, w, h, 8);
        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        if (query.isEmpty()) {
            Render2DUtil.text(ctx, "Search features...  (Ctrl+F or just type)", x + 10, y + 6, Theme.DIM);
        } else {
            Render2DUtil.text(ctx, query + (blink ? "_" : ""), x + 10, y + 6, Theme.TEXT);
        }
    }

    private void renderPanel(DrawContext ctx, Category cat, int mx, int my, float dt, int yOff) {
        List<Feature> fs = filtered(cat);
        if (fs.isEmpty()) { rects.remove(cat); return; }
        int[] p = pos.get(cat);
        int x = p[0], y = p[1] + yOff;
        float[] sc = scroll.computeIfAbsent(cat, k -> new float[]{0, 0});
        float ch = contentH.getOrDefault(cat, (float) (fs.size() * ROW));
        int maxView = Math.max(80, height - y - 16 - HEADER);
        int view = (int) Math.min(ch + 4, maxView);
        float maxScroll = Math.max(0, ch + 4 - view);
        sc[0] = AnimationUtil.clamp(sc[0], 0, maxScroll);
        sc[1] = AnimationUtil.lerp(sc[1], sc[0], 18f, dt);

        int total = HEADER + view;
        rects.put(cat, new int[]{x, y, PW, total});
        Render2DUtil.glassPanel(ctx, x, y, PW, total, 8);

        Render2DUtil.text(ctx, cat.label, x + 10, y + 8, Theme.TEXT);
        Render2DUtil.fill(ctx, x + 10, y + HEADER - 3, x + 10 + Render2DUtil.width(cat.label), y + HEADER - 2, Theme.ACCENT);
        String cnt = String.valueOf(fs.size());
        Render2DUtil.text(ctx, cnt, x + PW - 10 - Render2DUtil.width(cnt), y + 8, Theme.DIM);

        clipT = -10000; clipB = 10000;
        addHit(x, y, PW, HEADER,
                b -> { dragOffX = clickX - p[0]; dragOffY = clickY - p[1]; },
                (dx, dy) -> { p[0] = (int) (dx - dragOffX); p[1] = (int) (dy - dragOffY); });

        clipT = y + HEADER;
        clipB = y + HEADER + view;
        ctx.enableScissor(x, clipT, x + PW, clipB);
        int cy = y + HEADER - (int) sc[1];
        int startCy = cy;
        for (Feature f : fs) cy = renderFeature(ctx, f, x, cy, mx, my, dt);
        ctx.disableScissor();
        contentH.put(cat, (float) (cy - startCy));
        clipT = -10000; clipB = 10000;
    }

    private int renderFeature(DrawContext ctx, Feature f, int x, int cy, int mx, int my, float dt) {
        Anim hov = anim(f, 0, 12f, 0f);
        Anim tog = anim(f, 1, 14f, f.isActive() ? 1f : 0f);
        Anim exp = anim(f, 2, 12f, 0f);
        boolean over = mx >= x && mx < x + PW && my >= Math.max(cy, clipT) && my < Math.min(cy + ROW, clipB);
        hov.target = over ? 1f : 0f;
        tog.target = f.isActive() ? 1f : 0f;
        exp.target = expanded.contains(f) ? 1f : 0f;
        hov.tick(dt); tog.tick(dt); exp.tick(dt);
        if (over) hoverFeature = f;

        if (hov.value > 0.01f) Render2DUtil.fill(ctx, x + 3, cy, x + PW - 3, cy + ROW, Render2DUtil.withAlpha(0xFFFFFF, 0.07f * hov.value));
        if (tog.value > 0.01f) Render2DUtil.fill(ctx, x + 3, cy, x + PW - 3, cy + ROW, Render2DUtil.withAlpha(0x7DD3FC, 0.10f * tog.value));

        int tc = Render2DUtil.lerpColor(Theme.DIM, Theme.TEXT, Math.max(hov.value, tog.value));
        Render2DUtil.text(ctx, f.getName(), x + 10, cy + 6, tc);

        String bind = listening == f ? "..." : (f.getKeybind() > 0 ? keyName(f.getKeybind()) : "");
        if (!bind.isEmpty()) Render2DUtil.text(ctx, bind, x + PW - 42 - Render2DUtil.width(bind), cy + 6, Theme.DIM);

        int px = x + PW - 38, py = cy + 5;
        Render2DUtil.roundedRect(ctx, px, py, 22, 10, 5, Render2DUtil.lerpColor(0x33FFFFFF, Theme.ACCENT, tog.value));
        Render2DUtil.roundedRect(ctx, px + 1 + Math.round(tog.value * 12), py + 1, 8, 8, 4, 0xFFFFFFFF);
        if (!f.getSettings().isEmpty()) {
            Render2DUtil.text(ctx, exp.value > 0.5f ? "v" : ">", x + PW - 12, cy + 6, Theme.DIM);
        }

        addHit(x, cy, PW, ROW, b -> {
            if (b == 0) f.toggle();
            else if (b == 1) { if (!f.getSettings().isEmpty()) toggleSet(expanded, f); }
            else if (b == 2) listening = f;
        }, null);
        cy += ROW;

        if (exp.value > 0.01f) {
            int full = settingsHeight(f);
            int sh = Math.round(full * exp.value);
            int oldT = clipT, oldB = clipB;
            clipT = Math.max(clipT, cy);
            clipB = Math.min(clipB, cy + sh);
            if (clipB > clipT) {
                ctx.enableScissor(x, clipT, x + PW, clipB);
                int sy = cy + 2;
                for (Setting<?> s : f.getSettings()) {
                    if (!s.isVisible()) continue;
                    sy = renderSetting(ctx, s, x, sy, dt);
                }
                ctx.disableScissor();
            }
            clipT = oldT; clipB = oldB;
            cy += sh;
        }
        return cy;
    }

    private int settingHeight(Setting<?> s) {
        if (s instanceof DoubleSetting) return 26;
        if (s instanceof EnumSetting<?> e) return 18 + Math.round(e.getConstants().length * 16 * anim(s, 0, 14f, 0f).value);
        if (s instanceof ColorSetting) return 18 + Math.round(64 * anim(s, 0, 14f, 0f).value);
        return 18;
    }

    private int settingsHeight(Feature f) {
        int h = 4;
        for (Setting<?> s : f.getSettings()) if (s.isVisible()) h += settingHeight(s);
        return h;
    }

    private int renderSetting(DrawContext ctx, Setting<?> s, int x, int sy, float dt) {
        int h = settingHeight(s);
        int lx = x + 10, rx = x + PW - 10;

        if (s instanceof BooleanSetting b) {
            Anim a = anim(s, 0, 14f, b.get() ? 1f : 0f);
            a.target = b.get() ? 1f : 0f;
            a.tick(dt);
            Render2DUtil.text(ctx, b.getName(), lx, sy + 5, Theme.TEXT);
            int px = rx - 20, py = sy + 4;
            Render2DUtil.roundedRect(ctx, px, py, 20, 10, 5, Render2DUtil.lerpColor(0x33FFFFFF, Theme.ACCENT, a.value));
            Render2DUtil.roundedRect(ctx, px + 1 + Math.round(a.value * 10), py + 1, 8, 8, 4, 0xFFFFFFFF);
            addHit(x, sy, PW, 18, btn -> b.toggle(), null);

        } else if (s instanceof DoubleSetting d) {
            boolean isTyping = typing == s;
            String val = isTyping ? buf + "_" : fmt(d.get(), d.getStep());
            Render2DUtil.text(ctx, d.getName(), lx, sy + 3, Theme.TEXT);
            Render2DUtil.text(ctx, val, rx - Render2DUtil.width(val), sy + 3, isTyping ? Theme.ACCENT : Theme.DIM);
            int tx = lx, tw = rx - lx, ty = sy + 17;
            double range = d.getMax() - d.getMin();
            float frac = range <= 0 ? 0f : (float) ((d.get() - d.getMin()) / range);
            Anim a = anim(s, 0, 18f, frac);
            a.target = frac;
            a.tick(dt);
            Render2DUtil.roundedRect(ctx, tx, ty, tw, 4, 2, 0x33FFFFFF);
            Render2DUtil.roundedRect(ctx, tx, ty, Math.max(4, (int) (tw * a.value)), 4, 2, Theme.ACCENT);
            Render2DUtil.roundedRect(ctx, tx + (int) (tw * a.value) - 3, ty - 2, 6, 8, 3, 0xFFFFFFFF);
            addHit(x + 4, sy + 10, PW - 8, 16,
                    btn -> {
                        if (btn == 1) { typing = s; buf.setLength(0); }
                        else if (btn == 0) setSlider(d, tx, tw, clickX);
                    },
                    (dx, dy) -> setSlider(d, tx, tw, dx));

        } else if (s instanceof EnumSetting<?> e) {
            Anim a = anim(s, 0, 14f, 0f);
            a.target = openSettings.contains(s) ? 1f : 0f;
            a.tick(dt);
            Enum<?> cur = e.get();
            String cv = pretty(cur.name());
            Render2DUtil.text(ctx, e.getName(), lx, sy + 5, Theme.TEXT);
            int pw = Render2DUtil.width(cv) + 12;
            Render2DUtil.roundedRect(ctx, rx - pw, sy + 2, pw, 14, 5, 0x22FFFFFF);
            Render2DUtil.text(ctx, cv, rx - pw + 6, sy + 5, Theme.ACCENT);
            addHit(x, sy, PW, 18, btn -> toggleSet(openSettings, s), null);
            if (a.value > 0.01f) {
                Enum<?>[] cs = e.getConstants();
                for (int i = 0; i < cs.length; i++) {
                    int ry = sy + 18 + Math.round(i * 16 * a.value);
                    boolean sel = cs[i] == cur;
                    Render2DUtil.text(ctx, pretty(cs[i].name()), lx + 6, ry + 4, sel ? Theme.ACCENT : Theme.DIM);
                    if (openSettings.contains(s)) {
                        final Enum<?> choice = cs[i];
                        addHit(x + 6, ry, PW - 12, 16, btn -> setEnum(e, choice), null);
                    }
                }
            }

        } else if (s instanceof ColorSetting c) {
            Anim a = anim(s, 0, 14f, 0f);
            a.target = openSettings.contains(s) ? 1f : 0f;
            a.tick(dt);
            Render2DUtil.text(ctx, c.getName(), lx, sy + 5, Theme.TEXT);
            Render2DUtil.roundedRect(ctx, rx - 22, sy + 3, 22, 12, 4, 0xFF20242C);
            Render2DUtil.roundedRect(ctx, rx - 22, sy + 3, 22, 12, 4, c.get() | 0);
            addHit(x, sy, PW, 18, btn -> toggleSet(openSettings, s), null);
            if (a.value > 0.01f) {
                float[] hsb = c.hsb();
                float[] vals = {hsb[0], hsb[1], hsb[2], c.a()};
                int tx = lx, tw = rx - lx;
                for (int k = 0; k < 4; k++) {
                    int by = sy + 18 + Math.round(k * 16 * a.value) + 2;
                    drawBar(ctx, k, hsb, tx, by, tw, vals[k]);
                    if (openSettings.contains(s)) {
                        final int kk = k;
                        addHit(tx - 2, by - 2, tw + 4, 14,
                                btn -> { if (btn == 0) setBar(c, kk, tx, tw, clickX); },
                                (dx, dy) -> setBar(c, kk, tx, tw, dx));
                    }
                }
            }
        }
        return sy + h;
    }

    private void drawBar(DrawContext ctx, int k, float[] hsb, int tx, int by, int tw, float val) {
        int n = 24;
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            int col = switch (k) {
                case 0 -> Color.HSBtoRGB(t, 1f, 1f) | 0xFF000000;
                case 1 -> Color.HSBtoRGB(hsb[0], t, hsb[2]) | 0xFF000000;
                case 2 -> Color.HSBtoRGB(hsb[0], hsb[1], t) | 0xFF000000;
                default -> (Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF) | (Math.round(t * 255) << 24);
            };
            int x0 = tx + i * tw / n, x1 = tx + (i + 1) * tw / n;
            if (k == 3) Render2DUtil.fill(ctx, x0, by, x1, by + 10, 0xFF20242C);
            Render2DUtil.fill(ctx, x0, by, x1, by + 10, col);
        }
        int kx = tx + (int) (tw * val);
        Render2DUtil.fill(ctx, kx - 1, by - 1, kx + 1, by + 11, 0xFFFFFFFF);
    }

    private static void setSlider(DoubleSetting d, int tx, int tw, double mx) {
        double t = AnimationUtil.clamp((float) ((mx - tx) / tw), 0f, 1f);
        d.set(d.getMin() + t * (d.getMax() - d.getMin()));
    }

    private static void setBar(ColorSetting c, int k, int tx, int tw, double mx) {
        float t = AnimationUtil.clamp((float) ((mx - tx) / tw), 0f, 1f);
        float[] hsb = c.hsb();
        float al = c.a();
        switch (k) {
            case 0 -> hsb[0] = t;
            case 1 -> hsb[1] = t;
            case 2 -> hsb[2] = t;
            default -> al = t;
        }
        c.setHsba(hsb[0], hsb[1], hsb[2], al);
    }

    private static <E extends Enum<E>> void setEnum(EnumSetting<E> e, Enum<?> choice) {
        e.set(e.getConstants()[choice.ordinal()]);
    }

    // ------------------------------------------------------------------ HUD layout editing

    private void addHudHits() {
        addHit(GlassHudRenderer.WM[0], GlassHudRenderer.WM[1], GlassHudRenderer.WM[2], GlassHudRenderer.WM[3],
                b -> { dragOffX = clickX - GlassHudRenderer.WM[0]; dragOffY = clickY - GlassHudRenderer.WM[1]; },
                (dx, dy) -> moveHud("watermark", false, dx, dy));
        addHit(GlassHudRenderer.LIST[0], GlassHudRenderer.LIST[1], GlassHudRenderer.LIST[2], GlassHudRenderer.LIST[3],
                b -> { dragOffX = clickX - GlassHudRenderer.LIST[0]; dragOffY = clickY - GlassHudRenderer.LIST[1]; },
                (dx, dy) -> moveHud("featurelist", true, dx, dy));
        TargetHudOverlay th = GlassClient.features().get(TargetHudOverlay.class);
        if (th != null && th.isActive()) {
            int[] tb = TargetHudOverlay.BOUNDS;
            addHit(tb[0], tb[1], tb[2], tb[3],
                    b -> { dragOffX = clickX - tb[0]; dragOffY = clickY - tb[1]; },
                    (dx, dy) -> moveHud("targethud", tb, false, dx, dy));
        }
    }

    private void moveHud(String id, boolean rightAnchored, double mx, double my) {
        moveHud(id, rightAnchored ? GlassHudRenderer.LIST : GlassHudRenderer.WM, rightAnchored, mx, my);
    }

    private void moveHud(String id, int[] b, boolean rightAnchored, double mx, double my) {
        int w = b[2], h = b[3];
        int nx = (int) AnimationUtil.clamp((float) (mx - dragOffX), 0, Math.max(0, width - w));
        int ny = (int) AnimationUtil.clamp((float) (my - dragOffY), 0, Math.max(0, height - h));
        int snap = 8, m = 6;
        if (Math.abs(nx - m) < snap) nx = m;
        if (Math.abs(nx + w - (width - m)) < snap) nx = width - m - w;
        if (Math.abs(nx + w / 2 - width / 2) < snap) nx = width / 2 - w / 2;
        if (Math.abs(ny - m) < snap) ny = m;
        if (Math.abs(ny + h - (height - m)) < snap) ny = height - m - h;
        if (Math.abs(ny + h / 2 - height / 2) < snap) ny = height / 2 - h / 2;
        GlassClient.config().setPos(id, rightAnchored ? width - (nx + w) : nx, ny);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int btn = click.button();
        clickX = mx; clickY = my;
        listening = null;
        typing = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.contains(mx, my)) {
                h.press().accept(btn);
                if (btn == 0 && h.drag() != null) dragging = h;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging != null && dragging.drag() != null) {
            dragging.drag().accept(click.x(), click.y());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        for (Category c : Category.values()) {
            int[] r = rects.get(c);
            if (r != null && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                float[] sc = scroll.computeIfAbsent(c, k -> new float[]{0, 0});
                sc[0] -= (float) vertical * 22f;
                return true;
            }
        }
        return super.mouseScrolled(mx, my, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        int mods = input.modifiers();

        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                listening.setKeybind(GLFW.GLFW_KEY_UNKNOWN);
            } else {
                listening.setKeybind(key);
            }
            listening = null;
            return true;
        }
        if (typing != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                try {
                    double v = Double.parseDouble(buf.toString());
                    if (typing instanceof DoubleSetting d) d.set(v);
                } catch (NumberFormatException ignored) {}
                typing = null;
            } else if (key == GLFW.GLFW_KEY_ESCAPE) {
                typing = null;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE && buf.length() > 0) {
                buf.setLength(buf.length() - 1);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            query = "";
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && !query.isEmpty()) {
            query = "";
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        int cp = input.codepoint();
        if (cp < 32 || cp == 127) return false;
        char c = (char) cp;
        if (typing != null) {
            if ((c >= '0' && c <= '9') || c == '.' || c == '-') buf.append(c);
            return true;
        }
        if (listening != null) return true;
        if (query.length() < 32) query += c;
        return true;
    }
}
