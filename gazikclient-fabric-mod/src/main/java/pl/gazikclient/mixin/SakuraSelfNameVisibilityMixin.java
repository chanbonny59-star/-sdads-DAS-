package pl.gazikclient.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class SakuraSelfNameVisibilityMixin {
    @Inject(method="hasLabel", at=@At("RETURN"), cancellable=true)
    private void sakura$showOwnName(Entity entity, double squaredDistanceToCamera,
            CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (entity instanceof AbstractClientPlayerEntity player
                && client.player == player
                && client.options.getPerspective() != net.minecraft.client.option.Perspective.FIRST_PERSON) {
            cir.setReturnValue(true);
        }
    }
}
