package pl.gazikclient;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Embedded Chromium YouTube player, rendered directly inside Minecraft. */
public final class MusicBrowserScreen extends Screen {
    private static final int PAD = 18;
    private MCEFBrowser browser;
    private int browserX, browserY, browserW, browserH;

    public MusicBrowserScreen(String query) {
        super(Text.literal("SakuraClient Music"));
        this.initialQuery = query == null ? "" : query;
    }

    private final String initialQuery;

    @Override
    protected void init() {
        super.init();
        browserX = PAD;
        browserY = 48;
        browserW = Math.max(1, width - PAD * 2);
        browserH = Math.max(1, height - browserY - PAD);
        if (browser == null) {
            String q = initialQuery.isBlank() ? "" : "?search_query=" + java.net.URLEncoder.encode(initialQuery, java.nio.charset.StandardCharsets.UTF_8);
            browser = MCEF.createBrowser("https://www.youtube.com/results" + q, false);
        }
        resizeBrowser();
    }

    private void resizeBrowser() {
        if (browser != null && width > 100 && height > 100) {
            int scale = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor() > 0
                    ? (int) Math.ceil(net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor()) : 1;
            browser.resize(Math.max(1, browserW * scale), Math.max(1, browserH * scale));
        }
    }

    @Override
    public void resize(net.minecraft.client.MinecraftClient client, int width, int height) {
        super.resize(client, width, height);
        browserX = PAD;
        browserY = 48;
        browserW = Math.max(1, width - PAD * 2);
        browserH = Math.max(1, height - browserY - PAD);
        resizeBrowser();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xEE171019);
        context.fill(0, 0, width, 38, 0xFF2B1929);
        context.drawTextWithShadow(textRenderer, Text.literal("✿  SAKURACLIENT  /  MUSIC"), 16, 15, 0xFFFFEAF3);
        context.drawTextWithShadow(textRenderer, Text.literal("ESC — POWRÓT"), width - 112, 15, 0xFFFFC5DE);
        context.fill(browserX - 1, browserY - 1, browserX + browserW + 1, browserY + browserH + 1, 0xFF80546D);
        if (browser != null && browser.getRenderer() != null) {
            RenderSystem.disableDepthTest();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
            RenderSystem.setShaderTexture(0, browser.getRenderer().getTextureID());
            RenderSystem.enableBlend();
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            buffer.vertex(browserX, browserY + browserH, 0).texture(0, 1).color(255,255,255,255);
            buffer.vertex(browserX + browserW, browserY + browserH, 0).texture(1, 1).color(255,255,255,255);
            buffer.vertex(browserX + browserW, browserY, 0).texture(1, 0).color(255,255,255,255);
            buffer.vertex(browserX, browserY, 0).texture(0, 0).color(255,255,255,255);
            BufferRenderer.drawWithGlobalProgram(buffer.end());
            RenderSystem.setShaderTexture(0, 0);
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        }
    }

    private int browserMouseX(double x) {
        return (int) ((x - browserX) * net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor());
    }
    private int browserMouseY(double y) {
        return (int) ((y - browserY) * net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor());
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (browser != null && x >= browserX && x <= browserX + browserW && y >= browserY && y <= browserY + browserH) {
            browser.sendMousePress(browserMouseX(x), browserMouseY(y), button);
            browser.setFocus(true);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (browser != null) {
            browser.sendMouseRelease(browserMouseX(x), browserMouseY(y), button);
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public void mouseMoved(double x, double y) {
        if (browser != null) browser.sendMouseMove(browserMouseX(x), browserMouseY(y));
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (browser != null && x >= browserX && x <= browserX + browserW && y >= browserY && y <= browserY + browserH) {
            browser.sendMouseWheel(browserMouseX(x), browserMouseY(y), (int) vertical, 0);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        if (browser != null) {
            browser.sendKeyPress(keyCode, scanCode, modifiers);
            browser.setFocus(true);
        }
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (browser != null) browser.sendKeyRelease(keyCode, scanCode, modifiers);
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (browser != null && chr != 0) browser.sendKeyTyped(chr, modifiers);
        return true;
    }

    @Override
    public void close() {
        if (browser != null) {
            browser.close();
            browser = null;
        }
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
