package yash.fpsboost.mixin;

import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yash.fpsboost.FpsBoost;

@Mixin(TextureAtlas.class)
public class AnimationMixin {
    @Inject(method = "cycleAnimationFrames", at = @At("HEAD"), cancellable = true)
    private void fpsboost$freeze(CallbackInfo ci) {
        if (FpsBoost.freeze) ci.cancel();
    }
}
