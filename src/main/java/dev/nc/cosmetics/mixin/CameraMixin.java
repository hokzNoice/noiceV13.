package dev.nc.cosmetics.mixin;

import dev.nc.cosmetics.CameraTools;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void nc$camera(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        if (CameraTools.freeCam) {
            Vec3 p = CameraTools.position(partial);
            setRotation(CameraTools.yaw, CameraTools.pitch);
            setPosition(p.x, p.y, p.z);
        } else if (CameraTools.freeLook) {
            Vec3 eye = mc.player.getEyePosition(partial);
            Vec3 target = eye.subtract(Vec3.directionFromRotation(CameraTools.pitch, CameraTools.yaw).scale(4));
            // La caméra s'arrête devant les murs
            HitResult hit = mc.level.clip(new ClipContext(eye, target,
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            Vec3 p = eye.lerp(hit.getLocation(), 0.9);
            setRotation(CameraTools.yaw, CameraTools.pitch);
            setPosition(p.x, p.y, p.z);
        }
    }
}
