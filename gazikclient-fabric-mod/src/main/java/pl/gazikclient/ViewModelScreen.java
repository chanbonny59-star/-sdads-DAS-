package pl.gazikclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class ViewModelScreen extends Screen {
    private static final String[] IDS={"netherite_sword","diamond_sword","iron_sword","golden_sword","stone_sword","wooden_sword","netherite_pickaxe","diamond_pickaxe","iron_pickaxe","netherite_axe","diamond_axe","bow","crossbow","trident","shield"};
    private static final String[] NAMES={"Netherite Sword","Diamond Sword","Iron Sword","Golden Sword","Stone Sword","Wooden Sword","Netherite Pickaxe","Diamond Pickaxe","Iron Pickaxe","Netherite Axe","Diamond Axe","Bow","Crossbow","Trident","Shield"};
    private static final String[] LABELS={"Pozycja X","Pozycja Y","Pozycja Z","Obrót X","Obrót Y","Obrót Z","Skala"};
    private static final float[] MIN={-1.5f,-1.5f,-1.5f,-180,-180,-180,0.2f};
    private static final float[] MAX={1.5f,1.5f,1.5f,180,180,180,2.5f};
    private final ClientConfig cfg=ClientConfig.get();
    private int selected=0,leftX,rightX,columnW,rowY;
    public ViewModelScreen(){super(Text.literal("View Model"));}

    @Override public void renderBackground(DrawContext context,int mouseX,int mouseY,float delta) { }

    @Override protected void init(){
        columnW=Math.min(330,(width-64)/2);
        leftX=(width-(columnW*2+24))/2;
        rightX=leftX+columnW+24;
        rowY=Math.max(210,(height-360)/2+190);
    }
    private ClientConfig.ViewModelTransform transform(){return cfg.viewModel(IDS[selected]);}
    private float value(boolean off,int i){
        var t=transform();
        return !off?switch(i){case 0->t.mainX;case 1->t.mainY;case 2->t.mainZ;case 3->t.mainRotX;case 4->t.mainRotY;case 5->t.mainRotZ;default->t.mainScale;}
        :switch(i){case 0->t.offX;case 1->t.offY;case 2->t.offZ;case 3->t.offRotX;case 4->t.offRotY;case 5->t.offRotZ;default->t.offScale;};
    }
    private void set(boolean off,int i,float v){
        var t=transform();
        if(!off)switch(i){case 0->t.mainX=v;case 1->t.mainY=v;case 2->t.mainZ=v;case 3->t.mainRotX=v;case 4->t.mainRotY=v;case 5->t.mainRotZ=v;default->t.mainScale=v;}
        else switch(i){case 0->t.offX=v;case 1->t.offY=v;case 2->t.offZ=v;case 3->t.offRotX=v;case 4->t.offRotY=v;case 5->t.offRotZ=v;default->t.offScale=v;}
        ClientConfig.save();
    }
    @Override public void render(DrawContext c,int mx,int my,float delta){
        c.fill(0,0,width,height,0xFF100B12);
        c.fill(0,0,width,54,0xFF2B1929);
        c.fill(0,54,width,57,0xFFB95E86);
        c.drawTextWithShadow(textRenderer,"SAKURACLIENT  /  VIEW MODEL",22,21,0xFFFFEAF3);
        c.drawTextWithShadow(textRenderer,"Ustawienia niezależne dla każdego przedmiotu",22,72,0xFFE0C8D6);
        drawButton(c,"WŁĄCZONE: "+(cfg.viewModelEnabled?"TAK":"NIE"),width-190,13,168,28,mx,my);
        c.drawTextWithShadow(textRenderer,"WYBIERZ PRZEDMIOT",22,99,0xFFFFC5DE);
        int gx=22,gy=120,gw=Math.max(92,(width-54)/5),gh=27;
        for(int i=0;i<IDS.length;i++){
            int col=i%5,row=i/5,x=gx+col*gw,y=gy+row*(gh+5);
            drawButton(c,NAMES[i],x,y,gw-5,gh,mx,my,i==selected);
        }
        drawColumn(c,"PRAWA RĘKA",false,leftX,mx,my);
        drawColumn(c,"LEWA RĘKA",true,rightX,mx,my);
        drawButton(c,"RESET PRAWEJ",leftX,rowY+7*39+8,columnW/2-4,27,mx,my,false);
        drawButton(c,"RESET LEWEJ",rightX,rowY+7*39+8,columnW/2-4,27,mx,my,false);
        c.drawCenteredTextWithShadow(textRenderer,"Zmiany dotyczą tylko: "+NAMES[selected]+"  •  Zapis automatyczny",width/2,height-24,0xFFE0C8D6);
        super.render(c,mx,my,delta);
    }
    private void drawColumn(DrawContext c,String title,boolean off,int x,int mx,int my){
        c.fill(x-8,rowY-25,x+columnW+8,rowY+7*39+2,0xFF261B29);
        c.drawCenteredTextWithShadow(textRenderer,title,x+columnW/2,rowY-14,0xFFFFC5DE);
        for(int i=0;i<7;i++){
            int y=rowY+i*39;float v=value(off,i);
            c.drawTextWithShadow(textRenderer,LABELS[i],x,y,0xFFF4EAF0);
            c.drawTextWithShadow(textRenderer,String.format(java.util.Locale.ROOT,i==6?"%.2f":"%.1f",v),x+columnW-48,y,0xFFFFC5DE);
            int bx=x,by=y+17,bw=columnW-8;
            c.fill(bx,by,bx+bw,by+7,0xFF100D13);
            float pct=(v-MIN[i])/(MAX[i]-MIN[i]);int fill=Math.max(0,Math.min(bw,(int)(pct*bw)));
            c.fill(bx,by,bx+fill,by+7,0xFFB95E86);
            c.fill(bx+fill-2,by-2,bx+fill+2,by+9,0xFFFFD6E8);
        }
    }
    private void drawButton(DrawContext c,String s,int x,int y,int w,int h,int mx,int my,boolean active){
        c.fill(x,y,x+w,y+h,(mx>=x&&mx<=x+w&&my>=y&&my<=y+h)?0xFF9B5477:(active?0xFF874665:0xFF45303F));
        c.drawCenteredTextWithShadow(textRenderer,s,x+w/2,y+(h-8)/2,0xFFFFFFFF);
    }
    private void drawButton(DrawContext c,String s,int x,int y,int w,int h,int mx,int my){drawButton(c,s,x,y,w,h,mx,my,false);}
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0)return super.mouseClicked(mx,my,button);
        if(mx>=width-190&&mx<=width-22&&my>=13&&my<=41){cfg.viewModelEnabled=!cfg.viewModelEnabled;ClientConfig.save();return true;}
        int gx=22,gy=120,gw=Math.max(92,(width-54)/5),gh=27;
        for(int i=0;i<IDS.length;i++){int col=i%5,row=i/5,x=gx+col*gw,y=gy+row*(gh+5);if(mx>=x&&mx<=x+gw-5&&my>=y&&my<=y+gh){selected=i;return true;}}
        if(my>=rowY&&my<rowY+7*39){
            boolean off=mx>=rightX-8&&mx<=rightX+columnW+8;int x=off?rightX:leftX;
            if(mx<x||mx>x+columnW)return true;
            int i=(int)(my-rowY)/39;float pct=(float)Math.max(0,Math.min(1,(mx-x)/(columnW-8.0)));
            set(off,i,MIN[i]+pct*(MAX[i]-MIN[i]));return true;
        }
        if(my>=rowY+7*39+8&&my<=rowY+7*39+35){
            boolean off=mx>rightX;
            for(int i=0;i<7;i++)set(off,i,i==6?1:0);
            return true;
        }
        return true;
    }
    @Override public boolean shouldPause(){return false;}
}
