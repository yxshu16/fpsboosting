package yash.fpsboost.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yash.fpsboost.FpsBoost;

@Mixin(LevelRenderer.class)
public class SkyWeatherMixin {
    @Inject(method = {"addSkyPass", "addWeatherPass"}, at = @At("HEAD"), cancellable = true)
    private void fpsboost$skip(CallbackInfo ci) {
        if (FpsBoost.potato) ci.cancel();
    }
}
