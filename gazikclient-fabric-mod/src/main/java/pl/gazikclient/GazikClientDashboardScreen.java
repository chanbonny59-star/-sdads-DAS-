package pl.gazikclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Cherry-blossom themed crisp start panel with custom controls and no vanilla blur. */
public class GazikClientDashboardScreen extends Screen {
    private enum Page { HOME, HUD, TEXT, TAB, FRIENDS }
    private Page page = Page.HOME;
    private int x, y, w;

    public GazikClientDashboardScreen() { super(Text.literal("SakuraClient")); }

    @Override protected void init() {
        w = Math.min(520, width - 36);
        x = (width - w) / 2;
        y = (height - 350) / 2;
    }

    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) { }

    private void button(DrawContext c,String text,int bx,int by,int bw,int bh,int mx,int my,boolean primary) {
        boolean hover=mx>=bx&&mx<=bx+bw&&my>=by&&my<=by+bh;
        c.fill(bx,by,bx+bw,by+bh,primary?0xFFB94E79:(hover?0xFF70465E:0xFF493344));
        c.fill(bx,by,bx+bw,by+2,primary?0xFFFFB7D5:0xFFFFC5DE);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal(text),bx+bw/2,by+(bh-8)/2,0xFFFFFFFF);
    }

    @Override public void render(DrawContext c,int mx,int my,float delta) {
        // No full-screen fill: let the Minecraft world remain visible behind the menu.
        c.fill(x-20,y-24,x+w+20,y+300,0xC8352432);
        c.fill(x-20,y-24,x+w+20,y-20,0xFFFFB7D5);
        if(page==Page.HOME) {
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("✿  SAKURACLIENT"),width/2-5,y+24,0xFFFFC5DE);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("SAKURACLIENT"),width/2,y+65,0xFFFFB7D5);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("Twój klient. Twoje ustawienia."),width/2,y+88,0xFFFFEAF2);
            button(c,"⚙  KONFIGURACJA",x+40,y+120,w-80,38,mx,my,true);
            int bw=(w-100)/3;
            button(c,"HUD-y",x+40,y+170,bw,40,mx,my,false);
            button(c,"TEKST",x+50+bw,y+170,bw,40,mx,my,false);
            button(c,"TAB",x+60+2*bw,y+170,bw,40,mx,my,false);
            button(c,"ZNAJOMI",x+40,y+222,w-80,34,mx,my,false);
        } else {
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("GAZIKCLIENT  /  "+page.name()),width/2,y+35,0xFFFF7418);
            button(c,"← WRÓĆ",x+40,y+230,w-80,32,mx,my,false);
        }
    }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        if(button!=0)return super.mouseClicked(mx,my,button);
        if(page==Page.HOME) {
            if(hit(mx,my,x+40,y+120,w-80,38)) { MinecraftClient.getInstance().setScreen(new GazikHudEditorScreen()); return true; }
            int bw=(w-100)/3;
            if(hit(mx,my,x+40,y+170,bw,40)) { page=Page.HUD; return true; }
            if(hit(mx,my,x+50+bw,y+170,bw,40)) { page=Page.TEXT; return true; }
            if(hit(mx,my,x+60+2*bw,y+170,bw,40)) { page=Page.TAB; return true; }
            if(hit(mx,my,x+40,y+222,w-80,34)) { page=Page.FRIENDS; return true; }
        } else if(hit(mx,my,x+40,y+230,w-80,32)) { page=Page.HOME; return true; }
        return super.mouseClicked(mx,my,button);
    }
    private static boolean hit(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<=x+w&&my>=y&&my<=y+h;}
    @Override public boolean shouldPause(){return false;}
}
