package com.hudforge.ui;

import com.hudforge.Cfg;
import com.hudforge.Gfx;

import java.util.ArrayList;
import java.util.List;

/**
 * Una sección del panel: lista de controles con scroll. No dibuja marco; el panel (HudMenuScreen)
 * le indica en qué rectángulo debe dibujarse.
 */
public final class Win {
    public final String id;
    public final String title;
    public final List<Widget> widgets = new ArrayList<>();
    public final Cfg.WinState st;   // estado del panel (posición, diseño y color propios)

    private int contentH, viewH;
    private float scroll;
    private boolean draggingScroll;
    private Widget active;
    private int lastX, lastW, lastTop, lastBot;

    public Win(String id, String title) {
        this.id = id;
        this.title = title;
        this.st = Cfg.win("panel");
    }

    public Win add(Widget w) { widgets.add(w); return this; }

    private int measure(int cw) {
        int total = 2;
        for (Widget w : widgets) { w.w = cw; total += w.height() + 2; }
        return total;
    }

    private void layout(int width, int viewHeight) {
        viewH = viewHeight;
        int total = measure(width);
        if (total > viewH) total = measure(width - 7);
        contentH = total;
        scroll = Math.max(0f, Math.min(scroll, Math.max(0, contentH - viewH)));
    }

    public void resetScroll() { scroll = 0f; }

    /** Dibuja los controles en (x, y) con ancho width y alto viewHeight; visBottom recorta si el panel se está plegando. */
    public void draw(Ctx k, int x, int y, int width, int viewHeight, int visBottom) {
        layout(width, viewHeight);
        int top = y, bot = Math.min(y + viewHeight, visBottom);
        lastX = x; lastW = width; lastTop = top; lastBot = bot;
        if (bot <= top + 2) return;
        k.viewTop = top;
        k.viewBot = bot;
        k.c.enableScissor(x - 2, top, x + width + 4, bot);
        int cy = top + 2 - Math.round(scroll);
        for (Widget w : widgets) {
            int wh = w.height();
            w.x = x;
            w.y = cy;
            if (cy + wh > top && cy < bot) w.draw(k);
            cy += wh + 2;
        }
        k.c.disableScissor();

        if (contentH > viewH) {
            int maxScroll = contentH - viewH;
            int hh = Math.max(12, viewH * viewH / contentH);
            int hy = top + 2 + (int) ((viewH - 4 - hh) * (scroll / maxScroll));
            boolean hv = draggingScroll || (k.mx >= x + width - 6 && k.mx < x + width && k.my >= top && k.my < bot);
            int sx = x + width - 4;
            k.c.fill(sx, top + 2, sx + 3, top + viewH - 2, k.s.col(0x000000, 0.35f));
            k.c.fill(sx, hy, sx + 3, hy + hh, k.s.col(hv ? k.s.accent : k.s.t.sub, hv ? 0.95f : 0.6f));
        }
        k.viewTop = 0;
        k.viewBot = 0;
    }

    public boolean canScroll() { return contentH > viewH; }

    public boolean onScrollbar(double mx, double my) {
        return canScroll() && mx >= lastX + lastW - 7 && mx < lastX + lastW + 1 && my >= lastTop && my < lastBot;
    }

    public void startScroll(double my) { draggingScroll = true; dragScroll(my); }

    public void dragScroll(double my) {
        int maxScroll = Math.max(0, contentH - viewH);
        int hh = Math.max(12, viewH * viewH / Math.max(1, contentH));
        double f = (my - lastTop - hh / 2.0) / Math.max(1.0, viewH - 4 - hh);
        scroll = (float) (Math.max(0.0, Math.min(1.0, f)) * maxScroll);
    }

    public void scrollBy(double amount) {
        int maxScroll = Math.max(0, contentH - viewH);
        scroll = Math.max(0f, Math.min(maxScroll, scroll - (float) amount * 14f));
    }

    public boolean bodyDown(Ctx k, double mx, double my, int button) {
        active = null;
        if (my < lastTop || my >= lastBot) return false;
        for (Widget w : widgets) {
            if (w.contains(mx, my)) {
                if (w.down(k, mx, my, button)) active = w;
                return true;
            }
        }
        return false;
    }

    public void bodyDrag(Ctx k, double mx, double my) {
        if (draggingScroll) { dragScroll(my); return; }
        if (active != null) active.drag(k, mx, my);
    }

    public void release() {
        draggingScroll = false;
        if (active != null) active.up();
        active = null;
    }
}
