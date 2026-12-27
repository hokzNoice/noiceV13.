package dev.nc.cosmetics;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Free look (maintenir Alt gauche) et free cam (F6, solo uniquement). */
public final class CameraTools {
    public static boolean freeLook, freeCam;
    public static float yaw, pitch;
    private static Vec3 pos = Vec3.ZERO, oldPos = Vec3.ZERO;
    private static CameraType previous;

    static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("nccosmetics", "camera"));
        KeyMapping look = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.nccosmetics.freelook", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));
        KeyMapping cam = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.nccosmetics.freecam", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (cam.consumeClick()) toggleFreeCam(mc);
            if (mc.player == null) {
                freeCam = false;
                freeLook = false;
                restore(mc);
                return;
            }
            if (freeCam) {
                if (!mc.hasSingleplayerServer() || !mc.player.isAlive()) toggleFreeCam(mc);
                else move(mc);
                return;
            }
            boolean wanted = NcClient.config.freeLook && look.isDown() && mc.screen == null;
            if (wanted && !freeLook) {
                start(mc);
                freeLook = true;
            } else if (!wanted && freeLook) {
                freeLook = false;
                restore(mc);
            }
        });
    }

    static void toggleFreeCam(Minecraft mc) {
        if (freeCam) {
            freeCam = false;
            restore(mc);
        } else if (mc.player != null && mc.hasSingleplayerServer()) {
            if (!freeLook) start(mc);
            freeLook = false;
            pos = oldPos = mc.player.getEyePosition();
            freeCam = true;
        }
    }

    private static void start(Minecraft mc) {
        previous = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
    }

    private static void restore(Minecraft mc) {
        if (previous != null) mc.options.setCameraType(previous);
        previous = null;
    }

    private static void move(Minecraft mc) {
        oldPos = pos;
        if (mc.screen != null) return;
        double speed = mc.options.keySprint.isDown() ? 1.2 : 0.5;
        double forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
        double side = (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
        double up = (mc.options.keyJump.isDown() ? 1 : 0) - (mc.options.keyShift.isDown() ? 1 : 0);
        double r = Math.toRadians(yaw);
        double fx = -Math.sin(r), fz = Math.cos(r);
        pos = pos.add((fx * forward - fz * side) * speed, up * speed, (fz * forward + fx * side) * speed);
    }

    public static Vec3 position(float partial) {
        return oldPos.lerp(pos, partial);
    }

    public static void turn(double dx, double dy) {
        yaw += (float) (dx * 0.15);
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) (dy * 0.15)));
    }
}
