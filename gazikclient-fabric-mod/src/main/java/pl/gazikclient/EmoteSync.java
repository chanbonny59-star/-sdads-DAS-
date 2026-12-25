package pl.gazikclient;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** Client-to-client emote relay using a zero-width chat payload. */
public final class EmoteSync {
    private static final String MAGIC = "SCE1";
    private static final char ZERO = '\u200B';
    private static final char ONE = '\u200C';
    private static final Map<Integer, Active> ACTIVE = new ConcurrentHashMap<>();
    private static long lastSentAt;

    public record Active(String emote, long startedAt, long endsAt) {}
    private EmoteSync() {}

    public static void start(String emote) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.getNetworkHandler() == null) return;
        long now = System.currentTimeMillis();
        if (now - lastSentAt < 1200L) return;
        lastSentAt = now;
        long duration = duration(emote);
        ACTIVE.put(client.player.getId(), new Active(emote, now, now + duration));
        String code = switch (emote) {
            case "DAB" -> "D";
            case "MACHANIE" -> "W";
            case "67" -> "7";
            default -> null;
        };
        if (code != null) client.getNetworkHandler().sendChatMessage(encode(code));
    }

    public static boolean receive(Text message, GameProfile sender) {
        String payload = decode(message.getString());
        if (payload == null || sender == null) return false;
        String emote = switch (payload) {
            case "D" -> "DAB";
            case "W" -> "MACHANIE";
            case "7" -> "67";
            default -> null;
        };
        if (emote == null) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return true;
        UUID uuid = sender.getId();
        client.execute(() -> {
            if (client.world == null) return;
            for (var player : client.world.getPlayers()) {
                if (player.getUuid().equals(uuid)) {
                    long now = System.currentTimeMillis();
                    ACTIVE.put(player.getId(), new Active(emote, now, now + duration(emote)));
                    break;
                }
            }
        });
        return true;
    }

    private static long duration(String emote) {
        return "DAB".equals(emote) ? 2400L : "67".equals(emote) ? 3000L : 3200L;
    }

    public static Active get(int entityId) {
        Active active = ACTIVE.get(entityId);
        if (active != null && System.currentTimeMillis() >= active.endsAt()) {
            ACTIVE.remove(entityId, active);
            return null;
        }
        return active;
    }

    private static String encode(String payload) {
        String raw = MAGIC + payload;
        StringBuilder out = new StringBuilder(raw.length() * 8);
        for (byte b : raw.getBytes(java.nio.charset.StandardCharsets.US_ASCII)) {
            for (int bit = 7; bit >= 0; bit--) out.append(((b >> bit) & 1) == 0 ? ZERO : ONE);
        }
        return out.toString();
    }

    private static String decode(String message) {
        int start = message.indexOf(ZERO);
        if (start < 0) start = message.indexOf(ONE);
        if (start < 0) return null;
        StringBuilder bits = new StringBuilder();
        for (int i = start; i < message.length(); i++) {
            char c = message.charAt(i);
            if (c == ZERO) bits.append('0');
            else if (c == ONE) bits.append('1');
            else if (bits.length() > 0) break;
        }
        if (bits.length() != 40) return null;
        byte[] bytes = new byte[5];
        for (int i = 0; i < bytes.length; i++) {
            int value = 0;
            for (int j = 0; j < 8; j++) value = (value << 1) | (bits.charAt(i * 8 + j) - '0');
            bytes[i] = (byte)value;
        }
        String decoded = new String(bytes, java.nio.charset.StandardCharsets.US_ASCII);
        return decoded.startsWith(MAGIC) ? decoded.substring(4) : null;
    }
}
