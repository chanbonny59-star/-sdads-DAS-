package pl.gazikclient.mixin;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.gazikclient.EmoteSync;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin {
    @Inject(method = "setAngles", at = @At("TAIL"))
    private void sakura$applyEmote(PlayerEntityRenderState state, CallbackInfo ci) {
        EmoteSync.Active active = EmoteSync.get(state.id);
        if (active == null) return;
        PlayerEntityModel model = (PlayerEntityModel)(Object)this;
        long now = System.currentTimeMillis();
        float t = (now - active.startedAt()) / 1000.0F;
        float fadeIn = Math.min(1.0F, t / 0.12F);
        float fadeOut = Math.min(1.0F, (active.endsAt() - now) / 0.24F);
        float fade = Math.max(0.0F, Math.min(fadeIn, fadeOut));
        switch (active.emote()) {
            case "DAB" -> {
                float beat = (float)Math.sin(t * 8.0F) * 0.035F;
                model.body.roll = -0.18F * fade;
                model.body.pitch = -0.05F * fade;
                model.head.roll = 0.26F * fade;
                model.head.pitch = 0.42F * fade;
                model.rightArm.pitch = (-1.38F + beat) * fade;
                model.rightArm.yaw = -0.62F * fade;
                model.rightArm.roll = -1.02F * fade;
                model.leftArm.pitch = -2.35F * fade;
                model.leftArm.yaw = 0.48F * fade;
                model.leftArm.roll = 0.72F * fade;
            }
            case "MACHANIE" -> {
                float wave = (float)Math.sin(t * 12.0F) * 0.52F;
                model.rightArm.pitch = (-2.35F + wave) * fade;
                model.rightArm.yaw = -0.20F * fade;
                model.rightArm.roll = -0.12F * fade;
            }
            case "67" -> {
                float bob = (float)Math.sin(t * 8.0F) * 0.20F;
                float sway = (float)Math.sin(t * 4.0F) * 0.10F;
                model.body.roll = (float)Math.sin(t * 4.0F) * 0.035F * fade;
                model.leftArm.pitch = (-1.20F + bob) * fade;
                model.leftArm.yaw = (0.62F + sway) * fade;
                model.leftArm.roll = 0.90F * fade;
                model.rightArm.pitch = (-1.20F - bob) * fade;
                model.rightArm.yaw = (-0.62F - sway) * fade;
                model.rightArm.roll = -0.90F * fade;
                model.head.pitch = (float)Math.sin(t * 8.0F) * 0.06F * fade;
            }
            case "TWERK" -> {
                float pulse = (float)Math.sin(t * 15.0F);
                model.body.pitch = (0.30F + Math.max(0.0F, pulse) * 0.24F) * fade;
                model.body.roll = (float)Math.sin(t * 7.5F) * 0.08F * fade;
                model.leftLeg.pitch = (0.48F + pulse * 0.16F) * fade;
                model.rightLeg.pitch = (0.48F - pulse * 0.16F) * fade;
                model.leftArm.pitch = -0.78F * fade;
                model.rightArm.pitch = -0.78F * fade;
                model.leftArm.roll = 0.82F * fade;
                model.rightArm.roll = -0.82F * fade;
                model.head.pitch = -0.12F * fade;
            }
            default -> { }
        }
    }
}
