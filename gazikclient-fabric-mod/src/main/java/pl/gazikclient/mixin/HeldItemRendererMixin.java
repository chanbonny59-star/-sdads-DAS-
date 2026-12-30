package pl.gazikclient.mixin;

import pl.gazikclient.ClientConfig;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void gazikclient$beginTransforms(AbstractClientPlayerEntity player, float tickDelta, float pitch,
            Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        ClientConfig c=ClientConfig.get();
        matrices.push();
        if(c.viewModelEnabled){
            boolean off=hand==Hand.OFF_HAND;
            float x=off?c.viewOffX:c.viewMainX, y=off?c.viewOffY:c.viewMainY, z=off?c.viewOffZ:c.viewMainZ;
            float rx=off?c.viewOffRotX:c.viewMainRotX, ry=off?c.viewOffRotY:c.viewMainRotY, rz=off?c.viewOffRotZ:c.viewMainRotZ;
            float scale=off?c.viewOffScale:c.viewMainScale;
            matrices.translate(x,y,z);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz));
            matrices.scale(scale,scale,scale);
        }
        if(c.lowShield && item.getItem() instanceof ShieldItem) matrices.scale(0.62f,0.62f,0.62f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void gazikclient$endTransforms(AbstractClientPlayerEntity player, float tickDelta, float pitch,
            Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.pop();
    }
}
