package dev.nc.cosmetics;

import java.util.List;
import java.util.function.BooleanSupplier;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

class MenuScreen extends Screen {
    private record Toggle(String name, BooleanSupplier value, Runnable flip) {}

    private static final int W = 140, ROW = 13, TOP = 14;
    private static final String[] TITLES = {"Visual", "Combat", "ESP (solo)"};
    private static final int[][] COLUMNS = {{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 21}, {15, 16, 17}, {18, 19, 20}}; // 21 = sky
    private static final boolean[] OPEN = {true, true, true};
    private final List<Toggle> toggles = modules();
    private static final String[] STYLES = {"Cross", "Dot", "Cross + Dot", "Circle"};
    private static final String SKY = "Sky";
    private static final java.util.Set<Integer> HELD = new java.util.HashSet<>();
    private String waiting; // module qui attend sa touche
    private int dragging = -1;
    private double grabX, grabY;
    private boolean moved;
    private static final String[] SKIES = {"Normal", "Golden Sunset", "Galaxy", "Pink", "Aurora", "Dawn", "Blood Moon"};

    MenuScreen() {
        super(Component.literal("NC Cosmetics"));
    }

    private static List<Toggle> modules() {
        Config c = NcClient.config;
        return List.of(
            new Toggle("NC Cape", () -> c.cape, () -> c.cape = !c.cape),
            new Toggle("Angel Wings", () -> c.angelWings, () -> { c.angelWings = !c.angelWings; c.darkWings = false; }),
            new Toggle("Dark Wings", () -> c.darkWings, () -> { c.darkWings = !c.darkWings; c.angelWings = false; }),
            new Toggle("Halo", () -> c.halo, () -> c.halo = !c.halo),
            new Toggle("Crown", () -> c.crown, () -> c.crown = !c.crown),
            new Toggle("Jump Circles", () -> c.jumpCircles, () -> c.jumpCircles = !c.jumpCircles),
            new Toggle("Hit Effects", () -> c.hitEffects, () -> c.hitEffects = !c.hitEffects),
            new Toggle("Shockwave", () -> c.shockwave, () -> c.shockwave = !c.shockwave),
            new Toggle("HUD", () -> c.hud, () -> c.hud = !c.hud),
            new Toggle("Free look (Alt)", () -> c.freeLook, () -> c.freeLook = !c.freeLook),
            new Toggle("Free cam (F6)", () -> CameraTools.freeCam, () -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof MenuScreen) mc.setScreen(null);
                CameraTools.toggleFreeCam(mc);
            }),
            new Toggle("Crosshair", () -> c.crosshair, () -> c.crosshair = !c.crosshair),
            new Toggle("Crosshair Style", () -> false, () -> c.crosshairStyle = Math.floorMod(c.crosshairStyle + 1, STYLES.length)),
            new Toggle("Crosshair Size", () -> false, () -> c.crosshairSize = c.crosshairSize >= 10 ? 2 : c.crosshairSize + 1),
            new Toggle("Nether Coords", () -> c.netherCoords, () -> c.netherCoords = !c.netherCoords),
            new Toggle("Totem Count", () -> c.totems, () -> c.totems = !c.totems),
            new Toggle("Armor HP", () -> c.armorHp, () -> c.armorHp = !c.armorHp),
            new Toggle("Shulker Preview", () -> c.shulkerPreview, () -> c.shulkerPreview = !c.shulkerPreview),
            new Toggle("Block ESP", () -> c.blockEsp, () -> { c.blockEsp = !c.blockEsp; Esp.rescan(); }),
            new Toggle("ESP Block", () -> false, () -> { c.espBlock = Math.floorMod(c.espBlock + 1, Esp.NAMES.length); Esp.rescan(); }),
            new Toggle("Storage ESP", () -> c.storageEsp, () -> c.storageEsp = !c.storageEsp));
    }

    private static String label(String name) {
        Config c = NcClient.config;
        if (name.equals("Crosshair Style")) return "Style: " + STYLES[Math.floorMod(c.crosshairStyle, STYLES.length)];
        if (name.equals("Crosshair Size")) return "Size: " + c.crosshairSize;
        if (name.equals("ESP Block")) return "Block: " + Esp.NAMES[Math.floorMod(c.espBlock, Esp.NAMES.length)];
        return name;
    }

    private static void nextSky() {
        NcClient.config.sky = Math.floorMod(NcClient.config.sky + 1, SKIES.length);
    }

    /** Appelé à chaque tick : active/désactive les modules dont la touche vient d'être pressée. */
    static void tickBinds(Minecraft mc) {
        Config c = NcClient.config;
        for (var bind : c.binds.entrySet()) {
            int key = bind.getValue();
            if (!InputConstants.isKeyDown(mc.getWindow(), key)) {
                HELD.remove(key);
                continue;
            }
            if (!HELD.add(key) || mc.screen != null || mc.player == null) continue;
            // Plusieurs modules peuvent partager la même touche
            c.binds.forEach((name, k) -> {
                if (k != key) return;
                if (name.equals(SKY)) nextSky();
                else modules().stream().filter(t -> t.name().equals(name)).forEach(t -> t.flip().run());
            });
            c.save();
        }
    }

    private static String keyName(int key) {
        return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    private int colX(int col) {
        int[] p = NcClient.config.positions.get(TITLES[col]);
        int x = p != null ? p[0] : width / 2 - (TITLES.length * (W + 8) - 8) / 2 + col * (W + 8);
        return Math.max(0, Math.min(width - W, x)); // reste toujours à l'écran
    }

    private int colY(int col) {
        int[] p = NcClient.config.positions.get(TITLES[col]);
        return Math.max(0, Math.min(height - ROW, p != null ? p[1] : TOP));
    }

    private boolean over(int col, int row, double mx, double my) {
        int x = colX(col), y = colY(col) + row * ROW;
        return mx >= x && mx < x + W && my >= y && my < y + ROW;
    }

    private boolean overColor(int i, double mx, double my) {
        int x = width - 50 + i * 22;
        return mx >= x && mx < x + 18 && my >= 8 && my < 26;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Config c = NcClient.config;

        for (int col = 0; col < COLUMNS.length; col++) {
            int x = colX(col), top = colY(col);
            g.fill(x, top, x + W, top + ROW, c.background());
            g.fill(x, top, x + W, top + 2, c.accent());
            g.drawString(font, TITLES[col], x + 6, top + 5, c.text(), false);
            g.drawString(font, OPEN[col] ? "-" : "+", x + W - 12, top + 5, c.text(), false);
            if (!OPEN[col]) continue;

            for (int r = 0; r < COLUMNS[col].length; r++) {
                int id = COLUMNS[col][r], y = top + (r + 1) * ROW;
                boolean sky = id == toggles.size();
                boolean on = sky ? c.sky != 0 : toggles.get(id).value().getAsBoolean();
                String name = sky ? SKIES[Math.floorMod(c.sky, SKIES.length)] : toggles.get(id).name();
                g.fill(x, y, x + W, y + ROW, over(col, r + 1, mouseX, mouseY) ? c.hover() : c.background());
                if (on) g.fill(x + 3, y + 1, x + W - 3, y + ROW - 1, c.accent());
                int color = on ? 0xFFFFFFFF : c.text();
                g.drawString(font, sky ? "Sky: " + name : label(name), x + 7, y + 3, color, false);
                String id2 = sky ? SKY : name;
                Integer key = c.binds.get(id2);
                String tag = id2.equals(waiting) ? "..." : key == null ? "" : "[" + keyName(key) + "]";
                g.drawString(font, tag, x + W - 6 - font.width(tag), y + 3, color, false);
            }
        }

        // Nom du client en haut à gauche
        g.drawString(font, "Noice Client", 4, 4, c.whiteTheme ? 0xFFFFFFFF : c.accent(), true);

        String help = waiting == null ? "Right-click: set a key" : "Press a key (Delete: remove, Esc: cancel)";
        g.drawCenteredString(font, help, width / 2, height - 14, 0xFFFFFFFF);

        // Boutons de couleur : blanc puis violet
        for (int i = 0; i < 2; i++) {
            int x = width - 50 + i * 22;
            boolean selected = c.whiteTheme == (i == 0);
            g.fill(x - 1, 7, x + 19, 27, selected || overColor(i, mouseX, mouseY) ? 0xFFFFD447 : 0xFF000000);
            g.fill(x, 8, x + 18, 26, i == 0 ? 0xFFFFFFFF : 0xFF8B3DFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() > 1) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        Config c = NcClient.config;
        for (int i = 0; i < 2; i++) {
            if (overColor(i, mx, my)) {
                c.whiteTheme = i == 0;
                c.save();
                return true;
            }
        }
        for (int col = 0; col < COLUMNS.length; col++) {
            if (over(col, 0, mx, my)) {
                if (event.button() == 0) {
                    dragging = col;
                    grabX = mx - colX(col);
                    grabY = my - colY(col);
                    moved = false;
                }
                return true;
            }
            for (int r = 0; OPEN[col] && r < COLUMNS[col].length; r++) {
                if (!over(col, r + 1, mx, my)) continue;
                int id = COLUMNS[col][r];
                if (event.button() == 1) {
                    waiting = id == toggles.size() ? SKY : toggles.get(id).name();
                    return true;
                }
                if (id == toggles.size()) nextSky();
                else toggles.get(id).flip().run();
                c.save();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (dragging < 0) return super.mouseDragged(event, deltaX, deltaY);
        int x = (int) (event.x() - grabX), y = (int) (event.y() - grabY);
        if (!moved && Math.abs(x - colX(dragging)) < 3 && Math.abs(y - colY(dragging)) < 3) return true;
        moved = true;
        NcClient.config.positions.put(TITLES[dragging], new int[]{x, y});
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging < 0) return super.mouseReleased(event);
        // Simple clic sur le titre : ouvrir/fermer. Glisser : déplacer.
        if (moved) NcClient.config.save();
        else OPEN[dragging] = !OPEN[dragging];
        dragging = -1;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting != null) {
            int key = event.key();
            if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                NcClient.config.binds.remove(waiting);
            } else if (key != GLFW.GLFW_KEY_ESCAPE) {
                // Maj droite reste réservée au panel
                if (key == GLFW.GLFW_KEY_RIGHT_SHIFT || key < 0) return true;
                NcClient.config.binds.put(waiting, key);
                HELD.add(key);
            }
            waiting = null;
            NcClient.config.save();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
