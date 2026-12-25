package pl.gazikclient.mixin;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.gazikclient.EmoteSync;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;

    @Inject(method = "setAngles", at = @At("TAIL"))
    private void sakura$applyEmote(PlayerEntityRenderState state, CallbackInfo ci) {
        EmoteSync.Active active = EmoteSync.get(state.id);
        if (active == null) return;
        float t = (System.currentTimeMillis() - active.startedAt()) / 1000.0F;
        float fade = Math.min(1.0F, Math.min(t / 0.18F, (active.endsAt() - System.currentTimeMillis()) / 0.22F));
        fade = Math.max(0.0F, fade);
        if ("DAB".equals(active.emote())) {
            body.roll += -0.22F * fade;
            head.roll += 0.28F * fade;
            head.pitch += 0.10F * fade;
            rightArm.pitch += -1.65F * fade;
            rightArm.yaw += -0.72F * fade;
            rightArm.roll += -0.95F * fade;
            leftArm.pitch += -0.72F * fade;
            leftArm.yaw += 0.18F * fade;
            leftArm.roll += 0.30F * fade;
        } else {
            float wave = (float)Math.sin(t * 11.0F) * 0.42F;
            rightArm.pitch += (-2.55F + wave) * fade;
            rightArm.roll += (-0.12F + wave * 0.25F) * fade;
        }
    }
}
