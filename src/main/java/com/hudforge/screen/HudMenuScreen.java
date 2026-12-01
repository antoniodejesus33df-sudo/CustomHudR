package com.hudforge.screen;

import com.hudforge.Cfg;
import com.hudforge.Gfx;
import com.hudforge.Sounds;
import com.hudforge.ui.Ctx;
import com.hudforge.ui.Pages;
import com.hudforge.ui.Skin;
import com.hudforge.ui.Win;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;

/**
 * Menú principal: un solo panel grande, plano y sin bordes. A la izquierda los apartados, a la derecha
 * las opciones de la sección elegida. Se mueve por la barra de título, se minimiza (-/+) y se cierra (X).
 * Aparece y se cierra con una animación suave de desvanecido.
 */
public class HudMenuScreen extends Screen implements Pages.Host {
    private static final int TH = 18, PAD = 6, ROW = 15, HEAD = 12;

    private static String lastTab = "home";   // se recuerda la sección mientras dure el juego

    private final Screen parent;
    private final Map<String, Win> pages = new HashMap<>();
    private final Ctx k = new Ctx();

    private float anim = 0f;        // 0 = invisible, 1 = visible (aparecer / cerrar)
    private float colAnim = 1f;     // 1 = desplegado, 0 = minimizado
    private boolean closing, finished;
    private float sideScroll;
    private Win dragWin;
    private boolean dragging, bodyActive;
    private double grabX, grabY;
    private long lastTitleClick;
    private long lastNanos = System.nanoTime();
    private Object lastHover;

    private int px, py, pw, ph, sw;

    public HudMenuScreen(Screen parent) {
        super(Text.literal("CustomHudR"));
        this.parent = parent;
        for (String[] g : Pages.GROUP_IDS) for (String id : g) pages.put(id, Pages.build(id, this));
        if (!pages.containsKey(lastTab)) lastTab = "home";
        colAnim = Cfg.win("panel").collapsed ? 0f : 1f;
        if (!Cfg.get().menu.anim) anim = 1f;
    }

    // ------------------------------------------------------------------ Pages.Host
    @Override public void editHud() { client.setScreen(new EditHudScreen(this)); }

    @Override public void closeMenu() { close(); }

    @Override
    public void resetWindows() {
        Cfg.WinState st = Cfg.win("panel");
        st.x = -1f; st.y = -1f; st.collapsed = false; st.theme = -1; st.accent = -1;
        Sounds.open();
    }

    // ------------------------------------------------------------------ geometría
    private static float clampF(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
    private static float ease(float t) { t = Math.max(0f, Math.min(1f, t)); return 1f - (1f - t) * (1f - t) * (1f - t); }

    private void layoutPanel() {
        pw = Math.max(200, Math.min(380, width - 12));
        ph = Math.max(110, Math.min(240, height - 12));
        sw = Math.min(104, pw / 3);
        Cfg.WinState st = Cfg.win("panel");
        if (st.x < 0f || st.y < 0f || Float.isNaN(st.x) || Float.isNaN(st.y)) {
            st.x = (width - pw) / 2f;
            st.y = (height - ph) / 2f;
        }
        st.x = clampF(st.x, 0f, Math.max(0, width - pw));
        st.y = clampF(st.y, 0f, Math.max(0, height - TH));
        px = Math.round(st.x);
        py = Math.round(st.y);
    }

    private int shownH() { return TH + Math.round((ph - TH) * ease(colAnim)); }

    private boolean inPanel(double mx, double my) { return mx >= px && mx < px + pw && my >= py && my < py + shownH(); }

    private int sideTotal() {
        int t = 4;
        for (int g = 0; g < Pages.GROUPS.length; g++) t += HEAD + Pages.GROUP_IDS[g].length * ROW;
        return t;
    }

    private int sideView() { return ph - TH - 4; }

    /** Sección bajo el mouse en el panel lateral, o null. */
    private String tabAt(double mx, double my) {
        if (mx < px + 3 || mx >= px + sw - 3) return null;
        int sy = py + TH + 4 - Math.round(sideScroll);
        for (int g = 0; g < Pages.GROUPS.length; g++) {
            sy += HEAD;
            for (String id : Pages.GROUP_IDS[g]) {
                if (my >= sy && my < sy + ROW - 1 && my >= py + TH && my < py + shownH()) return id;
                sy += ROW;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ dibujo
    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) { /* sin desenfoque: se ve el HUD */ }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        Cfg.MenuCfg m = Cfg.get().menu;

        if (closing) {
            anim = m.anim ? anim - dt / 0.16f : 0f;
            if (anim <= 0f) { anim = 0f; finish(); return; }
        } else if (anim < 1f) {
            anim = m.anim ? Math.min(1f, anim + dt / 0.20f) : 1f;
        }
        Cfg.WinState st = Cfg.win("panel");
        float target = st.collapsed ? 0f : 1f;
        colAnim = m.anim ? colAnim + Math.max(-dt / 0.18f, Math.min(dt / 0.18f, target - colAnim)) : target;
        bodyActive = !closing && !st.collapsed && colAnim > 0.99f;

        float fade = ease(anim);
        Skin s = Skin.of(m, st);
        s.fade = fade;
        k.c = c; k.tr = textRenderer; k.s = s;
        k.mx = mx; k.my = my; k.vh = height;
        k.mouseHere = !closing;
        k.tip = null; k.hoverObj = null;
        k.viewTop = 0; k.viewBot = 0;

        layoutPanel();
        if (m.dim > 0.01f) c.fill(0, 0, width, height, Gfx.a(0x000000, m.dim * fade));

        int x = px, y = py, w = pw, h = shownH();
        float o = Math.min(1f, m.opacity);

        // panel plano, sin bordes
        c.fill(x, y, x + w, y + h, Gfx.a(s.t.bg, o * fade));
        c.fill(x, y, x + w, y + TH, Gfx.a(s.t.header, Math.min(1f, o + 0.1f) * fade));
        if (h > TH) c.fill(x, y + TH, x + sw, y + h, Gfx.a(0x000000, 0.2f * fade));

        // título + botones
        k.text("CustomHudR", x + 8, y + 5, s.t.text);
        boolean hc = !closing && dist(mx, my, x + w - 10, y + 9) <= 5;
        boolean hm = !closing && dist(mx, my, x + w - 22, y + 9) <= 5;
        s.dot(c, x + w - 10, y + 9, 4, 0xFF5F57, hc);
        s.dot(c, x + w - 22, y + 9, 4, 0xFFBD2E, hm);
        int gc = Gfx.a(0x3B1A00, fade);
        glyphX(c, x + w - 10, y + 9, gc);
        if (st.collapsed) glyphPlus(c, x + w - 22, y + 9, gc); else glyphMinus(c, x + w - 22, y + 9, gc);
        if (hc) { k.tip = "Cerrar"; k.hoverObj = "close"; }
        if (hm) { k.tip = st.collapsed ? "Expandir" : "Minimizar"; k.hoverObj = "min"; }

        if (h > TH + 4) {
            drawSidebar(c, s, x, y, h, mx, my);
            Win page = pages.get(lastTab);
            int cx = x + sw + PAD, cy = y + TH + PAD;
            int cw = w - sw - 2 * PAD, vh = ph - TH - 2 * PAD;
            c.enableScissor(x + sw, y + TH, x + w, y + h);
            if (page != null) page.draw(k, cx, cy, cw, vh, y + h - PAD);
            c.disableScissor();
        }

        if (k.hoverObj != null && !k.hoverObj.equals(lastHover)) Sounds.hover();
        lastHover = k.hoverObj;
        if (k.tip != null) tooltip(c, k.tip, mx, my);
    }

    private void drawSidebar(DrawContext c, Skin s, int x, int y, int h, int mx, int my) {
        int total = sideTotal(), view = sideView();
        sideScroll = clampF(sideScroll, 0f, Math.max(0, total - view));
        int sy = y + TH + 4 - Math.round(sideScroll);
        c.enableScissor(x, y + TH, x + sw, y + h);
        String hov = bodyActive || h > TH + 4 ? tabAt(mx, my) : null;
        for (int g = 0; g < Pages.GROUPS.length; g++) {
            k.text(Pages.GROUPS[g], x + 8, sy + 2, s.t.sub);
            sy += HEAD;
            for (String id : Pages.GROUP_IDS[g]) {
                boolean sel = id.equals(lastTab), hv = id.equals(hov) && !closing;
                if (sel) c.fill(x + 3, sy, x + sw - 3, sy + ROW - 1, s.col(s.accent, 0.92f));
                else if (hv) c.fill(x + 3, sy, x + sw - 3, sy + ROW - 1, s.col(s.accent, 0.18f));
                if (hv) k.hoverObj = "tab" + id;
                k.text(k.trim(Pages.titleOf(id), sw - 18), x + 9, sy + 3, sel ? s.ctr() : (hv ? s.accent : s.t.text));
                sy += ROW;
            }
        }
        c.disableScissor();
    }

    private void tooltip(DrawContext c, String tip, int mx, int my) {
        int tw = textRenderer.getWidth(tip);
        int tx = Math.max(2, Math.min(mx + 10, width - tw - 8));
        int ty = my - 18 < 2 ? my + 14 : my - 18;
        c.fill(tx - 3, ty - 3, tx + tw + 3, ty + 10, 0xEE101018);
        c.drawText(textRenderer, tip, tx, ty, 0xFFFFFFFF, false);
    }

    private static void glyphMinus(DrawContext c, int cx, int cy, int col) {
        c.fill(cx - 2, cy - 1, cx + 3, cy, col);
    }

    private static void glyphPlus(DrawContext c, int cx, int cy, int col) {
        c.fill(cx - 2, cy - 1, cx + 3, cy, col);
        c.fill(cx, cy - 3, cx + 1, cy + 2, col);
    }

    private static void glyphX(DrawContext c, int cx, int cy, int col) {
        for (int i = 0; i < 5; i++) {
            c.fill(cx - 2 + i, cy - 3 + i, cx - 1 + i, cy - 2 + i, col);
            c.fill(cx + 2 - i, cy - 3 + i, cx + 3 - i, cy - 2 + i, col);
        }
    }

    private static double dist(double ax, double ay, double bx, double by) {
        return Math.sqrt((ax - bx) * (ax - bx) + (ay - by) * (ay - by));
    }

    // ------------------------------------------------------------------ entrada
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (closing) return true;
        k.mx = mx; k.my = my;
        if (!inPanel(mx, my)) return super.mouseClicked(mx, my, button);
        Cfg.WinState st = Cfg.win("panel");

        if (my < py + TH) {
            if (dist(mx, my, px + pw - 10, py + 9) <= 5) { close(); return true; }
            if (dist(mx, my, px + pw - 22, py + 9) <= 5) { toggleCollapse(); return true; }
            long now = System.currentTimeMillis();
            if (now - lastTitleClick < 320L) {   // doble clic = minimizar
                toggleCollapse();
                lastTitleClick = 0L;
            } else {
                lastTitleClick = now;
                dragging = true;
                grabX = mx - px;
                grabY = my - py;
            }
            return true;
        }
        if (!bodyActive) return true;

        if (mx < px + sw) {
            String id = tabAt(mx, my);
            if (id != null && !id.equals(lastTab)) {
                lastTab = id;
                Win p = pages.get(id);
                if (p != null) p.resetScroll();
                Sounds.click(1.1f);
            }
            return true;
        }
        Win page = pages.get(lastTab);
        if (page != null) {
            if (page.onScrollbar(mx, my)) { dragWin = page; page.startScroll(my); }
            else { dragWin = page; page.bodyDown(k, mx, my, button); }
        }
        return true;
    }

    private void toggleCollapse() {
        Cfg.WinState st = Cfg.win("panel");
        st.collapsed = !st.collapsed;
        Sounds.click(st.collapsed ? 0.8f : 1.2f);
        Cfg.save();
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dX, double dY) {
        k.mx = mx; k.my = my;
        if (dragging) {
            Cfg.WinState st = Cfg.win("panel");
            st.x = clampF((float) (mx - grabX), 0f, Math.max(0, width - pw));
            st.y = clampF((float) (my - grabY), 0f, Math.max(0, height - TH));
            return true;
        }
        if (dragWin != null) { dragWin.bodyDrag(k, mx, my); return true; }
        return super.mouseDragged(mx, my, button, dX, dY);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean used = dragging || dragWin != null;
        dragging = false;
        if (dragWin != null) { dragWin.release(); dragWin = null; }
        if (used) Cfg.save();   // guardar al soltar: posición, sliders, diseños...
        return used || super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (closing) return true;
        if (inPanel(mx, my) && bodyActive && my >= py + TH) {
            if (mx < px + sw) {
                sideScroll = clampF(sideScroll - (float) v * 14f, 0f, Math.max(0, sideTotal() - sideView()));
            } else {
                Win page = pages.get(lastTab);
                if (page != null && page.canScroll()) page.scrollBy(v);
            }
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    // ------------------------------------------------------------------ cierre
    @Override
    public void removed() { Cfg.save(); }

    /** Esc / X / "Cerrar menú": desvanece el panel y luego cierra. */
    @Override
    public void close() {
        if (closing) return;
        closing = true;
        Sounds.close();
        if (!Cfg.get().menu.anim) finish();
    }

    private void finish() {
        if (finished) return;
        finished = true;
        Cfg.save();
        client.send(() -> client.setScreen(parent));
    }
}
