package pl.gazikclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class ViewModelScreen extends Screen {
    private final ClientConfig cfg = ClientConfig.get();
    private static final String[] LABELS = {"Pozycja X","Pozycja Y","Pozycja Z","Obrót X","Obrót Y","Obrót Z","Skala"};
    private static final float[] MIN = {-2.0f,-2.0f,-2.0f,-180.0f,-180.0f,-180.0f,0.2f};
    private static final float[] MAX = {2.0f,2.0f,2.0f,180.0f,180.0f,180.0f,2.5f};
    private int leftX, rightX, rowY, columnW;

    public ViewModelScreen(){super(Text.literal("SakuraClient View Model"));}

    @Override protected void init(){
        columnW=Math.min(330,(width-70)/2);
        leftX=(width-(columnW*2+20))/2;
        rightX=leftX+columnW+20;
        rowY=116;
    }

    private float get(boolean off,int i){
        if(!off)return switch(i){case 0->cfg.viewMainX;case 1->cfg.viewMainY;case 2->cfg.viewMainZ;case 3->cfg.viewMainRotX;case 4->cfg.viewMainRotY;case 5->cfg.viewMainRotZ;default->cfg.viewMainScale;};
        return switch(i){case 0->cfg.viewOffX;case 1->cfg.viewOffY;case 2->cfg.viewOffZ;case 3->cfg.viewOffRotX;case 4->cfg.viewOffRotY;case 5->cfg.viewOffRotZ;default->cfg.viewOffScale;};
    }
    private void set(boolean off,int i,float v){
        if(!off)switch(i){case 0->cfg.viewMainX=v;case 1->cfg.viewMainY=v;case 2->cfg.viewMainZ=v;case 3->cfg.viewMainRotX=v;case 4->cfg.viewMainRotY=v;case 5->cfg.viewMainRotZ=v;default->cfg.viewMainScale=v;}
        else switch(i){case 0->cfg.viewOffX=v;case 1->cfg.viewOffY=v;case 2->cfg.viewOffZ=v;case 3->cfg.viewOffRotX=v;case 4->cfg.viewOffRotY=v;case 5->cfg.viewOffRotZ=v;default->cfg.viewOffScale=v;}
        ClientConfig.save();
    }

    @Override public void render(DrawContext c,int mx,int my,float delta){
        c.fill(0,0,width,height,0xE90D0A10);
        c.fill(0,0,width,52,0xFF2B1929);
        c.drawTextWithShadow(textRenderer,"✿ SAKURACLIENT  /  VIEW MODEL",20,20,0xFFFFEAF3);
        drawButton(c,"WŁĄCZONE: "+(cfg.viewModelEnabled?"TAK":"NIE"),width-190,12,168,28,mx,my);
        drawColumn(c,"PRAWA RĘKA",false,leftX,mx,my);
        drawColumn(c,"LEWA RĘKA",true,rightX,mx,my);
        drawButton(c,"RESET PRAWEJ",leftX,rowY+7*48+12,columnW/2-5,28,mx,my);
        drawButton(c,"RESET LEWEJ",rightX,rowY+7*48+12,columnW/2-5,28,mx,my);
        c.drawCenteredTextWithShadow(textRenderer,"Kliknij pasek, aby ustawić wartość. Ustawienia zapisują się automatycznie.",width/2,height-30,0xFFBDA9B8);
        c.drawCenteredTextWithShadow(textRenderer,"ESC — POWRÓT",width/2,height-16,0xFFBDA9B8);
        super.render(c,mx,my,delta);
    }
    private void drawColumn(DrawContext c,String title,boolean off,int x,int mx,int my){
        c.fill(x-8,68,x+columnW+8,rowY+7*48,0xAA352535);
        c.drawCenteredTextWithShadow(textRenderer,title,x+columnW/2,80,0xFFFFC5DE);
        for(int i=0;i<7;i++){
            int y=rowY+i*48;
            float v=get(off,i);
            c.drawTextWithShadow(textRenderer,LABELS[i],x,y,0xFFF4EAF0);
            String value=String.format(java.util.Locale.ROOT,i==6?"%.2f":"%.1f",v);
            c.drawTextWithShadow(textRenderer,value,x+columnW-48,y,0xFFFFC5DE);
            int bx=x, by=y+18, bw=columnW-8;
            c.fill(bx,by,bx+bw,by+8,0xFF211923);
            float pct=(v-MIN[i])/(MAX[i]-MIN[i]);
            int fill=Math.max(0,Math.min(bw,(int)(pct*bw)));
            c.fill(bx,by,bx+fill,by+8,0xFFB95E86);
            c.fill(bx+fill-2,by-2,bx+fill+2,by+10,0xFFFFD6E8);
        }
    }
    private void drawButton(DrawContext c,String s,int x,int y,int w,int h,int mx,int my){
        c.fill(x,y,x+w,y+h,(mx>=x&&mx<=x+w&&my>=y&&my<=y+h)?0xFF9B5477:0xFF56384D);
        c.drawCenteredTextWithShadow(textRenderer,s,x+w/2,y+10,0xFFFFFFFF);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0)return super.mouseClicked(mx,my,button);
        if(mx>=width-190&&mx<=width-22&&my>=12&&my<=40){cfg.viewModelEnabled=!cfg.viewModelEnabled;ClientConfig.save();return true;}
        if(my>=rowY&&my<rowY+7*48){
            boolean off=mx>=rightX-8&&mx<=rightX+columnW+8;
            int x=off?rightX:leftX;
            if(mx<x||mx>x+columnW)return super.mouseClicked(mx,my,button);
            int i=(int)(my-rowY)/48;
            float pct=(float)Math.max(0,Math.min(1,(mx-x)/(columnW-8.0)));
            set(off,i,MIN[i]+pct*(MAX[i]-MIN[i]));
            return true;
        }
        if(my>=rowY+7*48+12&&my<=rowY+7*48+40){
            boolean off=mx>rightX;
            for(int i=0;i<7;i++)set(off,i,i==6?1.0f:0.0f);
            return true;
        }
        return true;
    }
    @Override public boolean shouldPause(){return false;}
}
