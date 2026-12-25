package pl.gazikclient;

import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Crisp, animated center-screen radial emote picker. */
public final class EmoteWheelScreen extends Screen {
    private final Consumer<String> onSelect;
    private int dabX, dabY, waveX, waveY;
    private static final int BUTTON_R = 39;
    private final long openedAt = System.nanoTime();

    public EmoteWheelScreen(Consumer<String> onSelect) {
        super(Text.literal("Emotki"));
        this.onSelect = onSelect;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Do not call Screen.renderBackground(): on 1.21.4 it applies the world blur.
        // A simple translucent shade keeps the game visible and the wheel/text sharp.
        ctx.fill(0, 0, width, height, 0x9906000B);

        float t = (System.nanoTime() - openedAt) / 1_000_000_000.0f;
        float appear = Math.min(1.0f, t * 5.0f);
        int cx = width / 2;
        int cy = height / 2;
        int orbit = (int)(88 + Math.sin(t * 2.2f) * 2.0f);
        dabX = cx - orbit; dabY = cy;
        waveX = cx + orbit; waveY = cy;

        int outer = 130 + (int)(Math.sin(t * 3.0f) * 2.0f);
        circle(ctx, cx, cy, outer + 5, 0x557F3B91);
        circle(ctx, cx, cy, outer, 0xE51B1024);
        circle(ctx, cx, cy, outer - 5, 0xFF713B79);
        circle(ctx, cx, cy, outer - 9, 0xF51B1424);

        // Small orbit markers move around the ring to give the wheel subtle motion.
        for (int i = 0; i < 8; i++) {
            double a = t * 0.45 + Math.PI * 2.0 * i / 8.0;
            int px = cx + (int)(108 * Math.cos(a));
            int py = cy + (int)(108 * Math.sin(a));
            circle(ctx, px, py, 3, 0xFFFFA9E8);
        }

        drawCentered(ctx, Text.literal("EMOTKI"), cx, cy - 76, 0xFFFFC8EA);
        drawCentered(ctx, Text.literal("Wybierz emotkę"), cx, cy + 72, 0xFFD9C7E8);
        drawOption(ctx, dabX, dabY, "1", "DAB", mouseX, mouseY, t);
        drawOption(ctx, waveX, waveY, "2", "MACHANIE", mouseX, mouseY, t);
        drawCentered(ctx, Text.literal("B / ESC — zamknij"), cx, cy + 151, 0xFFE9D9F0);
        // This screen has no widgets; do not call Screen.render(), which applies Minecraft's background blur.
    }

    private void drawCentered(DrawContext ctx, Text text, int centerX, int y, int color) {
        ctx.drawText(this.textRenderer, text, centerX - this.textRenderer.getWidth(text) / 2, y, color, true);
    }

    private void drawOption(DrawContext ctx, int x, int y, String number, String label,
                            int mx, int my, float t) {
        boolean hovered = Math.hypot(mx - x, my - y) <= BUTTON_R + 7;
        int pulse = (int)(Math.sin(t * 5.0f) * 2.0f);
        int r = BUTTON_R + (hovered ? 5 : pulse);
        circle(ctx, x, y, r + 5, hovered ? 0xFFFFB5E5 : 0xFF9A5A9B);
        circle(ctx, x, y, r, hovered ? 0xFF65305F : 0xFF30203D);
        drawCentered(ctx, Text.literal(number), x, y - 14, 0xFFFFD1ED);
        drawCentered(ctx, Text.literal(label), x, y + 9, 0xFFFFFFFF);
    }

    private static void circle(DrawContext ctx, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int)Math.floor(Math.sqrt((double)radius * radius - (double)dy * dy));
            ctx.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_1 || keyCode == GLFW.GLFW_KEY_KP_1) {
            onSelect.accept("DAB"); close(); return true;
        }
        if (keyCode == GLFW.GLFW_KEY_2 || keyCode == GLFW.GLFW_KEY_KP_2) {
            onSelect.accept("MACHANIE"); close(); return true;
        }
        if (keyCode == GLFW.GLFW_KEY_B || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close(); return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (Math.hypot(mouseX - dabX, mouseY - dabY) <= BUTTON_R + 10) {
                onSelect.accept("DAB"); close(); return true;
            }
            if (Math.hypot(mouseX - waveX, mouseY - waveY) <= BUTTON_R + 10) {
                onSelect.accept("MACHANIE"); close(); return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}
