package pl.gazikclient;
import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Animated radial emote picker. */
public final class EmoteWheelScreen extends Screen {
    private final Consumer<String> onSelect;
    private final int[][] positions = new int[4][2];
    private static final int BUTTON_R = 35;
    private final long openedAt = System.nanoTime();
    public EmoteWheelScreen(Consumer<String> onSelect) {
        super(Text.literal("Emotki"));
        this.onSelect = onSelect;
    }
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x9906000B);
        float t = (System.nanoTime() - openedAt) / 1_000_000_000.0f;
        int cx = width / 2, cy = height / 2;
        int orbit = (int)(83 + Math.sin(t * 2.2f) * 2.0f);
        positions[0] = new int[]{cx-orbit, cy};
        positions[1] = new int[]{cx+orbit, cy};
        positions[2] = new int[]{cx, cy-orbit};
        positions[3] = new int[]{cx, cy+orbit};
        int outer = 119 + (int)(Math.sin(t * 3.0f) * 2.0f);
        circle(ctx, cx, cy, outer + 5, 0x557F3B91);
        circle(ctx, cx, cy, outer, 0xE51B1024);
        circle(ctx, cx, cy, outer - 5, 0xFF713B79);
        circle(ctx, cx, cy, outer - 9, 0xF51B1424);
        for (int i = 0; i < 8; i++) {
            double a = t * 0.45 + Math.PI * 2.0 * i / 8.0;
            circle(ctx, cx + (int)(100 * Math.cos(a)), cy + (int)(100 * Math.sin(a)), 3, 0xFFFFA9E8);
        }
        drawCentered(ctx, Text.literal("EMOTKI"), cx, cy - 69, 0xFFFFC8EA);
        drawCentered(ctx, Text.literal("Wybierz emotkę"), cx, cy + 59, 0xFFD9C7E8);
        String[] labels = {"DAB", "Machanie", "67", "Twerk"};
        for (int i=0; i<labels.length; i++) drawOption(ctx, positions[i][0], positions[i][1], String.valueOf(i+1), labels[i], mouseX, mouseY, t);
        drawCentered(ctx, Text.literal("B / ESC — zamknij"), cx, cy + 137, 0xFFE9D9F0);
    }
    private void drawCentered(DrawContext ctx, Text text, int centerX, int y, int color) {
        ctx.drawText(this.textRenderer, text, centerX - this.textRenderer.getWidth(text) / 2, y, color, true);
    }
    private void drawOption(DrawContext ctx, int x, int y, String number, String label, int mx, int my, float t) {
        boolean hovered = Math.hypot(mx-x, my-y) <= BUTTON_R + 7;
        int pulse = (int)(Math.sin(t * 5.0f) * 2.0f);
        int radius = BUTTON_R + (hovered ? 5 : pulse);
        circle(ctx, x, y, radius + 5, hovered ? 0xFFFFB5E5 : 0xFF9A5A9B);
        circle(ctx, x, y, radius, hovered ? 0xFF65305F : 0xFF30203D);
        drawCentered(ctx, Text.literal(number), x, y - 13, 0xFFFFD1ED);
        drawCentered(ctx, Text.literal(label), x, y + 8, 0xFFFFFFFF);
    }
    private static void circle(DrawContext ctx, int cx, int cy, int radius, int color) {
        for (int dy=-radius; dy<=radius; dy++) {
            int dx=(int)Math.floor(Math.sqrt((double)radius*radius-(double)dy*dy));
            ctx.fill(cx-dx,cy+dy,cx+dx+1,cy+dy+1,color);
        }
    }
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        String selected = switch (keyCode) {
            case GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_KP_1 -> "DAB";
            case GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_KP_2 -> "MACHANIE";
            case GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_KP_3 -> "67";
            case GLFW.GLFW_KEY_4, GLFW.GLFW_KEY_KP_4 -> "TWERK";
            default -> null;
        };
        if (selected != null) { onSelect.accept(selected); close(); return true; }
        if (keyCode == GLFW.GLFW_KEY_B || keyCode == GLFW.GLFW_KEY_ESCAPE) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            String[] ids = {"DAB", "MACHANIE", "67", "TWERK"};
            for (int i=0; i<positions.length; i++) {
                if (Math.hypot(mouseX-positions[i][0],mouseY-positions[i][1])<=BUTTON_R+10) {
                    onSelect.accept(ids[i]); close(); return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    @Override public boolean shouldPause() { return false; }
}
