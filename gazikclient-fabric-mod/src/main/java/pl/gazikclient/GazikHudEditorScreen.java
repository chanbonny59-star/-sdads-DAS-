package pl.gazikclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Fully custom-drawn cherry-blossom themed GazikClient menu. No vanilla ButtonWidgets are used:
 * this avoids the default grey Minecraft buttons and vanilla background blur.
 */
public class GazikHudEditorScreen extends Screen {
    private enum Tab { MODULES, CHAT, INTERFACE, WAYPOINTS, FRIENDS }
    private Tab tab = Tab.MODULES;
    private String selected = "FPS";
    private int scroll = 0;
    private int panelX, panelY, panelW, panelH;
    private static final int ORANGE = 0xFFFF8FC7;
    private static final int PANEL = 0xD51A111D;
    private static final int ROW = 0xD13A2638;
    private static final int MUTED = 0xFFFFC5DE;

    private record Module(String name, String group, String description,
                          java.util.function.Supplier<Boolean> get,
                          java.util.function.Consumer<Boolean> set) {}

    public GazikHudEditorScreen() { super(Text.literal("SakuraClient")); }

    private List<Module> modules() {
        ClientConfig c = ClientConfig.get();
        List<Module> m = new ArrayList<>();
        m.add(new Module("FPS", "HUD", "Licznik klatek na sekundę", () -> c.showFps, v -> c.showFps = v));
        m.add(new Module("Ping", "HUD", "Opóźnienie połączenia z serwerem", () -> c.showPing, v -> c.showPing = v));
        m.add(new Module("Współrzędne", "HUD", "Pozycja X, Y i Z gracza", () -> c.showCoords, v -> c.showCoords = v));
        m.add(new Module("Keystrokes", "HUD", "Podgląd klawiszy WASD i skoku", () -> c.showKeystrokes, v -> c.showKeystrokes = v));
        m.add(new Module("Armor Status", "HUD", "Trwałość założonej zbroi", () -> c.showArmorStatus, v -> c.showArmorStatus = v));
        m.add(new Module("Low Fire", "PvP", "Obniżenie widoku ognia", () -> c.lowFire, v -> c.lowFire = v));
        m.add(new Module("Low Shield", "PvP", "Zmniejszenie zasłaniania tarczą", () -> c.lowShield, v -> c.lowShield = v));
        m.add(new Module("Toggle Sprint", "PvP", "Automatyczne sprintowanie podczas ruchu", () -> c.toggleSprint, v -> c.toggleSprint = v));
        m.add(new Module("CPS", "HUD", "Licznik kliknięć lewego i prawego przycisku", () -> c.showCps, v -> c.showCps = v));
        m.add(new Module("Widoczność efektów", "HUD", "Aktywne efekty mikstur i ich czas", () -> c.showEffects, v -> c.showEffects = v));
        m.add(new Module("Item cooldown", "HUD", "Wskaźnik odnowienia ataku", () -> c.showItemCooldown, v -> c.showItemCooldown = v));
        m.add(new Module("Waypoints", "HUD", "Znaczniki zapisanych miejsc", () -> c.showWaypoints, v -> c.showWaypoints = v));
        m.add(new Module("Zoom", "PvP", "Przybliżenie pod klawiszem C", () -> c.zoomEnabled, v -> c.zoomEnabled = v));
        m.add(new Module("Gamma", "PvP", "Zwiększona jasność obrazu", () -> c.gammaBoost, v -> c.gammaBoost = v));
        m.add(new Module("Celownik", "HUD", "Dodatkowy celownik", () -> c.showCrosshair, v -> c.showCrosshair = v));
        m.add(new Module("Biome", "HUD", "Nazwa biomu", () -> c.showBiome, v -> c.showBiome = v));
        m.add(new Module("Kierunek", "HUD", "Kierunek patrzenia", () -> c.showDirection, v -> c.showDirection = v));
        m.add(new Module("Czas świata", "HUD", "Godzina w świecie", () -> c.showWorldTime, v -> c.showWorldTime = v));
        m.add(new Module("Trwałość przedmiotu", "HUD", "Wytrzymałość przedmiotu w ręce", () -> c.showHeldDurability, v -> c.showHeldDurability = v));
        m.add(new Module("Prędkość", "HUD", "Prędkość poruszania się", () -> c.showSpeed, v -> c.showSpeed = v));
        m.add(new Module("Wymiar", "HUD", "Aktualny wymiar", () -> c.showDimension, v -> c.showDimension = v));
        return m;
    }

    @Override protected void init() {
        panelW = Math.min(900, width - 28);
        panelH = Math.min(570, height - 24);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
    }

    // Intentionally suppress vanilla's blurred background renderer.
    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) { }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Transparent screen backdrop: keep the live Minecraft world visible; no vanilla blur.
        ctx.fill(panelX - 3, panelY - 3, panelX + panelW + 3, panelY + panelH + 3, 0xAA08050B);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 4, ORANGE);
        ctx.fill(panelX, panelY + 4, panelX + panelW, panelY + 40, 0xE52B1929);
        ctx.drawTextWithShadow(textRenderer, Text.literal("✿  SAKURACLIENT"), panelX + 14, panelY + 17, 0xFFFFF5FA);
        ctx.drawTextWithShadow(textRenderer, Text.literal("✧"), panelX + panelW - 176, panelY + 17, 0xFFFFB7D5);

        int top = panelY + 10, x = panelX + 12;
        drawTab(ctx, "Moduły", Tab.MODULES, x, top, 88);
        drawTab(ctx, "Czat", Tab.CHAT, x + 94, top, 70);
        drawTab(ctx, "Interfejs", Tab.INTERFACE, x + 170, top, 88);
        drawTab(ctx, "Waypoints", Tab.WAYPOINTS, x + 264, top, 100);
        drawTab(ctx, "Znajomi", Tab.FRIENDS, x + 370, top, 78);
        drawButton(ctx, "Edytuj HUD", panelX + panelW - 142, top, 100, 22, mouseX, mouseY);
        drawButton(ctx, "×", panelX + panelW - 34, top, 22, 22, mouseX, mouseY);

        ctx.fill(panelX + 1, panelY + 38, panelX + panelW - 1, panelY + 39, 0xFF68475D);
        switch (tab) {
            case MODULES -> renderModules(ctx, mouseX, mouseY);
            case WAYPOINTS -> renderWaypoints(ctx, mouseX, mouseY);
            case FRIENDS -> renderFriends(ctx, mouseX, mouseY);
            case CHAT -> renderChatOptions(ctx, mouseX, mouseY);
            case INTERFACE -> renderInterfaceOptions(ctx, mouseX, mouseY);
        }
    }

    private void drawTab(DrawContext ctx, String label, Tab target, int x, int y, int w) {
        boolean active = tab == target;
        ctx.fill(x, y, x + w, y + 22, active ? 0xFF70465E : 0xB83B2938);
        ctx.fill(x, y, x + w, y + 1, active ? ORANGE : 0xFF8A6078);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + w / 2, y + 7, 0xFFFFF5FA);
    }

    private void drawButton(DrawContext ctx, String label, int x, int y, int w, int h, int mx, int my) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        ctx.fill(x, y, x + w, y + h, hover ? 0xFF80546D : 0xFF493344);
        ctx.fill(x, y, x + w, y + 1, hover ? ORANGE : 0xFF9C7188);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + w / 2, y + (h - 8) / 2, 0xFFFFF5FA);
    }

    private void renderModules(DrawContext ctx, int mx, int my) {
        int lx = panelX + 12, ly = panelY + 48, lw = Math.min(310, panelW / 2 - 20);
        int rx = lx + lw + 16, rw = panelX + panelW - rx - 14;
        ctx.fill(lx, ly - 5, lx + lw, panelY + panelH - 48, 0xB8342431);
        ctx.fill(rx, panelY + 48, rx + rw, panelY + panelH - 14, 0xB83D2B3A);
        ctx.drawTextWithShadow(textRenderer, Text.literal("SAKURA  •  HUD  •  PvP"), lx + 8, ly - 1, MUTED);
        List<Module> all = modules();
        int visible = Math.max(4, (panelH - 105) / 34);
        int start = Math.max(0, Math.min(scroll, Math.max(0, all.size() - visible)));
        for (int i = start; i < Math.min(all.size(), start + visible); i++) {
            Module mod = all.get(i);
            int yy = ly + 18 + (i - start) * 34;
            boolean hover = mx >= lx && mx <= lx + lw && my >= yy && my <= yy + 29;
            if (mod.name().equals(selected)) ctx.fill(lx + 2, yy, lx + lw - 2, yy + 29, 0xC8604052);
            else if (hover) ctx.fill(lx + 2, yy, lx + lw - 2, yy + 29, 0xFF3B2938);
            ctx.fill(lx + 7, yy + 5, lx + 34, yy + 25, mod.group().equals("PvP") ? 0xFF8E526F : 0xFF65465C);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(mod.group().equals("PvP") ? "⚔" : "▤"), lx + 20, yy + 11, 0xFFFFF5FA);
            ctx.drawTextWithShadow(textRenderer, Text.literal(mod.name()), lx + 43, yy + 10, 0xFFF0F0F0);
            boolean on = mod.get().get();
            ctx.fill(lx + lw - 35, yy + 8, lx + lw - 9, yy + 22, on ? 0xFFB95E86 : 0xFF674354);
            ctx.fill(lx + lw - (on ? 18 : 31), yy + 10, lx + lw - (on ? 11 : 24), yy + 20, 0xFFFFF5FA);
        }
        drawButton(ctx, "▲", lx + lw - 28, panelY + panelH - 48, 26, 22, mx, my);
        drawButton(ctx, "▼", lx + lw - 28, panelY + panelH - 24, 26, 22, mx, my);

        Module current = all.stream().filter(v -> v.name().equals(selected)).findFirst().orElse(all.get(0));
        ctx.fill(rx, panelY + 48, rx + 4, panelY + 88, ORANGE);
        ctx.drawTextWithShadow(textRenderer, Text.literal(current.name()), rx + 18, panelY + 59, 0xFFFFF5FA);
        ctx.drawTextWithShadow(textRenderer, Text.literal(current.description()), rx + 18, panelY + 75, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Stan: " + (current.get().get() ? "Włączony" : "Wyłączony")), rx + 18, panelY + 105, 0xFFFFEAF2);
        drawButton(ctx, current.get().get() ? "WŁĄCZONY  ✓" : "WYŁĄCZONY",
                rx + rw - 150, panelY + 52, 136, 28, mx, my);
        if (current.group().equals("HUD")) {
            ClientConfig.HudStyle style = ClientConfig.get().style(current.name());
            ctx.drawTextWithShadow(textRenderer, Text.literal("Wygląd HUD"), rx + 18, panelY + 126, 0xFFFFB7D5);
            ctx.drawTextWithShadow(textRenderer, Text.literal("Skala: " + Math.round(style.scale*100) + "%"), rx + 18, panelY + 149, 0xFFFFF5FA);
            ctx.fill(rx+18,panelY+166,rx+rw-18,panelY+170,0xFF51424D);
            int scaleX=rx+18+(int)((rw-36)*((style.scale-0.5f)/1.5f));
            ctx.fill(scaleX-5,panelY+162,scaleX+5,panelY+174,ORANGE);
            ctx.drawTextWithShadow(textRenderer, Text.literal("Widoczność tła: " + Math.round(style.backgroundOpacity*100) + "%"), rx + 18, panelY + 189, 0xFFFFF5FA);
            ctx.fill(rx+18,panelY+206,rx+rw-18,panelY+210,0xFF51424D);
            int alphaX=rx+18+(int)((rw-36)*style.backgroundOpacity);
            ctx.fill(alphaX-5,panelY+202,alphaX+5,panelY+214,ORANGE);
            chatToggle(ctx,rx+18,panelY+226,rw-36,"Tło modułu","Włącz / wyłącz tło HUD",style.background,mx,my);
            chatToggle(ctx,rx+18,panelY+264,rw-36,"Cień tekstu","Czytelniejszy tekst HUD",style.textShadow,mx,my);
            drawButton(ctx,"Zmień kolory",rx+18,panelY+306,130,26,mx,my);
        } else {
            String hint = current.name().equals("Low Fire")
                ? "Low Fire zmienia wyłącznie sposób wyświetlania ognia."
                : current.name().equals("Low Shield")
                    ? "Low Shield zmienia zasłanianie ekranu przez tarczę."
                    : current.name().equals("Toggle Sprint")
                        ? "Toggle Sprint steruje automatycznym sprintem."
                        : current.name().equals("Zoom")
                            ? "Zoom przełącza przybliżenie po naciśnięciu C."
                            : current.name().equals("Gamma")
                                ? "Gamma steruje jasnością obrazu."
                                : "Ten moduł nie wyświetla elementu HUD.";
            ctx.drawTextWithShadow(textRenderer, Text.literal("Ustawienia działania"), rx + 18, panelY + 132, 0xFFFFB7D5);
            ctx.drawTextWithShadow(textRenderer, Text.literal(hint), rx + 18, panelY + 153, MUTED);
            if (current.name().equals("Zoom")) {
                int zoomFov = ClientConfig.get().zoomFov;
                ctx.drawTextWithShadow(textRenderer, Text.literal("Pole widzenia Zoom: " + zoomFov + "°"), rx + 18, panelY + 205, 0xFFFFF5FA);
                ctx.fill(rx + 18, panelY + 228, rx + rw - 18, panelY + 232, 0xFF51424D);
                int marker = rx + 18 + (int)((rw - 36) * ((70.0f - zoomFov) / 60.0f));
                ctx.fill(marker - 5, panelY + 224, marker + 5, panelY + 236, ORANGE);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Naciśnij C, aby włączyć/wyłączyć przybliżenie."), rx + 18, panelY + 252, MUTED);
            }
            ctx.drawTextWithShadow(textRenderer, Text.literal("Opcje wyglądu HUD nie dotyczą tego modułu."), rx + 18, panelY + 178, MUTED);
        }
        ctx.drawTextWithShadow(textRenderer, Text.literal("Ustawienia zapisują się automatycznie."), rx + 18, panelY + 350, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Aktywne moduły: " + all.stream().filter(v -> v.get().get()).count() + " / " + all.size()),
                rx + 18, panelY + panelH - 36, 0xFFE7C8D8);
    }

    
    private void optionRow(DrawContext ctx,int mx,int my,String label,boolean enabled,int x,int y,int w,int index) {
        int rowY=y+index*38;
        boolean hover=mx>=x&&mx<=x+w&&my>=rowY&&my<=rowY+30;
        ctx.fill(x,rowY,x+w,rowY+30,hover?0xD85A3D55:0xB82B202D);
        ctx.drawTextWithShadow(textRenderer,Text.literal(label),x+12,rowY+11,0xFFFFF5FA);
        ctx.fill(x+w-58,rowY+7,x+w-12,rowY+23,enabled?0xFFE58AB4:0xFF554653);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(enabled?"ON":"OFF"),x+w-35,rowY+11,0xFFFFFFFF);
    }
    private void chatToggle(DrawContext ctx,int x,int y,int w,String label,String hint,boolean value,int mx,int my) {
        boolean hover=mx>=x&&mx<=x+w&&my>=y&&my<=y+34;
        ctx.fill(x,y,x+w,y+34,hover?0xD85A3D55:0xB82B202D);
        ctx.drawTextWithShadow(textRenderer,Text.literal(label),x+10,y+5,0xFFFFF5FA);
        if(hint!=null&&!hint.isEmpty())ctx.drawTextWithShadow(textRenderer,Text.literal(hint),x+10,y+19,MUTED);
        int sx=x+w-42;
        ctx.fill(sx,y+9,sx+32,y+25,value?0xFFE978A9:0xFF554653);
        ctx.fill(value?sx+18:sx+3,y+11,value?sx+29:sx+14,y+23,0xFFFFF5FA);
    }
    private void chatSlider(DrawContext ctx,int x,int y,int w,String label,float value,String suffix,int mx,int my) {
        ctx.drawTextWithShadow(textRenderer,Text.literal(label),x+2,y,0xFFFFF5FA);
        String val=Math.round(value*100)+" "+suffix;
        ctx.fill(x+w-70,y-5,x+w,y+17,0xFF17131A);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(val),x+w-35,y+1,0xFFFFF5FA);
        int sy=y+27;
        ctx.fill(x,sy,x+w,sy+4,0xFF51424D);
        int fill=(int)(w*Math.max(0,Math.min(1,value)));
        ctx.fill(x,sy,x+fill,sy+4,0xFFFF8DBB);
        ctx.fill(x+fill-5,sy-4,x+fill+5,sy+9,0xFFFFF5FA);
        ctx.drawBorder(x+fill-5,sy-4,10,13,0xFFFF8DBB);
    }
    private void renderChatOptions(DrawContext ctx,int mx,int my) {
        ClientConfig c=ClientConfig.get();
        int x=panelX+22, y=panelY+50, gap=14;
        int colW=(panelW-58)/2, right=x+colW+gap;
        ctx.drawTextWithShadow(textRenderer,Text.literal("SKRÓTY I WYGLĄD"),x,y,0xFFFFB7D5);
        chatToggle(ctx,x,y+18,colW,"Wyłączanie czatu","Ukrywa czat na ekranie",c.chatDisabled,mx,my);
        chatToggle(ctx,x,y+56,colW,"Kolory tekstu","Zachowuje formatowanie wiadomości",c.chatColoredText,mx,my);
        chatToggle(ctx,x,y+94,colW,"Godzina przy wiadomościach","Dodaje znacznik czasu",c.chatTimestamps,mx,my);
        chatSlider(ctx,x,y+146,colW,"Skala czatu",c.chatScale,"% ",mx,my);
        chatSlider(ctx,x,y+194,colW,"Szerokość",c.chatWidth,"% ",mx,my);
        chatSlider(ctx,x,y+242,colW,"Widoczność tła",c.chatBackgroundOpacity,"% ",mx,my);
        chatSlider(ctx,x,y+290,colW,"Krycie tekstu",c.chatTextOpacity,"% ",mx,my);
        ctx.drawTextWithShadow(textRenderer,Text.literal("KOPIOWANIE"),x,y+340,0xFFFFB7D5);
        ctx.fill(x,y+358,x+colW,y+393,0xB82B202D);
        ctx.drawTextWithShadow(textRenderer,Text.literal("Kliknij wiadomość: "+c.chatCopyShortcut),x+10,y+371,0xFFFFF5FA);
        ctx.drawTextWithShadow(textRenderer,Text.literal("Historia i serwery"),right,y,0xFFFFB7D5);
        chatToggle(ctx,right,y+18,colW,"Płynny czat","Płynne przesuwanie nowych wiadomości",c.chatSmooth,mx,my);
        chatToggle(ctx,right,y+56,colW,"Trzymaj historię czatu","Zachowuje wiadomości po zmianie serwera",c.chatKeepHistory,mx,my);
        chatToggle(ctx,right,y+94,colW,"Nieograniczona historia","Limit do 16 384 wiadomości",c.chatUnlimitedHistory,mx,my);
        chatToggle(ctx,right,y+132,colW,"Zakładki na serwerach","Oddzielne zakładki czatu",c.chatServerTabs,mx,my);
        chatToggle(ctx,right,y+170,colW,"Ustawienia czatu na serwerach","Osobna konfiguracja dla serwerów",c.chatServerSettings,mx,my);
        chatSlider(ctx,right,y+224,colW,"Wielkość przycisków",c.chatButtonScale,"% ",mx,my);
        ctx.drawTextWithShadow(textRenderer,Text.literal("Ustawienia zapisują się automatycznie."),right,y+276,MUTED);
        ctx.drawTextWithShadow(textRenderer,Text.literal("Plik: config/gazikclient.json"),right,y+292,MUTED);
    }

    private void renderInterfaceOptions(DrawContext ctx,int mx,int my) {
        ClientConfig c=ClientConfig.get();
        int x=panelX+22,y=panelY+48,gap=14,colW=(panelW-58)/2,right=x+colW+gap;
        ctx.drawTextWithShadow(textRenderer,Text.literal("WYGLĄD I OKNO"),x,y,0xFFFFB7D5);
        chatToggle(ctx,x,y+18,colW,"Przyciemnianie ekranu w GUI","Przyciemnia tło ekranów menu",c.interfaceDimGui,mx,my);
        chatToggle(ctx,x,y+56,colW,"Pełny ekran bez ramek","Używa trybu pełnoekranowego Minecrafta",c.interfaceBorderlessFullscreen,mx,my);
        chatToggle(ctx,x,y+94,colW,"Ograniczaj graczy stojących w miejscu","Opcja zarezerwowana — brak bezpiecznego filtra",c.interfaceLimitIdlePlayers,mx,my);
        ctx.drawTextWithShadow(textRenderer,Text.literal("KOSMETYKI"),x,y+146,0xFFFFB7D5);
        chatToggle(ctx,x,y+164,colW,"Widoczność kosmetyków u innych graczy","Pokazuje dodatki z GazikClient",c.interfaceShowCosmetics,mx,my);
        chatToggle(ctx,x,y+202,colW,"Ukrywaj kosmetyki podczas walki (30 s)","Ukrywa dodatki po zadaniu/otrzymaniu obrażeń",c.interfaceHideCosmeticsInCombat,mx,my);
        chatToggle(ctx,x,y+240,colW,"Widoczność kosmetyków w podglądzie ekwipunku","Ustawienie podglądu",c.interfacePreviewCosmetics,mx,my);
        chatToggle(ctx,x,y+278,colW,"Pokazuj rękawice w pierwszej osobie","Brak modelu rękawic w aktualnej wersji",c.interfaceFirstPersonGloves,mx,my);
        ctx.drawTextWithShadow(textRenderer,Text.literal("WIADOMOŚCI"),right,y,0xFFFFB7D5);
        chatToggle(ctx,right,y+18,colW,"Powiadomienia o wiadomościach w grze","Powiadomienia klienta",c.interfaceMessageNotifications,mx,my);
        chatToggle(ctx,right,y+56,colW,"Dźwięk powiadomienia o wiadomości","Sygnał dźwiękowy",c.interfaceMessageSounds,mx,my);
        ctx.drawTextWithShadow(textRenderer,Text.literal("WIELKOŚĆ TEKSTÓW MINECRAFTA"),right,y+112,0xFFFFB7D5);
        chatSlider(ctx,right,y+142,colW,"Wielkość tytułu",c.titleTextScale,"%",mx,my);
        chatSlider(ctx,right,y+190,colW,"Wielkość podtytułu",c.subtitleTextScale,"%",mx,my);
        chatSlider(ctx,right,y+238,colW,"Wielkość actionbara",c.actionbarTextScale,"%",mx,my);
        chatSlider(ctx,right,y+286,colW,"Wielkość nazwy przedmiotu",c.itemNameTextScale,"%",mx,my);
        chatSlider(ctx,right,y+334,colW,"Wielkość TAB",c.tabTextScale,"%",mx,my);
        ctx.drawTextWithShadow(textRenderer,Text.literal("Ustawienia zapisywane lokalnie."),right,y+382,MUTED);
    }

    private void renderFriends(DrawContext ctx,int mx,int my) {
        int x=panelX+28,y=panelY+68;
        ctx.drawTextWithShadow(textRenderer,Text.literal("ZNAJOMI — lista lokalna"),x,y,0xFFFFB7D5);
        drawButton(ctx,"+ DODAJ ZNAJOMEGO",x,y+24,190,28,mx,my);
        int yy=y+64;
        for(String friend:ClientConfig.get().friends) { ctx.fill(x,yy,x+360,yy+25,0xC83B2938); ctx.drawTextWithShadow(textRenderer,Text.literal("✿  "+friend),x+9,yy+8,0xFFFFF5FA); yy+=29; }
        if(ClientConfig.get().friends.isEmpty())ctx.drawTextWithShadow(textRenderer,Text.literal("Lista jest pusta — dodaj nick gracza."),x,y+68,MUTED);
    }

    private void renderWaypoints(DrawContext ctx,int mx,int my) {
        int x=panelX+28,y=panelY+66;
        ctx.drawTextWithShadow(textRenderer,Text.literal("PUNKTY NA MAPIE · "+ClientConfig.get().waypoints.size()),x,y,0xFFFFC5DE);
        drawButton(ctx,"+ Zapisz moją pozycję",x,y+28,180,26,mx,my);
        ctx.drawTextWithShadow(textRenderer,Text.literal("Kliknij punkt, aby ustawić cel. Usuń usuwa wybrany punkt."),x,y+62,MUTED);
        int yy=y+88;
        for(var wp:ClientConfig.get().waypoints){
            boolean active=wp.name.equals(ClientConfig.get().selectedWaypoint);
            int rowW=Math.min(560,panelW-56);
            ctx.fill(x,yy,x+rowW,yy+34,active?0xD85A3D55:0xB82B202D);
            ctx.drawTextWithShadow(textRenderer,Text.literal((active?"✿ ":"")+wp.name+" · "+wp.dimension+" · X "+wp.x+" Y "+wp.y+" Z "+wp.z),x+8,yy+12,0xFFFFF5FA);
            drawButton(ctx,"Usuń",x+rowW-64,yy+5,56,24,mx,my);
            yy+=39;
            if(yy>panelY+panelH-12)break;
        }
        if(ClientConfig.get().waypoints.isEmpty())ctx.drawTextWithShadow(textRenderer,Text.literal("Nie masz jeszcze zapisanych punktów."),x,y+100,MUTED);
    }

    private void renderProfiles(DrawContext ctx, int mx, int my) {
        int x = panelX + 28, y = panelY + 68;
        ctx.drawTextWithShadow(textRenderer, Text.literal("Profile ustawień GazikClient"), x, y, 0xFFFFC5DE);
        drawButton(ctx, "Zapisz profil", x, y + 28, 140, 28, mx, my);
        drawButton(ctx, "Wczytaj ostatni", x + 150, y + 28, 150, 28, mx, my);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Profile zapisują ustawienia HUD i modułów lokalnie."), x, y + 72, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Do przełączania instalacji Minecraft użyj profili w launcherze."), x, y + 92, MUTED);
    }

    private void renderAccounts(DrawContext ctx) {
        int x = panelX + 28, y = panelY + 70;
        String name = MinecraftClient.getInstance().getSession().getUsername();
        ctx.drawTextWithShadow(textRenderer, Text.literal("Zalogowany gracz: " + name), x, y, 0xFFFFF5FA);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Zmiana konta Microsoft wymaga ponownego uwierzytelnienia w launcherze."),
                x, y + 30, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Zamknij Minecraft, wybierz konto w launcherze i uruchom grę ponownie."),
                x, y + 50, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("Nie zapisujemy haseł ani tokenów Microsoft w plikach moda."),
                x, y + 76, 0xFFFFC5DE);
    }

    private void saveSettingsProfile() {
        try {
            java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("gazikclient/profiles");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path file = dir.resolve("default.json");
            java.nio.file.Files.writeString(file, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(ClientConfig.get()));
        } catch (Exception e) {
            System.err.println("[GazikClient] Nie udało się zapisać profilu: " + e.getMessage());
        }
    }

    private void loadSettingsProfile() {
        try {
            java.nio.file.Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("gazikclient/profiles/default.json");
            if (java.nio.file.Files.exists(file)) {
                ClientConfig loaded = new com.google.gson.Gson().fromJson(java.nio.file.Files.readString(file), ClientConfig.class);
                if (loaded != null) {
                    java.nio.file.Path config = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("gazikclient.json");
                    java.nio.file.Files.writeString(config, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(loaded));
                    ClientConfig.load();
                }
            }
        } catch (Exception e) {
            System.err.println("[GazikClient] Nie udało się wczytać profilu: " + e.getMessage());
        }
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int top = panelY + 10, x = panelX + 12;
        if (hit(mx,my,x,top,88,22)) { tab=Tab.MODULES; return true; }
        if (hit(mx,my,x+94,top,70,22)) { tab=Tab.CHAT; return true; }
        if (hit(mx,my,x+170,top,88,22)) { tab=Tab.INTERFACE; return true; }
        if (hit(mx,my,x+264,top,100,22)) { tab=Tab.WAYPOINTS; return true; }
        if (hit(mx,my,x+370,top,78,22)) { tab=Tab.FRIENDS; return true; }
        if (hit(mx,my,panelX+panelW-142,top,100,22)) {
            MinecraftClient.getInstance().setScreen(new GazikHudLayoutScreen()); return true;
        }
        if (hit(mx,my,panelX+panelW-34,top,22,22)) { close(); return true; }

        if(tab==Tab.INTERFACE) {
            ClientConfig c=ClientConfig.get();
            int x0=panelX+22,y0=panelY+66,gap=14,colW=(panelW-58)/2,right=x0+colW+gap;
            if(hit(mx,my,x0,y0+18,colW,34))c.interfaceDimGui=!c.interfaceDimGui;
            else if(hit(mx,my,x0,y0+56,colW,34)) {
                c.interfaceBorderlessFullscreen=!c.interfaceBorderlessFullscreen;
                MinecraftClient mc=MinecraftClient.getInstance();
                mc.getWindow().toggleFullscreen();
                mc.options.getFullscreen().setValue(c.interfaceBorderlessFullscreen);
            }
            else if(hit(mx,my,x0,y0+94,colW,34))c.interfaceLimitIdlePlayers=!c.interfaceLimitIdlePlayers;
            else if(hit(mx,my,x0,y0+164,colW,34))c.interfaceShowCosmetics=!c.interfaceShowCosmetics;
            else if(hit(mx,my,x0,y0+202,colW,34))c.interfaceHideCosmeticsInCombat=!c.interfaceHideCosmeticsInCombat;
            else if(hit(mx,my,x0,y0+240,colW,34))c.interfacePreviewCosmetics=!c.interfacePreviewCosmetics;
            else if(hit(mx,my,x0,y0+278,colW,34))c.interfaceFirstPersonGloves=!c.interfaceFirstPersonGloves;
            else if(hit(mx,my,right,y0+18,colW,34))c.interfaceMessageNotifications=!c.interfaceMessageNotifications;
            else if(hit(mx,my,right,y0+56,colW,34))c.interfaceMessageSounds=!c.interfaceMessageSounds;
            else if(hit(mx,my,right,y0+142,colW,35))c.titleTextScale=sliderValue(mx,right,colW,0.5f,2.0f);
            else if(hit(mx,my,right,y0+190,colW,35))c.subtitleTextScale=sliderValue(mx,right,colW,0.5f,2.0f);
            else if(hit(mx,my,right,y0+238,colW,35))c.actionbarTextScale=sliderValue(mx,right,colW,0.5f,2.0f);
            else if(hit(mx,my,right,y0+286,colW,35))c.itemNameTextScale=sliderValue(mx,right,colW,0.5f,2.0f);
            else if(hit(mx,my,right,y0+334,colW,35))c.tabTextScale=sliderValue(mx,right,colW,0.25f,1.0f);
            else return true;
            ClientConfig.save();return true;
        }
        if(tab==Tab.CHAT) {
            ClientConfig c=ClientConfig.get();
            int x0=panelX+22,y0=panelY+68,gap=14,colW=(panelW-58)/2,right=x0+colW+gap;
            if(hit(mx,my,x0,y0+18,colW,34))c.chatDisabled=!c.chatDisabled;
            else if(hit(mx,my,x0,y0+56,colW,34))c.chatColoredText=!c.chatColoredText;
            else if(hit(mx,my,x0,y0+94,colW,34))c.chatTimestamps=!c.chatTimestamps;
            else if(hit(mx,my,right,y0+18,colW,34))c.chatSmooth=!c.chatSmooth;
            else if(hit(mx,my,right,y0+56,colW,34))c.chatKeepHistory=!c.chatKeepHistory;
            else if(hit(mx,my,right,y0+94,colW,34))c.chatUnlimitedHistory=!c.chatUnlimitedHistory;
            else if(hit(mx,my,right,y0+132,colW,34))c.chatServerTabs=!c.chatServerTabs;
            else if(hit(mx,my,right,y0+170,colW,34))c.chatServerSettings=!c.chatServerSettings;
            else if(hit(mx,my,x0,y0+358,colW,35)) {
                c.chatCopyShortcut=c.chatCopyShortcut.equals("LEFT CTRL + PPM")?"SHIFT + PPM":"LEFT CTRL + PPM";
            } else if(hit(mx,my,x0,y0+128,colW,35))c.chatScale=sliderValue(mx,x0,colW,0.25f,1.50f);
            else if(hit(mx,my,x0,y0+176,colW,35))c.chatWidth=sliderValue(mx,x0,colW,0.30f,1.00f);
            else if(hit(mx,my,x0,y0+224,colW,35))c.chatBackgroundOpacity=sliderValue(mx,x0,colW,0.0f,1.0f);
            else if(hit(mx,my,x0,y0+272,colW,35))c.chatTextOpacity=sliderValue(mx,x0,colW,0.10f,1.0f);
            else if(hit(mx,my,right,y0+206,colW,35))c.chatButtonScale=sliderValue(mx,right,colW,0.50f,1.50f);
            else return true;
            ClientConfig.save();return true;
        }
        if (tab == Tab.CHAT || tab == Tab.INTERFACE) {
            int ox=panelX+28, oy=panelY+90, ow=Math.min(520,panelW-56);
            int row=(int)((my-oy)/38);
            if(mx>=ox&&mx<=ox+ow&&row>=0&&row<4&&my>=oy&&my<=oy+4*38){
                ClientConfig c=ClientConfig.get();
                if(tab==Tab.CHAT){
                    if(row==0)c.chatTimestamps=!c.chatTimestamps;
                    if(row==1)c.chatCompact=!c.chatCompact;
                    if(row==2)c.chatHideSystem=!c.chatHideSystem;
                    if(row==3)c.chatBackground=!c.chatBackground;
                }else{
                    if(row==0)c.interfaceScoreboard=!c.interfaceScoreboard;
                    if(row==1)c.interfaceBossbar=!c.interfaceBossbar;
                    if(row==2)c.interfaceTitles=!c.interfaceTitles;
                    if(row==3)c.interfaceCleanHud=!c.interfaceCleanHud;
                }
                ClientConfig.save();return true;
            }
        }
        if (tab == Tab.MODULES) {
            int lx=panelX+12, ly=panelY+48, lw=Math.min(310,panelW/2-20);
            List<Module> all=modules();
            int visible=Math.max(4,(panelH-105)/34);
            int start=Math.max(0,Math.min(scroll,Math.max(0,all.size()-visible)));
            for(int i=start;i<Math.min(all.size(),start+visible);i++) {
                int yy=ly+18+(i-start)*34;
                if(hit(mx,my,lx,yy,lw,29)) {
                    Module m=all.get(i);
                    selected=m.name();
                    m.set().accept(!m.get().get());
                    ClientConfig.save();
                    return true;
                }
            }
            if(hit(mx,my,lx+lw-28,panelY+panelH-48,26,22)) { scroll=Math.max(0,scroll-1); return true; }
            if(hit(mx,my,lx+lw-28,panelY+panelH-24,26,22)) { scroll=Math.min(all.size(),scroll+1); return true; }
            int rx=lx+lw+16, rw=panelX+panelW-rx-14;
            Module selectedModule=all.stream().filter(v->v.name().equals(selected)).findFirst().orElse(all.get(0));
            if(hit(mx,my,rx+rw-150,panelY+52,136,28)) {
                selectedModule.set().accept(!selectedModule.get().get()); ClientConfig.save(); return true;
            }
            if (selectedModule.name().equals("Zoom") && hit(mx,my,rx+18,panelY+220,rw-36,24)) {
                ClientConfig c=ClientConfig.get();
                float amount=(float)Math.max(0,Math.min(1,(mx-(rx+18))/(double)(rw-36)));
                c.zoomFov=Math.max(10,Math.min(70,Math.round(70-amount*60)));
                ClientConfig.save();return true;
            }
            if(selectedModule.group().equals("HUD")) {
                ClientConfig.HudStyle style=ClientConfig.get().style(selected);
                if(hit(mx,my,rx+18,panelY+158,rw-36,22)){style.scale=sliderValue(mx,rx+18,rw-36,0.5f,2.0f);ClientConfig.save();return true;}
                if(hit(mx,my,rx+18,panelY+198,rw-36,22)){style.backgroundOpacity=sliderValue(mx,rx+18,rw-36,0.0f,1.0f);ClientConfig.save();return true;}
                if(hit(mx,my,rx+18,panelY+226,rw-36,34)){style.background=!style.background;ClientConfig.save();return true;}
                if(hit(mx,my,rx+18,panelY+264,rw-36,34)){style.textShadow=!style.textShadow;ClientConfig.save();return true;}
                if(hit(mx,my,rx+18,panelY+306,130,26)){
                    if(style.textColor==0xFFFFF5FA){style.textColor=0xFFFFB7D5;style.borderColor=0xFFFF78B7;}
                    else if(style.textColor==0xFFFFB7D5){style.textColor=0xFFDCCBFF;style.borderColor=0xFFB69AFF;}
                    else{style.textColor=0xFFFFF5FA;style.borderColor=0xFFFFB7D5;}
                    ClientConfig.save();return true;
                }
            }
        } else if (tab == Tab.WAYPOINTS) {
            int x0=panelX+28,y0=panelY+94;
            if(hit(mx,my,x0,y0,180,26)){
                MinecraftClient mc=MinecraftClient.getInstance();
                if(mc.player!=null&&mc.world!=null){var p=mc.player.getBlockPos();String dim=mc.world.getRegistryKey().getValue().toString();ClientConfig c=ClientConfig.get();String name="Punkt "+(c.waypoints.size()+1);c.waypoints.add(new ClientConfig.Waypoint(name,dim,p.getX(),p.getY(),p.getZ()));c.selectedWaypoint=name;ClientConfig.save();}
                return true;
            }
            int yy=panelY+66+88,rowW=Math.min(560,panelW-56);
            for(int i=0;i<ClientConfig.get().waypoints.size();i++){
                if(hit(mx,my,x0,yy,rowW-70,34)){ClientConfig.get().selectedWaypoint=ClientConfig.get().waypoints.get(i).name;ClientConfig.save();return true;}
                if(hit(mx,my,x0+rowW-64,yy+5,56,24)){var list=ClientConfig.get().waypoints;String removed=list.remove(i).name;if(removed.equals(ClientConfig.get().selectedWaypoint))ClientConfig.get().selectedWaypoint="";ClientConfig.save();return true;}
                yy+=39;if(yy>panelY+panelH-12)break;
            }
        }
        if(tab==Tab.FRIENDS && hit(mx,my,panelX+28,panelY+92,190,28)){MinecraftClient.getInstance().setScreen(new GazikFriendsScreen(this));return true;}
        return super.mouseClicked(mx,my,button);
    }

    private float sliderValue(double mouseX,int x,int width,float min,float max) {
        float amount=(float)Math.max(0,Math.min(1,(mouseX-x)/(double)width));
        return min+amount*(max-min);
    }

    private void cycleHudColor(ClientConfig c){
        if(c.hudTextColor==0xFFFFF5FA){c.hudTextColor=0xFFFFB7D5;c.hudBorderColor=0xFFFF78B7;}
        else if(c.hudTextColor==0xFFFFB7D5){c.hudTextColor=0xFFDCCBFF;c.hudBorderColor=0xFFB69AFF;}
        else{c.hudTextColor=0xFFFFF5FA;c.hudBorderColor=0xFFFFB7D5;}
    }
    private static boolean hit(double mx,double my,int x,int y,int w,int h) {
        return mx>=x&&mx<=x+w&&my>=y&&my<=y+h;
    }

    @Override public boolean shouldPause() { return false; }
}
