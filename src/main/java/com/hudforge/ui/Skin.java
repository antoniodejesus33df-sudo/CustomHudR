package com.hudforge.ui;

import com.hudforge.Cfg;
import com.hudforge.Gfx;
import net.minecraft.client.gui.DrawContext;

/** Aspecto resuelto de una ventana: tema (global o propio), acento, redondeo y opacidad. */
public final class Skin {
    public Theme t;
    public int accent;
    public int radius;
    public float fade = 1f;      // animación de aparición
    public boolean open = true;  // la ventana está desplegada (el título no redondea abajo)
    private float opacity, glow;

    /** @param st estado de la ventana (null = solo el tema global) */
    public static Skin of(Cfg.MenuCfg m, Cfg.WinState st) {
        Skin s = new Skin();
        int ti = (st != null && st.theme >= 0) ? st.theme : m.theme;
        s.t = Theme.ALL[Math.max(0, Math.min(Theme.ALL.length - 1, ti))];
        if (st != null && st.accent >= 0 && st.accent < Gfx.PALETTE.length) s.accent = Gfx.PALETTE[st.accent];
        else if (m.rainbow) s.accent = Gfx.hsv((System.currentTimeMillis() % 6000L) / 6000f);
        else if (m.customAccent) s.accent = m.accent & 0xFFFFFF;
        else s.accent = s.t.accent;
        s.radius = s.t.pixel ? 0 : Math.max(0, Math.min(14, s.t.radius + m.cornerBonus));
        s.opacity = m.opacity;
        s.glow = m.glow;
        return s;
    }

    /** Color con el alfa multiplicado por la animación de aparición. */
    public int col(int rgb, float alpha) { return Gfx.a(rgb, alpha * fade); }

    /** Color de texto legible sobre el acento. */
    public int ctr() { return Gfx.contrast(accent); }

    // ------------------------------------------------------------------ ventana
    public void panel(DrawContext c, int x, int y, int w, int h) {
        float o = opacity * fade;
        if (t.pixel) {
            Gfx.rect(c, x, y, w, h, Gfx.a(t.bg, o));
            c.fill(x, y, x + w - 1, y + 1, Gfx.a(0xFFFFFF, 0.55f * fade));
            c.fill(x, y, x + 1, y + h - 1, Gfx.a(0xFFFFFF, 0.55f * fade));
            c.fill(x + 1, y + h - 1, x + w, y + h, Gfx.a(0x000000, 0.7f * fade));
            c.fill(x + w - 1, y + 1, x + w, y + h, Gfx.a(0x000000, 0.7f * fade));
            return;
        }
        Gfx.shadow(c, x, y, w, h, radius, 0.8f * fade);
        Gfx.rrectGrad(c, x, y, w, h, radius, Gfx.a(Gfx.lighten(t.bg, 0.07f), o), Gfx.a(t.bg, o));
        if (glow > 0.01f) Gfx.glowR(c, x, y, w, h, radius, accent, glow * fade * 0.9f);
        else Gfx.rrectFrame(c, x, y, w, h, radius, Gfx.a(t.outline, 0.7f * fade));
    }

    public void header(DrawContext c, int x, int y, int w, int th) {
        int hc = Gfx.a(t.header, Math.min(1f, opacity + 0.1f) * fade);
        if (t.pixel) {
            Gfx.rect(c, x + 1, y + 1, w - 2, th - 1, hc);
        } else {
            Gfx.rrect(c, x, y, w, th, radius, hc);
            if (open && radius > 0) c.fill(x, y + th / 2, x + w, y + th, hc); // abajo, recto
        }
        if (open) c.fill(x + 1, y + th - 1, x + w - 1, y + th, Gfx.a(accent, 0.45f * fade));
    }

    // ------------------------------------------------------------------ controles
    public void pill(DrawContext c, int x, int y, int w, int h, boolean hov, boolean sel) {
        int base = sel ? accent : t.title;
        float a = sel ? 0.9f : (hov ? 0.95f : 0.65f);
        if (t.pixel) {
            Gfx.rect(c, x, y, w, h, col(base, a));
            c.fill(x, y, x + w - 1, y + 1, col(0xFFFFFF, 0.35f));
            c.fill(x, y + h - 1, x + w, y + h, col(0x000000, 0.45f));
        } else {
            int r = Math.min(radius, h / 2);
            Gfx.rrect(c, x, y, w, h, r, col(base, a));
            if (hov || sel) Gfx.rrectFrame(c, x, y, w, h, r, col(accent, 0.8f));
            else Gfx.rrectFrame(c, x, y, w, h, r, col(t.outline, 0.35f));
        }
    }

    public void dot(DrawContext c, int cx, int cy, int r, int rgb, boolean hov) {
        if (t.pixel) {
            Gfx.rect(c, cx - r, cy - r, 2 * r + 1, 2 * r + 1, col(rgb, 1f));
            if (hov) Gfx.frame(c, cx - r - 1, cy - r - 1, 2 * r + 3, 2 * r + 3, col(0xFFFFFF, 0.9f));
            return;
        }
        Gfx.circle(c, cx, cy, r, col(rgb, 1f));
        if (r >= 3) c.fill(cx - r / 2, cy - r / 2, cx - r / 2 + 2, cy - r / 2 + 1, col(0xFFFFFF, 0.7f));
        if (hov) Gfx.ring(c, cx, cy, r + 1, 1, col(0xFFFFFF, 0.9f));
    }
}
