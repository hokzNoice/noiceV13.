package dev.nc.cosmetics.mixin;

import dev.nc.cosmetics.NcClient;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void nc$sky(ClientLevel level, float partialTick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        int sky = NcClient.config.sky;
        if (sky <= 0) return;
        float time = level.getGameTime() + partialTick;
        float wave = 0.5f + 0.5f * (float) Math.sin(time * 0.02f);
        switch (sky) {
            case 1 -> nc$set(state, 0xFFD96A45, 0xFFFFB347, 1.38f, 0.0f);
            case 2 -> nc$set(state, mix(0xFF0B0620, 0xFF25104A, wave), 0x806A2FBF, 3.14f, 1.0f);
            case 3 -> nc$set(state, 0xFFF29AD0, 0xFFC77DFF, 1.25f, 0.25f);
            case 4 -> nc$set(state, mix(0xFF06303A, 0xFF2A1458, wave),
                    mix(0xC03CFFB0, 0xC0A45CFF, 1 - wave), 1.62f, 0.9f);
            case 5 -> nc$set(state, 0xFF7FA8E8, 0xFFFF9EAA, -1.42f, 0.15f);
            case 6 -> nc$set(state, 0xFF2A0508, 0xC0C01820, 3.14f, 0.6f);
            default -> { }
        }
    }

    @Unique
    private static void nc$set(SkyRenderState state, int color, int horizon, float sunAngle, float stars) {
        state.skyColor = color;
        state.sunriseAndSunsetColor = horizon;
        state.sunAngle = sunAngle;
        state.moonAngle = sunAngle + 3.14159f;
        state.starBrightness = stars;
    }

    @Unique
    private static int mix(int a, int b, float k) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = a >>> shift & 255, y = b >>> shift & 255;
            out |= (int) (x + (y - x) * k) << shift;
        }
        return out;
    }
}
