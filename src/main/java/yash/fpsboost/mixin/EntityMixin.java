package yash.fpsboost.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yash.fpsboost.FpsBoost;

@Mixin(EntityRenderDispatcher.class)
public class EntityMixin {
    // Skip decorations more than 32 blocks from the camera. Players are never skipped.
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void fpsboost$cull(Entity e, Frustum frustum, double x, double y, double z,
                               CallbackInfoReturnable<Boolean> cir) {
        if (!FpsBoost.noDecor && !FpsBoost.mace) return;
        if ((e instanceof ArmorStand || e instanceof ItemFrame || e instanceof Painting || e instanceof ItemEntity)
                && e.distanceToSqr(x, y, z) > 32 * 32) {
            cir.setReturnValue(false);
        }
    }

    // Mace mode: players more than 32 blocks away lose outer skin layers and cape.
    @Inject(method = "extractEntity", at = @At("RETURN"))
    private void fpsboost$farPlayer(Entity e, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
        if (FpsBoost.mace && cir.getReturnValue() instanceof AvatarRenderState s && s.distanceToCameraSq > 32 * 32) {
            s.showHat = s.showJacket = s.showCape = false;
            s.showLeftSleeve = s.showRightSleeve = false;
            s.showLeftPants = s.showRightPants = false;
        }
    }
}
