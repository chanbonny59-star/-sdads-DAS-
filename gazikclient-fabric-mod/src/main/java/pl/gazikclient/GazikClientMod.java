package pl.gazikclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import pl.gazikclient.render.GazikCosmeticFeatureRenderer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.HashMap;

public class GazikClientMod implements ClientModInitializer {
    public static KeyBinding MENU_KEY;
    public static KeyBinding ZOOM_KEY;
    public static KeyBinding EMOTE_MENU_KEY;
    private static final String[] EMOTE_IDS = {"MACHANIE"};
    private static final String[] EMOTE_KEY_TRANSLATIONS = {"key.gazikclient.emote_2"};
    private static KeyBinding[] EMOTE_BINDINGS = new KeyBinding[1];
    private static String activeEmote = "";
    private static long activeEmoteUntil = 0L;
    private static long nextEmoteSwingAt = 0L;
    private static boolean emoteOffhandNext = false;
    private static double savedGamma = -1;
    private static int savedFov = -1;
    private static boolean zoomActive = false;
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean wasLeftDown = false, wasRightDown = false;
    private static double lastSpeedX, lastSpeedZ;
    private static int speedSampleTicks = 0;
    private static double blocksPerSecond = 0.0;

    static void playEmote(String emote) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        activeEmote = emote;
        activeEmoteUntil = System.currentTimeMillis() + EmoteSync.duration(emote);
        EmoteSync.start(emote);
        nextEmoteSwingAt = 0L;
        emoteOffhandNext = false;
        // ClientPlayerEntity sends the vanilla hand-swing packet, so nearby players
        // can see the animation without requiring a server-side mod.
    }

    @Override
    public void onInitializeClient() {
        ClientConfig.load();
        MENU_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.gazikclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.MISC_CATEGORY));
        ZOOM_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.gazikclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, KeyBinding.MISC_CATEGORY));
        EMOTE_MENU_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.gazikclient.emotes", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, KeyBinding.MISC_CATEGORY));
        for (int i = 0; i < EMOTE_IDS.length; i++) {
            EMOTE_BINDINGS[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                EMOTE_KEY_TRANSLATIONS[i], InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, KeyBinding.MISC_CATEGORY));
        }

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, helper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer) {
                @SuppressWarnings("unchecked")
                FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> playerContext =
                    (FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>) entityRenderer;
                helper.register(new GazikCosmeticFeatureRenderer(playerContext));
            }
        });

        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signedMessage, sender, params, timestamp) ->
            !EmoteSync.receive(message, sender));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CosmeticSync.tick(client);
            long emoteNow = System.currentTimeMillis();
            if (client.getWindow() != null) {
                boolean leftDown = org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_1) == GLFW.GLFW_PRESS;
                boolean rightDown = org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_2) == GLFW.GLFW_PRESS;
                long now = System.currentTimeMillis();
                if (leftDown && !wasLeftDown) LEFT_CLICKS.addLast(now);
                if (rightDown && !wasRightDown) RIGHT_CLICKS.addLast(now);
                wasLeftDown = leftDown; wasRightDown = rightDown;
                while (!LEFT_CLICKS.isEmpty() && now - LEFT_CLICKS.peekFirst() > 1000) LEFT_CLICKS.removeFirst();
                while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000) RIGHT_CLICKS.removeFirst();
            }
            while (EMOTE_MENU_KEY.wasPressed()) {
                if (client.currentScreen instanceof EmoteWheelScreen) client.setScreen(null);
                else if (client.currentScreen == null && client.player != null)
                    client.setScreen(new EmoteWheelScreen(GazikClientMod::playEmote));
            }
            if (client.player != null && client.currentScreen == null) {
                for (int i = 0; i < EMOTE_BINDINGS.length; i++) {
                    while (EMOTE_BINDINGS[i].wasPressed()) playEmote(EMOTE_IDS[i]);
                }
            }
            boolean openMenu = false;
            while (MENU_KEY.wasPressed()) openMenu = !openMenu;

            // RIGHT SHIFT opens the unified GazikClient menu.
            // All client options are available from this one dashboard.
            if (openMenu) {
                if (client.currentScreen instanceof GazikHudEditorScreen
                        || client.currentScreen instanceof GazikClientDashboardScreen) {
                    client.setScreen(null);
                } else {
                    client.setScreen(new GazikClientDashboardScreen());
                }
            }
            ClientConfig cfg = ClientConfig.get();
            if (client.player != null && client.world != null) {
                if (speedSampleTicks == 0) {
                    lastSpeedX = client.player.getX();
                    lastSpeedZ = client.player.getZ();
                }
                speedSampleTicks++;
                if (speedSampleTicks >= 20) {
                    double dx = client.player.getX() - lastSpeedX;
                    double dz = client.player.getZ() - lastSpeedZ;
                    blocksPerSecond = Math.sqrt(dx * dx + dz * dz);
                    lastSpeedX = client.player.getX();
                    lastSpeedZ = client.player.getZ();
                    speedSampleTicks = 0;
                }
            }

            // Apply and restore client-side visual options even when the player leaves a world.
            if (cfg.gammaBoost) {
                if (savedGamma < 0) savedGamma = client.options.getGamma().getValue();
                client.options.getGamma().setValue(16.0);
            } else if (savedGamma >= 0) {
                client.options.getGamma().setValue(savedGamma);
                savedGamma = -1;
            }

            // Toggle zoom on each C press. This avoids missed hold-state transitions
            // when Minecraft changes focus or a GUI briefly captures keyboard input.
            while (ZOOM_KEY.wasPressed()) {
                if (cfg.zoomEnabled && client.player != null && client.world != null && client.currentScreen == null) {
                    zoomActive = !zoomActive;
                }
            }
            if (!cfg.zoomEnabled || client.player == null || client.world == null || client.currentScreen != null) {
                zoomActive = false;
            }
            if (zoomActive) {
                if (savedFov < 0) savedFov = client.options.getFov().getValue();
                int targetFov = Math.max(10, Math.min(70, cfg.zoomFov));
                if (client.options.getFov().getValue() != targetFov) client.options.getFov().setValue(targetFov);
            } else if (savedFov >= 0) {
                client.options.getFov().setValue(savedFov);
                savedFov = -1;
            }
            if (cfg.toggleSprint && client.player != null && client.options.forwardKey.isPressed()
                    && !client.options.sneakKey.isPressed()) client.player.setSprinting(true);
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;
            ClientConfig cfg = ClientConfig.get();
            if (cfg.showFps) panel(context, client, "FPS: " + client.getCurrentFps(), cfg.fpsX, cfg.fpsY);
            if (cfg.showCoords) { var p = client.player.getBlockPos(); panel(context, client, "X " + p.getX() + "   Y " + p.getY() + "   Z " + p.getZ(), cfg.coordsX, cfg.coordsY); }
            if (cfg.showPing) { String ping="Ping: --"; try { var e=client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()); if(e!=null) ping="Ping: "+e.getLatency()+" ms"; } catch(Exception ignored){} panel(context,client,ping,cfg.pingX,cfg.pingY); }
            if (cfg.showArmorStatus) { int y=cfg.armorY; for (var item: client.player.getArmorItems()) if(!item.isEmpty()) { panel(context,client,item.getName().getString()+": "+(item.getMaxDamage()-item.getDamage()),cfg.armorX,y); y+=14; } }
            if (cfg.showKeystrokes) { int x=cfg.keysX,y=cfg.keysY; drawKey(context,client,"W",client.options.forwardKey,x+22,y); drawKey(context,client,"A",client.options.leftKey,x,y+21); drawKey(context,client,"S",client.options.backKey,x+22,y+21); drawKey(context,client,"D",client.options.rightKey,x+44,y+21); drawKey(context,client,"JUMP",client.options.jumpKey,x+5,y+42); }
            if (cfg.showCps) panel(context, client, "LMB " + LEFT_CLICKS.size() + "  |  RMB " + RIGHT_CLICKS.size(), cfg.cpsX, cfg.cpsY);
            if (cfg.showItemCooldown) {
                int cooldown = Math.round(client.player.getAttackCooldownProgress(0.0f) * 100.0f);
                panel(context, client, "Attack cooldown: " + cooldown + "%", cfg.cooldownX, cfg.cooldownY);
            }
            if (cfg.showEffects) {
                int ey = cfg.effectsY;
                for (var effect : client.player.getStatusEffects()) {
                    String name = effect.getEffectType().value().getName().getString();
                    int seconds = Math.max(0, effect.getDuration() / 20);
                    panel(context, client, name + " " + seconds + "s", cfg.effectsX, ey);
                    ey += 16;
                }
            }
            if (cfg.showWaypoints && client.world != null) {
                int wy = 8;
                String dimension = client.world.getRegistryKey().getValue().toString();
                for (ClientConfig.Waypoint wp : cfg.waypoints) {
                    if (wp.dimension != null && !wp.dimension.equals(dimension)) continue;
                    double dx=wp.x-client.player.getX(), dy=wp.y-client.player.getY(), dz=wp.z-client.player.getZ();
                    int distance=(int)Math.sqrt(dx*dx+dy*dy+dz*dz);
                    String direction="";
                    if(wp.name.equals(cfg.selectedWaypoint)){
                        double targetYaw=Math.toDegrees(Math.atan2(dz,dx))-90.0;
                        double relative=Math.toRadians(targetYaw-client.player.getYaw());
                        int sector=Math.floorMod((int)Math.round(relative/(Math.PI/4)),8);
                        direction=new String[]{"↑","↗","→","↘","↓","↙","←","↖"}[sector]+" ";
                    }
                    panel(context, client, (wp.name.equals(cfg.selectedWaypoint)?"✿ "+direction:"")+wp.name+" ["+wp.x+" "+wp.y+" "+wp.z+"] "+distance+"m", 8, wy);
                    wy += 16;
                }
            }
            if (cfg.showCrosshair) {
                int cx=client.getWindow().getScaledWidth()/2, cy=client.getWindow().getScaledHeight()/2;
                context.fill(cx-7,cy,cx+8,cy+1,0xFFFF8A00);
                context.fill(cx,cy-7,cx+1,cy+8,0xFFFF8A00);
            }
            if (cfg.showBiome && client.world != null) {
                String biome = client.world.getBiome(client.player.getBlockPos()).getKey()
                    .map(key -> key.getValue().toString()).orElse("unknown");
                panel(context, client, "Biome: " + biome, 8, 236);
            }
            if (cfg.showDirection) {
                panel(context, client, "Kierunek: " + client.player.getHorizontalFacing().asString().toUpperCase(), 8, 252);
            }
            if (cfg.showWorldTime && client.world != null) {
                long ticks = Math.floorMod(client.world.getTimeOfDay() + 6000L, 24000L);
                int hour = (int)(ticks / 1000L);
                int minute = (int)((ticks % 1000L) * 60L / 1000L);
                panel(context, client, String.format(java.util.Locale.ROOT, "Czas: %02d:%02d", hour, minute), 8, 268);
            }
            if (cfg.showHeldDurability) {
                var stack = client.player.getMainHandStack();
                if (!stack.isEmpty() && stack.isDamageable()) {
                    panel(context, client, "Trwałość: " + (stack.getMaxDamage()-stack.getDamage()) + "/" + stack.getMaxDamage(), 8, 284);
                }
            }
            if (cfg.showSpeed) {
                panel(context, client, String.format(java.util.Locale.ROOT, "Prędkość: %.2f bl/s", blocksPerSecond), 8, 300);
            }
            if (System.currentTimeMillis() < activeEmoteUntil) {
                panel(context, client, "Emotka: " + activeEmote, 8, client.getWindow().getScaledHeight() - 42);
            }
            if (cfg.showDimension && client.world != null) {
                panel(context, client, "Wymiar: " + client.world.getRegistryKey().getValue().toString(), 8, 316);
            }
        });
    }

    private static void panel(net.minecraft.client.gui.DrawContext ctx, MinecraftClient client, String value, int x, int y) {
        ClientConfig c=ClientConfig.get();
        String key = "HUD";
        if(value.startsWith("FPS")) key="FPS";
        else if(value.startsWith("X ")) key="Współrzędne";
        else if(value.startsWith("Ping")) key="Ping";
        else if(value.startsWith("LMB")) key="CPS";
        else if(value.startsWith("Attack cooldown")) key="Item cooldown";
        else if(value.startsWith("Biome")) key="Biome";
        else if(value.startsWith("Kierunek")) key="Kierunek";
        else if(value.startsWith("Czas")) key="Czas świata";
        else if(value.startsWith("Trwałość")) key="Trwałość przedmiotu";
        else if(value.startsWith("Prędkość")) key="Prędkość";
        else if(value.startsWith("Wymiar")) key="Wymiar";
        else if(value.contains(":")) key="Armor Status";
        ClientConfig.HudStyle s=c.style(key);
        float scale=Math.max(0.50f,Math.min(2.00f,s.scale));
        int w=client.textRenderer.getWidth(value)+10;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x,y,0);
        ctx.getMatrices().scale(scale,scale,1.0f);
        if(s.background){
            int alpha=(int)(Math.max(0.0f,Math.min(1.0f,s.backgroundOpacity))*255.0f);
            int bg=(alpha<<24)|(s.backgroundColor&0x00FFFFFF);
            ctx.fill(0,0,w,15,bg);
            ctx.drawBorder(0,0,w,15,s.borderColor);
        }
        if(s.textShadow) ctx.drawTextWithShadow(client.textRenderer,value,5,4,s.textColor);
        else ctx.drawText(client.textRenderer,value,5,4,s.textColor,false);
        ctx.getMatrices().pop();
    }

    private static void drawKey(net.minecraft.client.gui.DrawContext ctx, MinecraftClient client,
                                String label, KeyBinding key, int x, int y) {
        int color = key.isPressed() ? 0xAAE52E48 : 0xAA111116;
        ctx.fill(x, y, x + (label.equals("JUMP") ? 56 : 20), y + 18, color);
        ctx.drawCenteredTextWithShadow(client.textRenderer, label,
            x + (label.equals("JUMP") ? 28 : 10), y + 5, 0xFFFFFF);
    }
}
