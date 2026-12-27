package dev.nc.cosmetics;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Remplace le viseur vanilla quand le module est activé. */
final class Crosshair {
    static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            if (!NcClient.config.crosshair) {
                vanilla.render(g, delta);
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) return;
            draw(g);
        });
    }

    private static void draw(GuiGraphics g) {
        Config c = NcClient.config;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2, s = c.crosshairSize;
        int color = c.whiteTheme ? 0xFFFFFFFF : 0xFFB469FF;
        int style = Math.floorMod(c.crosshairStyle, 4);
        if (style == 0 || style == 2) {
            g.fill(x - s, y, x - 1, y + 1, color);
            g.fill(x + 2, y, x + s + 1, y + 1, color);
            g.fill(x, y - s, x + 1, y - 1, color);
            g.fill(x, y + 2, x + 1, y + s + 1, color);
        }
        if (style == 1) {
            int r = Math.max(1, s / 3);
            g.fill(x - r + 1, y - r + 1, x + r, y + r, color);
        }
        if (style == 2) g.fill(x, y, x + 1, y + 1, color);
        if (style == 3) {
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24;
                int px = x + (int) Math.round(Math.cos(a) * s), py = y + (int) Math.round(Math.sin(a) * s);
                g.fill(px, py, px + 1, py + 1, color);
            }
        }
    }
}
