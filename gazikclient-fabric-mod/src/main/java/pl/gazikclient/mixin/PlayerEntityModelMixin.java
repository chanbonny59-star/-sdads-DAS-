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
        float fadeIn = Math.min(1.0F, t / 0.16F);
        float fadeOut = Math.min(1.0F, (active.endsAt() - now) / 0.20F);
        float fade = Math.max(0.0F, Math.min(fadeIn, fadeOut));

        if ("DAB".equals(active.emote())) {
            // Right forearm crosses the face; left arm points diagonally up and away.
            model.body.roll = -0.16F * fade;
            model.body.pitch = -0.08F * fade;
            model.head.roll = 0.20F * fade;
            model.head.pitch = 0.34F * fade;
            model.rightArm.pitch = -1.30F * fade;
            model.rightArm.yaw = -0.52F * fade;
            model.rightArm.roll = -0.92F * fade;
            model.leftArm.pitch = -2.05F * fade;
            model.leftArm.yaw = 0.48F * fade;
            model.leftArm.roll = 0.62F * fade;
        } else if ("MACHANIE".equals(active.emote())) {
            float wave = (float)Math.sin(t * 11.0F) * 0.38F;
            model.rightArm.pitch = (-2.35F + wave) * fade;
            model.rightArm.yaw = -0.18F * fade;
            model.rightArm.roll = -0.12F * fade;
        } else if ("67".equals(active.emote())) {
            // The "6-7" meme: both elbows out, forearms held apart like balancing scales.
            float bob = (float)Math.sin(t * 7.0F) * 0.16F;
            float alternate = (float)Math.sin(t * 5.5F) * 0.12F;
            model.body.roll = 0.04F * fade;
            model.leftArm.pitch = (-1.05F + bob) * fade;
            model.leftArm.yaw = (0.62F + alternate) * fade;
            model.leftArm.roll = 0.82F * fade;
            model.rightArm.pitch = (-0.78F - bob) * fade;
            model.rightArm.yaw = (-0.62F - alternate) * fade;
            model.rightArm.roll = -0.82F * fade;
            model.head.pitch = (0.04F + bob * 0.25F) * fade;
        }
    }
}
