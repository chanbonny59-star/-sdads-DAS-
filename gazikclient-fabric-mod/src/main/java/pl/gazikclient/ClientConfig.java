package pl.gazikclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("gazikclient.json");

    public boolean viewModelEnabled = true;
    public java.util.Map<String, ViewModelTransform> viewModelGroups = new java.util.HashMap<>();
    public static final class ViewModelTransform {
        public float mainX=0, mainY=0, mainZ=0, mainRotX=0, mainRotY=0, mainRotZ=0, mainScale=1;
        public float offX=0, offY=0, offZ=0, offRotX=0, offRotY=0, offRotZ=0, offScale=1;
    }
    public ViewModelTransform viewModel(String itemId) {
        if (viewModelGroups == null) viewModelGroups = new java.util.HashMap<>();
        return viewModelGroups.computeIfAbsent(itemId, k -> new ViewModelTransform());
    }

    public float viewMainX = 0.0f, viewMainY = 0.0f, viewMainZ = 0.0f;
    public float viewMainRotX = 0.0f, viewMainRotY = 0.0f, viewMainRotZ = 0.0f;
    public float viewMainScale = 1.0f;
    public float viewOffX = 0.0f, viewOffY = 0.0f, viewOffZ = 0.0f;
    public float viewOffRotX = 0.0f, viewOffRotY = 0.0f, viewOffRotZ = 0.0f;
    public float viewOffScale = 1.0f;
    public java.util.Map<String, Integer> emoteKeys = new java.util.HashMap<>();
    public boolean lowFire = true;
    public boolean lowShield = true;
    public boolean showFps = false;
    public boolean showCoords = false;
    public boolean showKeystrokes = false;
    public boolean showPing = false;
    public boolean showArmorStatus = false;
    public int fpsX=8, fpsY=8, coordsX=8, coordsY=24, keysX=8, keysY=48, pingX=8, pingY=122, armorX=8, armorY=144;
    public boolean toggleSprint = false;
    public boolean showCps = false;
    public boolean showEffects = false;
    public boolean showItemCooldown = false;
    public int cpsX = 8, cpsY = 166, effectsX = 8, effectsY = 190, cooldownX = 8, cooldownY = 214;
    public boolean showWaypoints = true;
    public boolean zoomEnabled = false;
    public int zoomFov = 30;
    public boolean gammaBoost = false;
    public boolean showCrosshair = false;
    public boolean showBiome = false;
    public boolean showDirection = false;
    public boolean showWorldTime = false;
    public boolean showHeldDurability = false;
    public boolean showSpeed = false;
    public boolean showDimension = false;
    public boolean showTntCountdown = false;
    public List<Waypoint> waypoints = new ArrayList<>();
    public List<String> friends = new ArrayList<>();
    public boolean chatTimestamps=false, chatCompact=false, chatHideSystem=false, chatBackground=true;
    public boolean chatDisabled=false, chatColoredText=true, chatSmooth=true, chatKeepHistory=true;
    public boolean chatUnlimitedHistory=true, chatServerTabs=true, chatServerSettings=true;
    public float chatScale=0.52f, chatWidth=0.59f, chatBackgroundOpacity=0.50f, chatTextOpacity=1.0f, chatButtonScale=1.0f;
    public String chatCopyShortcut="LEFT CTRL + PPM";
    public boolean interfaceScoreboard=true, interfaceBossbar=true, interfaceTitles=true, interfaceCleanHud=false;
    public boolean interfaceDimGui=true, interfaceBorderlessFullscreen=false, interfaceLimitIdlePlayers=true;
    public boolean interfaceShowCosmetics=true, interfaceHideCosmeticsInCombat=false, interfacePreviewCosmetics=true, interfaceFirstPersonGloves=true;
    public boolean interfaceMessageNotifications=true, interfaceMessageSounds=true;
    public float titleTextScale=1.0f, subtitleTextScale=1.0f, actionbarTextScale=1.0f, itemNameTextScale=1.0f, tabTextScale=0.45f;
    public float hudScale=1.0f;
    public int hudTextColor=0xFFFFF5FA, hudPanelColor=0xFF2B1D29, hudBorderColor=0xFFFFB7D5;
    public float hudBackgroundAlpha=0.80f;
    public static final class HudStyle {
        public float scale = 1.0f;
        public float backgroundOpacity = 0.80f;
        public int textColor = 0xFFFFF5FA;
        public int backgroundColor = 0xFF2B1D29;
        public int borderColor = 0xFFFFB7D5;
        public boolean background = true;
        public boolean textShadow = true;
    }
    public java.util.Map<String, HudStyle> hudStyles = new java.util.HashMap<>();
    public HudStyle style(String key) {
        if (hudStyles == null) hudStyles = new java.util.HashMap<>();
        return hudStyles.computeIfAbsent(key, k -> new HudStyle());
    }
    public String selectedWaypoint="";
    public static final class Waypoint {
        public String name;
        public String dimension;
        public int x, y, z;
        public Waypoint() {}
        public Waypoint(String name, String dimension, int x, int y, int z) {
            this.name=name; this.dimension=dimension; this.x=x; this.y=y; this.z=z;
        }
    }

    private static ClientConfig INSTANCE = new ClientConfig();

    public static ClientConfig get() { return INSTANCE; }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                ClientConfig loaded = GSON.fromJson(Files.readString(FILE), ClientConfig.class);
                if (loaded != null) INSTANCE = loaded;
            }
        } catch (Exception e) {
            System.err.println("[GazikClient] Nie udało się wczytać configu: " + e.getMessage());
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(INSTANCE));
        } catch (IOException e) {
            System.err.println("[GazikClient] Nie udało się zapisać configu: " + e.getMessage());
        }
    }
}
