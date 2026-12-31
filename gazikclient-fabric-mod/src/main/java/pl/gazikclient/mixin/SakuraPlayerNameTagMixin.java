package pl.gazikclient.mixin;

import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerEntityRenderer.class)
public abstract class SakuraPlayerNameTagMixin {
    @ModifyVariable(method="renderLabelIfPresent", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private Text sakura$brandPlayerName(Text original) {
        if (original == null) return null;
        return Text.literal("✿ ").setStyle(Style.EMPTY.withColor(0xFFB95E86).withBold(true)).append(original);
    }
}
