package pl.gazikclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Drag-and-drop positioning editor for the actual in-game HUD widgets. */
public class GazikHudLayoutScreen extends Screen {
    private static final class Item {
        final String name;
        final java.util.function.BooleanSupplier enabled;
        final java.util.function.IntSupplier getX, getY;
        final java.util.function.IntConsumer setX, setY;
        int w, h;
        Item(String name, java.util.function.BooleanSupplier enabled,
             java.util.function.IntSupplier getX, java.util.function.IntSupplier getY,
             java.util.function.IntConsumer setX, java.util.function.IntConsumer setY, int w, int h) {
            this.name=name; this.enabled=enabled; this.getX=getX; this.getY=getY;
            this.setX=setX; this.setY=setY; this.w=w; this.h=h;
        }
    }

    private final List<Item> items = new ArrayList<>();
    private Item dragging;
    private int dragOffsetX, dragOffsetY;

    public GazikHudLayoutScreen() {
        super(Text.literal("GazikClient — Edytor HUD"));
        ClientConfig c = ClientConfig.get();
        items.add(new Item("FPS", () -> c.showFps, () -> c.fpsX, () -> c.fpsY, v -> c.fpsX=v, v -> c.fpsY=v, 92, 18));
        items.add(new Item("Koordynaty", () -> c.showCoords, () -> c.coordsX, () -> c.coordsY, v -> c.coordsX=v, v -> c.coordsY=v, 150, 18));
        items.add(new Item("Ping", () -> c.showPing, () -> c.pingX, () -> c.pingY, v -> c.pingX=v, v -> c.pingY=v, 100, 18));
        items.add(new Item("Keystrokes", () -> c.showKeystrokes, () -> c.keysX, () -> c.keysY, v -> c.keysX=v, v -> c.keysY=v, 76, 62));
        items.add(new Item("Armor", () -> c.showArmorStatus, () -> c.armorX, () -> c.armorY, v -> c.armorX=v, v -> c.armorY=v, 130, 42));
        items.add(new Item("CPS", () -> c.showCps, () -> c.cpsX, () -> c.cpsY, v -> c.cpsX=v, v -> c.cpsY=v, 120, 18));
        items.add(new Item("Efekty", () -> c.showEffects, () -> c.effectsX, () -> c.effectsY, v -> c.effectsX=v, v -> c.effectsY=v, 120, 32));
        items.add(new Item("Cooldown", () -> c.showItemCooldown, () -> c.cooldownX, () -> c.cooldownY, v -> c.cooldownX=v, v -> c.cooldownY=v, 145, 18));
    }

    @Override protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> {
            ClientConfig.save();
            MinecraftClient.getInstance().setScreen(new GazikHudEditorScreen());
        }).dimensions(width - 104, 12, 92, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset pozycji"), b -> resetPositions())
            .dimensions(width - 206, 12, 94, 22).build());
    }

    private void resetPositions() {
        ClientConfig c=ClientConfig.get();
        c.fpsX=8; c.fpsY=8; c.coordsX=8; c.coordsY=24; c.pingX=8; c.pingY=122;
        c.keysX=8; c.keysY=48; c.armorX=8; c.armorY=144;
        c.cpsX=8; c.cpsY=166; c.effectsX=8; c.effectsY=190; c.cooldownX=8; c.cooldownY=214;
        ClientConfig.save();
    }

    @Override public void renderBackground(DrawContext ctx,int mouseX,int mouseY,float delta) { }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Keep the Minecraft world visible behind the HUD layout editor.
        ctx.fill(0,0,width,3,0xFFFFB7D5);
        ctx.drawTextWithShadow(textRenderer, Text.literal("SAKURA HUD — przeciągnij elementy myszką"), 12, 16, 0xFFFFF5FA);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Przeciągnij element. Pozycja X/Y jest widoczna przy każdym HUD."), 12, 32, 0xFFFFDCEC);
        if(dragging!=null)ctx.drawTextWithShadow(textRenderer,Text.literal("PRZESUWASZ: "+dragging.name+"  X: "+dragging.getX.getAsInt()+"  Y: "+dragging.getY.getAsInt()),12,48,0xFFFFB7D5);
        for (Item item: items) {
            if (!item.enabled.getAsBoolean()) continue;
            int x=item.getX.getAsInt(), y=item.getY.getAsInt();
            boolean hover=mouseX>=x-3&&mouseX<=x+item.w+3&&mouseY>=y-3&&mouseY<=y+item.h+3;
            int color=dragging==item?0xF0D64A91:(hover?0xE0A64E80:0xD02C1B30);
            ctx.fill(x-2,y-2,x+item.w+2,y+item.h+2,color);
            ctx.fill(x-2,y-2,x+item.w+2,y-1,0xFFFFB7D5);
            ctx.drawTextWithShadow(textRenderer, Text.literal(item.name+"  ⠿  ("+x+", "+y+")"), x+4,y+4,0xFFFFFFFF);
        }
        super.render(ctx,mouseX,mouseY,delta);
    }

    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        if (button==0) {
            for (int i=items.size()-1;i>=0;i--) {
                Item item=items.get(i);
                if (!item.enabled.getAsBoolean()) continue;
                int x=item.getX.getAsInt(), y=item.getY.getAsInt();
                if (mouseX>=x-2 && mouseX<=x+item.w+2 && mouseY>=y-2 && mouseY<=y+item.h+2) {
                    dragging=item; dragOffsetX=(int)mouseX-x; dragOffsetY=(int)mouseY-y;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }

    @Override public boolean mouseDragged(double mouseX,double mouseY,int button,double deltaX,double deltaY) {
        if (dragging!=null && button==0) {
            dragging.setX.accept(Math.max(0,Math.min(width-dragging.w,(int)mouseX-dragOffsetX)));
            dragging.setY.accept(Math.max(0,Math.min(height-dragging.h,(int)mouseY-dragOffsetY)));
            ClientConfig.save();
            return true;
        }
        return super.mouseDragged(mouseX,mouseY,button,deltaX,deltaY);
    }

    @Override public boolean mouseReleased(double mouseX,double mouseY,int button) {
        if (button==0) { dragging=null; ClientConfig.save(); return true; }
        return super.mouseReleased(mouseX,mouseY,button);
    }

    @Override public boolean shouldPause() { return false; }
}
