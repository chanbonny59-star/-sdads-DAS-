package pl.gazikclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Lunar-inspired translucent mod browser opened with Right Shift. */
public class GazikClientDashboardScreen extends Screen {
    private enum Tab { MODS, SETTINGS, WAYPOINTS }
    private enum Filter { ALL, NEW, HUD, SERVER, MECHANIC }
    private static final class ModCard {
        final String name, category, icon;
        final BooleanSupplier enabled;
        final Consumer<Boolean> setter;
        ModCard(String name, String category, String icon, BooleanSupplier enabled, Consumer<Boolean> setter) {
            this.name=name; this.category=category; this.icon=icon; this.enabled=enabled; this.setter=setter;
        }
    }

    private Tab tab=Tab.MODS;
    private Filter filter=Filter.ALL;
    private int scroll=0;
    private int panelX,panelY,panelW,panelH,contentX,contentY,contentW;
    private final List<ModCard> cards=new ArrayList<>();

    public GazikClientDashboardScreen() {
        super(Text.literal("SakuraClient"));
        ClientConfig c=ClientConfig.get();
        cards.add(new ModCard("FPS","HUD","◴",()->c.showFps,v->c.showFps=v));
        cards.add(new ModCard("Współrzędne","HUD","⌖",()->c.showCoords,v->c.showCoords=v));
        cards.add(new ModCard("Ping","SERVER","◉",()->c.showPing,v->c.showPing=v));
        cards.add(new ModCard("Keystrokes","HUD","⌨",()->c.showKeystrokes,v->c.showKeystrokes=v));
        cards.add(new ModCard("CPS","MECHANIC","◉",()->c.showCps,v->c.showCps=v));
        cards.add(new ModCard("Toggle Sprint","MECHANIC","➤",()->c.toggleSprint,v->c.toggleSprint=v));
        cards.add(new ModCard("Low Fire","MECHANIC","♨",()->c.lowFire,v->c.lowFire=v));
        cards.add(new ModCard("Low Shield","MECHANIC","⬡",()->c.lowShield,v->c.lowShield=v));
        cards.add(new ModCard("Punkty trasy","SERVER","⌖",()->c.showWaypoints,v->c.showWaypoints=v));
        cards.add(new ModCard("Efekty","HUD","✧",()->c.showEffects,v->c.showEffects=v));
        cards.add(new ModCard("Cooldown przedmiotu","HUD","◷",()->c.showItemCooldown,v->c.showItemCooldown=v));
        cards.add(new ModCard("Pasek pancerza","HUD","⬡",()->c.showArmorStatus,v->c.showArmorStatus=v));
        cards.add(new ModCard("Zoom","MECHANIC","⌕",()->c.zoomEnabled,v->c.zoomEnabled=v));
        cards.add(new ModCard("Gamma Boost","MECHANIC","☼",()->c.gammaBoost,v->c.gammaBoost=v));
        cards.add(new ModCard("Celownik","HUD","⊕",()->c.showCrosshair,v->c.showCrosshair=v));
        cards.add(new ModCard("Biome","SERVER","◇",()->c.showBiome,v->c.showBiome=v));
        cards.add(new ModCard("Kierunek","HUD","➤",()->c.showDirection,v->c.showDirection=v));
        cards.add(new ModCard("Czas świata","SERVER","◷",()->c.showWorldTime,v->c.showWorldTime=v));
        cards.add(new ModCard("Prędkość","HUD","➤",()->c.showSpeed,v->c.showSpeed=v));
    }

    @Override protected void init() {
        panelW=Math.min(930,width-28);
        panelH=Math.min(590,height-28);
        panelX=(width-panelW)/2; panelY=(height-panelH)/2;
        contentX=panelX+190; contentY=panelY+112; contentW=panelW-210;
    }

    @Override public void renderBackground(DrawContext c,int mx,int my,float delta) { }

    private void rect(DrawContext c,int x,int y,int w,int h,int color){c.fill(x,y,x+w,y+h,color);}
    private boolean inside(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<=x+w&&my>=y&&my<=y+h;}
    private void centered(DrawContext c,String s,int x,int y,int color){c.drawCenteredTextWithShadow(textRenderer,Text.literal(s),x,y,color);}
    private void button(DrawContext c,String s,int x,int y,int w,int h,int mx,int my,int color){
        boolean hover=inside(mx,my,x,y,w,h);
        rect(c,x,y,w,h,hover?0xFF66738E:color);
        rect(c,x,y,w,1,0x557F9BBE);
        centered(c,s,x+w/2,y+(h-8)/2,0xFFE9EDF7);
    }

    private List<ModCard> visibleCards(){
        List<ModCard> out=new ArrayList<>();
        for(ModCard card:cards){
            if(tab==Tab.WAYPOINTS && !card.category.equals("SERVER")) continue;
            if(tab==Tab.SETTINGS && !card.category.equals("MECHANIC")) continue;
            if(filter!=Filter.ALL && filter!=Filter.NEW && !card.category.equals(filter.name())) continue;
            out.add(card);
        }
        return out;
    }

    @Override public void render(DrawContext c,int mx,int my,float delta){
        int x=panelX,y=panelY,w=panelW,h=panelH;
        // Dark, translucent Lunar-style window; world remains visible underneath.
        rect(c,x-3,y-3,w+6,h+6,0xAA111722);
        rect(c,x,y,w,h,0xC92C3549);
        rect(c,x,y,w,3,0xFF7FA4F5);
        rect(c,x,y,w,56,0xE52B3448);
        centered(c,"✿  SAKURACLIENT",x+125,y+19,0xFFF4F5FA);
        button(c,"MODS",x+280,y+13,78,28,mx,my,tab==Tab.MODS?0xFF58657D:0xFF30394D);
        button(c,"SETTINGS",x+370,y+13,104,28,mx,my,tab==Tab.SETTINGS?0xFF58657D:0xFF30394D);
        button(c,"WAYPOINTS",x+486,y+13,116,28,mx,my,tab==Tab.WAYPOINTS?0xFF58657D:0xFF30394D);
        button(c,"✕",x+w-45,y+12,32,30,mx,my,0xFF515B70);

        // Profile sidebar
        rect(c,x,y+56,174,h-56,0x77303A50);
        String[] profiles={"Default","UHC","Hypixel Skyblock","Arena PvP"};
        for(int i=0;i<profiles.length;i++){
            int py=y+75+i*34;
            button(c,profiles[i],x+10,py,154,29,mx,my,0x665A657D);
        }
        button(c,"PROFILE SHARING",x+12,y+h-92,150,22,mx,my,0x55323B50);
        button(c,"SAVE AS NEW PROFILE",x+12,y+h-64,150,22,mx,my,0x55323B50);
        button(c,"EDIT HUD LAYOUT",x+12,y+h-34,150,22,mx,my,0xFF527DBD);

        // Category strip
        String[] filters={"ALL","NEW","HUD","SERVER","MECHANIC"};
        int[] widths={48,52,54,76,96};
        int fx=contentX;
        for(int i=0;i<filters.length;i++){
            Filter f=Filter.valueOf(filters[i]);
            int col=f==filter?0xFF568FE0:(f==Filter.NEW?0xFF4D793D:0xFF52617E);
            button(c,filters[i],fx, y+74,widths[i],26,mx,my,col);
            fx+=widths[i]+8;
        }
        centered(c,"▦  ↕",fx+25,y+81,0xFFDCE4F3);
        rect(c,fx+55,y+74,Math.max(80,contentX+contentW-(fx+55)),26,0x665D6880);
        c.drawTextWithShadow(textRenderer,Text.literal("⌕  Szukaj modu..."),fx+65,y+83,0xFFB7C0D2);

        List<ModCard> list=visibleCards();
        int gap=12, cols=3, cardW=(contentW-gap*2)/3, cardH=166;
        int startY=y+112-scroll;
        c.enableScissor(contentX,y+108,contentX+contentW,y+h-12);
        for(int i=0;i<list.size();i++){
            ModCard m=list.get(i);
            int col=i%cols,row=i/cols;
            int cx=contentX+col*(cardW+gap), cy=startY+row*(cardH+gap);
            boolean on=m.enabled.getAsBoolean();
            rect(c,cx,cy,cardW,cardH,0x99505B72);
            rect(c,cx,cy,cardW,1,0x557F91B3);
            centered(c,m.icon,cx+cardW/2,cy+30,0xFFE8EDF7);
            centered(c,m.name,cx+cardW/2,cy+78,0xFFD0D5E0);
            centered(c,m.category,cx+cardW/2,cy+98,0xFF9CA8BD);
            rect(c,cx,cy+116,cardW-1,36,0xAA6A7180);
            centered(c,"OPCJE",cx+(cardW-1)/2,cy+129,0xFFF0F1F5);
            rect(c,cx,cy+153,cardW,cardH-153,on?0xFF229D67:0xFFB32851);
            centered(c,on?"WŁĄCZONY":"WYŁĄCZONY",cx+cardW/2,cy+cardH-9,0xFFFFFFFF);
        }
        c.disableScissor();
        super.render(c,mx,my,delta);
    }

    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0)return super.mouseClicked(mx,my,button);
        int x=panelX,y=panelY,w=panelW,h=panelH;
        if(inside(mx,my,x+w-48,y+8,40,38)){close();return true;}
        if(inside(mx,my,x+280,y+10,80,34)){tab=Tab.MODS;scroll=0;return true;}
        if(inside(mx,my,x+370,y+10,106,34)){tab=Tab.SETTINGS;scroll=0;return true;}
        if(inside(mx,my,x+486,y+10,118,34)){tab=Tab.WAYPOINTS;scroll=0;return true;}
        String[] fs={"ALL","NEW","HUD","SERVER","MECHANIC"};int[] ws={48,52,54,76,96};int fx=contentX;
        for(int i=0;i<fs.length;i++){if(inside(mx,my,fx,y+74,ws[i],26)){filter=Filter.valueOf(fs[i]);scroll=0;return true;}fx+=ws[i]+8;}
        if(inside(mx,my,x+12,y+h-38,150,26)){MinecraftClientHolder.openHudEditor();return true;}
        List<ModCard> list=visibleCards();int gap=12,cardW=(contentW-gap*2)/3,cardH=166,startY=y+112-scroll;
        for(int i=0;i<list.size();i++){
            int col=i%3,row=i/3,cx=contentX+col*(cardW+gap),cy=startY+row*(cardH+gap);
            if(inside(mx,my,cx,cy,cardW,cardH)){
                ModCard m=list.get(i);m.setter.accept(!m.enabled.getAsBoolean());ClientConfig.save();return true;
            }
        }
        return true;
    }

    @Override public boolean mouseScrolled(double mx,double my,double horizontalAmount,double verticalAmount){
        scroll=Math.max(0,Math.min(Math.max(0,((visibleCards().size()+2)/3)*(178)-(panelH-140)),scroll-(int)(verticalAmount*36)));
        return true;
    }
    private static final class MinecraftClientHolder {
        static void openHudEditor(){net.minecraft.client.MinecraftClient.getInstance().setScreen(new GazikHudEditorScreen());}
    }
    @Override public boolean shouldPause(){return false;}
}
