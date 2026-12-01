package com.hudforge;

import com.hudforge.screen.EditHudScreen;
import com.hudforge.screen.HudMenuScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Indicador del escudo: el icono vanilla del escudo, en verde cuando puedes cubrirte y en rojo cuando te lo
 * stunearon (cooldown tras un hacha). También detecta el momento del stun para el sonido.
 * color = escudo listo, accent = escudo stuneado, flagA = mostrar solo con un escudo en la mano.
 */
public final class ShieldRenderer {
    private ShieldRenderer() {}

    public static final int SIZE = 20;
    public static final String[] STYLES = {"Escudo teñido", "Escudo con halo"};

    private static ItemStack icon;
    private static boolean init, wasStunned;

    private static ItemStack icon() {
        if (icon == null) icon = new ItemStack(Items.SHIELD);
        return icon;
    }

    /** true mientras el escudo está en cooldown (stuneado). */
    public static boolean stunned(ClientPlayerEntity p) {
        return p.getItemCooldownManager().isCoolingDown(icon());
    }

    /** Una vez por tick: si el escudo pasa de listo a stuneado, suena el sonido elegido. */
    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) { init = false; return; }
        boolean now = stunned(p);
        if (init && now && !wasStunned) Sounds.shieldBroken();
        wasStunned = now;
        init = true;
    }

    public static void render(DrawContext c) {
        Cfg.Element e = Cfg.get().shield;
        if (!e.enabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.options.hudHidden) return;

        boolean has = p.getMainHandStack().isOf(Items.SHIELD) || p.getOffHandStack().isOf(Items.SHIELD);
        boolean preview = mc.currentScreen instanceof EditHudScreen || mc.currentScreen instanceof HudMenuScreen;
        if (!preview && e.flagA && !has) return;

        // en el menú / modo mover sin escudo en mano se alternan los dos colores para verlos
        boolean stun = preview && !has ? ((System.currentTimeMillis() / 1500L) & 1L) == 1L : stunned(p);
        int col = stun ? e.accent : e.color;
        float o = e.opacity;

        HudElement.SHIELD.begin(c, mc);
        if (e.style == 1) {
            Gfx.round(c, 0, 0, SIZE, SIZE, Gfx.a(col, 0.35f * o));
            Gfx.roundFrame(c, 0, 0, SIZE, SIZE, Gfx.a(col, 0.9f * o));
        }
        try {
            RenderSystem.setShaderColor(((col >> 16) & 0xFF) / 255f, ((col >> 8) & 0xFF) / 255f, (col & 0xFF) / 255f, o);
            c.drawItem(icon(), 2, 2);
        } finally {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }
        HudElement.SHIELD.end(c);
    }
}
