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
    private enum Tab { MODS, SETTINGS, WAYPOINTS, SPOTIFY }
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
    private String musicQuery="";
    private boolean musicSearchFocused=false;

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
        rect(c,x,y,w,h,hover?0xFF80546D:color);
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
        rect(c,x-3,y-3,w+6,h+6,0xAA08050B);
        rect(c,x,y,w,h,0xD51A111D);
        rect(c,x,y,w,3,0xFFFF8FC7);
        rect(c,x,y,w,56,0xE52B1929);
        centered(c,"✿  SAKURACLIENT",x+125,y+19,0xFFFFF5FA);
        button(c,"MODS",x+280,y+13,78,28,mx,my,tab==Tab.MODS?0xFF70465E:0xFF3B2938);
        button(c,"SETTINGS",x+370,y+13,104,28,mx,my,tab==Tab.SETTINGS?0xFF70465E:0xFF3B2938);
        button(c,"WAYPOINTS",x+486,y+13,116,28,mx,my,tab==Tab.WAYPOINTS?0xFF70465E:0xFF3B2938);
        button(c,"SPOTIFY",x+612,y+13,88,28,mx,my,tab==Tab.SPOTIFY?0xFF1DB954:0xFF3B2938);
        button(c,"✕",x+w-45,y+12,32,30,mx,my,0xFF80546D);

        // Profile sidebar
        rect(c,x,y+56,174,h-56,0x773A2638);
        String[] profiles={"Default","UHC","Hypixel Skyblock","Arena PvP"};
        for(int i=0;i<profiles.length;i++){
            int py=y+75+i*34;
            button(c,profiles[i],x+10,py,154,29,mx,my,0x665A3D52);
        }
        button(c,"PROFILE SHARING",x+12,y+h-92,150,22,mx,my,0x55323B50);
        button(c,"SAVE AS NEW PROFILE",x+12,y+h-64,150,22,mx,my,0x55323B50);
        button(c,"EDIT HUD LAYOUT",x+12,y+h-34,150,22,mx,my,0xFFB95E86);

        if(tab==Tab.SPOTIFY){
            rect(c,contentX,y+68,contentW,h-82,0xFF121212);
            c.drawTextWithShadow(textRenderer,Text.literal("Spotify"),contentX+20,y+82,0xFFFFFFFF);
            c.drawTextWithShadow(textRenderer,Text.literal("Nieoficjalny odtwarzacz • darmowe utwory Creative Commons"),contentX+20,y+101,0xFFB3B3B3);
            rect(c,contentX+20,y+126,contentW-150,32,0xFF282828);
            c.drawTextWithShadow(textRenderer,Text.literal(musicQuery.isEmpty()?"Wyszukaj utwór lub wykonawcę…":musicQuery),contentX+30,y+137,0xFFFFFFFF);
            button(c,"SZUKAJ",contentX+contentW-118,y+126,98,32,mx,my,0xFF1DB954);
            c.drawTextWithShadow(textRenderer,Text.literal(FreeMusicPlayer.status()),contentX+20,y+170,0xFFB3B3B3);
            c.drawTextWithShadow(textRenderer,Text.literal("TERAZ ODTWARZANE: "+(FreeMusicPlayer.nowPlaying().isEmpty()?"—":FreeMusicPlayer.nowPlaying())),contentX+20,y+190,0xFFFFFFFF);
            button(c,"STOP",contentX+contentW-78,y+180,58,25,mx,my,0xFF404040);
            List<FreeMusicPlayer.Track> tracks=FreeMusicPlayer.results();
            c.enableScissor(contentX+12,y+218,contentX+contentW-12,y+h-14);
            for(int i=0;i<tracks.size();i++){
                FreeMusicPlayer.Track t=tracks.get(i); int ty=y+224+i*43;
                rect(c,contentX+16,ty,contentW-32,38,inside(mx,my,contentX+16,ty,contentW-32,38)?0xFF303030:0xFF202020);
                c.drawTextWithShadow(textRenderer,Text.literal((i+1)+".  "+t.title()),contentX+28,ty+7,0xFFFFFFFF);
                c.drawTextWithShadow(textRenderer,Text.literal(t.creator()),contentX+28,ty+22,0xFFB3B3B3);
                c.drawTextWithShadow(textRenderer,Text.literal("▶"),contentX+contentW-48,ty+12,0xFF1DB954);
            }
            c.disableScissor();
            super.render(c,mx,my,delta);
            return;
        }

        // Category strip
        String[] filters={"ALL","NEW","HUD","SERVER","MECHANIC"};
        int[] widths={48,52,54,76,96};
        int fx=contentX;
        for(int i=0;i<filters.length;i++){
            Filter f=Filter.valueOf(filters[i]);
            int col=f==filter?0xFFB95E86:(f==Filter.NEW?0xFF8F5574:0xFF65465C);
            button(c,filters[i],fx, y+74,widths[i],26,mx,my,col);
            fx+=widths[i]+8;
        }
        centered(c,"▦  ↕",fx+25,y+81,0xFFFFDCEC);
        rect(c,fx+55,y+74,Math.max(80,contentX+contentW-(fx+55)),26,0x665A3D52);
        c.drawTextWithShadow(textRenderer,Text.literal("⌕  Szukaj modu..."),fx+65,y+83,0xFFFFC5DE);

        List<ModCard> list=visibleCards();
        int gap=12, cols=3, cardW=(contentW-gap*2)/3, cardH=166;
        int startY=y+112-scroll;
        c.enableScissor(contentX,y+108,contentX+contentW,y+h-12);
        for(int i=0;i<list.size();i++){
            ModCard m=list.get(i);
            int col=i%cols,row=i/cols;
            int cx=contentX+col*(cardW+gap), cy=startY+row*(cardH+gap);
            boolean on=m.enabled.getAsBoolean();
            rect(c,cx,cy,cardW,cardH,0x99503A4B);
            rect(c,cx,cy,cardW,1,0x557F526D);
            centered(c,m.icon,cx+cardW/2,cy+30,0xFFFFEAF2);
            centered(c,m.name,cx+cardW/2,cy+78,0xFFFFEAF2);
            centered(c,m.category,cx+cardW/2,cy+98,0xFFE0B6CC);
            rect(c,cx,cy+116,cardW-1,36,0xAA68475D);
            centered(c,"OPCJE",cx+(cardW-1)/2,cy+129,0xFFFFF5FA);
            rect(c,cx,cy+153,cardW,cardH-153,on?0xFFB95E86:0xFF684052);
            centered(c,on?"WŁĄCZONY":"WYŁĄCZONY",cx+cardW/2,cy+cardH-9,0xFFFFF5FA);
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
        if(inside(mx,my,x+612,y+10,90,34)){tab=Tab.SPOTIFY;scroll=0;return true;}
        if(tab==Tab.SPOTIFY){
            if(inside(mx,my,contentX+contentW-122,y+126,104,36)){FreeMusicPlayer.search(musicQuery);musicSearchFocused=false;return true;}
            if(inside(mx,my,contentX+18,y+124,contentW-145,36)){musicSearchFocused=true;return true;}
            if(inside(mx,my,contentX+contentW-82,y+178,64,30)){FreeMusicPlayer.stop();return true;}
            List<FreeMusicPlayer.Track> tracks=FreeMusicPlayer.results();
            for(int i=0;i<tracks.size();i++){int ty=y+224+i*43;if(inside(mx,my,contentX+16,ty,contentW-32,38)){FreeMusicPlayer.play(tracks.get(i));return true;}}
            musicSearchFocused=false;return true;
        }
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

    @Override public boolean charTyped(char chr,int modifiers){
        if(tab==Tab.SPOTIFY && musicSearchFocused && !Character.isISOControl(chr)){musicQuery+=chr;return true;}
        return super.charTyped(chr,modifiers);
    }
    @Override public boolean keyPressed(int keyCode,int scanCode,int modifiers){
        if(tab==Tab.SPOTIFY && musicSearchFocused){
            if(keyCode==org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER){FreeMusicPlayer.search(musicQuery);musicSearchFocused=false;return true;}
            if(keyCode==org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !musicQuery.isEmpty()){musicQuery=musicQuery.substring(0,musicQuery.length()-1);return true;}
            if(keyCode==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){musicSearchFocused=false;return true;}
        }
        return super.keyPressed(keyCode,scanCode,modifiers);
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
