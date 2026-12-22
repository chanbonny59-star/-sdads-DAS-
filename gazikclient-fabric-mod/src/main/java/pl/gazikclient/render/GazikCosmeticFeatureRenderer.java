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

/** Renders the only SakuraClient cosmetic: a detailed Santa hat attached to the player head. */
public final class GazikCosmeticFeatureRenderer
        extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("gazikclient", "textures/cosmetics/white.png");
    private final ModelPart furBrim;
    private final ModelPart brimPuffs;
    private final ModelPart redCrown;
    private final ModelPart bentTip;
    private final ModelPart pompom;
    private final ModelPart seam;

    public GazikCosmeticFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        // Wide soft-looking fur cuff sitting just above the player's forehead.
        root.addChild("fur_brim", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.95F, -9.45F, -4.95F, 9.9F, 2.15F, 9.9F)
                .uv(0, 24).cuboid(-4.55F, -9.65F, -4.55F, 9.1F, 0.45F, 9.1F),
                ModelTransform.NONE);

        // Separate puffs break the cuff silhouette into soft fur tufts.
        root.addChild("brim_puffs", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.8F, -8.45F, -4.9F, 2.0F, 1.15F, 2.0F)
                .uv(0, 0).cuboid(-1.9F, -8.55F, -4.95F, 2.0F, 1.2F, 2.0F)
                .uv(0, 0).cuboid(1.0F, -8.48F, -4.9F, 2.0F, 1.15F, 2.0F)
                .uv(0, 0).cuboid(3.0F, -8.5F, -3.2F, 1.7F, 1.15F, 2.0F)
                .uv(0, 0).cuboid(-4.8F, -8.5F, 2.8F, 1.8F, 1.15F, 2.0F)
                .uv(0, 0).cuboid(-1.9F, -8.55F, 3.0F, 2.0F, 1.2F, 2.0F)
                .uv(0, 0).cuboid(1.0F, -8.48F, 3.0F, 2.0F, 1.15F, 2.0F)
                .uv(0, 0).cuboid(3.0F, -8.5F, 1.1F, 1.7F, 1.15F, 2.0F),
                ModelTransform.NONE);

        // Red crown tapers in several padded sections instead of a plain cube.
        root.addChild("red_crown", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.55F, -11.15F, -3.55F, 7.1F, 2.45F, 7.1F)
                .uv(0, 0).cuboid(-2.75F, -13.05F, -2.75F, 5.5F, 2.25F, 5.5F)
                .uv(0, 0).cuboid(-1.75F, -14.55F, -1.75F, 3.5F, 1.9F, 3.5F),
                ModelTransform.NONE);

        // The soft end bends forward and slightly to one side.
        root.addChild("bent_tip", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-0.75F, -15.55F, -2.25F, 2.4F, 2.0F, 2.4F)
                .uv(0, 0).cuboid(0.35F, -16.45F, -2.55F, 2.1F, 1.8F, 2.1F),
                ModelTransform.NONE);

        root.addChild("pompom", ModelPartBuilder.create()
                .uv(0, 0).cuboid(0.25F, -17.25F, -2.75F, 3.1F, 3.1F, 3.1F)
                .uv(0, 0).cuboid(0.65F, -17.65F, -2.35F, 2.3F, 2.3F, 2.3F),
                ModelTransform.NONE);

        // A thin red seam above the fur cuff adds a tailored edge.
        root.addChild("seam", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3.7F, -11.25F, -3.7F, 7.4F, 0.35F, 7.4F),
                ModelTransform.NONE);

        ModelPart baked = TexturedModelData.of(data, 64, 64).createModel();
        furBrim = baked.getChild("fur_brim");
        brimPuffs = baked.getChild("brim_puffs");
        redCrown = baked.getChild("red_crown");
        bentTip = baked.getChild("bent_tip");
        pompom = baked.getChild("pompom");
        seam = baked.getChild("seam");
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
        renderPart(furBrim, matrices, vertices, light, 0xFFF4EEE5);
        renderPart(brimPuffs, matrices, vertices, light, 0xFFFFFAF2);
        renderPart(redCrown, matrices, vertices, light, 0xFFC71935);
        renderPart(seam, matrices, vertices, light, 0xFF9E1028);
        renderPart(bentTip, matrices, vertices, light, 0xFFB91430);
        renderPart(pompom, matrices, vertices, light, 0xFFFFFCF5);
        matrices.pop();
    }

    private static void renderPart(ModelPart part, MatrixStack matrices, VertexConsumer vertices, int light, int color) {
        part.render(matrices, vertices, light, OverlayTexture.DEFAULT_UV, color);
    }
}
