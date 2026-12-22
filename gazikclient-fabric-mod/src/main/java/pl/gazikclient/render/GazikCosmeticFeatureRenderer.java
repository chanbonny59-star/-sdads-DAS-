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

/** A layered, plush Santa hat cosmetic for SakuraClient players. */
public final class GazikCosmeticFeatureRenderer
        extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("gazikclient", "textures/cosmetics/white.png");
    private final ModelPart furBrim;
    private final ModelPart furTufts;
    private final ModelPart crown;
    private final ModelPart crownFold;
    private final ModelPart tip;
    private final ModelPart pompom;
    private final ModelPart piping;

    public GazikCosmeticFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        // Thick, slightly oversized cuff with a soft lower lip.
        root.addChild("fur_brim", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-5.05F, -9.35F, -5.05F, 10.1F, 2.15F, 10.1F)
                .uv(0, 24).cuboid(-4.75F, -9.62F, -4.75F, 9.5F, 0.55F, 9.5F),
                ModelTransform.NONE);

        // Rounded tufts around the visible front and sides; these soften the square silhouette.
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

        // Three overlapping padded tiers create a rounded, tailored taper.
        root.addChild("crown", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.65F, -11.2F, -3.65F, 7.3F, 2.25F, 7.3F)
                .uv(0, 0).cuboid(-3.05F, -12.95F, -3.05F, 6.1F, 2.15F, 6.1F)
                .uv(0, 0).cuboid(-2.25F, -14.55F, -2.35F, 4.5F, 2.0F, 4.7F)
                .uv(0, 0).cuboid(-1.35F, -15.75F, -2.65F, 2.7F, 1.65F, 3.5F),
                ModelTransform.NONE);

        // Darker inset fold on the front gives the red fabric depth and a clean silhouette.
        root.addChild("crown_fold", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-2.45F, -11.15F, -3.72F, 4.9F, 0.28F, 0.16F)
                .uv(0, 0).cuboid(-1.95F, -12.9F, -3.13F, 3.9F, 0.24F, 0.16F),
                ModelTransform.NONE);

        // The end leans forward, then curls back toward the pom-pom.
        root.addChild("tip", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-1.05F, -16.35F, -2.85F, 2.55F, 1.65F, 2.75F)
                .uv(0, 0).cuboid(-0.2F, -17.05F, -2.35F, 2.0F, 1.45F, 2.15F),
                ModelTransform.NONE);

        // Multi-lobed pom-pom reads as fluffy rather than a single square block.
        root.addChild("pompom", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-0.55F, -18.05F, -2.75F, 2.7F, 2.7F, 2.7F)
                .uv(0, 0).cuboid(-0.95F, -17.35F, -2.35F, 1.45F, 1.55F, 1.55F)
                .uv(0, 0).cuboid(1.05F, -17.4F, -2.45F, 1.45F, 1.5F, 1.5F)
                .uv(0, 0).cuboid(0.0F, -18.35F, -1.65F, 1.55F, 1.4F, 1.55F),
                ModelTransform.NONE);

        // Fine piping separates the plush white cuff from the red fabric.
        root.addChild("piping", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.78F, -11.23F, -3.78F, 7.56F, 0.32F, 7.56F),
                ModelTransform.NONE);

        ModelPart baked = TexturedModelData.of(data, 64, 64).createModel();
        furBrim = baked.getChild("fur_brim");
        furTufts = baked.getChild("fur_tufts");
        crown = baked.getChild("crown");
        crownFold = baked.getChild("crown_fold");
        tip = baked.getChild("tip");
        pompom = baked.getChild("pompom");
        piping = baked.getChild("piping");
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

        VertexConsumer vertices = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        matrices.push();
        getContextModel().head.rotate(matrices);
        renderPart(furBrim, matrices, vertices, light, 0xFFF0E8DC);
        renderPart(furTufts, matrices, vertices, light, 0xFFFFFAF1);
        renderPart(crown, matrices, vertices, light, 0xFFC51B35);
        renderPart(crownFold, matrices, vertices, light, 0xFF9E1028);
        renderPart(piping, matrices, vertices, light, 0xFF8F1025);
        renderPart(tip, matrices, vertices, light, 0xFFB91430);
        renderPart(pompom, matrices, vertices, light, 0xFFFFFCF6);
        matrices.pop();
    }

    private static void renderPart(ModelPart part, MatrixStack matrices, VertexConsumer vertices, int light, int color) {
        part.render(matrices, vertices, light, OverlayTexture.DEFAULT_UV, color);
    }
}
