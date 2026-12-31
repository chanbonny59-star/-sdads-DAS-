package pl.gazikclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class ViewModelScreen extends Screen {
    private static final String[] IDS={"netherite_sword","diamond_sword","iron_sword","golden_sword","stone_sword","wooden_sword","netherite_pickaxe","diamond_pickaxe","iron_pickaxe","netherite_axe","diamond_axe","bow","crossbow","trident","shield"};
    private static final String[] NAMES={"Netherite Sword","Diamond Sword","Iron Sword","Golden Sword","Stone Sword","Wooden Sword","Netherite Pickaxe","Diamond Pickaxe","Iron Pickaxe","Netherite Axe","Diamond Axe","Bow","Crossbow","Trident","Shield"};
    private static final String[] LABELS={"Pozycja X","Pozycja Y","Pozycja Z","Obrót X","Obrót Y","Obrót Z","Skala"};
    private static final float[] MIN={-1.5f,-1.5f,-1.5f,-180,-180,-180,0.1f};
    private static final float[] MAX={1.5f,1.5f,1.5f,180,180,180,3.0f};
    private final ClientConfig cfg=ClientConfig.get();
    private int selected=0,panelX,panelY,panelW,panelH,sliderX,sliderW,firstY;
    public ViewModelScreen(){super(Text.literal("View Model"));}
    @Override public void renderBackground(DrawContext context,int mouseX,int mouseY,float delta) { }
    @Override protected void init(){
        panelW=Math.min(720,width-36);panelH=Math.min(520,height-36);
        panelX=(width-panelW)/2;panelY=(height-panelH)/2;
        sliderW=Math.min(560,panelW-90);sliderX=(width-sliderW)/2;firstY=panelY+190;
    }
    private ClientConfig.ViewModelTransform transform(){return cfg.viewModel(IDS[selected]);}
    private float value(int i){var t=transform();return switch(i){case 0->t.x;case 1->t.y;case 2->t.z;case 3->t.rotX;case 4->t.rotY;case 5->t.rotZ;default->t.scale;};}
    private void set(int i,float v){var t=transform();switch(i){case 0->t.x=v;case 1->t.y=v;case 2->t.z=v;case 3->t.rotX=v;case 4->t.rotY=v;case 5->t.rotZ=v;default->t.scale=v;}ClientConfig.save();}
    @Override public void render(DrawContext c,int mx,int my,float delta){
        c.fill(0,0,width,height,0xFF100B12);
        c.fill(panelX,panelY,panelX+panelW,panelY+panelH,0xFF211722);
        c.fill(panelX,panelY,panelX+panelW,panelY+3,0xFFB95E86);
        c.fill(panelX,panelY,panelX+panelW,panelY+54,0xFF2B1929);
        c.drawTextWithShadow(textRenderer,"SAKURACLIENT  /  VIEW MODEL",panelX+20,panelY+21,0xFFFFEAF3);
        button(c,"WŁĄCZONE: "+(cfg.viewModelEnabled?"TAK":"NIE"),panelX+panelW-178,panelY+13,158,28,mx,my,cfg.viewModelEnabled);
        c.drawTextWithShadow(textRenderer,"GRUPA PRZEDMIOTU",panelX+22,panelY+76,0xFFFFC5DE);
        int cols=5,gap=6,bw=(panelW-44-gap*(cols-1))/cols,bh=27;
        for(int i=0;i<IDS.length;i++){int x=panelX+22+(i%cols)*(bw+gap),y=panelY+98+(i/cols)*(bh+6);button(c,NAMES[i],x,y,bw,bh,mx,my,i==selected);}
        c.drawCenteredTextWithShadow(textRenderer,"WSPÓLNE USTAWIENIA DLA OBU RĄK  •  "+NAMES[selected],width/2,panelY+177,0xFFFFC5DE);
        for(int i=0;i<7;i++){
            int y=firstY+i*39;float v=value(i);
            c.drawTextWithShadow(textRenderer,LABELS[i],sliderX,y,0xFFF4EAF0);
            c.drawTextWithShadow(textRenderer,String.format(java.util.Locale.ROOT,i==6?"%.2f":"%.1f",v),sliderX+sliderW-48,y,0xFFFFC5DE);
            int by=y+17;c.fill(sliderX,by,sliderX+sliderW,by+7,0xFF100D13);
            float pct=(v-MIN[i])/(MAX[i]-MIN[i]);int fill=Math.max(0,Math.min(sliderW,(int)(pct*sliderW)));
            if(fill>0)c.fill(sliderX,by,sliderX+fill,by+7,0xFFB95E86);
            int knob=Math.max(sliderX,Math.min(sliderX+sliderW,sliderX+fill));
            c.fill(knob-2,by-2,knob+3,by+9,0xFFFFD6E8);
        }
        button(c,"RESET GRUPY",width/2-85,firstY+7*39+12,170,28,mx,my,false);
        c.drawCenteredTextWithShadow(textRenderer,"Każda grupa zapisuje własne ustawienia. Skala wpływa na obie ręce.",width/2,panelY+panelH-30,0xFFE0C8D6);
        super.render(c,mx,my,delta);
    }
    private void button(DrawContext c,String s,int x,int y,int w,int h,int mx,int my,boolean active){
        boolean hover=mx>=x&&mx<=x+w&&my>=y&&my<=y+h;
        c.fill(x,y,x+w,y+h,hover?0xFF9B5477:(active?0xFF874665:0xFF45303F));
        c.drawCenteredTextWithShadow(textRenderer,s,x+w/2,y+(h-8)/2,0xFFFFFFFF);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0)return super.mouseClicked(mx,my,button);
        if(mx>=panelX+panelW-178&&mx<=panelX+panelW-20&&my>=panelY+13&&my<=panelY+41){cfg.viewModelEnabled=!cfg.viewModelEnabled;ClientConfig.save();return true;}
        int cols=5,gap=6,bw=(panelW-44-gap*(cols-1))/cols,bh=27;
        for(int i=0;i<IDS.length;i++){int x=panelX+22+(i%cols)*(bw+gap),y=panelY+98+(i/cols)*(bh+6);if(mx>=x&&mx<=x+bw&&my>=y&&my<=y+bh){selected=i;return true;}}
        for(int i=0;i<7;i++){int y=firstY+i*39;if(my>=y+13&&my<=y+28&&mx>=sliderX&&mx<=sliderX+sliderW){float pct=(float)(mx-sliderX)/sliderW;set(i,MIN[i]+pct*(MAX[i]-MIN[i]));return true;}}
        if(my>=firstY+7*39+12&&my<=firstY+7*39+40){var t=transform();t.x=t.y=t.z=t.rotX=t.rotY=t.rotZ=0;t.scale=1;ClientConfig.save();return true;}
        return true;
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){
        if(button==0){for(int i=0;i<7;i++){int y=firstY+i*39;if(my>=y+13&&my<=y+28&&mx>=sliderX&&mx<=sliderX+sliderW){float pct=(float)(mx-sliderX)/sliderW;set(i,MIN[i]+pct*(MAX[i]-MIN[i]));return true;}}}
        return super.mouseDragged(mx,my,button,dx,dy);
    }
    @Override public boolean shouldPause(){return false;}
}
