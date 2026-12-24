package pl.gazikclient.render;

import com.google.gson.JsonObject;
import pl.gazikclient.CosmeticSync;
import pl.gazikclient.ClientConfig;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.OverlayTexture;

/** Animated plush Santa hat with a soft Sakura glow. */
public final class GazikCosmeticFeatureRenderer
        extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("gazikclient", "textures/cosmetics/white.png");
    private final ModelPart furBrim, furTufts, crown, crownFold, tip, pompom, piping, sparkles;

    public GazikCosmeticFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        root.addChild("fur_brim", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-5.05F, -9.35F, -5.05F, 10.1F, 2.15F, 10.1F)
                .uv(0, 24).cuboid(-4.75F, -9.62F, -4.75F, 9.5F, 0.55F, 9.5F),
                ModelTransform.NONE);
        root.addChild("fur_tufts", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.65F, -8.55F, -5.12F, 2.25F, 1.15F, 1.45F)
                .uv(0, 0).cuboid(-2.35F, -8.72F, -5.18F, 2.25F, 1.25F, 1.45F)
                .uv(0, 0).cuboid(0.05F, -8.68F, -5.18F, 2.25F, 1.25F, 1.45F)
                .uv(0, 0).cuboid(2.35F, -8.52F, -5.08F, 2.15F, 1.15F, 1.5F)
                .uv(0, 0).cuboid(-5.12F, -8.55F, -3.9F, 1.45F, 1.15F, 2.0F)
                .uv(0, 0).cuboid(3.72F, -8.55F, -3.9F, 1.45F, 1.15F, 2.0F)
                .uv(0, 0).cuboid(-4.55F, -8.5F, 3.65F, 2.0F, 1.1F, 1.45F)
                .uv(0, 0).cuboid(-2.25F, -8.62F, 3.72F, 2.1F, 1.2F, 1.4F)
                .uv(0, 0).cuboid(0.1F, -8.6F, 3.72F, 2.1F, 1.2F, 1.4F)
                .uv(0, 0).cuboid(2.45F, -8.48F, 3.62F, 2.0F, 1.1F, 1.45F),
                ModelTransform.NONE);

        // Tapered, gently curved red fabric, with the tip sweeping to one side.
        root.addChild("crown", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.65F, -11.2F, -3.65F, 7.3F, 2.25F, 7.3F)
                .uv(0, 0).cuboid(-3.05F, -12.95F, -3.05F, 6.1F, 2.15F, 6.1F)
                .uv(0, 0).cuboid(-2.25F, -14.55F, -2.35F, 4.5F, 2.0F, 4.7F)
                .uv(0, 0).cuboid(-1.35F, -15.75F, -2.65F, 2.7F, 1.65F, 3.5F),
                ModelTransform.NONE);
        root.addChild("crown_fold", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-2.45F, -11.15F, -3.72F, 4.9F, 0.28F, 0.16F)
                .uv(0, 0).cuboid(-1.95F, -12.9F, -3.13F, 3.9F, 0.24F, 0.16F),
                ModelTransform.NONE);
        root.addChild("tip", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-1.05F, -16.35F, -2.85F, 2.55F, 1.65F, 2.75F)
                .uv(0, 0).cuboid(-0.2F, -17.05F, -2.35F, 2.0F, 1.45F, 2.15F),
                ModelTransform.NONE);
        root.addChild("pompom", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-0.55F, -18.05F, -2.75F, 2.7F, 2.7F, 2.7F)
                .uv(0, 0).cuboid(-0.95F, -17.35F, -2.35F, 1.45F, 1.55F, 1.55F)
                .uv(0, 0).cuboid(1.05F, -17.4F, -2.45F, 1.45F, 1.5F, 1.5F)
                .uv(0, 0).cuboid(0.0F, -18.35F, -1.65F, 1.55F, 1.4F, 1.55F),
                ModelTransform.NONE);
        root.addChild("piping", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.78F, -11.23F, -3.78F, 7.56F, 0.32F, 7.56F),
                ModelTransform.NONE);
        // Tiny pixel glints on the red cloth; their brightness pulses independently.
        root.addChild("sparkles", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-2.8F, -12.0F, -3.78F, 0.45F, 0.45F, 0.12F)
                .uv(0, 0).cuboid(1.9F, -13.6F, -3.18F, 0.35F, 0.35F, 0.12F)
                .uv(0, 0).cuboid(-0.6F, -15.1F, -2.5F, 0.3F, 0.3F, 0.12F),
                ModelTransform.NONE);

        ModelPart baked = TexturedModelData.of(data, 64, 64).createModel();
        furBrim = baked.getChild("fur_brim");
        furTufts = baked.getChild("fur_tufts");
        crown = baked.getChild("crown");
        crownFold = baked.getChild("crown_fold");
        tip = baked.getChild("tip");
        pompom = baked.getChild("pompom");
        piping = baked.getChild("piping");
        sparkles = baked.getChild("sparkles");
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (!ClientConfig.get().interfaceShowCosmetics) return;
        if (state == null || state.name == null || state.name.isBlank()) return;
        JsonObject profile = CosmeticSync.get(state.name, state.id);
        if (profile == null) return;
        JsonObject equipment = profile.has("equipment") && profile.get("equipment").isJsonObject()
                ? profile.getAsJsonObject("equipment") : new JsonObject();
        String hat = equipment.has("hat") && equipment.get("hat").isJsonPrimitive()
                ? equipment.get("hat").getAsString() : "";
        if (!"hat_santa".equals(hat)) return;

        float time = (System.currentTimeMillis() % 120000L) / 1000.0F;
        float sway = (float) Math.sin(time * 1.35F);
        float flutter = (float) Math.sin(time * 1.9F + 0.8F);
        crown.roll = sway * 0.025F;
        tip.roll = -0.07F + sway * 0.065F;
        tip.pitch = -0.035F + flutter * 0.025F;
        pompom.roll = sway * 0.11F;
        pompom.pitch = flutter * 0.07F;

        matrices.push();
        getContextModel().head.rotate(matrices);

        // Soft pink-white aura, rendered behind the opaque hat.
        VertexConsumer glow = consumers.getBuffer(RenderLayer.getEntityTranslucent(WHITE));
        matrices.push();
        matrices.scale(1.075F, 1.055F, 1.075F);
        renderPart(furBrim, matrices, glow, light, 0x42FF9CCB);
        renderPart(crown, matrices, glow, light, 0x38FF527F);
        renderPart(tip, matrices, glow, light, 0x48FF8FBD);
        renderPart(pompom, matrices, glow, light, 0x55FFFFFF);
        matrices.pop();

        VertexConsumer vertices = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        renderPart(furBrim, matrices, vertices, light, 0xFFF0E8DC);
        renderPart(furTufts, matrices, vertices, light, 0xFFFFFAF1);
        renderPart(crown, matrices, vertices, light, 0xFFC51B35);
        renderPart(crownFold, matrices, vertices, light, 0xFF9E1028);
        renderPart(piping, matrices, vertices, light, 0xFF8F1025);
        renderPart(tip, matrices, vertices, light, 0xFFB91430);
        renderPart(pompom, matrices, vertices, light, 0xFFFFFCF6);

        int sparkle = 0xFF000000 | (int)(Math.max(0.45F, 0.75F + 0.25F * Math.sin(time * 3.2F)) * 255) << 16
                | 0x00E8F4FF;
        VertexConsumer shine = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        renderPart(sparkles, matrices, shine, light, sparkle);
        matrices.pop();
    }

    private static void renderPart(ModelPart part, MatrixStack matrices, VertexConsumer vertices, int light, int color) {
        part.render(matrices, vertices, light, OverlayTexture.DEFAULT_UV, color);
    }
}
