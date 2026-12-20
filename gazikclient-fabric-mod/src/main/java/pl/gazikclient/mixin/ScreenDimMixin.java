package pl.gazikclient.mixin;

import pl.gazikclient.ClientConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenDimMixin {
    @Inject(method = "renderBackground", at = @At("TAIL"))
    private void gazikclient$dimGui(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (ClientConfig.get().interfaceDimGui) {
            Screen screen = (Screen)(Object)this;
            context.fill(0, 0, screen.width, screen.height, 0x55000000);
        }
    }
}
