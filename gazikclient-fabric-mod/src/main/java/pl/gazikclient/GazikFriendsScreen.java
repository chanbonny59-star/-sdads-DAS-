package pl.gazikclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Local friends list. Online synchronization is intentionally not claimed. */
public class GazikFriendsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget nameField;
    public GazikFriendsScreen(Screen parent) { super(Text.literal("SakuraClient — Znajomi")); this.parent=parent; }

    @Override protected void init() {
        int cx=width/2;
        nameField=new TextFieldWidget(textRenderer,cx-120,height/2-48,240,22,Text.literal("Nick znajomego"));
        nameField.setMaxLength(16);
        nameField.setPlaceholder(Text.literal("Wpisz nick Minecraft"));
        addDrawableChild(nameField);
        addDrawableChild(ButtonWidget.builder(Text.literal("Dodaj"),b->{
            String name=nameField.getText().trim();
            if(name.matches("[A-Za-z0-9_]{3,16}") && !ClientConfig.get().friends.contains(name)){
                ClientConfig.get().friends.add(name);ClientConfig.save();nameField.setText("");
            }
        }).dimensions(cx-120,height/2-16,112,22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"),b->MinecraftClient.getInstance().setScreen(parent))
            .dimensions(cx+8,height/2-16,112,22).build());
        int y=height/2+24;
        for(int i=0;i<ClientConfig.get().friends.size()&&i<6;i++){
            final String friend=ClientConfig.get().friends.get(i);
            final int rowY=y+i*26;
            addDrawableChild(ButtonWidget.builder(Text.literal("Usuń "+friend),b->{
                ClientConfig.get().friends.remove(friend);ClientConfig.save();clearAndInit();
            }).dimensions(cx-90,rowY,180,20).build());
        }
    }
    @Override public void renderBackground(DrawContext ctx,int mouseX,int mouseY,float delta) { }
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta) {
        ctx.fill(width/2-165,height/2-100,width/2+165,height/2+205,0xD82B1D29);
        ctx.fill(width/2-165,height/2-100,width/2+165,height/2-96,0xFFFFB7D5);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("✿  SAKURACLIENT — ZNAJOMI"),width/2,height/2-86,0xFFFFDCEC);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("Lista lokalna · "+ClientConfig.get().friends.size()+" znajomych"),width/2,height/2+10,0xFFE0B9CD);
        super.render(ctx,mouseX,mouseY,delta);
    }
    @Override public boolean shouldPause(){return false;}
}
