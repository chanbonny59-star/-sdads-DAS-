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
        float fade = Math.min(1.0F, Math.min(t / 0.18F, (active.endsAt() - now) / 0.22F));
        fade = Math.max(0.0F, fade);
        if ("DAB".equals(active.emote())) {
            model.body.roll += -0.22F * fade;
            model.head.roll += 0.28F * fade;
            model.head.pitch += 0.10F * fade;
            model.rightArm.pitch += -1.65F * fade;
            model.rightArm.yaw += -0.72F * fade;
            model.rightArm.roll += -0.95F * fade;
            model.leftArm.pitch += -0.72F * fade;
            model.leftArm.yaw += 0.18F * fade;
            model.leftArm.roll += 0.30F * fade;
        } else if ("MACHANIE".equals(active.emote())) {
            float wave = (float)Math.sin(t * 11.0F) * 0.42F;
            model.rightArm.pitch += (-2.55F + wave) * fade;
            model.rightArm.roll += (-0.12F + wave * 0.25F) * fade;
        }
    }
}
