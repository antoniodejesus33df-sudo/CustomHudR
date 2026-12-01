package com.hudforge;

import net.minecraft.client.gui.DrawContext;

/** Primitivas de dibujo baratas (solo rectángulos/scanlines, sin texturas ni asignaciones por frame). */
public final class Gfx {
    private Gfx() {}

    /** Paleta compartida (selector de color de ventanas y de elementos). */
    public static final int[] PALETTE = {
            0xFF5555, 0xFF8A3D, 0xFFD23F, 0x8CF04D, 0x2BD67B, 0x2EE6D6, 0x4FC3F7, 0x3A7BFF,
            0x7C5CFF, 0xB65CFF, 0xFF5CCB, 0xFF8FB8, 0xFFFFFF, 0xBFC7D5, 0x6B7280, 0x15151A
    };

    // ---------- color ----------
    public static int a(int rgb, float alpha) {
        int al = (int) (Math.max(0f, Math.min(1f, alpha)) * 255f);
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    public static int lighten(int rgb, float t) { return lerp(rgb, 0xFFFFFF, t); }
    public static int darken(int rgb, float t) { return lerp(rgb, 0x000000, t); }

    /** Color arcoíris a partir de un tono 0..1 (se envuelve solo). */
    public static int hsv(float h) {
        h = h - (float) Math.floor(h);
        float x = h * 6f;
        int i = (int) x;
        float f = x - i;
        float q = 1f - f;
        float r, g, b;
        switch (i % 6) {
            case 0: r = 1; g = f; b = 0; break;
            case 1: r = q; g = 1; b = 0; break;
            case 2: r = 0; g = 1; b = f; break;
            case 3: r = 0; g = q; b = 1; break;
            case 4: r = f; g = 0; b = 1; break;
            default: r = 1; g = 0; b = q; break;
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    /** Negro o blanco según qué contraste mejor con el color de fondo. */
    public static int contrast(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return (r * 299 + g * 587 + b * 114) / 1000 > 150 ? 0x101018 : 0xFFFFFF;
    }

    // ---------- rectángulos ----------
    public static void rect(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + h, col);
    }

    public static void frame(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + 1, col);
        c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y + 1, x + 1, y + h - 1, col);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }

    /** Rectángulo con esquinas recortadas (aspecto redondeado barato). */
    public static void round(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 1, y, x + w - 1, y + h, col);
        c.fill(x, y + 1, x + 1, y + h - 1, col);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }

    public static void roundFrame(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 1, y, x + w - 1, y + 1, col);
        c.fill(x + 1, y + h - 1, x + w - 1, y + h, col);
        c.fill(x, y + 1, x + 1, y + h - 1, col);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }

    public static void glow(DrawContext c, int x, int y, int w, int h, int rgb, float alpha) {
        for (int k = 3; k >= 1; k--) {
            frame(c, x - k, y - k, w + 2 * k, h + 2 * k, a(rgb, alpha * 0.12f * (4 - k)));
        }
        frame(c, x, y, w, h, a(rgb, alpha));
    }

    // ---------- rectángulos redondeados reales (por scanlines) ----------
    private static final int[][] INSET = new int[18][];

    /** inset[i] = píxeles recortados en la fila i (0 = borde) de una esquina de radio r. */
    private static int[] insets(int r) {
        int[] t = INSET[r];
        if (t == null) {
            t = new int[r];
            for (int i = 0; i < r; i++) {
                double dy = r - i - 0.5;
                t[i] = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            }
            INSET[r] = t;
        }
        return t;
    }

    private static int clampR(int r, int w, int h) {
        return Math.max(0, Math.min(Math.min(r, 17), Math.min(w, h) / 2));
    }

    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int col) {
        if (w <= 0 || h <= 0) return;
        r = clampR(r, w, h);
        if (r <= 0) { c.fill(x, y, x + w, y + h, col); return; }
        int[] in = insets(r);
        for (int i = 0; i < r; i++) {
            int s = in[i];
            c.fill(x + s, y + i, x + w - s, y + i + 1, col);
            c.fill(x + s, y + h - 1 - i, x + w - s, y + h - i, col);
        }
        if (h > 2 * r) c.fill(x, y + r, x + w, y + h - r, col);
    }

    /** Color del degradado vertical top->bot en la posición t (0..1), con alfa interpolado. */
    private static int gradAt(int top, int bot, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int rgb = lerp(top & 0xFFFFFF, bot & 0xFFFFFF, t);
        int ta = top >>> 24, ba = bot >>> 24;
        return (((int) (ta + (ba - ta) * t)) << 24) | rgb;
    }

    /** Igual que gradAt pero deja que t se salga de 0..1 (solo se recortan los canales). Para los extremos de la banda. */
    private static int gradExt(int top, int bot, float t) {
        int out = 0;
        for (int sh = 24; sh >= 0; sh -= 8) {
            int a = (top >>> sh) & 255, b = (bot >>> sh) & 255;
            int v = Math.round(a + (b - a) * t);
            out |= Math.max(0, Math.min(255, v)) << sh;
        }
        return out;
    }

    /**
     * Degradado vertical con esquinas redondeadas.
     * Solo las filas de las esquinas se dibujan una a una; el resto (la parte grande) es UN solo
     * fillGradient, así un panel de 160 px de alto pasa de ~160 llamadas a ~2r+1.
     */
    public static void rrectGrad(DrawContext c, int x, int y, int w, int h, int r, int top, int bot) {
        if (w <= 0 || h <= 0) return;
        r = clampR(r, w, h);
        float inv = h <= 1 ? 0f : 1f / (h - 1);
        if (r > 0) {
            int[] in = insets(r);
            for (int i = 0; i < r; i++) {
                int s = in[i];
                c.fill(x + s, y + i, x + w - s, y + i + 1, gradAt(top, bot, i * inv));
                int j = h - 1 - i;
                c.fill(x + s, y + j, x + w - s, y + j + 1, gradAt(top, bot, j * inv));
            }
        }
        int band = h - 2 * r;
        if (band > 0) {
            // los extremos se eligen para que cada fila del centro tenga el mismo color que antes
            int c0 = gradExt(top, bot, (r - 0.5f) * inv);
            int c1 = gradExt(top, bot, (h - r - 0.5f) * inv);
            c.fillGradient(x, y + r, x + w, y + h - r, c0, c1);
        }
    }

    /** Contorno de 1 px con esquinas redondeadas. */
    public static void rrectFrame(DrawContext c, int x, int y, int w, int h, int r, int col) {
        if (w <= 1 || h <= 1) return;
        r = clampR(r, w, h);
        if (r <= 1) { frame(c, x, y, w, h, col); return; }
        int[] o = insets(r);
        int[] n = insets(r - 1);
        c.fill(x + o[0], y, x + w - o[0], y + 1, col);
        c.fill(x + o[0], y + h - 1, x + w - o[0], y + h, col);
        for (int i = 1; i < r; i++) {
            int so = o[i];
            int si = 1 + n[i - 1];
            if (si <= so) si = so + 1;
            c.fill(x + so, y + i, x + si, y + i + 1, col);
            c.fill(x + w - si, y + i, x + w - so, y + i + 1, col);
            c.fill(x + so, y + h - 1 - i, x + si, y + h - i, col);
            c.fill(x + w - si, y + h - 1 - i, x + w - so, y + h - i, col);
        }
        if (h > 2 * r) {
            c.fill(x, y + r, x + 1, y + h - r, col);
            c.fill(x + w - 1, y + r, x + w, y + h - r, col);
        }
    }

    /** Resplandor suave alrededor de un rectángulo redondeado. */
    public static void glowR(DrawContext c, int x, int y, int w, int h, int r, int rgb, float alpha) {
        for (int k = 3; k >= 1; k--) {
            rrectFrame(c, x - k, y - k, w + 2 * k, h + 2 * k, r + k, a(rgb, alpha * 0.10f * (4 - k)));
        }
        rrectFrame(c, x, y, w, h, r, a(rgb, alpha));
    }

    /** Sombra suave bajo un rectángulo redondeado. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int r, float alpha) {
        rrect(c, x - 2, y, w + 4, h + 4, r + 2, a(0, alpha * 0.20f));
        rrect(c, x - 1, y + 1, w + 2, h + 3, r + 1, a(0, alpha * 0.25f));
        rrect(c, x, y + 2, w, h + 2, r, a(0, alpha * 0.30f));
    }

    // ---------- círculos y burbujas ----------
    // Tablas por radio: se calculan una vez (antes había una raíz cuadrada por fila y por frame).
    private static final int MAX_CACHED_R = 64;
    private static final int[][] HALF = new int[MAX_CACHED_R][];          // HALF[r][dy + r] = semiancho exterior
    private static final int[][][] INNER = new int[MAX_CACHED_R][4][];    // INNER[r][t][dy + r] = semiancho interior (-1 = fila llena)

    private static int[] outer(int r) {
        int[] t = r < MAX_CACHED_R ? HALF[r] : null;
        if (t == null) {
            t = new int[2 * r + 1];
            double rr = (r + 0.5) * (r + 0.5);
            for (int dy = -r; dy <= r; dy++) t[dy + r] = (int) Math.sqrt(rr - dy * dy);
            if (r < MAX_CACHED_R) HALF[r] = t;
        }
        return t;
    }

    private static int[] inner(int r, int th, int[] ho) {
        int[] t = (r < MAX_CACHED_R && th < 4) ? INNER[r][th] : null;
        if (t == null) {
            t = new int[2 * r + 1];
            double ri = (r - th + 0.5);
            double ri2 = ri * ri;
            for (int dy = -r; dy <= r; dy++) {
                double q = ri2 - dy * dy;
                if (ri <= 0 || q <= 0) t[dy + r] = -1;
                else t[dy + r] = Math.min((int) Math.ceil(Math.sqrt(q)), ho[dy + r]);
            }
            if (r < MAX_CACHED_R && th < 4) INNER[r][th] = t;
        }
        return t;
    }

    public static void circle(DrawContext c, int cx, int cy, int r, int col) {
        if (r < 0) return;
        int[] ho = outer(r);
        for (int dy = -r; dy <= r; dy++) {
            int half = ho[dy + r];
            c.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, col);
        }
    }

    public static void ring(DrawContext c, int cx, int cy, int r, int t, int col) {
        if (r < 0 || t < 0) return;
        int[] ho = outer(r);
        int[] hin = inner(r, t, ho);
        for (int dy = -r; dy <= r; dy++) {
            int o = ho[dy + r];
            int hi = hin[dy + r];
            if (hi < 0) {
                c.fill(cx - o, cy + dy, cx + o + 1, cy + dy + 1, col);
            } else {
                c.fill(cx - o, cy + dy, cx - hi + 1, cy + dy + 1, col);
                c.fill(cx + hi, cy + dy, cx + o + 1, cy + dy + 1, col);
            }
        }
    }

    /** Burbuja: relleno translúcido, aro y brillo. */
    public static void bubble(DrawContext c, int cx, int cy, int r, int rgb, float alpha) {
        circle(c, cx, cy, r, a(rgb, alpha * 0.16f));
        ring(c, cx, cy, r, 1, a(rgb, alpha * 0.8f));
        if (r >= 4) {
            int hx = cx - (r * 3) / 5, hy = cy - r / 2;
            int white = a(0xFFFFFF, alpha * 0.85f);
            c.fill(hx, hy, hx + Math.max(2, r / 3), hy + 1, white);
            c.fill(hx, hy + 1, hx + 1, hy + 2, white);
        }
    }
}
