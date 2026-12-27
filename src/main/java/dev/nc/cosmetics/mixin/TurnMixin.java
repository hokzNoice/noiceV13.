package dev.nc.cosmetics.mixin;

import dev.nc.cosmetics.CameraTools;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

@Mixin(Entity.class)
public class TurnMixin {
    // La souris tourne la caméra libre au lieu du joueur
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void nc$turn(double dx, double dy, CallbackInfo ci) {
        if ((CameraTools.freeCam || CameraTools.freeLook) && (Object) this == Minecraft.getInstance().player) {
            CameraTools.turn(dx, dy);
            ci.cancel();
        }
    }
}
