package dev.nc.cosmetics;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public boolean cape = true, angelWings = false, darkWings = true, halo = true, crown = false;
    public boolean jumpCircles = true, hitEffects = true, shockwave = true, hud = true;

    public int sky = 0;
    public boolean netherCoords = true, totems = true, armorHp = true, shulkerPreview = true;
    public boolean crosshair = false;
    public int crosshairStyle = 0, crosshairSize = 4;
    public java.util.Map<String, int[]> positions = new java.util.HashMap<>();
    public java.util.Map<String, Integer> binds = new java.util.HashMap<>();
    public boolean blockEsp = false, storageEsp = false;
    public int espBlock = 0;
    public boolean freeLook = true;
    public boolean whiteTheme = false;

    // Couleurs du HUD et du panel : blanc et noir, ou violet et noir
    int background() { return whiteTheme ? 0xF0F4F4F4 : 0xF00A0710; }
    int hover() { return whiteTheme ? 0xFFDADADA : 0xFF241838; }
    int accent() { return whiteTheme ? 0xFF111111 : 0xFFB469FF; }
    int text() { return whiteTheme ? 0xFF111111 : 0xFFE9D4FF; }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nccosmetics.json");

    static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            System.err.println("[NC] config: " + e);
        }
        return new Config();
    }

    void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(this));
        } catch (Exception e) {
            System.err.println("[NC] config: " + e);
        }
    }
}
