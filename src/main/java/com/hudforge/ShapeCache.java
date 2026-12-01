package com.hudforge;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Formas de la mira (círculo y diamante) como rectángulos {x, y, ancho, alto}.
 * Antes cada píxel era un fill; ahora los píxeles contiguos (en fila y luego en columna) se unen en
 * un solo rectángulo, y se guardan varios radios a la vez (el "Doble anillo" usa dos y antes se
 * recalculaban cada frame).
 */
public final class ShapeCache {
    private ShapeCache() {}

    public static final int CIRCLE = 0, DIAMOND = 1;
    private static final int MAX_R = 64;
    private static final int[][][] CACHE = new int[2][MAX_R][];

    /** @return arreglo plano [x, y, ancho, alto, ...] relativo al centro. */
    public static int[] rects(int kind, int r) {
        int[] out = (r >= 0 && r < MAX_R) ? CACHE[kind][r] : null;
        if (out != null) return out;
        out = build(kind, r);
        if (r >= 0 && r < MAX_R) CACHE[kind][r] = out;
        return out;
    }

    private static boolean on(int kind, int r, int dx, int dy) {
        if (kind == CIRCLE) return Math.abs(Math.sqrt(dx * dx + dy * dy) - r) < 0.5;
        return Math.abs(dx) + Math.abs(dy) == r;
    }

    private static int[] build(int kind, int r) {
        ArrayList<int[]> rects = new ArrayList<>();
        HashMap<Long, int[]> open = new HashMap<>();   // (x, ancho) -> rectángulo que termina en la fila anterior
        for (int dy = -r; dy <= r; dy++) {
            int dx = -r;
            while (dx <= r) {
                if (!on(kind, r, dx, dy)) { dx++; continue; }
                int start = dx;
                while (dx <= r && on(kind, r, dx, dy)) dx++;
                int w = dx - start;
                long key = ((long) start << 32) | (w & 0xFFFFFFFFL);
                int[] prev = open.get(key);
                if (prev != null && prev[1] + prev[3] == dy) {
                    prev[3]++;                       // alarga el rectángulo hacia abajo
                } else {
                    int[] nr = {start, dy, w, 1};
                    rects.add(nr);
                    open.put(key, nr);
                }
            }
        }
        int[] res = new int[rects.size() * 4];
        for (int i = 0; i < rects.size(); i++) System.arraycopy(rects.get(i), 0, res, i * 4, 4);
        return res;
    }
}
