package pl.gazikclient;

import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Center-screen radial emote picker. */
public final class EmoteWheelScreen extends Screen {
    private final Consumer<String> onSelect;
    private int dabX, dabY, waveX, waveY;
    private static final int BUTTON_R = 38;

    public EmoteWheelScreen(Consumer<String> onSelect) {
        super(Text.literal("Emotki"));
        this.onSelect = onSelect;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        int cx = width / 2;
        int cy = height / 2;
        dabX = cx - 88; dabY = cy;
        waveX = cx + 88; waveY = cy;

        circle(ctx, cx, cy, 132, 0xD91B1020);
        circle(ctx, cx, cy, 126, 0xE62B1832);
        circle(ctx, cx, cy, 116, 0xFF713B79);
        circle(ctx, cx, cy, 112, 0xF51B1424);

        drawCentered(ctx, Text.literal("EMOTKI"), cx, cy - 76, 0xFFFFC8EA);
        drawCentered(ctx, Text.literal("Wybierz emotkę"), cx, cy + 72, 0xFFD9C7E8);
        drawOption(ctx, dabX, dabY, "1", "DAB", mouseX, mouseY);
        drawOption(ctx, waveX, waveY, "2", "MACHANIE", mouseX, mouseY);
        drawCentered(ctx, Text.literal("B / ESC — zamknij"), cx, cy + 151, 0xFFE9D9F0);
        super.render(ctx, mouseX, mouseY, delta);
    }


    private void drawCentered(DrawContext ctx, Text text, int centerX, int y, int color) {
        ctx.drawText(this.textRenderer, text, centerX - this.textRenderer.getWidth(text) / 2, y, color, true);
    }

    private void drawOption(DrawContext ctx, int x, int y, String number, String label, int mx, int my) {
        boolean hovered = Math.hypot(mx - x, my - y) <= BUTTON_R + 5;
        circle(ctx, x, y, BUTTON_R + 5, hovered ? 0xFFFFB5E5 : 0xFF9A5A9B);
        circle(ctx, x, y, BUTTON_R, hovered ? 0xFF54244F : 0xFF30203D);
        drawCentered(ctx, Text.literal(number), x, y - 13, 0xFFFFD1ED);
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
            if (Math.hypot(mouseX - dabX, mouseY - dabY) <= BUTTON_R + 8) {
                onSelect.accept("DAB"); close(); return true;
            }
            if (Math.hypot(mouseX - waveX, mouseY - waveY) <= BUTTON_R + 8) {
                onSelect.accept("MACHANIE"); close(); return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}
