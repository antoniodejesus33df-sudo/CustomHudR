package com.hudforge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.hudforge.ui.Theme;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;

/** Configuración guardada en config/hudforge.json */
public final class Cfg {
    public static final String[] KEYS = {"hotbar", "inventory", "quickbar", "crosshair", "effects", "bars", "shield"};

    public static final class Element {
        public boolean enabled = true;
        public int style = 0;
        public float dx = 0f, dy = 0f;      // desplazamiento respecto a la posición vanilla (px de GUI)
        public float scale = 1f;
        public float opacity = 1f;
        public int color = 0x202020;        // RGB principal / fondo
        public int accent = 0xFFFFFF;       // RGB de acento
        public int size = 5, thickness = 1, gap = 2; // mira
        public boolean flagA = true, flagB = false;  // opciones extra según el elemento

        void set(Element o) {
            enabled = o.enabled; style = o.style; dx = o.dx; dy = o.dy; scale = o.scale;
            opacity = o.opacity; color = o.color; accent = o.accent; size = o.size;
            thickness = o.thickness; gap = o.gap; flagA = o.flagA; flagB = o.flagB;
        }
    }

    /** Estado de una ventana del menú (posición, abierta, minimizada, diseño y color propios). */
    public static final class WinState {
        public float x = -1f, y = -1f;
        public boolean open = false, collapsed = false;
        public int theme = -1;   // -1 = el tema global del menú
        public int accent = -1;  // -1 = acento del tema; si no, índice en Gfx.PALETTE
    }

    /** Personalización del menú. */
    public static final class MenuCfg {
        public int theme = 0;               // 10 temas
        public float opacity = 0.96f;       // opacidad de las ventanas
        public int cornerBonus = 0;         // redondeo extra (-6..+6)
        public boolean customAccent = false;
        public int accent = 0x5CE1FF;
        public boolean rainbow = false;     // acento que cambia de color
        public int bubbles = 0;             // burbujas de fondo (opcional, apagadas por defecto)
        public float bubbleSpeed = 1f;
        public float bubbleSize = 1f;
        public float glow = 0.7f;           // resplandor de las ventanas
        public boolean anim = true;         // animación al abrir ventanas
        public float dim = 0.35f;           // oscurecer el fondo
        public int clickSound = 1;          // 0 = silencio
        public float volume = 0.8f;         // volumen de los sonidos del menú
        public boolean hoverSound = true;
        public HashMap<String, WinState> wins = new HashMap<>();
    }

    /** Sonidos personalizados de golpe / crítico / barrido. */
    public static final class SoundCfg {
        public boolean enabled = true;
        public int hit = 0, crit = 0, sweep = 0;   // 0 = sonido original de Minecraft
        public float volume = 1f;
        public float pitch = 1f;
        public boolean randomPitch = true;
    }

    /** Sonido cuando te rompen / stunean el escudo (hacha). 5 sonidos simples (índice 0..4). */
    public static final class ShieldSoundCfg {
        public boolean enabled = true;
        public int sound = 0;
        public float volume = 1f;
        public float pitch = 1f;
    }

    private static Element el(int style, int color, int accent, boolean a, boolean b) {
        Element e = new Element();
        e.style = style; e.color = color; e.accent = accent; e.flagA = a; e.flagB = b;
        return e;
    }

    public Element hotbar = el(0, 0x202020, 0xFFFFFF, true, false);     // A: mano secundaria, B: números
    public Element inventory = el(0, 0x1B1B1B, 0x55AAFF, true, false);
    public Element quickbar = el(0, 0x262626, 0xFFAA00, true, false);
    public Element crosshair = el(0, 0xFFFFFF, 0xFF5555, true, true);   // A: contorno, B: dinámica
    public Element effects = el(1, 0x101010, 0xFFFFFF, true, true);     // A: parpadeo, B: tinte dañinos
    public Element bars = el(0, 0x202020, 0xFFFFFF, true, true);        // A: números, B: armadura y aire

    // Escudo: color = escudo listo para cubrirte (verde), accent = escudo stuneado (rojo), A: solo con escudo en mano
    public Element shield = el(0, 0x55FF55, 0xFF5555, true, false);

    public MenuCfg menu = new MenuCfg();
    public SoundCfg sound = new SoundCfg();
    public ShieldSoundCfg shieldSound = new ShieldSoundCfg();

    private static Cfg inst = new Cfg();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Cfg get() { return inst; }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("hudforge.json"); }

    public static void load() {
        Path p = file();
        try {
            if (Files.exists(p)) {
                Cfg c = GSON.fromJson(Files.readString(p), Cfg.class);
                if (c != null) { c.fix(); inst = c; }
            }
        } catch (Exception ex) {
            System.err.println("[HudForge] No se pudo leer la config, usando valores por defecto: " + ex);
            try { // conservar el archivo dañado para no perder los ajustes del usuario
                Files.copy(p, p.resolveSibling("hudforge.json.bak"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) { }
        }
    }

    /** Guarda en un archivo temporal y lo mueve, para que un cierre brusco no deje el JSON a medias. */
    public static void save() {
        Path p = file();
        Path tmp = p.resolveSibling("hudforge.json.tmp");
        try {
            Files.writeString(tmp, GSON.toJson(inst));
            try {
                Files.move(tmp, p, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                Files.move(tmp, p, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ex) {
            System.err.println("[HudForge] No se pudo guardar la config: " + ex);
        }
    }

    private static int clampI(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    private static float clampF(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    private void fix() {
        Cfg d = new Cfg();
        if (hotbar == null) hotbar = d.hotbar;
        if (inventory == null) inventory = d.inventory;
        if (quickbar == null) quickbar = d.quickbar;
        if (crosshair == null) crosshair = d.crosshair;
        if (effects == null) effects = d.effects;
        if (bars == null) bars = d.bars;
        if (shield == null) shield = d.shield;
        if (shieldSound == null) shieldSound = new ShieldSoundCfg();
        if (menu == null) menu = new MenuCfg();
        if (sound == null) sound = new SoundCfg();
        if (menu.wins == null) menu.wins = new HashMap<>();

        for (String key : KEYS) {
            Element e = elementOf(key);
            e.scale = clampF(e.scale, 0.3f, 4f);
            e.opacity = clampF(e.opacity, 0.05f, 1f);
            e.style = clampI(e.style, 0, Designs.count(key) - 1);
            e.size = clampI(e.size, 1, 20);
            e.thickness = clampI(e.thickness, 1, 6);
            e.gap = clampI(e.gap, 0, 12);
        }

        menu.theme = clampI(menu.theme, 0, Theme.ALL.length - 1);
        menu.opacity = clampF(menu.opacity, 0.3f, 1f);
        menu.cornerBonus = clampI(menu.cornerBonus, -6, 6);
        menu.bubbles = clampI(menu.bubbles, 0, 80);
        menu.bubbleSpeed = clampF(menu.bubbleSpeed, 0.2f, 3f);
        menu.bubbleSize = clampF(menu.bubbleSize, 0.5f, 2f);
        menu.glow = clampF(menu.glow, 0f, 1f);
        menu.dim = clampF(menu.dim, 0f, 0.9f);
        menu.clickSound = clampI(menu.clickSound, 0, Sounds.CLICK_NAMES.length - 1);
        menu.volume = clampF(menu.volume, 0f, 1f);
        for (WinState w : menu.wins.values()) {
            if (w == null) continue;
            w.theme = clampI(w.theme, -1, Theme.ALL.length - 1);
            w.accent = clampI(w.accent, -1, Gfx.PALETTE.length - 1);
        }

        int n = Sounds.HIT_NAMES.length - 1;
        sound.hit = clampI(sound.hit, 0, n);
        sound.crit = clampI(sound.crit, 0, n);
        sound.sweep = clampI(sound.sweep, 0, n);
        sound.volume = clampF(sound.volume, 0f, 1.5f);
        sound.pitch = clampF(sound.pitch, 0.5f, 2f);

        shieldSound.sound = clampI(shieldSound.sound, 0, Sounds.SHIELD_NAMES.length - 1);
        shieldSound.volume = clampF(shieldSound.volume, 0f, 1f);
        shieldSound.pitch = clampF(shieldSound.pitch, 0.5f, 2f);
    }

    public static Element element(String key) { return inst.elementOf(key); }

    /** Estado de ventana (se crea si no existe). */
    public static WinState win(String id) {
        WinState w = inst.menu.wins.get(id);
        if (w == null) { w = new WinState(); inst.menu.wins.put(id, w); }
        return w;
    }

    public static void reset(String key) {
        element(key).set(new Cfg().elementOf(key));
    }

    private Element elementOf(String key) {
        switch (key) {
            case "hotbar": return hotbar;
            case "inventory": return inventory;
            case "quickbar": return quickbar;
            case "crosshair": return crosshair;
            case "effects": return effects;
            case "shield": return shield;
            default: return bars;
        }
    }

    /** Restablece el HUD (los elementos), conservando menú y sonidos. */
    public static void resetAll() {
        Cfg n = new Cfg();
        n.menu = inst.menu;
        n.sound = inst.sound;
        n.shieldSound = inst.shieldSound;
        inst = n;
        save();
    }
}
