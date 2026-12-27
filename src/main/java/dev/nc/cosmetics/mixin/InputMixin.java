package dev.nc.cosmetics.mixin;

import dev.nc.cosmetics.CameraTools;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

@Mixin(KeyboardInput.class)
public abstract class InputMixin extends ClientInput {
    // Le personnage reste immobile pendant la free cam
    @Inject(method = "tick", at = @At("TAIL"))
    private void nc$freeze(CallbackInfo ci) {
        if (CameraTools.freeCam) {
            this.keyPresses = Input.EMPTY;
            this.moveVector = Vec2.ZERO;
        }
    }
}
